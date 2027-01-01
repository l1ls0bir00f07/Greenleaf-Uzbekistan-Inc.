package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.TavenForestGreen
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenWhite
import java.io.File
import kotlin.math.abs

private val AvatarPalette = listOf(
    TavenIndigo,
    TavenForestGreen,
    Color(0xFF0E7490),
    Color(0xFF7C3AED),
    Color(0xFFBE185D),
    Color(0xFFB45309)
)

fun computeAvatarInitials(displayName: String, fallback: String = "TV"): String {
    val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val letters = parts.take(2).mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }.joinToString("")
    return letters.ifBlank { fallback }
}

private fun pickAvatarColor(seed: String): Color {
    if (seed.isBlank()) return TavenIndigo
    return AvatarPalette[abs(seed.hashCode()) % AvatarPalette.size]
}

/**
 * Reusable circular user avatar that prefers a device-local preview file when provided,
 * then falls back to the cloud-synced HTTPS avatarUrl (Google photo or uploaded photo),
 * and cleanly displays deterministic colored initials when unavailable or on error.
 */
@Composable
fun UserAvatar(
    displayName: String,
    avatarUrl: String? = null,
    localAvatarPath: String? = null,
    size: Dp = 44.dp,
    fontSize: TextUnit = (size.value * 0.36f).coerceIn(11f, 28f).sp,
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

    val initials = remember(displayName) { computeAvatarInitials(displayName) }
    val bg = containerColor ?: remember(displayName) { pickAvatarColor(displayName) }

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
            if (model != null && !imageFailed) {
                AsyncImage(
                    model = model,
                    contentDescription = displayName.ifBlank { "Avatar" },
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TavenWhite,
                    maxLines = 1
                )
            }
        }
    }
}
