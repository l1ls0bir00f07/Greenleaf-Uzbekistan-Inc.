package com.example.ui.components

import android.os.Build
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
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GreenleafDarkSurface
import com.example.ui.theme.GreenleafLightSage
import com.example.ui.theme.GreenleafPrimaryGreen
import com.example.ui.theme.GreenleafTextPrimary
import com.example.ui.theme.GreenleafVeryLightGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

@Stable
class LiquidBackdropState {
    var graphicsLayer: GraphicsLayer? by mutableStateOf(null)
    var rootCoordinates: LayoutCoordinates? by mutableStateOf(null)
    var drawSignal: Long by mutableLongStateOf(0L)
        private set

    fun notifyContentChanged() {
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
    return this
        .onGloballyPositioned { coords ->
            state.rootCoordinates = coords
        }
        .drawWithContent {
            layer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(layer)
        }
}

@Composable
fun ObserveScrollForBackdrop(
    listState: LazyListState,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current
) {
    LaunchedEffect(listState, backdrop) {
        if (backdrop == null) return@LaunchedEffect
        snapshotFlow {
            (listState.firstVisibleItemIndex shl 16) xor (listState.firstVisibleItemScrollOffset / 4)
        }
            .distinctUntilChanged()
            .conflate()
            .collect {
                backdrop.notifyContentChanged()
                delay(16L)
            }
    }
}

@Composable
fun ObserveScrollForBackdrop(
    scrollState: ScrollState,
    backdrop: LiquidBackdropState? = LocalLiquidBackdrop.current
) {
    LaunchedEffect(scrollState, backdrop) {
        if (backdrop == null) return@LaunchedEffect
        snapshotFlow { scrollState.value / 4 }
            .distinctUntilChanged()
            .conflate()
            .collect {
                backdrop.notifyContentChanged()
                delay(16L)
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
 * Layering:
 * 1. Live GPU-accelerated backdrop blur (Android 12+ / API 31+) sampling the sibling backdrop layer.
 * 2. Graceful frosted botanical fallback for API < 31 or non-scrolling overlays.
 * 3. Translucent refraction tint + curved glossy specular highlights + soft inner rim shadows.
 * 4. Delicate gradient translucent border + ambient sage drop shadow.
 * 5. Sharp, unblurred foreground content.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 6.dp,
    alpha: Float = 0.72f,
    blurRadius: Dp = 16.dp,
    backdropState: LiquidBackdropState? = LocalLiquidBackdrop.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val supportsBackdropBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hasLiveBackdrop = supportsBackdropBlur && backdropState != null && blurRadius > 0.dp
    val effectiveBlur = remember(blurRadius) { blurRadius.coerceIn(1.dp, 18.dp) }

    var glassCoords by remember(hasLiveBackdrop) { mutableStateOf<LayoutCoordinates?>(null) }

    val frostAlpha = remember(hasLiveBackdrop, isDark, alpha) {
        if (hasLiveBackdrop) {
            if (isDark) (alpha * 0.74f).coerceIn(0.48f, 0.76f)
            else (alpha * 0.66f).coerceIn(0.42f, 0.72f)
        } else {
            if (isDark) alpha.coerceIn(0.82f, 0.94f)
            else alpha.coerceIn(0.80f, 0.94f)
        }
    }

    val baseFrostColor = remember(isDark, frostAlpha) {
        if (isDark) {
            GreenleafDarkSurface.copy(alpha = frostAlpha)
        } else {
            Color.White.copy(alpha = frostAlpha)
        }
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

    val refractionColors = remember(isDark) {
        if (isDark) {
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

    val positionedModifier = if (hasLiveBackdrop) {
        Modifier.onGloballyPositioned { coords -> glassCoords = coords }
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
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = GreenleafPrimaryGreen.copy(alpha = 0.16f),
                spotColor = GreenleafPrimaryGreen.copy(alpha = 0.22f)
            )
            .clip(shape)
            .then(clickableModifier)
    ) {
        // Layer 1: Live GPU-blurred scrolling/background backdrop (API 31+)
        if (hasLiveBackdrop && backdropState != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(radius = effectiveBlur, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                ) {
                    // Subscribe to scroll/content redraw signal in Draw phase only
                    @Suppress("UNUSED_VARIABLE")
                    val signal = backdropState.drawSignal
                    val layer = backdropState.graphicsLayer
                    val rootCoords = backdropState.rootCoordinates
                    val selfCoords = glassCoords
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

        // Layer 2: Frosted refraction body, dynamic specular sheen, curved highlights & inner depth
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .drawBehind {
                    drawRect(color = baseFrostColor)

                    drawRect(
                        brush = Brush.linearGradient(
                            colors = refractionColors,
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )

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
