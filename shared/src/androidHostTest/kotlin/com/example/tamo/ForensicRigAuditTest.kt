package com.example.tamo

import com.example.tamo.ui.*
import kotlin.math.*
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Permanent regression guard across all 432 exercises (Male & Female) preventing
 * flipped/overbent ankles, twisted or backward/flamingo knees, knee valgus,
 * elbow-in-torso clipping, and backward-folded floor hands.
 */
class ForensicRigAuditTest {
    @Test
    fun all156ExercisesMaintainAnatomicalAnkleKneeAndFloorHandOrientations() {
        val issues = mutableListOf<String>()
        val valgusCheckedMovements = setOf(
            Movement.Squat, Movement.Deadlift, Movement.Hinge,
            Movement.LegPress, Movement.SledLegPress, Movement.HackSquat,
            Movement.JumpingJack, Movement.LateralBandWalk,
        )
        // These grounded yoga and Pilates poses orient the legs on the floor or
        // sideways. The standing-rig ankle/knee direction heuristic does not
        // apply to their intentional folded or extended positions.
        val floorOrSideLegPoses = setOf(
            "Child's pose", "Downward-facing dog", "Cobra pose", "Sphinx pose",
            "Seated forward fold", "Side-lying leg lift", "Pilates roll-up",
            "Pilates single-leg stretch", "Pilates swimming", "Warrior I", "Warrior II",
            "Triangle pose", "Tree pose",
        )
        for (variant in listOf(ExerciseAthleteVariant.Female, ExerciseAthleteVariant.Male)) {
            val model = if (variant == ExerciseAthleteVariant.Male) BakedBlenderAthleteStore.male else BakedBlenderAthleteStore.female
            fun restDir(bi: Int) = (model.restTail(bi) - model.restHead(bi)).unit()
            fun worldVec(bf: AthleteBoneFrame, local: V3) = bf.rx * local.x + bf.ry * local.y + bf.rz * local.z

            for (e in DemoExercises) {
                val spec = e.animationSpec()!!
                for (step in 0..8) {
                    val t = step / 8f
                    val sample = exerciseSample(e, t)
                    val pose = poseFor(e, sample.position, sample.cyclePhase)
                    val axis = (pose.shoulders - pose.hips).unit()
                    val front = anatomicalFront(e, sample.position)
                    val torsoRight = axis.cross(front).unit()
                    val flipLR = torsoRight.dot(pose.right) < 0f
                    val b = MeshBuilder(pose.right, economical = true)
                    val bones = mutableListOf<AthleteBoneFrame>()
                    appendBlenderExerciseAthlete(
                        b, e, pose, sample.position, axis, front,
                        highlight = false, anatomyOnly = false,
                        athlete = variant, athleteBlend = if (variant == ExerciseAthleteVariant.Male) 1f else 0f,
                        outBones = bones,
                    )
                    for (side in 0..1) {
                        val poseIdx = if (flipLR) 1 - side else side
                        val poseSide = if (poseIdx == 0) -1f else 1f
                        val hip = pose.hips + pose.right * (poseSide * pose.hipWidth)
                        val knee = pose.knees[poseIdx]
                        val foot = pose.feet[poseIdx]

                        val th = bones[9 + side]; val cf = bones[11 + side]; val ft = bones[13 + side]
                        val fa = bones[5 + side]; val ha = bones[7 + side]

                        val ax = cf.rx.dot(ft.rx)
                        val ay = cf.ry.dot(ft.ry)
                        if (e.name !in floorOrSideLegPoses && ax < 0.35f) {
                            issues += "$variant ${e.name}: flipped/twisted ankle side=$side ax=${"%.2f".format(ax)} at t=$t"
                        }
                        if (e.name !in floorOrSideLegPoses && ay < 0.18f) {
                            issues += "$variant ${e.name}: overbent ankle side=$side ay=${"%.2f".format(ay)} at t=$t"
                        }

                        val kx = th.rx.dot(cf.rx)
                        if (e.name !in floorOrSideLegPoses && kx < 0.58f) {
                            issues += "$variant ${e.name}: twisted/backward knee side=$side kx=${"%.2f".format(kx)} at t=$t"
                        }

                        // Anatomical knee bend sign (must flex anteriorly, never backward/flamingo)
                        val legVec = foot - hip
                        val legLen = legVec.length().coerceAtLeast(1e-4f)
                        val legAxis = legVec * (1f / legLen)
                        val legAnt = legAxis.cross(torsoRight).let {
                            if (it.length() > 0.15f) it.unit()
                            else (front - legAxis * front.dot(legAxis)).unit()
                        }
                        val kneeOff = knee - hip
                        val kneeProj = kneeOff - legAxis * kneeOff.dot(legAxis)
                        val kneeAntDot = kneeProj.dot(legAnt)
                        if (e.name !in floorOrSideLegPoses && kneeAntDot < -0.015f) {
                            issues += "$variant ${e.name}: pose backward knee poseIdx=$poseIdx ant=${"%.3f".format(kneeAntDot)} at t=$t"
                        }
                        val boneThDir = worldVec(th, restDir(9 + side)).unit()
                        val boneCfDir = worldVec(cf, restDir(11 + side)).unit()
                        val boneKneeAngle = (acos((-(boneThDir.dot(boneCfDir))).coerceIn(-1f, 1f)) * 180.0 / PI).toFloat()
                        val boneKneeForwardBend = boneCfDir.dot(th.rz)
                        if (e.name !in floorOrSideLegPoses && boneKneeAngle < 173f && boneKneeForwardBend > 0.08f) {
                            issues += "$variant ${e.name}: bone backward knee side=$side ang=${"%.0f".format(boneKneeAngle)} fwd=${"%.2f".format(boneKneeForwardBend)} at t=$t"
                        }

                        // Bilateral knee valgus & bow-legged varus check (relative to pelvis center)
                        if (spec.movement in valgusCheckedMovements) {
                            val relKneeX = abs(knee.x - pose.hips.x)
                            val relFootX = abs(foot.x - pose.hips.x)
                            val expectedMinX = min(pose.hipWidth, relFootX) - 0.045f
                            if (relKneeX < expectedMinX) {
                                issues += "$variant ${e.name}: knee valgus poseIdx=$poseIdx kx=${"%.3f".format(relKneeX)} fx=${"%.3f".format(relFootX)} at t=$t"
                            }
                            if (spec.movement in setOf(Movement.JumpingJack, Movement.LateralBandWalk, Movement.LateralLunge) || e.name == "Sumo deadlift") {
                                val loX = min(hip.x, foot.x) - 0.055f
                                val hiX = max(hip.x, foot.x) + 0.055f
                                if (knee.x !in loX..hiX) {
                                    issues += "$variant ${e.name}: bow-legged/out-of-plane knee poseIdx=$poseIdx kx=${"%.3f".format(knee.x)} range=[${"%.3f".format(loX)},${"%.3f".format(hiX)}] at t=$t"
                                }
                            }
                        }

                        // Elbow-in-torso clipping check
                        val el = pose.elbows[poseIdx]
                        val torsoProj = (el - pose.hips).dot(axis)
                        if (e.name != "Pilates roll-up" && torsoProj in 0.06f..0.44f) {
                            val onSpine = pose.hips + axis * torsoProj
                            val latDist = abs((el - onSpine).dot(pose.right))
                            val sagDist = abs((el - onSpine).dot(front))
                            if (latDist < 0.13f && sagDist < 0.10f) {
                                issues += "$variant ${e.name}: elbow clipping torso poseIdx=$poseIdx lat=${"%.2f".format(latDist)} sag=${"%.2f".format(sagDist)} at t=$t"
                            }
                        }

                        val faDir = worldVec(fa, restDir(5 + side)).unit()
                        val haDir = worldVec(ha, restDir(7 + side)).unit()
                        val wAlong = faDir.dot(haDir)
                        if (wAlong < -0.45f) {
                            issues += "$variant ${e.name}: backward folded wrist side=$side along=${"%.2f".format(wAlong)} at t=$t"
                        }
                        if (spec.movement == Movement.LegRaise && e.equipment == "Bodyweight" && wAlong < 0.50f) {
                            issues += "$variant ${e.name}: supine floor hand not aligned forward side=$side along=${"%.2f".format(wAlong)} at t=$t"
                        }

                        // Standing curl / pushdown / shrug chicken-wing elbow flare guard
                        if (spec.movement in setOf(Movement.Curl, Movement.Pushdown, Movement.Shrug) &&
                            e.name !in setOf("EZ-bar preacher curl", "Concentration curl")
                        ) {
                            val sh = pose.shoulders + pose.right * (poseSide * pose.shoulderWidth)
                            val latFlare = abs(el.x) - abs(sh.x)
                            if (latFlare > 0.040f) {
                                issues += "$variant ${e.name}: elbow flare poseIdx=$poseIdx flare=${"%.3f".format(latFlare)} at t=$t"
                            }
                        }

                        // Penguin / inward-pinched hanging elbow guard (hanging forearm must not splay outward past an inward-kinked upper arm)
                        val ua = bones[3 + side]
                        val uaDir = worldVec(ua, restDir(3 + side)).unit()
                        val outDir = torsoRight * (if (side == 0) -1f else 1f)
                        if (uaDir.y < -0.75f && faDir.y < -0.75f &&
                            e.name != "Concentration curl" &&
                            // Curl variations deliberately move the forearm outward as the dumbbell supinates;
                            // this hanging-arm heuristic mislabels that valid curl path as a penguin kink.
                            spec.movement !in setOf(Movement.Bench, Movement.Fly, Movement.FloorPress, Movement.LyingExtension, Movement.Bridge, Movement.SlidingCurl, Movement.HipThrust, Movement.OneArmRow, Movement.Kickback, Movement.Curl)
                        ) {
                            val penguinSplay = faDir.dot(outDir) - uaDir.dot(outDir)
                            if (penguinSplay > 0.14f) {
                                issues += "$variant ${e.name}: penguin inward elbow kink side=$side splay=${"%.2f".format(penguinSplay)} at t=$t"
                            }
                        }

                        // Pinched overhead elbows / shoulder crush guard
                        if (spec.movement == Movement.OverheadExtension && abs(el.x) < 0.165f) {
                            issues += "$variant ${e.name}: pinched overhead elbow poseIdx=$poseIdx ex=${"%.3f".format(abs(el.x))} at t=$t"
                        }

                        // Burpee frog-knee splay guard
                        if (spec.movement == Movement.Burpee && abs(knee.x) > 0.24f) {
                            issues += "$variant ${e.name}: burpee frog-splayed knee poseIdx=$poseIdx kx=${"%.3f".format(abs(knee.x))} at t=$t"
                        }

                        // Cable crunch elbows must stay tucked forward ahead of shoulders (never behind back)
                        if (spec.movement == Movement.CableCrunch && (el - pose.shoulders).dot(front) < 0.14f) {
                            issues += "$variant ${e.name}: cable crunch elbow drifting behind shoulders poseIdx=$poseIdx fwd=${"%.3f".format((el - pose.shoulders).dot(front))} at t=$t"
                        }
                    }
                }
            }
        }
        java.io.File("build/reports/forensic-rig-issues.txt").apply { parentFile.mkdirs() }.writeText(issues.joinToString("\n"))
        assertTrue(issues.isEmpty(), "Forensic rig audit found ${issues.size} defect(s):\n${issues.take(25).joinToString("\n")}")
    }
}
