package com.azi.vpn.backend

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AziAuthSession(
    val accessToken: String,
    val refreshToken: String,
    val email: String
)

/**
 * Supabase email OTP client.
 * Uses only the public publishable key; authorization is enforced by Supabase Auth/RLS.
 */
object SupabaseEmailAuth {
    fun requestEmailCode(email: String) {
        require(SupabaseClientConfig.isConfigured) {
            "AZi VPN backend is not configured yet."
        }
        require(email.matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))) {
            "Enter a valid email address."
        }

        val body = JSONObject()
            .put("email", email.trim())
            .put("create_user", true)
        request("/auth/v1/otp", body)
    }

    fun verifyEmailCode(email: String, code: String): AziAuthSession {
        require(SupabaseClientConfig.isConfigured) {
            "AZi VPN backend is not configured yet."
        }
        require(code.matches(Regex("^\\d{6}$"))) {
            "Enter the six-digit code from your email."
        }

        val body = JSONObject()
            .put("type", "email")
            .put("email", email.trim())
            .put("token", code.trim())
        val response = request("/auth/v1/verify", body)
        val accessToken = response.optString("access_token")
        val refreshToken = response.optString("refresh_token")
        require(accessToken.isNotBlank() && refreshToken.isNotBlank()) {
            "The server did not return a valid login session."
        }
        val userEmail = response.optJSONObject("user")?.optString("email")
            ?.takeIf { it.isNotBlank() } ?: email.trim()
        return AziAuthSession(accessToken, refreshToken, userEmail)
    }

    fun refreshSession(refreshToken: String, email: String): AziAuthSession {
        require(SupabaseClientConfig.isConfigured) {
            "AZi VPN backend is not configured yet."
        }
        require(refreshToken.isNotBlank()) { "The saved refresh token is missing." }
        val body = JSONObject().put("refresh_token", refreshToken)
        val response = request("/auth/v1/token?grant_type=refresh_token", body)
        val access = response.optString("access_token")
        val refresh = response.optString("refresh_token").ifBlank { refreshToken }
        require(access.isNotBlank()) { "The server could not refresh this login session." }
        val userEmail = response.optJSONObject("user")?.optString("email")
            ?.takeIf { it.isNotBlank() } ?: email
        return AziAuthSession(access, refresh, userEmail)
    }

    private fun request(path: String, body: JSONObject): JSONObject {
        val endpoint = URL(SupabaseClientConfig.projectUrl + path)
        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("apikey", SupabaseClientConfig.publishableKey)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }

        try {
            connection.outputStream.use { output ->
                output.write(body.toString().toByteArray(Charsets.UTF_8))
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching {
                    JSONObject(responseText).optString("msg")
                        .ifBlank { JSONObject(responseText).optString("message") }
                }.getOrNull().orEmpty()
                throw IllegalStateException(message.ifBlank { "Email authentication failed (HTTP $status)." })
            }
            return if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
        } finally {
            connection.disconnect()
        }
    }
}
