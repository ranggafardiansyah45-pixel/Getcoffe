package com.getcoffe.app.data.cashier

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class ConfirmPaymentParams(
    @SerialName("p_order_id")
    val orderId: String,
    @SerialName("p_method")
    val method: String,
    @SerialName("p_cash_received")
    val cashReceived: Double? = null
)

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

        return SupabaseClient.client.postgrest
            .rpc(
                function = "confirm_cashier_payment",
                parameters = ConfirmPaymentParams(
                    orderId = orderId,
                    method = method,
                    cashReceived = cashReceived
                )
            )
            .decodeSingle<CashierPaymentResult>()
    }
}
