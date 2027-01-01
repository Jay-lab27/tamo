package com.example.tamo

import com.example.tamo.ui.*
import kotlin.math.roundToInt
import kotlin.test.*

class FitnessUpgradeEngineTest {
    private val dayMs = 86_400_000L

    private fun midday(day: String): Long = localTimestamp(day, "12:00")!!

    private fun makeMountainRoutePoints(
        baseLat: Double = 14.55,
        baseLon: Double = 121.02,
        elevationsM: List<Double>,
        stepMeters: Double = 450.0,
        dtMsPerStep: Long = 180_000L
    ): List<ShareRoutePoint> {
        val dLatPerM = 1.0 / 111_320.0
        return elevationsM.mapIndexed { idx, ele ->
            ShareRoutePoint(
                lat = baseLat + idx * stepMeters * dLatPerM,
                lon = baseLon,
                eleM = ele,
                timeMs = idx * dtMsPerStep
            )
        }
    }

    @Test
    fun elevationFilterRejectsGpsSpikesAndStandingJitterWithoutFakeGain() {
        // Stationary jitter +/- 0.7 m must contribute 0 gain
        val jitterPts = makeMountainRoutePoints(
            elevationsM = listOf(100.0, 100.6, 99.9, 100.7, 100.1, 100.5),
            stepMeters = 4.0,
            dtMsPerStep = 5_000L
        )
        val flatRes = filterElevationTrack(jitterPts, durationSec = 30, sourceHint = AltitudeSource.GpsFiltered)!!
        assertEquals(0.0, flatRes.cumulativeGainM, 0.1)
        assertEquals(0.0, flatRes.cumulativeLossM, 0.1)

        // Single huge spike (+180m in 5 seconds) followed by return to 110m must be filtered out
        val spikePts = listOf(
            ShareRoutePoint(14.5500, 121.0200, eleM = 100.0, timeMs = 0L),
            ShareRoutePoint(14.5505, 121.0200, eleM = 104.0, timeMs = 5_000L),
            ShareRoutePoint(14.5510, 121.0200, eleM = 285.0, timeMs = 10_000L), // Spike outlier
            ShareRoutePoint(14.5515, 121.0200, eleM = 108.0, timeMs = 15_000L),
            ShareRoutePoint(14.5545, 121.0200, eleM = 140.0, timeMs = 75_000L)
        )
        val filtered = filterElevationTrack(spikePts, durationSec = 75, sourceHint = AltitudeSource.GpsFiltered)!!
        assertTrue(filtered.maxAltitudeM < 180.0, "Spike should not become peak altitude (${filtered.maxAltitudeM})")
        assertTrue(filtered.cumulativeGainM in 30.0..60.0, "Cumulative gain should ignore 180m spike (got ${filtered.cumulativeGainM})")

        // Track without eleM returns null (honest unavailability)
        val noElePts = listOf(ShareRoutePoint(14.55, 121.02), ShareRoutePoint(14.56, 121.03))
        assertNull(filterElevationTrack(noElePts))
    }

    @Test
    fun hikingAnalyticsAchievementsAndPersistenceWorkEndToEnd() {
        var now = midday("2026-12-01")
        val s = PrototypeState(demo = false, wallNow = { now }).apply { guidedView = false }

        // Mountain hike ~5.4 km with +620 m climb -> ~120->740 m -> descent to 540 m
        val climbPts = makeMountainRoutePoints(
            elevationsM = listOf(120.0, 220.0, 340.0, 460.0, 580.0, 740.0, 680.0, 610.0, 540.0, 540.0, 540.0, 540.0, 540.0),
            stepMeters = 460.0,
            dtMsPerStep = 300_000L
        )
        assertTrue(
            s.saveActivity(
                type = "Hiking",
                duration = 3600,
                metricText = shareDistance(routeDistanceKm(climbPts)),
                notes = "Mt. Daraitan ridge",
                timestamp = now,
                fromTimer = false,
                routePoints = climbPts,
                hikeMeta = HikeTelemetryMeta(
                    elevationGainM = 620.0,
                    elevationLossM = 200.0,
                    minAltitudeM = 120.0,
                    maxAltitudeM = 740.0,
                    avgGradientPct = 11.2,
                    maxGradientPct = 19.5,
                    verticalAscentMph = 620.0,
                    altitudeSource = AltitudeSource.BarometerFused,
                    elevationQuality = ElevationQuality.High
                )
            )
        )

        val savedHike = s.savedActivities.single()
        val hikeStats = s.computeHikeAnalytics(savedHike)
        assertTrue(hikeStats.hasElevationData)
        assertEquals(AltitudeSource.BarometerFused, hikeStats.altitudeSource)
        assertTrue(hikeStats.distanceKm >= 5.0)
        assertTrue(hikeStats.elevationGainM > 500.0)
        assertTrue(hikeStats.elevationLossM > 150.0)
        assertTrue(hikeStats.profilePoints.any { it.direction == SlopeDirection.Uphill })
        assertTrue(hikeStats.profilePoints.any { it.direction == SlopeDirection.Downhill })

        // Verify Hiking achievements unlocked naturally
        assertTrue("hiking_first" in s.unlockedAchievements)
        assertTrue("hiking_ele_100" in s.unlockedAchievements)
        assertTrue("hiking_ele_500" in s.unlockedAchievements)
        assertTrue("hiking_5k" in s.unlockedAchievements)
        assertFalse("hiking_10k" in s.unlockedAchievements)

        // Second hike for comparison & 1,000 m milestone
        now += 2 * dayMs
        val bigHikePts = makeMountainRoutePoints(
            elevationsM = List(24) { idx -> 450.0 + idx * 32.0 }, // 450m -> 1,186m, > 10km
            stepMeters = 480.0
        )
        assertTrue(
            s.saveActivity(
                type = "Hiking",
                duration = 5400,
                metricText = shareDistance(routeDistanceKm(bigHikePts)),
                notes = "Summit traverse",
                timestamp = now,
                fromTimer = false,
                routePoints = bigHikePts
            )
        )
        assertTrue("hiking_ele_1000" in s.unlockedAchievements)
        assertTrue("hiking_10k" in s.unlockedAchievements)

        val cmp = s.compareLastTwoHikes()!!
        assertTrue(cmp.distanceDeltaKm > 4.0)
        assertEquals(1800, cmp.durationDeltaSec)

        // Persistence round-trip preserves hikeMeta & achievements without duplicate awards
        val xpBefore = s.xp
        val levelBefore = s.level
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals(s.activityHikeMeta[savedHike.id]?.altitudeSource, restored.activityHikeMeta[savedHike.id]?.altitudeSource)
        assertEquals(s.activityHikeMeta[savedHike.id]?.elevationGainM ?: 0.0, restored.activityHikeMeta[savedHike.id]?.elevationGainM ?: 0.0, 0.01)
        assertEquals(xpBefore, restored.xp)
        assertEquals(levelBefore, restored.level)
    }

    @Test
    fun workoutJournalClassificationPhotosPrSeparationAndPersistenceWorkCleanly() {
        var now = midday("2026-12-01")
        val s = PrototypeState(demo = false, wallNow = { now }).apply { guidedView = false }

        // Session 1: Bench 60 kg x 5 (Estimated 1RM ~70 kg, NOT tested 1RM)
        s.startWorkout(routine("Push Day"))
        s.changeSet("Barbell bench press", 0) { it.copy(kg = "60", reps = "5", done = true) }
        s.changeSet("Triceps pushdown", 0) { it.copy(kg = "20", reps = "12", done = true) }
        s.pendingWorkoutPhotoLabels.add("Workout · Dec 01")
        assertTrue(s.saveWorkout())

        val w1 = s.savedWorkouts.single()
        assertEquals(listOf("Workout · Dec 01"), s.workoutPhotoMap[w1.id])
        val j1 = s.computeWorkoutJournalSummary(w1)
        assertEquals(WorkoutSplitKind.PushDay, j1.split)
        assertTrue(FlexMuscleRegion.Chest in j1.primaryRegions)
        assertTrue(FlexMuscleRegion.Shoulders in j1.secondaryRegions || FlexMuscleRegion.Shoulders in j1.primaryRegions)

        val bench = s.exercises.first { it.name == "Barbell bench press" }
        val prBeforeSingle = s.computeExercisePrBreakdown(bench)
        assertNull(prBeforeSingle.testedOneRepMaxKg, "5-rep set must never populate Tested 1RM")
        assertNotNull(prBeforeSingle.estimatedOneRepMaxKg)
        assertEquals(70.0, prBeforeSingle.estimatedOneRepMaxKg, 0.2)

        // Session 2: Push Day progression + actual 1-rep tested lift (75 kg x 1) + triceps overload
        now += 3 * dayMs
        s.startWorkout(routine("Push Day"))
        s.changeSet("Barbell bench press", 0) { it.copy(kg = "75", reps = "1", done = true) }
        s.changeSet("Barbell bench press", 1) { it.copy(kg = "65", reps = "5", done = true) }
        s.changeSet("Triceps pushdown", 0) { it.copy(kg = "25", reps = "12", done = true) }
        assertTrue(s.saveWorkout())

        val w2 = s.savedWorkouts.first()
        val j2 = s.computeWorkoutJournalSummary(w2)
        assertTrue(j2.prsCount >= 1)
        assertNotNull(j2.comparison)
        assertEquals(w1.id, j2.comparison.previousWorkoutId)
        assertTrue(j2.comparison.volumeDeltaKg > 0.0)

        val prAfterSingle = s.computeExercisePrBreakdown(bench)
        assertEquals(75.0, prAfterSingle.testedOneRepMaxKg ?: -1.0, 0.01)

        // Backup & restore retains workout photo links cleanly
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals(listOf("Workout · Dec 01"), restored.workoutPhotoMap[w1.id])
    }

    @Test
    fun rankEngineIsDeterministicPreventsFarmingAndFairAcrossBodyWeights() {
        var now = midday("2026-12-01")
        val sLight = PrototypeState(demo = false, wallNow = { now }).apply {
            guidedView = false
            weight = "55"
            units = "Metric"
        }
        // Empty app start -> Bronze III, 0 pts
        val emptyRank = sLight.computeTamoRank(nowMs = now)
        assertEquals(TamoRankTier.Bronze, emptyRank.tier)
        assertEquals(0, emptyRank.totalScore)

        // Attempt spam: 8 identical sessions on same day with 1 tiny duration (< 120s)
        repeat(8) { idx ->
            sLight.savedWorkouts.add(
                SavedWorkout(
                    title = "Spam $idx",
                    duration = 45, // below 120s & < 2 valid sets
                    notes = "",
                    sets = mapOf("Push-up" to listOf(SetRow("0", "5", done = true))),
                    id = "spam-$idx",
                    timestamp = now + idx * 1000L,
                    volumeKg = 0.0
                )
            )
        }
        val afterSpam = sLight.computeTamoRank(nowMs = now)
        assertEquals(0, afterSpam.qualifiedWorkouts, "Invalid short single-set spam must not qualify for rank")

        // Real workouts spread over different days
        repeat(10) { d ->
            val ts = now + d * 2L * dayMs
            val wRows = listOf(
                SetRow("55", "8", done = true),
                SetRow("60", "6", done = true),
                SetRow("60", "6", done = true)
            )
            sLight.savedWorkouts.add(
                SavedWorkout(
                    title = if (d % 2 == 0) "Leg Day" else "Pull Day",
                    duration = 2400,
                    notes = "",
                    sets = mapOf("Barbell squat" to wRows),
                    id = "real-$d",
                    timestamp = ts,
                    volumeKg = 1000.0 + d * 40.0
                )
            )
        }
        sLight.evaluateAchievements(now = now + 20 * dayMs, silent = true)
        val lightRank = sLight.computeTamoRank(nowMs = now + 20 * dayMs)
        assertTrue(lightRank.totalScore > 150)
        assertTrue(lightRank.tier >= TamoRankTier.Silver)

        // Simulator projects higher without mutating state
        val projected = sLight.computeTamoRank(
            sim = RankSimulatorInput(weeklySessionsTarget = 5, extraWeeksConsistent = 8, extraPrsCount = 6, extraHikeElevationM = 1200, extraCardioKm = 40),
            nowMs = now + 20 * dayMs
        )
        assertTrue(projected.totalScore > lightRank.totalScore)
        assertEquals(lightRank.totalScore, sLight.computeTamoRank(nowMs = now + 20 * dayMs).totalScore)
    }

    @Test
    fun coachAndShareCardsUseRealStoredWorkoutMuscleRankAndHikeData() {
        val now = midday("2026-12-10")
        val s = PrototypeState(demo = false, wallNow = { now }).apply { guidedView = false }

        // Only train Leg Day (neglecting Chest/Back/Shoulders/Arms) + log one hike
        s.startWorkout(routine("Leg Day"))
        s.changeSet("Barbell squat", 0) { it.copy(kg = "90", reps = "5", done = true) }
        s.changeSet("Romanian deadlift", 0) { it.copy(kg = "80", reps = "8", done = true) }
        assertTrue(s.saveWorkout())

        val pts = makeMountainRoutePoints(elevationsM = listOf(200.0, 350.0, 520.0, 480.0))
        assertTrue(
            s.saveActivity(
                type = "Hiking",
                duration = 2700,
                metricText = "2.5",
                notes = "Ridge loop",
                timestamp = now - dayMs,
                fromTimer = false,
                routePoints = pts,
                hikeMeta = HikeTelemetryMeta(elevationGainM = 320.0, maxAltitudeM = 520.0, altitudeSource = AltitudeSource.GpsFiltered, elevationQuality = ElevationQuality.Fair)
            )
        )

        val neglectReply = PersonalCoachEngine.converse(s, "Which muscles did I neglect this week?")
        assertEquals("MUSCLE BALANCE", neglectReply.tag)
        assertTrue("Chest" in neglectReply.text && "Arms" in neglectReply.text)

        val bestLegReply = PersonalCoachEngine.converse(s, "Show my best leg workout")
        assertEquals("JOURNAL · BEST", bestLegReply.tag)
        assertEquals(Route.HistoryDetail, bestLegReply.actionRoute)

        val eleReply = PersonalCoachEngine.converse(s, "How much elevation did I climb this month?")
        assertEquals("HIKING · ELEVATION", eleReply.tag)
        assertTrue("320 m" in eleReply.text)

        val rankReply = PersonalCoachEngine.converse(s, "What is my fitness rank?")
        assertEquals("RANK & CONSISTENCY", rankReply.tag)
        assertTrue(
            listOf("Bronze", "Silver", "Gold", "Platinum", "Diamond", "Elite", "Champion")
                .any { rankReply.text.contains(it, ignoreCase = true) }
        )

        // Share card outputs real Rank, Body Map & Hiking metrics
        s.shareSource = "Rank"
        val rankCard = s.shareContent()
        assertTrue(rankCard.hasData)
        assertTrue(rankCard.metrics.any { it.label == "Score" })

        s.shareSource = "Body Map"
        val bodyCard = s.shareContent()
        assertTrue(bodyCard.hasData)
        assertTrue(bodyCard.title.contains("BODY MAP"))

        s.shareSource = "Outdoor activity"
        s.shareSessionId = s.savedActivities.first().id
        val hikeCard = s.shareContent()
        assertTrue(hikeCard.metrics.any { it.label == "Elev Gain" && it.value == "+320" })
    }

    @Test
    fun exerciseAndRoutineAnatomyZoneMappingSeparatesHeadsCleanly() {
        val bench = exerciseAnatomyMapping("Barbell bench press", "Chest")
        assertEquals(setOf(AnatomicalZone.Chest), bench.primaryZones)
        assertTrue(AnatomicalZone.FrontSideDelts in bench.secondaryZones)
        assertTrue(AnatomicalZone.Triceps in bench.secondaryZones)
        assertFalse(AnatomicalZone.Biceps in bench.primaryZones || AnatomicalZone.Biceps in bench.secondaryZones)

        val pushdown = exerciseAnatomyMapping("Triceps pushdown", "Arms")
        assertEquals(setOf(AnatomicalZone.Triceps), pushdown.primaryZones)
        assertFalse(AnatomicalZone.Biceps in pushdown.primaryZones || AnatomicalZone.Biceps in pushdown.secondaryZones)

        val curl = exerciseAnatomyMapping("Dumbbell curl", "Arms")
        assertEquals(setOf(AnatomicalZone.Biceps), curl.primaryZones)
        assertTrue(AnatomicalZone.ForearmsFront in curl.secondaryZones)
        assertFalse(AnatomicalZone.Triceps in curl.primaryZones || AnatomicalZone.Triceps in curl.secondaryZones)

        val pushRoutine = listOf(
            Exercise("Barbell bench press", "Chest", "Barbell"),
            Exercise("Dumbbell lateral raise", "Shoulders", "Dumbbells"),
            Exercise("Triceps pushdown", "Arms", "Cable")
        )
        val pushCoverage = routineAnatomyMapping(pushRoutine)
        assertTrue(AnatomicalZone.Chest in pushCoverage.primaryZones)
        assertTrue(AnatomicalZone.FrontSideDelts in pushCoverage.primaryZones)
        assertTrue(AnatomicalZone.Triceps in pushCoverage.primaryZones)
        assertFalse(AnatomicalZone.Triceps in pushCoverage.secondaryZones)
    }
}
