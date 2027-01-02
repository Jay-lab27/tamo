package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CommonFitnessCatalogTest {
    @Test fun newCardioYogaAndPilatesEntriesAreSelectableAndHaveAuthoredMotion() {
        val expected=setOf(
            "Brisk walking","Running","Treadmill walking","Stationary cycling","Rowing machine","Elliptical trainer","Stair climber",
            "Child's pose","Downward-facing dog","Cobra pose","Warrior I","Warrior II","Triangle pose","Tree pose","Seated forward fold","Sphinx pose",
            "Pilates hundred","Pilates roll-up","Pilates single-leg stretch","Side-lying leg lift","Pilates swimming")
        assertEquals(expected,CommonFitnessEntries.map { it.exercise.name }.toSet())
        assertEquals(21,CommonFitnessEntries.size)
        for(entry in CommonFitnessEntries) {
            val e=entry.exercise
            assertTrue(DemoExercises.any { it.name==e.name },"${e.name} is in the app exercise list")
            assertNotNull(guideFor(e.name),"${e.name} has a guide")
            assertNotNull(muscleTargetsFor(e.name),"${e.name} has targets")
            val spec=assertNotNull(e.animationSpec(),"${e.name} has a video animation recipe")
            assertEquals(entry.guide.movement,spec.movement,e.name)
            var previous:BodyPose?=null
            for(i in 0..32) {
                val sample=exerciseSample(e,i/32f)
                val pose=poseFor(e,sample.position,sample.cyclePhase)
                val points=listOf(pose.hips,pose.shoulders,pose.head)+pose.elbows+pose.hands+pose.knees+pose.feet
                assertTrue(points.all { it.x.isFinite()&&it.y.isFinite()&&it.z.isFinite() },"${e.name} has finite joints at $i")
                previous?.let { old ->
                    val before=listOf(old.hips,old.shoulders,old.head)+old.elbows+old.hands+old.knees+old.feet
                    assertTrue(before.zip(points).all { (a,b)->(b-a).length()<.45f },"${e.name} has no abrupt joint jump at $i")
                }
                previous=pose
            }
            val first=poseFor(e,exerciseSample(e,0f).position,exerciseSample(e,0f).cyclePhase)
            val lastSample=exerciseSample(e,1f)
            val last=poseFor(e,lastSample.position,lastSample.cyclePhase)
            val firstPoints=listOf(first.hips,first.shoulders,first.head)+first.elbows+first.hands+first.knees+first.feet
            val lastPoints=listOf(last.hips,last.shoulders,last.head)+last.elbows+last.hands+last.knees+last.feet
            assertTrue(firstPoints.zip(lastPoints).all { (a,b)->(b-a).length()<.001f },"${e.name} closes its loop")
        }
    }

    @Test fun modesEquipmentAndRoutinesExposeTheNewCategories() {
        for(name in listOf("Brisk walking","Running","Warrior II","Tree pose","Pilates hundred")) {
            val e=DemoExercises.first { it.name==name }
            assertTrue(e.matches(TrainingMode.Home,"No equipment"),"$name is available for a home workout")
            assertTrue(e.matches(TrainingMode.Calisthenics,"No equipment"),"$name is available for calisthenics")
        }
        for((name,gear) in listOf("Treadmill walking" to "Treadmill","Stationary cycling" to "Stationary bike",
                "Rowing machine" to "Rowing machine","Elliptical trainer" to "Elliptical trainer","Stair climber" to "Stair climber")) {
            val e=DemoExercises.first { it.name==name }
            assertTrue(e.matches(TrainingMode.Gym,"No equipment"),"$name is available in a fully equipped gym")
            assertTrue(e.matches(TrainingMode.Home,gear),"$name is available at home when its machine is selected")
            assertTrue(!e.matches(TrainingMode.Home,"No equipment"),"$name stays filtered without the machine")
        }
        for(name in listOf("Cardio Starter","Mobility & Yoga Flow","Pilates Core Flow","Gym Cardio Circuit")) {
            val routine=DemoRoutines.first { it.name==name }
            assertTrue(routine.exercises.all { target -> DemoExercises.any { it.name==target } },"$name only references app exercises")
            assertTrue(routine.matches(TrainingMode.Gym,"No equipment"),"$name works in a fully equipped gym")
        }
    }
}
