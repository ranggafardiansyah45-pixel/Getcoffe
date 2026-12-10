package com.getcoffe.app.data.cashier

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class CashierShift(
    val id: String,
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
data class CashierShiftCloseResult(
    val id: String,
    @SerialName("opening_cash")
    val openingCash: Double,
    @SerialName("closing_cash")
    val closingCash: Double,
    @SerialName("expected_cash")
    val expectedCash: Double,
    val difference: Double,
    @SerialName("opened_at")
    val openedAt: String,
    @SerialName("closed_at")
    val closedAt: String
)

object CashierShiftRepository {

    suspend fun getActiveShift(
        outletId: String,
        cashierId: String
    ): CashierShift? {
        val shifts = SupabaseClient.client.postgrest["cash_shifts"]
            .select {
                filter {
                    eq("outlet_id", outletId)
                    eq("cashier_id", cashierId)
                }
            }
            .decodeList<CashierShift>()

        return shifts.firstOrNull { it.closedAt == null }
    }

    suspend fun openShift(
        outletId: String,
        openingCash: Double
    ): CashierShift {
        require(openingCash >= 0) {
            "Modal awal tidak boleh kurang dari nol."
        }

        val parameters = buildJsonObject {
            put("p_outlet_id", outletId)
            put("p_opening_cash", openingCash)
        }

        return SupabaseClient.client.postgrest
            .rpc("open_cash_shift", parameters)
            .decodeSingle<CashierShift>()
    }

    suspend fun closeShift(
        shiftId: String,
        closingCash: Double
    ): CashierShiftCloseResult {
        require(closingCash >= 0) {
            "Kas akhir tidak boleh kurang dari nol."
        }

        val parameters = buildJsonObject {
            put("p_shift_id", shiftId)
            put("p_closing_cash", closingCash)
        }

        return SupabaseClient.client.postgrest
            .rpc("close_cash_shift", parameters)
            .decodeSingle<CashierShiftCloseResult>()
    }
}
