package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class AchievementEngineTest {
    private val dayMs = 86_400_000L

    private fun middayOn(dayStr: String): Long = localTimestamp(dayStr, "12:00")!!

    private fun makeSavedWorkout(
        id: String,
        exName: String,
        kg: String = "40",
        reps: String = "10",
        setCount: Int = 3,
        kind: SetKind = SetKind.Working,
        durationSec: Int = 1800,
        ts: Long = epochMillis()
    ): SavedWorkout {
        val rows = List(setCount) { idx -> SetRow(kg, reps, done = true, kind = kind, workoutIndex = idx) }
        val exList = listOf(DemoExercises.firstOrNull { it.name == exName } ?: Exercise(exName, "Chest", "Bodyweight"))
        val sets = mapOf(exName to rows)
        return SavedWorkout(
            title = exName,
            duration = durationSec,
            notes = "",
            sets = sets,
            id = id,
            timestamp = ts,
            volumeKg = workoutVolume(sets, exList),
            rewardXp = 15
        )
    }

    @Test
    fun catalogIntegrityCoversAllCategoriesRaritiesAndDifficultyOrdering() {
        assertTrue(AchievementCatalog.size >= 45, "Expected >= 45 achievements, got ${AchievementCatalog.size}")
        assertEquals(AchievementCatalog.size, AchievementCatalog.map { it.id }.distinct().size)
        assertEquals(AchievementCatalog.size, AchievementCatalog.map { it.title }.distinct().size)

        // All 6 categories and all 5 rarity levels must be represented
        assertEquals(AchievementCategory.entries.toSet(), AchievementCatalog.map { it.category }.toSet())
        assertEquals(AchievementRarity.entries.toSet(), AchievementCatalog.map { it.rarity }.toSet())

        // Workout & streak rarity monotonically increases with challenge target
        val w1 = findAchievement("workout_first")!!.rarity
        val w5 = findAchievement("workout_5")!!.rarity
        val w25 = findAchievement("workout_25")!!.rarity
        val w100 = findAchievement("workout_100")!!.rarity
        val w250 = findAchievement("workout_250")!!.rarity
        assertTrue(w1.ordinal < w5.ordinal && w5.ordinal < w25.ordinal && w25.ordinal < w100.ordinal && w100.ordinal < w250.ordinal)

        val s3 = findAchievement("consistency_streak_3")!!.rarity
        val s14 = findAchievement("consistency_streak_14")!!.rarity
        val s100 = findAchievement("consistency_streak_100")!!.rarity
        assertTrue(s3.ordinal < s14.ordinal && s14.ordinal < s100.ordinal)
    }

    @Test
    fun firstWorkoutUnlocksOnceDiscardingDoesNotUnlockAndPersistencePreservesProgress() {
        val noon = middayOn("2026-12-10")
        val s = PrototypeState(false, wallNow = { noon }).apply { guidedView = false }

        // Discard workout -> zero achievements, zero XP
        s.startWorkout(DemoRoutines.first())
        s.changeSet("Barbell bench press", 0) { it.copy(done = true) }
        s.discardWorkout()
        assertEquals(0, s.unlockedAchievements.size)
        assertEquals(0, s.xp)

        // Save first workout -> unlocks First Workout (+25) + First Rep (+25) + set reward (+5)
        s.startWorkout(DemoRoutines.first())
        s.changeSet("Barbell bench press", 0) { it.copy(kg = "40", reps = "10", done = true) }
        assertTrue(s.saveWorkout())
        assertTrue("workout_first" in s.unlockedAchievements)
        assertTrue("strength_first_rep" in s.unlockedAchievements)
        assertEquals(55, s.xp)
        val firstSaveHistorySize = s.achievementHistory.size

        // Saving the same workout twice returns false and never duplicates XP
        assertFalse(s.saveWorkout())
        assertEquals(55, s.xp)
        assertEquals(firstSaveHistorySize, s.achievementHistory.size)

        // Editing an existing workout recalculates metrics without granting duplicate achievement XP
        val w = s.savedWorkouts.single()
        assertTrue(s.updateWorkout(w.id, "Edited Push", 1200, "Fixed", w.timestamp, mapOf(
            "Barbell bench press" to listOf(SetRow("50", "10", true))
        )))
        s.evaluateAchievements(w.id)
        assertEquals(55, s.xp)

        // Restart persistence preserves unlocked achievements & prevents re-awarding
        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals(s.unlockedAchievements.keys.toSet(), restored.unlockedAchievements.keys.toSet())
        assertEquals(55, restored.xp)
        assertTrue(restored.recentAchievementUnlocks.isEmpty())
        val extraAfterRestore = restored.evaluateAchievements(now = noon)
        assertTrue(extraAfterRestore.isEmpty())
        assertEquals(55, restored.xp)
    }

    @Test
    fun deletingWorkoutDoesNotAllowFarmingSameMilestoneAgain() {
        val noon = middayOn("2026-12-10")
        val s = PrototypeState(false, wallNow = { noon }).apply { guidedView = false }
        s.startWorkout(DemoRoutines.first())
        s.changeSet("Barbell bench press", 0) { it.copy(kg = "40", reps = "10", done = true) }
        assertTrue(s.saveWorkout())
        val xpAfterFirst = s.xp
        assertTrue("workout_first" in s.unlockedAchievements)

        // Delete workout, then log another first workout
        s.savedWorkouts.clear()
        s.sessions.clear()
        s.startWorkout(DemoRoutines.first())
        s.changeSet("Barbell bench press", 0) { it.copy(kg = "40", reps = "10", done = true) }
        assertTrue(s.saveWorkout())

        // Only the 5 session XP is gained; First Workout & First Rep are NOT awarded again
        assertEquals(xpAfterFirst + 5, s.xp)
    }

    @Test
    fun warmupsAndInvalidSetsCannotFakeStrengthRepOrLoadAchievements() {
        val s = PrototypeState(false)
        // Add workout with only warm-up pushups & invalid NaN bench sets
        s.savedWorkouts += SavedWorkout(
            title = "Warmup Only",
            duration = 900,
            notes = "",
            sets = mapOf(
                "Push-up" to listOf(SetRow("0", "60", done = true, kind = SetKind.WarmUp)),
                "Barbell bench press" to listOf(SetRow("0", "150", done = true, kind = SetKind.WarmUp))
            ),
            id = "wu-only",
            timestamp = epochMillis() - 1000L
        )
        s.evaluateAchievements("wu-only")
        assertFalse("strength_first_rep" in s.unlockedAchievements)
        assertFalse("exercise_pushup_beginner" in s.unlockedAchievements)
        assertFalse("strength_heavy_lifter" in s.unlockedAchievements)
    }

    @Test
    fun workoutMilestonesFullBodyWindowsAndHeavyLifterTargetWork() {
        val s = PrototypeState(false).apply {
            heavyLifterTargetKg = 120.0
            earlyBirdStartHour = 5
            earlyBirdEndHour = 9
            nightWarriorStartHour = 20
            nightWarriorEndHour = 23
        }
        val day = "2026-12-14" // Monday
        val earlyTs = localTimestamp(day, "06:30")!!
        val nightTs = localTimestamp(plusDays(day, 1), "21:15")!!

        // 5 workouts covering all 6 major muscles + 100kg lift (still < 120kg custom target!)
        val exercises = listOf("Barbell bench press", "Lat pulldown", "Dumbbell shoulder press", "Dumbbell curl", "Barbell squat")
        exercises.forEachIndexed { idx, exName ->
            s.savedWorkouts += makeSavedWorkout(
                id = "w-$idx",
                exName = exName,
                kg = if (exName == "Barbell squat") "100" else "40",
                reps = "10",
                ts = if (idx == 0) earlyTs else if (idx == 1) nightTs else middayOn(plusDays(day, 2)) + idx * 1000L
            )
        }
        s.savedWorkouts += makeSavedWorkout(id = "w-core", exName = "Plank", kg = "0", reps = "45", ts = middayOn(plusDays(day, 3)))
        s.weeklyTargets = WeeklyTargets(workouts = 4)
        s.evaluateAchievements("batch")

        assertTrue("workout_5" in s.unlockedAchievements, "Getting Started should unlock")
        assertTrue("workout_full_body" in s.unlockedAchievements, "Full Body Master should unlock across 6 muscles")
        assertTrue("workout_perfect_week" in s.unlockedAchievements, "Perfect Week should unlock")
        assertTrue("workout_early_bird" in s.unlockedAchievements, "Early Bird 06:30 should unlock")
        assertTrue("workout_night_warrior" in s.unlockedAchievements, "Night Warrior 21:15 should unlock")
        assertFalse("strength_heavy_lifter" in s.unlockedAchievements, "100kg must NOT unlock 120kg Heavy Lifter target")

        // Exceed custom Heavy Lifter target (120 kg)
        s.savedWorkouts += makeSavedWorkout("w-heavy", "Barbell squat", kg = "125", reps = "5", ts = middayOn(plusDays(day, 4)))
        s.evaluateAchievements("w-heavy")
        assertTrue("strength_heavy_lifter" in s.unlockedAchievements, "125kg should unlock 120kg Heavy Lifter target")
    }

    @Test
    fun strengthOverloadPersonalRecordsAndConsistencyDetectRealProgress() {
        val s = PrototypeState(false)
        val t0 = middayOn("2026-12-01")
        s.savedWorkouts += makeSavedWorkout("s1", "Barbell bench press", kg = "60", reps = "8", ts = t0)
        s.evaluateAchievements("s1")
        assertFalse("strength_overload" in s.unlockedAchievements)
        assertFalse("strength_personal_record" in s.unlockedAchievements)

        // Session 2 beats session 1 -> Overload #1 + PR
        s.savedWorkouts += makeSavedWorkout("s2", "Barbell bench press", kg = "65", reps = "8", ts = t0 + dayMs)
        s.evaluateAchievements("s2")
        assertTrue("strength_overload" in s.unlockedAchievements)
        assertTrue("strength_personal_record" in s.unlockedAchievements)
        assertFalse("strength_consistency" in s.unlockedAchievements)

        // Session 3 & 4 add 2 more improving sessions -> Consistency (3 sessions)
        s.savedWorkouts += makeSavedWorkout("s3", "Barbell bench press", kg = "65", reps = "10", ts = t0 + 2 * dayMs)
        s.savedWorkouts += makeSavedWorkout("s4", "Barbell squat", kg = "80", reps = "8", ts = t0 + 3 * dayMs)
        s.savedWorkouts += makeSavedWorkout("s5", "Barbell squat", kg = "90", reps = "8", ts = t0 + 4 * dayMs)
        s.evaluateAchievements("s5")
        assertTrue("strength_consistency" in s.unlockedAchievements)
    }

    @Test
    fun streaksComebackAndNoExcusesPlannerWorkAccurately() {
        val s = PrototypeState(false)
        val mon = "2026-12-07"
        // 3 consecutive days: Mon, Tue, Wed
        for (d in 0..2) {
            val dayStr = plusDays(mon, d)
            val wId = "plan-w-$d"
            s.putPlan(PlannedSession(id = "p-$d", day = dayStr, kind = PlanKind.Workout, title = "Push Day", logId = wId))
            s.savedWorkouts += makeSavedWorkout(wId, "Push-up", kg = "0", reps = "12", ts = middayOn(dayStr))
        }
        s.evaluateAchievements("week1")
        assertTrue("consistency_streak_3" in s.unlockedAchievements)
        assertTrue("consistency_no_excuses" in s.unlockedAchievements)
        assertFalse("consistency_streak_7" in s.unlockedAchievements)

        // Add days 3..6 for 7-day streak
        for (d in 3..6) {
            s.savedWorkouts += makeSavedWorkout("w-$d", "Push-up", kg = "0", reps = "12", ts = middayOn(plusDays(mon, d)))
        }
        s.evaluateAchievements("streak7")
        assertTrue("consistency_streak_7" in s.unlockedAchievements)

        // Jump 10 days later -> Comeback (>= 7 day break)
        s.savedWorkouts += makeSavedWorkout("w-back", "Push-up", kg = "0", reps = "12", ts = middayOn(plusDays(mon, 17)))
        s.evaluateAchievements("comeback")
        assertTrue("consistency_comeback" in s.unlockedAchievements)
    }

    @Test
    fun noExcusesRequiresZeroSkippedAndAllPlannedLinked() {
        val s = PrototypeState(false)
        val mon = "2026-11-30"
        s.putPlan(PlannedSession(id = "p0", day = mon, kind = PlanKind.Workout, title = "Push Day", logId = "lw0"))
        s.putPlan(PlannedSession(id = "p1", day = plusDays(mon, 2), kind = PlanKind.Workout, title = "Pull Day", logId = "lw1"))
        s.putPlan(PlannedSession(id = "p2", day = plusDays(mon, 4), kind = PlanKind.Workout, title = "Leg Day", skipped = true, logId = ""))
        s.savedWorkouts += makeSavedWorkout("lw0", "Push-up", kg = "0", reps = "10", ts = middayOn(mon))
        s.savedWorkouts += makeSavedWorkout("lw1", "Pull-up", kg = "0", reps = "8", ts = middayOn(plusDays(mon, 2)))
        s.evaluateAchievements()
        assertFalse("consistency_no_excuses" in s.unlockedAchievements, "Skipped session must block No Excuses")
    }

    @Test
    fun exerciseSpecificPersonalDevAndHiddenAchievementsUnlockAndRevealProperly() {
        val s = PrototypeState(false)

        // Before unlocking, Hidden achievements conceal title and progress
        val beforeHidden = s.achievementSnapshots().first { it.definition.id == "hidden_midnight" }
        assertEquals("Secret Milestone", beforeHidden.displayTitle)
        assertTrue("Secret" in beforeHidden.progressText)

        // Exercise-specific + Hidden Midnight + Weekend Warrior + Marathon + Double Duty
        val sat = "2026-12-19"
        val sun = "2026-12-20"
        s.savedWorkouts += makeSavedWorkout("w-mid", "Push-up", kg = "0", reps = "50", setCount = 2, durationSec = 4600, ts = localTimestamp(sat, "02:15")!!)
        s.savedWorkouts += makeSavedWorkout("w-sq", "Barbell squat", kg = "80", reps = "100", setCount = 3, durationSec = 1800, ts = middayOn(sun))
        s.savedWorkouts += makeSavedWorkout("w-pu", "Pull-up", kg = "0", reps = "50", setCount = 2, durationSec = 900, ts = middayOn(sun))
        s.saveActivity("Running", duration = 900, metricText = "2.5", timestamp = middayOn(sun) + 3600_000L, fromTimer = false, entryId = "run-sun")

        // Personal dev: custom routine + rest plan
        s.routines.add(Routine("My Upper", "Your custom session", 35, listOf("Push-up", "Pull-up"), template = false))
        s.putPlan(PlannedSession(day = "2026-12-21", kind = PlanKind.Rest, title = "Rest & recovery"))
        s.savedWorkouts += makeSavedWorkout("w-wu", "Plank", kg = "0", reps = "30", setCount = 3, kind = SetKind.WarmUp, ts = middayOn("2026-12-21"))

        s.evaluateAchievements("deep")

        assertTrue("exercise_pushup_beginner" in s.unlockedAchievements)
        assertTrue("exercise_squat_master" in s.unlockedAchievements)
        assertTrue("dev_first_custom" in s.unlockedAchievements)
        assertTrue("dev_recovery_matters" in s.unlockedAchievements)
        assertTrue("hidden_midnight" in s.unlockedAchievements)
        assertTrue("hidden_weekend" in s.unlockedAchievements)
        assertTrue("hidden_marathon" in s.unlockedAchievements)
        assertTrue("hidden_double_duty" in s.unlockedAchievements)

        val revealed = s.achievementSnapshots().first { it.definition.id == "hidden_midnight" }
        assertEquals("Midnight Grinder", revealed.displayTitle)
        assertTrue(s.achievementCompletionPercent() > 0)
    }

    @Test
    fun performanceBenchmarkStaysFastAt500Workouts() {
        val s = PrototypeState(false)
        val baseTs = middayOn("2025-01-01")
        for (i in 0 until 500) {
            s.savedWorkouts += makeSavedWorkout(
                id = "perf-$i",
                exName = if (i % 2 == 0) "Barbell bench press" else "Barbell squat",
                kg = "${50 + (i % 30)}",
                reps = "8",
                setCount = 4,
                ts = baseTs + i * dayMs
            )
        }
        val start = monotonicMillis()
        s.evaluateAchievements("perf")
        val elapsed = monotonicMillis() - start
        assertTrue(elapsed < 1000L, "Expected 500-workout achievement evaluation < 1000ms, took ${elapsed}ms")
        assertTrue("workout_250" in s.unlockedAchievements)
        assertTrue("consistency_streak_100" in s.unlockedAchievements)
    }
}
