package com.example.tamo

import com.example.tamo.ui.*
import java.io.File
import kotlin.math.*
import kotlin.test.Test

/** Audits mesh deformation (stretch/crush), floor clearance, and grip alignment for BOTH Male and Female across all 120 exercises. */
class DeformationAuditTest {
    @Test fun auditMaleAndFemaleDeformationAndGrips() {
        val report = StringBuilder()
        val worstStretchMale = mutableListOf<Triple<String, Float, String>>()
        val worstStretchFemale = mutableListOf<Triple<String, Float, String>>()
        val floorDrops = mutableListOf<String>()
        val handExtremes = mutableListOf<String>()

        for (variant in listOf(ExerciseAthleteVariant.Female, ExerciseAthleteVariant.Male)) {
            val model = if (variant == ExerciseAthleteVariant.Male) BakedBlenderAthleteStore.male else BakedBlenderAthleteStore.female
            // Precompute rest triangle edge lengths
            val nTris = model.tv0.size
            val restMaxEdge = FloatArray(nTris)
            val restMinEdge = FloatArray(nTris)
            for (ti in 0 until nTris) {
                val i0 = model.tv0[ti]; val i1 = model.tv1[ti]; val i2 = model.tv2[ti]
                fun d(a: Int, b: Int): Float {
                    val dx = model.vx[a] - model.vx[b]; val dy = model.vy[a] - model.vy[b]; val dz = model.vz[a] - model.vz[b]
                    return sqrt(dx * dx + dy * dy + dz * dz)
                }
                val e0 = d(i0, i1); val e1 = d(i1, i2); val e2 = d(i2, i0)
                restMaxEdge[ti] = maxOf(e0, e1, e2)
                restMinEdge[ti] = minOf(e0, e1, e2)
            }

            for (e in DemoExercises) {
                var maxStretch = 1f
                var stretchInfo = ""
                var minY = Float.POSITIVE_INFINITY
                var minInfo = ""
                for (step in 0..4) {
                    val p = step / 4f
                    val faces = buildModel(e, p, highlight = false, athlete = variant)
                    // First model.tv0.size faces belong to the athlete
                    val limit = min(nTris, faces.size)
                    for (ti in 0 until limit) {
                        val vs = faces[ti].vertices
                        val part = model.tPart[ti].toInt() and 0xFF
                        for (v in vs) if (v.y < minY) {
                            minY = v.y
                            minInfo = "p=$p b=${model.vb0[model.tv0[ti]].toInt() and 0xFF} part=$part"
                        }
                        if (part == 7 || part == 8) continue // Exclude hair / animated ponytail drape
                        val rMax = restMaxEdge[ti]
                        if (rMax < 0.004f) continue
                        val e0 = (vs[0] - vs[1]).length()
                        val e1 = (vs[1] - vs[2]).length()
                        val e2 = (vs[2] - vs[0]).length()
                        val ratio = maxOf(e0, e1, e2) / rMax
                        if (ratio > maxStretch) {
                            fun bStr(vi: Int) = "${model.vb0[vi].toInt() and 0xFF}/${model.vb1[vi].toInt() and 0xFF}(${"%.2f".format(model.vw0[vi])})"
                            val i0 = model.tv0[ti]; val i1 = model.tv1[ti]; val i2 = model.tv2[ti]
                            maxStretch = ratio
                            stretchInfo = "p=$p v=[${bStr(i0)}, ${bStr(i1)}, ${bStr(i2)}] part=$part r=${"%.3f".format(rMax)} restY=${"%.2f".format(model.vy[i0])}"
                        }
                    }
                }
                if (maxStretch > 1.75f) {
                    val rec = Triple(e.name, maxStretch, stretchInfo)
                    if (variant == ExerciseAthleteVariant.Male) worstStretchMale.add(rec) else worstStretchFemale.add(rec)
                }
                if (minY < -0.02f) {
                    floorDrops.add("$variant ${e.name}: minY=${"%.3f".format(minY)} ($minInfo)")
                }
            }

            // Check hand alignment on Bench / Squat / Curl / ShoulderPress / PushUp / PullUp
            for (name in listOf("Barbell bench press", "Dumbbell shoulder press", "Bodyweight squat", "Seated hamstring stretch", "Pull-up", "Push-up")) {
                val e = DemoExercises.first { it.name == name }
                val spec = e.animationSpec()!!
                val pose = poseFor(e, 0.5f)
                val hb = handBasis(e, pose, 0)
                val faces = buildModel(e, 0.5f, false, athlete = variant)
                // Vertex range of hand vertices (bone 7 = right hand in poseIdx=0)
                var maxTipDist = 0f
                var maxWristDist = 0f
                for (ti in 0 until nTris) {
                    val vs = faces[ti].vertices
                    val vis = listOf(model.tv0[ti], model.tv1[ti], model.tv2[ti])
                    for (k in 0..2) {
                        val vi = vis[k]
                        val b0 = model.vb0[vi].toInt() and 0xFF
                        val fTag = model.vFingerTag[vi].toInt() and 0xFF
                        if (b0 == 7 || b0 == 8) {
                            val v = vs[k]
                            val d = min((v - pose.hands[0]).length(), (v - pose.hands[1]).length())
                            if (fTag > 0) maxTipDist = maxOf(maxTipDist, d) else maxWristDist = maxOf(maxWristDist, d)
                        }
                    }
                }
                handExtremes.add("$variant $name (${spec.grip}): fingerMax=${"%.3f".format(maxTipDist)}m palmWristMax=${"%.3f".format(maxWristDist)}m")
            }
        }

        report.appendLine("=== FEMALE STRETCH > 1.75x (${worstStretchFemale.size}) ===")
        worstStretchFemale.sortedByDescending { it.second }.take(25).forEach {
            report.appendLine("  ${it.first}: ${"%.2f".format(it.second)}x (${it.third})")
        }
        report.appendLine("=== MALE STRETCH > 1.75x (${worstStretchMale.size}) ===")
        worstStretchMale.sortedByDescending { it.second }.take(25).forEach {
            report.appendLine("  ${it.first}: ${"%.2f".format(it.second)}x (${it.third})")
        }
        report.appendLine("=== FLOOR PENETRATION < -0.02m (${floorDrops.size}) ===")
        floorDrops.forEach { report.appendLine("  $it") }
        report.appendLine("=== HAND / GRIP RADIUS FROM POSE.HANDS ===")
        handExtremes.forEach { report.appendLine("  $it") }

        val out = File("build/reports/deformation-audit.txt")
        out.parentFile?.mkdirs()
        out.writeText(report.toString())
        println(report.toString())
    }

    @Test fun auditLimbRiggingRatiosAndVisualZoom() {
        val sb = StringBuilder()
        for (variant in listOf(ExerciseAthleteVariant.Female, ExerciseAthleteVariant.Male)) {
            val model = if (variant == ExerciseAthleteVariant.Male) BakedBlenderAthleteStore.male else BakedBlenderAthleteStore.female
            fun restLen(bi: Int): Float {
                val dx = model.restTailX[bi] - model.restHeadX[bi]
                val dy = model.restTailY[bi] - model.restHeadY[bi]
                val dz = model.restTailZ[bi] - model.restHeadZ[bi]
                return sqrt(dx*dx + dy*dy + dz*dz)
            }
            val uaRest = restLen(3); val faRest = restLen(5); val thRest = restLen(9); val cfRest = restLen(11)
            val maxExtremes = mutableMapOf<String, Pair<Float, String>>()
            val minExtremes = mutableMapOf<String, Pair<Float, String>>()
            fun rec(k: String, v: Float, ex: String) {
                if (v > (maxExtremes[k]?.first ?: 0f)) maxExtremes[k] = v to ex
                if (v < (minExtremes[k]?.first ?: 99f)) minExtremes[k] = v to ex
            }
            val nTris = model.tv0.size
            val restMinE = FloatArray(nTris); val restMaxE = FloatArray(nTris)
            for (ti in 0 until nTris) {
                fun d(a: Int, b: Int) = V3(model.vx[a]-model.vx[b], model.vy[a]-model.vy[b], model.vz[a]-model.vz[b]).length()
                val e0 = d(model.tv0[ti], model.tv1[ti]); val e1 = d(model.tv1[ti], model.tv2[ti]); val e2 = d(model.tv2[ti], model.tv0[ti])
                restMinE[ti] = minOf(e0, e1, e2); restMaxE[ti] = maxOf(e0, e1, e2)
            }
            val worstCrushArm = mutableListOf<Triple<String, Float, String>>()
            val worstCrushLeg = mutableListOf<Triple<String, Float, String>>()
            for (e in DemoExercises) {
                for (step in 0..4) {
                    val p = step / 4f
                    val pose = poseFor(e, p)
                    val front = anatomicalFront(e, p)
                    val ua = (pose.elbows[0] - (pose.shoulders - pose.right * abs(model.restHeadX[3]))).length() / uaRest
                    val fa = (pose.hands[0] - pose.elbows[0]).length() / faRest
                    val th = (pose.knees[0] - (pose.hips - pose.right * abs(model.restHeadX[9]))).length() / thRest
                    val cf = (pose.feet[0] - pose.knees[0]).length() / cfRest
                    rec("ua", ua, "${e.name}@$p"); rec("fa", fa, "${e.name}@$p")
                    rec("th", th, "${e.name}@$p"); rec("cf", cf, "${e.name}@$p")

                    val faces = buildModel(e, p, highlight = false, athlete = variant)
                    for (ti in 0 until min(nTris, faces.size)) {
                        val b0 = model.vb0[model.tv0[ti]].toInt() and 0xFF
                        val b1 = model.vb1[model.tv0[ti]].toInt() and 0xFF
                        if (restMinE[ti] < 0.004f) continue
                        val vs = faces[ti].vertices
                        val minE = minOf((vs[0]-vs[1]).length(), (vs[1]-vs[2]).length(), (vs[2]-vs[0]).length())
                        val maxE = maxOf((vs[0]-vs[1]).length(), (vs[1]-vs[2]).length(), (vs[2]-vs[0]).length())
                        val crush = minE / restMinE[ti]
                        val stretch = maxE / restMaxE[ti]
                        if (b0 in 3..8 || b1 in 3..8) {
                            if (crush < 0.35f) worstCrushArm += Triple(e.name, crush, "ti=$ti b=$b0/$b1 w=${"%.2f".format(model.vw0[model.tv0[ti]])},${"%.2f".format(model.vw0[model.tv1[ti]])},${"%.2f".format(model.vw0[model.tv2[ti]])} b1s=(${model.vb0[model.tv1[ti]]}/${model.vb1[model.tv1[ti]]},${model.vb0[model.tv2[ti]]}/${model.vb1[model.tv2[ti]]}) p=$p r=${"%.3f".format(restMinE[ti])} cur=${"%.4f".format(minE)}")
                            if (stretch > 2.2f) rec("armStretch", stretch, "${e.name}@$p ti=$ti b=$b0/$b1 b1s=(${model.vb0[model.tv1[ti]]}/${model.vb1[model.tv1[ti]]},${model.vb0[model.tv2[ti]]}/${model.vb1[model.tv2[ti]]}) w=(${"%.2f".format(model.vw0[model.tv0[ti]])},${"%.2f".format(model.vw0[model.tv1[ti]])},${"%.2f".format(model.vw0[model.tv2[ti]])}) r=${"%.3f".format(restMaxE[ti])} cur=${"%.4f".format(maxE)}")
                        }
                        if (b0 in 9..14 || b1 in 9..14) {
                            if (crush < 0.35f) worstCrushLeg += Triple(e.name, crush, "ti=$ti b=$b0/$b1 w=${"%.2f".format(model.vw0[model.tv0[ti]])},${"%.2f".format(model.vw0[model.tv1[ti]])},${"%.2f".format(model.vw0[model.tv2[ti]])} b1s=(${model.vb0[model.tv1[ti]]}/${model.vb1[model.tv1[ti]]},${model.vb0[model.tv2[ti]]}/${model.vb1[model.tv2[ti]]}) p=$p r=${"%.3f".format(restMinE[ti])} cur=${"%.4f".format(minE)}")
                            if (stretch > 2.2f) rec("legStretch", stretch, "${e.name}@$p ti=$ti b=$b0/$b1 b1s=(${model.vb0[model.tv1[ti]]}/${model.vb1[model.tv1[ti]]},${model.vb0[model.tv2[ti]]}/${model.vb1[model.tv2[ti]]}) w=(${"%.2f".format(model.vw0[model.tv0[ti]])},${"%.2f".format(model.vw0[model.tv1[ti]])},${"%.2f".format(model.vw0[model.tv2[ti]])}) r=${"%.3f".format(restMaxE[ti])} cur=${"%.4f".format(maxE)}")
                        }
                    }
                }
            }
            sb.appendLine("=== $variant LIMB RIGGING AUDIT ===")
            maxExtremes.forEach { (k, v) -> sb.appendLine("  MAX $k: ${"%.3f".format(v.first)} (${v.second})") }
            minExtremes.forEach { (k, v) -> sb.appendLine("  MIN $k: ${"%.3f".format(v.first)} (${v.second})") }
            sb.appendLine("  ARM CRUSH <0.35x count=${worstCrushArm.size}, worst5=${worstCrushArm.sortedBy { it.second }.take(5)}")
            sb.appendLine("  LEG CRUSH <0.35x count=${worstCrushLeg.size}, worst5=${worstCrushLeg.sortedBy { it.second }.take(5)}")
        }
        val out = File("build/reports/limb-deformation-audit.txt")
        out.writeText(sb.toString())
        println(sb.toString())

        // High-res visual zoom inspection for both Male & Female across all problematic & deep flexion exercises
        val outDir = File("build/reports/animation-review").apply { mkdirs() }
        val zoomCases = listOf(
            Triple("Single-arm cable lateral raise", 1f, 180f to false),
            Triple("Single-arm cable lateral raise", 1f, 45f to false),
            Triple("Pec deck fly", 0.5f, 45f to false),
            Triple("Machine chest press", 0.5f, 45f to false),
            Triple("Incline dumbbell press", 0.25f, 45f to false),
            Triple("Dumbbell bench press", 0.10f, 35f to false),
            Triple("Triceps pushdown", 0.5f, 55f to false),
            Triple("Barbell squat", 1.0f, 55f to false),
            Triple("Barbell deadlift", 1.0f, 55f to false),
            Triple("Seated leg curl", 1.0f, 80f to false),
            Triple("Incline push-up", 0f, 0f to true),
            Triple("Incline push-up", 0f, 180f to true),
        )
        val zoomCases2 = listOf(
            Triple("Dumbbell overhead triceps extension", 0.0f, 55f to false),
            Triple("Dumbbell overhead triceps extension", 0.75f, 85f to false),
            Triple("Seated hamstring stretch", 0.0f, 80f to false),
            Triple("Seated hamstring stretch", 0.0f, 35f to false),
            Triple("Reverse barbell curl", 0.0f, 45f to false),
            Triple("Bent-over dumbbell row", 0.75f, 55f to false),
            Triple("Cable crunch", 0.5f, 55f to false),
            Triple("Wall sit", 0.5f, 55f to false),
            Triple("Hanging knee raise", 1.0f, 55f to false),
            Triple("Ankle rocks", 0.5f, 55f to false),
            Triple("Chin-up", 0.0f, 35f to false),
            Triple("Standing calf stretch", 0.0f, 75f to false),
        )
        for ((suffix, cases) in listOf("" to zoomCases, "2-" to zoomCases2)) {
            for (variant in listOf(ExerciseAthleteVariant.Male, ExerciseAthleteVariant.Female)) {
                val cols = 4; val cellW = 360; val cellH = 340
                val rows = (cases.size + cols - 1) / cols
                val img = java.awt.image.BufferedImage(cols * cellW, rows * cellH, java.awt.image.BufferedImage.TYPE_INT_RGB)
                val g = img.createGraphics()
                g.color = java.awt.Color(242, 242, 242); g.fillRect(0, 0, img.width, img.height)
                g.font = java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 13)
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON)
                cases.forEachIndexed { idx, (name, pSample, angleAnat) ->
                    val (deg, anat) = angleAnat
                    val c = idx % cols; val r = idx / cols
                    val ex = DemoExercises.first { it.name == name }
                    val m = projectModel(ex, pSample, deg, !anat, cellW.toFloat(), (cellH - 26).toFloat(), anatomyOnly = anat, athlete = variant)
                    m.faces.forEach { face ->
                        val path = java.awt.geom.Path2D.Float()
                        face.vertices.forEachIndexed { vi, v ->
                            val px = (v.x + c * cellW).toDouble(); val py = (v.y + r * cellH + 22).toDouble()
                            if (vi == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        path.closePath()
                        g.color = java.awt.Color(face.color.red, face.color.green, face.color.blue)
                        g.fill(path)
                    }
                    g.color = java.awt.Color.BLACK
                    g.drawString("${variant.name}: $name (${deg.toInt()}°${if (anat) " ANAT" else ""})", c * cellW + 8, r * cellH + 17)
                }
                g.dispose()
                javax.imageio.ImageIO.write(img, "png", File(outDir, "limb-zoom-$suffix${variant.name.lowercase()}.png"))
            }
        }
    }

    @Test fun auditJointLimitsContinuityAndMultiAngleSheets() {
        val outDir = File("build/reports/animation-review").apply { mkdirs() }
        val jointRows = mutableListOf("exercise\tmin_elbow_deg\tmax_elbow_deg\tmin_knee_deg\tmax_knee_deg\tmax_120hz_step_m\tseam_m")
        for (e in DemoExercises) {
            val spec = e.animationSpec()!!
            val count = ceil(spec.cycleSeconds * 120f).toInt()
            var minElbow = 180f; var maxElbow = 0f
            var minKnee = 180f; var maxKnee = 0f
            var maxStep = 0f; var first: BodyPose? = null; var prev: BodyPose? = null
            for (i in 0..count) {
                val s = exerciseSample(e, i.toFloat() / count)
                val raw = poseFor(e, s.position, s.cyclePhase)
                val pose = if (s.mirrored) raw.reflected() else raw
                fun degBetween(a: V3, pivot: V3, b: V3): Float {
                    val u = (a - pivot).unit(); val v = (b - pivot).unit()
                    return (acos(u.dot(v).coerceIn(-1f, 1f)) * 180.0 / PI).toFloat()
                }
                for (limb in 0..1) {
                    val eDeg = degBetween(pose.shoulder(limb), pose.elbows[limb], pose.hands[limb])
                    val kDeg = degBetween(pose.hips + pose.right * (if (limb == 0) -.15f else .15f), pose.knees[limb], pose.feet[limb])
                    minElbow = min(minElbow, eDeg); maxElbow = max(maxElbow, eDeg)
                    minKnee = min(minKnee, kDeg); maxKnee = max(maxKnee, kDeg)
                }
                val pts = listOf(pose.hips, pose.shoulders, pose.head) + pose.elbows + pose.hands + pose.knees + pose.feet
                prev?.let { p0 ->
                    val oldPts = listOf(p0.hips, p0.shoulders, p0.head) + p0.elbows + p0.hands + p0.knees + p0.feet
                    maxStep = max(maxStep, oldPts.zip(pts).maxOf { (a, b) -> (a - b).length() })
                }
                if (first == null) first = pose
                prev = pose
            }
            val firstPts = listOf(first!!.hips, first.shoulders, first.head) + first.elbows + first.hands + first.knees + first.feet
            val lastPts = listOf(prev!!.hips, prev.shoulders, prev.head) + prev.elbows + prev.hands + prev.knees + prev.feet
            val seam = firstPts.zip(lastPts).maxOf { (a, b) -> (a - b).length() }
            kotlin.test.assertTrue(minElbow >= 15f, "${e.name} extreme elbow pinch: $minElbow")
            kotlin.test.assertTrue(minKnee >= 12f, "${e.name} extreme knee pinch: $minKnee")
            kotlin.test.assertTrue(maxStep < 0.08f, "${e.name} 120Hz snap: $maxStep")
            kotlin.test.assertTrue(seam < 0.0001f, "${e.name} loop seam: $seam")
            if (e.name in setOf("Dumbbell chest fly", "Incline dumbbell chest fly")) {
                kotlin.test.assertTrue(maxElbow < 170f, "${e.name} hyperextended elbow: $maxElbow")
            }
            jointRows += "${e.name}\t${"%.1f".format(minElbow)}\t${"%.1f".format(maxElbow)}\t${"%.1f".format(minKnee)}\t${"%.1f".format(maxKnee)}\t${"%.4f".format(maxStep)}\t${"%.6f".format(seam)}"
        }
        File(outDir, "joint-angles.tsv").writeText(jointRows.joinToString("\n"))

        // Multi-angle bounds check for BOTH Male and Female at 0, 45, 90, 180, 270 degrees
        for (variant in listOf(ExerciseAthleteVariant.Female, ExerciseAthleteVariant.Male)) {
            for (e in DemoExercises) for (angle in listOf(0f, 45f, 90f, 180f, 270f)) {
                for (sample in 0..4) {
                    val m = projectModel(e, sample / 4f, angle, true, 500f, 360f, athlete = variant)
                    m.faces.forEach { f ->
                        f.vertices.forEach { v ->
                            kotlin.test.assertTrue(v.x in 0f..500f && v.y in 0f..360f, "$variant ${e.name} clipped at $angle deg p=${sample / 4f}: $v")
                        }
                    }
                }
            }
        }

        // Render Male & Female multi-angle comparison sheets across all major categories & fixed movements
        val reviewNames = listOf(
            "Incline dumbbell press", "Incline barbell bench press", "Incline dumbbell chest fly",
            "Decline barbell bench press", "Barbell bench press", "Dumbbell chest fly",
            "Barbell overhead press", "Lat pulldown", "Pull-up", "Chin-up",
            "Goblet squat", "Barbell front squat", "Pec deck fly", "Machine chest press",
            "One-arm dumbbell row", "Single-arm cable lateral raise", "Seated hamstring stretch", "Side plank"
        )
        val angles = listOf(0f to "FRONT", 180f to "BACK", 90f to "LEFT 90", 270f to "RIGHT 270", 45f to "45 ISO")
        for (variant in listOf(ExerciseAthleteVariant.Male, ExerciseAthleteVariant.Female)) {
            reviewNames.chunked(6).forEachIndexed { chunkIdx, chunk ->
                val img = java.awt.image.BufferedImage(1200, chunk.size * 260, java.awt.image.BufferedImage.TYPE_INT_RGB)
                val g = img.createGraphics()
                g.color = java.awt.Color(238, 238, 238); g.fillRect(0, 0, img.width, img.height)
                g.font = java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 13)
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON)
                chunk.forEachIndexed { row, name ->
                    val ex = DemoExercises.first { it.name == name }
                    val pSample = if (ex.staticHold()) 0f else if (name in setOf("Barbell overhead press")) 0f else 0.75f
                    g.color = java.awt.Color.BLACK
                    g.drawString("${variant.name} · $name (p=$pSample)", 6, row * 260 + 15)
                    angles.forEachIndexed { col, (deg, lbl) ->
                        g.color = java.awt.Color.DARK_GRAY; g.drawString(lbl, col * 240 + 6, row * 260 + 29)
                        projectModel(ex, pSample, deg, true, 240f, 225f, athlete = variant).faces.forEach { face ->
                            val path = java.awt.geom.Path2D.Float()
                            face.vertices.forEachIndexed { idx, v ->
                                val px = (v.x + col * 240).toDouble(); val py = (v.y + row * 260 + 32).toDouble()
                                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            path.closePath()
                            g.color = java.awt.Color(face.color.red, face.color.green, face.color.blue)
                            g.fill(path)
                        }
                    }
                }
                g.dispose()
                javax.imageio.ImageIO.write(img, "png", File(outDir, "multiview-${variant.name.lowercase()}-${chunkIdx + 1}.png"))
            }
        }
    }
}
