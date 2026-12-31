package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.ui.theme.GlassCyanTint
import com.example.ui.theme.GlassLavenderTint
import com.example.ui.theme.GlassMintTint
import com.example.ui.theme.GlassPeachTint
import com.example.ui.theme.SoraFontFamily
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoDeep
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenObsidian
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSkyCyan
import com.example.ui.theme.TavenSurfaceMuted
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenViolet
import com.example.ui.theme.TavenWhite

enum class TavenLogoVariant {
    FULL,
    HORIZONTAL,
    EMBLEM
}

/**
 * Brand-new flagship TAVEN 2.0 geometric prism "T" emblem.
 * Matches the adaptive launcher icon: crisp folded isometric planes with an electric sky cyan diamond facet.
 */
@Composable
fun TavenEmblemMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    archColor: Color = TavenWhite,
    accentColor: Color = TavenSkyCyan
) {
    Canvas(
        modifier = modifier
            .size(size)
            .aspectRatio(1f)
    ) {
        val w = this.size.width
        val h = this.size.height

        // Left folded wing + stem
        val leftWing = Path().apply {
            moveTo(w * 0.12f, h * 0.25f)
            lineTo(w * 0.46f, h * 0.44f)
            lineTo(w * 0.46f, h * 0.88f)
            lineTo(w * 0.30f, h * 0.80f)
            lineTo(w * 0.30f, h * 0.49f)
            lineTo(w * 0.12f, h * 0.39f)
            close()
        }
        drawPath(path = leftWing, color = archColor)

        // Right folded wing + stem (slightly tinted for crisp 3D depth)
        val rightWing = Path().apply {
            moveTo(w * 0.88f, h * 0.25f)
            lineTo(w * 0.54f, h * 0.44f)
            lineTo(w * 0.54f, h * 0.88f)
            lineTo(w * 0.70f, h * 0.80f)
            lineTo(w * 0.70f, h * 0.49f)
            lineTo(w * 0.88f, h * 0.39f)
            close()
        }
        drawPath(path = rightWing, color = archColor.copy(alpha = 0.88f))

        // Top crown bar
        val topCrown = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.85f, h * 0.22f)
            lineTo(w * 0.50f, h * 0.37f)
            lineTo(w * 0.15f, h * 0.22f)
            close()
        }
        drawPath(path = topCrown, color = archColor.copy(alpha = 0.96f))

        // Center electric sky cyan prism diamond
        val coreDiamond = Path().apply {
            moveTo(w * 0.50f, h * 0.25f)
            lineTo(w * 0.62f, h * 0.32f)
            lineTo(w * 0.50f, h * 0.39f)
            lineTo(w * 0.38f, h * 0.32f)
            close()
        }
        drawPath(path = coreDiamond, color = accentColor)
    }
}

@Composable
fun TavenWordmarkText(
    color: Color = TavenObsidian,
    fontSizeSp: Float = 22f,
    letterSpacingSp: Float = 2.4f,
    modifier: Modifier = Modifier
) {
    Text(
        text = "TAVEN",
        style = TextStyle(
            fontFamily = SoraFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSizeSp.sp,
            letterSpacing = letterSpacingSp.sp,
            color = color
        ),
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun TavenBrandLogo(
    modifier: Modifier = Modifier,
    variant: TavenLogoVariant = TavenLogoVariant.HORIZONTAL,
    height: Dp = when (variant) {
        TavenLogoVariant.FULL -> 64.dp
        TavenLogoVariant.HORIZONTAL -> 30.dp
        TavenLogoVariant.EMBLEM -> 32.dp
    },
    lightOnDark: Boolean = false,
    showTagline: Boolean = false,
    contentDescription: String = "TAVEN"
) {
    val wordColor = if (lightOnDark) TavenWhite else TavenObsidian
    val badgeGradient = remember {
        Brush.linearGradient(
            colors = listOf(TavenIndigo, TavenViolet)
        )
    }

    when (variant) {
        TavenLogoVariant.EMBLEM -> {
            Box(
                modifier = modifier
                    .size(height)
                    .clip(RoundedCornerShape(height * 0.28f))
                    .background(badgeGradient)
                    .semantics { this.contentDescription = contentDescription }
                    .testTag("taven_logo_emblem"),
                contentAlignment = Alignment.Center
            ) {
                TavenEmblemMark(
                    size = height * 0.70f,
                    archColor = TavenWhite,
                    accentColor = TavenSkyCyan
                )
            }
        }
        TavenLogoVariant.HORIZONTAL -> {
            Row(
                modifier = modifier
                    .semantics { this.contentDescription = contentDescription }
                    .testTag("taven_logo_horizontal"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(height)
                        .clip(RoundedCornerShape(height * 0.30f))
                        .background(
                            if (lightOnDark) SolidColor(TavenWhite.copy(alpha = 0.18f))
                            else badgeGradient
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    TavenEmblemMark(
                        size = height * 0.68f,
                        archColor = TavenWhite,
                        accentColor = TavenSkyCyan
                    )
                }
                TavenWordmarkText(
                    color = wordColor,
                    fontSizeSp = (height.value * 0.64f).coerceIn(15f, 26f),
                    letterSpacingSp = 2.0f
                )
            }
        }
        TavenLogoVariant.FULL -> {
            Column(
                modifier = modifier
                    .semantics { this.contentDescription = contentDescription }
                    .testTag("taven_logo_full"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(height)
                        .clip(RoundedCornerShape(height * 0.30f))
                        .background(badgeGradient),
                    contentAlignment = Alignment.Center
                ) {
                    TavenEmblemMark(
                        size = height * 0.66f,
                        archColor = TavenWhite,
                        accentColor = TavenSkyCyan
                    )
                }
                TavenWordmarkText(
                    color = wordColor,
                    fontSizeSp = 28f,
                    letterSpacingSp = 3.2f
                )
                if (showTagline) {
                    Text(
                        text = "SHOP SMARTER. LIVE BETTER.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 2.0.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (lightOnDark) TavenWhite.copy(alpha = 0.8f) else TavenMutedText
                    )
                }
            }
        }
    }
}

/**
 * Trendy sliding-pill segmented language switcher (RU / UZ) with minimalist circular flag badges.
 */
@Composable
fun TavenLanguageSwitcher(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = true
) {
    val entries = AppLanguage.entries
    val selectedIndex = entries.indexOf(selected).coerceAtLeast(0)
    val pillWidth = if (compact) 58.dp else 112.dp
    val pillHeight = 40.dp
    val trackPadding = 4.dp

    val indicatorOffset by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "lang_pill_offset"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(TavenSurfaceMuted)
            .border(1.dp, TavenOutlineLight.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
            .padding(trackPadding)
            .testTag("taven_language_switcher"),
        contentAlignment = Alignment.CenterStart
    ) {
        // Animated crisp white sliding active capsule (GPU-only translationX — zero relayout)
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = pillWidth.toPx() * indicatorOffset
                }
                .width(pillWidth)
                .height(pillHeight)
                .clip(RoundedCornerShape(20.dp))
                .background(TavenWhite)
                .border(0.8.dp, TavenOutlineLight.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            entries.forEach { lang ->
                val active = lang == selected
                val textColor by animateColorAsState(
                    targetValue = if (active) TavenObsidian else TavenMutedText,
                    animationSpec = tween(160),
                    label = "lang_label_color"
                )
                Row(
                    modifier = Modifier
                        .width(pillWidth)
                        .height(pillHeight)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(lang) }
                        .testTag("lang_chip_${lang.code}"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguageFlagDot(lang = lang, size = 14.dp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (compact) lang.code.uppercase() else lang.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            fontSize = if (compact) 11.5.sp else 12.5.sp
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageFlagDot(
    lang: AppLanguage,
    size: Dp = 14.dp
) {
    Canvas(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(0.6.dp, Color.Black.copy(alpha = 0.10f), CircleShape)
    ) {
        val w = this.size.width
        val h = this.size.height
        val stripeH = h / 3f
        when (lang) {
            AppLanguage.RU -> {
                drawRect(Color(0xFFFFFFFF), Offset(0f, 0f), Size(w, stripeH))
                drawRect(Color(0xFF1C56B5), Offset(0f, stripeH), Size(w, stripeH))
                drawRect(Color(0xFFD52B1E), Offset(0f, stripeH * 2f), Size(w, stripeH))
            }
            AppLanguage.UZ -> {
                drawRect(Color(0xFF0099B5), Offset(0f, 0f), Size(w, stripeH * 0.92f))
                drawRect(Color(0xFFCE1126), Offset(0f, stripeH * 0.92f), Size(w, h * 0.05f))
                drawRect(Color(0xFFFFFFFF), Offset(0f, stripeH * 0.97f), Size(w, stripeH * 1.06f))
                drawRect(Color(0xFFCE1126), Offset(0f, stripeH * 2.03f), Size(w, h * 0.05f))
                drawRect(Color(0xFF1EB53A), Offset(0f, stripeH * 2.08f), Size(w, stripeH * 0.92f))
            }
        }
    }
}

/**
 * Crisp multi-color Google "G" vector icon for Gmail Sign-In button.
 */
@Composable
fun GoogleGIcon(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val strokeW = s * 0.18f
        val inset = strokeW / 2f
        val arcSize = Size(s - strokeW, s - strokeW)
        val topLeft = Offset(inset, inset)

        // Blue
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -15f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Green
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 55f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Yellow
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 150f,
            sweepAngle = 75f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Red
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 225f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Horizontal bar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(s * 0.50f, s * 0.50f),
            end = Offset(s - inset * 0.6f, s * 0.50f),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt
        )
    }
}

/**
 * Clean Telegram paper-plane vector mark.
 */
@Composable
fun TelegramPlaneIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = TavenWhite
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val plane = Path().apply {
            moveTo(w * 0.92f, h * 0.14f)
            lineTo(w * 0.08f, h * 0.48f)
            lineTo(w * 0.36f, h * 0.59f)
            lineTo(w * 0.77f, h * 0.28f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.73f, h * 0.86f)
            close()
        }
        drawPath(path = plane, color = tint)
    }
}

@Composable
fun TavenCardSkeleton(
    modifier: Modifier = Modifier
) {
    val blockBg = TavenOutlineLight.copy(alpha = 0.72f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TavenSurfaceSoft)
            .padding(12.dp)
            .testTag("taven_card_skeleton"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(blockBg)
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockBg)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockBg)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockBg)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TavenIndigoSoft)
            )
        }
    }
}

private val TavenSwitchOvershootEasing = CubicBezierEasing(0.85f, 0.05f, 0.18f, 1.25f)

@Composable
fun TavenSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null
) {
    val thumbFraction by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = TavenSwitchOvershootEasing),
        label = "taven_switch_offset"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) TavenIndigo else Color(0xFFE7ECF2),
        animationSpec = tween(durationMillis = 160),
        label = "taven_switch_track"
    )

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(60.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(trackColor)
                .border(
                    width = 1.dp,
                    color = if (checked) TavenIndigo.copy(alpha = 0.85f) else Color(0xFFD5DDE5),
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val minX = 3.dp.toPx()
                        val maxX = 30.dp.toPx()
                        translationX = minX + (maxX - minX) * thumbFraction
                    }
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(TavenWhite)
                    .border(0.6.dp, Color(0x18111318), CircleShape)
            )
        }
        if (!label.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private val SearchBorderFocused = Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to GlassCyanTint.copy(alpha = 0.80f),
        0.35f to TavenIndigo.copy(alpha = 0.65f),
        0.70f to TavenViolet.copy(alpha = 0.55f),
        1.0f to GlassPeachTint.copy(alpha = 0.65f)
    )
)

private val SearchBorderIdle = Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to Color.White.copy(alpha = 0.96f),
        0.24f to GlassCyanTint.copy(alpha = 0.45f),
        0.52f to Color(0xFFDCE1EF),
        0.78f to GlassLavenderTint.copy(alpha = 0.36f),
        1.0f to GlassPeachTint.copy(alpha = 0.34f)
    )
)

private val SearchBarShape = RoundedCornerShape(26.dp)

@Composable
fun TavenGlowingSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTestTag: String = "taven_search_input",
    onSearch: (() -> Unit)? = null,
    onClickInstead: (() -> Unit)? = null,
    showFilterButton: Boolean = false,
    filterBadgeActive: Boolean = false,
    filterContentDescription: String = "Filters",
    onFilterClick: (() -> Unit)? = null,
    filterTestTag: String = "taven_search_filter_btn",
    backdropState: LiquidBackdropState? = LocalLiquidBackdrop.current,
    onFocusChanged: ((Boolean) -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isFocused) {
        onFocusChanged?.invoke(isFocused)
    }

    val iconTint by animateColorAsState(
        targetValue = if (isFocused) TavenIndigo else TavenMutedText,
        animationSpec = tween(durationMillis = 120),
        label = "taven_search_icon_tint"
    )

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = SearchBarShape,
        elevation = if (isFocused) 2.dp else 1.dp,
        alpha = if (isFocused) 0.96f else 0.92f,
        borderBrush = if (isFocused) SearchBorderFocused else SearchBorderIdle,
        borderWidth = if (isFocused) 1.5.dp else 1.dp,
        backdropState = backdropState,
        onClick = onClickInstead
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = if (showFilterButton && onFilterClick != null) 4.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (onClickInstead != null) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TavenMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TavenMutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        interactionSource = interactionSource,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TavenObsidian),
                        cursorBrush = SolidColor(TavenIndigo),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(inputTestTag)
                    )
                }
            }

            if (onClickInstead == null && value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = TavenMutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (showFilterButton && onFilterClick != null) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    TavenOutlineLight,
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (filterBadgeActive) TavenIndigoSoft else Color.Transparent)
                        .clickable(onClick = onFilterClick)
                        .testTag(filterTestTag),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = filterContentDescription,
                        tint = if (filterBadgeActive) TavenIndigo else TavenObsidian,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TavenPayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "taven_pay_scale"
    )
    val gradient = remember {
        Brush.horizontalGradient(colors = listOf(TavenIndigo, TavenViolet))
    }

    Surface(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        contentColor = TavenWhite,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(RoundedCornerShape(16.dp))
            .background(gradient)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = TavenWhite,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TavenWhite
            )
            if (!isLoading) {
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = if (isPressed) Icons.Rounded.Check else Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = TavenIndigoSoft,
                    modifier = Modifier
                        .size(20.dp)
                        .scale(if (isPressed) 1.12f else 1f)
                )
            }
        }
    }
}
