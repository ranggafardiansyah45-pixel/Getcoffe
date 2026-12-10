package com.getcoffe.app.data.dashboard

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
data class DashboardSummary(
    val revenue: Double = 0.0,
    @SerialName("order_count")
    val orderCount: Int = 0,
    @SerialName("average_order_value")
    val averageOrderValue: Double = 0.0,
    @SerialName("average_production_minutes")
    val averageProductionMinutes: Double? = null
)

@Serializable
data class DashboardBestSelling(
    val name: String,
    val quantity: Int
)

@Serializable
data class DashboardPeakHour(
    val hour: Int,
    @SerialName("order_count")
    val orderCount: Int
)

@Serializable
data class DashboardPaymentMethod(
    val method: String,
    @SerialName("transaction_count")
    val transactionCount: Int,
    val amount: Double
)

@Serializable
data class DashboardShift(
    val id: String,
    @SerialName("cashier_id")
    val cashierId: String,
    @SerialName("opening_cash")
    val openingCash: Double,
    @SerialName("closing_cash")
    val closingCash: Double? = null,
    @SerialName("expected_cash")
    val expectedCash: Double? = null,
    @SerialName("opened_at")
    val openedAt: String,
    @SerialName("closed_at")
    val closedAt: String? = null
)

@Serializable
data class OwnerDashboardData(
    val summary: DashboardSummary,
    @SerialName("best_selling")
    val bestSelling: List<DashboardBestSelling> = emptyList(),
    @SerialName("peak_hours")
    val peakHours: List<DashboardPeakHour> = emptyList(),
    @SerialName("payment_methods")
    val paymentMethods: List<DashboardPaymentMethod> = emptyList(),
    val shifts: List<DashboardShift> = emptyList()
)

object OwnerDashboardRepository {
    suspend fun getDashboard(outletId: String): OwnerDashboardData {
        require(outletId.isNotBlank()) { "Outlet tidak ditemukan." }

        val zone = ZoneId.of("Asia/Jakarta")
        val today = LocalDate.now(zone)
        val start = today.atStartOfDay(zone).toOffsetDateTime()
        val end = today.plusDays(1).atStartOfDay(zone).toOffsetDateTime()

        val parameters = buildJsonObject {
            put("p_outlet_id", outletId)
            put("p_start_at", start.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
            put("p_end_at", end.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
        }

        return SupabaseClient.client.postgrest
            .rpc(
                function = "get_owner_dashboard",
                parameters = parameters
            )
            .decodeSingle<OwnerDashboardData>()
    }
}
