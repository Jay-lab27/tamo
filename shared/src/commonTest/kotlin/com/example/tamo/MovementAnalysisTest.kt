package com.example.tamo

import com.example.tamo.ui.*
import kotlin.math.*
import kotlin.test.*

class MovementAnalysisTest {
    private val squat = DemoExercises.first { it.name == "Bodyweight squat" }
    private fun frame(index: Int, confidence: Float = .95f): PoseFrame {
        val a = (127.5 + 42.5 * cos(index * PI / 10)) * PI / 180
        val points = mutableMapOf<Joint, PosePoint>()
        fun side(x: Float, shoulder: Joint, hip: Joint, knee: Joint, ankle: Joint) {
            points[shoulder] = PosePoint(x, -1f, confidence)
            points[hip] = PosePoint(x, 0f, confidence)
            points[knee] = PosePoint(x, 1f, confidence)
            points[ankle] = PosePoint(x + sin(a).toFloat(), 1f - cos(a).toFloat(), confidence)
        }
        side(0f, Joint.LeftShoulder, Joint.LeftHip, Joint.LeftKnee, Joint.LeftAnkle)
        side(2f, Joint.RightShoulder, Joint.RightHip, Joint.RightKnee, Joint.RightAnkle)
        return PoseFrame(index * 100L, points)
    }
    @Test fun analyzesTemporalMovementAndRejectsPoorVisibility() {
        val report = MovementAnalysis.analyze(squat, 2, (0..20).map { frame(it) }, CameraView.Side)
        assertEquals(1, report.repetitions)
        assertNotNull(report.score)
        assertTrue(report.findings.any { it.label == "Knee range" })
        val poor = MovementAnalysis.analyze(squat, 2, (0..20).map { frame(it, .3f) }, CameraView.Side)
        assertNull(poor.score)
        assertNotNull(poor.limited)
        assertNull(MovementAnalysis.analyze(squat, 0, (0..20).map { frame(it) }, CameraView.Front).score)
        assertNull(MovementAnalysis.analyze(squat, 0, List(20) { frame(0).copy(timeMs = it * 100L) }, CameraView.Side).score)
    }
    @Test fun newEntriesHaveUniqueRecipesAndRespectEquipment() {
        assertEquals(26, AdditionalExerciseEntries.size)
        for (entry in AdditionalExerciseEntries) {
            val e = entry.exercise
            assertNotNull(guideFor(e.name), e.name)
            assertNotNull(muscleTargetsFor(e.name), e.name)
            assertNotNull(e.animationSpec(), e.name)
            assertTrue(e.matches(TrainingMode.Gym, "No equipment"), e.name)
            if (entry.required.any { it !in homeEquipment("No equipment") })
                assertFalse(e.matches(TrainingMode.Home, "No equipment"), e.name)
        }
        val band = DemoExercises.first { it.name == "Band face pull" }
        assertFalse(band.matches(TrainingMode.Home, "Resistance bands"))
        assertTrue(band.matches(TrainingMode.Home, "Bands + secure anchor"))
        assertFalse(band.matches(TrainingMode.Calisthenics, "No equipment"))
    }
    @Test fun reportsRoundTripWithWorkoutHistory() {
        val state = PrototypeState(demo = false)
        val report = MovementAnalysis.analyze(squat, 0, (0..20).map { frame(it) }, CameraView.Side)
        state.savedWorkouts.add(SavedWorkout("Test", 60, "", mapOf(squat.name to listOf(SetRow("0", "10", true))),
            "form-test", 100L, 0.0, 0, listOf(report)))
        val restored = PrototypeState(demo = false)
        assertTrue(restored.restoreText(state.savedText()))
        assertEquals(listOf(report), restored.savedWorkouts.first().formReports)
    }
    @Test fun curlsUseBilateralTimingOnlyWhenBothArmsAreVisible() {
        val curl = DemoExercises.first { it.name == "Dumbbell curl" }
        fun curlFrame(i: Int, rightVisible: Boolean): PoseFrame {
            val a = (125 + 45 * cos(i * PI / 10)) * PI / 180
            fun point(x: Double, y: Double, confidence: Float = .95f) = PosePoint(x.toFloat(), y.toFloat(), confidence)
            val points = mapOf(
                Joint.LeftShoulder to point(0.0, -1.0), Joint.LeftElbow to point(0.0, 0.0),
                Joint.LeftWrist to point(sin(a), -cos(a)), Joint.LeftHip to point(0.0, 1.0),
                Joint.RightShoulder to point(2.0, -1.0, if (rightVisible) .95f else .1f),
                Joint.RightElbow to point(2.0, 0.0, if (rightVisible) .95f else .1f),
                Joint.RightWrist to point(2.0 + sin(a), -cos(a), if (rightVisible) .95f else .1f))
            return PoseFrame(i * 100L, points)
        }
        val visible = MovementAnalysis.analyze(curl, 0, (0..20).map { curlFrame(it, true) }, CameraView.Front)
        assertNotNull(visible.score)
        assertTrue(visible.findings.any { it.label == "Left–right elbow timing" })
        val occluded = MovementAnalysis.analyze(curl, 0, (0..20).map { curlFrame(it, false) }, CameraView.Front)
        assertNotNull(occluded.score)
        assertFalse(occluded.findings.any { it.label == "Left–right elbow timing" })
    }
}
