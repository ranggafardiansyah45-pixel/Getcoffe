package com.getcoffe.app.data.cashier

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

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

@Serializable
data class CashierVoidResult(
    @SerialName("order_id")
    val orderId: String,
    @SerialName("order_number")
    val orderNumber: Long,
    val status: String,
    @SerialName("payment_status")
    val paymentStatus: String,
    @SerialName("void_reason")
    val voidReason: String
)

object CashierOrdersRepository {
    suspend fun voidOrder(orderId: String, reason: String): CashierVoidResult {
        require(orderId.isNotBlank()) { "Pesanan tidak valid." }
        require(reason.isNotBlank()) { "Alasan pembatalan wajib diisi." }

        val parameters = buildJsonObject {
            put("p_order_id", orderId)
            put("p_reason", reason.trim())
        }

        return SupabaseClient.client.postgrest
            .rpc(
                function = "void_cashier_order",
                parameters = parameters
            )
            .decodeSingle<CashierVoidResult>()
    }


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
