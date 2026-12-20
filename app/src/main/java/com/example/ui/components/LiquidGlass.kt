package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GreenleafDarkSurface
import com.example.ui.theme.GreenleafLightSage
import com.example.ui.theme.GreenleafPrimaryGreen
import com.example.ui.theme.GreenleafTextPrimary
import com.example.ui.theme.GreenleafVeryLightGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

private class CoordsRef {
    var coords: LayoutCoordinates? = null
}

@Stable
class LiquidBackdropState {
    var graphicsLayer: GraphicsLayer? by mutableStateOf(null)
    var rootCoordinates: LayoutCoordinates? = null
    private var _isScrolling: Boolean by mutableStateOf(false)
    val isScrolling: Boolean get() = _isScrolling
    var captureSignal: Long by mutableLongStateOf(0L)
        private set
    var drawSignal: Long by mutableLongStateOf(0L)
        private set
    internal var pendingRecord: Boolean = true

    fun setScrolling(scrolling: Boolean) {
        if (scrolling) {
            if (!_isScrolling) {
                _isScrolling = true
            }
        } else {
            val wasScrolling = _isScrolling
            _isScrolling = false
            if (wasScrolling || pendingRecord) {
                pendingRecord = true
                captureSignal++
            }
        }
    }

    fun notifyContentChanged() {
        pendingRecord = true
        if (!_isScrolling) {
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

@Composable
fun Modifier.liquidBackdropSource(state: LiquidBackdropState): Modifier {
    val layer = rememberGraphicsLayer()
    SideEffect {
        state.graphicsLayer = layer
    }
    DisposableEffect(state) {
        onDispose {
            state.setScrolling(false)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.captureSignal }
            .collectLatest {
                if (!state.isScrolling) {
                    withFrameNanos { }
                    if (!state.isScrolling) {
                        state.publishCapturedFrame()
                    }
                }
            }
    }
    return this
        .onPlaced { coords ->
            state.rootCoordinates = coords
        }
        .drawWithContent {
            val scrolling = state.isScrolling
            @Suppress("UNUSED_VARIABLE")
            val captureTick = state.captureSignal
            if (!scrolling && state.pendingRecord) {
                state.pendingRecord = false
                layer.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(layer)
            } else {
                drawContent()
            }
        }
}

@Composable
fun ObserveScrollForBackdrop(
    listState: LazyListState,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current
) {
    DisposableEffect(listState, backdrop) {
        onDispose {
            backdrop?.setScrolling(false)
        }
    }
    LaunchedEffect(listState, backdrop) {
        if (backdrop == null) return@LaunchedEffect
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collectLatest { scrolling ->
                if (scrolling) {
                    backdrop.setScrolling(true)
                } else {
                    delay(56L)
                    backdrop.setScrolling(false)
                }
            }
    }
}

@Composable
fun ObserveScrollForBackdrop(
    scrollState: ScrollState,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current
) {
    DisposableEffect(scrollState, backdrop) {
        onDispose {
            backdrop?.setScrolling(false)
        }
    }
    LaunchedEffect(scrollState, backdrop) {
        if (backdrop == null) return@LaunchedEffect
        snapshotFlow { scrollState.isScrollInProgress }
            .distinctUntilChanged()
            .collectLatest { scrolling ->
                if (scrolling) {
                    backdrop.setScrolling(true)
                } else {
                    delay(56L)
                    backdrop.setScrolling(false)
                }
            }
    }
}

@Composable
fun ObservePagerForBackdrop(
    pagerState: PagerState,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current
) {
    LaunchedEffect(pagerState, backdrop) {
        if (backdrop == null) return@LaunchedEffect
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect {
                backdrop.notifyContentChanged()
            }
    }
}

/**
 * Physical, multi-layered Apple-inspired Liquid Glass surface.
 *
 * Performance & layering:
 * 1. Resting live GPU-accelerated backdrop blur (API 31+) captured once per settled frame.
 * 2. Zero-copy direct rendering during active scroll/fling so scrolling runs at full 60-120fps.
 * 3. Translucent refraction tint + glossy specular highlights + soft inner rim shadows.
 * 4. Delicate gradient translucent border + optional ambient sage shadow.
 * 5. Sharp, unblurred foreground content.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 6.dp,
    alpha: Float = 0.72f,
    blurRadius: Dp = 14.dp,
    backdropState: LiquidBackdropState? = LocalLiquidBackdrop.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val supportsBackdropBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hasLiveBackdrop = supportsBackdropBlur && backdropState != null && blurRadius > 0.dp
    val effectiveBlur = remember(blurRadius) { blurRadius.coerceIn(1.dp, 14.dp) }
    val isScrolling = backdropState?.isScrolling == true

    val coordsRef = remember(hasLiveBackdrop) { CoordsRef() }

    val blurLayerAlpha by animateFloatAsState(
        targetValue = if (!hasLiveBackdrop || isScrolling) 0f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "liquid_blur_alpha"
    )
    val scrollFrostBoost by animateFloatAsState(
        targetValue = if (hasLiveBackdrop && isScrolling) 0.18f else 0f,
        animationSpec = tween(durationMillis = 140),
        label = "liquid_frost_boost"
    )

    val frostAlpha = remember(hasLiveBackdrop, isDark, alpha) {
        if (hasLiveBackdrop) {
            if (isDark) (alpha * 0.74f).coerceIn(0.48f, 0.76f)
            else (alpha * 0.66f).coerceIn(0.42f, 0.72f)
        } else {
            if (isDark) alpha.coerceIn(0.82f, 0.94f)
            else alpha.coerceIn(0.80f, 0.94f)
        }
    }

    val baseFrostColor = remember(isDark) {
        if (isDark) GreenleafDarkSurface else Color.White
    }

    val borderBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f),
                    GreenleafPrimaryGreen.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.14f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.94f),
                    GreenleafLightSage.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.72f)
                )
            )
        }
    }

    val refractionBrush = remember(isDark) {
        val colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.16f),
                Color.Transparent,
                GreenleafPrimaryGreen.copy(alpha = 0.10f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.42f),
                GreenleafVeryLightGreen.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.28f)
            )
        }
        Brush.linearGradient(colors = colors)
    }

    val specularBrush = remember(isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = if (isDark) 0.16f else 0.54f),
                0.24f to Color.White.copy(alpha = if (isDark) 0.04f else 0.14f),
                0.65f to Color.Transparent,
                1.0f to (if (isDark) Color.Black else GreenleafTextPrimary).copy(alpha = 0.04f)
            )
        )
    }

    val rimBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.20f else 0.72f),
                Color.Transparent,
                (if (isDark) Color.Black else GreenleafTextPrimary).copy(alpha = 0.07f)
            )
        )
    }

    val shadowModifier = if (elevation > 0.dp) {
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = GreenleafPrimaryGreen.copy(alpha = 0.16f),
            spotColor = GreenleafPrimaryGreen.copy(alpha = 0.22f)
        )
    } else {
        Modifier
    }

    val positionedModifier = if (hasLiveBackdrop) {
        Modifier.onPlaced { coords -> coordsRef.coords = coords }
    } else {
        Modifier
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(positionedModifier)
            .then(shadowModifier)
            .clip(shape)
            .then(clickableModifier)
    ) {
        // Layer 1: Settled live GPU-blurred scrolling backdrop (API 31+)
        if (hasLiveBackdrop && backdropState != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { this.alpha = blurLayerAlpha }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(radius = effectiveBlur, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                ) {
                    if (blurLayerAlpha <= 0.01f) return@Canvas
                    @Suppress("UNUSED_VARIABLE")
                    val signal = backdropState.drawSignal
                    val layer = backdropState.graphicsLayer
                    val rootCoords = backdropState.rootCoordinates
                    val selfCoords = coordsRef.coords
                    if (
                        layer != null &&
                        layer.size.width > 0 &&
                        layer.size.height > 0 &&
                        rootCoords != null &&
                        selfCoords != null &&
                        rootCoords.isAttached &&
                        selfCoords.isAttached
                    ) {
                        val origin = rootCoords.localPositionOf(selfCoords, Offset.Zero)
                        translate(left = -origin.x, top = -origin.y) {
                            drawLayer(layer)
                        }
                    }
                }
            }
        }

        // Layer 2: Frosted refraction body, specular sheen, rim light & gradient border
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val activeFrost = (frostAlpha + scrollFrostBoost).coerceAtMost(0.92f)
                    drawRect(color = baseFrostColor.copy(alpha = activeFrost))
                    drawRect(brush = refractionBrush)
                    drawRect(brush = specularBrush)

                    val inset = 1.5.dp.toPx()
                    val cornerPx = 20.dp.toPx().coerceAtMost(size.minDimension / 2f)
                    drawRoundRect(
                        brush = rimBrush,
                        topLeft = Offset(inset, inset),
                        size = Size(
                            (size.width - inset * 2f).coerceAtLeast(0f),
                            (size.height - inset * 2f).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                .border(width = 1.1.dp, brush = borderBrush, shape = shape)
        )

        // Layer 3: Sharp foreground content
        content()
    }
}
