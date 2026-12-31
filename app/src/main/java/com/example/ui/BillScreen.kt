package com.example.ui

import android.app.DatePickerDialog
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BillData
import com.example.data.BillRow
import com.example.data.PaperSize
import com.example.data.formatCurrency
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KashmiAccentTeal
import com.example.ui.theme.KashmiBodySlate
import com.example.ui.theme.KashmiDanger
import com.example.ui.theme.KashmiDangerBg
import com.example.ui.theme.KashmiIceBlue
import com.example.ui.theme.KashmiIceBorder
import com.example.ui.theme.KashmiLine
import com.example.ui.theme.KashmiMuted
import com.example.ui.theme.KashmiNeutralButton
import com.example.ui.theme.KashmiPrimary
import com.example.ui.theme.KashmiPrimaryBright
import com.example.ui.theme.KashmiSaveBlue
import com.example.ui.theme.KashmiSubtleLine
import com.example.ui.theme.KashmiSurfaceSoft
import com.example.ui.theme.KashmiWhatsApp
import com.example.ui.theme.NotoNastaliqUrdu
import java.util.Calendar
import java.util.Locale

@Composable
fun BillScreen(
    bill: BillData,
    onCustomerNameChange: (String) -> Unit,
    onBillDateChange: (String) -> Unit,
    onBillNoChange: (String) -> Unit,
    onCustomerMobileChange: (String) -> Unit,
    onRowNameChange: (String, String) -> Unit,
    onRowQtyChange: (String, String) -> Unit,
    onRowRateChange: (String, String) -> Unit,
    onRemoveRow: (String) -> Unit,
    onAddRow: () -> Unit,
    onDiscountChange: (String) -> Unit,
    onGstPercentChange: (String) -> Unit,
    onPaperSizeChange: (PaperSize) -> Unit,
    onSaveBill: () -> Unit,
    onPrintBill: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onNewBill: () -> Unit,
    onScanBillClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showNewBillConfirm by remember { mutableStateOf(false) }

    val openDatePicker = {
        val parts = bill.billDate.split("-")
        val cal = Calendar.getInstance()
        val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull()?.minus(1)) ?: cal.get(Calendar.MONTH)
        val day = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, y, m, d ->
            onBillDateChange(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
        }, year, month, day).show()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .animateContentSize()
                ) {
                    ShopHeaderBlock()

                    Spacer(modifier = Modifier.height(14.dp))

                    // Customer & Invoice metadata 2-column grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LabeledField(
                            label = stringResource(R.string.label_customer_name),
                            value = bill.custName,
                            placeholder = stringResource(R.string.hint_customer_name),
                            onValueChange = onCustomerNameChange,
                            testTag = "customer_name_input",
                            modifier = Modifier.weight(1f)
                        )
                        DatePickerField(
                            label = stringResource(R.string.label_date),
                            value = bill.billDate,
                            onClick = openDatePicker,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LabeledField(
                            label = stringResource(R.string.label_bill_no),
                            value = bill.billNo,
                            placeholder = stringResource(R.string.hint_bill_no),
                            onValueChange = onBillNoChange,
                            testTag = "bill_no_input",
                            modifier = Modifier.weight(1f)
                        )
                        LabeledField(
                            label = stringResource(R.string.label_customer_mobile),
                            value = bill.custMob,
                            placeholder = stringResource(R.string.hint_optional),
                            onValueChange = onCustomerMobileChange,
                            keyboardType = KeyboardType.Phone,
                            testTag = "customer_mobile_input",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bill image scanner (preserved from src/index.js POST /scan)
                    OutlinedButton(
                        onClick = onScanBillClick,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KashmiIceBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KashmiIceBlue,
                            contentColor = KashmiPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("scan_bill_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DocumentScanner,
                            contentDescription = stringResource(R.string.cd_scan_bill_image),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_scan_bill),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Items Table
                    ItemsTableSection(
                        rows = bill.rows,
                        onRowNameChange = onRowNameChange,
                        onRowQtyChange = onRowQtyChange,
                        onRowRateChange = onRowRateChange,
                        onRemoveRow = onRemoveRow
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Totals Box (right-aligned on wide screens)
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        TotalsCard(
                            bill = bill,
                            onDiscountChange = onDiscountChange,
                            onGstPercentChange = onGstPercentChange
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Digital Urdu Signature
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        UrduSignatureCard()
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Print Format selector
                    PrintFormatSelector(
                        selected = bill.paperSize,
                        onSelect = onPaperSizeChange
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action Button Grid (faithful colors & order)
                    ActionButtonsGrid(
                        onAddItem = onAddRow,
                        onSaveBill = onSaveBill,
                        onPrintBill = onPrintBill,
                        onShareWhatsApp = onShareWhatsApp,
                        onNewBill = { showNewBillConfirm = true }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Dashed footer separator
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                    ) {
                        drawLine(
                            color = KashmiLine,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.print_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = KashmiMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showNewBillConfirm) {
        AlertDialog(
            onDismissRequest = { showNewBillConfirm = false },
            title = { Text(stringResource(R.string.dialog_new_bill_title)) },
            text = { Text(stringResource(R.string.dialog_new_bill_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNewBillConfirm = false
                        onNewBill()
                    },
                    modifier = Modifier.testTag("confirm_new_bill_button")
                ) {
                    Text(stringResource(R.string.dialog_confirm), color = KashmiPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewBillConfirm = false }) {
                    Text(stringResource(R.string.dialog_cancel), color = KashmiMuted)
                }
            }
        )
    }
}

@Composable
private fun ShopHeaderBlock() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.store_header_name),
            style = MaterialTheme.typography.headlineSmall,
            color = KashmiPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(horizontalArrangement = Arrangement.Center) {
            Text(
                text = "${stringResource(R.string.store_prop_label)} ",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = KashmiBodySlate
            )
            Text(
                text = stringResource(R.string.store_prop_name),
                style = MaterialTheme.typography.bodyMedium,
                color = KashmiBodySlate
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.store_address),
            style = MaterialTheme.typography.bodyMedium,
            color = KashmiBodySlate,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(horizontalArrangement = Arrangement.Center) {
            Text(
                text = "${stringResource(R.string.store_mob_label)} ",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = KashmiBodySlate
            )
            Text(
                text = stringResource(R.string.store_mob_numbers),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono, fontSize = 12.sp),
                color = KashmiBodySlate
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(thickness = 2.dp, color = KashmiPrimary)
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = KashmiMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = KashmiMuted.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(9.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = KashmiPrimaryBright,
                unfocusedBorderColor = KashmiLine,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            textStyle = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun DatePickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = KashmiMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, KashmiLine),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(9.dp))
                .clickable(onClick = onClick)
                .testTag("bill_date_input")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono, fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Filled.CalendarToday,
                    contentDescription = stringResource(R.string.cd_pick_date),
                    tint = KashmiPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ItemsTableSection(
    rows: List<BillRow>,
    onRowNameChange: (String, String) -> Unit,
    onRowQtyChange: (String, String) -> Unit,
    onRowRateChange: (String, String) -> Unit,
    onRemoveRow: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, KashmiLine),
        color = Color.White,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Navy Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KashmiPrimary)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.section_items),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.items_count_format, rows.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            rows.forEachIndexed { index, row ->
                if (index > 0) {
                    HorizontalDivider(color = KashmiSubtleLine, thickness = 1.dp)
                }
                BillItemRowCard(
                    index = index,
                    row = row,
                    onNameChange = { onRowNameChange(row.id, it) },
                    onQtyChange = { onRowQtyChange(row.id, it) },
                    onRateChange = { onRowRateChange(row.id, it) },
                    onRemove = { onRemoveRow(row.id) }
                )
            }
        }
    }
}

@Composable
private fun BillItemRowCard(
    index: Int,
    row: BillRow,
    onNameChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onRateChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = row.name,
                onValueChange = onNameChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.hint_item_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = KashmiMuted.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(7.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KashmiPrimaryBright,
                    unfocusedBorderColor = KashmiLine
                ),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .testTag("item_name_input_$index")
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_item_button_$index")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(KashmiDangerBg)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_remove_item),
                        tint = KashmiDanger,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactNumericField(
                label = stringResource(R.string.col_qty),
                value = row.qtyText,
                onValueChange = onQtyChange,
                testTag = "item_qty_input_$index",
                modifier = Modifier.weight(0.85f)
            )
            CompactNumericField(
                label = stringResource(R.string.col_rate),
                value = row.rateText,
                placeholder = "0",
                onValueChange = onRateChange,
                testTag = "item_rate_input_$index",
                modifier = Modifier.weight(1.1f)
            )
            Column(
                modifier = Modifier.weight(1.05f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = stringResource(R.string.col_amount),
                    style = MaterialTheme.typography.labelSmall,
                    color = KashmiMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = String.format(Locale.US, "₹ %.2f", row.amount),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    ),
                    color = KashmiPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactNumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    placeholder: String = ""
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KashmiMuted
        )
        Spacer(modifier = Modifier.height(3.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (placeholder.isNotEmpty()) {
                { Text(placeholder, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono)) }
            } else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(7.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = KashmiPrimaryBright,
                unfocusedBorderColor = KashmiLine
            ),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMono,
                textAlign = TextAlign.End
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun TotalsCard(
    bill: BillData,
    onDiscountChange: (String) -> Unit,
    onGstPercentChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = KashmiSurfaceSoft,
        border = BorderStroke(1.dp, KashmiSubtleLine),
        modifier = Modifier.widthIn(min = 240.dp, max = 340.dp).fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            TotalDisplayRow(
                label = stringResource(R.string.label_subtotal),
                value = formatCurrency(bill.subtotal)
            )
            Spacer(modifier = Modifier.height(6.dp))
            TotalInputRow(
                label = stringResource(R.string.label_discount),
                value = bill.discountText,
                onValueChange = onDiscountChange,
                testTag = "discount_input"
            )
            Spacer(modifier = Modifier.height(6.dp))
            TotalInputRow(
                label = stringResource(R.string.label_gst_percent),
                value = bill.gstPercentText,
                onValueChange = onGstPercentChange,
                testTag = "gst_percent_input"
            )
            Spacer(modifier = Modifier.height(6.dp))
            TotalDisplayRow(
                label = stringResource(R.string.label_gst_amount),
                value = formatCurrency(bill.gstAmount)
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(thickness = 2.dp, color = KashmiPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_grand_total),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = KashmiPrimary
                )
                Text(
                    text = formatCurrency(bill.grandTotal),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KashmiPrimary,
                    modifier = Modifier.testTag("grand_total_text")
                )
            }
        }
    }
}

@Composable
private fun TotalDisplayRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = KashmiBodySlate
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TotalInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = KashmiBodySlate
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = KashmiPrimaryBright,
                unfocusedBorderColor = KashmiLine,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMono,
                textAlign = TextAlign.End
            ),
            modifier = Modifier
                .width(108.dp)
                .testTag(testTag)
        )
    }
}

@Composable
private fun UrduSignatureCard() {
    Box(
        modifier = Modifier
            .widthIn(min = 230.dp, max = 265.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFF8FBFF), KashmiIceBlue)
                )
            )
            .padding(1.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, KashmiIceBorder),
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = KashmiIceBorder
                ) {
                    Text(
                        text = stringResource(R.string.sig_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = KashmiPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.sig_urdu_name),
                    fontFamily = NotoNastaliqUrdu,
                    fontSize = 26.sp,
                    lineHeight = 42.sp,
                    color = KashmiPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.rotate(-2f)
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                ) {
                    val path = Path().apply {
                        moveTo(size.width * 0.05f, size.height * 0.68f)
                        cubicTo(
                            size.width * 0.25f, size.height * 0.15f,
                            size.width * 0.52f, size.height * 0.95f,
                            size.width * 0.95f, size.height * 0.45f
                        )
                    }
                    drawPath(
                        path = path,
                        color = KashmiPrimary.copy(alpha = 0.65f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                HorizontalDivider(thickness = 1.5.dp, color = KashmiPrimary)
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = stringResource(R.string.sig_caption),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = KashmiBodySlate,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PrintFormatSelector(
    selected: PaperSize,
    onSelect: (PaperSize) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.label_print_format),
            style = MaterialTheme.typography.labelMedium,
            color = KashmiMuted
        )
        FilterChip(
            selected = selected == PaperSize.A4,
            onClick = { onSelect(PaperSize.A4) },
            label = { Text(stringResource(R.string.format_a4)) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = KashmiIceBlue,
                selectedLabelColor = KashmiPrimary
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("format_a4_chip")
        )
        FilterChip(
            selected = selected == PaperSize.THERMAL_80,
            onClick = { onSelect(PaperSize.THERMAL_80) },
            label = { Text(stringResource(R.string.format_thermal_80)) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = KashmiIceBlue,
                selectedLabelColor = KashmiPrimary
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("format_thermal_chip")
        )
    }
}

@Composable
private fun ActionButtonsGrid(
    onAddItem: () -> Unit,
    onSaveBill: () -> Unit,
    onPrintBill: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onNewBill: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            BillActionButton(
                text = stringResource(R.string.btn_add_item),
                icon = Icons.Filled.Add,
                containerColor = KashmiAccentTeal,
                onClick = onAddItem,
                testTag = "add_item_button",
                modifier = Modifier.weight(1f)
            )
            BillActionButton(
                text = stringResource(R.string.btn_save_bill),
                icon = Icons.Filled.Save,
                containerColor = KashmiSaveBlue,
                onClick = onSaveBill,
                testTag = "save_bill_button",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            BillActionButton(
                text = stringResource(R.string.btn_print_pdf),
                icon = Icons.Filled.Print,
                containerColor = KashmiPrimary,
                onClick = onPrintBill,
                testTag = "print_bill_button",
                modifier = Modifier.weight(1f)
            )
            BillActionButton(
                text = stringResource(R.string.btn_whatsapp),
                icon = Icons.Filled.Share,
                containerColor = KashmiWhatsApp,
                onClick = onShareWhatsApp,
                testTag = "whatsapp_button",
                modifier = Modifier.weight(1f)
            )
        }
        BillActionButton(
            text = stringResource(R.string.btn_new_bill),
            icon = Icons.Filled.NoteAdd,
            containerColor = KashmiNeutralButton,
            onClick = onNewBill,
            testTag = "new_bill_button",
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BillActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
