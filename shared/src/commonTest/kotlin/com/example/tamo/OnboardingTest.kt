package com.example.tamo

import com.example.tamo.character.*
import com.example.tamo.ui.*
import kotlin.test.*

class OnboardingTest {
    @Test
    fun freshInstallRoutesFromSplashToWelcome() {
        val state = PrototypeState(demo = false)
        assertTrue(state.onboarding)
        assertFalse(state.setupCompleted)
        assertEquals(listOf(Route.Welcome), state.splashDestinationStack())
    }

    @Test
    fun incompleteOnboardingResumesAtSavedStep() {
        val state = PrototypeState(demo = false)
        state.onboardingStep = Route.Equipment.name
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(state.savedText()))
        assertEquals(
            listOf(Route.Welcome, Route.Personal, Route.Goals, Route.Equipment),
            restored.splashDestinationStack()
        )
    }

    @Test
    fun completedOnboardingRoutesDirectlyToHome() {
        val state = PrototypeState(demo = false)
        state.finishOnboarding()
        assertFalse(state.onboarding)
        assertTrue(state.setupCompleted)
        assertEquals("", state.onboardingStep)
        assertEquals(listOf(Route.Home), state.splashDestinationStack())
    }

    @Test
    fun profileValidationHandlesOptionalAndInvalidValues() {
        assertTrue(validateProfileInputs("Metric", "", "", "", "").isValid)
        assertTrue(validateProfileInputs("Metric", "25", "175", "70.5", "68").isValid)
        assertTrue(validateProfileInputs("Imperial", "25", "69", "155", "150").isValid)

        val badAge = validateProfileInputs("Metric", "8", "175", "70", "")
        assertFalse(badAge.isValid)
        assertTrue(badAge.ageError.isNotBlank())

        val badHeight = validateProfileInputs("Metric", "25", "30", "70", "")
        assertFalse(badHeight.isValid)
        assertTrue(badHeight.heightError.isNotBlank())

        val badWeight = validateProfileInputs("Imperial", "25", "69", "20", "150")
        assertFalse(badWeight.isValid)
        assertTrue(badWeight.weightError.isNotBlank())

        val badTarget = validateProfileInputs("Metric", "25", "175", "70", "500")
        assertFalse(badTarget.isValid)
        assertTrue(badTarget.targetWeightError.isNotBlank())
    }

    @Test
    fun onboardingPrefsRoundTripThroughStorage() {
        val state = PrototypeState(demo = false)
        state.name = "Alex"
        state.targetWeight = "65.0"
        state.activityLevel = "Very active"
        state.characterName = "Tamo Jr"
        state.preferredMinutes = 75
        state.workoutTypes.addAll(listOf("Strength", "Calisthenics"))
        state.restDays.addAll(listOf(4, 7))
        state.onboardingStep = Route.OnboardingPrefs.name

        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(state.savedText()))
        assertEquals("Alex", restored.name)
        assertEquals("65.0", restored.targetWeight)
        assertEquals("Very active", restored.activityLevel)
        assertEquals("Tamo Jr", restored.characterName)
        assertEquals(75, restored.preferredMinutes)
        assertEquals(listOf("Strength", "Calisthenics"), restored.workoutTypes.toList())
        assertEquals(listOf(4, 7), restored.restDays.toList())
        assertEquals(Route.OnboardingPrefs.name, restored.onboardingStep)
    }

    @Test
    fun rerunSetupCancelRestoresSnapshotAndConfirmPreservesProgress() {
        val state = PrototypeState(demo = false)
        val originalFinish = state.appearance.skin
        state.name = "Sam"
        state.level = 5
        state.xp = 140
        state.coins = 620
        state.owned.add("Signal tee")
        state.savedWorkouts.add(
            SavedWorkout("Push Day", 1800, "", mapOf("Push-up" to listOf(SetRow("0", "12", true))), "w1", 1000L, 0.0, 15)
        )
        state.finishOnboarding()

        state.beginRerunSetup()
        assertTrue(state.rerunSetup)
        state.name = "Changed"
        state.trainingMode = TrainingMode.Calisthenics
        state.appearance = state.appearance.copy(skin = CharacterTone.Cocoa)
        state.cancelRerunSetup()

        assertFalse(state.rerunSetup)
        assertEquals("Sam", state.name)
        assertEquals(TrainingMode.Gym, state.trainingMode)
        assertEquals(originalFinish, state.appearance.skin)

        state.beginRerunSetup()
        state.name = "Sam Updated"
        state.targetWeight = "68"
        state.weeklyTargets = WeeklyTargets(workouts = 5)
        state.finishOnboarding()

        assertFalse(state.rerunSetup)
        assertFalse(state.onboarding)
        assertEquals("Sam Updated", state.name)
        assertEquals("68", state.targetWeight)
        assertEquals(5, state.weeklyTargets.workouts)
        // Progress and history are preserved
        assertEquals(5, state.level)
        assertEquals(140, state.xp)
        assertEquals(620, state.coins)
        assertEquals(listOf("Signal tee"), state.owned.toList())
        assertEquals(1, state.savedWorkouts.size)
    }

    @Test
    fun splashAnimationCompletesRevealBeforeNavigationEvenForReturningUsers() {
        val returning = com.example.tamo.ui.splashAnimationConfig(reducedMotion = false, onboardingOrRerun = false)
        assertTrue(returning.markDurationMs > 0)
        assertTrue(returning.wordDurationMs > 0)
        assertTrue(returning.tagDurationMs > 0)
        assertTrue(returning.animationFinishMs >= returning.wordDelayMs + returning.wordDurationMs)
        assertTrue(returning.animationFinishMs >= returning.tagDelayMs + returning.tagDurationMs)
        assertTrue(returning.holdAfterCompleteMs > 0)
        assertTrue(returning.totalDurationMs >= returning.animationFinishMs + returning.holdAfterCompleteMs)

        val firstLaunch = com.example.tamo.ui.splashAnimationConfig(reducedMotion = false, onboardingOrRerun = true)
        assertTrue(firstLaunch.totalDurationMs >= firstLaunch.animationFinishMs + firstLaunch.holdAfterCompleteMs)
        assertTrue(firstLaunch.holdAfterCompleteMs >= returning.holdAfterCompleteMs)

        val reduced = com.example.tamo.ui.splashAnimationConfig(reducedMotion = true, onboardingOrRerun = false)
        assertEquals(0L, reduced.animationFinishMs)
        assertEquals(120L, reduced.totalDurationMs)
    }

    @Test
    fun onboardingStepsRequireCompleteProfileWorkoutTypesAndRestDays() {
        val state = PrototypeState(demo = false)
        val blankValidation = validateProfileInputs("Metric", "", "", "", "", requireAll = true)
        assertFalse(blankValidation.isValid)
        assertFalse(state.canContinueOnboardingStep(Route.Personal, blankValidation, true))

        // Filling stats without selecting Male/Female or name still blocks Personal step
        state.age = "24"
        state.height = "172"
        state.weight = "70"
        state.targetWeight = "68"
        val filledValidation = validateProfileInputs("Metric", state.age, state.height, state.weight, state.targetWeight, requireAll = true)
        assertTrue(filledValidation.isValid)
        assertFalse(state.canContinueOnboardingStep(Route.Personal, filledValidation, true))

        state.name = "Jay"
        assertFalse(state.canContinueOnboardingStep(Route.Personal, filledValidation, true))
        state.updateGender("Male")
        assertTrue(state.canContinueOnboardingStep(Route.Personal, filledValidation, true))

        // Equipment step requires at least 1 workout type and 1 rest day
        assertFalse(state.canContinueOnboardingStep(Route.Equipment, filledValidation, true))
        state.workoutTypes.add("Strength")
        assertFalse(state.canContinueOnboardingStep(Route.Equipment, filledValidation, true))
        state.restDays.add(7)
        assertTrue(state.canContinueOnboardingStep(Route.Equipment, filledValidation, true))
        assertFalse(state.canContinueOnboardingStep(Route.Equipment, filledValidation, false))
    }

    @Test
    fun startingRoutineReflectsExperienceAndWorkoutTypes() {
        val inter = PrototypeState(demo = false).apply {
            experience = "Intermediate"
            trainingMode = TrainingMode.Gym
            preferredMinutes = 45
            workoutTypes.add("Hypertrophy")
        }
        val picked = inter.startingRoutine()
        assertNotNull(picked)
        assertTrue(picked.effectiveDifficulty() in setOf("Intermediate", "Beginner"))
    }

    @Test
    fun finishOnboardingWithGymThreeDaysPlansGymMwfWorkoutsAndNeverHomeDumbbells() {
        val state = PrototypeState(demo = false).apply {
            name = "Jay"
            age = "24"
            height = "172"
            weight = "70"
            targetWeight = "72"
            updateGender("Male")
            trainingMode = TrainingMode.Gym
            gymGear.clear()
            gymGear.addAll(BakalBasicsEquipment)
            experience = "Beginner"
            goals.clear()
            goals.add("Build strength")
            workoutTypes.addAll(listOf("Strength", "Hypertrophy"))
            weeklyTargets = WeeklyTargets(workouts = 3)
            preferredMinutes = 30
            restDays.addAll(listOf(6, 7)) // Sat, Sun rest -> expects MWF
        }

        val suggested = assertNotNull(state.startingRoutine())
        assertFalse(suggested.isHomeOnlyTemplate(), "Gym suggestion should never pick home-only template: ${suggested.name}")

        state.finishOnboarding()

        assertEquals(listOf(1, 3, 5), state.scheduledWorkoutWeekdays())
        val workoutPlans = state.plans.filter { it.kind == PlanKind.Workout }
        val restPlans = state.plans.filter { it.kind == PlanKind.Rest }
        assertTrue(workoutPlans.size >= 3, "Expected at least 3 planned workouts, got ${workoutPlans.size}")
        assertTrue(restPlans.size >= 2, "Expected rest days scheduled, got ${restPlans.size}")
        assertTrue(workoutPlans.all { plan ->
            val r = state.routineForWorkout(plan.title)
            r != null && !r.isHomeOnlyTemplate() &&
                r.exercises.any { exName -> state.exercises.find { it.name == exName }?.equipment != "Bodyweight" }
        }, "All planned Gym workouts should use gym equipment and never bodyweight/home drills: ${workoutPlans.map { it.title }}")

        val homeCard = assertNotNull(state.homeWorkout())
        assertNotNull(homeCard.plan)
        assertFalse(homeCard.routine.isHomeOnlyTemplate())
    }

    @Test
    fun fiveWorkoutDaysRejectsTooManyRestDaysAndNeverOverlapsWorkoutsWithRestDays() {
        val state = PrototypeState(demo = false).apply {
            workoutTypes.add("Strength")
            weeklyTargets = WeeklyTargets(workouts = 5)
            preferredMinutes = 60
            restDays.addAll(listOf(1, 2, 4, 5, 6)) // 5 + 5 > 7
        }
        val dummyValidation = validateProfileInputs("Metric", "24", "172", "70", "72", requireAll = true)
        assertFalse(state.canContinueOnboardingStep(Route.Equipment, dummyValidation, true))

        // Even if called programmatically with excess rest days, workouts never overlap restDays
        assertTrue(state.scheduledWorkoutWeekdays().none { it in state.restDays })

        // Valid 5 workout + 2 rest days (Fri, Sat rest -> Mon, Tue, Wed, Thu, Sun workouts)
        state.restDays.clear()
        state.restDays.addAll(listOf(5, 6))
        assertTrue(state.canContinueOnboardingStep(Route.Equipment, dummyValidation, true))
        val scheduled = state.scheduledWorkoutWeekdays()
        assertEquals(listOf(1, 2, 3, 4, 7), scheduled)
        assertTrue(scheduled.none { it in state.restDays })

        state.finishOnboarding()
        assertEquals(5, state.plans.count { it.kind == PlanKind.Workout })
        assertEquals(2, state.plans.count { it.kind == PlanKind.Rest })
    }

    @Test
    fun customWeekAssignmentsDuringOnboardingPersistAndAutoFillRespectsEdits() {
        val state = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Gym
            workoutTypes.add("Strength")
            preferredMinutes = 60
            weeklyTargets = WeeklyTargets(workouts = 3)
            restDays.addAll(listOf(1, 6)) // Mon, Sat rest
            setupWeekAssignments[2] = "Pull Day"
            setupWeekAssignments[3] = "Leg Day"
            setupWeekAssignments[5] = "Push Day"
        }

        val resolved = state.resolvedSetupSchedule(registerCustom = false)
        assertEquals(setOf(2, 3, 5), resolved.keys)
        assertEquals("Pull Day", resolved[2]?.name)
        assertEquals("Leg Day", resolved[3]?.name)
        assertEquals("Push Day", resolved[5]?.name)

        state.finishOnboarding()
        assertTrue(state.setupWeekAssignments.isEmpty())

        val monday = weekStart(localDay())
        val monPlan = state.plans.find { it.day == monday }
        val tuePlan = state.plans.find { it.day == plusDays(monday, 1) }
        val wedPlan = state.plans.find { it.day == plusDays(monday, 2) }
        val thuPlan = state.plans.find { it.day == plusDays(monday, 3) }
        val friPlan = state.plans.find { it.day == plusDays(monday, 4) }
        val satPlan = state.plans.find { it.day == plusDays(monday, 5) }

        assertEquals(PlanKind.Rest, monPlan?.kind)
        assertEquals(PlanKind.Workout, tuePlan?.kind)
        assertEquals("Pull Day", tuePlan?.title)
        assertEquals(PlanKind.Workout, wedPlan?.kind)
        assertEquals("Leg Day", wedPlan?.title)
        assertNull(thuPlan)
        assertEquals(PlanKind.Workout, friPlan?.kind)
        assertEquals("Push Day", friPlan?.title)
        assertEquals(PlanKind.Rest, satPlan?.kind)

        // Rerun setup snapshot preserves and restores setupWeekAssignments on cancel
        state.beginRerunSetup()
        state.setupWeekAssignments[4] = "Upper Body Strength"
        assertEquals("Upper Body Strength", state.setupWeekAssignments[4])
        state.cancelRerunSetup()
        assertTrue(state.setupWeekAssignments.isEmpty())
    }

    @Test
    fun auditFixesPreserveCustomFourDaySplitPplRecoveryCustomExerciseMatchCoachUnitsAndFormCues() {
        // 1. 4-day Gym setup custom split (Gym Upper A, Lower A, Upper B, Lower B) persists cleanly into plans on finish
        val gym4 = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Gym
            workoutTypes.add("Strength")
            preferredMinutes = 20
            weeklyTargets = WeeklyTargets(workouts = 4)
            restDays.addAll(listOf(3, 6, 7))
        }
        val split4 = gym4.tailoredStarterSplit(4, registerCustom = false)
        listOf(1, 2, 4, 5).forEachIndexed { i, wd -> gym4.setupWeekAssignments[wd] = split4[i].name }
        gym4.finishOnboarding()
        val setupWeekMon = weekStart(localDay())
        val setupWeekDays = (0..6).map { plusDays(setupWeekMon, it) }.toSet()
        assertEquals(4, gym4.plans.count { it.kind == PlanKind.Workout && it.day in setupWeekDays })

        // 2. 6-day Gym PPL split avoids 3 consecutive chest/push days
        val gym6 = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Gym
            workoutTypes.add("Hypertrophy")
            preferredMinutes = 60
            weeklyTargets = WeeklyTargets(workouts = 6)
            restDays.add(7)
        }
        val split6 = gym6.tailoredStarterSplit(6, registerCustom = false)
        assertEquals(6, split6.size)
        // Verify day 5 & 6 aren't consecutive Push days
        assertFalse("Push" in split6[4].name && "Push" in split6[5].name)

        // 3. Routine.matches supports custom exercises when passed state.exercises
        val customEx = Exercise("Custom Cable Chop", "Core", "Cable", "Beginner", "12", "10", custom = true)
        gym4.exercises.add(customEx)
        val customRoutine = Routine("My Custom Chop", "Core", 20, listOf("Custom Cable Chop"))
        assertTrue(customRoutine.matches(TrainingMode.Gym, gym4.homeGear, gym4.gymGear.toSet(), gym4.exercises))

        // 4. Flat barbell bench cues mid-to-lower chest (sternum), deadlift prioritizes Erectors
        assertTrue(guideFor("Barbell bench press")?.steps?.any { "sternum" in it.lowercase() || "mid-to-lower chest" in it.lowercase() } == true)
        assertTrue(Muscle.Erectors in (muscleTargetsFor("Barbell deadlift")?.primary ?: emptySet()))

        // 5. e1RM and Rep PR detection
        val prState = PrototypeState(demo = false).apply {
            savedWorkouts.add(SavedWorkout("Day 1", 1800, "", mapOf("Barbell bench press" to listOf(SetRow("60", "5", true))), "w1", 1000L))
            workoutExercises.clear(); workoutExercises.add("Barbell bench press")
            sets["Barbell bench press"] = listOf(SetRow("60", "8", true))
        }
        assertTrue(prState.detectPersonalRecords().any { "Rep PR" in it.second || "Est. 1RM" in it.second })

        // 6. Coach fixes: glossary, knee pushups, and lb-to-kg set edit
        val coachState = PrototypeState(demo = false).apply {
            weightUnit = "lb"
            savedWorkouts.add(SavedWorkout("Push Day", 1800, "", mapOf("Barbell bench press" to listOf(SetRow("40", "10", true))), "w2", 2000L))
        }
        assertEquals("GLOSSARY", PersonalCoachEngine.converse(coachState, "What is hypertrophy?").tag)
        assertTrue(PersonalCoachEngine.converse(coachState, "Can I do pushups on my knees?").text.contains("Knee push-up"))
        PersonalCoachEngine.converse(coachState, "edit my last Barbell bench press set to 135 lbs")
        val editedKg = coachState.savedWorkouts.first().sets["Barbell bench press"]?.first()?.kg?.toDoubleOrNull() ?: 0.0
        assertTrue(editedKg in 60.0..62.0, "Expected ~61.2 kg after converting 135 lbs, got $editedKg")

        // 7. Optional targetWeight validates cleanly when blank, Rest day is honored by Coach, custom muscles map cleanly
        val optState = PrototypeState(demo = false).apply {
            name = "Alex"; age = "28"; height = "175"; weight = "72"; targetWeight = ""; gender = "Male"
        }
        val optValidation = validateProfileInputs("Metric", optState.age, optState.height, optState.weight, optState.targetWeight, requireAll = true)
        assertTrue(optState.canContinueOnboardingStep(Route.Personal, optValidation, true))

        optState.putPlan(PlannedSession(day = localDay(), kind = PlanKind.Rest, title = "Rest & recovery"))
        assertEquals("REST DAY", PersonalCoachEngine.recommend(optState).statusLabel)

        optState.exercises.add(Exercise("Custom Leg Curl", "Legs", "Machine", custom = true))
        optState.savedWorkouts.add(SavedWorkout("Legs", 1800, "", mapOf("Custom Leg Curl" to listOf(SetRow("20", "12", true))), "w-custom", epochMillis()))
        assertTrue((optState.detailedMuscleSetUnits("Week")["Quads"] ?: 0.0) >= 1.0)

        // 8. Default lifting weight unit is lb even for Metric profiles & next-week planner auto-fills cleanly
        val lbState = PrototypeState(demo = false)
        assertEquals("lb", lbState.weightUnit)
        lbState.updateUnits("Imperial")
        assertEquals("lb", lbState.weightUnit)
        lbState.updateUnits("Metric")
        assertEquals("lb", lbState.weightUnit)
        lbState.trainingMode = TrainingMode.Gym
        lbState.weeklyTargets = WeeklyTargets(workouts = 4)
        lbState.restDays.addAll(listOf(3, 6, 7))
        lbState.finishOnboarding()
        val nextWeek = plusDays(weekStart(localDay()), 7)
        lbState.ensurePersonalizedWeekPlan(nextWeek)
        assertEquals(4, lbState.plans.count { it.day >= nextWeek && it.day < plusDays(nextWeek, 7) && it.kind == PlanKind.Workout })
    }

    @Test
    fun gymTemplatesHaveBalancedExerciseCountsAndAccuratePushPullSplits() {
        val sparseExceptions = setOf("Gym Core", "Basic Core", "Quick workout")
        val strengthGymTemplates = DemoRoutines.filter { r ->
            r.minutes >= 25 &&
                r.name !in sparseExceptions &&
                !r.isHomeOnlyTemplate() &&
                !r.focus.startsWith("Warm-up", ignoreCase = true) &&
                !r.focus.startsWith("Cooldown", ignoreCase = true) &&
                r.name !in setOf("Calisthenics Pull", "Pull-up Preparation", "Calisthenics Push B") &&
                r.usesDedicatedGymGear(DemoExercises)
        }
        assertTrue(strengthGymTemplates.isNotEmpty())
        strengthGymTemplates.forEach { r ->
            assertTrue(r.exercises.size >= 4, "Expected >= 4 exercises for gym template '${r.name}', got ${r.exercises.size}: ${r.exercises}")
        }
        val legDay = DemoRoutines.first { it.name == "Leg Day" }
        assertFalse("Bodyweight squat" in legDay.exercises)
        assertTrue(legDay.exercises.size >= 5)
        assertTrue(DemoRoutines.first { it.name == "Pull Day" }.exercises.size >= 5)
        assertTrue(DemoRoutines.first { it.name == "Upper Body" }.exercises.size >= 5)
        assertTrue(DemoRoutines.first { it.name == "Lower Body" }.exercises.size >= 5)

        // Starting routine for Gym stays in real gym workouts (>= 4 exercises) across durations
        listOf(20, 30, 45, 60).forEach { mins ->
            val s = PrototypeState(demo = false).apply {
                trainingMode = TrainingMode.Gym
                experience = if (mins >= 45) "Intermediate" else "Beginner"
                preferredMinutes = mins
                gymGear.clear()
                gymGear.addAll(AllGymEquipment)
                workoutTypes.add("Strength")
            }
            val pick = assertNotNull(s.startingRoutine())
            assertTrue(pick.name != "Beginner Workout" && pick.name != "Basic Core", "Unexpected fallback '${pick.name}' for Gym $mins min")
            assertTrue(pick.exercises.size >= 4, "Expected >= 4 exercises for $mins min Gym starter, got ${pick.exercises.size} in ${pick.name}")
        }

        // Custom-generated 5-day Gym Push/Pull splits separate biceps/rear-delts vs triceps/presses
        val customGym = PrototypeState(demo = false).apply {
            trainingMode = TrainingMode.Gym
            experience = "Intermediate"
            preferredMinutes = 60
            weeklyTargets = WeeklyTargets(workouts = 5)
            restDays.addAll(listOf(6, 7))
            workoutTypes.add("Strength")
            gymGear.clear()
            gymGear.addAll(BakalBasicsEquipment + setOf("Squat rack", "Cable station", "Lat pulldown", "Low row", "Rope attachment"))
        }
        val split5 = customGym.tailoredStarterSplit(5, registerCustom = false)
        assertEquals(5, split5.size)
        val pushW = split5.filter { "Push" in it.name }
        val pullW = split5.filter { "Pull" in it.name }
        assertTrue(pushW.isNotEmpty() && pullW.isNotEmpty())
        pushW.forEach { r ->
            assertTrue(r.exercises.size >= 5, "Expected >= 5 exercises in ${r.name}")
            assertFalse(r.exercises.any { "curl" in it.lowercase() || "row" in it.lowercase() || "pulldown" in it.lowercase() }, "Pull movement leaked into ${r.name}: ${r.exercises}")
        }
        pullW.forEach { r ->
            assertTrue(r.exercises.size >= 5, "Expected >= 5 exercises in ${r.name}")
            assertFalse(r.exercises.any { "bench" in it.lowercase() || "shoulder press" in it.lowercase() || "tricep" in it.lowercase() || "pushdown" in it.lowercase() }, "Push movement leaked into ${r.name}: ${r.exercises}")
        }

        // Persisted legacy 3-exercise built-in templates auto-upgrade on restore while custom edits stay intact
        val legacySave = PrototypeState(demo = false).apply {
            routines.clear()
            routines.add(Routine("Pull Day", "Back / biceps", 40, listOf("Lat pulldown", "Seated cable row", "Dumbbell curl"), template = true))
            routines.add(Routine("Push Day", "Chest / shoulders / triceps", 45, listOf("Dumbbell bench press", "Incline dumbbell press"), template = true))
        }
        val migrated = PrototypeState(demo = false)
        assertTrue(migrated.restoreText(legacySave.savedText()))
        assertEquals(DemoRoutines.first { it.name == "Pull Day" }.exercises, migrated.routines.first { it.name == "Pull Day" }.exercises)
        assertEquals(listOf("Dumbbell bench press", "Incline dumbbell press"), migrated.routines.first { it.name == "Push Day" }.exercises)
    }
}
