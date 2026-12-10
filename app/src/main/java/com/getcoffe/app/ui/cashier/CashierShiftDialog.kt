package com.getcoffe.app.ui.cashier

import androidx.compose.foundation.text.KeyboardOptions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.getcoffe.app.data.cashier.CashierShift
import com.getcoffe.app.data.cashier.CashierShiftCloseResult
import com.getcoffe.app.data.cashier.CashierShiftRepository
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CashierShiftDialog(
    outletId: String,
    cashierId: String,
    onDismiss: () -> Unit,
    onShiftChanged: () -> Unit
) {
    var activeShift by remember { mutableStateOf<CashierShift?>(null) }
    var openingCash by remember { mutableStateOf("") }
    var closingCash by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var closeResult by remember {
        mutableStateOf<CashierShiftCloseResult?>(null)
    }
    val scope = rememberCoroutineScope()

    LaunchedEffect(outletId, cashierId) {
        loading = true
        error = null
        try {
            activeShift = CashierShiftRepository.getActiveShift(
                outletId = outletId,
                cashierId = cashierId
            )
        } catch (exception: Exception) {
            error = exception.message ?: "Gagal memuat shift kasir."
        } finally {
            loading = false
        }
    }

    val formatter = remember {
        NumberFormat.getCurrencyInstance(Locale("id", "ID"))
    }

    fun parseAmount(value: String): Double? {
        return value.trim()
            .replace(",", ".")
            .toDoubleOrNull()
            ?.takeIf { it >= 0 }
    }

    AlertDialog(
        onDismissRequest = {
            if (!saving) onDismiss()
        },
        title = {
            Text(
                if (closeResult != null) "Rekap Shift Kasir"
                else "Shift Kasir"
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator()
                } else if (closeResult != null) {
                    val result = closeResult!!
                    Text("Modal awal: ${formatter.format(result.openingCash)}")
                    Text("Kas seharusnya: ${formatter.format(result.expectedCash)}")
                    Text("Kas aktual: ${formatter.format(result.closingCash)}")
                    Text(
                        "Selisih: ${formatter.format(result.difference)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        if (result.difference > 0) "Kas lebih"
                        else if (result.difference < 0) "Kas kurang"
                        else "Kas sesuai"
                    )
                } else if (activeShift == null) {
                    Text("Belum ada shift aktif.")
                    OutlinedTextField(
                        value = openingCash,
                        onValueChange = {
                            openingCash = it.filter { char ->
                                char.isDigit() || char == '.' || char == ','
                            }
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Modal awal") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        )
                    )
                } else {
                    Text("Shift sedang aktif.")
                    Text(
                        "Modal awal: ${
                            formatter.format(activeShift!!.openingCash)
                        }"
                    )
                    Text("Dibuka: ${activeShift!!.openedAt.replace("T", " ").take(16)}")
                    OutlinedTextField(
                        value = closingCash,
                        onValueChange = {
                            closingCash = it.filter { char ->
                                char.isDigit() || char == '.' || char == ','
                            }
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Kas aktual saat tutup") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        )
                    )
                }

                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            when {
                loading -> Unit
                closeResult != null -> {
                    Button(onClick = {
                        onShiftChanged()
                        onDismiss()
                    }) {
                        Text("Selesai")
                    }
                }
                activeShift == null -> {
                    Button(
                        enabled = !saving && parseAmount(openingCash) != null,
                        onClick = {
                            val amount = parseAmount(openingCash) ?: return@Button
                            saving = true
                            error = null
                            scope.launch {
                                try {
                                    activeShift = CashierShiftRepository.openShift(
                                        outletId,
                                        amount
                                    )
                                    onShiftChanged()
                                } catch (exception: Exception) {
                                    error = exception.message
                                        ?: "Gagal membuka shift."
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    ) {
                        if (saving) CircularProgressIndicator()
                        else Text("Buka Shift")
                    }
                }
                else -> {
                    Button(
                        enabled = !saving && parseAmount(closingCash) != null,
                        onClick = {
                            val amount = parseAmount(closingCash) ?: return@Button
                            val shift = activeShift ?: return@Button
                            saving = true
                            error = null
                            scope.launch {
                                try {
                                    closeResult = CashierShiftRepository.closeShift(
                                        shift.id,
                                        amount
                                    )
                                    activeShift = null
                                    onShiftChanged()
                                } catch (exception: Exception) {
                                    error = exception.message
                                        ?: "Gagal menutup shift."
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    ) {
                        if (saving) CircularProgressIndicator()
                        else Text("Tutup Shift dan Rekap")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !saving,
                onClick = onDismiss
            ) {
                Text("Tutup")
            }
        }
    )
}
