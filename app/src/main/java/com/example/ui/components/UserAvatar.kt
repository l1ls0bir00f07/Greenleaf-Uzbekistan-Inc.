package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File

private val DefaultAvatarBg = Color(0xFF5A5A5A)
private val DefaultAvatarSilhouette = Color(0xFFCFCFCF)

fun computeAvatarInitials(displayName: String, fallback: String = "TV"): String {
    val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val letters = parts.take(2).mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }.joinToString("")
    return letters.ifBlank { fallback }
}

/**
 * Reusable circular user avatar that prefers a device-local preview file when provided,
 * then falls back to the cloud-synced HTTPS avatarUrl (Google photo or uploaded photo),
 * and renders a clean default person silhouette when no avatar is set or loading fails.
 */
@Composable
fun UserAvatar(
    displayName: String,
    avatarUrl: String? = null,
    localAvatarPath: String? = null,
    size: Dp = 44.dp,
    @Suppress("UNUSED_PARAMETER") fontSize: TextUnit = (size.value * 0.36f).coerceIn(11f, 28f).sp,
    containerColor: Color? = null,
    border: BorderStroke? = null,
    modifier: Modifier = Modifier
) {
    val localFile = remember(localAvatarPath) {
        localAvatarPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }
    val cleanCloudUrl = remember(avatarUrl) {
        avatarUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
        }
    }
    val model: Any? = localFile ?: cleanCloudUrl
    var imageFailed by remember(model) { mutableStateOf(false) }

    val showPhoto = model != null && !imageFailed
    val bg = if (showPhoto && containerColor != null) containerColor else DefaultAvatarBg

    Surface(
        shape = CircleShape,
        color = bg,
        border = border,
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            if (showPhoto) {
                AsyncImage(
                    model = model,
                    contentDescription = displayName.ifBlank { "Avatar" },
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                DefaultPersonSilhouette(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun DefaultPersonSilhouette(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clip(CircleShape)) {
        val w = this.size.width
        val h = this.size.height
        // Background circle
        drawCircle(color = DefaultAvatarBg)
        // Head circle
        drawCircle(
            color = DefaultAvatarSilhouette,
            radius = w * 0.19f,
            center = Offset(w * 0.5f, h * 0.37f)
        )
        // Shoulders dome clipped by CircleShape
        drawCircle(
            color = DefaultAvatarSilhouette,
            radius = w * 0.36f,
            center = Offset(w * 0.5f, h * 0.96f)
        )
    }
}
