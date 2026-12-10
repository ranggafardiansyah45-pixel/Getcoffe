package com.getcoffe.app.data.profile

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StaffProfileDto(
    @SerialName("full_name")
    val fullName: String? = null
)

@Serializable
data class StaffMembershipDto(
    @SerialName("outlet_id")
    val outletId: String,
    val role: String
)

@Serializable
data class StaffOutletDto(
    val name: String
)

data class StaffContext(
    val userId: String,
    val email: String?,
    val fullName: String?,
    val role: String,
    val outletId: String,
    val outletName: String
)

object StaffProfileRepository {

    suspend fun getCurrentStaffContext(): StaffContext {
        val client = SupabaseClient.client

        val user = client.auth.currentSessionOrNull()?.user
            ?: error("Sesi pengguna tidak ditemukan. Silakan login kembali.")

        val userId = user.id

        val profile = client.postgrest["staff_profiles"]
            .select {
                filter {
                    eq("user_id", userId)
                }
            }
            .decodeSingle<StaffProfileDto>()

        val membership = client.postgrest["outlet_members"]
            .select {
                filter {
                    eq("user_id", userId)
                }
            }
            .decodeSingle<StaffMembershipDto>()

        val outlet = client.postgrest["outlets"]
            .select {
                filter {
                    eq("id", membership.outletId)
                }
            }
            .decodeSingle<StaffOutletDto>()

        return StaffContext(
            userId = userId,
            email = user.email,
            fullName = profile.fullName,
            role = membership.role,
            outletId = membership.outletId,
            outletName = outlet.name
        )
    }
}
