package com.example.tamo

import com.example.tamo.ui.*
import kotlin.math.*
import kotlin.test.*

class CatalogExpansionAuditTest {
    private val expectedNewNames = listOf(
        "Machine hip abduction",
        "Cable glute kickback",
        "Machine hip adduction",
        "Donkey kick",
        "Fire hydrant",
        "Lateral band walk",
        "Back extension",
        "Seated machine row",
        "Ab wheel rollout",
        "Cable Pallof press",
        "Resistance band Pallof press",
        "Sit-up",
        "Flutter kicks",
        "Kettlebell swing",
        "Jump rope",
        "High knees",
    )

    @Test
    fun catalogExpansionPreservesIdsAndContainsAll16NewExercisesWithCompleteMetadata() {
        assertEquals(156 + 26 + 21 + 250, DemoExercises.size)
        val names = DemoExercises.map { it.name }
        assertEquals(names.size, names.distinct().size)

        expectedNewNames.forEach { name ->
            val e = DemoExercises.find { it.name == name }
            assertNotNull(e, "Missing $name")
            val guide = assertNotNull(guideFor(name), "Missing guide for $name")
            assertTrue(guide.setup.isNotBlank(), "Empty setup for $name")
            assertEquals(3, guide.steps.size, "Expected 3 instructions for $name")
            assertTrue(guide.steps.any { it.contains("exhale", ignoreCase = true) || it.contains("inhale", ignoreCase = true) || it.contains("breathe", ignoreCase = true) }, "Missing breathing cue for $name")
            assertTrue(guide.mistakes.isNotBlank(), "Empty mistakes for $name")
            val targets = assertNotNull(muscleTargetsFor(name), "Missing muscle targets for $name")
            assertTrue(targets.primary.isNotEmpty(), "Empty primary muscles for $name")
            val spec = assertNotNull(e.animationSpec(), "Missing animation spec for $name")
            assertTrue(spec.id.startsWith("exercise."), "Invalid animation id for $name")
        }

        // Preserve existing Burpee, Dumbbell thruster, Seated cable row, Crunch, Superman hold, March in place IDs
        val burpee = DemoExercises.first { it.name == "Burpee" }
        val thruster = DemoExercises.first { it.name == "Dumbbell thruster" }
        assertEquals("Legs", burpee.muscle)
        assertEquals("Legs", thruster.muscle)
        assertEquals("exercise.burpee", burpee.animationSpec()?.id)
        assertEquals("exercise.dumbbell_thruster", thruster.animationSpec()?.id)
        assertEquals("exercise.seated_cable_row", DemoExercises.first { it.name == "Seated cable row" }.animationSpec()?.id)
        assertEquals("exercise.crunch", DemoExercises.first { it.name == "Crunch" }.animationSpec()?.id)
        assertEquals("exercise.superman_hold", DemoExercises.first { it.name == "Superman hold" }.animationSpec()?.id)
        assertEquals("exercise.march_in_place", DemoExercises.first { it.name == "March in place" }.animationSpec()?.id)
    }

    @Test
    fun fullBodyConditioningCategoryAndRoleSeparationWorkCorrectly() {
        val conditioning = DemoExercises.filter { it.matchesCategory("Full Body / Conditioning") }
        val conditioningNames = conditioning.map { it.name }.toSet()
        assertEquals(
            setOf("Kettlebell swing", "Jump rope", "High knees", "Burpee", "Dumbbell thruster", "Brisk walking", "Running", "Treadmill walking", "Stationary cycling", "Rowing machine", "Elliptical trainer", "Stair climber"),
            conditioningNames,
        )
        // Warm-up and cooldown roles remain distinct from main muscle/conditioning exercises
        conditioning.forEach { e ->
            val expected=if(e.name in setOf("Brisk walking","Running","Treadmill walking","Stationary cycling","Rowing machine","Elliptical trainer","Stair climber")) ExercisePurpose.Cardio else ExercisePurpose.Strength
            assertEquals(expected, e.purpose(), "${e.name} has the correct training role")
        }
        assertTrue(DemoExercises.any { it.purpose() == ExercisePurpose.WarmUp })
        assertTrue(DemoExercises.any { it.purpose() == ExercisePurpose.Cooldown })
        assertTrue(DemoExercises.filter { it.purpose() == ExercisePurpose.WarmUp }.none { it.name == "High knees" })
    }

    @Test
    fun equipmentEligibilityHomeCalisthenicsAndRequiredEquipmentAreAccurate() {
        val kickback = DemoExercises.first { it.name == "Cable glute kickback" }
        assertEquals(setOf("Cable station", "Ankle strap"), kickback.requiredGymEquipment())
        assertTrue(kickback.matches(TrainingMode.Gym, "", setOf("Cable station", "Ankle strap")))
        assertFalse(kickback.matches(TrainingMode.Gym, "", setOf("Cable station")))
        assertFalse(kickback.matches(TrainingMode.Home, "Resistance bands"))

        val kb = DemoExercises.first { it.name == "Kettlebell swing" }
        val rope = DemoExercises.first { it.name == "Jump rope" }
        val abWheel = DemoExercises.first { it.name == "Ab wheel rollout" }
        val bandPallof = DemoExercises.first { it.name == "Resistance band Pallof press" }
        val cablePallof = DemoExercises.first { it.name == "Cable Pallof press" }
        val backExt = DemoExercises.first { it.name == "Back extension" }
        val seatedRow = DemoExercises.first { it.name == "Seated machine row" }

        assertTrue(kb.matches(TrainingMode.Home, "Kettlebell"))
        assertFalse(kb.matches(TrainingMode.Home, "No equipment"))
        assertTrue(rope.matches(TrainingMode.Home, "Jump rope"))
        assertFalse(rope.matches(TrainingMode.Home, "Dumbbells"))
        assertTrue(abWheel.matches(TrainingMode.Home, "Ab wheel"))
        assertFalse(abWheel.matches(TrainingMode.Home, "No equipment"))
        assertTrue(bandPallof.matches(TrainingMode.Home, "Resistance bands"))
        assertFalse(cablePallof.matches(TrainingMode.Home, "Resistance bands"))
        assertTrue(cablePallof.matches(TrainingMode.Gym, "", setOf("Cable station")))
        assertTrue(backExt.matches(TrainingMode.Gym, "", setOf("Hyperextension bench")))
        assertFalse(backExt.matches(TrainingMode.Home, "Dumbbells"))
        assertTrue(seatedRow.matches(TrainingMode.Gym, "", setOf("Seated row machine")))
        assertFalse(seatedRow.matches(TrainingMode.Home, "Dumbbells"))

        // Bodyweight additions work in Calisthenics
        listOf("Donkey kick", "Fire hydrant", "Sit-up", "Flutter kicks", "High knees").forEach { name ->
            val e = DemoExercises.first { it.name == name }
            assertTrue(e.matches(TrainingMode.Calisthenics, "No equipment"), "$name should be available in Calisthenics")
        }
    }

    @Test
    fun trackingUnilateralCountsAndSearchAliasesWorkAcrossCatalog() {
        assertEquals(SetTracking.Seconds, DemoExercises.first { it.name == "Flutter kicks" }.tracking())
        assertEquals(SetTracking.Seconds, DemoExercises.first { it.name == "Jump rope" }.tracking())
        assertEquals(SetTracking.Seconds, DemoExercises.first { it.name == "High knees" }.tracking())

        listOf(
            "Machine hip abduction",
            "Cable glute kickback",
            "Machine hip adduction",
            "Seated machine row",
            "Cable Pallof press",
            "Kettlebell swing",
        ).forEach { name ->
            assertEquals(SetTracking.LoadAndReps, DemoExercises.first { it.name == name }.tracking(), "$name should track LoadAndReps")
        }

        listOf(
            "Donkey kick",
            "Fire hydrant",
            "Lateral band walk",
            "Back extension",
            "Ab wheel rollout",
            "Resistance band Pallof press",
            "Sit-up",
        ).forEach { name ->
            assertEquals(SetTracking.Reps, DemoExercises.first { it.name == name }.tracking(), "$name should track Reps")
        }

        // Unilateral per-side tracking + 2x multiplier in workout volume/reps
        val unilateralNames = setOf(
            "Cable glute kickback",
            "Donkey kick",
            "Fire hydrant",
            "Lateral band walk",
            "Cable Pallof press",
            "Resistance band Pallof press",
        )
        unilateralNames.forEach { name ->
            val e = DemoExercises.first { it.name == name }
            assertTrue(e.unilateral(), "$name must be unilateral")
            assertTrue(e.animationSpec()?.sided == true, "$name animation must show side change")
        }

        // Bilateral combined-rep movements
        listOf("Flutter kicks", "High knees", "Kettlebell swing", "Machine hip abduction", "Machine hip adduction")
            .forEach { name ->
                assertFalse(DemoExercises.first { it.name == name }.unilateral(), "$name should be bilateral")
            }

        // Search & alias discovery
        val pallofMatches = DemoExercises.filter { it.matchesSearch("pallof press") }.map { it.name }.toSet()
        assertEquals(setOf("Cable Pallof press", "Resistance band Pallof press"), pallofMatches)
        assertTrue(DemoExercises.first { it.name == "Back extension" }.matchesSearch("hyperextension"))
        assertTrue(DemoExercises.first { it.name == "Ab wheel rollout" }.matchesSearch("ab roller"))
        assertTrue(DemoExercises.first { it.name == "Kettlebell swing" }.matchesSearch("kb swing"))
        assertTrue(DemoExercises.first { it.name == "Jump rope" }.matchesSearch("skipping rope"))
        assertTrue(DemoExercises.first { it.name == "Cable glute kickback" }.matchesSearch("glute kickback"))
    }

    @Test
    fun newExercisesCanBeAddedToCustomRoutinePerformedLoggedSavedAndReopened() {
        val state = PrototypeState(demo = false)
        val routine = Routine(
            name = "Glute & Conditioning Mix",
            focus = "Full Body / Conditioning",
            minutes = 30,
            exercises = listOf("Kettlebell swing", "Cable glute kickback", "Jump rope", "Flutter kicks"),
            difficulty = "Intermediate",
            setCount = 2,
            repetitions = 12,
            rest = 60,
        )
        state.routines.add(0, routine)
        state.startWorkout(routine)

        // Log LoadAndReps, Unilateral LoadAndReps (2x factor), and Timed Seconds exercises
        state.changeSet("Kettlebell swing", 0) { it.copy(kg = "16", reps = "15", done = true) }
        state.changeSet("Cable glute kickback", 0) { it.copy(kg = "10", reps = "12", done = true) }
        state.changeSet("Jump rope", 0) { it.copy(kg = "0", reps = "45", done = true) }
        state.changeSet("Flutter kicks", 0) { it.copy(kg = "0", reps = "30", done = true) }

        assertEquals(4, state.completedSets)
        // Kettlebell (16*15=240) + Cable kickback weight (10*12=120) = 360.0; unilateral total reps = 15 + 12*2 = 39
        assertEquals(360.0, state.volumeExact, 0.01)
        assertEquals(39, state.completedRepetitions)
        assertEquals(75, state.completedHoldSeconds)
        assertTrue(state.saveWorkout())

        val encoded = state.savedText()
        val reopened = PrototypeState(demo = false)
        assertTrue(reopened.restoreText(encoded))
        assertTrue(reopened.routines.any { it.name == "Glute & Conditioning Mix" })
        val saved = reopened.savedWorkouts.first()
        assertEquals("Glute & Conditioning Mix", saved.title)
        assertEquals(360.0, saved.volumeKg, 0.01)
        assertEquals(4, saved.sets.size)
        assertTrue(reopened.sessions.isNotEmpty())

        // Legacy 35-item full-gym save upgrades seamlessly while custom partial gym save stays intact
        val fullLegacy = PrototypeState(demo = false).apply {
            gymGear.clear()
            gymGear.addAll(AllGymEquipment - setOf("Hip abduction machine", "Hip adduction machine", "Ankle strap", "Seated row machine", "Hyperextension bench", "Ab wheel", "Kettlebell", "Jump rope"))
        }
        val upgradedFull = PrototypeState(demo = false)
        assertTrue(upgradedFull.restoreText(fullLegacy.savedText()))
        assertEquals(AllGymEquipment, upgradedFull.gymGear.toSet())

        val partialLegacy = PrototypeState(demo = false).apply {
            gymGear.clear()
            gymGear.addAll(BakalBasicsEquipment)
        }
        val preservedPartial = PrototypeState(demo = false)
        assertTrue(preservedPartial.restoreText(partialLegacy.savedText()))
        assertEquals(BakalBasicsEquipment, preservedPartial.gymGear.toSet())
    }

    @Test
    fun coachFindsAndExplainsNewExercisesAndConditioningCorrectly() {
        val state = PrototypeState(demo = false)
        val situpReply = PersonalCoachEngine.answerQuestion(state, "How do I do sit ups?")
        assertTrue(situpReply.contains("Sit-up", ignoreCase = true), "Expected Sit-up guide, got: $situpReply")

        val kbReply = PersonalCoachEngine.answerQuestion(state, "How do I do kettlebell swing?")
        assertTrue(kbReply.contains("Kettlebell swing", ignoreCase = true), "Expected Kettlebell swing guide, got: $kbReply")

        val pallofReply = PersonalCoachEngine.answerQuestion(state, "What muscles does Pallof press work?")
        assertTrue(pallofReply.contains("Pallof press", ignoreCase = true), "Expected Pallof press answer, got: $pallofReply")
    }

    @Test
    fun libraryAndWorkoutFiltersPrioritizeHomeGearAndFilterAccurately() {
        listOf(
            Triple("Kettlebell", "Kettlebell swing", "Home Kettlebell & Core"),
            Triple("Jump rope", "Jump rope", "Jump Rope Conditioning"),
            Triple("Ab wheel", "Ab wheel rollout", "Ab Wheel & Core"),
        ).forEach { (gear, expectedMove, expectedWorkout) ->
            val prioritizedMoves = filterExercises(DemoExercises, TrainingMode.Home, gear, AllGymEquipment)
            assertEquals(expectedMove, prioritizedMoves.first().name, "Selected home gear $gear must appear first in Library")

            val isolatedMoves = filterExercises(DemoExercises, TrainingMode.Home, gear, AllGymEquipment, onlySelectedHomeGear = true)
            assertTrue(isolatedMoves.any { it.name == expectedMove })
            assertTrue(isolatedMoves.all { it.equipment == gear })
            assertEquals(DemoExercises.filter { it.matches(TrainingMode.Home, gear) && !it.matches(TrainingMode.Home, "No equipment") }.map { it.name }.toSet(),
                isolatedMoves.map { it.name }.toSet())

            val equipFiltered = filterExercises(DemoExercises, TrainingMode.Home, gear, AllGymEquipment, equipment = gear)
            assertTrue(equipFiltered.any { it.name == expectedMove })
            assertTrue(equipFiltered.all { it.equipment == gear })

            val prioritizedWorkouts = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Home, gear, AllGymEquipment)
            assertEquals(expectedWorkout, prioritizedWorkouts.first().name, "Selected home gear $gear must prioritize matching workout")

            val isolatedWorkouts = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Home, gear, AllGymEquipment, onlySelectedHomeGear = true)
            assertTrue(isolatedWorkouts.any { it.name == expectedWorkout } && isolatedWorkouts.all { r -> r.exercises.any { name -> DemoExercises.first { it.name == name }.equipment == gear } })
        }

        // Category + Role + Search across exercises & workouts
        val condWorkouts = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, category = "Full Body / Conditioning")
        assertTrue(condWorkouts.any { it.name == "Home Kettlebell & Core" })
        assertTrue(condWorkouts.any { it.name == "Jump Rope Conditioning" })

        val searchByExerciseInRoutine = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, search = "cable kickback")
        assertEquals(setOf("Glutes, Back & Core Studio", "120-Min Strength & Conditioning"), searchByExerciseInRoutine.map { it.name }.toSet())

        // Favorites & Custom routines included in Templates filter
        val customRoutine = Routine("My Quick Kettlebell", "Conditioning", 20, listOf("Kettlebell swing", "Burpee"))
        val withCustom = filterRoutines(listOf(customRoutine) + DemoRoutines, DemoExercises, TrainingMode.Home, "Kettlebell", AllGymEquipment)
        assertTrue(withCustom.any { it.name == "My Quick Kettlebell" })
    }

    @Test
    fun templatesSpanFull1To180MinuteRangeAndFilterProperly() {
        assertEquals(95, DemoRoutines.size)
        assertTrue(DemoRoutines.any { it.minutes == 1 })
        assertTrue(DemoRoutines.any { it.minutes in 2..15 })
        assertTrue(DemoRoutines.any { it.minutes in 16..45 })
        assertTrue(DemoRoutines.any { it.minutes in 46..90 })
        assertTrue(DemoRoutines.any { it.minutes in 91..179 })
        assertTrue(DemoRoutines.any { it.minutes == 180 })
        assertTrue(DemoRoutines.all { it.minutes in 1..180 })

        // Home, Calisthenics, and Gym all have templates up to 180 minutes
        assertTrue(DemoRoutines.any { it.minutes == 180 && it.matches(TrainingMode.Home, "No equipment") })
        assertTrue(DemoRoutines.any { it.minutes == 180 && it.matches(TrainingMode.Calisthenics, "No equipment") })
        assertTrue(DemoRoutines.any { it.minutes == 180 && it.matches(TrainingMode.Gym, "No equipment", AllGymEquipment) })

        val micro = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Home, "No equipment", AllGymEquipment, durationRange = 1..15)
        assertTrue(micro.any { it.name == "1-Min Core Ignition" })
        assertTrue(micro.all { it.minutes in 1..15 })

        val capped = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, maxMinutes = 10)
        assertTrue(capped.isNotEmpty() && capped.all { it.minutes <= 10 })
        assertTrue(capped.any { it.name == "3-Min Jump Rope Sprint" })

        val marathon = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, durationRange = 91..180)
        assertTrue(marathon.any { it.name == "120-Min Strength & Conditioning" })
        assertTrue(marathon.any { it.name == "180-Min Ultimate Iron Marathon" })
        assertTrue(marathon.all { it.minutes in 91..180 })

        // Quick setup & persistence support full 1..180 minute range
        val s = PrototypeState(demo = false)
        s.completeQuickSetup("Stay active", TrainingMode.Home, 1)
        assertEquals(1, s.preferredMinutes)
        val restored1 = PrototypeState(demo = false)
        assertTrue(restored1.restoreText(s.savedText()))
        assertEquals(1, restored1.preferredMinutes)

        s.completeQuickSetup("Build strength", TrainingMode.Gym, 180)
        val restored180 = PrototypeState(demo = false)
        assertTrue(restored180.restoreText(s.savedText()))
        assertEquals(180, restored180.preferredMinutes)
    }

    @Test
    fun pplUpperLowerAndFullBodySplitsAreCoveredAcrossModes() {
        val pplGym = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, category = "PPL")
        assertTrue(pplGym.any { it.name == "Push Day" })
        assertTrue(pplGym.any { it.name == "Pull Day" })
        assertTrue(pplGym.any { it.name == "Leg Day" })
        assertTrue(pplGym.any { it.name == "PPL — Push (Gym 60m)" })
        assertTrue(pplGym.any { it.name == "PPL — Pull (Gym 60m)" })
        assertTrue(pplGym.any { it.name == "PPL — Legs (Gym 60m)" })

        val pplHomeDb = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Home, "Dumbbells", AllGymEquipment, category = "PPL")
        assertTrue(pplHomeDb.any { it.name == "PPL — Dumbbell Push" })
        assertTrue(pplHomeDb.any { it.name == "PPL — Dumbbell Pull" })
        assertTrue(pplHomeDb.any { it.name == "PPL — Dumbbell Legs" })

        val fullBody = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, category = "Full Body")
        assertTrue(fullBody.any { it.name == "Full Body" })
        assertTrue(fullBody.any { it.name == "Dumbbell Full Body" })
        assertTrue(fullBody.any { it.name == "Full Body — 30-Min Express Gym" })
        assertTrue(fullBody.any { it.name == "Full Body — 45-Min Barbell & KB" })

        val fullBodyHome = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Home, "No equipment", AllGymEquipment, category = "Full Body")
        assertTrue(fullBodyHome.any { it.name == "Full Body — Express Bodyweight" })
        assertTrue(fullBodyHome.any { it.name == "180-Min Home Bodyweight Marathon" })

        val upper = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, category = "Upper")
        val lower = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, category = "Lower")
        assertTrue(upper.any { it.name == "Upper Body" })
        assertTrue(lower.any { it.name == "Lower Body" })

        val searchFullbody = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, search = "fullbody")
        assertTrue(searchFullbody.any { it.name == "Full Body" })
        val searchPpl = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, search = "PPL")
        assertTrue(searchPpl.any { it.name == "Push Day" } && searchPpl.any { it.name == "Pull Day" } && searchPpl.any { it.name == "Leg Day" })
    }

    @Test
    fun popularWorkoutsAndExerciseSwappingForMissingGymGearWorkCleanly() {
        // Popular filter & search cover classic splits across modes
        val popularGym = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", AllGymEquipment, category = "Popular")
        assertTrue(popularGym.any { it.name == "Push Day" })
        assertTrue(popularGym.any { it.name == "PPL — Push (Gym 60m)" })
        assertTrue(popularGym.any { it.name == "Full Body" })

        val popularHome = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Home, "No equipment", AllGymEquipment, category = "Popular")
        assertTrue(popularHome.any { it.name == "Home Workout" })
        assertTrue(popularHome.any { it.name == "Full Body — Express Bodyweight" })

        // Adaptable templates remain discoverable when missing gym machines/cables
        val adaptableBakal = filterRoutines(DemoRoutines, DemoExercises, TrainingMode.Gym, "No equipment", BakalBasicsEquipment, category = "Popular", includeMissingEquipment = true)
        assertTrue(adaptableBakal.any { it.name == "PPL — Legs (Gym 60m)" })

        // Smart alternatives match target muscle using available setup and avoid duplicates
        val legPress = DemoExercises.first { it.name == "45-degree leg press" }
        val alts = suggestedAlternativesFor(legPress, DemoExercises, TrainingMode.Gym, "No equipment", BakalBasicsEquipment, excludeNames = setOf("Barbell squat"))
        assertTrue(alts.isNotEmpty() && alts.all { it.matches(TrainingMode.Gym, "No equipment", BakalBasicsEquipment) })
        assertFalse(alts.any { it.name == "Barbell squat" })

        // Auto-swap missing equipment makes PPL — Legs runnable in a minimal gym setup & persists
        val state = PrototypeState(demo = false)
        state.trainingMode = TrainingMode.Gym
        state.gymGear.clear()
        state.gymGear.addAll(BakalBasicsEquipment)
        val pplLegs = DemoRoutines.first { it.name == "PPL — Legs (Gym 60m)" }
        val (adapted, swaps) = state.autoSwapMissingExercises(pplLegs)
        assertTrue(swaps.isNotEmpty())
        assertTrue(adapted.matches(TrainingMode.Gym, "No equipment", BakalBasicsEquipment), "Adapted routine must match BakalBasicsEquipment: $adapted")

        // Persistence & reset to original template
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(state.savedText()))
        assertEquals(adapted.exercises, restored.routines.first { it.name == "PPL — Legs (Gym 60m)" }.exercises)
        assertTrue(restored.resetRoutineToDefault("PPL — Legs (Gym 60m)"))

        // Live mid-workout swap preserves slot order and avoids duplicate exercises
        state.startWorkout(DemoRoutines.first { it.name == "Push Day" })
        val swapped = state.swapWorkoutExercise(0, "Dumbbell bench press")
        assertTrue(swapped)
        assertEquals("Dumbbell bench press", state.workoutExercises[0])
        assertFalse(state.swapWorkoutExercise(1, "Dumbbell bench press"))
    }

    @Test
    fun restSignalPrefillPreviousPersonalRecordsAndSaveSwapsWorkCleanly() {
        var now = 0L
        val s = PrototypeState(demo = false) { now }
        s.weightUnit = "kg"
        s.autoStartRest = false
        s.prefillPrevious = true

        // Preferences persist across save/restore (weighted + bodyweight rep PR checks)
        val push = DemoRoutines.first { it.name == "Push Day" }
        s.startWorkout(push)
        s.changeSet("Barbell bench press", 0) { it.copy(kg = "65", reps = "8", done = true) }
        assertTrue(s.saveWorkout())

        val homeWk = DemoRoutines.first { it.name == "Home Workout" }
        s.startWorkout(homeWk)
        s.changeSet("Push-up", 0) { it.copy(reps = "15", done = true) }
        assertTrue(s.saveWorkout())

        val restored = PrototypeState(demo = false) { now }
        assertTrue(restored.restoreText(s.savedText()))
        assertFalse(restored.autoStartRest)
        assertTrue(restored.prefillPrevious)

        // Pre-fill last working weight cleanly & detect weighted PR when exceeded
        restored.startWorkout(push)
        assertEquals("65", restored.rows("Barbell bench press").first().kg)
        assertFalse(restored.rows("Barbell bench press").first().done)

        // Warm-up set does NOT trigger PR; working set exceeding 65 kg DOES
        restored.changeSet("Barbell bench press", 0) { it.copy(kg = "70", kind = SetKind.WarmUp, done = true) }
        assertTrue(restored.detectPersonalRecords().isEmpty())
        restored.changeSet("Barbell bench press", 1) { it.copy(kg = "67.5", kind = SetKind.Working, done = true) }
        val weightedPrs = restored.detectPersonalRecords()
        assertTrue(weightedPrs.any { it.first == "Barbell bench press" && "67.5 kg PR" in it.second })

        // Rest timer completion fires restFinishedSignal once
        restored.startRest(30)
        assertEquals(0, restored.restFinishedSignal)
        now += 30_000L
        restored.refreshClocks()
        assertEquals(1, restored.restFinishedSignal)
        now += 5_000L
        restored.refreshClocks()
        assertEquals(1, restored.restFinishedSignal)

        // Saving swapped exercise order updates routine for future sessions
        assertFalse(restored.hasRoutineChanges())
        assertTrue(restored.swapWorkoutExercise(0, "Dumbbell bench press"))
        assertTrue(restored.hasRoutineChanges())
        assertTrue(restored.saveWorkoutOrderToRoutine())
        assertFalse(restored.hasRoutineChanges())
        assertEquals("Dumbbell bench press", restored.routines.first { it.name == "Push Day" }.exercises.first())

        // Bodyweight rep PR detection
        restored.startWorkout(homeWk)
        restored.changeSet("Push-up", 0) { it.copy(reps = "18", done = true) }
        val bwPrs = restored.detectPersonalRecords()
        assertTrue(bwPrs.any { it.first == "Push-up" && "18 reps PR" in it.second })
    }

    @Test
    fun lbWeightUnitConvertsPersistsAndDisplaysCleanlyAcrossWorkouts() {
        // Exact round-trip for common gym lb plates & dumbbells without decimal drift
        listOf("45", "135", "22.5", "225", "15").forEach { lbInput ->
            val storedKg = displayInputToKgText(lbInput, "lb")
            assertEquals(lbInput, kgTextToDisplay(storedKg, "lb"))
        }

        val s = PrototypeState(demo = false)
        assertEquals("lb", s.weightUnit)

        // Switching profile units preserves default lb workout weights while remaining independently toggleable
        s.updateUnits("Imperial")
        assertEquals("lb", s.weightUnit)
        s.updateUnits("Metric")
        assertEquals("lb", s.weightUnit)

        // Mixed preference: Metric body stats + lb gym plates
        s.weightUnit = "lb"
        val push = DemoRoutines.first { it.name == "Push Day" }
        s.startWorkout(push)
        val benchKgFor135Lb = displayInputToKgText("135", "lb")
        s.changeSet("Barbell bench press", 0) { it.copy(kg = benchKgFor135Lb, reps = "10", done = true) }
        assertTrue(s.saveWorkout())
        assertTrue("lb" in s.sessions.first().value, "Session summary should report lb volume: ${s.sessions.first().value}")
        assertEquals("lb", s.shareContent().metrics.first { it.label == "Volume" }.unit)

        // Persist weightUnit across save/restore & PR formatting in lb
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals("lb", restored.weightUnit)

        restored.startWorkout(push)
        val benchKgFor145Lb = displayInputToKgText("145", "lb")
        restored.changeSet("Barbell bench press", 0) { it.copy(kg = benchKgFor145Lb, reps = "8", done = true) }
        val prs = restored.detectPersonalRecords()
        assertTrue(prs.any { it.first == "Barbell bench press" && "145 lb PR" in it.second }, "Expected 145 lb PR, got $prs")
    }

    @Test
    fun highKneesAndAllNewAnimationsProduceValidJointsAndEquipment() {
        expectedNewNames.forEach { name ->
            val e = DemoExercises.first { it.name == name }
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { p ->
                val pose = poseFor(e, p)
                assertTrue(pose.hips.y >= 0.05f, "$name hips below ground at p=$p")
                assertTrue(pose.hands.all { it.y >= 0.04f }, "$name hands below ground at p=$p")
                assertTrue(pose.feet.all { it.y >= 0.04f }, "$name feet below ground at p=$p")
            }
        }
    }
}
