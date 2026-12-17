package com.example.data

import com.example.security.SafeLogger
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    // Never log customer email addresses, phone numbers, provider PII, or raw tokens.
    val errorInfoJson = JSONObject().apply {
        put("error", SafeLogger.sanitize(rootError.message ?: rootError.javaClass.simpleName))
        put("operationType", operationType.value)
        put("path", path)
        put("authenticated", currentUser != null)
        put("emailVerified", currentUser?.isEmailVerified ?: false)
    }

    val jsonString = errorInfoJson.toString()
    SafeLogger.e("FirestoreError", "Firestore operation failed: $jsonString")
    return jsonString
}
