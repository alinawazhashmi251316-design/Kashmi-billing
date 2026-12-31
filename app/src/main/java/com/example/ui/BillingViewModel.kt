package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BillScannerRepository
import com.example.data.AppDatabase
import com.example.data.AppTab
import com.example.data.BillData
import com.example.data.BillJsonCodec
import com.example.data.BillRow
import com.example.data.BillingRepository
import com.example.data.PaperSize
import com.example.data.PresetItem
import com.example.data.SavedBill
import com.example.data.ScanUiState
import com.example.data.ScannedBillResult
import com.example.data.formatNumberClean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "BillingViewModel"

class BillingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BillingRepository(AppDatabase.getInstance(application).billingDao())
    private val scannerRepository = BillScannerRepository()

    private val _currentTab = MutableStateFlow(AppTab.BILL)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _bill = MutableStateFlow(BillData())
    val bill: StateFlow<BillData> = _bill.asStateFlow()

    private val _draftSaved = MutableStateFlow(true)
    val draftSaved: StateFlow<Boolean> = _draftSaved.asStateFlow()

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    val savedBills: StateFlow<List<SavedBill>> = repository.bills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val presetItems: StateFlow<List<PresetItem>> = repository.presets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var saveDraftJob: Job? = null

    init {
        viewModelScope.launch {
            val storedDraft = repository.draft.first()
            if (storedDraft != null) {
                _bill.value = storedDraft
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun updateCustomerName(value: String) = mutateBill { it.copy(custName = value) }

    fun updateBillDate(value: String) = mutateBill { it.copy(billDate = value) }

    fun updateBillNo(value: String) = mutateBill { it.copy(billNo = value) }

    fun updateCustomerMobile(value: String) = mutateBill { it.copy(custMob = value) }

    fun updateDiscount(value: String) = mutateBill { it.copy(discountText = sanitizeNumeric(value)) }

    fun updateGstPercent(value: String) = mutateBill { it.copy(gstPercentText = sanitizeNumeric(value)) }

    fun updatePaperSize(size: PaperSize) = mutateBill { it.copy(paperSize = size) }

    fun addRow(name: String = "", qtyText: String = "1", rateText: String = "") {
        mutateBill { current ->
            current.copy(rows = current.rows + BillRow(name = name, qtyText = qtyText, rateText = rateText))
        }
    }

    fun updateRowName(rowId: String, name: String) {
        mutateBill { current ->
            current.copy(rows = current.rows.map { if (it.id == rowId) it.copy(name = name) else it })
        }
    }

    fun updateRowQty(rowId: String, qtyText: String) {
        mutateBill { current ->
            current.copy(rows = current.rows.map { if (it.id == rowId) it.copy(qtyText = sanitizeNumeric(qtyText)) else it })
        }
    }

    fun updateRowRate(rowId: String, rateText: String) {
        mutateBill { current ->
            current.copy(rows = current.rows.map { if (it.id == rowId) it.copy(rateText = sanitizeNumeric(rateText)) else it })
        }
    }

    fun removeRow(rowId: String) {
        mutateBill { current ->
            val next = current.rows.filterNot { it.id == rowId }
            current.copy(rows = next.ifEmpty { listOf(BillRow()) })
        }
    }

    fun saveCurrentBillToHistory() {
        val current = _bill.value
        viewModelScope.launch {
            repository.saveBill(current)
            _events.emit("Bill saved to history")
        }
    }

    fun loadBill(saved: SavedBill) {
        _bill.value = saved.data
        scheduleDraftPersist(saved.data)
        _currentTab.value = AppTab.BILL
        viewModelScope.launch { _events.emit("Bill loaded") }
    }

    fun deleteBill(saved: SavedBill) {
        viewModelScope.launch {
            repository.deleteBill(saved.id)
            _events.emit("Bill deleted")
        }
    }

    fun startNewBill() {
        val fresh = BillData(paperSize = _bill.value.paperSize)
        _bill.value = fresh
        scheduleDraftPersist(fresh)
        viewModelScope.launch { _events.emit("New bill started") }
    }

    fun addPreset(name: String, rateText: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            viewModelScope.launch { _events.emit("Enter an item name first") }
            return false
        }
        val rate = rateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        viewModelScope.launch {
            repository.addPreset(trimmed, rate)
            _events.emit("Saved to quick items")
        }
        return true
    }

    fun deletePreset(item: PresetItem) {
        viewModelScope.launch {
            repository.deletePreset(item.id)
            _events.emit("Quick item removed")
        }
    }

    fun insertPresetIntoBill(item: PresetItem) {
        mutateBill { current ->
            val newRow = BillRow(
                name = item.name,
                qtyText = "1",
                rateText = formatNumberClean(item.rate)
            )
            // Replace single empty starter row if untouched, otherwise append
            val updatedRows = if (
                current.rows.size == 1 &&
                current.rows.first().name.isBlank() &&
                current.rows.first().rateText.isBlank()
            ) {
                listOf(newRow)
            } else {
                current.rows + newRow
            }
            current.copy(rows = updatedRows)
        }
        _currentTab.value = AppTab.BILL
        viewModelScope.launch { _events.emit("Added ${item.name} to bill") }
    }

    fun exportBackupJson(): String = BillJsonCodec.encodeBackup(savedBills.value, presetItems.value)

    fun writeBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = exportBackupJson()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output stream")
                }
                _events.emit("Backup exported")
            } catch (e: Exception) {
                Log.e(TAG, "Backup export failed", e)
                _events.emit("Backup failed: ${e.localizedMessage ?: "error"}")
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read backup file")
                }
                val decoded = BillJsonCodec.decodeBackup(json)
                repository.importBackup(decoded)
                _events.emit("Imported ${decoded.bills.size} bill(s) and ${decoded.presets.size} item(s)")
            } catch (e: Exception) {
                Log.e(TAG, "Backup import failed", e)
                _events.emit("Backup failed: ${e.localizedMessage ?: "invalid JSON"}")
            }
        }
    }

    fun scanBillImage(uri: Uri) {
        viewModelScope.launch {
            _scanState.value = ScanUiState.Loading
            try {
                val result = scannerRepository.scanBillImage(getApplication(), uri)
                _scanState.value = ScanUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Bill scan timed out", e)
                _scanState.value = ScanUiState.Error("Scan timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Bill scan failed", e)
                _scanState.value = ScanUiState.Error(e.localizedMessage ?: "Could not scan bill image.")
            }
        }
    }

    fun applyScanResult(result: ScannedBillResult) {
        mutateBill { current ->
            val updatedBillNo = if (result.billNo.isNotBlank()) result.billNo else current.billNo
            val descParts = buildList {
                add("Scanned Bill")
                if (result.billNo.isNotBlank()) add("#${result.billNo}")
                if (result.hsnCodes.isNotEmpty()) add("HSN: ${result.hsnCodes.joinToString(", ")}")
                if (result.nug > 0) add("Nug: ${result.nug}")
            }
            val updatedRows = if (result.amount > 0.0) {
                val scannedRow = BillRow(
                    name = descParts.joinToString(" • "),
                    qtyText = "1",
                    rateText = formatNumberClean(result.amount)
                )
                if (
                    current.rows.size == 1 &&
                    current.rows.first().name.isBlank() &&
                    current.rows.first().rateText.isBlank()
                ) {
                    listOf(scannedRow)
                } else {
                    current.rows + scannedRow
                }
            } else {
                current.rows
            }
            current.copy(billNo = updatedBillNo, rows = updatedRows)
        }
        _scanState.value = ScanUiState.Idle
        viewModelScope.launch { _events.emit("Scanned details applied to bill") }
    }

    fun dismissScanDialog() {
        _scanState.value = ScanUiState.Idle
    }

    private fun mutateBill(transform: (BillData) -> BillData) {
        _bill.update(transform)
        scheduleDraftPersist(_bill.value)
    }

    private fun scheduleDraftPersist(snapshot: BillData) {
        _draftSaved.value = false
        saveDraftJob?.cancel()
        saveDraftJob = viewModelScope.launch {
            delay(250L)
            repository.saveDraft(snapshot)
            _draftSaved.value = true
        }
    }

    private fun sanitizeNumeric(input: String): String {
        val cleaned = StringBuilder()
        var hasDot = false
        for (ch in input) {
            if (ch.isDigit()) {
                cleaned.append(ch)
            } else if (ch == '.' && !hasDot) {
                hasDot = true
                cleaned.append(ch)
            }
        }
        return cleaned.toString()
    }
}
