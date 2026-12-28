package com.example.tamo

import com.example.tamo.ui.*
import kotlin.test.*

class MuscleHighlightTest {
    @Test fun allCatalogExercisesHaveExplicitDisjointTargets() {
        DemoExercises.forEach { e->
            val targets=assertNotNull(muscleTargetsFor(e.name),e.name)
            assertTrue(targets.primary.isNotEmpty(),e.name)
            assertTrue(targets.primary.intersect(targets.supporting).isEmpty(),e.name)
        }
        assertNull(muscleTargetsFor("Custom curl"))
    }
    @Test fun isolationExercisesDoNotColorTheWrongSideOrTheWholeLimb() {
        assertEquals(setOf(Muscle.Quads),muscleTargetsFor("Leg extension")!!.primary)
        assertEquals(setOf(Muscle.Hamstrings),muscleTargetsFor("Seated leg curl")!!.primary)
        assertEquals(setOf(Muscle.Gastrocnemius),muscleTargetsFor("Standing calf raise")!!.primary)
        assertEquals(setOf(Muscle.Gastrocnemius),muscleTargetsFor("Seated leg curl")!!.supporting)
        assertFalse(Muscle.Soleus in muscleTargetsFor("Seated leg curl")!!.supporting)
        assertEquals(setOf(Muscle.Triceps),muscleTargetsFor("Triceps pushdown")!!.primary)
        assertEquals(setOf(Muscle.Triceps),muscleTargetsFor("Dumbbell overhead triceps extension")!!.primary)
        assertFalse(Muscle.Triceps in muscleTargetsFor("Dumbbell curl")!!.primary)
        assertEquals(setOf(Muscle.SideDelts),muscleTargetsFor("Dumbbell lateral raise")!!.primary)
        assertEquals(setOf(Muscle.ForearmFlexors),muscleTargetsFor("Dead hang")!!.primary)
        assertFalse(Muscle.Quads in muscleTargetsFor("Romanian deadlift")!!.primary)
    }
    @Test fun facePullAndCloseGripPressHaveTheirOwnEmphasis() {
        assertEquals(setOf(Muscle.RearDelts,Muscle.Rhomboids),muscleTargetsFor("Cable face pull")!!.primary)
        assertEquals(setOf(Muscle.Triceps),muscleTargetsFor("Close-grip barbell bench press")!!.primary)
        assertTrue(Muscle.Pectorals in muscleTargetsFor("Close-grip barbell bench press")!!.supporting)
        assertTrue(Muscle.Brachioradialis in muscleTargetsFor("Hammer curl")!!.primary)
        assertTrue(Muscle.Glutes in muscleTargetsFor("Glute bridge")!!.primary)
    }
    @Test fun chestFacesUpOnBenchesAndDownInPronePoses() {
        fun front(name:String)=anatomicalFront(DemoExercises.first{it.name==name},.5f)
        assertTrue(front("Barbell bench press").y>.9f)
        assertTrue(front("Incline dumbbell press").y>.8f)
        assertTrue(front("Glute bridge").y>.8f)
        assertTrue(front("Inverted row").y>.8f)
        assertTrue(front("Push-up").y<-.8f)
        assertTrue(front("Plank").y<-.8f)
    }
    @Test fun everyCatalogTargetHasCoverageOnBothSidesOfEveryBundledMesh() {
        val models = listOf(
            "male" to BakedBlenderAthleteStore.male,
            "female" to BakedBlenderAthleteStore.female,
            "male economy" to BakedBlenderAthleteStore.maleEcon,
            "female economy" to BakedBlenderAthleteStore.femaleEcon,
        )
        assertEquals(DemoExercises.map { it.name }.toSet(), ExerciseAnimationRegistry.all.map { it.name }.toSet())
        for ((name, model) in models) {
            for (face in model.tPart.indices) {
                assertTrue(model.tv0[face] in model.vx.indices && model.tv1[face] in model.vx.indices &&
                    model.tv2[face] in model.vx.indices, "$name has an invalid surface index")
            }
            val regions = Muscle.entries.associateWith { muscle ->
                model.vx.indices.filter { model.muscleMask.strength(muscle, it) >= 128 }
            }
            for (exercise in DemoExercises) {
                val selection = assertNotNull(athleteMuscleSelection(exercise, false), exercise.name)
                val targets = selection.targets.primary + selection.targets.supporting
                assertTrue((selection.leftOnly + selection.rightOnly).all { it in targets }, exercise.name)
                assertTrue(selection.leftOnly.intersect(selection.rightOnly).isEmpty(), exercise.name)
                for (muscle in targets) {
                    val vertices = regions.getValue(muscle)
                    assertTrue(vertices.count { model.vx[it] < 0f } >= 3, "$name / ${exercise.name} / left $muscle")
                    assertTrue(vertices.count { model.vx[it] > 0f } >= 3, "$name / ${exercise.name} / right $muscle")
                }
            }
        }
    }

    @Test fun materialCoverageStaysOnTheSameSkinnedSurfaceDuringALoop() {
        val exercises = listOf("Dumbbell shoulder press", "Incline dumbbell press", "One-arm dumbbell row",
            "Barbell squat", "Dumbbell Romanian deadlift", "Alternating knee hug")
        for (variant in ExerciseAthleteVariant.entries) for (economical in listOf(false, true)) {
            val asset = when {
                variant == ExerciseAthleteVariant.Male && economical -> BakedBlenderAthleteStore.maleEcon
                variant == ExerciseAthleteVariant.Male -> BakedBlenderAthleteStore.male
                economical -> BakedBlenderAthleteStore.femaleEcon
                else -> BakedBlenderAthleteStore.female
            }
            for (name in exercises) {
                val exercise = DemoExercises.first { it.name == name }
                for (phase in listOf(0f, .125f, .25f, .5f, .75f, .99f)) {
                    val sample = exerciseSample(exercise, phase)
                    fun frame(highlight: Boolean) = buildModel(exercise, sample.position, highlight,
                        cyclePhase = sample.cyclePhase, mirrored = sample.mirrored, economical = economical, athlete = variant)
                    val neutral = frame(false)
                    val colored = frame(true)
                    assertEquals(neutral.size, colored.size, name)
                    assertTrue(colored.any { it.muscle in muscleTargetsFor(name)!!.primary }, name)
                    for (i in neutral.indices) {
                        val face = colored[i]
                        val base = neutral[i]
                        assertEquals(base.vertices, face.vertices, name)
                        assertEquals(base.normals, face.normals, name)
                        if (i >= asset.tPart.size || !BlenderPart.canHighlight(asset.tPart[i].toInt())) {
                            assertEquals(base, face, "$name colored equipment, shoes or hair")
                        }
                    }
                }
            }
        }
    }

    @Test fun selectionFollowsTheRecipeSideAndCustomExercisesStayNeutralOnSwitch() {
        fun exercise(name: String) = DemoExercises.first { it.name == name }
        val row = exercise("One-arm dumbbell row")
        val lats = Muscle.Lats
        assertTrue(lats in athleteMuscleSelection(row, false)!!.leftOnly)
        assertTrue(lats in athleteMuscleSelection(row, true)!!.rightOnly)
        val left = buildModel(row, .75f, true)
        val right = buildModel(row, .75f, true, mirrored = true)
        val leftTarget = left.filter { it.muscle == lats }.flatMap { it.vertices }
        val rightTarget = right.filter { it.muscle == lats }.flatMap { it.vertices }
        assertTrue(leftTarget.isNotEmpty())
        assertEquals(leftTarget.map { it.reflected() }, rightTarget)
        val kneeHug = exercise("Alternating knee hug")
        assertFalse(exerciseSample(kneeHug, .25f).mirrored)
        assertTrue(exerciseSample(kneeHug, .75f).mirrored)
        assertTrue(Muscle.Glutes in athleteMuscleSelection(kneeHug, false)!!.leftOnly)
        val birdDog = athleteMuscleSelection(exercise("Bird dog"), false)!!
        assertTrue(Muscle.Glutes in birdDog.leftOnly)
        assertTrue(Muscle.FrontDelts in birdDog.rightOnly)
        val curl = exercise("Dumbbell curl")
        assertTrue(buildModel(curl, .5f, true).any { it.muscle == Muscle.Biceps })
        val custom = curl.copy(custom = true)
        assertEquals(buildModel(custom, .5f, false), buildModel(custom, .5f, true))
        assertEquals(left, buildModel(row, .75f, true))
    }
    @Test fun anteriorLegSurfaceFollowsHipFlexionWithoutFlipping() {
        val torso=V3(0f,1f,0f);val forward=V3(0f,0f,1f)
        assertTrue(limbAnterior(V3(0f,-1f,0f),torso,forward).z>.9f)
        assertTrue(limbAnterior(V3(0f,0f,1f),torso,forward).y>.9f)
        val deepSeat=limbAnterior(V3(0f,.7f,.7f).unit(),torso,forward)
        assertTrue(deepSeat.y>0f&&deepSeat.z<0f,"Quads must stay on top as the knees rise")
        assertTrue(limbAnterior(V3(0f,0f,-1f),V3(0f,0f,1f),V3(0f,1f,0f)).y>.9f,"Supine thighs face up")
    }
}
