package com.example.tamo

import com.example.tamo.ui.*
import java.io.File
import kotlin.math.abs
import kotlin.test.*

/** Exports the whole catalog for review. Mechanical sampling does not certify technique. */
class CatalogChecklistTest {
    @Test fun exportNewCameraBounds() {
        val rows = AdditionalExerciseEntries.map { entry ->
            val bounds = calculateModelBounds(entry.exercise)
            val v = listOf(bounds.minimum.x, bounds.minimum.y, bounds.minimum.z,
                bounds.maximum.x, bounds.maximum.y, bounds.maximum.z)
            entry.exercise.name + "\t" + v.joinToString("\t")
        }
        File("build/reports/exercise-catalog").apply { mkdirs() }
            .resolve("new-camera-bounds.tsv").writeText(rows.joinToString("\n"))
    }
    @Test fun economicalMeshRetainsAllTargetMuscles() {
        val missing = mutableListOf<String>()
        for (exercise in DemoExercises) {
            val targets = assertNotNull(muscleTargetsFor(exercise.name), exercise.name)
            val faces = buildModel(exercise, 0f, true, economical = true)
            for (muscle in targets.primary + targets.supporting) {
                if (faces.none { it.muscle == muscle }) missing += "${exercise.name}: ${muscle.label}"
            }
        }
        assertTrue(missing.isEmpty(), missing.joinToString())
    }

    @Test fun exportChecklist() {
        val rows = mutableListOf("id\texercise\tpurpose\tprimary\tsecondary\tmovement\tequipment\ttraining_modes\tdifficulty\tanimation\tmaximum_bone_error_m\tmaximum_step_m\tvisual_quality\tvariation_needed")
        for (exercise in DemoExercises) {
            val guide = assertNotNull(guideFor(exercise.name), exercise.name)
            val targets = assertNotNull(muscleTargetsFor(exercise.name), exercise.name)
            val spec = assertNotNull(exercise.animationSpec(), exercise.name)
            var error = 0f
            for (phase in 0..16) {
                val sample = exerciseSample(exercise, phase / 16f)
                val pose = poseFor(exercise, sample.position, sample.cyclePhase)
                error = maxOf(error, abs((pose.shoulders-pose.hips).length()-.51f))
                for (i in 0..1) {
                    error = maxOf(error, abs((pose.elbows[i]-pose.shoulder(i)).length()-.30f),
                        abs((pose.hands[i]-pose.elbows[i]).length()-.29f),
                        abs((pose.feet[i]-pose.knees[i]).length()-.45f))
                }
            }
            var step = 0f
            var previous: BodyPose? = null
            for (frame in 0..720) {
                val sample = exerciseSample(exercise, frame / 720f)
                val raw = poseFor(exercise, sample.position, sample.cyclePhase)
                val pose = if (sample.mirrored) raw.reflected() else raw
                previous?.let { old ->
                    val a = listOf(old.hips, old.shoulders, old.head) + old.elbows + old.hands + old.knees + old.feet
                    val b = listOf(pose.hips, pose.shoulders, pose.head) + pose.elbows + pose.hands + pose.knees + pose.feet
                    step = maxOf(step, a.zip(b).maxOf { (x, y) -> (x-y).length() })
                }
                previous = pose
            }
            val modes = buildList {
                if (exercise.matches(TrainingMode.Gym, "No equipment")) add("Gym")
                if (HomeEquipmentChoices.any { exercise.matches(TrainingMode.Home, it) }) add("Home")
                if (exercise.matches(TrainingMode.Calisthenics, "No equipment")) add("Calisthenics")
            }
            rows += listOf(spec.id, exercise.name, exercise.purpose().name, targets.primary.joinToString { it.label },
                targets.supporting.joinToString { it.label }, guide.movement.name,
                exercise.requiredGymEquipment().joinToString().ifEmpty { "None" }, modes.joinToString(), exercise.difficulty,
                spec.motion.name, error, step, "Visual review pending", "Review individually").joinToString("\t")
        }
        File("build/reports/exercise-catalog").apply { mkdirs() }
            .resolve("catalog-checklist.tsv").writeText(rows.joinToString("\n"))
        assertEquals(DemoExercises.size + 1, rows.size)
    }
}
