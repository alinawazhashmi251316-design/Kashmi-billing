package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.ScannedBillResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max

private const val TAG = "BillScannerRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIMENSION_PX = 1600

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class BillScannerRepository {

    // Mirrors the JSON contract of the original Cloudflare Worker POST /scan endpoint.
    private val billScanSchema = Schema.obj(
        properties = mapOf(
            "hsnCodes" to Schema.array(
                items = Schema.string(),
                description = "HSN codes printed on the electrical store bill"
            ),
            "billNo" to Schema.string(description = "Invoice or bill number"),
            "nug" to Schema.integer(description = "Total nug / parcel / box count"),
            "amount" to Schema.double(description = "Total bill amount in INR"),
            "cancelled" to Schema.boolean(description = "True if the bill is stamped or marked cancelled")
        )
    )

    private fun scanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = billScanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = scanConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = scanConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun scanBillImage(context: Context, imageUri: Uri): ScannedBillResult {
        val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(context, imageUri) }
            ?: throw IllegalStateException("Could not open selected image.")

        try {
            val prompt = content {
                image(bitmap)
                text(
                    "Extract from this electrical store bill image and return JSON with " +
                        "hsnCodes (array of HSN code strings), billNo (string), nug (integer count), " +
                        "amount (number total amount), and cancelled (boolean)."
                )
            }

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                throw IllegalStateException("Model returned an empty response.")
            }

            val json = JSONObject(jsonString)
            val hsnArray = json.optJSONArray("hsnCodes")
            val hsnCodes = buildList {
                if (hsnArray != null) {
                    for (i in 0 until hsnArray.length()) {
                        val code = hsnArray.optString(i).trim()
                        if (code.isNotEmpty()) add(code)
                    }
                }
            }

            return ScannedBillResult(
                hsnCodes = hsnCodes,
                billNo = json.optString("billNo", "").trim(),
                nug = json.optInt("nug", 0),
                amount = json.optDouble("amount", 0.0).let { if (it.isNaN()) 0.0 else it },
                cancelled = json.optBoolean("cancelled", false)
            )
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        val maxSide = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxSide / (sampleSize * 2) >= MAX_IMAGE_DIMENSION_PX) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val currentMax = max(decoded.width, decoded.height)
        if (currentMax <= MAX_IMAGE_DIMENSION_PX) return decoded

        val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / currentMax.toFloat()
        val scaled = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (scaled != decoded) decoded.recycle()
        return scaled
    }
}
