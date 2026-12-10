package com.getcoffe.app.data.auth

import com.getcoffe.app.data.remote.SupabaseClient
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.auth

object AuthRepository {
    private val auth
        get() = SupabaseClient.client.auth

    suspend fun hasSession(): Boolean {
        return auth.currentSessionOrNull() != null
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signOut() {
        auth.signOut()
    }
}
