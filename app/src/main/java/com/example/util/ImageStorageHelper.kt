package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlin.math.max

object ImageStorageHelper {
    private const val MAX_DIMENSION_PX = 1080
    private const val MAX_UPLOAD_BYTES = 4 * 1024 * 1024
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000

    /**
     * Used strictly for device-local user profile avatars.
     * NEVER write the returned file:// URI into shared Firestore catalog documents.
     */
    fun copyPickedImageToInternalStorage(context: Context, sourceUri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "product_images")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "prod_${UUID.randomUUID().toString().take(10)}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            Uri.fromFile(file).toString()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Accepts only public HTTP(S) image URLs suitable for cross-device catalog sync.
     * Rejects device-local file:// and content:// paths as well as unsafe schemes.
     */
    fun sanitizeCloudImageUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 600) return null
        val lower = trimmed.lowercase()
        return if (lower.startsWith("https://") || lower.startsWith("http://")) {
            trimmed
        } else {
            null
        }
    }

    /**
     * Compresses the selected image to JPEG and uploads it to the backend so every
     * device renders the same cloud HTTPS URL. Never returns a local file:// fallback.
     */
    suspend fun uploadProductImageToCloud(
        context: Context,
        sourceUri: Uri,
        backendBaseUrl: String,
        idToken: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanBase = backendBaseUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("https://") && !cleanBase.startsWith("http://")) {
            return@withContext Result.failure(IllegalStateException("Backend URL is not configured"))
        }
        if (idToken.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Authentication required to upload images"))
        }

        val jpegBytes = compressUriToJpeg(context, sourceUri)
            ?: return@withContext Result.failure(IllegalStateException("Could not read selected image"))

        if (jpegBytes.size > MAX_UPLOAD_BYTES) {
            return@withContext Result.failure(IllegalStateException("Image is too large after compression"))
        }

        var conn: HttpURLConnection? = null
        try {
            val endpoint = URL("$cleanBase/api/v1/admin/upload-image")
            conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Authorization", "Bearer $idToken")
                setRequestProperty("Content-Type", "image/jpeg")
                setFixedLengthStreamingMode(jpegBytes.size)
            }
            conn.outputStream.use { out -> out.write(jpegBytes) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching { JSONObject(bodyText).optString("error") }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: "Upload failed (HTTP $code)"
                return@withContext Result.failure(IllegalStateException(errMsg))
            }

            val returnedUrl = runCatching { JSONObject(bodyText).optString("imageUrl") }.getOrNull()
            val safeUrl = sanitizeCloudImageUrl(returnedUrl)
                ?: return@withContext Result.failure(IllegalStateException("Server returned invalid image URL"))
            Result.success(safeUrl)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun compressUriToJpeg(context: Context, sourceUri: Uri): ByteArray? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return null

            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scale = if (max(decoded.width, decoded.height) > MAX_DIMENSION_PX) {
                MAX_DIMENSION_PX.toFloat() / max(decoded.width, decoded.height).toFloat()
            } else {
                1f
            }
            val finalBitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            if (finalBitmap !== decoded) finalBitmap.recycle()
            decoded.recycle()
            out.toByteArray()
        } catch (_: Exception) {
            null
        }
    }
}
