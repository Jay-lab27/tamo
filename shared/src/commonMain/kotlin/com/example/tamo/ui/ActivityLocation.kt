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
