package com.getcoffe.app.ui.cashier

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.getcoffe.app.data.cashier.CashierOrder
import com.getcoffe.app.data.cashier.CashierOrdersRepository
import com.getcoffe.app.data.cashier.CashierPaymentRepository
import com.getcoffe.app.ui.cashier.CashierShiftDialog
import com.getcoffe.app.ui.theme.Espresso
import com.getcoffe.app.ui.theme.GetcoffeCard
import com.getcoffe.app.ui.theme.Taupe
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CashierOrdersScreen(
    outletId: String,
    cashierId: String,
    role: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var orders by remember {
        mutableStateOf<List<CashierOrder>>(emptyList())
    }
    var loading by remember {
        mutableStateOf(true)
    }
    var error by remember {
        mutableStateOf<String?>(null)
    }
    var reloadKey by remember {
        mutableStateOf(0)
    }
    var searchQuery by remember {
        mutableStateOf("")
    }
    var selectedPaymentStatus by remember {
        mutableStateOf<String?>(null)
    }
    var selectedTable by remember {
        mutableStateOf<String?>(null)
    }
    var tableMenuExpanded by remember {
        mutableStateOf(false)
    }

    var selectedOrder by remember {
        mutableStateOf<CashierOrder?>(null)
    }
    var selectedVoidOrder by remember {
        mutableStateOf<CashierOrder?>(null)
    }
    var voidReason by remember { mutableStateOf("") }
    var voidLoading by remember { mutableStateOf(false) }
    var voidError by remember { mutableStateOf<String?>(null) }

    var paymentMethod by remember {
        mutableStateOf("cash")
    }
    var cashReceived by remember {
        mutableStateOf("")
    }
    var paymentLoading by remember {
        mutableStateOf(false)
    }
    var paymentError by remember {
        mutableStateOf<String?>(null)
    }
    var successMessage by remember {
        mutableStateOf<String?>(null)
    }

    var showShiftDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    LaunchedEffect(outletId, reloadKey) {
        loading = true
        error = null

        try {
            orders = CashierOrdersRepository.getOrders(outletId)
        } catch (exception: Exception) {
            orders = emptyList()
            error = exception.message
                ?: "Gagal memuat daftar pesanan."
        } finally {
            loading = false
        }
    }

    val tableOptions = orders
        .map { it.tableName }
        .distinct()
        .sorted()

    val visibleOrders = orders.filter { order ->
        val query = searchQuery.trim()

        val matchesSearch = query.isEmpty() ||
            order.orderNumber.toString().contains(query, ignoreCase = true) ||
            order.tableName.contains(query, ignoreCase = true)

        val matchesPayment = selectedPaymentStatus == null ||
            order.paymentStatus == selectedPaymentStatus

        val matchesTable = selectedTable == null ||
            order.tableName == selectedTable

        matchesSearch && matchesPayment && matchesTable
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daftar Pesanan",
                style = MaterialTheme.typography.headlineSmall,
                color = Espresso
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (role.lowercase() in setOf("owner", "manager", "cashier")) {
                    TextButton(onClick = { showShiftDialog = true }) {
                        Text("Shift Kasir")
                    }
                }
                TextButton(onClick = onBack) {
                    Text("Buat Pesanan")
                }
            }
        }

        successMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.primary
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Cari pesanan atau nomor meja") },
            placeholder = { Text("Contoh: 102 atau Meja 1") }
        )

        Text(
            text = "Status pembayaran",
            style = MaterialTheme.typography.titleSmall,
            color = Taupe
        )

        Row(
            modifier = Modifier.horizontalScroll(
                rememberScrollState()
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val paymentFilters = listOf(
                null to "Semua",
                "unpaid" to "Belum dibayar",
                "pending" to "Menunggu",
                "paid" to "Lunas",
                "failed" to "Gagal",
                "refunded" to "Dikembalikan"
            )

            paymentFilters.forEach { (status, label) ->
                FilterChip(
                    selected = selectedPaymentStatus == status,
                    onClick = {
                        selectedPaymentStatus = status
                    },
                    label = { Text(label) }
                )
            }
        }

        Text(
            text = "Meja",
            style = MaterialTheme.typography.titleSmall,
            color = Taupe
        )

        Column {
            Button(
                onClick = {
                    tableMenuExpanded = true
                }
            ) {
                Text(selectedTable ?: "Semua meja")
            }

            DropdownMenu(
                expanded = tableMenuExpanded,
                onDismissRequest = {
                    tableMenuExpanded = false
                }
            ) {
                DropdownMenuItem(
                    text = { Text("Semua meja") },
                    onClick = {
                        selectedTable = null
                        tableMenuExpanded = false
                    }
                )

                tableOptions.forEach { table ->
                    DropdownMenuItem(
                        text = { Text(table) },
                        onClick = {
                            selectedTable = table
                            tableMenuExpanded = false
                        }
                    )
                }
            }
        }

        when {
            loading -> {
                CircularProgressIndicator(color = Espresso)
            }

            error != null -> {
                Text(
                    text = error ?: "Gagal memuat pesanan.",
                    color = MaterialTheme.colorScheme.error
                )

                Button(onClick = { reloadKey++ }) {
                    Text("Coba lagi")
                }
            }

            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${visibleOrders.size} pesanan ditemukan",
                        style = MaterialTheme.typography.bodySmall,
                        color = Taupe
                    )

                    TextButton(
                        onClick = {
                            searchQuery = ""
                            selectedPaymentStatus = null
                            selectedTable = null
                            successMessage = null
                            reloadKey++
                        }
                    ) {
                        Text("Reset filter")
                    }
                }

                if (visibleOrders.isEmpty()) {
                    GetcoffeCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (orders.isEmpty()) {
                                "Belum ada pesanan."
                            } else {
                                "Pesanan tidak ditemukan."
                            },
                            color = Taupe
                        )

                        if (orders.isEmpty()) {
                            Button(onClick = { reloadKey++ }) {
                                Text("Muat ulang")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = visibleOrders,
                            key = { it.id }
                        ) { order ->
                            GetcoffeCard(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Pesanan #${order.orderNumber}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Espresso
                                    )

                                    Text(
                                        text = orderStatusLabel(order.status),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Taupe
                                    )
                                }

                                Text(
                                    text = order.tableName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Espresso
                                )

                                Text(
                                    text = "Pembayaran: ${
                                        paymentStatusLabel(order.paymentStatus)
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Taupe
                                )

                                Text(
                                    text = formatOrderPrice(order.totalAmount),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Espresso
                                )

                                Text(
                                    text = "Dibuat: ${
                                        order.createdAt.replace("T", " ").take(16)
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Taupe
                                )

                                if (
                                    role.lowercase() in setOf("owner", "manager", "cashier") &&
                                    order.status in setOf("draft", "awaiting_payment", "paid", "new")
                                ) {
                                    Button(
                                        onClick = {
                                            selectedVoidOrder = order
                                            voidReason = ""
                                            voidError = null
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Void Pesanan")
                                    }
                                }

                                if (
                                    order.status != "cancelled" &&
                                    order.paymentStatus in
                                    listOf("unpaid", "pending", "failed")
                                ) {
                                    Button(
                                        onClick = {
                                            selectedOrder = order
                                            paymentMethod = "cash"
                                            cashReceived = ""
                                            paymentError = null
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Proses Pembayaran")
                                    }
                                }
                            }
                        }
                    }
                }

                TextButton(
                    onClick = {
                        successMessage = null
                        reloadKey++
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Muat ulang pesanan")
                }
            }
        }
    }

    if (showShiftDialog) {
        CashierShiftDialog(
            outletId = outletId,
            cashierId = cashierId,
            onDismiss = { showShiftDialog = false },
            onShiftChanged = { reloadKey++ }
        )
    }

    selectedVoidOrder?.let { order ->
        AlertDialog(
            onDismissRequest = {
                if (!voidLoading) {
                    selectedVoidOrder = null
                    voidError = null
                }
            },
            title = { Text("Void Pesanan #${order.orderNumber}") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Pesanan hanya dapat di-void sebelum mulai produksi.")
                    OutlinedTextField(
                        value = voidReason,
                        onValueChange = {
                            voidReason = it
                            voidError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Alasan pembatalan") },
                        placeholder = { Text("Wajib diisi") },
                        enabled = !voidLoading
                    )
                    voidError?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !voidLoading && voidReason.isNotBlank(),
                    onClick = {
                        voidLoading = true
                        voidError = null
                        scope.launch {
                            try {
                                CashierOrdersRepository.voidOrder(
                                    orderId = order.id,
                                    reason = voidReason
                                )
                                selectedVoidOrder = null
                                successMessage =
                                    "Pesanan #${order.orderNumber} berhasil di-void."
                                reloadKey++
                            } catch (exception: Exception) {
                                voidError = exception.message
                                    ?: "Pesanan gagal di-void."
                            } finally {
                                voidLoading = false
                            }
                        }
                    }
                ) {
                    if (voidLoading) {
                        CircularProgressIndicator()
                    } else {
                        Text("Konfirmasi Void")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !voidLoading,
                    onClick = {
                        selectedVoidOrder = null
                        voidError = null
                    }
                ) {
                    Text("Batal")
                }
            }
        )
    }

    selectedOrder?.let { order ->
        val cashAmount = cashReceived
            .trim()
            .replace(",", ".")
            .toDoubleOrNull()

        val change = if (
            paymentMethod == "cash" &&
            cashAmount != null &&
            cashAmount >= order.totalAmount
        ) {
            cashAmount - order.totalAmount
        } else {
            null
        }

        AlertDialog(
            onDismissRequest = {
                if (!paymentLoading) {
                    selectedOrder = null
                    paymentError = null
                }
            },
            title = {
                Text("Pembayaran #${order.orderNumber}")
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Total: ${formatOrderPrice(order.totalAmount)}")

                    Text(
                        text = "Metode pembayaran",
                        style = MaterialTheme.typography.titleSmall
                    )

                    listOf(
                        "cash" to "Tunai",
                        "qris" to "QRIS",
                        "debit" to "Debit"
                    ).forEach { (method, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = paymentMethod == method,
                                onClick = {
                                    paymentMethod = method
                                    paymentError = null
                                },
                                enabled = !paymentLoading
                            )
                            Text(label)
                        }
                    }

                    if (paymentMethod == "cash") {
                        OutlinedTextField(
                            value = cashReceived,
                            onValueChange = {
                                cashReceived = it.filter { char ->
                                    char.isDigit() || char == '.' || char == ','
                                }
                                paymentError = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !paymentLoading,
                            label = { Text("Uang diterima") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal
                            )
                        )

                        change?.let {
                            Text(
                                text = "Kembalian: ${formatOrderPrice(it)}",
                                color = Espresso
                            )
                        }
                    } else {
                        Text(
                            text = "Pastikan pembayaran telah diterima sebelum konfirmasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Taupe
                        )
                    }

                    paymentError?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !paymentLoading && (
                        paymentMethod != "cash" ||
                            (change != null)
                        ),
                    onClick = {
                        val received = if (paymentMethod == "cash") {
                            cashAmount
                        } else {
                            null
                        }

                        paymentLoading = true
                        paymentError = null

                        scope.launch {
                            try {
                                CashierPaymentRepository.confirmPayment(
                                    orderId = order.id,
                                    method = paymentMethod,
                                    cashReceived = received
                                )

                                selectedOrder = null
                                successMessage =
                                    "Pembayaran #${order.orderNumber} berhasil dikonfirmasi."
                                reloadKey++
                            } catch (exception: Exception) {
                                paymentError = exception.message
                                    ?: "Pembayaran gagal diproses."
                            } finally {
                                paymentLoading = false
                            }
                        }
                    }
                ) {
                    if (paymentLoading) {
                        CircularProgressIndicator()
                    } else {
                        Text("Konfirmasi Pembayaran")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !paymentLoading,
                    onClick = {
                        selectedOrder = null
                        paymentError = null
                    }
                ) {
                    Text("Batal")
                }
            }
        )
    }
}

private fun orderStatusLabel(status: String): String {
    return when (status) {
        "draft" -> "Draft"
        "awaiting_payment" -> "Menunggu pembayaran"
        "paid" -> "Lunas"
        "new" -> "Baru"
        "in_progress" -> "Diproses"
        "completed" -> "Selesai"
        "cancelled" -> "Dibatalkan"
        "refunded" -> "Dikembalikan"
        else -> status
    }
}

private fun paymentStatusLabel(status: String): String {
    return when (status) {
        "unpaid" -> "Belum dibayar"
        "pending" -> "Menunggu"
        "paid" -> "Lunas"
        "failed" -> "Gagal"
        "refunded" -> "Dikembalikan"
        else -> status
    }
}

private fun formatOrderPrice(amount: Double): String {
    return NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        .format(amount)
}
