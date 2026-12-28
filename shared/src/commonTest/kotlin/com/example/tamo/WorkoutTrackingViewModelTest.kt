package com.example.tamo

import com.example.tamo.ui.CoachChatMessage
import com.example.tamo.ui.GpsSignalState
import com.example.tamo.ui.LocationTracker
import com.example.tamo.ui.MapLayerStyle
import com.example.tamo.ui.PersonalCoachEngine
import com.example.tamo.ui.PrototypeState
import com.example.tamo.ui.Route
import com.example.tamo.ui.ShareRoutePoint
import com.example.tamo.ui.TrackingSessionStatus
import com.example.tamo.ui.TrainingMode
import com.example.tamo.ui.WorkoutTrackingViewModel
import com.example.tamo.ui.exportActivitiesCsv
import com.example.tamo.ui.exportActivitiesGpx
import com.example.tamo.ui.restoreText
import com.example.tamo.ui.savedText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class FakeLocationTracker(
    override var supported: Boolean = true,
    override var permissionGranted: Boolean = true,
    override var active: Boolean = false,
    override var autoPaused: Boolean = false,
    override var distanceKm: Double = 0.0,
    override var speedKmh: Double = 0.0,
    override var points: List<ShareRoutePoint> = emptyList(),
    override var statusText: String = "GPS ready",
    override var accuracyMeters: Float? = null,
    override var currentLocation: ShareRoutePoint? = null,
    override var servicesEnabled: Boolean = true,
    override var isOnline: Boolean = true
) : LocationTracker {
    override fun requestPermissionAndStart() { active = true }
    override fun start() { active = true }
    override fun stop() { active = false }
    override fun reset() {
        active = false
        distanceKm = 0.0
        speedKmh = 0.0
        points = emptyList()
        currentLocation = null
    }
}

class WorkoutTrackingViewModelTest {

    @Test
    fun pauseAndResumePreserveElapsedTimeAndDistance() {
        var nowMs = 1_000L
        val vm = WorkoutTrackingViewModel(now = { nowMs })
        val tracker = FakeLocationTracker(
            active = true,
            distanceKm = 1.25,
            speedKmh = 10.0,
            accuracyMeters = 8f,
            currentLocation = ShareRoutePoint(14.5995, 120.9842),
            points = listOf(ShareRoutePoint(14.5990, 120.9840), ShareRoutePoint(14.5995, 120.9842))
        )

        vm.startSession("Running")
        nowMs += 30_000L
        vm.tick()
        vm.onTrackerSnapshot(tracker)

        assertEquals(30, vm.uiState.value.elapsedSeconds)
        assertEquals(1.25, vm.uiState.value.distanceKm)
        assertEquals(GpsSignalState.Locked, vm.uiState.value.gpsSignal)

        // Pause for 60 seconds; elapsed time and distance must not advance
        vm.pauseSession()
        nowMs += 60_000L
        vm.tick()
        tracker.distanceKm = 2.0 // simulated stray update while paused
        vm.onTrackerSnapshot(tracker)

        assertEquals(TrackingSessionStatus.Paused, vm.uiState.value.status)
        assertEquals(30, vm.uiState.value.elapsedSeconds)
        assertEquals(1.25, vm.uiState.value.distanceKm)

        // Resume and advance another 15 seconds
        vm.resumeSession()
        nowMs += 15_000L
        vm.tick()
        assertEquals(TrackingSessionStatus.Active, vm.uiState.value.status)
        assertEquals(45, vm.uiState.value.elapsedSeconds)
    }

    @Test
    fun stationaryAndZeroMovementHandledGracefully() {
        val vm = WorkoutTrackingViewModel(now = { 0L })
        val tracker = FakeLocationTracker(
            active = true,
            distanceKm = 0.0,
            speedKmh = 0.2,
            accuracyMeters = 10f,
            currentLocation = ShareRoutePoint(14.5995, 120.9842)
        )

        vm.startSession("Running")
        vm.onTrackerSnapshot(tracker)

        assertTrue(vm.uiState.value.stationary)
        assertEquals("--:--", vm.uiState.value.currentPaceText)
        assertEquals("--:--", vm.uiState.value.avgPaceText)
        assertEquals(0.0, vm.uiState.value.avgSpeedKmh)
    }

    @Test
    fun permissionDeniedAndOfflineTilesReportedCleanly() {
        val vm = WorkoutTrackingViewModel(now = { 0L })
        val tracker = FakeLocationTracker(
            supported = true,
            permissionGranted = false,
            isOnline = false
        )

        vm.onTrackerSnapshot(tracker)
        assertEquals(GpsSignalState.PermissionDenied, vm.uiState.value.gpsSignal)
        assertTrue(vm.uiState.value.tilesOfflineOrSlow)
    }

    @Test
    fun mapLayerCyclesAndRecenterReenablesFollow() {
        val vm = WorkoutTrackingViewModel(now = { 0L })
        assertEquals(MapLayerStyle.Slate, vm.uiState.value.mapLayer)

        vm.toggleMapLayer()
        assertEquals(MapLayerStyle.Classic, vm.uiState.value.mapLayer)
        vm.toggleMapLayer()
        assertEquals(MapLayerStyle.Topo, vm.uiState.value.mapLayer)
        vm.toggleMapLayer()
        assertEquals(MapLayerStyle.Slate, vm.uiState.value.mapLayer)

        vm.setFollowUser(false)
        assertFalse(vm.uiState.value.followUser)

        vm.requestRecenter()
        assertTrue(vm.uiState.value.followUser)
        assertEquals(1, vm.uiState.value.recenterTrigger)
    }

    @Test
    fun savedActivityPersistsGpsRouteAndExportsCsvGpx() {
        val route = listOf(
            ShareRoutePoint(14.5995, 120.9842),
            ShareRoutePoint(14.6002, 120.9850)
        )
        val original = PrototypeState(demo = false)
        assertTrue(
            original.saveActivity(
                type = "Running",
                duration = 320,
                metricText = "0.85",
                notes = "Morning run",
                fromTimer = false,
                entryId = "run-1",
                routePoints = route
            )
        )

        val serialized = original.savedText()
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(serialized))
        assertEquals(1, restored.savedActivities.size)
        assertEquals(route, restored.savedActivities.first().routePoints)

        val csv = restored.exportActivitiesCsv()
        assertTrue(csv.contains("Running"))
        assertTrue(csv.contains(",2,"))

        val gpx = restored.exportActivitiesGpx()
        assertTrue(gpx.contains("<gpx"))
        assertTrue(gpx.contains("lat=\"14.5995\" lon=\"120.9842\""))
    }

    @Test
    fun coachMessagesPersistAcrossSaveAndRestore() {
        val original = PrototypeState(demo = false)
        original.coachMessages += CoachChatMessage(
            id = "u-1",
            fromUser = true,
            text = "What should I do today?"
        )
        original.coachMessages += CoachChatMessage(
            id = "c-1",
            fromUser = false,
            text = "Try Push Day.",
            tag = "OFFLINE COACH",
            actionLabel = "Start Push Day",
            actionRoute = Route.WorkoutPrep,
            actionArg = "Push Day"
        )

        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(original.savedText()))
        assertEquals(2, restored.coachMessages.size)
        assertEquals("What should I do today?", restored.coachMessages[0].text)
        assertEquals(Route.WorkoutPrep, restored.coachMessages[1].actionRoute)
    }

    @Test
    fun coachCreatesWorkoutPlansWeekUpdatesProfileAndAnswersAppQuestions() {
        val state = PrototypeState(demo = false)

        // 1. Conversational profile update
        val profileReply = PersonalCoachEngine.converse(state, "I'm 27, weight is 74 kg, have dumbbells")
        assertEquals("27", state.age)
        assertEquals("74", state.weight)
        assertEquals(TrainingMode.Home, state.trainingMode)
        assertEquals("Dumbbells", state.homeGear)
        assertEquals("PROFILE UPDATED", profileReply.tag)

        // 2. Create custom workout routine
        val workoutReply = PersonalCoachEngine.converse(state, "Create a 25 min dumbbell leg workout")
        assertEquals("ROUTINE CREATED", workoutReply.tag)
        assertEquals(Route.WorkoutPrep, workoutReply.actionRoute)
        assertTrue(state.routines.any { it.name == "Coach Lower Body" })

        // 3. Plan the week
        val planReply = PersonalCoachEngine.converse(state, "Plan my week")
        assertEquals("WEEKLY PLAN", planReply.tag)
        assertEquals(Route.Planner, planReply.actionRoute)
        assertEquals(7, state.plans.size)

        // 4. App questions
        val gpsReply = PersonalCoachEngine.converse(state, "How does GPS tracking work?")
        assertEquals(Route.Move, gpsReply.actionRoute)
        val backupReply = PersonalCoachEngine.converse(state, "How do I backup my data?")
        assertEquals(Route.Data, backupReply.actionRoute)
    }

    @Test
    fun newActivitySessionNeverRetainsOldTrailFromPreviousActivity() {
        val vm = WorkoutTrackingViewModel(now = { 0L })
        val oldPoints = listOf(
            ShareRoutePoint(14.1120, 122.9550),
            ShareRoutePoint(14.1130, 122.9560)
        )
        val tracker = FakeLocationTracker(
            active = true,
            distanceKm = 0.85,
            speedKmh = 6.0,
            accuracyMeters = 5f,
            currentLocation = oldPoints.last(),
            points = oldPoints
        )

        val state = PrototypeState(demo = false)
        state.startActivity("Walking")
        vm.syncSessionToken(state.activitySessionToken, "Walking")
        vm.onTrackerSnapshot(tracker)
        assertEquals(oldPoints, vm.uiState.value.routePoints)
        assertEquals(0.85, vm.uiState.value.distanceKm)

        // Finish and start a brand-new activity with empty tracker points
        state.saveActivity(duration = 120, fromTimer = true, routePoints = oldPoints)
        tracker.reset()
        state.startActivity("Running")
        vm.syncSessionToken(state.activitySessionToken, "Running")
        vm.onTrackerSnapshot(tracker)

        assertTrue(vm.uiState.value.routePoints.isEmpty(), "New activity must never show previous activity's trail")
        assertEquals(0.0, vm.uiState.value.distanceKm)
    }
}
