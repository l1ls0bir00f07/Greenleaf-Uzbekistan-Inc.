package com.example.auth

import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class TelegramVerifySession(
    val sessionId: String,
    val botUrl: String,
    val expiresInSec: Int
)

sealed interface TelegramVerifyStatus {
    data object Pending : TelegramVerifyStatus
    data class Verified(val phoneE164: String) : TelegramVerifyStatus
    data object Expired : TelegramVerifyStatus
}

class PhoneVerificationException(
    val code: String,
    override val message: String
) : Exception(message)

internal suspend fun fetchFirebaseIdToken(): String? {
    val user = Firebase.auth.currentUser ?: return null
    return try {
        user.getIdToken(false).await().token
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}

class PhoneVerificationApi(
    rawBaseUrl: String = BuildConfig.GREENLEAF_BACKEND_BASE_URL,
    private val idTokenProvider: suspend () -> String? = ::fetchFirebaseIdToken,
    private val allowLoopbackHttpForTests: Boolean = false
) {
    private val normalizedBaseUrl: String = rawBaseUrl.trim().trimEnd('/')

    fun isConfigured(): Boolean {
        if (normalizedBaseUrl.isBlank()) return false
        if (normalizedBaseUrl.equals("UNCONFIGURED", ignoreCase = true)) return false
        if (normalizedBaseUrl.contains("greenleaf.invalid", ignoreCase = true)) return false
        if (normalizedBaseUrl.contains("github.com", ignoreCase = true)) return false
        return normalizedBaseUrl.startsWith("https://", ignoreCase = true) ||
            (allowLoopbackHttpForTests &&
                (normalizedBaseUrl.startsWith("http://127.0.0.1:", ignoreCase = true) ||
                    normalizedBaseUrl.startsWith("http://localhost:", ignoreCase = true)))
    }

    suspend fun startSession(langCode: String): Result<TelegramVerifySession> {
        if (!isConfigured()) {
            return Result.failure(
                PhoneVerificationException("unconfigured", "Verification backend URL is not configured")
            )
        }
        val idToken = idTokenProvider()
        if (idToken.isNullOrBlank()) {
            return Result.failure(
                PhoneVerificationException("auth_required", "User authentication token is missing")
            )
        }

        val normalizedLang = if (langCode.equals("uz", ignoreCase = true)) "uz" else "ru"

        return try {
            withContext(Dispatchers.IO) {
                val url = URL("$normalizedBaseUrl/api/v1/phone-verify/start")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 45_000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $idToken")
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val payload = JSONObject().put("lang", normalizedLang).toString()
                    conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

                    val code = conn.responseCode
                    val body = readResponseBody(conn, code)
                    when (code) {
                        in 200..299 -> parseStartResponse(body)
                        401 -> Result.failure(
                            PhoneVerificationException("auth_required", "Authentication expired")
                        )
                        429 -> Result.failure(
                            PhoneVerificationException("rate_limited", "Too many requests")
                        )
                        503 -> Result.failure(
                            PhoneVerificationException("unavailable", "Verification service unavailable")
                        )
                        else -> Result.failure(
                            PhoneVerificationException("network", "Verification start failed (HTTP $code)")
                        )
                    }
                } finally {
                    conn.disconnect()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(PhoneVerificationException("network", e.localizedMessage ?: "Network error"))
        } catch (e: Exception) {
            Result.failure(PhoneVerificationException("invalid_response", e.localizedMessage ?: "Unexpected error"))
        }
    }

    suspend fun pollStatus(sessionId: String): Result<TelegramVerifyStatus> {
        if (!isConfigured()) {
            return Result.failure(
                PhoneVerificationException("unconfigured", "Verification backend URL is not configured")
            )
        }
        val idToken = idTokenProvider()
        if (idToken.isNullOrBlank()) {
            return Result.failure(
                PhoneVerificationException("auth_required", "User authentication token is missing")
            )
        }

        val encodedSession = URLEncoder.encode(sessionId, Charsets.UTF_8.name())

        return try {
            withContext(Dispatchers.IO) {
                val url = URL("$normalizedBaseUrl/api/v1/phone-verify/status?session=$encodedSession")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    setRequestProperty("Authorization", "Bearer $idToken")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val code = conn.responseCode
                    val body = readResponseBody(conn, code)
                    when (code) {
                        in 200..299 -> parseStatusResponse(body)
                        401 -> Result.failure(
                            PhoneVerificationException("auth_required", "Authentication expired")
                        )
                        403 -> Result.failure(
                            PhoneVerificationException("forbidden", "Session belongs to another account")
                        )
                        429 -> Result.failure(
                            PhoneVerificationException("rate_limited", "Too many requests")
                        )
                        503 -> Result.failure(
                            PhoneVerificationException("unavailable", "Verification service unavailable")
                        )
                        else -> Result.failure(
                            PhoneVerificationException("network", "Status check failed (HTTP $code)")
                        )
                    }
                } finally {
                    conn.disconnect()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(PhoneVerificationException("network", e.localizedMessage ?: "Network error"))
        } catch (e: Exception) {
            Result.failure(PhoneVerificationException("invalid_response", e.localizedMessage ?: "Unexpected error"))
        }
    }

    private fun readResponseBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    private fun parseStartResponse(body: String): Result<TelegramVerifySession> {
        return try {
            val json = JSONObject(body)
            val sessionId = json.optString("sessionId").trim()
            val botUrl = json.optString("botUrl").trim()
            val expiresInSec = json.optInt("expiresInSec", 300).coerceIn(30, 600)

            val validSession = SESSION_TOKEN_REGEX.matches(sessionId)
            val validBotUrl = botUrl.startsWith("https://t.me/", ignoreCase = true)
            if (!validSession || !validBotUrl) {
                return Result.failure(
                    PhoneVerificationException("invalid_response", "Invalid verification session response")
                )
            }
            Result.success(
                TelegramVerifySession(
                    sessionId = sessionId,
                    botUrl = botUrl,
                    expiresInSec = expiresInSec
                )
            )
        } catch (e: Exception) {
            Result.failure(
                PhoneVerificationException("invalid_response", "Failed to parse verification session")
            )
        }
    }

    private fun parseStatusResponse(body: String): Result<TelegramVerifyStatus> {
        return try {
            val json = JSONObject(body)
            when (json.optString("status").trim().lowercase()) {
                "pending" -> Result.success(TelegramVerifyStatus.Pending)
                "expired" -> Result.success(TelegramVerifyStatus.Expired)
                "verified" -> {
                    val phone = json.optString("phoneE164").trim()
                    if (!UZ_E164_REGEX.matches(phone)) {
                        Result.failure(
                            PhoneVerificationException("invalid_response", "Invalid verified phone format")
                        )
                    } else {
                        Result.success(TelegramVerifyStatus.Verified(phone))
                    }
                }
                else -> Result.failure(
                    PhoneVerificationException("invalid_response", "Unknown verification status")
                )
            }
        } catch (e: Exception) {
            Result.failure(
                PhoneVerificationException("invalid_response", "Failed to parse verification status")
            )
        }
    }

    companion object {
        private val SESSION_TOKEN_REGEX = Regex("^[A-Za-z0-9_-]{32}$")
        private val UZ_E164_REGEX = Regex("^\\+998\\d{9}$")
    }
}
