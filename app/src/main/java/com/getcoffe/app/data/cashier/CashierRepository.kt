package com.getcoffe.app.data.cashier

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class MenuCategoryDto(
    val id: String,
    val name: String
)

@Serializable
private data class MenuItemDto(
    val id: String,
    @SerialName("category_id")
    val categoryId: String? = null,
    val name: String,
    val description: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    val price: Double,
    @SerialName("is_available")
    val isAvailable: Boolean,
    @SerialName("is_active")
    val isActive: Boolean
)

@Serializable
private data class DiningTableDto(
    val id: String,
    @SerialName("table_number")
    val tableNumber: String,
    val label: String? = null
)

data class CashierCategory(
    val id: String,
    val name: String
)

data class CashierMenuItem(
    val id: String,
    val categoryId: String?,
    val name: String,
    val description: String?,
    val imageUrl: String?,
    val price: Double
)

data class CashierTable(
    val id: String,
    val tableNumber: String,
    val label: String?
)

data class CashierCatalog(
    val categories: List<CashierCategory>,
    val menuItems: List<CashierMenuItem>,
    val tables: List<CashierTable>
)

object CashierRepository {

    suspend fun getCatalog(outletId: String): CashierCatalog {
        require(outletId.isNotBlank()) {
            "Outlet tidak ditemukan."
        }

        val client = SupabaseClient.client

        val categories = client.postgrest["menu_categories"]
            .select {
                filter {
                    eq("outlet_id", outletId)
                    eq("is_active", true)
                }
            }
            .decodeList<MenuCategoryDto>()
            .map {
                CashierCategory(
                    id = it.id,
                    name = it.name
                )
            }

        val menuItems = client.postgrest["menu_items"]
            .select {
                filter {
                    eq("outlet_id", outletId)
                    eq("is_active", true)
                    eq("is_available", true)
                }
            }
            .decodeList<MenuItemDto>()
            .map {
                CashierMenuItem(
                    id = it.id,
                    categoryId = it.categoryId,
                    name = it.name,
                    description = it.description,
                    imageUrl = it.imageUrl,
                    price = it.price
                )
            }

        val tables = client.postgrest["dining_tables"]
            .select {
                filter {
                    eq("outlet_id", outletId)
                    eq("is_active", true)
                }
            }
            .decodeList<DiningTableDto>()
            .map {
                CashierTable(
                    id = it.id,
                    tableNumber = it.tableNumber,
                    label = it.label
                )
            }

        return CashierCatalog(
            categories = categories,
            menuItems = menuItems,
            tables = tables
        )
    }
}
