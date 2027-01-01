package com.example.tamo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
actual fun LiveWorkoutMap(
    routePoints: List<ShareRoutePoint>,
    currentLocation: ShareRoutePoint?,
    mapLayer: MapLayerStyle,
    followUser: Boolean,
    recenterTrigger: Int,
    onUserPan: () -> Unit,
    onTileLoadIssue: (Boolean) -> Unit,
    allowOnlineTiles: Boolean,
    replayPoint: ShareRoutePoint?,
    mapOrientationDeg: Float,
    zoomDeltaTrigger: Int,
    zoomDeltaStep: Double,
    modifier: Modifier
) {
    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        if (routePoints.size >= 2) {
            ShareRouteView(
                segments = listOf(routePoints),
                trailColor = MaterialTheme.colorScheme.primary,
                markerColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxSize().padding(32.dp)
            )
        } else {
            Text(
                text = "GPS route preview",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
    }
}
