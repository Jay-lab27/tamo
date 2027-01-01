package com.example.tamo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

private fun routeDistanceKmTotal(route: ShareRoute?): Double {
    if (route == null) return 0.0
    return route.segments.sumOf { routeDistanceKm(it) }
}

private fun tabularStyle(
    size: TextUnit,
    weight: FontWeight = FontWeight.Bold,
    color: Color
) = TextStyle(
    fontSize = size,
    fontWeight = weight,
    color = color,
    fontFeatureSettings = "tnum"
)

@Composable
fun LiveGpsTrackingScreen(
    s: PrototypeState,
    n: Navigator
) {
    val tracker = LocalLocationTracker.current
    val mapCache = LocalMapTileCache.current
    val cacheState = mapCache.state
    val trackingVm: WorkoutTrackingViewModel = viewModel { WorkoutTrackingViewModel() }
    val uiState by trackingVm.uiState.collectAsState()

    LaunchedEffect(s.activitySessionToken) {
        trackingVm.syncSessionToken(s.activitySessionToken, s.activityType, s.activityCountdown)
    }

    LaunchedEffect(
        s.activityType,
        s.activitySeconds,
        s.activityPaused,
        s.activityCountdown
    ) {
        trackingVm.syncFromPrototypeState(
            activityType = s.activityType,
            elapsedSeconds = s.activitySeconds,
            paused = s.activityPaused,
            countdownSeconds = s.activityCountdown
        )
    }

    LaunchedEffect(
        tracker.supported,
        tracker.permissionGranted,
        tracker.active,
        tracker.autoPaused,
        tracker.distanceKm,
        tracker.speedKmh,
        tracker.points.size,
        tracker.accuracyMeters,
        tracker.currentLocation,
        tracker.servicesEnabled,
        tracker.isOnline
    ) {
        trackingVm.onTrackerSnapshot(tracker)
    }

    val definition = activityDefinition(s.activityType)
    val isSpeedPrimary = s.activityType in listOf("Cycling", "Indoor cycling", "Elliptical")
    val imperial = s.units == "Imperial"
    val showGpsUi = s.activityUsesGps && definition.metric == ActivityMetric.Kilometres
    val liveKcal = remember(s.activityType, s.activitySeconds, uiState.distanceKm) {
        val dist = uiState.distanceKm.takeIf { it > 0.01 && definition.metric == ActivityMetric.Kilometres }
        SavedActivity("", s.activityType, s.activitySeconds, dist, "", 0L, 0).estimatedKcal(s.bodyWeightKg())
    }
    DisposableEffect(s.activityActive, s.activitySeconds) {
        n.backGuard = if (s.activityActive && s.activitySeconds > 0) {
            {
                n.confirm("Leave live tracking?", "Your activity timer continues running in Move.", "Leave screen") { n.forceBack() }
                true
            }
        } else null
        onDispose { n.backGuard = null }
    }

    val bg = MaterialTheme.colorScheme.background
    val cardGlass = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)
    val border = MaterialTheme.colorScheme.outlineVariant
    val primaryRed = MaterialTheme.colorScheme.primary
    val onPrimaryRed = MaterialTheme.colorScheme.onPrimary
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    var mapOrientationDeg by remember { mutableFloatStateOf(0f) }
    var zoomDeltaTrigger by remember { mutableIntStateOf(0) }
    var zoomDeltaStep by remember { mutableDoubleStateOf(0.0) }

    Box(Modifier.fillMaxSize().background(bg)) {
        if (showGpsUi) {
            // 1. Full-bleed OSMDroid Live Map
            LiveWorkoutMap(
                routePoints = uiState.routePoints,
                currentLocation = uiState.currentLocation,
                mapLayer = uiState.mapLayer,
                followUser = uiState.followUser,
                recenterTrigger = uiState.recenterTrigger,
                onUserPan = { trackingVm.setFollowUser(false) },
                onTileLoadIssue = { trackingVm.setTilesOfflineOrSlow(it) },
                allowOnlineTiles = s.onlineMapTiles,
                mapOrientationDeg = mapOrientationDeg,
                zoomDeltaTrigger = zoomDeltaTrigger,
                zoomDeltaStep = zoomDeltaStep,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle top/bottom vignette for contrast over map tiles
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(bg.copy(alpha = 0.72f), Color.Transparent)))
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, bg.copy(alpha = 0.84f))))
            )
        } else {
            // Clean indoor / non-GPS focus timer backdrop
            Box(
                Modifier.fillMaxSize().padding(bottom = 220.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DotLabel(if (s.activityPaused) "PAUSED" else "TIMING", color = if (s.activityPaused) muted else primaryRed, size = 13.sp)
                    Text(
                        clock(s.activitySeconds),
                        style = tabularStyle(68.sp, FontWeight.Bold, ink),
                        fontFamily = LocalTamoType.current.heading
                    )
                    Text("$liveKcal est. kcal · Offline timer", fontFamily = LocalTamoType.current.mono, fontSize = 12.sp, color = muted)
                }
            }
        }

        // 2. Top Floating Bar
        Column(
            Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cardGlass)
                        .border(1.dp, border, CircleShape)
                        .semantics {
                            contentDescription = "Go back"
                            role = Role.Button
                        }
                        .clickable {
                            if (s.activityActive && s.activitySeconds > 0) {
                                n.confirm("Leave live tracking?", "Your activity timer continues running in Move.", "Leave screen") { n.back() }
                            } else n.back()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("back", color = ink, modifier = Modifier.size(18.dp))
                }

                // Workout Type Badge
                Row(
                    Modifier
                        .weight(1f, fill = false)
                        .clip(CircleShape)
                        .background(cardGlass)
                        .border(1.dp, border, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (s.activityPaused) muted else primaryRed)
                    )
                    Text(
                        s.activityType.uppercase(),
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = ink,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                // GPS Signal Status Pill
                if (showGpsUi) {
                    GpsStatusBadge(uiState.gpsSignal, uiState.accuracyMeters, s.activityPaused) {
                        when (uiState.gpsSignal) {
                            GpsSignalState.PermissionDenied -> tracker.requestPermissionAndStart()
                            GpsSignalState.ServicesDisabled -> tracker.start()
                            else -> Unit
                        }
                    }
                } else {
                    StatusPill("TIMER", active = !s.activityPaused)
                }
            }

            if (showGpsUi && uiState.gpsSignal == GpsSignalState.PermissionDenied) {
                GpsGuidanceBanner(
                    message = "Location permission needed to draw your live GPS route.",
                    actionLabel = "Allow GPS",
                    onAction = { tracker.requestPermissionAndStart() }
                )
            } else if (showGpsUi && uiState.gpsSignal == GpsSignalState.ServicesDisabled) {
                GpsGuidanceBanner(
                    message = "Device Location Services are off. Timer continues; enable GPS to map route.",
                    actionLabel = "Retry",
                    onAction = { tracker.start() }
                )
            } else if (showGpsUi && uiState.tilesOfflineOrSlow) {
                Row(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CircleShape)
                        .background(cardGlass)
                        .border(1.dp, border, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(primaryRed))
                    Text(
                        when {
                            !s.onlineMapTiles && cacheState.cachedBytes > 0L ->
                                "OFFLINE · CACHED MAP (${formatMapCacheSize(cacheState.cachedBytes)}) · GPS RECORDING"
                            !s.onlineMapTiles -> "OFFLINE MAP ONLY · GPS RECORDING"
                            !cacheState.isOnline && cacheState.cachedBytes > 0L ->
                                "NO INTERNET · USING CACHED MAP · GPS RECORDING"
                            !cacheState.isOnline -> "NO INTERNET · GPS RECORDING"
                            else -> "OFFLINE / CACHED MAP · GPS RECORDING"
                        },
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.8.sp,
                        color = ink
                    )
                }
            }
            if (showGpsUi) {
                Text(
                    "Powered by Esri · © OpenStreetMap contributors",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 9.sp,
                    color = muted,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .clip(CircleShape)
                        .background(cardGlass.copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // 3. Floating Map Controls (Right Side)
        if (showGpsUi) Column(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End
        ) {
            val recenterBg by animateColorAsState(if (!uiState.followUser) primaryRed else cardGlass)
            val recenterInk by animateColorAsState(if (!uiState.followUser) onPrimaryRed else ink)
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(recenterBg)
                    .border(1.dp, if (!uiState.followUser) primaryRed else border, CircleShape)
                    .semantics {
                        contentDescription = if (uiState.followUser) "Following GPS location" else "Recenter map on current location"
                        role = Role.Button
                    }
                    .clickable { trackingVm.requestRecenter() },
                contentAlignment = Alignment.Center
            ) {
                Glyph("route", color = recenterInk, modifier = Modifier.size(18.dp))
            }

            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(cardGlass)
                    .border(1.dp, border, CircleShape)
                    .semantics {
                        contentDescription = "Switch map style, current ${uiState.mapLayer.label}"
                        role = Role.Button
                    }
                    .clickable { trackingVm.toggleMapLayer() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    uiState.mapLayer.shortLabel,
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink
                )
            }

            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(cardGlass)
                    .border(1.dp, border, CircleShape)
                    .semantics {
                        contentDescription = if (uiState.telemetryExpanded) "Collapse live telemetry" else "Expand live telemetry"
                        role = Role.Button
                    }
                    .clickable { trackingVm.toggleTelemetryExpanded() },
                contentAlignment = Alignment.Center
            ) {
                Glyph("stats", color = if (uiState.telemetryExpanded) primaryRed else ink, modifier = Modifier.size(18.dp))
            }

            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(cardGlass)
                    .border(1.dp, if (mapOrientationDeg != 0f) primaryRed else border, CircleShape)
                    .clickable { mapOrientationDeg = if (mapOrientationDeg == 0f) 45f else if (mapOrientationDeg == 45f) 90f else 0f },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (mapOrientationDeg == 0f) "N" else "${mapOrientationDeg.toInt()}°",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (mapOrientationDeg == 0f) ink else primaryRed
                )
            }

            Row(
                Modifier
                    .clip(CircleShape)
                    .background(cardGlass)
                    .border(1.dp, border, CircleShape),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(38.dp).clickable { zoomDeltaStep = -1.0; zoomDeltaTrigger++ },
                    contentAlignment = Alignment.Center
                ) {
                    Text("−", fontFamily = LocalTamoType.current.mono, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ink)
                }
                Box(Modifier.width(1.dp).height(18.dp).background(border))
                Box(
                    Modifier.size(38.dp).clickable { zoomDeltaStep = 1.0; zoomDeltaTrigger++ },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", fontFamily = LocalTamoType.current.mono, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ink)
                }
            }
        }

        // 4. Countdown Overlay (blocks taps underneath while counting down)
        if (s.activityCountdown > 0) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(bg.copy(alpha = 0.78f))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DotLabel("GET READY", color = primaryRed, size = 13.sp)
                    Text(
                        s.activityCountdown.toString(),
                        style = tabularStyle(76.sp, FontWeight.Bold, ink),
                        fontFamily = LocalTamoType.current.dots
                    )
                }
            }
        }

        // 5. Bottom Expandable Telemetry & Controls Sheet (Nothing-OS monochrome + Signal Red)
        Column(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(cardGlass)
                .border(1.dp, border, RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { trackingVm.toggleTelemetryExpanded() }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (s.activityPaused || uiState.stationary) muted else primaryRed)
                    )
                    Text(
                        when {
                            s.activityPaused -> "PAUSED"
                            tracker.active && tracker.autoPaused && s.autoPause -> "AUTO-PAUSED"
                            uiState.stationary -> "STATIONARY"
                            tracker.active -> "GPS LIVE"
                            else -> "TIMING"
                        },
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = if (s.activityPaused || uiState.stationary) muted else primaryRed
                    )
                }
                Box(
                    Modifier
                        .width(34.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(border)
                )
                Text(
                    if (uiState.telemetryExpanded) "[ − ]" else "[ + ]",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = muted
                )
            }

            // Primary Telemetry Row
            val distDisplay = if (imperial) uiState.distanceKm * 0.621371 else uiState.distanceKm
            val speedDisplay = if (imperial) uiState.currentSpeedKmh * 0.621371 else uiState.currentSpeedKmh
            val avgSpeedDisplay = if (imperial) uiState.avgSpeedKmh * 0.621371 else uiState.avgSpeedKmh
            fun formatImperialPace(kmh: Double): String {
                if (kmh < 0.5) return "--:--"
                val secPerMi = (3600.0 / (kmh * 0.621371)).roundToInt().coerceAtMost(5999)
                return "${secPerMi / 60}:${(secPerMi % 60).toString().padStart(2, '0')}"
            }
            val avgPaceDisplay = if (imperial) formatImperialPace(uiState.avgSpeedKmh) else uiState.avgPaceText
            val curPaceDisplay = if (imperial) formatImperialPace(uiState.currentSpeedKmh) else uiState.currentPaceText
            val isHiking = s.activityType == "Hiking"
            if (isHiking && showGpsUi) {
                // Dedicated high-contrast outdoor Live Hiking telemetry HUD
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Kicker("OUTDOOR HIKING TELEMETRY", red = true)
                    StatusPill(tracker.altitudeSource.badge, active = tracker.altitudeSource.measured)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    TelemetryMetricBlock(
                        value = shareDistance(distDisplay),
                        label = if (imperial) "DISTANCE (MI)" else "DISTANCE (KM)",
                        valueColor = ink,
                        labelColor = muted,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricBlock(
                        value = clock(s.activitySeconds),
                        label = "ELAPSED TIME",
                        valueColor = ink,
                        labelColor = muted,
                        modifier = Modifier.weight(1.1f)
                    )
                    TelemetryMetricBlock(
                        value = tracker.currentAltitudeM?.let { "${it.roundToInt()}m" } ?: "—",
                        label = "ALTITUDE",
                        valueColor = ink,
                        labelColor = muted,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    TelemetryMetricBlock(
                        value = "+${tracker.elevationGainM.roundToInt()}m",
                        label = "ELEV GAIN",
                        valueColor = primaryRed,
                        labelColor = muted,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricBlock(
                        value = "${number(speedDisplay)} ${if (imperial) "mph" else "km/h"}",
                        label = "CUR SPEED",
                        valueColor = ink,
                        labelColor = muted,
                        compact = true,
                        modifier = Modifier.weight(1.1f)
                    )
                    TelemetryMetricBlock(
                        value = if (tracker.elevationGainM >= 5.0) "${tracker.verticalAscentMph.roundToInt()}m/h" else "${number(tracker.avgGradientPct)}%",
                        label = if (tracker.elevationGainM >= 5.0) "ASCENT RATE" else "AVG GRADE",
                        valueColor = ink,
                        labelColor = muted,
                        compact = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    TelemetryMetricBlock(
                        value = clock(s.activitySeconds),
                        label = "TIME",
                        valueColor = ink,
                        labelColor = muted,
                        modifier = Modifier.weight(1.1f)
                    )
                    if (showGpsUi) {
                        TelemetryMetricBlock(
                            value = if (isSpeedPrimary) number(speedDisplay) else avgPaceDisplay,
                            label = if (isSpeedPrimary) if (imperial) "SPEED (MPH)" else "SPEED (KM/H)" else if (imperial) "AVG PACE (/MI)" else "AVG PACE (/KM)",
                            valueColor = ink,
                            labelColor = muted,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricBlock(
                            value = shareDistance(distDisplay),
                            label = if (imperial) "DISTANCE (MI)" else "DISTANCE (KM)",
                            valueColor = ink,
                            labelColor = muted,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        TelemetryMetricBlock(
                            value = "$liveKcal",
                            label = "EST. KCAL",
                            valueColor = ink,
                            labelColor = muted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Expandable Secondary Telemetry
            AnimatedVisibility(
                visible = uiState.telemetryExpanded && showGpsUi,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = border)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TelemetryMetricBlock(
                            value = if (isSpeedPrimary) number(avgSpeedDisplay) else curPaceDisplay,
                            label = if (isSpeedPrimary) if (imperial) "AVG MPH" else "AVG KM/H" else "CUR PACE",
                            valueColor = ink,
                            labelColor = muted,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricBlock(
                            value = "$liveKcal",
                            label = "EST. KCAL",
                            valueColor = ink,
                            labelColor = muted,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricBlock(
                            value = uiState.accuracyMeters?.let { "±${it.roundToInt()}m" } ?: "${uiState.routePoints.size} pts",
                            label = "GPS FIX",
                            valueColor = muted,
                            labelColor = muted,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        uiState.currentLocation?.eleM?.let { ele ->
                            TelemetryMetricBlock(
                                value = "${ele.roundToInt()}m",
                                label = "ELEV",
                                valueColor = muted,
                                labelColor = muted,
                                compact = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                    }
                }
            }

            // Primary Controls: Pause/Resume & Finish (TaMo standard buttons)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val paused = s.activityPaused
                Secondary(
                    text = if (paused) "Resume" else "Pause",
                    modifier = Modifier.weight(1f)
                ) {
                    val nextPaused = !paused
                    s.pauseActivity(nextPaused)
                    if (nextPaused) {
                        trackingVm.pauseSession()
                        if (tracker.active) tracker.stop()
                    } else {
                        trackingVm.resumeSession()
                        if (showGpsUi && tracker.supported) tracker.requestPermissionAndStart()
                    }
                }

                Primary(
                    text = "Finish",
                    modifier = Modifier.weight(1f),
                    enabled = s.activitySeconds > 0,
                    signal = true
                ) {
                    val complete = {
                        if (showGpsUi && definition.metric == ActivityMetric.Kilometres &&
                            s.activityMetric.isBlank() &&
                            tracker.distanceKm > 0.01
                        ) {
                            s.activityMetric = shareDistance(tracker.distanceKm)
                        }
                        if (tracker.active) tracker.stop()
                        trackingVm.finishSession()
                        s.pauseActivity(true)
                        n.backGuard = null
                        n.go(Route.ActivityDone)
                    }
                    n.confirm("Finish this activity?", "Stop the timer and review your summary before saving.", "Finish", complete)
                }
            }

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(
                    onClick = {
                        n.confirm(
                            "Discard activity?",
                            "The unfinished timer and its entries will be removed.",
                            "Discard"
                        ) {
                            tracker.reset()
                            trackingVm.resetSession()
                            s.discardActivity()
                            n.root(Route.Move)
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Discard activity", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricBlock(
    value: String,
    label: String,
    valueColor: Color,
    labelColor: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            value,
            style = tabularStyle(if (compact) 18.sp else 25.sp, FontWeight.Bold, valueColor),
            fontFamily = LocalTamoType.current.heading,
            maxLines = 1
        )
        Text(
            label,
            fontFamily = LocalTamoType.current.mono,
            fontSize = 11.sp,
            letterSpacing = 0.8.sp,
            color = labelColor,
            maxLines = 1
        )
    }
}

@Composable
private fun GpsStatusBadge(
    signal: GpsSignalState,
    accuracyMeters: Float?,
    paused: Boolean,
    onClick: () -> Unit = {}
) {
    val primaryRed = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val border = MaterialTheme.colorScheme.outlineVariant
    val cardGlass = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)

    val (label, active) = when {
        paused -> "PAUSED" to false
        signal == GpsSignalState.Locked -> (accuracyMeters?.let { "GPS · ${it.roundToInt()}M" } ?: "GPS LOCKED") to true
        signal == GpsSignalState.Weak -> "WEAK GPS" to false
        signal == GpsSignalState.Acquiring -> "SEARCHING" to true
        signal == GpsSignalState.PermissionDenied -> "NO PERM" to false
        signal == GpsSignalState.ServicesDisabled -> "GPS OFF" to false
        signal == GpsSignalState.HardwareUnavailable -> "NO GPS" to false
        else -> "READY" to false
    }
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(cardGlass)
            .border(1.dp, if (active) primaryRed.copy(alpha = 0.5f) else border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(if (active) primaryRed else muted))
        Text(
            label,
            fontFamily = LocalTamoType.current.mono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = ink
        )
    }
}

@Composable
private fun GpsGuidanceBanner(
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val primaryRed = MaterialTheme.colorScheme.primary
    val onPrimaryRed = MaterialTheme.colorScheme.onPrimary
    val ink = MaterialTheme.colorScheme.onSurface
    val cardGlass = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardGlass)
            .border(1.dp, primaryRed.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            message,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = ink,
            modifier = Modifier.weight(1f)
        )
        Box(
            Modifier
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(primaryRed)
                .clickable(onClick = onAction)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                actionLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = onPrimaryRed
            )
        }
    }
}

@Composable
fun FullScreenRouteMapScreen(s: PrototypeState, n: Navigator, historyOnly: Boolean = false) {
    val tracker = LocalLocationTracker.current
    val mapCache = LocalMapTileCache.current
    val cacheState = mapCache.state
    val cacheScope = rememberCoroutineScope()
    val rawRecorded = if (historyOnly) s.shareRoute else tracker.points.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
    val recorded = remember(rawRecorded, historyOnly, s.hideRouteEnds) {
        rawRecorded?.let { route ->
            if (historyOnly && s.hideRouteEnds) ShareRoute(route.privateSegments(true)) else route
        }
    }
    val distKm = if (!historyOnly && tracker.distanceKm > 0.01) tracker.distanceKm else routeDistanceKmTotal(rawRecorded)
    val imperial = s.units == "Imperial"
    val displayDist = if (imperial) distKm * 0.621371 else distKm
    val distUnit = if (imperial) "mi" else "km"
    var layer by remember { mutableStateOf(MapLayerStyle.Slate) }
    var follow by remember { mutableStateOf(true) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var mapOrientationDeg by remember { mutableFloatStateOf(0f) }
    var zoomDeltaTrigger by remember { mutableIntStateOf(0) }
    var zoomDeltaStep by remember { mutableDoubleStateOf(0.0) }

    val flatPoints = recorded?.segments?.flatten().orEmpty()
    var replayPlaying by remember { mutableStateOf(false) }
    var replayProgress by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(replayPlaying, flatPoints.size) {
        if (!replayPlaying || flatPoints.size < 2) return@LaunchedEffect
        if (replayProgress >= 0.99f) replayProgress = 0f
        while (replayPlaying && replayProgress < 1f) {
            replayProgress = (replayProgress + 0.018f).coerceAtMost(1f)
            delay(45L)
        }
        replayPlaying = false
    }
    val activeReplayPoint = remember(flatPoints, replayProgress, replayPlaying) {
        if (flatPoints.size < 2 || (!replayPlaying && replayProgress >= 0.999f)) null
        else flatPoints[(replayProgress * (flatPoints.size - 1)).roundToInt().coerceIn(0, flatPoints.lastIndex)]
    }

    val bg = MaterialTheme.colorScheme.background
    val cardGlass = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f)
    val border = MaterialTheme.colorScheme.outlineVariant
    val ink = MaterialTheme.colorScheme.onSurface
    val primaryRed = MaterialTheme.colorScheme.primary

    Box(Modifier.fillMaxSize().background(bg)) {
        LiveWorkoutMap(
            routePoints = flatPoints,
            currentLocation = if (historyOnly) flatPoints.lastOrNull() else (tracker.currentLocation ?: flatPoints.lastOrNull()),
            mapLayer = layer,
            followUser = follow || replayPlaying,
            recenterTrigger = recenterTrigger,
            onUserPan = { follow = false },
            allowOnlineTiles = s.onlineMapTiles,
            replayPoint = activeReplayPoint,
            mapOrientationDeg = mapOrientationDeg,
            zoomDeltaTrigger = zoomDeltaTrigger,
            zoomDeltaStep = zoomDeltaStep,
            modifier = Modifier.fillMaxSize()
        )

        Row(
            Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(cardGlass)
                    .border(1.dp, border, CircleShape)
                    .semantics {
                        contentDescription = "Go back"
                        role = Role.Button
                    }
                    .clickable { n.back() },
                contentAlignment = Alignment.Center
            ) {
                Glyph("back", color = ink, modifier = Modifier.size(18.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(cardGlass)
                        .border(1.dp, if (mapOrientationDeg == 0f) border else primaryRed, CircleShape)
                        .clickable { mapOrientationDeg = if (mapOrientationDeg == 0f) 45f else if (mapOrientationDeg == 45f) 90f else 0f },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (mapOrientationDeg == 0f) "N" else "${mapOrientationDeg.toInt()}°",
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (mapOrientationDeg == 0f) ink else primaryRed
                    )
                }

                Box(
                    Modifier
                        .heightIn(min = 44.dp)
                        .clip(CircleShape)
                        .background(cardGlass)
                        .border(1.dp, border, CircleShape)
                        .semantics {
                            contentDescription = "Switch map style, current ${layer.label}"
                            role = Role.Button
                        }
                        .clickable {
                            val entries = MapLayerStyle.entries
                            layer = entries[(entries.indexOf(layer) + 1) % entries.size]
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        layer.shortLabel,
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ink
                    )
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(cardGlass).border(1.dp, border, CircleShape)
                    .clickable { zoomDeltaStep = 1.0; zoomDeltaTrigger++ },
                contentAlignment = Alignment.Center
            ) { Text("+", fontFamily = LocalTamoType.current.mono, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ink) }
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(cardGlass).border(1.dp, border, CircleShape)
                    .clickable { zoomDeltaStep = -1.0; zoomDeltaTrigger++ },
                contentAlignment = Alignment.Center
            ) { Text("−", fontFamily = LocalTamoType.current.mono, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ink) }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(cardGlass)
                .border(1.dp, border, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Kicker(if (recorded != null) "GPS ROUTE PREVIEW" else "NO ROUTE RECORDED", red = true)
                if (flatPoints.size >= 2) {
                    Text(
                        if (replayPlaying) "REPLAYING ${(replayProgress * 100).toInt()}%" else "START · FINISH",
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 9.5.sp,
                        color = if (replayPlaying) primaryRed else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                if (recorded != null) "${recorded.pointCount} GPS points · ${shareDistance(displayDist)} $distUnit"
                else if (historyOnly) "No recorded GPS route for this session."
                else tracker.statusText,
                fontSize = 14.sp,
                color = ink
            )
            if (flatPoints.size >= 2) {
                Slider(
                    value = replayProgress,
                    onValueChange = {
                        replayPlaying = false
                        replayProgress = it.coerceIn(0f, 1f)
                    },
                    colors = SliderDefaults.colors(thumbColor = primaryRed, activeTrackColor = primaryRed)
                )
            }
            Text(
                "Map tiles © Esri, OpenStreetMap contributors",
                fontFamily = LocalTamoType.current.mono,
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (cacheState.supported) {
                val canClear = canSafelyClearMapCache(cacheState.isOnline, cacheState.cachedBytes, cacheState.isClearing)
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (cacheState.isOnline) "ONLINE · CACHED ${formatMapCacheSize(cacheState.cachedBytes)}"
                            else "OFFLINE · SAVED ${formatMapCacheSize(cacheState.cachedBytes)}",
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cacheState.isOnline) ink else primaryRed
                        )
                        Text(
                            if (!cacheState.isOnline && cacheState.cachedBytes > 0L) "Cache protected while offline"
                            else if (cacheState.tileCount > 0) "${cacheState.tileCount} tiles saved for offline use"
                            else "Browse online to cache tiles offline",
                            fontSize = 11.sp,
                            color = muted
                        )
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (s.onlineMapTiles) primaryRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(1.dp, if (s.onlineMapTiles) primaryRed.copy(alpha = 0.55f) else border, CircleShape)
                            .clickable { s.onlineMapTiles = !s.onlineMapTiles }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            if (s.onlineMapTiles) "ONLINE ON" else "ONLINE OFF",
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (s.onlineMapTiles) signalInk() else muted
                        )
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (canClear) ink else MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(1.dp, if (canClear) ink else border, CircleShape)
                            .clickable(enabled = canClear) {
                                n.confirm(
                                    "Clear map tile cache?",
                                    "Removes ${formatMapCacheSize(cacheState.cachedBytes)} of cached tiles and refreshes from the internet.",
                                    "Clear cache"
                                ) {
                                    cacheScope.launch {
                                        when (mapCache.clearCacheIfOnline()) {
                                            MapCacheClearResult.Cleared -> n.notify("Map cache cleared")
                                            MapCacheClearResult.OfflineProtected -> n.notify("Offline: cached maps kept safe")
                                            MapCacheClearResult.NothingToClear -> n.notify("Cache already empty")
                                            else -> n.notify("Could not clear map cache")
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            if (cacheState.isClearing) "CLEARING..." else if (canClear) "CLEAR CACHE" else "PROTECTED",
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canClear) bg else muted
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (flatPoints.size >= 2) {
                    Secondary(if (replayPlaying) "Pause" else "Replay", Modifier.weight(1f)) {
                        replayPlaying = !replayPlaying
                    }
                }
                Secondary("Recenter", Modifier.weight(1f)) {
                    follow = true
                    mapOrientationDeg = 0f
                    recenterTrigger++
                }
                Primary("Done", Modifier.weight(1f), signal = true) {
                    n.back()
                }
            }
        }
    }
}
