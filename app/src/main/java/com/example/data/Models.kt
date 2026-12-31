package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max

enum class PaperSize(val code: String) {
    A4("a4"),
    THERMAL_80("thermal-80");

    companion object {
        fun fromCode(code: String?): PaperSize =
            entries.firstOrNull { it.code == code } ?: A4
    }
}

enum class AppTab(val route: String) {
    BILL("bill"),
    HISTORY("history"),
    ITEMS("items")
}

data class BillRow(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val qtyText: String = "1",
    val rateText: String = ""
) {
    val qty: Double
        get() = qtyText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val rate: Double
        get() = rateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val amount: Double
        get() = qty * rate
}

data class BillData(
    val custName: String = "",
    val billDate: String = todayIsoDate(),
    val billNo: String = "",
    val custMob: String = "",
    val rows: List<BillRow> = listOf(BillRow()),
    val discountText: String = "0",
    val gstPercentText: String = "0",
    val paperSize: PaperSize = PaperSize.A4
) {
    val subtotal: Double
        get() = rows.sumOf { it.amount }

    val discount: Double
        get() = max(0.0, discountText.toDoubleOrNull() ?: 0.0)

    val gstPercent: Double
        get() = (gstPercentText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)

    val taxable: Double
        get() = max(0.0, subtotal - discount)

    val gstAmount: Double
        get() = (taxable * gstPercent) / 100.0

    val grandTotal: Double
        get() = taxable + gstAmount
}

data class SavedBill(
    val id: Long,
    val savedAt: Long,
    val data: BillData
)

data class PresetItem(
    val id: Long,
    val name: String,
    val rate: Double
)

data class ScannedBillResult(
    val hsnCodes: List<String>,
    val billNo: String,
    val nug: Int,
    val amount: Double,
    val cancelled: Boolean
)

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Loading : ScanUiState
    data class Success(val result: ScannedBillResult) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

fun todayIsoDate(): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return formatter.format(Date())
}

fun formatNumberClean(value: Double): String {
    if (value == 0.0) return "0"
    val asLong = value.toLong()
    return if (value == asLong.toDouble()) asLong.toString() else String.format(Locale.US, "%.2f", value)
}

fun formatCurrency(value: Double): String =
    String.format(Locale.US, "₹ %.2f", value)

object BillJsonCodec {

    fun encodeBillData(bill: BillData): String {
        val obj = JSONObject()
        obj.put("custName", bill.custName)
        obj.put("billDate", bill.billDate)
        obj.put("billNo", bill.billNo)
        obj.put("custMob", bill.custMob)
        obj.put("discount", bill.discount)
        obj.put("gstPercent", bill.gstPercent)
        obj.put("subtotal", bill.subtotal)
        obj.put("gstAmount", bill.gstAmount)
        obj.put("grandTotal", bill.grandTotal)
        obj.put("paperSize", bill.paperSize.code)
        val rowsArr = JSONArray()
        for (row in bill.rows) {
            rowsArr.put(
                JSONObject().apply {
                    put("name", row.name)
                    put("qty", row.qty)
                    put("rate", row.rate)
                }
            )
        }
        obj.put("rows", rowsArr)
        return obj.toString()
    }

    fun decodeBillData(jsonStr: String): BillData {
        val obj = JSONObject(jsonStr)
        val rowsArr = obj.optJSONArray("rows") ?: JSONArray()
        val rows = buildList {
            for (i in 0 until rowsArr.length()) {
                val r = rowsArr.optJSONObject(i) ?: continue
                val qtyVal = r.optDouble("qty", 1.0).let { if (it.isNaN()) 1.0 else it }
                val rateVal = r.optDouble("rate", Double.NaN)
                add(
                    BillRow(
                        name = r.optString("name", ""),
                        qtyText = formatNumberClean(qtyVal),
                        rateText = if (rateVal.isNaN() || rateVal == 0.0) "" else formatNumberClean(rateVal)
                    )
                )
            }
        }.ifEmpty { listOf(BillRow()) }

        val disc = obj.optDouble("discount", 0.0).let { if (it.isNaN()) 0.0 else it }
        val gst = obj.optDouble("gstPercent", 0.0).let { if (it.isNaN()) 0.0 else it }
        return BillData(
            custName = obj.optString("custName", ""),
            billDate = obj.optString("billDate", "").ifBlank { todayIsoDate() },
            billNo = obj.optString("billNo", ""),
            custMob = obj.optString("custMob", ""),
            rows = rows,
            discountText = formatNumberClean(disc),
            gstPercentText = formatNumberClean(gst),
            paperSize = PaperSize.fromCode(obj.optString("paperSize", PaperSize.A4.code))
        )
    }

    fun encodeBackup(bills: List<SavedBill>, presets: List<PresetItem>): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())

        val billsArr = JSONArray()
        for (bill in bills) {
            val bObj = JSONObject(encodeBillData(bill.data))
            bObj.put("savedAt", bill.savedAt)
            billsArr.put(bObj)
        }
        root.put("bills", billsArr)

        val presetsArr = JSONArray()
        for (preset in presets) {
            presetsArr.put(
                JSONObject().apply {
                    put("name", preset.name)
                    put("rate", preset.rate)
                }
            )
        }
        root.put("presets", presetsArr)
        return root.toString(2)
    }

    data class DecodedBackup(
        val bills: List<SavedBill>,
        val presets: List<PresetItem>
    )

    fun decodeBackup(jsonStr: String): DecodedBackup {
        val root = JSONObject(jsonStr)
        val billsArr = root.optJSONArray("bills") ?: JSONArray()
        val bills = buildList {
            for (i in 0 until billsArr.length()) {
                val bObj = billsArr.optJSONObject(i) ?: continue
                val savedAt = bObj.optLong("savedAt", System.currentTimeMillis() - i)
                add(
                    SavedBill(
                        id = 0L,
                        savedAt = savedAt,
                        data = decodeBillData(bObj.toString())
                    )
                )
            }
        }

        val presetsArr = root.optJSONArray("presets") ?: JSONArray()
        val presets = buildList {
            for (i in 0 until presetsArr.length()) {
                val pObj = presetsArr.optJSONObject(i) ?: continue
                val name = pObj.optString("name", "").trim()
                val rate = pObj.optDouble("rate", 0.0).let { if (it.isNaN()) 0.0 else max(0.0, it) }
                if (name.isNotEmpty()) {
                    add(PresetItem(id = 0L, name = name, rate = rate))
                }
            }
        }
        return DecodedBackup(bills = bills, presets = presets)
    }
}
