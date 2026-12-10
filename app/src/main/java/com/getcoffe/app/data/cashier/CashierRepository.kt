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

@Serializable
private data class NewOrderDto(
    @SerialName("outlet_id")
    val outletId: String,
    @SerialName("table_id")
    val tableId: String?,
    @SerialName("created_by")
    val createdBy: String,
    val subtotal: Double,
    @SerialName("tax_amount")
    val taxAmount: Double = 0.0,
    @SerialName("service_charge_amount")
    val serviceChargeAmount: Double = 0.0,
    @SerialName("total_amount")
    val totalAmount: Double
)

@Serializable
private data class CreatedOrderDto(
    val id: String,
    @SerialName("order_number")
    val orderNumber: Long
)

@Serializable
private data class NewOrderItemDto(
    @SerialName("order_id")
    val orderId: String,
    @SerialName("menu_item_id")
    val menuItemId: String,
    @SerialName("item_name")
    val itemName: String,
    @SerialName("unit_price")
    val unitPrice: Double,
    val quantity: Int,
    @SerialName("line_total")
    val lineTotal: Double,
    val status: String = "new"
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

data class CashierCartLine(
    val menuItem: CashierMenuItem,
    val quantity: Int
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

    suspend fun createOrder(
        outletId: String,
        userId: String,
        tableId: String?,
        cart: List<CashierCartLine>
    ): Long {
        require(outletId.isNotBlank()) {
            "Outlet tidak ditemukan."
        }
        require(userId.isNotBlank()) {
            "Pengguna belum terautentikasi."
        }
        require(cart.isNotEmpty()) {
            "Keranjang masih kosong."
        }
        require(cart.all { it.quantity > 0 }) {
            "Jumlah item tidak valid."
        }

        val subtotal = cart.sumOf {
            it.menuItem.price * it.quantity
        }

        val client = SupabaseClient.client

        val createdOrder = client.postgrest["orders"]
            .insert(
                NewOrderDto(
                    outletId = outletId,
                    tableId = tableId,
                    createdBy = userId,
                    subtotal = subtotal,
                    taxAmount = 0.0,
                    serviceChargeAmount = 0.0,
                    totalAmount = subtotal
                )
            )
            .decodeSingle<CreatedOrderDto>()

        val orderItems = cart.map {
            NewOrderItemDto(
                orderId = createdOrder.id,
                menuItemId = it.menuItem.id,
                itemName = it.menuItem.name,
                unitPrice = it.menuItem.price,
                quantity = it.quantity,
                lineTotal = it.menuItem.price * it.quantity
            )
        }

        client.postgrest["order_items"].insert(orderItems)

        return createdOrder.orderNumber
    }
}
