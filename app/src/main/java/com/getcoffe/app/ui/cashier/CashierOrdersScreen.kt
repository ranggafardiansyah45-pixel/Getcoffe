package com.getcoffe.app.ui.cashier

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.getcoffe.app.data.cashier.CashierOrder
import com.getcoffe.app.data.cashier.CashierOrdersRepository
import com.getcoffe.app.ui.theme.Espresso
import com.getcoffe.app.ui.theme.GetcoffeCard
import com.getcoffe.app.ui.theme.Taupe
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CashierOrdersScreen(
    outletId: String,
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

            TextButton(onClick = onBack) {
                Text("Buat Pesanan")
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

            orders.isEmpty() -> {
                GetcoffeCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada pesanan.",
                        color = Taupe
                    )

                    Button(onClick = { reloadKey++ }) {
                        Text("Muat ulang")
                    }
                }
            }

            else -> {
                Text(
                    text = "${orders.size} pesanan terbaru",
                    style = MaterialTheme.typography.bodySmall,
                    color = Taupe
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = orders,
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
                        }
                    }
                }

                TextButton(
                    onClick = { reloadKey++ },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Muat ulang pesanan")
                }
            }
        }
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
