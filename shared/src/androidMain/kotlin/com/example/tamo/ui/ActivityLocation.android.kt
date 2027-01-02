package com.example.tamo.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Process-scoped live GPS + barometric elevation session holder so screen rotations,
 * theme changes, and screen lock transitions preserve route points and elevation state.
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

    var barometerSupported by mutableStateOf(false)
    var altitudeSource by mutableStateOf(AltitudeSource.Unavailable)
    var elevationQuality by mutableStateOf(ElevationQuality.Unavailable)
    var currentAltitudeM by mutableStateOf<Double?>(null)
    var elevationGainM by mutableDoubleStateOf(0.0)
    var elevationLossM by mutableDoubleStateOf(0.0)
    var minAltitudeM by mutableStateOf<Double?>(null)
    var maxAltitudeM by mutableStateOf<Double?>(null)
    var avgGradientPct by mutableDoubleStateOf(0.0)
    var maxGradientPct by mutableDoubleStateOf(0.0)
    var verticalAscentMph by mutableDoubleStateOf(0.0)

    private var lastLocation: Location? = null
    private var lastPointWallMs: Long = 0L
    private var lowSpeedSinceMs: Long = 0L
    private var accumulatedActiveMs: Long = 0L
    private var lastTickWallMs: Long = 0L
    private var registeredManager: LocationManager? = null
    private var registeredSensorManager: SensorManager? = null
    private var registeredContext: Context? = null
    private var singleFixRequested = false
    private var lastNotifUpdateMs: Long = 0L

    private var baroBaselineAltitudeM: Double? = null
    private var latestSmoothedBaroRawM: Double? = null
    private var gpsAnchorEleM: Double? = null

    private val pressureListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (!active || event.sensor.type != Sensor.TYPE_PRESSURE) return
            val hpa = event.values.firstOrNull()?.takeIf { it.isFinite() && it in 250f..1100f } ?: return
            val rawAlt = pressureHpaToAltitudeMeters(hpa)
            val prev = latestSmoothedBaroRawM
            val smoothed = if (prev == null) rawAlt else prev * 0.72 + rawAlt * 0.28
            latestSmoothedBaroRawM = smoothed
            if (baroBaselineAltitudeM == null) {
                baroBaselineAltitudeM = smoothed
            }
            val gpsBase = gpsAnchorEleM
            val baroBase = baroBaselineAltitudeM
            if (baroBase != null) {
                val relDelta = smoothed - baroBase
                val fused = (gpsBase ?: baroBase) + relDelta
                currentAltitudeM = fused
                altitudeSource = AltitudeSource.BarometerFused
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private fun refreshLiveElevationMetrics() {
        val src = when {
            altitudeSource == AltitudeSource.BarometerFused -> AltitudeSource.BarometerFused
            points.any { it.eleM != null } || currentAltitudeM != null -> AltitudeSource.GpsFiltered
            else -> AltitudeSource.Unavailable
        }
        val filtered = filterElevationTrack(
            points = points,
            durationSec = (accumulatedActiveMs / 1000L).toInt(),
            sourceHint = src,
            accuracyMeters = accuracyMeters
        )
        if (filtered != null) {
            elevationGainM = filtered.cumulativeGainM
            elevationLossM = filtered.cumulativeLossM
            minAltitudeM = filtered.minAltitudeM
            maxAltitudeM = filtered.maxAltitudeM
            avgGradientPct = filtered.avgGradientPct
            maxGradientPct = filtered.maxGradientPct
            verticalAscentMph = filtered.verticalAscentMph
            altitudeSource = filtered.source
            elevationQuality = filtered.quality
            currentAltitudeM = filtered.smoothedElevationsM.lastOrNull() ?: currentAltitudeM
        } else if (currentAltitudeM != null) {
            altitudeSource = src
            elevationQuality = ElevationQuality.Low
        }
    }

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (!active) return
            if (location.hasAccuracy() && location.accuracy > 35f) {
                accuracyMeters = location.accuracy
                statusText = if (autoPaused) "GPS weak · paused" else "GPS weak (${location.accuracy.toInt()} m)"
                return
            }
            val prev = lastLocation
            // Reject duplicate location samples delivered out-of-order or with identical coordinates & timestamp
            if (prev != null && location.time > 0L && location.time <= prev.time && prev.distanceTo(location) < 0.8f) {
                return
            }
            val now = System.currentTimeMillis()
            if (lastTickWallMs > 0L && !autoPaused) {
                accumulatedActiveMs += (now - lastTickWallMs).coerceIn(0L, 60_000L)
            }
            lastTickWallMs = now

            val rawGpsEle = if (location.hasAltitude() && location.altitude.isFinite() && location.altitude in -420.0..8850.0) {
                location.altitude
            } else null

            val baroDelta = if (latestSmoothedBaroRawM != null && baroBaselineAltitudeM != null) {
                latestSmoothedBaroRawM!! - baroBaselineAltitudeM!!
            } else 0.0
            val baroResponding = barometerSupported &&
                latestSmoothedBaroRawM != null &&
                baroBaselineAltitudeM != null &&
                (rawGpsEle == null || gpsAnchorEleM == null || abs(baroDelta) >= 0.4 || abs(rawGpsEle - gpsAnchorEleM!!) < 8.0)

            if (rawGpsEle != null) {
                if (gpsAnchorEleM == null) {
                    gpsAnchorEleM = rawGpsEle
                } else if (baroResponding) {
                    // Gently correct slow barometric weather drift without introducing GPS altitude flutter
                    val fusedPred = (gpsAnchorEleM ?: rawGpsEle) + baroDelta
                    val drift = rawGpsEle - fusedPred
                    if (abs(drift) < 25.0) {
                        gpsAnchorEleM = (gpsAnchorEleM ?: rawGpsEle) + drift * 0.08
                    }
                } else {
                    // Static/emulated barometer sensor detected while GPS shifted cleanly: follow filtered GPS directly
                    gpsAnchorEleM = rawGpsEle
                    altitudeSource = AltitudeSource.GpsFiltered
                }
            }

            val resolvedEle = when {
                baroResponding -> {
                    val base = gpsAnchorEleM ?: rawGpsEle ?: baroBaselineAltitudeM!!
                    base + baroDelta
                }
                rawGpsEle != null -> rawGpsEle
                else -> currentAltitudeM
            }
            if (resolvedEle != null) {
                currentAltitudeM = resolvedEle
                if (altitudeSource == AltitudeSource.Unavailable || (!baroResponding && rawGpsEle != null)) {
                    altitudeSource = if (baroResponding) AltitudeSource.BarometerFused else AltitudeSource.GpsFiltered
                }
            }

            accuracyMeters = if (location.hasAccuracy()) location.accuracy else null
            currentPoint = ShareRoutePoint(location.latitude, location.longitude, eleM = resolvedEle, timeMs = accumulatedActiveMs)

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

            val reportedKmh = if (location.hasSpeed()) (location.speed * 3.6) else 0.0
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
                    points.add(ShareRoutePoint(location.latitude, location.longitude, eleM = resolvedEle, timeMs = accumulatedActiveMs))
                    lastLocation = location
                    lastPointWallMs = now
                    refreshLiveElevationMetrics()
                }
            } else {
                points.add(ShareRoutePoint(location.latitude, location.longitude, eleM = resolvedEle, timeMs = accumulatedActiveMs))
                lastLocation = location
                lastPointWallMs = now
                refreshLiveElevationMetrics()
            }
            statusText = if (autoPaused) "GPS active · auto-paused" else "GPS active · ${points.size} pts"
            registeredContext?.let { ctx ->
                if (now - lastNotifUpdateMs >= 8000L) {
                    lastNotifUpdateMs = now
                    val distLabel = "${(distanceKm * 100.0).roundToInt() / 100.0} km"
                    val gainLabel = if (elevationGainM >= 1.0) " · +${elevationGainM.roundToInt()} m gain" else ""
                    LocationTrackingService.update(ctx, "TAMO · Outdoor tracking", "$distLabel recorded$gainLabel")
                }
            }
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
            registeredContext = appCtx
            providers.forEach { provider ->
                manager.requestLocationUpdates(provider, 2000L, 3f, listener, Looper.getMainLooper())
            }
            val sensorMgr = appCtx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val pressureSensor = sensorMgr?.getDefaultSensor(Sensor.TYPE_PRESSURE)
            barometerSupported = pressureSensor != null
            if (sensorMgr != null && pressureSensor != null) {
                runCatching { sensorMgr.unregisterListener(pressureListener) }
                registeredSensorManager = sensorMgr
                sensorMgr.registerListener(pressureListener, pressureSensor, SensorManager.SENSOR_DELAY_NORMAL)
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
        runCatching { registeredSensorManager?.unregisterListener(pressureListener) }
        registeredSensorManager = null
        registeredContext = null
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
        baroBaselineAltitudeM = null
        latestSmoothedBaroRawM = null
        gpsAnchorEleM = null
        currentAltitudeM = null
        elevationGainM = 0.0
        elevationLossM = 0.0
        minAltitudeM = null
        maxAltitudeM = null
        avgGradientPct = 0.0
        maxGradientPct = 0.0
        verticalAscentMph = 0.0
        altitudeSource = AltitudeSource.Unavailable
        elevationQuality = ElevationQuality.Unavailable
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
    val mapCacheState by OsmTileCacheCoordinator.stateFlow.collectAsState()
    LaunchedEffect(allowOnlineMapTiles, mapCacheState.isOnline, mapCacheState.isClearing, AndroidLocationSession.currentPoint?.lat, AndroidLocationSession.currentPoint?.lon) {
        if (allowOnlineMapTiles && mapCacheState.isOnline && !mapCacheState.isClearing) {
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
    val baroSupported = AndroidLocationSession.barometerSupported
    val altSource = AndroidLocationSession.altitudeSource
    val eleQuality = AndroidLocationSession.elevationQuality
    val curAlt = AndroidLocationSession.currentAltitudeM
    val eleGain = AndroidLocationSession.elevationGainM
    val eleLoss = AndroidLocationSession.elevationLossM
    val minAlt = AndroidLocationSession.minAltitudeM
    val maxAlt = AndroidLocationSession.maxAltitudeM
    val avgGrad = AndroidLocationSession.avgGradientPct
    val maxGrad = AndroidLocationSession.maxGradientPct
    val ascMph = AndroidLocationSession.verticalAscentMph

    return remember(permissionGranted, active, autoPaused, distanceKm, speedKmh, accuracyMeters, currentPoint, statusText, pointsCount, eleGain, curAlt, altSource) {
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
            override val barometerSupported: Boolean = baroSupported
            override val altitudeSource: AltitudeSource = altSource
            override val elevationQuality: ElevationQuality = eleQuality
            override val currentAltitudeM: Double? = curAlt
            override val elevationGainM: Double = eleGain
            override val elevationLossM: Double = eleLoss
            override val minAltitudeM: Double? = minAlt
            override val maxAltitudeM: Double? = maxAlt
            override val avgGradientPct: Double = avgGrad
            override val maxGradientPct: Double = maxGrad
            override val verticalAscentMph: Double = ascMph
            override fun currentHikeTelemetryMeta(): HikeTelemetryMeta? =
                if (points.isEmpty() && curAlt == null) null
                else HikeTelemetryMeta(
                    elevationGainM = eleGain,
                    elevationLossM = eleLoss,
                    minAltitudeM = minAlt,
                    maxAltitudeM = maxAlt,
                    avgGradientPct = avgGrad,
                    maxGradientPct = maxGrad,
                    verticalAscentMph = ascMph,
                    altitudeSource = altSource,
                    elevationQuality = eleQuality
                )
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
