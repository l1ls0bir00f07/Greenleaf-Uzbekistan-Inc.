package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassCyanTint
import com.example.ui.theme.GlassLavenderTint
import com.example.ui.theme.GlassPeachTint

/**
 * Lightweight state holder kept for API compatibility across screens.
 * No GraphicsLayer, no offscreen capture, and no per-frame scroll invalidation.
 */
@Stable
class LiquidBackdropState {
    var rootCoordinates: LayoutCoordinates? = null
    private var _isScrolling: Boolean by mutableStateOf(false)
    val isScrolling: Boolean get() = _isScrolling
    var captureSignal: Long by mutableLongStateOf(0L)
        private set
    var drawSignal: Long by mutableLongStateOf(0L)
        private set
    internal var pendingRecord: Boolean = false

    fun setScrolling(scrolling: Boolean) {
        if (scrolling) {
            if (!_isScrolling) {
                _isScrolling = true
            }
        } else {
            val wasScrolling = _isScrolling
            _isScrolling = false
            if (wasScrolling || pendingRecord) {
                pendingRecord = false
                captureSignal++
            }
        }
    }

    fun notifyContentChanged() {
        pendingRecord = true
        if (!_isScrolling) {
            pendingRecord = false
            captureSignal++
        }
    }

    internal fun publishCapturedFrame() {
        drawSignal++
    }
}

val LocalLiquidBackdrop = compositionLocalOf<LiquidBackdropState?> { null }

@Composable
fun rememberLiquidBackdropState(): LiquidBackdropState = remember { LiquidBackdropState() }

@Composable
fun ProvideLiquidBackdrop(
    state: LiquidBackdropState,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLiquidBackdrop provides state, content = content)
}

/** Zero-overhead pass-through modifier (no offscreen GraphicsLayer). */
@Composable
fun Modifier.liquidBackdropSource(
    @Suppress("UNUSED_PARAMETER") state: LiquidBackdropState
): Modifier = this

/** No-op: scrolling no longer triggers backdrop updates or recompositions. */
@Composable
fun ObserveScrollForBackdrop(
    @Suppress("UNUSED_PARAMETER") listState: LazyListState,
    @Suppress("UNUSED_PARAMETER") backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current
) = Unit

/** No-op: scrolling no longer triggers backdrop updates or recompositions. */
@Composable
fun ObserveScrollForBackdrop(
    @Suppress("UNUSED_PARAMETER") scrollState: ScrollState,
    @Suppress("UNUSED_PARAMETER") backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current
) = Unit

/** No-op: pager swipes no longer trigger backdrop updates or recompositions. */
@Composable
fun ObservePagerForBackdrop(
    @Suppress("UNUSED_PARAMETER") pagerState: PagerState,
    @Suppress("UNUSED_PARAMETER") backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current
) = Unit

/**
 * Globally cached colors and border brush — zero allocations per frame.
 */
object LiquidGlassBrushes {
    val defaultShape: Shape = RoundedCornerShape(22.dp)
    val chromaticBorder: Brush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFFFFFF),
            GlassCyanTint.copy(alpha = 0.42f),
            GlassLavenderTint.copy(alpha = 0.36f),
            GlassPeachTint.copy(alpha = 0.30f)
        )
    )
    val subtleBorderColor: Color = Color(0xFFDCE2EE)
    val shadowAmbient: Color = Color(0x144244E6)
    val shadowSpot: Color = Color(0x14111318)
}

/**
 * Simplified frosted-glass surface for silky 90–120 FPS performance:
 * - Single translucent white background (no stacked gradients, no radial corner glows, no blur)
 * - Single crisp 1.dp hairline border
 * - At most one lightweight elevation shadow (clamped to 2.dp)
 * - Zero drawWithCache / GraphicsLayer overhead
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = LiquidGlassBrushes.defaultShape,
    elevation: Dp = 2.dp,
    alpha: Float = 0.92f,
    @Suppress("UNUSED_PARAMETER") blurRadius: Dp = 0.dp,
    chromaticBorder: Boolean = true,
    borderBrush: Brush? = null,
    borderWidth: Dp = 1.dp,
    @Suppress("UNUSED_PARAMETER") backdropState: LiquidBackdropState? = LocalLiquidBackdrop.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = remember(alpha) {
        Color.White.copy(alpha = alpha.coerceIn(0.86f, 0.98f))
    }
    val clampedElevation = remember(elevation) { elevation.coerceIn(0.dp, 2.dp) }

    val baseModifier = modifier
        .then(
            if (clampedElevation > 0.dp) {
                Modifier.shadow(
                    elevation = clampedElevation,
                    shape = shape,
                    ambientColor = LiquidGlassBrushes.shadowAmbient,
                    spotColor = LiquidGlassBrushes.shadowSpot
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(bgColor)
        .then(
            when {
                borderBrush != null -> Modifier.border(width = borderWidth, brush = borderBrush, shape = shape)
                chromaticBorder -> Modifier.border(width = borderWidth, brush = LiquidGlassBrushes.chromaticBorder, shape = shape)
                else -> Modifier.border(width = borderWidth, color = LiquidGlassBrushes.subtleBorderColor, shape = shape)
            }
        )
        .then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )

    Box(
        modifier = baseModifier,
        content = content
    )
}
