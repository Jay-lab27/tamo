package com.example.tamo.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

enum class MapLayerStyle(val label: String, val shortLabel: String) {
    Slate("Mono Dark", "DARK"),
    Classic("Mono Light", "LIGHT"),
    Topo("Terrain", "TOPO")
}

enum class GpsSignalState {
    Ready,
    Acquiring,
    Locked,
    Weak,
    Lost,
    PermissionDenied,
    HardwareUnavailable,
    ServicesDisabled
}

enum class TrackingSessionStatus {
    Idle,
    Countdown,
    Active,
    Paused,
    AutoPaused,
    Finished
}

@Immutable
data class WorkoutHubRoutine(
    val id: String,
    val title: String,
    val subtitle: String,
    val activityType: String,
    val durationLabel: String,
    val level: String,
    val isOutdoorGps: Boolean
)

val CuratedWorkoutRoutines = listOf(
    WorkoutHubRoutine(
        id = "tempo-5k",
        title = "5K Tempo Builder",
        subtitle = "Steady aerobic pace with a crisp final kilometer kick.",
        activityType = "Running",
        durationLabel = "30 min",
        level = "Intermediate",
        isOutdoorGps = true
    ),
    WorkoutHubRoutine(
        id = "endurance-ride",
        title = "Coastal Cadence Ride",
        subtitle = "Sustained Zone 2 cycling for aerobic base and leg endurance.",
        activityType = "Cycling",
        durationLabel = "45 min",
        level = "Beginner",
        isOutdoorGps = true
    ),
    WorkoutHubRoutine(
        id = "brisk-reset-walk",
        title = "Brisk Recovery Walk",
        subtitle = "Low-impact outdoor movement to clear fatigue and log steps.",
        activityType = "Walking",
        durationLabel = "25 min",
        level = "Beginner",
        isOutdoorGps = true
    ),
    WorkoutHubRoutine(
        id = "hiit-conditioning",
        title = "Metabolic HIIT Circuit",
        subtitle = "Timed high-output intervals with controlled recovery windows.",
        activityType = "HIIT",
        durationLabel = "20 min",
        level = "Intermediate",
        isOutdoorGps = false
    )
)

@Immutable
data class WorkoutTrackingUiState(
    val activityType: String = "Running",
    val status: TrackingSessionStatus = TrackingSessionStatus.Idle,
    val countdownSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val distanceKm: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val currentPaceText: String = "--:--",
    val avgPaceText: String = "--:--",
    val gpsSignal: GpsSignalState = GpsSignalState.Ready,
    val accuracyMeters: Float? = null,
    val routePoints: List<ShareRoutePoint> = emptyList(),
    val currentLocation: ShareRoutePoint? = null,
    val mapLayer: MapLayerStyle = MapLayerStyle.Slate,
    val followUser: Boolean = true,
    val telemetryExpanded: Boolean = false,
    val tilesOfflineOrSlow: Boolean = false,
    val recenterTrigger: Int = 0,
    val stationary: Boolean = false
)

/**
 * State holder for live GPS workout tracking, stopwatch timing, and map UI state.
 * Survives configuration changes such as screen rotations.
 */
class WorkoutTrackingViewModel(
    private val now: () -> Long = { monotonicMillis() }
) : ViewModel() {

    private val clock = SessionClock(now)
    private var activeSessionToken: Int = -1
    private val _uiState = MutableStateFlow(WorkoutTrackingUiState())
    val uiState: StateFlow<WorkoutTrackingUiState> = _uiState.asStateFlow()

    fun syncSessionToken(token: Int, activityType: String, countdownSeconds: Int = 0) {
        if (activeSessionToken != token) {
            activeSessionToken = token
            startSession(activityType, countdownSeconds)
        }
    }

    fun startSession(activityType: String, countdownSeconds: Int = 0) {
        val clampedCountdown = countdownSeconds.coerceAtLeast(0)
        clock.start(clampedCountdown)
        val initialStatus = if (clampedCountdown > 0) TrackingSessionStatus.Countdown else TrackingSessionStatus.Active
        _uiState.update {
            it.copy(
                activityType = activityType,
                status = initialStatus,
                countdownSeconds = clampedCountdown,
                elapsedSeconds = 0,
                distanceKm = 0.0,
                currentSpeedKmh = 0.0,
                avgSpeedKmh = 0.0,
                currentPaceText = "--:--",
                avgPaceText = "--:--",
                routePoints = emptyList(),
                currentLocation = null,
                followUser = true,
                stationary = false
            )
        }
    }

    fun syncFromPrototypeState(
        activityType: String,
        elapsedSeconds: Int,
        paused: Boolean,
        countdownSeconds: Int
    ) {
        _uiState.update { state ->
            val nextStatus = when {
                countdownSeconds > 0 -> TrackingSessionStatus.Countdown
                paused -> TrackingSessionStatus.Paused
                state.status == TrackingSessionStatus.AutoPaused -> TrackingSessionStatus.AutoPaused
                else -> TrackingSessionStatus.Active
            }
            val avgSpeed = computeAvgSpeedKmh(state.distanceKm, elapsedSeconds)
            val paceMetres = activityDefinition(activityType).paceDistanceMetres
            state.copy(
                activityType = activityType,
                status = nextStatus,
                countdownSeconds = countdownSeconds,
                elapsedSeconds = elapsedSeconds,
                avgSpeedKmh = avgSpeed,
                avgPaceText = formatPace(state.distanceKm, elapsedSeconds, paceMetres)
            )
        }
    }

    fun tick() {
        val current = _uiState.value
        if (current.status != TrackingSessionStatus.Countdown &&
            current.status != TrackingSessionStatus.Active
        ) return

        val countdown = clock.countdown
        val elapsed = clock.seconds
        val nextStatus = if (countdown > 0) TrackingSessionStatus.Countdown else TrackingSessionStatus.Active
        val paceMetres = activityDefinition(current.activityType).paceDistanceMetres
        _uiState.update {
            it.copy(
                status = nextStatus,
                countdownSeconds = countdown,
                elapsedSeconds = elapsed,
                avgSpeedKmh = computeAvgSpeedKmh(it.distanceKm, elapsed),
                avgPaceText = formatPace(it.distanceKm, elapsed, paceMetres)
            )
        }
    }

    fun pauseSession(autoPaused: Boolean = false) {
        clock.pause()
        _uiState.update {
            it.copy(
                status = if (autoPaused) TrackingSessionStatus.AutoPaused else TrackingSessionStatus.Paused,
                currentSpeedKmh = 0.0,
                currentPaceText = "--:--"
            )
        }
    }

    fun resumeSession() {
        clock.resume()
        _uiState.update {
            it.copy(
                status = if (clock.countdown > 0) TrackingSessionStatus.Countdown else TrackingSessionStatus.Active
            )
        }
    }

    fun finishSession() {
        clock.pause()
        _uiState.update {
            it.copy(
                status = TrackingSessionStatus.Finished,
                currentSpeedKmh = 0.0,
                currentPaceText = "--:--"
            )
        }
    }

    fun resetSession() {
        clock.start(0)
        clock.pause()
        _uiState.value = WorkoutTrackingUiState()
    }

    fun onTrackerSnapshot(tracker: LocationTracker) {
        _uiState.update { state ->
            val signal = when {
                !tracker.supported -> GpsSignalState.HardwareUnavailable
                !tracker.permissionGranted -> GpsSignalState.PermissionDenied
                !tracker.servicesEnabled -> GpsSignalState.ServicesDisabled
                !tracker.active -> GpsSignalState.Ready
                tracker.currentLocation == null -> GpsSignalState.Acquiring
                (tracker.accuracyMeters ?: 0f) > 25f -> GpsSignalState.Weak
                else -> GpsSignalState.Locked
            }
            val isPaused = state.status == TrackingSessionStatus.Paused || state.status == TrackingSessionStatus.Finished
            val distance = if (isPaused) state.distanceKm else tracker.distanceKm
            val speed = if (isPaused) 0.0 else tracker.speedKmh
            val stationary = tracker.active && speed < 0.8
            val paceMetres = activityDefinition(state.activityType).paceDistanceMetres
            val currentPace = if (stationary || speed < 0.5) "--:--" else formatSpeedPace(speed, paceMetres)
            val avgSpeed = computeAvgSpeedKmh(distance, state.elapsedSeconds)
            val avgPace = formatPace(distance, state.elapsedSeconds, paceMetres)

            state.copy(
                gpsSignal = signal,
                accuracyMeters = tracker.accuracyMeters,
                routePoints = tracker.points,
                currentLocation = tracker.currentLocation ?: state.currentLocation,
                distanceKm = distance,
                currentSpeedKmh = speed,
                avgSpeedKmh = avgSpeed,
                currentPaceText = currentPace,
                avgPaceText = avgPace,
                stationary = stationary,
                tilesOfflineOrSlow = !tracker.isOnline
            )
        }
    }

    fun toggleMapLayer() {
        _uiState.update { state ->
            val entries = MapLayerStyle.entries
            val next = entries[(entries.indexOf(state.mapLayer) + 1) % entries.size]
            state.copy(mapLayer = next)
        }
    }

    fun setMapLayer(style: MapLayerStyle) {
        _uiState.update { it.copy(mapLayer = style) }
    }

    fun setFollowUser(follow: Boolean) {
        _uiState.update { it.copy(followUser = follow) }
    }

    fun requestRecenter() {
        _uiState.update { it.copy(followUser = true, recenterTrigger = it.recenterTrigger + 1) }
    }

    fun toggleTelemetryExpanded() {
        _uiState.update { it.copy(telemetryExpanded = !it.telemetryExpanded) }
    }

    fun setTilesOfflineOrSlow(offline: Boolean) {
        _uiState.update { it.copy(tilesOfflineOrSlow = offline) }
    }

    companion object {
        fun computeAvgSpeedKmh(distanceKm: Double, elapsedSeconds: Int): Double {
            if (distanceKm <= 0.005 || elapsedSeconds <= 0) return 0.0
            return (distanceKm * 3600.0) / elapsedSeconds
        }

        fun formatPace(distanceKm: Double, elapsedSeconds: Int, paceUnitMetres: Int = 1000): String {
            if (distanceKm < 0.02 || elapsedSeconds <= 0) return "--:--"
            val secPerUnit = ((elapsedSeconds / (distanceKm * 1000.0)) * paceUnitMetres).roundToInt()
            if (secPerUnit <= 0 || secPerUnit > 3599) return "--:--"
            return clock(secPerUnit)
        }

        fun formatSpeedPace(speedKmh: Double, paceUnitMetres: Int = 1000): String {
            if (!speedKmh.isFinite() || speedKmh < 0.5) return "--:--"
            val metersPerSec = speedKmh / 3.6
            val secPerUnit = (paceUnitMetres / metersPerSec).roundToInt()
            if (secPerUnit <= 0 || secPerUnit > 3599) return "--:--"
            return clock(secPerUnit)
        }
    }
}
