package com.example.auth

import com.example.BuildConfig
import com.example.data.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class PhoneVerifySession(
    val sessionId: String,
    val botUrl: String,
    val expiresInSec: Int
)

data class PhoneVerifyStatus(
    val status: String,
    val phoneE164: String?
)

class PhoneVerificationApi(
    private val backendBaseUrl: String = BuildConfig.GREENLEAF_BACKEND_BASE_URL
) {
    suspend fun start(language: AppLanguage): PhoneVerifySession {
        val response = request(
            path = "/api/v1/phone-verify/start",
            method = "POST",
            body = JSONObject().put("lang", language.code)
        )
        val botUrl = response.optString("botUrl")
        if (!botUrl.startsWith("https://t.me/")) {
            throw IOException("The verification service returned an invalid Telegram link")
        }
        return PhoneVerifySession(
            sessionId = response.optString("sessionId").takeIf { it.isNotBlank() }
                ?: throw IOException("The verification service returned an invalid session"),
            botUrl = botUrl,
            expiresInSec = response.optInt("expiresInSec").takeIf { it > 0 }
                ?: throw IOException("The verification service returned an invalid expiration time")
        )
    }

    suspend fun status(sessionId: String): PhoneVerifyStatus {
        val response = request(
            path = "/api/v1/phone-verify/status?session=$sessionId",
            method = "GET"
        )
        val status = response.optString("status")
        if (status !in setOf("pending", "verified", "expired")) {
            throw IOException("The verification service returned an invalid status")
        }
        val phone = response.optString("phoneE164").takeIf { it.isNotBlank() && it != "null" }
        if (status == "verified" && phone?.matches(Regex("^\\+998\\d{9}$")) != true) {
            throw IOException("The verification service returned an invalid phone number")
        }
        return PhoneVerifyStatus(status, phone)
    }

    private suspend fun request(path: String, method: String, body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val baseUrl = backendBaseUrl.trim().trimEnd('/')
            if (!baseUrl.startsWith("https://", ignoreCase = true)) {
                throw IOException("Phone verification requires a configured HTTPS backend")
            }
            val user = Firebase.auth.currentUser ?: throw IOException("Sign in again to verify your phone")
            val idToken = user.getIdToken(false).await().token
                ?: throw IOException("Could not authenticate with the verification service")
            val url = URL("$baseUrl$path")
            if (url.protocol != "https") {
                throw IOException("Phone verification requires a configured HTTPS backend")
            }
            val connection = url.openConnection() as? HttpsURLConnection
                ?: throw IOException("Phone verification requires a configured HTTPS backend")
            try {
                connection.requestMethod = method
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Authorization", "Bearer $idToken")
                connection.setRequestProperty("Accept", "application/json")
                if (body != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                }
                if (connection.responseCode !in 200..299) {
                    throw IOException("Phone verification service is unavailable. Please try again.")
                }
                val responseText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                JSONObject(responseText)
            } finally {
                connection.disconnect()
            }
        }
}
