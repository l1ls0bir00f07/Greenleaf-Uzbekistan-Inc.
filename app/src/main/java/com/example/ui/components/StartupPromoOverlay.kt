package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.AppLanguage
import com.example.data.HomeBannerItem
import com.example.data.HomeBannerKind
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoDeep
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenObsidian
import com.example.ui.theme.TavenWhite

val PromoBackgroundPresets = listOf(
    "#DDE1FF" to "Лаванда",
    "#111318" to "Ночной",
    "#FFFFFF" to "Белый",
    "#EEF0FF" to "Индиго",
    "#FFF3D6" to "Кремовый",
    "#E8F7EE" to "Мята",
    "#FFEFF0" to "Коралл"
)

val PromoButtonPresets = listOf(
    "#4244E6" to "Индиго",
    "#FFFFFF" to "Белый",
    "#111318" to "Чёрный",
    "#7C3AED" to "Фиолет",
    "#12A150" to "Зелёный",
    "#FF5A5F" to "Коралл"
)

fun parseHexColorOrDefault(raw: String?, defaultColor: Color): Color {
    val cleaned = raw?.trim().orEmpty()
    if (!cleaned.matches(Regex("^#[0-9A-Fa-f]{6}$"))) return defaultColor
    return try {
        Color(android.graphics.Color.parseColor(cleaned))
    } catch (_: Exception) {
        defaultColor
    }
}

private fun isColorDark(color: Color): Boolean {
    val luminance = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return luminance < 0.52f
}

/**
 * Full-screen launch story promo (matching reference screenshot 1):
 * - Thin animated auto-progress bar at top (pauses while finger held down)
 * - Close button (X) top-right
 * - Optional playful geometric background accents
 * - Centered bold headline + subtitle
 * - Hero product/promo artwork + optional tilted price tag badge with crossed-out old price
 * - Full-width rounded CTA button wired to real navigation target
 */
@Composable
fun StartupPromoStoryOverlay(
    banner: HomeBannerItem,
    lang: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onAction: (HomeBannerItem) -> Unit,
    autoCloseEnabled: Boolean = true
) {
    val bgColor = remember(banner.bgColorHex) {
        parseHexColorOrDefault(banner.bgColorHex, Color(0xFFDDE1FF))
    }
    val defaultText = if (isColorDark(bgColor)) TavenWhite else TavenObsidian
    val textColor = remember(banner.textColorHex, defaultText) {
        parseHexColorOrDefault(banner.textColorHex, defaultText)
    }
    val defaultBtnBg = if (isColorDark(bgColor)) TavenWhite else TavenWhite
    val btnBg = remember(banner.buttonColorHex, defaultBtnBg) {
        parseHexColorOrDefault(banner.buttonColorHex, defaultBtnBg)
    }
    val defaultBtnText = if (isColorDark(btnBg)) TavenWhite else TavenIndigoDeep
    val btnTextColor = remember(banner.buttonTextColorHex, defaultBtnText) {
        parseHexColorOrDefault(banner.buttonTextColorHex, defaultBtnText)
    }

    val durationMs = (banner.durationSec.coerceIn(2L, 30L) * 1000L).toInt()
    val progress = remember(banner.id, durationMs) { Animatable(0f) }
    var isPaused by remember { mutableStateOf(false) }

    LaunchedEffect(banner.id, isPaused, autoCloseEnabled) {
        if (!autoCloseEnabled) return@LaunchedEffect
        if (isPaused) {
            progress.stop()
            return@LaunchedEffect
        }
        val remaining = ((1f - progress.value).coerceIn(0f, 1f) * durationMs).toInt().coerceAtLeast(100)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = remaining, easing = LinearEasing)
        )
        if (progress.value >= 0.999f) {
            onDismiss()
        }
    }

    val ctaLabel = banner.localizedCta(lang).ifBlank { strings.promoDefaultCta }
    val title = banner.localizedTitle(lang)
    val subtitle = banner.localizedSubtitle(lang)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(bgColor)
            .pointerInput(banner.id) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    }
                )
            }
            .testTag("startup_promo_story_overlay")
    ) {
        // Playful floating circles (optional)
        if (banner.showDecorations) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = Color(0xFFFFEE00).copy(alpha = 0.9f),
                    radius = w * 0.10f,
                    center = Offset(w * 0.24f, h * 0.03f)
                )
                drawCircle(
                    color = Color(0xFF5B1AE8).copy(alpha = 0.88f),
                    radius = w * 0.095f,
                    center = Offset(w * 0.16f, h * 0.09f)
                )
                drawCircle(
                    color = Color(0xFF6B4EE6).copy(alpha = 0.72f),
                    radius = w * 0.085f,
                    center = Offset(w * 0.82f, h * 0.15f)
                )
                drawCircle(
                    color = Color(0xFF6B4EE6).copy(alpha = 0.65f),
                    radius = w * 0.07f,
                    center = Offset(w * 0.02f, h * 0.80f)
                )
                drawCircle(
                    color = Color(0xFF5B1AE8).copy(alpha = 0.88f),
                    radius = w * 0.10f,
                    center = Offset(w * 0.89f, h * 0.89f)
                )
                drawCircle(
                    color = Color(0xFFFFEE00).copy(alpha = 0.85f),
                    radius = w * 0.07f,
                    center = Offset(w * 0.78f, h * 0.94f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Story progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(textColor.copy(alpha = 0.20f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (autoCloseEnabled) progress.value.coerceIn(0f, 1f) else 0.55f)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(textColor.copy(alpha = 0.90f))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("startup_promo_close_btn")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = textColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.cancel,
                                tint = textColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.6f))

            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(320)) + scaleIn(initialScale = 0.94f, animationSpec = tween(360, easing = FastOutSlowInEasing)),
                exit = fadeOut()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = textColor.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Central artwork + optional tilted price tag
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(2.2f),
                contentAlignment = Alignment.Center
            ) {
                ProductVisual(
                    imageKey = banner.imageKey,
                    imageUrl = banner.imageUrl,
                    contentDescription = title,
                    targetSizePx = 900,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .heightIn(min = 210.dp, max = 330.dp)
                        .shadow(16.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(TavenWhite)
                )

                if (banner.priceLabel.isNotBlank() || banner.badgeText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFF000),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 22.dp)
                            .rotate(-6f)
                            .testTag("startup_promo_price_tag")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            if (banner.badgeText.isNotBlank()) {
                                Text(
                                    text = banner.badgeText.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TavenObsidian.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                            }
                            if (banner.priceLabel.isNotBlank()) {
                                Text(
                                    text = banner.priceLabel,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Black,
                                    color = TavenObsidian,
                                    maxLines = 1
                                )
                            }
                            if (banner.oldPriceLabel.isNotBlank()) {
                                Text(
                                    text = banner.oldPriceLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TavenObsidian.copy(alpha = 0.65f),
                                    textDecoration = TextDecoration.LineThrough,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.9f))

            Button(
                onClick = { onAction(banner) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnBg,
                    contentColor = btnTextColor
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .padding(bottom = 8.dp)
                    .testTag("startup_promo_cta_btn")
            ) {
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Bottom-sheet launch popup promo (matching reference screenshot 2):
 * - Dimmed backdrop, drag pill handle
 * - Top full-width artwork with optional price/badge chip and close (X)
 * - Centered title + subtitle on white surface
 * - Full-width rounded CTA button wired to real navigation target
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartupPromoBottomSheet(
    banner: HomeBannerItem,
    lang: AppLanguage,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onAction: (HomeBannerItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bgColor = remember(banner.bgColorHex) {
        parseHexColorOrDefault(banner.bgColorHex, TavenWhite)
    }
    val defaultText = if (isColorDark(bgColor)) TavenWhite else TavenObsidian
    val textColor = remember(banner.textColorHex, defaultText) {
        parseHexColorOrDefault(banner.textColorHex, defaultText)
    }
    val btnBg = remember(banner.buttonColorHex) {
        parseHexColorOrDefault(banner.buttonColorHex, TavenIndigo)
    }
    val defaultBtnText = if (isColorDark(btnBg)) TavenWhite else TavenObsidian
    val btnTextColor = remember(banner.buttonTextColorHex, defaultBtnText) {
        parseHexColorOrDefault(banner.buttonTextColorHex, defaultBtnText)
    }
    val ctaLabel = banner.localizedCta(lang).ifBlank { strings.promoDefaultCta }
    val title = banner.localizedTitle(lang)
    val subtitle = banner.localizedSubtitle(lang)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bgColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("startup_promo_bottom_sheet")
        ) {
            // Edge-to-edge top artwork header with drag handle & close button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .background(Color(0xFF0E1015))
            ) {
                ProductVisual(
                    imageKey = banner.imageKey,
                    imageUrl = banner.imageUrl,
                    contentDescription = title,
                    targetSizePx = 900,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Top drag pill
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(TavenWhite.copy(alpha = 0.72f))
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(48.dp)
                        .testTag("startup_sheet_close_btn")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.cancel,
                                tint = TavenWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (banner.badgeText.isNotBlank() || banner.priceLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFF000),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (banner.badgeText.isNotBlank()) {
                                Text(
                                    text = banner.badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TavenObsidian
                                )
                            }
                            if (banner.priceLabel.isNotBlank()) {
                                Text(
                                    text = banner.priceLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black,
                                    color = TavenObsidian
                                )
                            }
                            if (banner.oldPriceLabel.isNotBlank()) {
                                Text(
                                    text = banner.oldPriceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TavenObsidian.copy(alpha = 0.65f),
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                        }
                    }
                }
            }

            // Copy & working CTA button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    textAlign = TextAlign.Center
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { onAction(banner) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = btnBg,
                        contentColor = btnTextColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("startup_sheet_cta_btn")
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Miniature live phone preview used inside the Admin Banner Constructor.
 */
@Composable
fun StartupPromoMiniPreview(
    draft: HomeBannerItem,
    lang: AppLanguage,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val isStory = draft.kindEnum == HomeBannerKind.STARTUP_STORY
    val bgColor = parseHexColorOrDefault(
        draft.bgColorHex,
        if (isStory) Color(0xFFDDE1FF) else TavenWhite
    )
    val defaultText = if (isColorDark(bgColor)) TavenWhite else TavenObsidian
    val textColor = parseHexColorOrDefault(draft.textColorHex, defaultText)
    val btnBg = parseHexColorOrDefault(
        draft.buttonColorHex,
        if (isStory) TavenWhite else TavenIndigo
    )
    val btnText = parseHexColorOrDefault(
        draft.buttonTextColorHex,
        if (isColorDark(btnBg)) TavenWhite else TavenIndigoDeep
    )
    val title = draft.localizedTitle(lang).ifBlank { strings.promoPreviewDefaultTitle }
    val subtitle = draft.localizedSubtitle(lang).ifBlank { strings.promoPreviewDefaultSubtitle }
    val cta = draft.localizedCta(lang).ifBlank { strings.promoDefaultCta }

    if (isStory) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(bgColor)
                .padding(12.dp)
        ) {
            if (draft.showDecorations) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(Color(0xFFFFEE00).copy(alpha = 0.85f), size.width * 0.08f, Offset(size.width * 0.18f, size.height * 0.04f))
                    drawCircle(Color(0xFF5B1AE8).copy(alpha = 0.82f), size.width * 0.07f, Offset(size.width * 0.12f, size.height * 0.11f))
                    drawCircle(Color(0xFF5B1AE8).copy(alpha = 0.80f), size.width * 0.07f, Offset(size.width * 0.90f, size.height * 0.88f))
                }
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(textColor.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(3.dp)
                            .background(textColor)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                Box(contentAlignment = Alignment.Center) {
                    ProductVisual(
                        imageKey = draft.imageKey,
                        imageUrl = draft.imageUrl?.takeIf { it.startsWith("https://", ignoreCase = true) },
                        contentDescription = title,
                        targetSizePx = 360,
                        modifier = Modifier
                            .size(width = 160.dp, height = 100.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(TavenWhite)
                    )
                    if (draft.priceLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFFF000),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 12.dp, y = 8.dp)
                                .rotate(-6f)
                        ) {
                            Text(
                                text = draft.priceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = TavenObsidian,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = btnBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = cta,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = btnText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    } else {
        // Bottom Sheet mini preview over dimmed background
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1A1D24).copy(alpha = 0.72f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(bgColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .background(Color(0xFF0E1015))
                ) {
                    ProductVisual(
                        imageKey = draft.imageKey,
                        imageUrl = draft.imageUrl?.takeIf { it.startsWith("https://", ignoreCase = true) },
                        contentDescription = title,
                        targetSizePx = 360,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (draft.priceLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFFF000),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = draft.priceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = TavenObsidian,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = btnBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = cta,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = btnText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
