package com.getcoffe.app

object SupabaseConfig {
    const val URL = BuildConfig.SUPABASE_URL
    const val PUBLISHABLE_KEY = BuildConfig.SUPABASE_PUBLISHABLE_KEY

    val isConfigured: Boolean
        get() = URL.isNotBlank() && PUBLISHABLE_KEY.isNotBlank()
}
