package com.example.tamo.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

/**
 * Process-scoped live GPS session holder so screen rotations, theme changes, and
 * navigation transitions do not discard active route points or detach listeners.
 */
internal object AndroidLocationSession {
    var permissionGranted by mutableStateOf(false)
    var active by mutableStateOf(false)
    var autoPaused by mutableStateOf(false)
    var distanceKm by mutableDoubleStateOf(0.0)
    var speedKmh by mutableDoubleStateOf(0.0)
    var accuracyMeters by mutableStateOf<Float?>(null)
    var currentPoint by mutableStateOf<ShareRoutePoint?>(null)
    val points = mutableStateListOf<ShareRoutePoint>()
    var statusText by mutableStateOf("Location permission not granted")

    private var lastLocation: Location? = null
    private var lastPointWallMs: Long = 0L
    private var lowSpeedSinceMs: Long = 0L
    private var accumulatedActiveMs: Long = 0L
    private var lastTickWallMs: Long = 0L
    private var registeredManager: LocationManager? = null
    private var singleFixRequested = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (!active) return
            if (location.hasAccuracy() && location.accuracy > 35f) {
                accuracyMeters = location.accuracy
                return
            }
            val now = System.currentTimeMillis()
            if (lastTickWallMs > 0L && !autoPaused) {
                accumulatedActiveMs += (now - lastTickWallMs).coerceIn(0L, 60_000L)
            }
            lastTickWallMs = now

            val ele = if (location.hasAltitude() && location.altitude.isFinite() && location.altitude in -500.0..9000.0) {
                location.altitude
            } else null

            accuracyMeters = if (location.hasAccuracy()) location.accuracy else null
            currentPoint = ShareRoutePoint(location.latitude, location.longitude, eleM = ele, timeMs = accumulatedActiveMs)

            val prev = lastLocation
            val timeDeltaMs = if (prev != null && location.time > prev.time) {
                location.time - prev.time
            } else if (prev != null && lastPointWallMs > 0L) {
                now - lastPointWallMs
            } else 1000L
            val dtSec = (timeDeltaMs / 1000.0).coerceAtLeast(0.5)
            val deltaMeters = prev?.distanceTo(location)?.toDouble() ?: 0.0
            // Reject impossible GPS teleport jumps (> 38 m/s ~ 136 km/h)
            if (prev != null && deltaMeters / dtSec > 38.0) {
                return
            }

            // Filter stationary GPS jitter using accuracy-scaled displacement gate
            val driftGateMeters = if (location.hasAccuracy() && (!location.hasSpeed() || location.speed < 0.6f)) {
                maxOf(3.0, (location.accuracy * 0.45f).toDouble())
            } else 3.0

            val reportedKmh = if (location.hasSpeed()) (location.speed * 3.6).toDouble() else 0.0
            val displacedKmh = if (prev != null && deltaMeters >= driftGateMeters) {
                (deltaMeters / dtSec) * 3.6
            } else 0.0
            val speed = maxOf(reportedKmh, displacedKmh)
            speedKmh = speed.coerceAtLeast(0.0)

            if (speedKmh < 0.4) {
                if (lowSpeedSinceMs == 0L) lowSpeedSinceMs = now
                else if (now - lowSpeedSinceMs >= 8000L) autoPaused = true
            } else {
                lowSpeedSinceMs = 0L
                if (speedKmh >= 1.2) autoPaused = false
            }

            if (prev != null) {
                if (deltaMeters >= driftGateMeters && deltaMeters <= 250.0) {
                    distanceKm += deltaMeters / 1000.0
                    points.add(ShareRoutePoint(location.latitude, location.longitude, eleM = ele, timeMs = accumulatedActiveMs))
                    lastLocation = location
                    lastPointWallMs = now
                }
            } else {
                points.add(ShareRoutePoint(location.latitude, location.longitude, eleM = ele, timeMs = accumulatedActiveMs))
                lastLocation = location
                lastPointWallMs = now
            }
            statusText = if (autoPaused) "GPS active · auto-paused" else "GPS active · ${points.size} pts"
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    fun refreshPermission(context: Context): Boolean {
        val granted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        permissionGranted = granted
        if (!active && points.isEmpty()) {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            statusText = if (manager == null) "Location hardware unavailable"
            else if (granted) "GPS ready"
            else "Location permission not granted"
        }
        return granted
    }

    @SuppressLint("MissingPermission")
    fun seedLastKnownLocation(context: Context) {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        if (currentPoint != null) return
        if (!refreshPermission(context)) return
        val best = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
        if (best != null) {
            currentPoint = ShareRoutePoint(best.latitude, best.longitude)
            accuracyMeters = if (best.hasAccuracy()) best.accuracy else null
        } else if (!singleFixRequested) {
            singleFixRequested = true
            val appCtx = context.applicationContext
            val provider = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
            if (provider != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching {
                    manager.getCurrentLocation(provider, null, appCtx.mainExecutor) { loc ->
                        if (loc != null && currentPoint == null) {
                            currentPoint = ShareRoutePoint(loc.latitude, loc.longitude)
                            accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startUpdates(context: Context) {
        val appCtx = context.applicationContext
        val manager = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            statusText = "Location hardware unavailable"
            return
        }
        if (!refreshPermission(appCtx)) {
            statusText = "Location permission needed for live GPS"
            return
        }
        seedLastKnownLocation(appCtx)
        runCatching {
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
            if (providers.isEmpty()) {
                statusText = "Enable device location services"
                active = false
                return
            }
            registeredManager?.let { prev -> runCatching { prev.removeUpdates(listener) } }
            registeredManager = manager
            providers.forEach { provider ->
                manager.requestLocationUpdates(provider, 2000L, 3f, listener, Looper.getMainLooper())
            }
            LocationTrackingService.start(appCtx)
            lastTickWallMs = System.currentTimeMillis()
            active = true
            statusText = "Searching for GPS signal…"
        }.onFailure {
            active = false
            statusText = "Could not start GPS"
        }
    }

    fun stopUpdates(context: Context) {
        val appCtx = context.applicationContext
        runCatching { registeredManager?.removeUpdates(listener) }
        registeredManager = null
        LocationTrackingService.stop(appCtx)
        if (lastTickWallMs > 0L && active && !autoPaused) {
            accumulatedActiveMs += (System.currentTimeMillis() - lastTickWallMs).coerceIn(0L, 60_000L)
        }
        lastTickWallMs = 0L
        active = false
        autoPaused = false
        lowSpeedSinceMs = 0L
        // Clear lastLocation on stop/pause so resuming later never draws a straight-line jump.
        lastLocation = null
        lastPointWallMs = 0L
        speedKmh = 0.0
        statusText = if (permissionGranted) "GPS paused" else "Location permission not granted"
    }

    fun reset(context: Context) {
        stopUpdates(context)
        accumulatedActiveMs = 0L
        lastTickWallMs = 0L
        distanceKm = 0.0
        speedKmh = 0.0
        accuracyMeters = null
        currentPoint = null
        lastLocation = null
        points.clear()
        statusText = if (permissionGranted) "GPS ready" else "Location permission not granted"
    }
}

@Composable
internal actual fun rememberLocationTracker(allowOnlineMapTiles: Boolean): LocationTracker {
    val context = LocalContext.current.applicationContext
    val manager = remember(context) { context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager }
    remember(context) {
        OsmConfigInitializer.ensureInitialized(context)
        AndroidLocationSession.refreshPermission(context)
        true
    }

    fun hasNetworkConnection(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun areLocationServicesEnabled(): Boolean {
        if (manager == null) return false
        return runCatching {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    LaunchedEffect(AndroidLocationSession.permissionGranted) {
        if (AndroidLocationSession.permissionGranted) {
            AndroidLocationSession.seedLastKnownLocation(context)
        }
    }
    LaunchedEffect(allowOnlineMapTiles, AndroidLocationSession.currentPoint?.lat, AndroidLocationSession.currentPoint?.lon) {
        if (allowOnlineMapTiles) {
            val pt = AndroidLocationSession.currentPoint
            if (pt != null && pt.lat.isFinite() && pt.lon.isFinite()) {
                OsmTilePrewarmer.prewarmAround(context, pt.lat, pt.lon)
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        AndroidLocationSession.permissionGranted = grants.values.any { it }
        if (AndroidLocationSession.permissionGranted) AndroidLocationSession.startUpdates(context)
        else AndroidLocationSession.statusText = "Location permission denied"
    }

    val permissionGranted = AndroidLocationSession.permissionGranted
    val active = AndroidLocationSession.active
    val autoPaused = AndroidLocationSession.autoPaused
    val distanceKm = AndroidLocationSession.distanceKm
    val speedKmh = AndroidLocationSession.speedKmh
    val accuracyMeters = AndroidLocationSession.accuracyMeters
    val currentPoint = AndroidLocationSession.currentPoint
    val statusText = AndroidLocationSession.statusText
    val pointsCount = AndroidLocationSession.points.size

    return remember(permissionGranted, active, autoPaused, distanceKm, speedKmh, accuracyMeters, currentPoint, statusText, pointsCount) {
        object : LocationTracker {
            override val supported: Boolean = manager != null
            override val permissionGranted: Boolean = permissionGranted
            override val active: Boolean = active
            override val autoPaused: Boolean = autoPaused
            override val distanceKm: Double = distanceKm
            override val speedKmh: Double = speedKmh
            override val points: List<ShareRoutePoint> = AndroidLocationSession.points.toList()
            override val statusText: String = statusText
            override val accuracyMeters: Float? = accuracyMeters
            override val currentLocation: ShareRoutePoint? = currentPoint ?: AndroidLocationSession.points.lastOrNull()
            override val servicesEnabled: Boolean = areLocationServicesEnabled()
            override val isOnline: Boolean = hasNetworkConnection()
            override fun requestPermissionAndStart() {
                if (AndroidLocationSession.refreshPermission(context)) AndroidLocationSession.startUpdates(context)
                else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }
            override fun start() = AndroidLocationSession.startUpdates(context)
            override fun stop() = AndroidLocationSession.stopUpdates(context)
            override fun reset() = AndroidLocationSession.reset(context)
        }
    }
}
