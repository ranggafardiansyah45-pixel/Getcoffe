package com.getcoffe.app.data.notification

import com.getcoffe.app.data.profile.StaffProfileRepository
import com.getcoffe.app.data.remote.SupabaseClient
import com.google.firebase.messaging.FirebaseMessaging
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
private data class PushDeviceTokenDto(
    val token: String,
    @SerialName("user_id") val userId: String,
    @SerialName("outlet_id") val outletId: String,
    val platform: String = "android",
    @SerialName("updated_at") val updatedAt: String
)

object PushTokenRepository {

    suspend fun registerCurrentDeviceToken() {
        val token = FirebaseMessaging.getInstance().token.await()
        registerToken(token)
    }

    suspend fun registerToken(token: String) {
        if (token.isBlank()) return

        val staff = StaffProfileRepository.getCurrentStaffContext()

        SupabaseClient.client.postgrest["push_device_tokens"].upsert(
            PushDeviceTokenDto(
                token = token,
                userId = staff.userId,
                outletId = staff.outletId,
                updatedAt = Instant.now().toString()
            )
        ) {
            onConflict = "token"
        }
    }

    suspend fun unregisterCurrentDeviceToken() {
        val token = FirebaseMessaging.getInstance().token.await()

        SupabaseClient.client.postgrest["push_device_tokens"].delete {
            filter {
                eq("token", token)
            }
        }
    }
}
