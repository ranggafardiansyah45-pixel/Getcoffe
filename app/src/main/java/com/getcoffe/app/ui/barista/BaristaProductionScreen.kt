package com.getcoffe.app.ui.barista

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.getcoffe.app.data.barista.BaristaProductionRepository
import com.getcoffe.app.data.barista.ProductionItem
import com.getcoffe.app.data.barista.ProductionOrder
import com.getcoffe.app.data.remote.SupabaseClient
import com.getcoffe.app.ui.theme.Espresso
import com.getcoffe.app.ui.theme.GetcoffeCard
import com.getcoffe.app.ui.theme.Taupe
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

@Composable
fun BaristaProductionScreen(
    outletId: String,
    modifier: Modifier = Modifier
) {
    var orders by remember {
        mutableStateOf<List<ProductionOrder>>(emptyList())
    }
    var loading by remember { mutableStateOf(true) }
    var updatingItemId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var actionMessage by remember { mutableStateOf<String?>(null) }
    var selectedFilter by remember { mutableStateOf("all") }
    var selectedStation by remember { mutableStateOf("all") }
    var reloadKey by remember { mutableIntStateOf(0) }
    var timerTick by remember { mutableIntStateOf(0) }

    val scope = rememberCoroutineScope()

    LaunchedEffect(outletId, reloadKey) {
        loading = true
        error = null
        try {
            orders = BaristaProductionRepository.getProductionOrders(outletId)
        } catch (exception: Exception) {
            error = exception.message ?: "Gagal memuat pesanan produksi."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(outletId) {
        val client = SupabaseClient.client
        val channel = client.realtime.channel("barista-production-$outletId")

        val orderChanges = channel.postgresChangeFlow<PostgresAction>(
            schema = "public"
        ) {
            table = "orders"
            filter("outlet_id", FilterOperator.EQ, outletId)
        }

        val itemChanges = channel.postgresChangeFlow<PostgresAction>(
            schema = "public"
        ) {
            table = "order_items"
        }

        try {
            channel.subscribe()

            coroutineScope {
                launch {
                    orderChanges.collect {
                        reloadKey++
                    }
                }

                launch {
                    itemChanges.collect {
                        reloadKey++
                    }
                }

                awaitCancellation()
            }
        } catch (exception: Exception) {
            error = exception.message ?: "Koneksi pembaruan langsung terputus."
        } finally {
            client.realtime.removeChannel(channel)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            timerTick++
        }
    }

    val visibleOrders = orders.mapNotNull { order ->
        val statusMatches = when (selectedFilter) {
            "new" -> order.status == "new"
            "in_progress" -> order.status == "in_progress"
            "completed" -> order.status == "completed"
            else -> true
        }

        val filteredItems = if (selectedStation == "all") {
            order.items
        } else {
            order.items.filter { it.station == selectedStation }
        }

        if (statusMatches && filteredItems.isNotEmpty()) {
            order.copy(items = filteredItems)
        } else {
            null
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
            Column {
                Text(
                    text = "Produksi",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Espresso
                )
                Text(
                    text = "Barista / Kitchen",
                    style = MaterialTheme.typography.bodySmall,
                    color = Taupe
                )
            }

            TextButton(
                onClick = { reloadKey++ },
                enabled = !loading
            ) {
                Text("Muat ulang")
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "all" to "Semua",
                "new" to "Baru",
                "in_progress" to "Dibuat",
                "completed" to "Selesai"
            ).forEach { (value, label) ->
                FilterChip(
                    selected = selectedFilter == value,
                    onClick = { selectedFilter = value },
                    label = { Text(label) }
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "all" to "Semua Stasiun",
                "barista" to "Barista",
                "kitchen" to "Kitchen"
            ).forEach { (value, label) ->
                FilterChip(
                    selected = selectedStation == value,
                    onClick = { selectedStation = value },
                    label = { Text(label) }
                )
            }
        }

        actionMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (loading && orders.isEmpty()) {
            CircularProgressIndicator(color = Espresso)
        } else if (visibleOrders.isEmpty()) {
            Text(
                text = "Tidak ada pesanan pada status ini.",
                color = Taupe,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = visibleOrders,
                    key = { it.id }
                ) { order ->
                    ProductionOrderCard(
                        order = order,
                        timerTick = timerTick,
                        updatingItemId = updatingItemId,
                        onUpdateItem = { item, nextStatus ->
                            scope.launch {
                                updatingItemId = item.id
                                actionMessage = null
                                try {
                                    BaristaProductionRepository.updateItemStatus(
                                        itemId = item.id,
                                        status = nextStatus
                                    )
                                    actionMessage = "Status item berhasil diperbarui."
                                    reloadKey++
                                } catch (exception: Exception) {
                                    actionMessage = exception.message
                                        ?: "Gagal memperbarui status item."
                                } finally {
                                    updatingItemId = null
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductionOrderCard(
    order: ProductionOrder,
    timerTick: Int,
    updatingItemId: String?,
    onUpdateItem: (ProductionItem, String) -> Unit
) {
    GetcoffeCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pesanan #${order.orderNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Espresso
                )
                Text(
                    text = order.tableName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Taupe
                )
            }

            Text(
                text = when (order.status) {
                    "new" -> "Baru"
                    "in_progress" -> "Sedang dibuat"
                    "completed" -> "Selesai"
                    else -> order.status
                },
                style = MaterialTheme.typography.labelLarge,
                color = Espresso
            )

            if (order.startedAt != null && order.status == "in_progress") {
                Text(
                    text = "Waktu produksi: ${productionMinutes(order.startedAt, timerTick)} menit",
                    style = MaterialTheme.typography.bodySmall,
                    color = Taupe
                )
            }

            order.items.forEach { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.quantity}x ${item.name}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Espresso,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (item.station == "kitchen") "Kitchen" else "Barista",
                            style = MaterialTheme.typography.labelSmall,
                            color = Taupe
                        )
                        Text(
                            text = when (item.status) {
                                "new" -> "Baru"
                                "in_progress" -> "Dibuat"
                                "completed" -> "Selesai"
                                "cancelled" -> "Dibatalkan"
                                else -> item.status
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Taupe
                        )
                    }

                    if (!item.notes.isNullOrBlank()) {
                        Text(
                            text = "Catatan: ${item.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Taupe
                        )
                    }

                    when (item.status) {
                        "new" -> Button(
                            onClick = {
                                onUpdateItem(item, "in_progress")
                            },
                            enabled = updatingItemId == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (updatingItemId == item.id) {
                                CircularProgressIndicator()
                            } else {
                                Text("Mulai Dibuat")
                            }
                        }

                        "in_progress" -> Button(
                            onClick = {
                                onUpdateItem(item, "completed")
                            },
                            enabled = updatingItemId == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (updatingItemId == item.id) {
                                CircularProgressIndicator()
                            } else {
                                Text("Selesaikan")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun productionMinutes(
    startedAt: String,
    timerTick: Int
): Long {
    return try {
        val started = Instant.parse(startedAt)
        Duration.between(started, Instant.now())
            .toMinutes()
            .coerceAtLeast(0)
    } catch (_: Exception) {
        0L
    }
}
