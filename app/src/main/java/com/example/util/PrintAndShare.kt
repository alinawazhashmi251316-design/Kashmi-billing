package com.example.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.BillData
import com.example.data.PaperSize
import com.example.data.formatCurrency
import com.example.data.formatNumberClean
import java.io.FileOutputStream
import java.net.URLEncoder

private const val PRIMARY_COLOR = 0xFF0F296B.toInt()
private const val TEXT_COLOR = 0xFF0F172A.toInt()
private const val MUTED_COLOR = 0xFF475569.toInt()
private const val LINE_COLOR = 0xFFCBD5E1.toInt()
private const val SOFT_BG = 0xFFF8FAFC.toInt()

fun printBill(activity: Activity, bill: BillData) {
    val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val isThermal = bill.paperSize == PaperSize.THERMAL_80
    val jobName = if (bill.billNo.isNotBlank()) {
        "Kashmi_Bill_${bill.billNo}"
    } else {
        "Kashmi_Electric_Bill"
    }

    val urduTypeface = ResourcesCompat.getFont(activity, R.font.noto_nastaliq_urdu) ?: Typeface.SERIF
    val attrs = if (isThermal) {
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize("THERMAL_80MM", "Thermal 80mm", 3150, 11800))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
    } else {
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
    }

    printManager.print(
        jobName,
        BillPrintDocumentAdapter(bill, isThermal, urduTypeface),
        attrs
    )
}

private class BillPrintDocumentAdapter(
    private val bill: BillData,
    private val isThermal: Boolean,
    private val urduTypeface: Typeface
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("kashmi_bill.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val pageWidth = if (isThermal) 227 else 595 // points (80mm vs A4)
        val estimatedHeight = if (isThermal) {
            (320 + bill.rows.size * 24).coerceAtLeast(420)
        } else {
            842
        }

        val pdf = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, estimatedHeight, 1).create()
            val page = pdf.startPage(pageInfo)
            drawInvoice(page.canvas, pageWidth.toFloat(), estimatedHeight.toFloat())
            pdf.finishPage(page)

            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }

            FileOutputStream(destination.fileDescriptor).use { out ->
                pdf.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        } finally {
            pdf.close()
        }
    }

    private fun drawInvoice(canvas: Canvas, width: Float, height: Float) {
        val pad = if (isThermal) 12f else 36f
        val contentWidth = width - pad * 2
        var y = if (isThermal) 22f else 44f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PRIMARY_COLOR
            textSize = if (isThermal) 12.5f else 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_COLOR
            textSize = if (isThermal) 7.5f else 11f
            textAlign = Paint.Align.CENTER
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED_COLOR
            textSize = if (isThermal) 7.5f else 10.5f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_COLOR
            textSize = if (isThermal) 8f else 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PRIMARY_COLOR
            strokeWidth = if (isThermal) 1.2f else 2f
        }
        val thinLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LINE_COLOR
            strokeWidth = 0.8f
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header
        canvas.drawText("M/s KASHMI ELECTRIC STORE", width / 2f, y, titlePaint)
        y += if (isThermal) 12f else 18f
        canvas.drawText("Prop: Sarfaraz Ahmad", width / 2f, y, subPaint)
        y += if (isThermal) 10f else 15f
        canvas.drawText("Near Petrol Pump, Jansath Morna Road, Kakrauli", width / 2f, y, subPaint)
        y += if (isThermal) 10f else 15f
        canvas.drawText("Mob: 9568120045, 8126766836", width / 2f, y, subPaint)
        y += if (isThermal) 8f else 12f
        canvas.drawLine(pad, y, width - pad, y, linePaint)
        y += if (isThermal) 12f else 18f

        // Metadata
        val leftX = pad
        val rightColX = if (isThermal) pad + contentWidth * 0.56f else pad + contentWidth * 0.6f
        canvas.drawText("Customer: ${bill.custName.ifBlank { "-" }}", leftX, y, valuePaint)
        canvas.drawText("Date: ${bill.billDate}", rightColX, y, valuePaint)
        y += if (isThermal) 12f else 17f
        canvas.drawText("Bill No.: ${bill.billNo.ifBlank { "-" }}", leftX, y, valuePaint)
        if (bill.custMob.isNotBlank()) {
            canvas.drawText("Mob: ${bill.custMob}", rightColX, y, labelPaint)
        }
        y += if (isThermal) 12f else 18f

        // Table Header
        val headerH = if (isThermal) 16f else 24f
        bgPaint.color = PRIMARY_COLOR
        canvas.drawRect(pad, y, width - pad, y + headerH, bgPaint)

        val colDesc = pad + 4f
        val colQtyRight = pad + contentWidth * 0.57f
        val colRateRight = pad + contentWidth * 0.77f
        val colAmtRight = width - pad - 4f

        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (isThermal) 7.2f else 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textBase = y + headerH * 0.68f
        thPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Item Description", colDesc, textBase, thPaint)
        thPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Qty", colQtyRight, textBase, thPaint)
        canvas.drawText("Rate", colRateRight, textBase, thPaint)
        canvas.drawText("Amount", colAmtRight, textBase, thPaint)
        y += headerH

        // Table Rows
        val rowH = if (isThermal) 16f else 24f
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_COLOR
            textSize = if (isThermal) 7.2f else 10.5f
        }
        val maxDescChars = if (isThermal) 22 else 46
        for (row in bill.rows) {
            val cy = y + rowH * 0.68f
            cellPaint.textAlign = Paint.Align.LEFT
            val label = row.name.ifBlank { "-" }.take(maxDescChars)
            canvas.drawText(label, colDesc, cy, cellPaint)
            cellPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(formatNumberClean(row.qty), colQtyRight, cy, cellPaint)
            canvas.drawText(String.format("%.2f", row.rate), colRateRight, cy, cellPaint)
            cellPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(String.format("%.2f", row.amount), colAmtRight, cy, cellPaint)
            cellPaint.typeface = Typeface.DEFAULT
            y += rowH
            canvas.drawLine(pad, y, width - pad, y, thinLinePaint)
        }

        // Totals box
        y += if (isThermal) 10f else 18f
        val boxW = if (isThermal) contentWidth else 220f
        val boxLeft = width - pad - boxW
        val boxTop = y
        val rowStep = if (isThermal) 13f else 19f
        val boxH = rowStep * 5 + 14f
        bgPaint.color = SOFT_BG
        canvas.drawRect(boxLeft, boxTop, width - pad, boxTop + boxH, bgPaint)
        thinLinePaint.color = LINE_COLOR
        bgPaint.style = Paint.Style.STROKE
        bgPaint.color = LINE_COLOR
        canvas.drawRect(boxLeft, boxTop, width - pad, boxTop + boxH, bgPaint)
        bgPaint.style = Paint.Style.FILL

        val totLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED_COLOR
            textSize = if (isThermal) 7.5f else 10.5f
            textAlign = Paint.Align.LEFT
        }
        val totVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_COLOR
            textSize = if (isThermal) 7.5f else 10.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        var ty = boxTop + rowStep
        canvas.drawText("Subtotal", boxLeft + 8f, ty, totLabel)
        canvas.drawText(formatCurrency(bill.subtotal), width - pad - 8f, ty, totVal)
        ty += rowStep
        canvas.drawText("Discount", boxLeft + 8f, ty, totLabel)
        canvas.drawText(formatCurrency(bill.discount), width - pad - 8f, ty, totVal)
        ty += rowStep
        canvas.drawText("GST (${formatNumberClean(bill.gstPercent)}%)", boxLeft + 8f, ty, totLabel)
        canvas.drawText(formatCurrency(bill.gstAmount), width - pad - 8f, ty, totVal)
        ty += 8f
        canvas.drawLine(boxLeft + 6f, ty, width - pad - 6f, ty, linePaint)
        ty += rowStep - 2f
        val grandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PRIMARY_COLOR
            textSize = if (isThermal) 9.5f else 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        grandPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Grand Total", boxLeft + 8f, ty, grandPaint)
        grandPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(formatCurrency(bill.grandTotal), width - pad - 8f, ty, grandPaint)

        // Digital Urdu Signature
        y = boxTop + boxH + (if (isThermal) 18f else 34f)
        val sigW = if (isThermal) 130f else 185f
        val sigLeft = width - pad - sigW
        val sigCenter = sigLeft + sigW / 2f

        val urduPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PRIMARY_COLOR
            textSize = if (isThermal) 15f else 22f
            typeface = urduTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.save()
        canvas.rotate(-2f, sigCenter, y)
        canvas.drawText("سرفراز احمد", sigCenter, y, urduPaint)
        canvas.restore()

        val waveY = y + (if (isThermal) 4f else 7f)
        val wavePath = Path().apply {
            moveTo(sigLeft + 8f, waveY + 4f)
            cubicTo(
                sigLeft + sigW * 0.25f, waveY - 5f,
                sigLeft + sigW * 0.55f, waveY + 9f,
                sigLeft + sigW - 8f, waveY
            )
        }
        val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PRIMARY_COLOR
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            alpha = 165
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(wavePath, wavePaint)
        val sigLineY = waveY + (if (isThermal) 8f else 12f)
        canvas.drawLine(sigLeft, sigLineY, width - pad, sigLineY, linePaint)
        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.color = PRIMARY_COLOR
        canvas.drawText(
            "Authorized Signatory • Sarfaraz Ahmad",
            sigCenter,
            sigLineY + (if (isThermal) 10f else 13f),
            labelPaint
        )

        // Footer
        val footerY = (sigLineY + (if (isThermal) 28f else 42f)).coerceAtMost(height - 14f)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED_COLOR
            textSize = if (isThermal) 7f else 10f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Thank you for shopping with Kashmi Electric Store!", width / 2f, footerY, footerPaint)
    }
}

fun buildWhatsAppBillMessage(bill: BillData): String {
    val sb = StringBuilder()
    sb.appendLine("*M/s KASHMI ELECTRIC STORE*")
    sb.appendLine("Prop: Sarfaraz Ahmad")
    sb.appendLine("Near Petrol Pump, Jansath Morna Road, Kakrauli")
    sb.appendLine("Mob: 9568120045, 8126766836")
    sb.appendLine("--------------------------------")
    if (bill.billNo.isNotBlank()) sb.appendLine("Bill No.: ${bill.billNo}")
    sb.appendLine("Date: ${bill.billDate}")
    if (bill.custName.isNotBlank()) sb.appendLine("Customer: ${bill.custName}")
    sb.appendLine("--------------------------------")
    bill.rows.filter { it.name.isNotBlank() || it.rate > 0.0 }.forEachIndexed { index, row ->
        val name = row.name.ifBlank { "Item ${index + 1}" }
        sb.appendLine("${index + 1}. $name (${formatNumberClean(row.qty)} × ₹${formatNumberClean(row.rate)}) = ${formatCurrency(row.amount)}")
    }
    sb.appendLine("--------------------------------")
    sb.appendLine("Subtotal: ${formatCurrency(bill.subtotal)}")
    if (bill.discount > 0.0) sb.appendLine("Discount: ${formatCurrency(bill.discount)}")
    if (bill.gstPercent > 0.0) sb.appendLine("GST (${formatNumberClean(bill.gstPercent)}%): ${formatCurrency(bill.gstAmount)}")
    sb.appendLine("*Grand Total: ${formatCurrency(bill.grandTotal)}*")
    sb.appendLine("")
    sb.appendLine("Thank you for shopping with Kashmi Electric Store!")
    return sb.toString()
}

/**
 * Opens WhatsApp with the formatted bill text; returns false if WhatsApp was unavailable
 * and the system share sheet was opened instead.
 */
fun shareBillOnWhatsApp(context: Context, bill: BillData): Boolean {
    val message = buildWhatsAppBillMessage(bill)
    val digits = bill.custMob.filter { it.isDigit() }
    val normalizedPhone = when {
        digits.length == 10 -> "91$digits"
        digits.length in 11..15 -> digits
        else -> null
    }

    if (normalizedPhone != null) {
        try {
            val encoded = URLEncoder.encode(message, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalizedPhone?text=$encoded"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Fall through to generic share sheet
        }
    }

    val waIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, message)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(waIntent)
        true
    } catch (_: ActivityNotFoundException) {
        val shareIntent = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            },
            "Share Bill"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(shareIntent)
        false
    }
}
