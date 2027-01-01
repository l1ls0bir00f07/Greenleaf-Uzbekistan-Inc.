package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.UUID
import kotlin.math.max

object ImageStorageHelper {
    private const val MAX_PRODUCT_DIMENSION_PX = 1080
    private const val MAX_AVATAR_DIMENSION_PX = 512
    private const val MAX_UPLOAD_BYTES = 4 * 1024 * 1024
    private const val CONNECT_TIMEOUT_MS = 30_000
    private const val READ_TIMEOUT_MS = 45_000

    /**
     * Used strictly for device-local preview avatars.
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
     * Compresses the selected image to an orientation-corrected JPEG and uploads it to the
     * admin image endpoint so every device renders the same cloud HTTPS URL.
     */
    suspend fun uploadProductImageToCloud(
        context: Context,
        sourceUri: Uri,
        backendBaseUrl: String,
        idToken: String?,
        tokenRefresher: (suspend () -> String?)? = null
    ): Result<String> = uploadImageToEndpoint(
        context = context,
        sourceUri = sourceUri,
        backendBaseUrl = backendBaseUrl,
        endpointPath = "/api/v1/admin/upload-image",
        responseField = "imageUrl",
        maxDimensionPx = MAX_PRODUCT_DIMENSION_PX,
        jpegQuality = 82,
        idToken = idToken,
        tokenRefresher = tokenRefresher
    )

    /**
     * Compresses a user profile avatar to a small orientation-corrected JPEG and uploads it
     * to the authenticated user avatar endpoint.
     */
    suspend fun uploadAvatarToCloud(
        context: Context,
        sourceUri: Uri,
        backendBaseUrl: String,
        idToken: String?,
        tokenRefresher: (suspend () -> String?)? = null
    ): Result<String> = uploadImageToEndpoint(
        context = context,
        sourceUri = sourceUri,
        backendBaseUrl = backendBaseUrl,
        endpointPath = "/api/v1/me/avatar",
        responseField = "avatarUrl",
        maxDimensionPx = MAX_AVATAR_DIMENSION_PX,
        jpegQuality = 84,
        idToken = idToken,
        tokenRefresher = tokenRefresher
    )

    private suspend fun uploadImageToEndpoint(
        context: Context,
        sourceUri: Uri,
        backendBaseUrl: String,
        endpointPath: String,
        responseField: String,
        maxDimensionPx: Int,
        jpegQuality: Int,
        idToken: String?,
        tokenRefresher: (suspend () -> String?)?
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanBase = backendBaseUrl.trim().trimEnd('/')
        if (!cleanBase.startsWith("https://") && !cleanBase.startsWith("http://")) {
            return@withContext Result.failure(IllegalStateException("Сервер загрузки не настроен (URL)"))
        }
        val initialToken = idToken?.takeIf { it.isNotBlank() } ?: tokenRefresher?.invoke()
        if (initialToken.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Требуется повторный вход в аккаунт"))
        }

        val jpegBytes = compressUriToJpeg(context, sourceUri, maxDimensionPx, jpegQuality)
            ?: return@withContext Result.failure(IllegalStateException("Не удалось прочитать выбранное фото"))

        if (jpegBytes.size > MAX_UPLOAD_BYTES) {
            return@withContext Result.failure(IllegalStateException("Фото слишком большое даже после сжатия"))
        }

        var tokenToUse = initialToken
        var attempt = 0
        var lastError: Exception = IllegalStateException("Ошибка загрузки фото")

        while (attempt < 2) {
            attempt += 1
            var conn: HttpURLConnection? = null
            try {
                val endpoint = URL("$cleanBase$endpointPath")
                conn = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Authorization", "Bearer $tokenToUse")
                    setRequestProperty("Content-Type", "image/jpeg")
                    setFixedLengthStreamingMode(jpegBytes.size)
                }
                conn.outputStream.use { out -> out.write(jpegBytes) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val bodyText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                if (code == 401 && attempt == 1 && tokenRefresher != null) {
                    val refreshed = tokenRefresher()
                    if (!refreshed.isNullOrBlank()) {
                        tokenToUse = refreshed
                        continue
                    }
                }

                if (code !in 200..299) {
                    val errMsg = runCatching { JSONObject(bodyText).optString("error") }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: when (code) {
                            401 -> "Нет доступа к загрузке (HTTP 401)"
                            413 -> "Фото превышает 5 MB (HTTP 413)"
                            502, 503, 504 -> "Сервер просыпается, повторите через пару секунд (HTTP $code)"
                            else -> "Ошибка загрузки (HTTP $code)"
                        }
                    return@withContext Result.failure(IllegalStateException(errMsg))
                }

                val parsed = runCatching { JSONObject(bodyText) }.getOrNull()
                val returnedUrl = parsed?.optString(responseField)?.takeIf { it.isNotBlank() }
                    ?: parsed?.optString("imageUrl")
                val safeUrl = sanitizeCloudImageUrl(returnedUrl)
                    ?: return@withContext Result.failure(IllegalStateException("Сервер вернул некорректный адрес фото"))
                return@withContext Result.success(safeUrl)
            } catch (e: SocketTimeoutException) {
                lastError = IllegalStateException("Сервер долго отвечает (возможно просыпается). Повторите попытку.", e)
                if (attempt == 1) continue
            } catch (e: Exception) {
                lastError = e
                return@withContext Result.failure(e)
            } finally {
                conn?.disconnect()
            }
        }
        Result.failure(lastError)
    }

    private fun readExifRotationDegrees(context: Context, sourceUri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                val exif = ExifInterface(input)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    private fun compressUriToJpeg(
        context: Context,
        sourceUri: Uri,
        maxDimensionPx: Int,
        initialQuality: Int
    ): ByteArray? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return null

            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > maxDimensionPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotation = readExifRotationDegrees(context, sourceUri)
            val rotated = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val scale = if (max(rotated.width, rotated.height) > maxDimensionPx) {
                maxDimensionPx.toFloat() / max(rotated.width, rotated.height).toFloat()
            } else {
                1f
            }
            val finalBitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    rotated,
                    (rotated.width * scale).toInt().coerceAtLeast(1),
                    (rotated.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also {
                    if (it !== rotated) rotated.recycle()
                }
            } else {
                rotated
            }

            val out = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, initialQuality, out)
            if (out.size() > MAX_UPLOAD_BYTES) {
                out.reset()
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 64, out)
            }
            finalBitmap.recycle()
            out.toByteArray()
        } catch (_: Exception) {
            null
        }
    }
}
