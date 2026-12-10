package com.getcoffe.app.data.cashier

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class OrderDto(
    val id: String,
    @SerialName("order_number")
    val orderNumber: Long,
    @SerialName("table_id")
    val tableId: String? = null,
    val status: String,
    @SerialName("payment_status")
    val paymentStatus: String,
    @SerialName("total_amount")
    val totalAmount: Double,
    @SerialName("created_at")
    val createdAt: String
)

@Serializable
private data class OrderTableDto(
    val id: String,
    @SerialName("table_number")
    val tableNumber: String,
    val label: String? = null
)

data class CashierOrder(
    val id: String,
    val orderNumber: Long,
    val tableName: String,
    val status: String,
    val paymentStatus: String,
    val totalAmount: Double,
    val createdAt: String
)

object CashierOrdersRepository {

    suspend fun getOrders(outletId: String): List<CashierOrder> {
        require(outletId.isNotBlank()) {
            "Outlet tidak ditemukan."
        }

        val client = SupabaseClient.client

        val orders = client.postgrest["orders"]
            .select {
                filter {
                    eq("outlet_id", outletId)
                }
                order(
                    column = "created_at",
                    order = Order.DESCENDING
                )
                limit(50)
            }
            .decodeList<OrderDto>()

        val tables = client.postgrest["dining_tables"]
            .select {
                filter {
                    eq("outlet_id", outletId)
                }
            }
            .decodeList<OrderTableDto>()

        val tableNames = tables.associate { table ->
            table.id to (
                table.label?.takeIf(String::isNotBlank)
                    ?: "Meja ${table.tableNumber}"
            )
        }

        return orders.map { order ->
            CashierOrder(
                id = order.id,
                orderNumber = order.orderNumber,
                tableName = order.tableId?.let {
                    tableNames[it]
                } ?: "Tanpa meja",
                status = order.status,
                paymentStatus = order.paymentStatus,
                totalAmount = order.totalAmount,
                createdAt = order.createdAt
            )
        }
    }
}
