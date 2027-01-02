package com.example.tamo

import com.example.tamo.ui.*
import java.awt.Color
import java.awt.Font
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.*
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Exhaustive frame-by-frame biomechanical, contact, clearance, and depth-tested visual audit
 * across all 432 exercises for both Female and Male athletes.
 */
class FormAuditReviewTest {

    private fun renderDepth(
        e: Exercise,
        sample: ExerciseSample,
        angle: Float,
        athlete: ExerciseAthleteVariant,
        size: Int = 220,
    ): BufferedImage {
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.color = Color(238, 238, 238)
        g.fillRect(0, 0, size, size)
        val projected = projectModel(
            e,
            sample.position,
            angle,
            highlight = true,
            width = size.toFloat(),
            height = size.toFloat(),
            anatomyOnly = false,
            mirrored = sample.mirrored,
            cyclePhase = sample.cyclePhase,
            economical = false,
            athlete = athlete,
            depthTest = true,
        )
        val pixels = ExerciseDepthRaster(size, size).rasterize(projected)
        val layer = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        layer.setRGB(0, 0, size, size, pixels, 0, size)
        g.drawImage(layer, 0, 0, null)
        g.dispose()
        return image
    }

    @Test
    fun auditAll156ExercisesAndGenerateDepthTestedReviewSheets() {
        val outDir = File("build/reports/form-review").apply { mkdirs() }
        val rows = mutableListOf(
            "exercise\tmovement\tequipment\tmotion\tfemale_body_min_y\tfemale_all_min_y\tmale_body_min_y\tmale_all_min_y\tecon_min_y\tmin_elbow\tmax_elbow\tmin_knee\tmax_knee\tmin_hand_dist\tmax_tri_stretch\tissue_flags\twarnings"
        )
        val allIssues = mutableListOf<String>()
        val allWarnings = mutableListOf<String>()

        val (femRestEdges, malRestEdges) = listOf(BakedBlenderAthleteStore.female, BakedBlenderAthleteStore.male).map { m ->
            FloatArray(m.tv0.size) { fi ->
                val ids = intArrayOf(m.tv0[fi], m.tv1[fi], m.tv2[fi])
                fun rv(k: Int) = V3(m.vx[ids[k]], m.vy[ids[k]], m.vz[ids[k]])
                maxOf((rv(0) - rv(1)).length(), (rv(1) - rv(2)).length(), (rv(2) - rv(0)).length())
            }
        }
        val asymMovements = setOf(
            Movement.Lunge, Movement.ForwardLunge, Movement.SplitSquat, Movement.StepUp,
            Movement.SidePlank, Movement.DeadBug, Movement.BirdDog, Movement.AnkleRock,
            Movement.CalfStretch, Movement.HipFlexorStretch, Movement.ChestStretch, Movement.ArmSwing,
            Movement.KneeHug, Movement.LegSwing, Movement.SingleCalf, Movement.QuadStretch,
            Movement.LateralLunge, Movement.MountainClimber, Movement.BicycleCrunch, Movement.RussianTwist,
            Movement.DonkeyKick, Movement.FireHydrant, Movement.LateralBandWalk, Movement.PallofPress,
            Movement.FlutterKicks, Movement.HighKnees, Movement.Carry, Movement.Burpee,
        )

        for (e in DemoExercises) {
            val spec = e.animationSpec()!!
            val nFemTris = BakedBlenderAthleteStore.female.tv0.size
            val nMalTris = BakedBlenderAthleteStore.male.tv0.size

            var fBodyMinY = Float.POSITIVE_INFINITY
            var fAllMinY = Float.POSITIVE_INFINITY
            var mBodyMinY = Float.POSITIVE_INFINITY
            var mAllMinY = Float.POSITIVE_INFINITY
            var econMinY = Float.POSITIVE_INFINITY
            var minElbow = 180f; var maxElbow = 0f
            var minKnee = 180f; var maxKnee = 0f
            var minHandDist = Float.POSITIVE_INFINITY
            var minHandY = Float.POSITIVE_INFINITY; var maxHandY = Float.NEGATIVE_INFINITY
            var maxTriStretch = 1f
            var maxMotionDelta = 0f
            var basePoints: List<V3>? = null
            val issues = mutableSetOf<String>()
            val warnings = mutableSetOf<String>()

            for (step in 0..16) {
                val t = step / 16f
                val sample = exerciseSample(e, t)
                val raw = poseFor(e, sample.position, sample.cyclePhase)
                val pose = if (sample.mirrored) raw.reflected() else raw
                val pts = pose.hands + pose.elbows + pose.knees + pose.feet + listOf(pose.hips, pose.shoulders)
                if (e.name == "Wall tibialis raise") {
                    // The toe moves around the ankle while the body stays supported.
                    maxMotionDelta = max(maxMotionDelta, abs(pose.footPitch?.firstOrNull() ?: 0f) * .22f)
                }
                if (basePoints == null) basePoints = pts else {
                    for (pi in pts.indices) maxMotionDelta = max(maxMotionDelta, (pts[pi] - basePoints[pi]).length())
                }

                // Bone segment length distortion check
                val spineLen = (pose.shoulders - pose.hips).length()
                if (spineLen < .48f || spineLen > .54f) issues += "Spine length=${"%.3f".format(spineLen)}m at t=$t"
                val headLen = (pose.head - pose.shoulders).length()
                if ((headLen < .21f || headLen > .27f) && spec.movement !in setOf(Movement.Bridge, Movement.ReverseCrunch, Movement.DeadBug, Movement.HollowHold, Movement.SlidingCurl)) {
                    issues += "Head length=${"%.3f".format(headLen)}m at t=$t"
                }
                for (limb in 0..1) {
                    val ua = (pose.elbows[limb] - pose.shoulder(limb)).length()
                    val fa = (pose.hands[limb] - pose.elbows[limb]).length()
                    val th = (pose.knees[limb] - (pose.hips + pose.right * (if (limb == 0) -pose.hipWidth else pose.hipWidth))).length()
                    val sh = (pose.feet[limb] - pose.knees[limb]).length()
                    if (ua < .18f || ua > .315f) issues += "UpperArm[$limb] length=${"%.3f".format(ua)}m at t=$t"
                    if (fa < .17f || fa > .305f) issues += "Forearm[$limb] length=${"%.3f".format(fa)}m at t=$t"
                    if (th < .42f || th > .465f) issues += "Thigh[$limb] length=${"%.3f".format(th)}m at t=$t"
                    if (sh < .41f || sh > .465f) issues += "Shin[$limb] length=${"%.3f".format(sh)}m at t=$t"
                }
                if (!e.unilateral() && !spec.alternating && spec.movement !in asymMovements && e.name !in setOf("Negative pull-up", "Band-assisted pull-up")) {
                    if (abs(pose.hands[0].y - pose.hands[1].y) > .025f || abs(pose.feet[0].y - pose.feet[1].y) > .025f) {
                        issues += "Bilateral L/R asymmetry at t=$t"
                    }
                }

                fun degBetween(a: V3, pivot: V3, b: V3): Float {
                    val u = (a - pivot).unit()
                    val v = (b - pivot).unit()
                    return (acos(u.dot(v).coerceIn(-1f, 1f)) * 180.0 / PI).toFloat()
                }
                for (limb in 0..1) {
                    val eDeg = degBetween(pose.shoulder(limb), pose.elbows[limb], pose.hands[limb])
                    val kDeg = degBetween(pose.hips + pose.right * (if (limb == 0) -.15f else .15f), pose.knees[limb], pose.feet[limb])
                    minElbow = min(minElbow, eDeg); maxElbow = max(maxElbow, eDeg)
                    minKnee = min(minKnee, kDeg); maxKnee = max(maxKnee, kDeg)
                }
                minHandDist = min(minHandDist, (pose.hands[0] - pose.hands[1]).length())
                pose.hands.forEach { h -> minHandY = min(minHandY, h.y); maxHandY = max(maxHandY, h.y) }

                for (variant in listOf(ExerciseAthleteVariant.Female, ExerciseAthleteVariant.Male)) for (economical in listOf(false, true)) {
                    if (economical && step % 4 != 0) continue
                    val mesh = when (variant) {
                        ExerciseAthleteVariant.Female -> if (economical) BakedBlenderAthleteStore.femaleEcon else BakedBlenderAthleteStore.female
                        ExerciseAthleteVariant.Male -> if (economical) BakedBlenderAthleteStore.maleEcon else BakedBlenderAthleteStore.male
                    }
                    val faces = buildModel(
                        e, sample.position, highlight = false,
                        cyclePhase = sample.cyclePhase, mirrored = sample.mirrored,
                        economical = economical, athlete = variant,
                    )
                    val bodyLimit = mesh.tv0.size
                    var stepBodyMinY = Float.POSITIVE_INFINITY
                    var stepAllMinY = Float.POSITIVE_INFINITY
                    for (fi in faces.indices) {
                        for (v in faces[fi].vertices) {
                            if (v.y < stepAllMinY) stepAllMinY = v.y
                            if (fi < bodyLimit && v.y < stepBodyMinY) stepBodyMinY = v.y
                        }
                    }
                    if (economical) {
                        econMinY = min(econMinY, min(stepBodyMinY, stepAllMinY))
                        if (stepBodyMinY < -0.005f) issues += "$variant econ body below floor minY=${"%.4f".format(stepBodyMinY)} at t=$t"
                        if (stepAllMinY < -0.005f) issues += "$variant econ eq below floor minY=${"%.4f".format(stepAllMinY)} at t=$t"
                        continue
                    }
                    if (stepBodyMinY < -0.005f) {
                        val bad = (0 until bodyLimit).filter { fi -> faces[fi].vertices.any { it.y < -0.005f } }
                        val lowestIdx = bad.minBy { fi -> faces[fi].vertices.minOf { it.y } }
                        val v0 = mesh.tv0[lowestIdx]
                        issues += "$variant lowVert(part=${mesh.tPart[lowestIdx]},bone=${mesh.vb0[v0]}/${mesh.vb1[v0]},t=${"%.2f".format(t)},y=${"%.4f".format(stepBodyMinY)})"
                    }
                    if (variant == ExerciseAthleteVariant.Female) {
                        fBodyMinY = min(fBodyMinY, stepBodyMinY)
                        fAllMinY = min(fAllMinY, stepAllMinY)
                    } else {
                        mBodyMinY = min(mBodyMinY, stepBodyMinY)
                        mAllMinY = min(mAllMinY, stepAllMinY)
                    }

                    // Check skin/clothing triangle stretch across entire body at sampled frames
                    if (step % 4 == 0) {
                        val restEdges = if (variant == ExerciseAthleteVariant.Female) femRestEdges else malRestEdges
                        var stepStretch = 1f
                        for (fi in 0 until bodyLimit) {
                            if (mesh.tPart[fi].toInt() > 6) continue
                            val base = restEdges[fi]
                            if (base < .005f) continue
                            val fv = faces[fi].vertices
                            val cur = maxOf((fv[0] - fv[1]).length(), (fv[1] - fv[2]).length(), (fv[2] - fv[0]).length())
                            val ratio = cur / base
                            if (ratio > stepStretch) stepStretch = ratio
                        }
                        maxTriStretch = max(maxTriStretch, stepStretch)
                        if (stepStretch > 5.0f) issues += "$variant mesh stretch=${"%.2f".format(stepStretch)}x at t=$t"
                        if (step == 8) {
                            val litFaces = buildModel(e, sample.position, highlight = true, cyclePhase = sample.cyclePhase, mirrored = sample.mirrored, economical = false, athlete = variant)
                            val litDiff = (0 until bodyLimit).count { fi -> litFaces[fi].color != faces[fi].color }
                            if (litDiff == 0) issues += "$variant missing muscle highlight faces at t=$t"
                        }
                    }

                    // Check wall penetration on wall-supported exercises
                    if (e.name == "Wall push-up" || spec.movement in setOf(Movement.CalfStretch, Movement.WallSit, Movement.WallSlide)) {
                        val bodyVerts = (0 until bodyLimit).asSequence().flatMap { faces[it].vertices.asSequence() }
                        if (e.name == "Wall push-up" && bodyVerts.any { it.z > .54f }) issues += "$variant pierces push-up wall at t=$t"
                        if (spec.movement == Movement.CalfStretch && bodyVerts.any { it.z > .72f }) issues += "$variant pierces calf-stretch wall at t=$t"
                        if (spec.movement == Movement.WallSit && bodyVerts.any { it.z < -.40f }) issues += "$variant pierces wall-sit wall at t=$t"
                        if (spec.movement == Movement.WallSlide && bodyVerts.any { it.z < -.17f }) issues += "$variant pierces wall-slide wall at t=$t"
                    }

                    // Check midline bar/cable curl shaft clearance in front of thighs/pelvis
                    if (e.name in setOf("Barbell curl", "EZ-bar curl", "Reverse barbell curl", "Cable curl", "Cable hammer curl")) {
                        val bar = (pose.hands[0] + pose.hands[1]) * 0.5f
                        val bodyFaces = faces.take(bodyLimit)
                        val clipped = bodyFaces.asSequence().flatMap { it.vertices.asSequence() }
                            .any { abs(it.x) < .20f && abs(it.y - bar.y) < .027f && it.z >= bar.z - .015f }
                        if (clipped) issues += "$variant bar/cable clips thighs at t=$t (barZ=${"%.3f".format(bar.z)})"
                    }

                    // Check Barbell / EZ-bar / Smith shaft vs skull/head (bone 0) and non-row legs (bones 9..14)
                    if (e.equipment in setOf("Barbell", "EZ-bar", "Smith machine") && e.name != "Landmine T-bar row") {
                        val bar = when {
                            e.name == "Barbell front squat" -> (pose.hands[0] + pose.hands[1]) * 0.5f
                            e.name == "Barbell good morning" -> { val u = (pose.shoulders - pose.hips).unit(); val f = X.cross(u).unit(); pose.shoulders + u * .02f - f * .11f }
                            spec.movement == Movement.Squat -> pose.shoulders + V3(0f, .02f, -.11f)
                            else -> (pose.hands[0] + pose.hands[1]) * 0.5f
                        }
                        val uAxis = (pose.shoulders - pose.hips).unit()
                        val fwdAxis = X.cross(uAxis).unit()
                        val headClip = (0 until bodyLimit).any { fi ->
                            val b0 = mesh.vb0[mesh.tv0[fi]].toInt()
                            b0 == 0 && faces[fi].vertices.any { v ->
                                // Posterior back-rack bar rests on traps; ignore hanging Female hair tail far behind skull.
                                val isPosteriorHairTail = variant == ExerciseAthleteVariant.Female &&
                                    (spec.movement == Movement.Squat || e.name == "Barbell good morning") &&
                                    e.name != "Barbell front squat" &&
                                    (v - pose.head).dot(fwdAxis) < -.075f
                                !isPosteriorHairTail && abs(v.x) < .14f && hypot(v.y - bar.y, v.z - bar.z) < .017f
                            }
                        }
                        if (headClip) issues += "$variant bar touches head at t=$t (barY=${"%.3f".format(bar.y)} barZ=${"%.3f".format(bar.z)})"
                        if (spec.movement == Movement.Bench || e.name == "Barbell bent-over row" || e.name == "Underhand barbell row" || spec.movement == Movement.Hinge) {
                            val thighOrTorsoClip = (0 until bodyLimit).any { fi ->
                                val b0 = mesh.vb0[mesh.tv0[fi]].toInt()
                                val r = if (spec.movement == Movement.Bench) .014f else .016f
                                b0 in setOf(1, 2, 9, 10, 11, 12) && faces[fi].vertices.any { abs(it.x) < .40f && hypot(it.y - bar.y, it.z - bar.z) < r }
                            }
                            if (thighOrTorsoClip) issues += "$variant bar intersects torso/legs at t=$t (barY=${"%.3f".format(bar.y)} barZ=${"%.3f".format(bar.z)})"
                        }
                    }

                    // Check Dumbbell plate collisions vs head (bone 0)
                    if (e.equipment == "Dumbbells" && e.name !in setOf("Goblet squat", "Dumbbell overhead triceps extension")) {
                        val dbHitHead = (0 until bodyLimit).any { fi ->
                            val b0 = mesh.vb0[mesh.tv0[fi]].toInt()
                            b0 == 0 && faces[fi].vertices.any { v ->
                                pose.hands.any { h -> hypot(v.x - h.x, v.y - h.y) < .08f && abs(v.z - h.z) < .065f }
                            }
                        }
                        if (dbHitHead) issues += "$variant dumbbell intersects head/face at t=$t"
                    }

                    // Check standing / seated planted foot hover (> 8mm off floor when authored foot y == 0.07)
                    if (pose.feet.any { abs(it.y - .07f) < .002f } && spec.movement !in setOf(Movement.CalfRaise, Movement.SingleCalf, Movement.SeatedCalf, Movement.BackExtension)) {
                        val lowestFoot = (0 until bodyLimit).filter { fi ->
                            val b0 = mesh.vb0[mesh.tv0[fi]].toInt()
                            b0 in 13..14
                        }.minOfOrNull { fi -> faces[fi].vertices.minOf { it.y } }
                        if (lowestFoot != null && lowestFoot > .006f) {
                            issues += "$variant planted shoe floats minY=${"%.4f".format(lowestFoot)} at t=$t"
                        }
                    }

                    // Check Dumbbell / Kettlebell collision inside torso / pelvis / thighs (bones 1, 2, 9..12)
                    if (e.equipment in setOf("Dumbbells", "Kettlebell") && e.name !in setOf("Goblet squat", "Dumbbell overhead triceps extension")) {
                        val activeHands = when (e.name) {
                            "One-arm dumbbell row", "Concentration curl", "Dumbbell triceps kickback" -> listOf(pose.hands[0])
                            else -> pose.hands
                        }
                        val dbInBody = (0 until bodyLimit).any { fi ->
                            val b0 = mesh.vb0[mesh.tv0[fi]].toInt()
                            b0 in setOf(1, 2, 9, 10, 11, 12) && faces[fi].vertices.any { v ->
                                activeHands.any { h -> abs(v.x - h.x) < .042f && abs(v.y - h.y) < .042f && abs(v.z - h.z) < .042f }
                            }
                        }
                        if (dbInBody) issues += "$variant weight intersects body at t=$t"
                    }

                    // Check straight chord (BandPullApart / Barbell / EZ-bar / Smith) piercing solid torso interior
                    if (spec.movement == Movement.BandPullApart || (e.equipment in setOf("Barbell", "EZ-bar", "Smith machine") && e.name !in setOf("Landmine T-bar row", "Barbell squat", "Smith machine squat", "Barbell front squat", "Barbell good morning"))) {
                        val chestVerts = (0 until bodyLimit).filter { fi -> mesh.vb0[mesh.tv0[fi]].toInt() in 1..2 }
                            .flatMap { faces[it].vertices }
                        val pierced = (1..7).any { si ->
                            val pt = pose.hands[0] + (pose.hands[1] - pose.hands[0]) * (si / 8f)
                            val near = chestVerts.filter { abs(it.x - pt.x) < .03f && abs(it.y - pt.y) < .03f }
                            near.any { it.z > pt.z + .018f } && near.any { it.z < pt.z - .018f }
                        }
                        if (pierced) issues += "$variant bar/band pierces torso at t=$t"
                    }

                    // Check plyo / step box penetration on Negative pull-up & Dumbbell step-up
                    if (e.name == "Negative pull-up" || spec.movement == Movement.StepUp) {
                        val boxPenetrated = (0 until bodyLimit).any { fi ->
                            val b0 = mesh.vb0[mesh.tv0[fi]].toInt()
                            b0 in 9..14 && faces[fi].vertices.any { v ->
                                if (e.name == "Negative pull-up") v.x in .34f.. .76f && v.z in -.36f.. .06f && v.y < .457f
                                else v.x in -.39f.. .39f && v.z in .12f.. .62f && v.y < .292f
                            }
                        }
                        if (boxPenetrated) issues += "$variant leg/foot penetrates step box at t=$t"
                    }

                    // Verify unilateral exercises remain floor-safe when mirrored
                    if (!spec.alternating && e.name in setOf("One-arm dumbbell row", "Single-arm cable lateral raise", "Dumbbell triceps kickback", "Concentration curl", "Standing leg swing", "Single-leg calf raise", "Standing quadriceps stretch", "Cable glute kickback") && step % 8 == 0 && !economical) {
                        val mFaces = buildModel(e, sample.position, highlight = false, cyclePhase = sample.cyclePhase, mirrored = true, economical = false, athlete = variant)
                        val mMinY = mFaces.asSequence().flatMap { it.vertices.asSequence() }.minOf { it.y }
                        if (mMinY < -0.005f) issues += "$variant mirrored below floor minY=${"%.4f".format(mMinY)} at t=$t"
                    }

                    // Check deadlift barbell shaft vs shins/knees (exclude wrapped finger/hand vertices)
                    if (spec.movement == Movement.Deadlift) {
                        val bar = (pose.hands[0] + pose.hands[1]) * 0.5f
                        val shinAheadOfBar = (0 until bodyLimit).any { fi ->
                            val b0 = mesh.vb0[mesh.tv0[fi]].toInt()
                            b0 in 9..14 && faces[fi].vertices.any { abs(it.x) < .30f && abs(it.y - bar.y) < .035f && it.z > bar.z + .005f }
                        }
                        if (shinAheadOfBar) issues += "$variant shin/knee crosses deadlift bar at t=$t (barY=${"%.3f".format(bar.y)} barZ=${"%.3f".format(bar.z)})"
                    }

                    // Check pull-up / chin-up / hang head clearance from pull-up bar
                    if (spec.movement in setOf(Movement.PullUp, Movement.Hang, Movement.HangingKneeRaise) ||
                        (spec.movement == Movement.LegRaise && e.equipment == "Pull-up bar")
                    ) {
                        val barY = pose.hands[0].y + 0.01f
                        val barZ = pose.hands[0].z
                        val headVerts = faces.take(bodyLimit).asSequence().flatMap { it.vertices.asSequence() }
                            .filter { abs(it.x) < .15f && abs(it.y - barY) < .04f }
                        if (headVerts.any { it.z >= barZ - 0.015f } && headVerts.any { it.z <= barZ + 0.015f }) {
                            issues += "$variant head/chin intersects bar at t=$t (barY=${"%.3f".format(barY)} barZ=${"%.3f".format(barZ)})"
                        }
                    }
                }
            }

            if (fBodyMinY < -0.005f) issues += "Female body below floor minY=${"%.3f".format(fBodyMinY)}"
            if (mBodyMinY < -0.005f) issues += "Male body below floor minY=${"%.3f".format(mBodyMinY)}"
            if (fAllMinY < -0.005f) issues += "Female equipment below floor minY=${"%.3f".format(fAllMinY)}"
            if (mAllMinY < -0.005f) issues += "Male equipment below floor minY=${"%.3f".format(mAllMinY)}"
            if (minElbow < 32f && spec.movement !in setOf(Movement.Squat, Movement.Hinge)) {
                issues += "Pinched elbow min=${"%.1f".format(minElbow)}Â°"
            }
            if (e.equipment == "Dumbbells" && e.name !in setOf("Goblet squat", "Dumbbell overhead triceps extension") && minHandDist < 0.34f) {
                issues += "Close dumbbell hands minDist=${"%.3f".format(minHandDist)}m"
            }
            // Check pressing / row / pull exercises for minimum meaningful elbow ROM (>= 55 deg)
            if (spec.motion != ExerciseMotion.Hold && spec.movement in setOf(Movement.Bench, Movement.ShoulderPress, Movement.ArnoldPress, Movement.Thruster, Movement.ChestPress, Movement.FloorPress, Movement.PushUp, Movement.Pike, Movement.Dip, Movement.BenchDip, Movement.PullUp, Movement.Pulldown, Movement.Row, Movement.BentRow, Movement.SeatedMachineRow, Movement.OneArmRow, Movement.Curl, Movement.Pushdown, Movement.LyingExtension, Movement.OverheadExtension, Movement.Kickback)) {
                if (maxElbow - minElbow < 50f && e.name !in setOf("Scapular push-up")) {
                    warnings += "Shallow elbow ROM=${"%.1f".format(maxElbow - minElbow)}Â° ($minElbow..$maxElbow)"
                }
            }
            // Check knee hyperextension, elbow hyperextension, pinched joints, and lower-body ROM
            if (maxKnee > 179.8f) issues += "Knee hyperextension maxKnee=${"%.1f".format(maxKnee)}Â°"
            if (maxElbow > 179.8f) issues += "Elbow hyperextension maxElbow=${"%.1f".format(maxElbow)}Â°"
            if (minElbow < 38f && spec.movement !in setOf(Movement.Squat, Movement.Hinge, Movement.Crunch, Movement.Curl)) {
                issues += "Tight elbow minElbow=${"%.1f".format(minElbow)}Â°"
            }
            if (minKnee < 35f && spec.movement != Movement.QuadStretch) issues += "Pinched knee minKnee=${"%.1f".format(minKnee)}Â°"
            if (spec.motion != ExerciseMotion.Hold && spec.movement in setOf(Movement.Squat, Movement.Lunge, Movement.SplitSquat, Movement.StepUp, Movement.LegPress, Movement.SledLegPress, Movement.HackSquat, Movement.LegExtension, Movement.LegCurl, Movement.LyingLegCurl, Movement.KneeHug, Movement.LateralLunge, Movement.Burpee, Movement.SlidingCurl)) {
                if (maxKnee - minKnee < 25f) issues += "Shallow knee ROM=${"%.1f".format(maxKnee - minKnee)}Â°"
            }
            if (spec.motion != ExerciseMotion.Hold && maxMotionDelta < 0.05f) {
                issues += "Near-static non-Hold animation maxDelta=${"%.3f".format(maxMotionDelta)}m"
            }

            val issueStr = if (issues.isEmpty()) "OK" else issues.joinToString("; ")
            val warnStr = if (warnings.isEmpty()) "NONE" else warnings.joinToString("; ")
            if (issues.isNotEmpty()) allIssues += "${e.name}: $issueStr"
            if (warnings.isNotEmpty()) allWarnings += "${e.name}: $warnStr"
            rows += listOf(
                e.name, spec.movement.name, e.equipment, spec.motion.name,
                "%.4f".format(fBodyMinY), "%.4f".format(fAllMinY),
                "%.4f".format(mBodyMinY), "%.4f".format(mAllMinY),
                "%.4f".format(econMinY),
                "%.1f".format(minElbow), "%.1f".format(maxElbow),
                "%.1f".format(minKnee), "%.1f".format(maxKnee),
                "%.3f".format(minHandDist), "%.2f".format(maxTriStretch), issueStr, warnStr,
            ).joinToString("\t")
        }

        File(outDir, "diagnostics.tsv").writeText(rows.joinToString("\n"))
        println("=== FORM AUDIT DIAGNOSTICS (${allIssues.size} flagged, ${allWarnings.size} warnings) ===")
        allIssues.forEach { println("  ISSUE: $it") }
        allWarnings.forEach { println("  WARN:  $it") }

        // Render depth-tested multi-frame + multi-angle sheets covering ALL 432 exercises
        val cell = 220
        val cols = 6
        DemoExercises.chunked(8).forEachIndexed { page, chunk ->
            val sheet = BufferedImage(cols * cell, chunk.size * (cell + 26), BufferedImage.TYPE_INT_RGB)
            val g = sheet.createGraphics()
            g.color = Color(238, 238, 238)
            g.fillRect(0, 0, sheet.width, sheet.height)
            g.font = Font(Font.SANS_SERIF, Font.BOLD, 12)
            chunk.forEachIndexed { row, e ->
                val spec = e.animationSpec()!!
                val peakT = when {
                    spec.motion == ExerciseMotion.Hold -> 0f
                    spec.alternating -> 0.25f
                    else -> 0.50f
                }
                val ts = when (spec.motion) {
                    ExerciseMotion.EccentricReset -> listOf(0f, 0.25f, 0.50f, 0.875f)
                    else -> listOf(0f, 0.25f, 0.50f, 0.75f)
                }
                val y0 = row * (cell + 26)
                g.color = Color.BLACK
                g.drawString("${e.name} (${spec.movement}, ${spec.grip}, ${spec.cameraDegrees.toInt()}Â°)", 6, y0 + 15)
                ts.forEachIndexed { col, t ->
                    val s = exerciseSample(e, t)
                    g.drawImage(renderDepth(e, s, spec.cameraDegrees, ExerciseAthleteVariant.Female, cell), col * cell, y0 + 22, null)
                }
                val peakSample = exerciseSample(e, peakT)
                g.drawImage(renderDepth(e, peakSample, 90f, ExerciseAthleteVariant.Male, cell), 4 * cell, y0 + 22, null)
                g.drawImage(renderDepth(e, peakSample, 0f, ExerciseAthleteVariant.Male, cell), 5 * cell, y0 + 22, null)
            }
            g.dispose()
            ImageIO.write(sheet, "png", File(outDir, "review-${page + 1}.png"))
        }
        assertTrue(allIssues.isEmpty(), "Form audit failed on ${allIssues.size} exercise(s):\n${allIssues.joinToString("\n")}")
    }
}
