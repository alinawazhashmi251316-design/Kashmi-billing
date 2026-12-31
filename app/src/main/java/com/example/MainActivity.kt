package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.AppTab
import com.example.ui.BillScreen
import com.example.ui.BillingViewModel
import com.example.ui.HistoryScreen
import com.example.ui.ItemsScreen
import com.example.ui.ScanResultDialog
import com.example.ui.theme.KashmiBillingTheme
import com.example.ui.theme.KashmiIceBlue
import com.example.ui.theme.KashmiLine
import com.example.ui.theme.KashmiMuted
import com.example.ui.theme.KashmiPrimary
import com.example.ui.theme.KashmiPrimaryBright
import com.example.util.printBill
import com.example.util.shareBillOnWhatsApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: BillingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )

        setContent {
            KashmiBillingTheme {
                KashmiBillingApp(
                    activity = this,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun KashmiBillingApp(
    activity: ComponentActivity,
    viewModel: BillingViewModel
) {
    val context = LocalContext.current
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val bill by viewModel.bill.collectAsStateWithLifecycle()
    val draftSaved by viewModel.draftSaved.collectAsStateWithLifecycle()
    val savedBills by viewModel.savedBills.collectAsStateWithLifecycle()
    val presetItems by viewModel.presetItems.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Zero-permission Android Photo Picker for bill scanning
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.scanBillImage(uri)
        }
    }

    // Storage Access Framework JSON Backup export/import
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.writeBackupToUri(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    if (currentTab != AppTab.BILL) {
        BackHandler {
            viewModel.selectTab(AppTab.BILL)
        }
    }

    val waMissingMsg = stringResource(R.string.msg_whatsapp_missing)
    val printStartedMsg = stringResource(R.string.msg_print_started)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                KashmiTopAppBar(
                    draftSaved = draftSaved,
                    billCount = savedBills.size,
                    onBillsChipClick = { viewModel.selectTab(AppTab.HISTORY) }
                )
            },
            bottomBar = {
                if (!useRail) {
                    KashmiBottomNavigationBar(
                        currentTab = currentTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    KashmiNavigationRail(
                        currentTab = currentTab,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        AppTab.BILL -> BillScreen(
                            bill = bill,
                            onCustomerNameChange = viewModel::updateCustomerName,
                            onBillDateChange = viewModel::updateBillDate,
                            onBillNoChange = viewModel::updateBillNo,
                            onCustomerMobileChange = viewModel::updateCustomerMobile,
                            onRowNameChange = viewModel::updateRowName,
                            onRowQtyChange = viewModel::updateRowQty,
                            onRowRateChange = viewModel::updateRowRate,
                            onRemoveRow = viewModel::removeRow,
                            onAddRow = { viewModel.addRow() },
                            onDiscountChange = viewModel::updateDiscount,
                            onGstPercentChange = viewModel::updateGstPercent,
                            onPaperSizeChange = viewModel::updatePaperSize,
                            onSaveBill = viewModel::saveCurrentBillToHistory,
                            onPrintBill = {
                                printBill(activity, bill)
                                scope.launch { snackbarHostState.showSnackbar(printStartedMsg) }
                            },
                            onShareWhatsApp = {
                                val openedWa = shareBillOnWhatsApp(context, bill)
                                if (!openedWa) {
                                    scope.launch { snackbarHostState.showSnackbar(waMissingMsg) }
                                }
                            },
                            onNewBill = viewModel::startNewBill,
                            onScanBillClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )

                        AppTab.HISTORY -> HistoryScreen(
                            bills = savedBills,
                            onLoadBill = viewModel::loadBill,
                            onDeleteBill = viewModel::deleteBill,
                            onExportBackup = {
                                exportBackupLauncher.launch("kashmi_billing_backup.json")
                            },
                            onImportBackup = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }
                        )

                        AppTab.ITEMS -> ItemsScreen(
                            presets = presetItems,
                            onAddPreset = viewModel::addPreset,
                            onInsertPreset = viewModel::insertPresetIntoBill,
                            onDeletePreset = viewModel::deletePreset
                        )
                    }
                }
            }
        }
    }

    ScanResultDialog(
        state = scanState,
        onApply = viewModel::applyScanResult,
        onDismiss = viewModel::dismissScanDialog
    )
}

@Composable
private fun KashmiTopAppBar(
    draftSaved: Boolean,
    billCount: Int,
    onBillsChipClick: () -> Unit
) {
    Surface(
        shadowElevation = 4.dp,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(KashmiPrimary, KashmiPrimaryBright)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.store_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = if (draftSaved) {
                            stringResource(R.string.status_auto_saved)
                        } else {
                            stringResource(R.string.status_saving)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }

                Surface(
                    onClick = onBillsChipClick,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                    modifier = Modifier.testTag("bills_count_chip")
                ) {
                    Text(
                        text = stringResource(R.string.bills_chip_format, billCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KashmiBottomNavigationBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = KashmiLine, thickness = 1.dp)
        NavigationBar(
            containerColor = Color.White,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            AppTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = tabIcon(tab, selected),
                            contentDescription = tabLabel(tab)
                        )
                    },
                    label = {
                        Text(
                            text = tabLabel(tab),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = KashmiPrimary,
                        selectedTextColor = KashmiPrimary,
                        indicatorColor = KashmiIceBlue,
                        unselectedIconColor = KashmiMuted,
                        unselectedTextColor = KashmiMuted
                    ),
                    modifier = Modifier.testTag("nav_${tab.route}")
                )
            }
        }
    }
}

@Composable
private fun KashmiNavigationRail(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationRail(
        containerColor = Color.White,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        AppTab.entries.forEach { tab ->
            val selected = currentTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tabLabel(tab)
                    )
                },
                label = {
                    Text(
                        text = tabLabel(tab),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = KashmiPrimary,
                    selectedTextColor = KashmiPrimary,
                    indicatorColor = KashmiIceBlue,
                    unselectedIconColor = KashmiMuted,
                    unselectedTextColor = KashmiMuted
                ),
                modifier = Modifier.testTag("rail_${tab.route}")
            )
        }
    }
}

@Composable
private fun tabLabel(tab: AppTab): String = when (tab) {
    AppTab.BILL -> stringResource(R.string.nav_bill)
    AppTab.HISTORY -> stringResource(R.string.nav_history)
    AppTab.ITEMS -> stringResource(R.string.nav_items)
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.BILL -> if (selected) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong
    AppTab.HISTORY -> if (selected) Icons.Filled.History else Icons.Outlined.History
    AppTab.ITEMS -> if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
}
