package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Cross-platform live workout map viewport.
 * On Android, backed by OSMDroid [org.osmdroid.views.MapView] with tile caching,
 * custom TaMo slate styling, smooth route polyline, start marker, and user indicator.
 */
@Composable
expect fun LiveWorkoutMap(
    routePoints: List<ShareRoutePoint>,
    currentLocation: ShareRoutePoint?,
    mapLayer: MapLayerStyle,
    followUser: Boolean,
    recenterTrigger: Int,
    onUserPan: () -> Unit,
    onTileLoadIssue: (Boolean) -> Unit = {},
    allowOnlineTiles: Boolean = false,
    replayPoint: ShareRoutePoint? = null,
    mapOrientationDeg: Float = 0f,
    zoomDeltaTrigger: Int = 0,
    zoomDeltaStep: Double = 0.0,
    modifier: Modifier = Modifier
)
