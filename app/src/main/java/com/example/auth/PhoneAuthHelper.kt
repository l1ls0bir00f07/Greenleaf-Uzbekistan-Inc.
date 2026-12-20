package com.example.auth

import android.content.Context
import com.example.security.SafeLogger
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

data class PhoneCodeSession(
    val verificationId: String,
    val resendToken: PhoneAuthProvider.ForceResendingToken?
)

fun startPhoneVerification(
    context: Context,
    phoneE164: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    scope: CoroutineScope,
    onInstantVerified: (String) -> Unit,
    onCodeSent: (PhoneCodeSession) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity()
    if (activity == null) {
        onError("Unable to start SMS verification without an Activity context")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                val linkRes = linkCredentialToCurrentUser(credential)
                linkRes.onSuccess {
                    val linkedPhone = Firebase.auth.currentUser?.phoneNumber.orEmpty().ifBlank { phoneE164 }
                    onInstantVerified(linkedPhone)
                }.onFailure { err ->
                    onError(err.localizedMessage ?: "Failed to link verified phone number")
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            SafeLogger.w("PhoneAuth", "Phone verification failed", e)
            val msg = when (e) {
                is FirebaseAuthInvalidCredentialsException ->
                    e.localizedMessage ?: "Invalid phone number or verification request"
                is FirebaseTooManyRequestsException ->
                    "Too many SMS requests. Please wait and try again."
                else -> e.localizedMessage ?: "SMS verification failed"
            }
            onError(msg)
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(PhoneCodeSession(verificationId = verificationId, resendToken = token))
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(phoneE164)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }

    PhoneAuthProvider.verifyPhoneNumber(builder.build())
}

suspend fun verifyOtpAndLinkPhone(
    verificationId: String,
    smsCode: String,
    phoneE164: String
): Result<String> {
    return try {
        val credential = PhoneAuthProvider.getCredential(verificationId, smsCode.trim())
        val res = linkCredentialToCurrentUser(credential)
        res.map {
            Firebase.auth.currentUser?.phoneNumber.orEmpty().ifBlank { phoneE164 }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private suspend fun linkCredentialToCurrentUser(credential: PhoneAuthCredential): Result<Unit> {
    val user = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("User is not signed in"))
    return try {
        if (user.phoneNumber.isNullOrBlank()) {
            try {
                user.linkWithCredential(credential).await()
            } catch (collision: FirebaseAuthUserCollisionException) {
                SafeLogger.w("PhoneAuth", "Phone credential already linked; updating current user phone", collision)
                user.updatePhoneNumber(credential).await()
            }
        } else {
            user.updatePhoneNumber(credential).await()
        }
        try {
            user.reload().await()
        } catch (_: Exception) {
            // Keep linked credential even if optional reload hits transient network hiccup
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
