package com.example.location

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.ui.theme.GreenleafDeepMintAccent
import com.example.ui.theme.GreenleafLightSage
import com.example.ui.theme.GreenleafSoftGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private object OsmTileCache {
    private val cache = object : LruCache<String, ImageBitmap>(110) {}
    private val inflight = Collections.synchronizedSet(HashSet<String>())

    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

    suspend fun fetchTile(z: Int, x: Int, y: Int): Boolean {
        val key = "$z/$x/$y"
        if (get(key) != null) return true
        if (!inflight.add(key)) return false
        return try {
            withContext(Dispatchers.IO) {
                val url = URL("https://tile.openstreetmap.org/$z/$x/$y.png")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("User-Agent", "GREENLEAF-Uzbekistan-Delivery/3.0")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { stream ->
                            val bmp = BitmapFactory.decodeStream(stream)
                            if (bmp != null) {
                                synchronized(cache) {
                                    cache.put(key, bmp.asImageBitmap())
                                }
                                return@withContext true
                            }
                        }
                    }
                    false
                } finally {
                    conn.disconnect()
                }
            }
        } catch (_: Throwable) {
            false
        } finally {
            inflight.remove(key)
        }
    }
}

private const val TILE_SIZE_PX = 256.0

private fun lonToWorldX(lon: Double, zoom: Float): Double {
    val n = 2.0.pow(zoom.toDouble())
    return ((lon + 180.0) / 360.0) * n * TILE_SIZE_PX
}

private fun latToWorldY(lat: Double, zoom: Float): Double {
    val clampedLat = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clampedLat)
    val n = 2.0.pow(zoom.toDouble())
    val mercY = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0
    return mercY * n * TILE_SIZE_PX
}

private fun worldXToLon(worldX: Double, zoom: Float): Double {
    val n = 2.0.pow(zoom.toDouble())
    return (worldX / (n * TILE_SIZE_PX)) * 360.0 - 180.0
}

private fun worldYToLat(worldY: Double, zoom: Float): Double {
    val n = 2.0.pow(zoom.toDouble())
    val mercY = 1.0 - 2.0 * (worldY / (n * TILE_SIZE_PX))
    return Math.toDegrees(atan(sinh(PI * mercY)))
}

/**
 * Interactive Web Mercator geographic map renderer using real HTTPS OpenStreetMap tiles
 * with 60fps 1-finger panning, 2-finger pinch-to-zoom, and double-tap zoom.
 *
 * Notice that pointerInput is keyed on Unit and reads latest state via rememberUpdatedState,
 * preventing gesture cancellation during rapid drags/pinches.
 */
@Composable
fun LiveGeoTileMapView(
    center: GeoPoint,
    zoom: Float,
    retryToken: Int,
    onGestureTransform: (newCenter: GeoPoint, newZoom: Float) -> Unit,
    onGestureEnd: () -> Unit,
    onTilesLoadedChange: (loaded: Boolean, failed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestCenter by rememberUpdatedState(center)
    val latestZoom by rememberUpdatedState(zoom)
    val latestOnTransform by rememberUpdatedState(onGestureTransform)
    val latestOnGestureEnd by rememberUpdatedState(onGestureEnd)
    val latestOnTilesChange by rememberUpdatedState(onTilesLoadedChange)

    var tileVersion by remember { mutableIntStateOf(0) }

    val tileZ = zoom.roundToInt().coerceIn(10, 18)
    val centerTileX = floor(lonToWorldX(center.longitude, tileZ.toFloat()) / TILE_SIZE_PX).toInt()
    val centerTileY = floor(latToWorldY(center.latitude, tileZ.toFloat()) / TILE_SIZE_PX).toInt()

    // Fetch a 5x5 tile neighborhood around the viewport center cleanly on IO
    LaunchedEffect(tileZ, centerTileX, centerTileY, retryToken) {
        val maxIdx = (1 shl tileZ) - 1
        val coords = buildList {
            for (dx in -2..2) {
                for (dy in -2..2) {
                    val tx = (centerTileX + dx).coerceIn(0, maxIdx)
                    val ty = (centerTileY + dy).coerceIn(0, maxIdx)
                    add(Triple(tileZ, tx, ty))
                }
            }
        }
        val missing = coords.filter { (z, x, y) -> OsmTileCache.get("$z/$x/$y") == null }
        if (missing.isEmpty()) {
            latestOnTilesChange(true, false)
            return@LaunchedEffect
        }
        val results = coroutineScope {
            missing.map { (z, x, y) ->
                async { OsmTileCache.fetchTile(z, x, y) }
            }.awaitAll()
        }
        val anyLoaded = results.any { it } || coords.any { (z, x, y) -> OsmTileCache.get("$z/$x/$y") != null }
        if (anyLoaded) {
            tileVersion++
            latestOnTilesChange(true, false)
        } else {
            latestOnTilesChange(false, true)
        }
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        val w = size.width.toDouble().coerceAtLeast(1.0)
                        val h = size.height.toDouble().coerceAtLeast(1.0)
                        val curZ = latestZoom
                        val curCenter = latestCenter
                        val curWx = lonToWorldX(curCenter.longitude, curZ) + (tapOffset.x - w / 2.0)
                        val curWy = latToWorldY(curCenter.latitude, curZ) + (tapOffset.y - h / 2.0)
                        val nextZ = (curZ + 1.0f).coerceIn(10f, 18f)
                        val scale = 2.0.pow((nextZ - curZ).toDouble())
                        val nextCenterWx = curWx * scale - (tapOffset.x - w / 2.0)
                        val nextCenterWy = curWy * scale - (tapOffset.y - h / 2.0)
                        val nextPt = GeoPoint(
                            latitude = worldYToLat(nextCenterWy, nextZ).coerceIn(37.0, 45.6),
                            longitude = worldXToLon(nextCenterWx, nextZ).coerceIn(56.0, 73.2)
                        )
                        latestOnTransform(nextPt, nextZ)
                        latestOnGestureEnd()
                    }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures(panZoomLock = false) { _, pan, zoomChange, _ ->
                    val curZ = latestZoom
                    val curCenter = latestCenter
                    val nextZ = (curZ + (ln(zoomChange.coerceIn(0.6f, 1.6f).toDouble()) / ln(2.0)).toFloat())
                        .coerceIn(10f, 18f)

                    val curWx = lonToWorldX(curCenter.longitude, curZ) - pan.x.toDouble()
                    val curWy = latToWorldY(curCenter.latitude, curZ) - pan.y.toDouble()
                    val shiftedLat = worldYToLat(curWy, curZ).coerceIn(37.0, 45.6)
                    val shiftedLon = worldXToLon(curWx, curZ).coerceIn(56.0, 73.2)

                    latestOnTransform(GeoPoint(shiftedLat, shiftedLon), nextZ)
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var wasPressed = false
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                        val anyPressed = event.changes.any { it.pressed }
                        if (wasPressed && !anyPressed) {
                            latestOnGestureEnd()
                        }
                        wasPressed = anyPressed
                    }
                }
            }
    ) {
        // Read tileVersion so Canvas redraws as raster tiles stream in
        @Suppress("UNUSED_EXPRESSION")
        tileVersion

        val w = size.width
        val h = size.height
        val scaleBetweenContinuousAndTile = 2.0.pow((zoom - tileZ).toDouble())
        val renderedTilePx = (TILE_SIZE_PX * scaleBetweenContinuousAndTile).toFloat().coerceAtLeast(64f)

        val centerWorldX = lonToWorldX(center.longitude, zoom)
        val centerWorldY = latToWorldY(center.latitude, zoom)

        // Smooth eco-cartographic background while tiles load
        drawRect(color = Color(0xFFF1F5EE))

        val halfCols = ceil((w / 2f) / renderedTilePx).toInt() + 1
        val halfRows = ceil((h / 2f) / renderedTilePx).toInt() + 1
        val maxIdx = (1 shl tileZ) - 1

        var anyTileDrawn = false
        for (dx in -halfCols..halfCols) {
            for (dy in -halfRows..halfRows) {
                val tx = centerTileX + dx
                val ty = centerTileY + dy
                if (tx !in 0..maxIdx || ty !in 0..maxIdx) continue

                val tileWorldLeft = tx * renderedTilePx
                val tileWorldTop = ty * renderedTilePx
                val screenLeft = ((tileWorldLeft - centerWorldX) + w / 2f).roundToInt()
                val screenTop = ((tileWorldTop - centerWorldY) + h / 2f).roundToInt()
                val tileSizeInt = ceil(renderedTilePx).toInt() + 1

                val bmp = OsmTileCache.get("$tileZ/$tx/$ty")
                if (bmp != null) {
                    anyTileDrawn = true
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset(screenLeft, screenTop),
                        dstSize = IntSize(tileSizeInt, tileSizeInt)
                    )
                }
            }
        }

        // Only if tiles haven't arrived yet (e.g. offline/JVM test), render smooth road/city topology (not empty grid boxes)
        if (!anyTileDrawn) {
            UzbekistanCitiesData.anchors.forEach { city ->
                val cityWx = lonToWorldX(city.center.longitude, zoom)
                val cityWy = latToWorldY(city.center.latitude, zoom)
                val cx = (cityWx - centerWorldX + w / 2f).toFloat()
                val cy = (cityWy - centerWorldY + h / 2f).toFloat()
                if (abs(cx) < w * 2.5f && abs(cy) < h * 2.5f) {
                    val ringRadius = (48f * scaleBetweenContinuousAndTile.toFloat()).coerceIn(28f, 320f)
                    drawCircle(
                        color = GreenleafLightSage.copy(alpha = 0.45f),
                        radius = ringRadius * 1.4f,
                        center = Offset(cx, cy)
                    )
                    val ringRoad = Path().apply {
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                cx - ringRadius,
                                cy - ringRadius,
                                cx + ringRadius,
                                cy + ringRadius
                            )
                        )
                    }
                    drawPath(
                        path = ringRoad,
                        color = Color.White.copy(alpha = 0.92f),
                        style = Stroke(width = 8f)
                    )
                    city.notablePlaces.forEach { (_, pt) ->
                        val px = (lonToWorldX(pt.longitude, zoom) - centerWorldX + w / 2f).toFloat()
                        val py = (latToWorldY(pt.latitude, zoom) - centerWorldY + h / 2f).toFloat()
                        drawLine(
                            color = GreenleafSoftGreen.copy(alpha = 0.72f),
                            start = Offset(cx, cy),
                            end = Offset(px, py),
                            strokeWidth = 6f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = Color.White, radius = 9f, center = Offset(px, py))
                        drawCircle(color = GreenleafDeepMintAccent, radius = 5f, center = Offset(px, py))
                    }
                }
            }
        }
    }
}
