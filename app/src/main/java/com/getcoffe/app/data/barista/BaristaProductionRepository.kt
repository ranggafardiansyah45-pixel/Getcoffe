package com.getcoffe.app.data.barista

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class ProductionOrderDto(
    val id: String,
    @SerialName("order_number")
    val orderNumber: Long,
    @SerialName("table_id")
    val tableId: String? = null,
    val status: String,
    @SerialName("created_at")
    val createdAt: String,
    @SerialName("started_at")
    val startedAt: String? = null
)

@Serializable
private data class ProductionItemDto(
    val id: String,
    @SerialName("order_id")
    val orderId: String,
    @SerialName("menu_item_id")
    val menuItemId: String? = null,
    @SerialName("item_name")
    val itemName: String,
    val quantity: Int,
    val notes: String? = null,
    val status: String,
    @SerialName("created_at")
    val createdAt: String
)

@Serializable
private data class ProductionMenuItemDto(
    val id: String,
    @SerialName("production_station")
    val productionStation: String
)

@Serializable
private data class ProductionTableDto(
    val id: String,
    @SerialName("table_number")
    val tableNumber: String,
    val label: String? = null
)

data class ProductionItem(
    val id: String,
    val name: String,
    val quantity: Int,
    val notes: String?,
    val status: String,
    val createdAt: String,
    val station: String
)

data class ProductionOrder(
    val id: String,
    val orderNumber: Long,
    val tableName: String,
    val status: String,
    val createdAt: String,
    val startedAt: String?,
    val items: List<ProductionItem>
)

object BaristaProductionRepository {

    suspend fun getProductionOrders(outletId: String): List<ProductionOrder> {
        require(outletId.isNotBlank()) { "Outlet tidak ditemukan." }

        val client = SupabaseClient.client

        val orderRows = client.postgrest["orders"]
            .select {
                filter {
                    eq("outlet_id", outletId)
                    isIn("status", listOf("new", "in_progress", "completed"))
                }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<ProductionOrderDto>()

        if (orderRows.isEmpty()) return emptyList()

        val tableRows = client.postgrest["dining_tables"]
            .select {
                filter {
                    eq("outlet_id", outletId)
                }
            }
            .decodeList<ProductionTableDto>()

        val tableNames = tableRows.associate { table ->
            table.id to (
                table.label?.takeIf(String::isNotBlank)
                    ?: "Meja ${table.tableNumber}"
            )
        }

        val orderIds = orderRows.map { it.id }

        val itemRows = client.postgrest["order_items"]
            .select {
                filter {
                    isIn("order_id", orderIds)
                }
                order("created_at", Order.ASCENDING)
            }
            .decodeList<ProductionItemDto>()

        val menuItemIds = itemRows.mapNotNull { it.menuItemId }.distinct()

        val stationRows = if (menuItemIds.isEmpty()) {
            emptyList()
        } else {
            client.postgrest["menu_items"]
                .select {
                    filter {
                        isIn("id", menuItemIds)
                    }
                }
                .decodeList<ProductionMenuItemDto>()
        }

        val stationByMenuItem = stationRows.associate {
            it.id to it.productionStation
        }

        val itemsByOrder = itemRows.groupBy { it.orderId }

        return orderRows.map { order ->
            ProductionOrder(
                id = order.id,
                orderNumber = order.orderNumber,
                tableName = order.tableId?.let { tableNames[it] } ?: "Tanpa meja",
                status = order.status,
                createdAt = order.createdAt,
                startedAt = order.startedAt,
                items = itemsByOrder[order.id].orEmpty().map { item ->
                    ProductionItem(
                        id = item.id,
                        name = item.itemName,
                        quantity = item.quantity,
                        notes = item.notes,
                        status = item.status,
                        createdAt = item.createdAt,
                        station = item.menuItemId
                            ?.let { stationByMenuItem[it] }
                            ?: "barista"
                    )
                }
            )
        }
    }

    suspend fun updateItemStatus(
        itemId: String,
        status: String
    ) {
        require(itemId.isNotBlank()) { "Item pesanan tidak valid." }
        require(status in setOf("in_progress", "completed")) {
            "Status produksi tidak valid."
        }

        val parameters = buildJsonObject {
            put("p_order_item_id", itemId)
            put("p_status", status)
        }

        SupabaseClient.client.postgrest
            .rpc(
                function = "update_barista_order_item_status",
                parameters = parameters
            )
    }
}
