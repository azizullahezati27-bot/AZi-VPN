package com.azi.vpn.backend

import com.azi.vpn.BuildConfig

/**
 * Public client configuration only.
 *
 * The publishable key is intended for mobile clients and must always be
 * combined with Supabase Auth and database Row Level Security policies.
 * Never place a service-role key or server/private key in this app.
 */
object SupabaseClientConfig {
    val projectUrl: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    val publishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()

    val isConfigured: Boolean
        get() = projectUrl.startsWith("https://") &&
            publishableKey.isNotBlank()

    fun statusMessage(): String = if (isConfigured) {
        "AZi VPN account service configuration is present."
    } else {
        "Shared account is not configured. Set AZI_SUPABASE_URL and AZI_SUPABASE_PUBLISHABLE_KEY for the dedicated AZi VPN project."
    }
}
