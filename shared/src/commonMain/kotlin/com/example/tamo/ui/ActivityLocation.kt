package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf

@Stable
interface LocationTracker {
    val supported: Boolean
    val permissionGranted: Boolean
    val active: Boolean
    val autoPaused: Boolean
    val distanceKm: Double
    val speedKmh: Double
    val points: List<ShareRoutePoint>
    val statusText: String
    val accuracyMeters: Float? get() = null
    val currentLocation: ShareRoutePoint? get() = points.lastOrNull()
    val servicesEnabled: Boolean get() = true
    val isOnline: Boolean get() = true
    val barometerSupported: Boolean get() = false
    val altitudeSource: AltitudeSource get() = if (points.any { it.eleM != null }) AltitudeSource.GpsFiltered else AltitudeSource.Unavailable
    val elevationQuality: ElevationQuality get() = if (points.count { it.eleM != null } >= 3) ElevationQuality.Fair else ElevationQuality.Unavailable
    val currentAltitudeM: Double? get() = currentLocation?.eleM
    val elevationGainM: Double get() = 0.0
    val elevationLossM: Double get() = 0.0
    val minAltitudeM: Double? get() = null
    val maxAltitudeM: Double? get() = null
    val avgGradientPct: Double get() = 0.0
    val maxGradientPct: Double get() = 0.0
    val verticalAscentMph: Double get() = 0.0
    fun currentHikeTelemetryMeta(): HikeTelemetryMeta? = null
    fun requestPermissionAndStart()
    fun start()
    fun stop()
    fun reset()
}

object NoOpLocationTracker : LocationTracker {
    override val supported: Boolean = false
    override val permissionGranted: Boolean = false
    override val active: Boolean = false
    override val autoPaused: Boolean = false
    override val distanceKm: Double = 0.0
    override val speedKmh: Double = 0.0
    override val points: List<ShareRoutePoint> = emptyList()
    override val statusText: String = "Live GPS unavailable"
    override fun requestPermissionAndStart() = Unit
    override fun start() = Unit
    override fun stop() = Unit
    override fun reset() = Unit
}

val LocalLocationTracker = compositionLocalOf<LocationTracker> { NoOpLocationTracker }

@Composable
internal expect fun rememberLocationTracker(allowOnlineMapTiles: Boolean = false): LocationTracker
