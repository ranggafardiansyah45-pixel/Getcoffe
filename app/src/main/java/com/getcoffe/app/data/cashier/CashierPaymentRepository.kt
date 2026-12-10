package com.getcoffe.app.data.cashier

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class CashierPaymentResult(
    @SerialName("payment_id")
    val paymentId: String,
    @SerialName("order_id")
    val orderId: String,
    val amount: Double,
    @SerialName("cash_received")
    val cashReceived: Double? = null,
    @SerialName("change_amount")
    val changeAmount: Double,
    val method: String,
    val status: String
)

object CashierPaymentRepository {

    suspend fun confirmPayment(
        orderId: String,
        method: String,
        cashReceived: Double? = null
    ): CashierPaymentResult {
        require(orderId.isNotBlank()) {
            "Pesanan tidak valid."
        }

        require(method in listOf("cash", "qris", "debit")) {
            "Metode pembayaran tidak valid."
        }

        if (method == "cash") {
            require(cashReceived != null && cashReceived > 0) {
                "Masukkan nominal uang tunai."
            }
        } else {
            require(cashReceived == null) {
                "Nominal tunai tidak diperlukan."
            }
        }

        val parameters = buildJsonObject {
            put("p_order_id", orderId)
            put("p_method", method)

            if (cashReceived == null) {
                put("p_cash_received", JsonNull)
            } else {
                put("p_cash_received", cashReceived)
            }
        }

        return SupabaseClient.client.postgrest
            .rpc(
                function = "confirm_cashier_payment",
                parameters = parameters
            )
            .decodeSingle<CashierPaymentResult>()
    }
}
