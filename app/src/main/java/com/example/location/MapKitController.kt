package com.example.location

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.security.SafeLogger
import com.yandex.mapkit.Animation
import com.yandex.mapkit.MapKitFactory
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraListener
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.CameraUpdateReason
import com.yandex.mapkit.map.MapLoadedListener
import com.yandex.mapkit.mapview.MapView
import kotlinx.coroutines.delay
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

enum class MapKitStatus {
    NO_VALID_KEY,
    INITIALIZING,
    TILES_LOADED,
    TILE_LOAD_TIMEOUT,
    NATIVE_UNAVAILABLE
}

/**
 * Thread-safe, single-initialization lifecycle controller for Yandex MapKit Mobile SDK.
 *
 * Security note:
 * [BuildConfig.YANDEX_MAPKIT_API_KEY] is a client-side public MapKit SDK credential required by
 * the native SDK. It must be restricted in Yandex Developer Dashboard to package
 * `com.aistudio.greenleaf.uzbklm` + signing certificate SHA-1/SHA-256 and never shared with
 * server-side HTTP Geocoder keys.
 */
object YandexMapKitManager {
    private val initialized = AtomicBoolean(false)
    @Volatile
    private var nativeFailed = false

    fun hasValidClientSdkKey(): Boolean {
        val key = BuildConfig.YANDEX_MAPKIT_API_KEY.trim()
        return key.length >= 16 &&
            !key.equals("YANDEX_MAPKIT_API_KEY_PLACEHOLDER", ignoreCase = true) &&
            !key.startsWith("YOUR_", ignoreCase = true)
    }

    @Synchronized
    fun ensureInitialized(context: Context): MapKitStatus {
        if (!hasValidClientSdkKey()) return MapKitStatus.NO_VALID_KEY
        if (nativeFailed) return MapKitStatus.NATIVE_UNAVAILABLE
        if (initialized.get()) return MapKitStatus.INITIALIZING

        return try {
            val apiKey = BuildConfig.YANDEX_MAPKIT_API_KEY.trim()
            MapKitFactory.setApiKey(apiKey)
            MapKitFactory.initialize(context.applicationContext)
            initialized.set(true)
            MapKitStatus.INITIALIZING
        } catch (t: Throwable) {
            nativeFailed = true
            SafeLogger.w("MapKit", "Native Yandex MapKit unavailable on this runtime", t)
            MapKitStatus.NATIVE_UNAVAILABLE
        }
    }
}

@Composable
fun YandexNativeMapView(
    center: GeoPoint,
    zoom: Float,
    programmaticCameraVersion: Int,
    retryToken: Int,
    onCameraMoving: (GeoPoint, Float) -> Unit,
    onCameraSettled: (GeoPoint, Float) -> Unit,
    onStatusChanged: (MapKitStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val onMovingState by rememberUpdatedState(onCameraMoving)
    val onSettledState by rememberUpdatedState(onCameraSettled)
    val onStatusState by rememberUpdatedState(onStatusChanged)

    var tilesLoaded by remember(retryToken) { mutableStateOf(false) }

    val mapView = remember {
        runCatching { MapView(context) }.getOrNull()
    }

    if (mapView == null) {
        LaunchedEffect(Unit) {
            onStatusState(MapKitStatus.NATIVE_UNAVAILABLE)
        }
        return
    }

    // Strong references prevent Yandex MapKit's weak-reference listener wrapper from collecting callbacks
    val mapLoadedListener = remember(retryToken) {
        MapLoadedListener { _ ->
            tilesLoaded = true
            onStatusState(MapKitStatus.TILES_LOADED)
        }
    }
    val mapLoadedRef = remember(mapLoadedListener) { WeakReference(mapLoadedListener) }

    val cameraListener = remember {
        CameraListener { _, cameraPosition, reason, finished ->
            val target = cameraPosition.target
            val pt = GeoPoint(target.latitude, target.longitude)
            if (reason == CameraUpdateReason.GESTURES || !finished) {
                onMovingState(pt, cameraPosition.zoom)
            }
            if (finished) {
                onSettledState(pt, cameraPosition.zoom)
            }
        }
    }
    val cameraListenerRef = remember(cameraListener) { WeakReference(cameraListener) }

    // Configure map gestures, initial camera position, and listeners once per MapView/retry
    DisposableEffect(mapView, retryToken) {
        val map = mapView.mapWindow.map
        map.isScrollGesturesEnabled = true
        map.isZoomGesturesEnabled = true
        map.isRotateGesturesEnabled = true
        map.isTiltGesturesEnabled = true
        map.setMapLoadedListener(mapLoadedRef)
        map.addCameraListener(cameraListenerRef)
        map.move(
            CameraPosition(
                Point(center.latitude, center.longitude),
                zoom.coerceIn(3f, 20f),
                0f,
                0f
            )
        )
        onDispose {
            runCatching {
                map.removeCameraListener(cameraListenerRef)
                map.setMapLoadedListener(null)
            }
        }
    }

    // Synchronize BOTH MapView and MapKitFactory lifecycle, including immediate start if already STARTED
    DisposableEffect(lifecycleOwner, mapView) {
        var started = false
        fun startMapKit() {
            if (!started) {
                runCatching {
                    MapKitFactory.getInstance().onStart()
                    mapView.onStart()
                    started = true
                }.onFailure {
                    SafeLogger.w("MapKit", "Failed starting MapKit lifecycle", it)
                    onStatusState(MapKitStatus.NATIVE_UNAVAILABLE)
                }
            }
        }

        fun stopMapKit() {
            if (started) {
                runCatching {
                    mapView.onStop()
                    MapKitFactory.getInstance().onStop()
                }
                started = false
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            startMapKit()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> startMapKit()
                Lifecycle.Event.ON_STOP -> stopMapKit()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopMapKit()
        }
    }

    // Imperative programmatic camera move ONLY when external controls (city chip, search, zoom, GPS) change
    LaunchedEffect(programmaticCameraVersion, retryToken) {
        if (programmaticCameraVersion > 0) {
            runCatching {
                mapView.mapWindow.map.move(
                    CameraPosition(
                        Point(center.latitude, center.longitude),
                        zoom.coerceIn(3f, 20f),
                        0f,
                        0f
                    ),
                    Animation(Animation.Type.SMOOTH, 0.35f),
                    null
                )
            }
        }
    }

    // Tile load watchdog: report clear diagnostic timeout instead of endless blank grid
    LaunchedEffect(retryToken, tilesLoaded) {
        if (!tilesLoaded) {
            onStatusState(MapKitStatus.INITIALIZING)
            delay(9_000L)
            if (!tilesLoaded) {
                onStatusState(MapKitStatus.TILE_LOAD_TIMEOUT)
            }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier
    )
}
