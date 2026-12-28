package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class FlexAnalyticsTest {
    private val dayMs = 86_400_000L

    @Test
    fun emptyUserEmitsNoFakeStatsOrMilestones() {
        val s = PrototypeState(demo = false)
        FlexPeriodWindow.entries.forEach { w ->
            val ov = s.computeFlexOverview(w, nowMs = 1_760_000_000_000L)
            assertEquals(0, ov.totalSessions)
            assertEquals(0.0, ov.totalDistanceKm)
            assertEquals(0.0, ov.totalVolumeKg)
            assertEquals(0, ov.estimatedCaloriesKcal)
            assertEquals(0, ov.currentStreakDays)

            val series = s.buildFlexActivitySeries(w, nowMs = 1_760_000_000_000L)
            assertTrue(series.isNotEmpty())
            assertTrue(series.all { it.sessionsCount == 0 && it.durationSec == 0 && it.totalDistanceKm == 0.0 })
        }

        val heat = s.computeMuscleHeatMap(FlexPeriodWindow.D7, nowMs = 1_760_000_000_000L)
        assertEquals(9, heat.size)
        assertTrue(heat.all { it.effectiveSets == 0.0 && it.intensity01 == 0f })
        assertTrue(s.computeJourneyTimeline().isEmpty())

        val board = s.computePersonalRecordsBoard()
        assertEquals(8, board.size)
        assertTrue(board.all { it.valueText == "—" })
    }

    @Test
    fun multiPeriodWindowsAndBucketsAggregateRealSessionsOnly() {
        val s = PrototypeState(demo = false)
        val now = localTimestamp("2026-12-28", "10:00")!!

        s.saveActivity("Walking", 1800, "3.2", "", timestamp = now - 1 * dayMs, fromTimer = false, entryId = "a-1d")
        s.saveActivity("Jogging", 1200, "2.5", "", timestamp = now - 15 * dayMs, fromTimer = false, entryId = "a-15d")
        s.savedWorkouts += SavedWorkout("Old Push", 2400, "", mapOf("Barbell bench press" to listOf(SetRow("50", "10", true))), "w-60d", now - 60 * dayMs, 500.0, 20)
        s.savedWorkouts += SavedWorkout("Year Push", 2400, "", mapOf("Barbell bench press" to listOf(SetRow("40", "10", true))), "w-200d", now - 200 * dayMs, 400.0, 20)

        val d7 = s.computeFlexOverview(FlexPeriodWindow.D7, nowMs = now)
        assertEquals(1, d7.totalSessions)
        assertEquals(3.2, d7.walkingDistanceKm, 0.01)
        assertEquals(0.0, d7.joggingDistanceKm, 0.01)

        val d30 = s.computeFlexOverview(FlexPeriodWindow.D30, nowMs = now)
        assertEquals(2, d30.totalSessions)
        assertEquals(3.2, d30.walkingDistanceKm, 0.01)
        assertEquals(2.5, d30.joggingDistanceKm, 0.01)

        val d90 = s.computeFlexOverview(FlexPeriodWindow.D90, nowMs = now)
        assertEquals(3, d90.totalSessions)
        assertEquals(500.0, d90.totalVolumeKg, 0.01)

        val y1 = s.computeFlexOverview(FlexPeriodWindow.Y1, nowMs = now)
        assertEquals(4, y1.totalSessions)
        assertEquals(900.0, y1.totalVolumeKg, 0.01)

        val series7 = s.buildFlexActivitySeries(FlexPeriodWindow.D7, nowMs = now)
        assertEquals(7, series7.size)
        assertEquals(3.2, series7.sumOf { it.walkingKm }, 0.01)
    }

    @Test
    fun strengthProgressionComputesPreviousCurrentPrAndWarmupsExclusion() {
        val s = PrototypeState(demo = false).apply { weightUnit = "kg" }
        val base = localTimestamp("2026-12-01", "12:00")!!

        s.savedWorkouts += SavedWorkout(
            "Bench Baseline", 1800, "",
            mapOf("Barbell bench press" to listOf(
                SetRow("20", "8", true, SetKind.Working),
                SetRow("100", "5", true, SetKind.WarmUp) // Warmup must be ignored
            )),
            "b1", base, 160.0, 10
        )
        s.savedWorkouts += SavedWorkout(
            "Bench Peak", 1800, "",
            mapOf("Barbell bench press" to listOf(SetRow("40", "5", true, SetKind.Working))),
            "b2", base + 4 * dayMs, 200.0, 10
        )
        s.savedWorkouts += SavedWorkout(
            "Bench Volume", 1800, "",
            mapOf("Barbell bench press" to listOf(SetRow("35", "10", true, SetKind.Working))),
            "b3", base + 8 * dayMs, 350.0, 10
        )

        val prog = s.computeExerciseProgression("Barbell bench press", FlexPeriodWindow.ALL)
        assertEquals(3, prog.sessionsCount)
        assertEquals("40 kg × 5", prog.previousLabel)
        assertEquals("35 kg × 10", prog.currentLabel)
        assertEquals("40 kg × 5", prog.bestLabel)
        assertTrue(prog.totalImprovementLabel.contains("+15"), "Expected +15 kg gain, got: ${prog.totalImprovementLabel}")
    }

    @Test
    fun muscleHeatmapCoversAllNinePromptRegionsWithNormalizedIntensity() {
        val s = PrototypeState(demo = false)
        val now = localTimestamp("2026-12-27", "12:00")!!
        s.savedWorkouts += SavedWorkout(
            "Full Split", 3600, "",
            mapOf(
                "Barbell bench press" to listOf(SetRow("60", "8", true)),
                "Lat pulldown" to listOf(SetRow("50", "10", true)),
                "Dumbbell shoulder press" to listOf(SetRow("16", "10", true)),
                "Dumbbell curl" to listOf(SetRow("12", "12", true)),
                "Plank" to listOf(SetRow("0", "60", true)),
                "Barbell squat" to listOf(SetRow("90", "8", true)),
                "Seated leg curl" to listOf(SetRow("40", "12", true)),
                "Glute bridge" to listOf(SetRow("0", "15", true)),
                "Standing calf raise" to listOf(SetRow("0", "20", true))
            ),
            "full-1", now, 2000.0, 50
        )

        val heat = s.computeMuscleHeatMap(FlexPeriodWindow.D7, nowMs = now)
        assertEquals(FlexMuscleRegion.entries.toSet(), heat.map { it.region }.toSet())
        heat.forEach { datum ->
            assertTrue(datum.effectiveSets > 0.0, "${datum.region} should have positive sets")
            assertTrue(datum.intensity01 in 0.1f..1f, "${datum.region} intensity out of range: ${datum.intensity01}")
        }
    }

    @Test
    fun routeAnalyticsElevationSplitsAndGpxExportRoundTripCleanly() {
        // Points spanning ~1.3km with real timeMs & elevation
        val pts = listOf(
            ShareRoutePoint(14.5600, 121.0180, eleM = 10.0, timeMs = 0L),
            ShareRoutePoint(14.5645, 121.0220, eleM = 18.0, timeMs = 150_000L),
            ShareRoutePoint(14.5690, 121.0260, eleM = 24.0, timeMs = 310_000L),
            ShareRoutePoint(14.5735, 121.0300, eleM = 21.0, timeMs = 465_000L)
        )
        val act = SavedActivity("r-gps", "Jogging", 465, 2.0, "GPS trail", 1_760_000_000_000L, 15, pts)
        val s = PrototypeState(demo = false).apply { savedActivities += act }

        val analytics = s.computeRouteAnalytics(act)
        assertTrue(analytics.hasGpsTrack)
        assertTrue(analytics.distanceKm > 1.0)
        assertTrue(analytics.hasTimedSplits)
        assertTrue(analytics.splits.size >= 2)
        val ele = assertNotNull(analytics.elevation)
        assertTrue(ele.gainM >= 13.0)
        assertTrue(ele.lossM >= 2.0)

        // Storage persistence keeps both coordinates AND optional eleM/timeMs metadata
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(s.savedText()))
        val restoredPts = restored.savedActivities.single().routePoints
        assertEquals(pts, restoredPts)

        // GPX export preserves elevation tags and re-parses cleanly
        val gpx = restored.exportActivitiesGpx()
        assertTrue(gpx.contains("<ele>18.0</ele>"))
        val parsed = parseShareGpx(gpx)
        assertEquals(18.0, parsed.segments.first()[1].eleM)

        // Activities without point timing or altitude never fabricate splits or elevation
        val untimed = SavedActivity("r-noele", "Walking", 600, 1.0, "", 1_760_000_100_000L, 10, listOf(
            ShareRoutePoint(14.5000, 121.0000),
            ShareRoutePoint(14.5050, 121.0050)
        ))
        val untimedAnalytics = s.computeRouteAnalytics(untimed)
        assertFalse(untimedAnalytics.hasTimedSplits)
        assertNull(untimedAnalytics.elevation)
    }

    @Test
    fun bodyMeasurementsWithSevenMetricsPersistAndBackfillLegacyStrings() {
        val s = PrototypeState(demo = false)
        s.addBodyMeasurement(
            BodyMeasurementEntry(
                id = "bm1",
                timestampMs = 1_760_000_000_000L,
                weightKg = 70.5,
                heightCm = 175.0,
                waistCm = 80.0,
                chestCm = 102.0,
                armsCm = 36.5,
                thighsCm = 57.0,
                hipsCm = 96.0,
                summaryText = "70.5 kg · 28 Dec · Waist 80 cm · Arms 36.5 cm · Thighs 57 cm"
            ),
            summaryLabel = "70.5 kg · 28 Dec · Waist 80 cm · Arms 36.5 cm · Thighs 57 cm"
        )
        assertEquals("70.5", s.weight)
        assertEquals("175", s.height)

        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals(1, restored.bodyLogs.size)
        assertEquals(36.5, restored.bodyLogs.single().armsCm)
        assertEquals(57.0, restored.bodyLogs.single().thighsCm)
        assertEquals(1, restored.bodyEntries.size)

        // Legacy string backfill works seamlessly when bodyLogs is empty
        val legacy = PrototypeState(demo = true)
        legacy.bodyLogs.clear()
        val parsed = legacy.normalizedBodyLogs()
        assertEquals(3, parsed.size)
        assertTrue(parsed.all { it.weightKg != null })
    }

    @Test
    fun walkingJoggingAndEnduranceAchievementsAndRecordsUnlockAccurately() {
        val s = PrototypeState(demo = false)
        val ts = localTimestamp("2026-12-27", "09:00")!!

        assertTrue(s.saveActivity("Walking", 3700, "5.4", "Long morning walk", timestamp = ts, fromTimer = false, entryId = "wk-5k"))
        assertTrue(s.saveActivity("Jogging", 1800, "5.2", "Tempo 5K", timestamp = ts + 3600_000L, fromTimer = false, entryId = "jg-5k"))

        assertTrue("walking_first" in s.unlockedAchievements)
        assertTrue("walking_5k" in s.unlockedAchievements)
        assertTrue("jogging_1k" in s.unlockedAchievements)
        assertTrue("jogging_10k_total" in s.unlockedAchievements)
        assertTrue("endurance_hour" in s.unlockedAchievements)

        val board = s.computePersonalRecordsBoard()
        val walkRec = board.first { it.title == "Longest walk" }
        val jogRec = board.first { it.title == "Longest jog / run" }
        val fastKm = board.first { it.title == "Fastest kilometer" }
        assertTrue("5.4" in walkRec.valueText)
        assertTrue("5.2" in jogRec.valueText)
        assertNotEquals("—", fastKm.valueText)
    }
}
