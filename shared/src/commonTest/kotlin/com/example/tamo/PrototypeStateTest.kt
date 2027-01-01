package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class PrototypeStateTest {
    @Test fun unfinishedSetsDoNotCountTowardsVolume() {
        val s=PrototypeState()
        s.sets["Bench"]=listOf(SetRow("40","10",true),SetRow("100","10",false),SetRow("45","8",true))
        assertEquals(760,s.volume)
        assertEquals(2,s.completedSets)
    }
    @Test fun startingSessionClearsThePreviousSessionWithoutChangingTheProfile() {
        val s=PrototypeState()
        s.sets["Old"]=listOf(SetRow("10","10",true));s.sessionSeconds=800;s.workoutSaved=true
        s.startWorkout(DemoRoutines[1])
        assertEquals("Pull Day",s.workoutName);assertTrue(s.sets.isEmpty());assertEquals(0,s.sessionSeconds)
        assertFalse(s.workoutSaved);assertEquals("Jayriec",s.name);assertEquals(1250,s.coins)
    }
    @Test fun changingOneSetPreservesTheOtherRows() {
        val s=PrototypeState();val before=s.rows("Push-up")
        s.changeSet("Push-up",1){it.copy(reps="20",done=true)}
        assertEquals(before[0],s.rows("Push-up")[0]);assertEquals("20",s.rows("Push-up")[1].reps)
        assertEquals(1,s.completedSets)
    }
    @Test fun coinsAreOnlyGrantedWhenCrossingALevel() {
        val s=PrototypeState();s.earn(30)
        assertEquals(8,s.level);assertEquals(410,s.xp);assertEquals(1250,s.coins);assertEquals(6100,s.xpTarget)
        s.earn(5700);assertEquals(9,s.level);assertEquals(10,s.xp);assertEquals(1350,s.coins)
    }
    @Test fun companionXpScalesProgressivelyFrom500And1000() {
        assertEquals(500, PrototypeState.companionXpForLevel(1))
        assertEquals(1000, PrototypeState.companionXpForLevel(2))
        assertEquals(1600, PrototypeState.companionXpForLevel(3))
        var prev = 0
        var prevStep = 0
        for (lvl in 1..30) {
            val req = PrototypeState.companionXpForLevel(lvl)
            assertTrue(req > prev, "Level $lvl requirement ($req) must exceed Level ${lvl - 1} ($prev)")
            if (lvl >= 2) {
                val step = req - prev
                assertTrue(step > prevStep, "Level $lvl delta ($step) must strictly increase (prev=$prevStep)")
                prevStep = step
            }
            prev = req
        }
    }
    @Test fun customRoutineSetsCarryIntoTheWorkout() {
        val s=PrototypeState()
        s.startWorkout(Routine("Custom","Core",15,listOf("Push-up"),setCount=4,repetitions=15))
        assertEquals(4,s.rows("Push-up").size)
        assertTrue(s.rows("Push-up").all{it.reps=="15"})
    }
    @Test fun measurementUnitChangesConvertTheCurrentProfile() {
        val s=PrototypeState();s.updateUnits("Imperial")
        assertEquals("Imperial",s.units)
        assertTrue((s.weight.toDouble()-151.0).let{it>-1&&it<1})
        s.updateUnits("Metric")
        assertTrue((s.height.toDouble()-172.0).let{it>-.5&&it<.5})
    }
    @Test fun everyTemplateUsesAnAvailableExercise() {
        DemoRoutines.forEach { r -> r.exercises.forEach { name -> assertTrue(DemoExercises.any{it.name==name},"Missing asset/content for $name") } }
    }
    @Test fun calorieBurnEstimatesUseWeightDurationAndSteps() {
        val s = PrototypeState(false)
        s.weight = "70"
        val run = SavedActivity("r1", "Running", 1800, 5.0, "", 1000L, 30)
        assertTrue(run.estimatedKcal(s.bodyWeightKg()) > 250)
        val workout = SavedWorkout("Push", 1800, "", emptyMap(), "w1", 1000L, 1200.0, 20)
        assertTrue(workout.estimatedKcal(s.bodyWeightKg()) > 100)
        assertEquals(40, s.estimatedKcal("Week", stepsToday = 1000))
    }
    @Test fun companionStatAllocationPersistsAndResetsCleanly() {
        val s = PrototypeState(false)
        assertEquals(1, s.level)
        assertEquals(0, s.unspentStatPoints)
        assertFalse(s.allocateStat(CompanionStat.Strength))

        s.earn(500) // Level 1 -> Level 2 (+3 stat points)
        assertEquals(2, s.level)
        assertEquals(0, s.xp)
        assertEquals(1000, s.xpTarget)
        assertEquals(3, s.unspentStatPoints)
        assertTrue(s.allocateStat(CompanionStat.Strength))
        assertTrue(s.allocateStat(CompanionStat.Speed))
        assertEquals(1, s.unspentStatPoints)
        assertEquals(6, s.companionStats.strength)
        assertEquals(6, s.companionStats.speed)

        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals(6, restored.companionStats.strength)
        assertEquals(6, restored.companionStats.speed)
        assertEquals(1, restored.unspentStatPoints)

        restored.resetCompanionStats()
        assertEquals(5, restored.companionStats.strength)
        assertEquals(3, restored.unspentStatPoints)
    }
    @Test fun stepGoalsPrivacyTogglesAndPhotoLabelsPersistAcrossRestart() {
        val s = PrototypeState(false)
        s.dailyStepGoal = 12000
        s.addManualSteps(2500)
        s.separateWarmups = false
        s.hideRouteEnds = false
        s.photoPrivate = false
        s.photos.add(0, "Progress · 23 Dec 2026 · 08:21")
        s.photos.add(1, "Progress · 22 Dec 2026 · 19:05")

        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals(12000, restored.dailyStepGoal)
        assertEquals(2500, restored.manualStepsToday)
        assertFalse(restored.separateWarmups)
        assertFalse(restored.hideRouteEnds)
        assertFalse(restored.photoPrivate)
        assertEquals(
            listOf("Progress · 23 Dec 2026 · 08:21", "Progress · 22 Dec 2026 · 19:05"),
            restored.photos.toList()
        )
        assertNotEquals(
            photoFileNameForLabel("Progress · 23 Dec 2026 · 08:21"),
            photoFileNameForLabel("Progress · 22 Dec 2026 · 19:05")
        )
        assertFalse('/' in photoFileNameForLabel("a/b:c"))
    }
}
