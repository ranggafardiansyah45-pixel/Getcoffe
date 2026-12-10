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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    modifier: Modifier = Modifier
) {
    var catalog by remember { mutableStateOf<CashierCatalog?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedMenuItem by remember { mutableStateOf<CashierMenuItem?>(null) }
    var selectedTableId by remember { mutableStateOf<String?>(null) }
    var tableMenuExpanded by remember { mutableStateOf(false) }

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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Katalog Menu",
            style = MaterialTheme.typography.headlineSmall,
            color = Espresso
        )

        when {
            loading -> CircularProgressIndicator(color = Espresso)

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

                val selectedTable = data.tables.firstOrNull {
                    it.id == selectedTableId
                }

                Column {
                    Button(onClick = { tableMenuExpanded = true }) {
                        Text(
                            selectedTable?.let {
                                it.label?.takeIf(String::isNotBlank)
                                    ?: "Meja ${it.tableNumber}"
                            } ?: "Pilih meja"
                        )
                    }
                    DropdownMenu(
                        expanded = tableMenuExpanded,
                        onDismissRequest = { tableMenuExpanded = false }
                    ) {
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
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text("Semua") }
                    )
                    data.categories.forEach { category ->
                        FilterChip(
                            selected = selectedCategoryId == category.id,
                            onClick = { selectedCategoryId = category.id },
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
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleItems, key = { it.id }) { item ->
                        GetcoffeCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMenuItem = item }
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Espresso
                            )
                            item.description?.takeIf(String::isNotBlank)?.let {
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
                            if (selectedMenuItem?.id == item.id) {
                                Text(
                                    text = "Dipilih",
                                    color = Espresso,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatCashierPrice(amount: Double): String {
    return NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        .format(amount)
}
