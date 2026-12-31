package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ScanUiState
import com.example.data.ScannedBillResult
import com.example.data.formatCurrency
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.KashmiDanger
import com.example.ui.theme.KashmiDangerBg
import com.example.ui.theme.KashmiMuted
import com.example.ui.theme.KashmiPrimary
import com.example.ui.theme.KashmiSurfaceSoft
import com.example.ui.theme.KashmiWhatsApp

@Composable
fun ScanResultDialog(
    state: ScanUiState,
    onApply: (ScannedBillResult) -> Unit,
    onDismiss: () -> Unit
) {
    when (state) {
        ScanUiState.Idle -> Unit
        ScanUiState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.dialog_scan_title)) },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = KashmiPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Scanning electrical bill image…",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.dialog_cancel), color = KashmiMuted)
                    }
                }
            )
        }

        is ScanUiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = KashmiDanger)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.dialog_scan_title))
                    }
                },
                text = {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KashmiDanger
                    )
                },
                confirmButton = {
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("scan_error_close_button")) {
                        Text(stringResource(R.string.dialog_dismiss), color = KashmiPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        is ScanUiState.Success -> {
            val res = state.result
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.dialog_scan_title), color = KashmiPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (res.cancelled) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = KashmiDangerBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = KashmiDanger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.msg_scan_cancelled_warning),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = KashmiDanger
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = KashmiSurfaceSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ScanDetailRow(
                                    label = stringResource(R.string.dialog_scan_bill_no),
                                    value = res.billNo.ifBlank { "-" }
                                )
                                ScanDetailRow(
                                    label = stringResource(R.string.dialog_scan_amount),
                                    value = formatCurrency(res.amount)
                                )
                                ScanDetailRow(
                                    label = stringResource(R.string.dialog_scan_nug),
                                    value = res.nug.toString()
                                )
                                ScanDetailRow(
                                    label = stringResource(R.string.dialog_scan_hsn),
                                    value = if (res.hsnCodes.isNotEmpty()) res.hsnCodes.joinToString(", ") else "-"
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.dialog_scan_status),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KashmiMuted
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .background(
                                                if (res.cancelled) KashmiDangerBg else Color(0xFFDCFCE7),
                                                RoundedCornerShape(999.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (res.cancelled) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = if (res.cancelled) KashmiDanger else KashmiWhatsApp,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (res.cancelled) {
                                                stringResource(R.string.dialog_scan_status_cancelled)
                                            } else {
                                                stringResource(R.string.dialog_scan_status_valid)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (res.cancelled) KashmiDanger else KashmiWhatsApp
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onApply(res) },
                        colors = ButtonDefaults.buttonColors(containerColor = KashmiPrimary),
                        modifier = Modifier.testTag("apply_scan_button")
                    ) {
                        Text(stringResource(R.string.dialog_apply_to_bill))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.dialog_dismiss), color = KashmiMuted)
                    }
                }
            )
        }
    }
}

@Composable
private fun ScanDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = KashmiMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
