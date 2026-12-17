package com.example.security

import android.util.Log
import com.example.BuildConfig

/**
 * Security-hardened logger that suppresses verbose/sensitive output in release builds
 * and redacts emails, phone numbers, API keys, tokens, and geographic coordinates.
 */
object SafeLogger {
    private val emailRegex = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
    private val phoneRegex = Regex("""\+?998[\s\-]?\d{2}[\s\-]?\d{3}[\s\-]?\d{2}[\s\-]?\d{2}|\+\d{10,15}""")
    private val coordsRegex = Regex("""-?\d{2}\.\d{4,}\s*,\s*-?\d{2}\.\d{4,}""")
    private val secretParamRegex = Regex("""(?i)(apikey|api_key|key|token|authorization|bearer|secret)=?[^\s&"']+""")

    fun sanitize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(emailRegex) { "[REDACTED_EMAIL]" }
            .replace(phoneRegex) { "[REDACTED_PHONE]" }
            .replace(coordsRegex) { "[REDACTED_COORDS]" }
            .replace(secretParamRegex) { "${it.groupValues[1]}=[REDACTED]" }
    }

    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, sanitize(message))
        }
    }

    fun w(tag: String, message: String, error: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            Log.w(tag, sanitize(message), error)
        } else {
            Log.w(tag, sanitize(message))
        }
    }

    fun e(tag: String, message: String, error: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            Log.e(tag, sanitize(message), error)
        } else {
            Log.e(tag, sanitize(message))
        }
    }
}
