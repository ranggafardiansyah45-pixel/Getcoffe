package com.getcoffe.app.ui.cashier

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.getcoffe.app.data.cashier.CashierCartLine
import com.getcoffe.app.data.cashier.CashierCatalog
import com.getcoffe.app.data.cashier.CashierMenuItem
import com.getcoffe.app.data.cashier.CashierRepository
import com.getcoffe.app.ui.theme.Espresso
import com.getcoffe.app.ui.theme.GetcoffeCard
import com.getcoffe.app.ui.theme.Taupe
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CashierCatalogScreen(
    outletId: String,
    userId: String,
    onShowOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    var catalog by remember {
        mutableStateOf<CashierCatalog?>(null)
    }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    var selectedCategoryId by remember {
        mutableStateOf<String?>(null)
    }
    var selectedTableId by remember {
        mutableStateOf<String?>(null)
    }
    var tableMenuExpanded by remember {
        mutableStateOf(false)
    }
    var cart by remember {
        mutableStateOf<List<CashierCartLine>>(emptyList())
    }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(outletId, reloadKey) {
        loading = true
        error = null

        try {
            catalog = CashierRepository.getCatalog(outletId)
        } catch (exception: Exception) {
            catalog = null
            error = exception.message ?: "Gagal memuat katalog."
        } finally {
            loading = false
        }
    }

    fun addToCart(item: CashierMenuItem) {
        val existing = cart.firstOrNull {
            it.menuItem.id == item.id
        }

        cart = if (existing == null) {
            cart + CashierCartLine(item, 1)
        } else {
            cart.map {
                if (it.menuItem.id == item.id) {
                    it.copy(quantity = it.quantity + 1)
                } else {
                    it
                }
            }
        }
        message = null
    }

    fun changeQuantity(itemId: String, change: Int) {
        cart = cart.mapNotNull {
            if (it.menuItem.id != itemId) {
                it
            } else {
                val newQuantity = it.quantity + change
                if (newQuantity <= 0) null
                else it.copy(quantity = newQuantity)
            }
        }
        message = null
    }

    val subtotal = cart.sumOf {
        it.menuItem.price * it.quantity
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
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(
                text = "Katalog Menu",
                style = MaterialTheme.typography.headlineSmall,
                color = Espresso
            )

            TextButton(onClick = onShowOrders) {
                Text("Daftar Pesanan")
            }
        }

        when {
            loading -> {
                CircularProgressIndicator(color = Espresso)
            }

            error != null -> {
                Text(
                    text = error ?: "Gagal memuat katalog.",
                    color = MaterialTheme.colorScheme.error
                )
                Button(onClick = { reloadKey++ }) {
                    Text("Coba lagi")
                }
            }

            catalog != null -> {
                val data = catalog!!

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
                        val selectedTable = data.tables.firstOrNull {
                            it.id == selectedTableId
                        }

                        Text(
                            selectedTable?.let {
                                it.label?.takeIf(String::isNotBlank)
                                    ?: "Meja ${it.tableNumber}"
                            } ?: "Pilih meja"
                        )
                    }

                    DropdownMenu(
                        expanded = tableMenuExpanded,
                        onDismissRequest = {
                            tableMenuExpanded = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Tanpa meja") },
                            onClick = {
                                selectedTableId = null
                                tableMenuExpanded = false
                            }
                        )

                        data.tables.forEach { table ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        table.label?.takeIf(String::isNotBlank)
                                            ?: "Meja ${table.tableNumber}"
                                    )
                                },
                                onClick = {
                                    selectedTableId = table.id
                                    tableMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "Kategori",
                    style = MaterialTheme.typography.titleSmall,
                    color = Taupe
                )

                Row(
                    modifier = Modifier.horizontalScroll(
                        rememberScrollState()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = {
                            selectedCategoryId = null
                        },
                        label = { Text("Semua") }
                    )

                    data.categories.forEach { category ->
                        FilterChip(
                            selected = selectedCategoryId == category.id,
                            onClick = {
                                selectedCategoryId = category.id
                            },
                            label = { Text(category.name) }
                        )
                    }
                }

                val visibleItems = data.menuItems.filter {
                    selectedCategoryId == null ||
                        it.categoryId == selectedCategoryId
                }

                Text(
                    text = "Menu (${visibleItems.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Taupe
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        visibleItems,
                        key = { it.id }
                    ) { item ->
                        GetcoffeCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    addToCart(item)
                                }
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Espresso
                            )

                            item.description
                                ?.takeIf(String::isNotBlank)
                                ?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Taupe
                                    )
                                }

                            Text(
                                text = formatCashierPrice(item.price),
                                style = MaterialTheme.typography.titleSmall,
                                color = Espresso
                            )

                            Text(
                                text = "Ketuk untuk menambahkan",
                                style = MaterialTheme.typography.labelSmall,
                                color = Taupe
                            )
                        }
                    }
                }

                GetcoffeCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Keranjang (${cart.sumOf { it.quantity }})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Espresso
                    )

                    if (cart.isEmpty()) {
                        Text(
                            text = "Belum ada item dipilih.",
                            color = Taupe
                        )
                    } else {
                        cart.forEach { line ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = line.menuItem.name,
                                    color = Espresso,
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = formatCashierPrice(
                                            line.menuItem.price * line.quantity
                                        ),
                                        color = Taupe
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TextButton(
                                            onClick = {
                                                changeQuantity(
                                                    line.menuItem.id,
                                                    -1
                                                )
                                            }
                                        ) {
                                            Text("−")
                                        }

                                        Text(
                                            text = line.quantity.toString(),
                                            modifier = Modifier.padding(top = 10.dp)
                                        )

                                        TextButton(
                                            onClick = {
                                                changeQuantity(
                                                    line.menuItem.id,
                                                    1
                                                )
                                            }
                                        ) {
                                            Text("+")
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Subtotal: ${formatCashierPrice(subtotal)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Espresso
                        )

                        Text(
                            text = "Pajak: Rp0 | Biaya layanan: Rp0",
                            style = MaterialTheme.typography.bodySmall,
                            color = Taupe
                        )

                        Text(
                            text = "Total: ${formatCashierPrice(subtotal)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = Espresso
                        )
                    }

                    message?.let {
                        Text(
                            text = it,
                            color = if (it.startsWith("Pesanan #")) {
                                Espresso
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }

                    Button(
                        onClick = {
                            if (!saving && cart.isNotEmpty()) {
                                saving = true
                                message = null
                            }
                        },
                        enabled = cart.isNotEmpty() && !saving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (saving) "Menyimpan..."
                            else "Simpan Pesanan"
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(saving) {
        if (!saving) return@LaunchedEffect

        try {
            val orderNumber = CashierRepository.createOrder(
                outletId = outletId,
                userId = userId,
                tableId = selectedTableId,
                cart = cart
            )

            message = "Pesanan #$orderNumber berhasil disimpan."
            cart = emptyList()
            selectedTableId = null
        } catch (exception: Exception) {
            message = exception.message
                ?: "Gagal menyimpan pesanan."
        } finally {
            saving = false
        }
    }
}

private fun formatCashierPrice(amount: Double): String {
    return NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        .format(amount)
}
