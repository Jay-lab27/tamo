package com.example.tamo.ui

import androidx.compose.ui.graphics.Color
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.*

/** Decoded, mobile-ready rigged athlete exported from TAMO_MPFB_Character_Preview.blend. */
internal class BakedBlenderAthlete(
    val restHeadX: FloatArray,
    val restHeadY: FloatArray,
    val restHeadZ: FloatArray,
    val restTailX: FloatArray,
    val restTailY: FloatArray,
    val restTailZ: FloatArray,
    val restPalmR: V3,
    val restPalmL: V3,
    val mcpR: V3,
    val mcpL: V3,
    val thumbR: V3,
    val thumbL: V3,
    val gripLocalR: V3,
    val gripLocalL: V3,
    val vx: FloatArray,
    val vy: FloatArray,
    val vz: FloatArray,
    val vb0: ByteArray,
    val vb1: ByteArray,
    val vw0: FloatArray,
    val vFingerTag: ByteArray,
    val shoulderBlend: FloatArray,
    val shoulderArmWeight: FloatArray,
    val tv0: IntArray,
    val tv1: IntArray,
    val tv2: IntArray,
    val tPart: ByteArray,
) {
    internal fun restHead(i: Int) = V3(restHeadX[i], restHeadY[i], restHeadZ[i])
    internal fun restTail(i: Int) = V3(restTailX[i], restTailY[i], restTailZ[i])
    internal val muscleMask by lazy { AthleteMuscleMask(this) }

    private data class TintKey(val selection: AthleteMuscleSelection, val anatomy: Boolean)
    @kotlin.concurrent.Volatile private var tintCache = emptyMap<TintKey, Array<AthleteFaceTint?>>()

    fun muscleTints(selection: AthleteMuscleSelection, anatomy: Boolean): Array<AthleteFaceTint?> {
        val key = TintKey(selection, anatomy)
        val snapshot = tintCache
        return snapshot[key] ?: buildMuscleTints(selection, BlenderPalette.colors(anatomy)).also { tints ->
            // Whole immutable snapshots keep concurrent thumbnail and viewport reads safe.
            tintCache = (if (snapshot.size < 12) snapshot else emptyMap()) + (key to tints)
        }
    }

    internal val shoeVertices: Array<IntArray> by lazy {
        val bySide = Array(2) { mutableSetOf<Int>() }
        for (ti in tPart.indices) {
            if (tPart[ti].toInt() !in BlenderPart.SHOE..BlenderPart.SHOE_SOLE) continue
            for (index in listOf(tv0[ti], tv1[ti], tv2[ti])) {
                val side = vb0[index].toInt() - 13
                if (side in bySide.indices) bySide[side].add(index)
            }
        }
        Array(2) { bySide[it].toIntArray() }
    }

    internal val palmContactVertices by lazy {
        Array(2) { side ->
            val hand = 7 + side
            vx.indices.filter { vb0[it].toInt() == hand && (vb1[it].toInt() == hand || vw0[it] >= .996f) }.toIntArray()
        }
    }

    internal val kneeContactVertices by lazy {
        Array(2) { side ->
            val thigh = 9 + side
            val calf = 11 + side
            vx.indices.filter {
                val bone = vb0[it].toInt()
                (bone == thigh || bone == calf) && abs(vy[it] - restHeadY[calf]) <= .10f
            }.toIntArray()
        }
    }

    val soleBackMinZ: Float by lazy {
        var minZ = Float.POSITIVE_INFINITY
        for (ti in tPart.indices) {
            if ((tPart[ti].toInt() and 0xFF) == BlenderPart.SHOE_SOLE) {
                minZ = minOf(minZ, vz[tv0[ti]], vz[tv1[ti]], vz[tv2[ti]])
            }
        }
        if (minZ.isFinite()) minZ else -0.08f
    }
}

internal object BlenderPart {
    const val SKIN = 0
    const val TOP_DARK = 1
    const val TOP_PANEL = 2
    const val BOTTOM_DARK = 3
    const val BOTTOM_PANEL = 4
    const val BLACK_HEM = 5
    const val CORAL_SEAM = 6
    const val HAIR = 7
    const val PONYTAIL = 8
    const val SHOE = 9
    const val SHOE_SOLE = 10

    fun canHighlight(part: Int) = part in SKIN..CORAL_SEAM
}

private object BlenderPalette {
    val skin = Color(0xFF94989E)
    val topDark = AthleteMaterials.shirt
    val topPanel = Color(0xFF494D54)
    val bottomDark = AthleteMaterials.shorts
    val bottomPanel = Color(0xFF454950)
    val blackHem = Color(0xFF14161A)
    val coralSeam = Color(0xFFE86248)
    val anatomyBody = Color(0xFFC5C5C9)
    val anatomyClothes = Color(0xFF68686F)
    val anatomyBottom = Color(0xFF3A3C42)
    private val previewColors = arrayOf(skin, topDark, topPanel, bottomDark, bottomPanel, blackHem,
        coralSeam, AthleteMaterials.hair, AthleteMaterials.hair, AthleteMaterials.shoe, AthleteMaterials.sole)
    private val anatomyColors = arrayOf(anatomyBody, anatomyClothes, anatomyClothes, anatomyBottom,
        anatomyBottom, anatomyBottom, anatomyBody, AthleteMaterials.hair, AthleteMaterials.hair,
        Color(0xFF53535B), Color(0xFF53535B))

    fun colors(anatomy: Boolean) = if (anatomy) anatomyColors else previewColors
}

/** A soft, rounded clavicle/trapezius field avoids two sharp shoulder peaks during shrugs. */
internal fun shrugShoulderLiftWeight(x: Float, y: Float, shoulderY: Float): Float {
    val dx=(abs(x)-.105f)/.235f
    val dy=(y-(shoulderY-.025f))/.245f
    val radius=sqrt(dx*dx+dy*dy)
    return 1f-smoothStep((radius-.34f)/.66f)
}

internal object BakedBlenderAthleteStore {
    val male: BakedBlenderAthlete by lazy { decodeTea2(BakedBlenderAthletesData.maleTea2Parts) }
    val female: BakedBlenderAthlete by lazy { decodeTea2(BakedBlenderAthletesData.femaleTea2Parts) }
    val maleEcon: BakedBlenderAthlete by lazy { decodeTea2(BakedBlenderAthletesData.maleEconTea2Parts) }
    val femaleEcon: BakedBlenderAthlete by lazy { decodeTea2(BakedBlenderAthletesData.femaleEconTea2Parts) }

    @OptIn(ExperimentalEncodingApi::class)
    private fun decodeTea2(chunks: Array<String>): BakedBlenderAthlete {
        val sb = StringBuilder(chunks.sumOf { it.length })
        for (c in chunks) sb.append(c)
        val raw = Base64.decode(sb.toString())
        var p = 0
        fun u8(): Int = raw[p++].toInt() and 0xFF
        fun u16(): Int {
            val lo = u8()
            val hi = u8()
            return lo or (hi shl 8)
        }
        fun i16(): Int {
            val u = u16()
            return if (u >= 32768) u - 65536 else u
        }
        fun i32(): Int = u8() or (u8() shl 8) or (u8() shl 16) or (u8() shl 24)
        fun f32(): Float = Float.fromBits(i32())
        fun v3(): V3 = V3(f32(), f32(), f32())

        require(raw.size >= 9 && raw[0] == 'T'.code.toByte() && raw[1] == 'E'.code.toByte() && raw[2] == 'A'.code.toByte() && raw[3] == '3'.code.toByte())
        p = 4
        val nBones = u8()
        val nVerts = u16()
        val nTris = u16()
        require(nBones == 15)

        val rhx = FloatArray(nBones); val rhy = FloatArray(nBones); val rhz = FloatArray(nBones)
        val rtx = FloatArray(nBones); val rty = FloatArray(nBones); val rtz = FloatArray(nBones)
        for (i in 0 until nBones) {
            rhx[i] = f32(); rhy[i] = f32(); rhz[i] = f32()
            rtx[i] = f32(); rty[i] = f32(); rtz[i] = f32()
        }

        val restPalmR = v3(); val restPalmL = v3()
        val mcpR = v3(); val mcpL = v3()
        val thumbR = v3(); val thumbL = v3()
        val gripLocalR = v3(); val gripLocalL = v3()

        val vx = FloatArray(nVerts); val vy = FloatArray(nVerts); val vz = FloatArray(nVerts)
        val vb0 = ByteArray(nVerts); val vb1 = ByteArray(nVerts); val vw0 = FloatArray(nVerts)
        val vFingerTag = ByteArray(nVerts)
        for (i in 0 until nVerts) {
            vx[i] = i16() * 0.0001f
            vy[i] = i16() * 0.0001f
            vz[i] = i16() * 0.0001f
            vb0[i] = u8().toByte()
            vb1[i] = u8().toByte()
            vw0[i] = u8() / 255f
            vFingerTag[i] = u8().toByte()
        }

        val tv0 = IntArray(nTris); val tv1 = IntArray(nTris); val tv2 = IntArray(nTris)
        val tPart = ByteArray(nTris)
        for (i in 0 until nTris) {
            tv0[i] = u16()
            tv1[i] = u16()
            tv2[i] = u16()
            tPart[i] = u8().toByte()
            require(tPart[i].toInt() in BlenderPart.SKIN..BlenderPart.SHOE_SOLE)
            p++ // Legacy TEA3 face tag; the shared rest-surface mask supplies coverage.
        }

        // Build the shoulder field in rest space so the shirt and skin use the same
        // deformation. Ease back into the exported weights near the ribcage and arm.
        val shoulderBlend = FloatArray(nVerts)
        val shoulderArmWeight = FloatArray(nVerts)
        for (i in vx.indices) {
            if (vb0[i].toInt() !in 1..4 || vb1[i].toInt() !in 1..4) continue
            val arm = if (vx[i] < 0f) 3 else 4
            val belowSocket = rhy[arm] - vy[i]
            val acrossSocket = abs(vx[i]) - abs(rhx[arm])
            val ribcage = 1f - smoothStep((belowSocket - .145f) / .07f)
            val acrossChest = smoothStep((acrossSocket + .10f) / .08f)
            val alongArm = 1f - smoothStep((acrossSocket - .12f) / .10f)
            shoulderBlend[i] = ribcage * acrossChest * alongArm
            shoulderArmWeight[i] = smoothStep((acrossSocket + belowSocket * .12f + .055f) / .185f)
        }
        return BakedBlenderAthlete(
            rhx, rhy, rhz, rtx, rty, rtz,
            restPalmR, restPalmL, mcpR, mcpL, thumbR, thumbL, gripLocalR, gripLocalL,
            vx, vy, vz, vb0, vb1, vw0, vFingerTag, shoulderBlend, shoulderArmWeight, tv0, tv1, tv2, tPart
        )
    }
}

internal class Mat3Bone(
    var m00: Float = 1f, var m01: Float = 0f, var m02: Float = 0f,
    var m10: Float = 0f, var m11: Float = 1f, var m12: Float = 0f,
    var m20: Float = 0f, var m21: Float = 0f, var m22: Float = 1f,
    var tx: Float = 0f, var ty: Float = 0f, var tz: Float = 0f,
    var r00: Float = 1f, var r01: Float = 0f, var r02: Float = 0f,
    var r10: Float = 0f, var r11: Float = 1f, var r12: Float = 0f,
    var r20: Float = 0f, var r21: Float = 0f, var r22: Float = 1f,
    var rtx: Float = 0f, var rty: Float = 0f, var rtz: Float = 0f,
    var qw: Float = 1f, var qx: Float = 0f, var qy: Float = 0f, var qz: Float = 0f,
    var dw: Float = 0f, var dx: Float = 0f, var dy: Float = 0f, var dz: Float = 0f,
) {
    fun setRigidOrScaled(
        rh: V3, targetHead: V3,
        rx: V3, ry: V3, rz: V3,
        txVec: V3, tyVec: V3, tzVec: V3,
        scaleAlongY: Float = 1f,
        scaleRad: Float = 1f,
    ) {
        r00 = txVec.x * rx.x + tyVec.x * ry.x + tzVec.x * rz.x
        r01 = txVec.x * rx.y + tyVec.x * ry.y + tzVec.x * rz.y
        r02 = txVec.x * rx.z + tyVec.x * ry.z + tzVec.x * rz.z

        r10 = txVec.y * rx.x + tyVec.y * ry.x + tzVec.y * rz.x
        r11 = txVec.y * rx.y + tyVec.y * ry.y + tzVec.y * rz.y
        r12 = txVec.y * rx.z + tyVec.y * ry.z + tzVec.y * rz.z

        r20 = txVec.z * rx.x + tyVec.z * ry.x + tzVec.z * rz.x
        r21 = txVec.z * rx.y + tyVec.z * ry.y + tzVec.z * rz.y
        r22 = txVec.z * rx.z + tyVec.z * ry.z + tzVec.z * rz.z

        rtx = targetHead.x - (r00 * rh.x + r01 * rh.y + r02 * rh.z)
        rty = targetHead.y - (r10 * rh.x + r11 * rh.y + r12 * rh.z)
        rtz = targetHead.z - (r20 * rh.x + r21 * rh.y + r22 * rh.z)

        val sx = txVec * scaleRad; val sy = tyVec * scaleAlongY; val sz = tzVec * scaleRad
        // M = [sx sy sz] * [rx ry rz]^T (assuming orthonormal rest frame [rx ry rz])
        m00 = sx.x * rx.x + sy.x * ry.x + sz.x * rz.x
        m01 = sx.x * rx.y + sy.x * ry.y + sz.x * rz.y
        m02 = sx.x * rx.z + sy.x * ry.z + sz.x * rz.z

        m10 = sx.y * rx.x + sy.y * ry.x + sz.y * rz.x
        m11 = sx.y * rx.y + sy.y * ry.y + sz.y * rz.y
        m12 = sx.y * rx.z + sy.y * ry.z + sz.y * rz.z

        m20 = sx.z * rx.x + sy.z * ry.x + sz.z * rz.x
        m21 = sx.z * rx.y + sy.z * ry.y + sz.z * rz.y
        m22 = sx.z * rx.z + sy.z * ry.z + sz.z * rz.z

        tx = targetHead.x - (m00 * rh.x + m01 * rh.y + m02 * rh.z)
        ty = targetHead.y - (m10 * rh.x + m11 * rh.y + m12 * rh.z)
        tz = targetHead.z - (m20 * rh.x + m21 * rh.y + m22 * rh.z)

        val tr = r00 + r11 + r22
        if (tr > 0f) {
            val s = kotlin.math.sqrt((tr + 1f).coerceAtLeast(1e-6f)) * 2f
            qw = 0.25f * s; qx = (r21 - r12) / s; qy = (r02 - r20) / s; qz = (r10 - r01) / s
        } else if (r00 > r11 && r00 > r22) {
            val s = kotlin.math.sqrt((1f + r00 - r11 - r22).coerceAtLeast(1e-6f)) * 2f
            qw = (r21 - r12) / s; qx = 0.25f * s; qy = (r01 + r10) / s; qz = (r02 + r20) / s
        } else if (r11 > r22) {
            val s = kotlin.math.sqrt((1f + r11 - r00 - r22).coerceAtLeast(1e-6f)) * 2f
            qw = (r02 - r20) / s; qx = (r01 + r10) / s; qy = 0.25f * s; qz = (r12 + r21) / s
        } else {
            val s = kotlin.math.sqrt((1f + r22 - r00 - r11).coerceAtLeast(1e-6f)) * 2f
            qw = (r10 - r01) / s; qx = (r02 + r20) / s; qy = (r12 + r21) / s; qz = 0.25f * s
        }
        val qLen = kotlin.math.sqrt(qw * qw + qx * qx + qy * qy + qz * qz).coerceAtLeast(1e-6f)
        val invQ = 1f / qLen
        qw *= invQ; qx *= invQ; qy *= invQ; qz *= invQ

        dw = -0.5f * (rtx * qx + rty * qy + rtz * qz)
        dx = 0.5f * (rtx * qw + rty * qz - rtz * qy)
        dy = 0.5f * (rty * qw + rtz * qx - rtx * qz)
        dz = 0.5f * (rtz * qw + rtx * qy - rty * qx)
    }

    fun transform(v: V3): V3 = V3(
        m00 * v.x + m01 * v.y + m02 * v.z + tx,
        m10 * v.x + m11 * v.y + m12 * v.z + ty,
        m20 * v.x + m21 * v.y + m22 * v.z + tz,
    )
}

private fun orthoBasisFromAxisAndHint(axis: V3, hint: V3): Triple<V3, V3, V3> {
    val u = axis.unit()
    var p = hint - u * hint.dot(u)
    if (p.length() < 1e-4f) {
        p = Z - u * Z.dot(u)
        if (p.length() < 1e-4f) p = X - u * X.dot(u)
    }
    val f = p.unit()
    val r = u.cross(f).unit()
    return Triple(r, u, f)
}

private fun minimalTwistFront(fromDir: V3, toDir: V3, fromFront: V3): V3 {
    val a = fromDir.unit()
    val b = toDir.unit()
    val d = a.dot(b).coerceIn(-1f, 1f)
    if (d < -0.998f) return (fromFront * -1f - b * (fromFront * -1f).dot(b)).let { if (it.length() > 1e-4f) it.unit() else Z }
    val k = a.cross(b)
    val rot = fromFront * d + k.cross(fromFront) + k * (k.dot(fromFront) / (1f + d))
    val perp = rot - b * rot.dot(b)
    return if (perp.length() > 1e-4f) perp.unit() else fromFront
}

private fun solveAnatomicalHinge(
    root: V3,
    end: V3,
    len1: Float,
    len2: Float,
    poleHint: V3,
): V3 {
    val diff = end - root
    val rawD = diff.length().coerceAtLeast(1e-4f)
    val axis = diff * (1f / rawD)
    val d = rawD.coerceAtMost(len1 + len2 - 1e-4f)
    val along = ((len1 * len1 - len2 * len2 + d * d) / (2f * d)).coerceIn(0f, len1)
    val perp = poleHint - axis * axis.dot(poleHint)
    val bendDir = if (perp.length() > 1e-4f) {
        perp.unit()
    } else {
        axis.cross(if (abs(axis.x) < 0.8f) X else Z).unit()
    }
    val h = sqrt((len1 * len1 - along * along).coerceAtLeast(0f))
    return root + axis * along + bendDir * h
}

private fun handCurlFactor(e: Exercise, poseIdx: Int, spec: ExerciseAnimationSpec?, anatomyOnly: Boolean): Float {
    if (anatomyOnly || spec == null) return 0f
    if (spec.grip == ExerciseGrip.Open) return 0f
    // Free/supporting hand in unilateral exercises stays open
    if (poseIdx == 1 && e.name in setOf("One-arm dumbbell row", "Concentration curl", "Dumbbell triceps kickback", "Single-arm cable lateral raise")) {
        return 0f
    }
    return when (spec.grip) {
        ExerciseGrip.Goblet, ExerciseGrip.FrontRack -> 0.55f
        ExerciseGrip.Pronated, ExerciseGrip.Supinated, ExerciseGrip.Neutral -> 1.0f
        ExerciseGrip.Open -> 0f
    }
}

internal data class AthleteBoneFrame(
    val rx: V3, val ry: V3, val rz: V3,
    val qw: Float, val qx: Float, val qy: Float, val qz: Float,
)

/** Skin and append the Blender athlete directly driven by TAMO BodyPose. */
internal fun appendBlenderExerciseAthlete(
    b: MeshBuilder,
    requested: Exercise,
    pose: BodyPose,
    p: Float,
    axis: V3,
    front: V3,
    highlight: Boolean,
    anatomyOnly: Boolean,
    athlete: ExerciseAthleteVariant,
    athleteBlend: Float,
    outBones: MutableList<AthleteBoneFrame>? = null,
) {
    val e = if (requested.custom) requested else TrainingVariationCatalog.find(requested.name)?.let { v ->
        DemoExercises.first { it.name == v.base }
    } ?: requested
    val useMale = athlete == ExerciseAthleteVariant.Male || athleteBlend >= 0.5f
    val model = when {
        useMale && b.economical -> BakedBlenderAthleteStore.maleEcon
        useMale -> BakedBlenderAthleteStore.male
        b.economical -> BakedBlenderAthleteStore.femaleEcon
        else -> BakedBlenderAthleteStore.female
    }
    val spec = e.animationSpec()
    val movement = spec?.movement
    val bandPulldown = movement == Movement.Pulldown && e.equipment == "Resistance bands"
    val quadrupedKick = movement == Movement.DonkeyKick || movement == Movement.FireHydrant
    val oneKneeSupport = quadrupedKick || movement == Movement.BirdDog || movement == Movement.HipFlexorStretch
    val fixedKneelingBase = bandPulldown || movement == Movement.AbWheel || movement == Movement.CatCow || movement == Movement.CableCrunch
    val floorHands = spec?.grip == ExerciseGrip.Open && !anatomyOnly && e.name != "Wall push-up" &&
        (oneKneeSupport || movement in setOf(
            Movement.Burpee, Movement.PushUp, Movement.CatCow, Movement.Plank, Movement.Pike,
            Movement.Bridge, Movement.ReverseCrunch, Movement.SlidingCurl, Movement.SidePlank,
            Movement.FlutterKicks, Movement.MountainClimber,
        ) || (movement == Movement.LegRaise && e.equipment == "Bodyweight"))

    val torsoUp = axis.unit()
    val torsoFront = (front - torsoUp * front.dot(torsoUp)).let { if (it.length() > 1e-4f) it.unit() else Z }
    val torsoRight = torsoUp.cross(torsoFront).unit()
    val flipLR = torsoRight.dot(pose.right) < 0f
    val selection = if (highlight) athleteMuscleSelection(e, flipLR) else null
    val tints = selection?.let { model.muscleTints(it, anatomyOnly) }
    val baseColors = BlenderPalette.colors(anatomyOnly)

    val bones = b.bones
    fun restHead(i: Int) = V3(model.restHeadX[i], model.restHeadY[i], model.restHeadZ[i])
    fun restTail(i: Int) = V3(model.restTailX[i], model.restTailY[i], model.restTailZ[i])

    // 1: Pelvis & 2: Chest (anchored smoothly between pose.hips and pose.shoulders; floor-seat contact aligned for HamstringStretch)
    val restPelvisH = restHead(1)
    val restChestTop = restTail(1)
    val restTorsoLen = (restChestTop.y - restPelvisH.y).coerceAtLeast(0.25f)
    val poseTorsoLen = (pose.shoulders - pose.hips).length().coerceAtLeast(0.25f)
    val torsoScale = poseTorsoLen / restTorsoLen
    val pelvisYDrop = when {
        movement == Movement.HamstringStretch && pose.hips.y < 0.20f -> -0.004f
        movement == Movement.FloorPress && pose.hips.y < 0.20f -> if (useMale) -0.015f else -0.023f
        else -> 0f
    }
    val pelvisPos = pose.hips + V3(0f, pelvisYDrop, 0f)
    val pelvisUp=(torsoUp*cos(pose.pelvisPitch)+torsoFront*sin(pose.pelvisPitch)).unit()
    val pelvisFront=torsoRight.cross(pelvisUp).unit()
    bones[1].setRigidOrScaled(restPelvisH, pelvisPos, X, Y, Z, torsoRight, pelvisUp, pelvisFront, torsoScale)
    val chestAngle=if (movement == Movement.CatCow) -pose.spineCurve*1.25f else pose.spineCurve*1.55f
    val chestUp=(torsoUp*cos(chestAngle)+torsoFront*sin(chestAngle)).unit()
    val chestFront=torsoRight.cross(chestUp).unit()
    bones[2].setRigidOrScaled(
        restHead(2), pelvisPos + torsoUp * ((restHead(2).y - restPelvisH.y) * torsoScale) + torsoFront * (pose.spineCurve * 0.5f),
        X, Y, Z, torsoRight, chestUp, chestFront, torsoScale
    )

    // 0: Head (lock skull-neck junction cleanly to top of Chest bone so neck never shears, while clearing floor when supine)
    val headUp = (torsoUp * cos(pose.headPitch) + torsoFront * sin(pose.headPitch)).unit()
    val headFront = (torsoFront * cos(pose.headPitch) - torsoUp * sin(pose.headPitch)).unit()
    val headRight = headUp.cross(headFront).unit()
    val restHeadH = restHead(0)
    val neckRaw = bones[2].transform(restHeadH)
    val targetNeckY = if (movement in setOf(Movement.Bridge, Movement.SlidingCurl)) 0.152f else 0.142f
    val floorHeadLift = if (pose.shoulders.y < 0.35f && headFront.y > 0.25f) {
        (targetNeckY + (1f - headFront.y).coerceAtLeast(0f) * 0.020f - neckRaw.y).coerceIn(-0.008f, 0.045f)
    } else 0f
    val neckSocket = neckRaw + V3(0f, floorHeadLift, 0f)
    bones[0].setRigidOrScaled(restHeadH, neckSocket, X, Y, Z, headRight, headUp, headFront)

    val curlPerSlot = FloatArray(2)
    val kneeSample = if (!anatomyOnly && (fixedKneelingBase || oneKneeSupport || e.name == "Knee push-up")) Array(3) { FloatArray(1) } else null

    // Left / Right side limb mapping (keeps shoulders/hips aligned with anatomical orientation on supine & seated poses)
    for (slot in 0..1) {
        val poseIdx = if (flipLR) 1 - slot else slot
        val uaBone = if (slot == 0) 3 else 4
        val faBone = if (slot == 0) 5 else 6
        val haBone = if (slot == 0) 7 else 8
        val thBone = if (slot == 0) 9 else 10
        val cfBone = if (slot == 0) 11 else 12
        val ftBone = if (slot == 0) 13 else 14

        val elTargetRaw = pose.elbows[poseIdx]
        val haTarget = pose.hands[poseIdx]
        val hpTarget = bones[1].transform(restHead(thBone))
        val knTargetRaw = pose.knees[poseIdx]
        val authoredFoot = pose.feet[poseIdx]

        // Hand basis & grip target (aligns anatomical palm/knuckles to bar/dumbbell/surface BEFORE forearm tail)
        val handBasis = if (anatomyOnly) {
            val sideRight = pose.right * (if (poseIdx == 0) 1f else -1f)
            val along = (haTarget - elTargetRaw).unit()
            val palm = (sideRight - along * sideRight.dot(along)).let { if (it.length() > 1e-4f) it.unit() else Z }
            HandBasis(along, palm, palm.cross(along).unit())
        } else handBasis(e, pose, poseIdx, p)
        val gripCurl = handCurlFactor(e, poseIdx, spec, anatomyOnly)
        curlPerSlot[slot] = gripCurl
        val restHaHead = restHead(haBone)
        val restHaDir = (restTail(haBone) - restHaHead).unit()
        val restPalm = if (slot == 0) model.restPalmR else model.restPalmL
        val (rHaX, rHaY, rHaZ) = orthoBasisFromAxisAndHint(restHaDir, restPalm)
        val (tHaX, tHaY, tHaZ) = orthoBasisFromAxisAndHint(handBasis.along, handBasis.palm)

        var wristTarget = if (gripCurl >= 0.50f) {
            val restGrip = if (slot == 0) model.gripLocalR else model.gripLocalL
            val dVec = restGrip - restHaHead
            val dx = dVec.dot(rHaX); val dy = dVec.dot(rHaY); val dz = dVec.dot(rHaZ)
            haTarget - (tHaX * dx + tHaY * dy + tHaZ * dz)
        } else {
            val palmCenter = if (anatomyOnly) haTarget else athletePalmCenter(e, pose, poseIdx, handBasis)
            palmCenter - tHaY * 0.048f - tHaZ * 0.008f
        }
        bones[haBone].setRigidOrScaled(restHaHead, wristTarget, rHaX, rHaY, rHaZ, tHaX, tHaY, tHaZ)
        if (floorHands && haTarget.y < .14f) {
            // The authored hand point is inside the mesh. Use its posed palm and fingers
            // as the contact surface, easing onto it during a moving hand plant.
            val handBone = bones[haBone]
            val lowest = model.palmContactVertices[slot].minOfOrNull {
                handBone.m10 * model.vx[it] + handBone.m11 * model.vy[it] + handBone.m12 * model.vz[it] + handBone.ty
            }
            if (lowest != null) {
                wristTarget -= Y * (lowest * smoothStep((.14f - haTarget.y) / .05f))
                handBone.setRigidOrScaled(restHaHead, wristTarget, rHaX, rHaY, rHaZ, tHaX, tHaY, tHaZ)
            }
        }

        // Upperarm: socket-anchored to Chest + anatomical 2-bone IK from real shoulder socket to wristTarget
        val restUaDir = (restTail(uaBone) - restHead(uaBone)).unit()
        val restFaDir = (restTail(faBone) - restHead(faBone)).unit()
        val uaRestLen = (restTail(uaBone) - restHead(uaBone)).length().coerceAtLeast(0.15f)
        val faRestLen = (restTail(faBone) - restHead(faBone)).length().coerceAtLeast(0.15f)
        val armRestLen = uaRestLen + faRestLen
        val shStart = bones[2].transform(restHead(uaBone)) + (if (anatomyOnly) V3(0f, 0f, 0f) else Y * pose.shoulderLift)
        val elTarget = if (anatomyOnly) {
            elTargetRaw
        } else {
            val poseShRoot = pose.shoulders + pose.right * (if (poseIdx == 0) -0.25f else 0.25f) + Y * pose.shoulderLift
            val poseArmVec = haTarget - poseShRoot
            val poseArmLen = poseArmVec.length().coerceAtLeast(0.05f)
            val poseArmAxis = poseArmVec * (1f / poseArmLen)
            val poseExt = (poseArmLen / 0.59f).coerceIn(0.20f, 1.0f)
            val actualArmSpan = (wristTarget - shStart).length().coerceAtLeast(0.06f)
            val desiredArmLen = (actualArmSpan / poseExt)
                .coerceIn(armRestLen * 0.96f, armRestLen * 1.08f)
                .coerceAtLeast(actualArmSpan + 0.0008f)
            val armScale = desiredArmLen / armRestLen
            val rawElOffset = elTargetRaw - poseShRoot
            val polePerp = rawElOffset - poseArmAxis * poseArmAxis.dot(rawElOffset)
            val naturalPosteriorPole = (torsoFront * -0.92f + torsoRight * (if (slot == 0) -0.35f else 0.35f)).unit()
            val poleLen = polePerp.length()
            val armPole = when {
                poleLen > 0.025f -> polePerp.unit()
                poleLen > 0.006f -> {
                    val w = smoothStep((poleLen - 0.006f) / 0.019f)
                    (polePerp.unit() * w + naturalPosteriorPole * (1f - w)).let {
                        if (it.length() > 1e-4f) it.unit() else naturalPosteriorPole
                    }
                }
                else -> naturalPosteriorPole
            }
            val solved = solveAnatomicalHinge(shStart, wristTarget, uaRestLen * armScale, faRestLen * armScale, armPole)
            val minElbowY = when {
                movement == Movement.FloorPress && p > 0.70f -> if (useMale) 0.066f else 0.058f
                movement in setOf(Movement.Plank, Movement.SidePlank, Movement.Bridge, Movement.ReverseCrunch, Movement.SlidingCurl, Movement.FlutterKicks) ||
                    (movement == Movement.LegRaise && e.equipment == "Bodyweight") -> 0.078f
                else -> Float.NEGATIVE_INFINITY
            }
            if (solved.y < minElbowY) V3(solved.x, minElbowY, solved.z) else solved
        }
        val poseUaVec = elTarget - shStart
        val poseUaDir = poseUaVec.unit()
        val neutralDown = (torsoRight * (if (slot == 0) -0.15f else 0.15f) - torsoUp * 0.988f).unit()
        val armFront = if (anatomyOnly) {
            (torsoFront - poseUaDir * torsoFront.dot(poseUaDir)).let { if (it.length() > 1e-4f) it.unit() else torsoFront }
        } else {
            val elevation = -poseUaDir.dot(neutralDown)
            val outward = torsoRight * (if (slot == 0) -1f else 1f)
            val viaSide = minimalTwistFront(outward,poseUaDir,minimalTwistFront(neutralDown,outward,torsoFront))
            if (elevation >= .975f) viaSide else {
                val direct = minimalTwistFront(neutralDown,poseUaDir,torsoFront)
                val blend = smoothStep((elevation-.81f)/.165f)
                val tangent = poseUaDir.cross(direct).unit()
                val turn = atan2(tangent.dot(viaSide),direct.dot(viaSide))*blend
                (direct*cos(turn)+tangent*sin(turn)).unit()
            }
        }
        val (rUaX, rUaY, rUaZ) = orthoBasisFromAxisAndHint(restUaDir, Z)
        val (tUaX, tUaY, tUaZ) = orthoBasisFromAxisAndHint(poseUaDir, armFront)
        val shStretch = (poseUaVec.length() / uaRestLen).coerceIn(0.75f, 1.35f)
        bones[uaBone].setRigidOrScaled(restHead(uaBone), shStart, rUaX, rUaY, rUaZ, tUaX, tUaY, tUaZ, shStretch)

        // Forearm (elTarget -> wristTarget seamlessly stitches to wrist; continuous minimal-twist rest + bounded pronation!)
        val poseFaVec = wristTarget - elTarget
        val poseFaDir = poseFaVec.unit()
        val faStretch = (poseFaVec.length() / faRestLen).coerceIn(0.65f, 1.35f)
        val rFaFront = minimalTwistFront(restUaDir, restFaDir, rUaZ)
        val (rFaX, rFaY, rFaZ) = orthoBasisFromAxisAndHint(restFaDir, rFaFront)
        val zeroElbowTwistFa = minimalTwistFront(poseUaDir, poseFaDir, armFront)
        val rfX = rFaZ.dot(rHaX); val rfY = rFaZ.dot(rHaY); val rfZ = rFaZ.dot(rHaZ)
        val handMatchedFaRaw = tHaX * rfX + tHaY * rfY + tHaZ * rfZ
        val handMatchedFa = (handMatchedFaRaw - poseFaDir * handMatchedFaRaw.dot(poseFaDir)).let {
            if (it.length() > 1e-4f) it.unit() else zeroElbowTwistFa
        }
        val twistSide = poseFaDir.cross(zeroElbowTwistFa).unit()
        val rawTwistAngle = kotlin.math.atan2(twistSide.dot(handMatchedFa), zeroElbowTwistFa.dot(handMatchedFa))
        val faTwist = rawTwistAngle.coerceIn(-1.25f, 1.25f) * 0.55f
        val faTargetFront = (zeroElbowTwistFa * cos(faTwist) + twistSide * sin(faTwist)).unit()
        val (tFaX, tFaY, tFaZ) = orthoBasisFromAxisAndHint(poseFaDir, faTargetFront)
        bones[faBone].setRigidOrScaled(restHead(faBone), elTarget, rFaX, rFaY, rFaZ, tFaX, tFaY, tFaZ, faStretch)

        // Foot & Shoe (exact shared shoe geometry & floor plane contact y=0!)
        val poseSide = if (poseIdx == 0) -1f else 1f
        val birdDogPlant = movement == Movement.BirdDog && (poseIdx == 1 || p < 0.02f)
        val kneelingSupport = (quadrupedKick && poseIdx == 1) || (movement == Movement.HipFlexorStretch && poseIdx == 1) || birdDogPlant
        val benchInstep = ((movement == Movement.SplitSquat && e.name != "Bodyweight split squat") || movement == Movement.OneArmRow) && poseIdx == 1
        val plantedKneelingFoot = fixedKneelingBase || kneelingSupport
        val (footForward, footUpRaw) = when {
            movement == Movement.SingleCalf && poseIdx == 0 || movement in setOf(Movement.CalfRaise, Movement.SeatedCalf) && e.name != "Wall tibialis raise" -> {
                val foot = calfFootRig(movement == Movement.SeatedCalf, p, poseSide)
                val fwd = (foot.toe - foot.heel).unit()
                fwd to fwd.cross(X).unit()
            }
            movement == Movement.Lunge && poseIdx == 1 -> {
                val foot = lungeFootRig(p)
                val fwd = (foot.toe - foot.heel).unit()
                fwd to fwd.cross(X).unit()
            }
            movement == Movement.HackSquat -> V3(0f, 0.7071068f, 0.7071068f) to V3(0f, 0.7071068f, -0.7071068f)
            movement == Movement.SledLegPress -> V3(0f, 0.7071068f, -0.7071068f) to V3(0f, -0.7071068f, -0.7071068f)
            movement == Movement.LegPress -> Y to (Z * -1f)
            e.name == "Sumo deadlift" -> {
                val yaw = poseSide * 0.35f
                V3(sin(yaw), 0f, cos(yaw)) to Y
            }
            movement == Movement.SupermanHold || e.name == "Reverse snow angel" -> V3(0f, -0.52f, -0.85f).unit() to V3(0f, -0.85f, 0.52f).unit()
            plantedKneelingFoot -> {
                // Rest on the tops of the shoes with the toes pointing back and slightly down.
                // This leaves room for the skinned ankle above the floor.
                val angle = .54f
                V3(0f,-sin(angle),-cos(angle)) to V3(0f,-cos(angle),sin(angle))
            }
            e.name == "Knee push-up" || benchInstep -> {
                val angle = if (movement == Movement.OneArmRow) 0.34f else 0.54f
                V3(0f, -sin(angle), -cos(angle)) to V3(0f, -cos(angle), sin(angle))
            }
            quadrupedKick || movement == Movement.BirdDog -> {
                val poseHipRoot = pose.hips + pose.right * (poseSide * pose.hipWidth)
                val thighDir = (knTargetRaw - poseHipRoot).unit()
                val shinDir = (authoredFoot - knTargetRaw).unit()
                val thighAnt = thighDir.cross(torsoRight).let {
                    if (it.length() > 0.15f) it.unit()
                    else (torsoFront - thighDir * torsoFront.dot(thighDir)).let { f -> if (f.length() > 1e-4f) f.unit() else torsoFront }
                }
                val shinAnt = if (thighDir.dot(shinDir) > -0.96f) {
                    minimalTwistFront(thighDir, shinDir, thighAnt)
                } else {
                    shinDir.cross(torsoRight).let {
                        if (it.length() > 0.15f) it.unit() else torsoFront
                    }
                }
                shinAnt to (shinDir * -1f)
            }
            movement == Movement.SidePlank -> torsoFront to torsoUp
            movement == Movement.MountainClimber -> {
                val pitch = pose.footPitch?.get(poseIdx) ?: 1.02f
                val planted = smoothStep((pitch - 0.15f) / 0.70f)
                val plantFwd = V3(0f, -sin(pitch), cos(pitch))
                val plantUp = V3(0f, cos(pitch), sin(pitch))
                val shin = (authoredFoot - knTargetRaw).unit()
                val airFwd = V3(0f, shin.z, -shin.y).unit()
                val airUp = (shin * -1f)
                val fwd = (airFwd * (1f - planted) + plantFwd * planted).unit()
                val up = (airUp * (1f - planted) + plantUp * planted).unit()
                fwd to up
            }
            pose.footPitch != null || movement in setOf(Movement.PushUp,Movement.Plank,Movement.Pike) &&
                e.name !in setOf("Wall push-up","Knee push-up") -> {
                val pitch=pose.footPitch?.get(poseIdx) ?: 1.02f
                V3(0f,-sin(pitch),cos(pitch)) to V3(0f,cos(pitch),sin(pitch))
            }
            movement == Movement.BackExtension -> {
                val fDir = V3(0f, -0.56f, -0.60f).unit()
                V3(0f, -0.75f, 0.66f).unit() to (fDir * -1f)
            }
            movement == Movement.CableKickback && poseIdx == 0 ||
                movement in setOf(Movement.LyingLegCurl, Movement.LegExtension, Movement.LegCurl, Movement.Dip) ||
                (movement == Movement.LegRaise && e.equipment == "Pull-up bar") -> {
                val shin = (authoredFoot - knTargetRaw).unit()
                val fwd = V3(0f, shin.z, -shin.y).unit()
                fwd to (shin * -1f)
            }
            e.name == "Single-leg Romanian deadlift" && poseIdx == 0 -> {
                val shin = (authoredFoot - knTargetRaw).unit()
                val lift = smoothStep((authoredFoot.y - .20f) / .45f)
                val neutral = V3(0f, shin.z, -shin.y).unit()
                val fwd = (Z * (1f - lift) + neutral * lift).unit()
                val up = (Y * (1f - lift) - shin * lift).unit()
                fwd to up
            }
            movement == Movement.SingleCalf && poseIdx == 1 ||
                movement == Movement.QuadStretch && poseIdx == 1 ||
                e.name == "Pistol squat" && poseIdx == 0 -> {
                val shin = (authoredFoot - knTargetRaw).unit()
                val neutralFwd = V3(0f, shin.z, -shin.y).unit()
                val relax = 0.42f
                val fwd = (neutralFwd * cos(relax) + shin * sin(relax)).unit()
                val up = ((shin * -1f) * cos(relax) + neutralFwd * sin(relax)).unit()
                fwd to up
            }
            movement == Movement.HamstringStretch || e.name == "Inverted row" -> Y to Z
            movement == Movement.BenchDip -> Y to (Z * -1f)
            movement == Movement.RussianTwist -> {
                val shin = (authoredFoot - knTargetRaw).unit()
                val fwd = limbAnterior(shin, torsoUp, torsoFront)
                fwd to fwd.cross(pose.right).unit()
            }
            movement in setOf(Movement.Bench, Movement.Bridge, Movement.LyingExtension, Movement.Crunch, Movement.ReverseCrunch, Movement.DeadBug, Movement.HollowHold, Movement.SlidingCurl, Movement.FloorPress, Movement.BicycleCrunch, Movement.SitUp, Movement.FlutterKicks) ||
                (movement == Movement.LegRaise && e.equipment == "Bodyweight") ||
                e.name in setOf("Dumbbell chest fly", "Incline dumbbell chest fly") -> {
                val shin = (authoredFoot - knTargetRaw).unit()
                val neutral = limbAnterior(shin, torsoUp, torsoFront)
                val planted = smoothStep((0.14f - authoredFoot.y) / 0.05f)
                val fwd = (neutral * (1f - planted) - Z * planted).unit()
                fwd to pose.right.cross(fwd).unit()
            }
            else -> {
                Z to Z.cross(X).unit()
            }
        }
        val footFwd = footForward.unit()
        val footUp = (footUpRaw - footFwd * footUpRaw.dot(footFwd)).let { if (it.length() > 1e-4f) it.unit() else Y }
        val footRight = footUp.cross(footFwd).unit()
        val restFtH = restHead(ftBone)
        // Match sole bottom to exact floor plane y=0.000 on standing & seated heel-down stretches!
        val kneelingFoot = plantedKneelingFoot || quadrupedKick || movement == Movement.BirdDog || benchInstep
        val toePivot=pose.footPitch!=null || movement in setOf(Movement.PushUp,Movement.Plank,Movement.Pike,Movement.MountainClimber) &&
            e.name !in setOf("Wall push-up","Knee push-up")
        val sidePlankShoe = !anatomyOnly && movement == Movement.SidePlank
        val footAnchor = if (!anatomyOnly && (kneelingFoot || toePivot || sidePlankShoe)) {
            var soleY=0f
            var soleZ=0f
            var toeRestZ=0f
            for (index in model.shoeVertices[slot]) {
                val x=model.vx[index]-restFtH.x
                val y=model.vy[index]-restFtH.y
                val z=model.vz[index]-restFtH.z
                val localY=x*footRight.y+y*footUp.y+z*footFwd.y
                if (localY < soleY) {
                    soleY=localY
                    soleZ=x*footRight.z+y*footUp.z+z*footFwd.z
                }
                toeRestZ=max(toeRestZ,z)
            }
            val onMat = !sidePlankShoe && (!kneelingFoot || plantedKneelingFoot || benchInstep)
            val contactHeight = if (plantedKneelingFoot) 0f else (authoredFoot.y-.07f).coerceAtLeast(0f)
            val ankleY=if (onMat) contactHeight-soleY else max(authoredFoot.y,-soleY)
            val pivot=smoothStep(-(footFwd.y+.02f)/.45f)
            V3(authoredFoot.x,ankleY,authoredFoot.z+if(toePivot)(toeRestZ-soleZ)*pivot else 0f)
        } else if (movement == Movement.HamstringStretch || e.name == "Inverted row") {
            V3(authoredFoot.x, restFtH.z - model.soleBackMinZ, authoredFoot.z + (restFtH.y - 0.070f))
        } else if (movement == Movement.BenchDip) {
            V3(authoredFoot.x, restFtH.z - model.soleBackMinZ, authoredFoot.z - (restFtH.y - 0.070f))
        } else if (movement in setOf(Movement.LyingLegCurl, Movement.LegExtension, Movement.LegCurl, Movement.Dip) ||
            (movement == Movement.LegRaise && e.equipment == "Pull-up bar") ||
            (movement == Movement.SingleCalf && poseIdx == 1) ||
            (movement == Movement.QuadStretch && poseIdx == 1) ||
            movement == Movement.RussianTwist || movement == Movement.SupermanHold) {
            authoredFoot
        } else {
            authoredFoot + footUp * (restFtH.y - 0.070f)
        }
        val ftTarget=if (!anatomyOnly && (kneelingFoot || toePivot)) footAnchor else authoredFoot
        bones[ftBone].setRigidOrScaled(restFtH, footAnchor, X, Y, Z, footRight, footUp, footFwd)

        // Thigh & Calf: socket-anchored 2-bone IK from true anatomical pelvis hip socket to ftTarget!
        val restThDir = (restTail(thBone) - restHead(thBone)).unit()
        val restCfDir = (restTail(cfBone) - restHead(cfBone)).unit()
        val thRestLen = (restTail(thBone) - restHead(thBone)).length().coerceAtLeast(0.25f)
        val cfRestLen = (restTail(cfBone) - restHead(cfBone)).length().coerceAtLeast(0.25f)
        val legRestLen = thRestLen + cfRestLen
        val supportKnee = if (anatomyOnly) null else when (movement) {
            Movement.Pulldown -> if (bandPulldown) V3(knTargetRaw.x,.11f,0f) else null
            Movement.AbWheel -> V3(knTargetRaw.x,.135f,-.45f)
            Movement.CatCow, Movement.CableCrunch -> V3(knTargetRaw.x,.111f,knTargetRaw.z)
            Movement.DonkeyKick, Movement.FireHydrant, Movement.HipFlexorStretch -> if (poseIdx==1) V3(knTargetRaw.x,.115f,knTargetRaw.z) else null
            Movement.BirdDog -> if (birdDogPlant) V3(knTargetRaw.x,.111f,knTargetRaw.z) else null
            Movement.PushUp -> if (e.name == "Knee push-up") V3(knTargetRaw.x,.115f,knTargetRaw.z) else null
            else -> null
        }
        // Once a prone shoe is rotated onto the forefoot, aim the straight leg
        // at the corrected ankle. Reusing its old pole would drive the knee into the mat.
        val straightSupport = toePivot && movement in setOf(Movement.PushUp,Movement.Plank,Movement.Pike)
        val supportedKnee = if (supportKnee != null) supportKnee
        else if (!anatomyOnly && straightSupport) hpTarget+(ftTarget-hpTarget)*(thRestLen/legRestLen)+Y*.012f
        else if (anatomyOnly || movement in setOf(Movement.LegExtension, Movement.LegCurl, Movement.LyingLegCurl)) {
            knTargetRaw
        } else {
            val poseHipRoot = pose.hips + pose.right * (if (poseIdx == 0) -0.15f else 0.15f)
            val poseLegVec = ftTarget - poseHipRoot
            val poseLegLen = poseLegVec.length().coerceAtLeast(0.08f)
            val poseLegAxis = poseLegVec * (1f / poseLegLen)
            val poseLegExt = (poseLegLen / 0.90f).coerceIn(0.20f, 1.0f)
            val actualLegSpan = (ftTarget - hpTarget).length().coerceAtLeast(0.08f)
            val legStraightBlend = smoothStep((poseLegExt - 0.86f) / 0.10f)
            val straightLegLen = (actualLegSpan / poseLegExt).coerceIn(legRestLen * 0.88f, legRestLen * 1.15f)
            val bentLegLen = (actualLegSpan / poseLegExt).coerceIn(legRestLen * 0.96f, legRestLen * 1.08f)
            val desiredLegLen = (bentLegLen * (1f - legStraightBlend) + straightLegLen * legStraightBlend)
                .coerceAtLeast(actualLegSpan + 0.0008f)
            val legScale = desiredLegLen / legRestLen
            val rawKneeOffset = knTargetRaw - poseHipRoot
            val kneePerp = rawKneeOffset - poseLegAxis * poseLegAxis.dot(rawKneeOffset)
            val legPole = if (kneePerp.length() > 1e-4f) kneePerp.unit()
                else if (rawKneeOffset.length() > 1e-4f) rawKneeOffset.unit()
                else (torsoFront - poseLegAxis * torsoFront.dot(poseLegAxis)).let {
                    if (it.length() > 1e-4f) it.unit() else torsoFront
                }
            solveAnatomicalHinge(hpTarget, ftTarget, thRestLen * legScale, cfRestLen * legScale, legPole)
        }
        // Progressively straighten each leg as its rear forefoot lands in the burpee plank.
        // During the step the anatomical knee still follows the authored bend and weight shift.
        var knTarget = if (!anatomyOnly && (movement == Movement.Burpee || movement == Movement.MountainClimber)) {
            val pitch = pose.footPitch?.get(poseIdx) ?: 0f
            val planted = smoothStep((pitch - .64f) / .28f)
            val plankKnee = hpTarget + (ftTarget - hpTarget) * (thRestLen / legRestLen) + Y * .012f
            supportedKnee * (1f - planted) + plankKnee * planted
        } else supportedKnee
        fun alignLeg(knee: V3) {
            val thVec = knee - hpTarget
            val thDir = thVec.unit()
            val thStretch = (thVec.length() / thRestLen).coerceIn(0.78f, 1.25f)
            val thighAnterior = thDir.cross(torsoRight).let {
                if (it.length() > 0.15f) it.unit()
                else (torsoFront - thDir * torsoFront.dot(thDir)).let { f -> if (f.length() > 1e-4f) f.unit() else torsoFront }
            }
            val (rThX, rThY, rThZ) = orthoBasisFromAxisAndHint(restThDir, Z)
            val (tThX, tThY, tThZ) = orthoBasisFromAxisAndHint(thDir, thighAnterior)
            bones[thBone].setRigidOrScaled(restHead(thBone), hpTarget, rThX, rThY, rThZ, tThX, tThY, tThZ, thStretch)

            // Calf (zero-twist rest knee frame + minimal-twist knee flexion around thighAnterior!)
            val cfVec = ftTarget - knee
            val cfDir = cfVec.unit()
            val cfStretch = (cfVec.length() / cfRestLen).coerceIn(0.80f, 1.25f)
            val rCfFront = minimalTwistFront(restThDir, restCfDir, rThZ)
            val (rCfX, rCfY, rCfZ) = orthoBasisFromAxisAndHint(restCfDir, rCfFront)
            val shinAnterior = if (thDir.dot(cfDir) > -0.96f) {
                minimalTwistFront(thDir, cfDir, thighAnterior)
            } else {
                cfDir.cross(torsoRight).let {
                    if (it.length() > 0.15f) it.unit()
                    else (torsoFront - cfDir * torsoFront.dot(cfDir)).let { f -> if (f.length() > 1e-4f) f.unit() else torsoFront }
                }
            }
            val (tCfX, tCfY, tCfZ) = orthoBasisFromAxisAndHint(cfDir, shinAnterior)
            bones[cfBone].setRigidOrScaled(restHead(cfBone), knee, rCfX, rCfY, rCfZ, tCfX, tCfY, tCfZ, cfStretch)
        }
        alignLeg(knTarget)
        if (kneeSample != null) {
            // Plant the skinned knee. The moving knee keeps its authored lift once clear of the floor.
            for (pass in 0..1) {
                val contact = model.kneeContactVertices[slot].minOfOrNull { index ->
                    skinVertex(bones, model.vb0[index].toInt(), model.vb1[index].toInt(), model.vw0[index],
                        model.vx[index], model.vy[index], model.vz[index],
                        kneeSample[0], kneeSample[1], kneeSample[2], 0, 1f)
                    kneeSample[1][0]
                } ?: break
                if (abs(contact) < .0001f || (!plantedKneelingFoot && contact >= 0f)) break
                knTarget -= Y * contact.coerceIn(-.06f,.06f)
                alignLeg(knTarget)
            }
        }

    }

    if (outBones != null) {
        outBones.clear()
        for (bm in bones) {
            outBones.add(
                AthleteBoneFrame(
                    rx = V3(bm.r00, bm.r10, bm.r20),
                    ry = V3(bm.r01, bm.r11, bm.r21),
                    rz = V3(bm.r02, bm.r12, bm.r22),
                    qw = bm.qw, qx = bm.qx, qy = bm.qy, qz = bm.qz,
                )
            )
        }
    }

    // Ponytail backrest/prone clearance drape (Female)
    val backrest = athleteHasBackrest(e)
    val ponytailPull = max(if (backrest) 1f else smoothStep((headFront.y - 0.25f) / 0.40f), smoothStep((-headFront.y - 0.20f) / 0.55f))
    val nVerts = model.vx.size
    if (b.sx == null || b.sx!!.size < nVerts) {
        b.sx = FloatArray(nVerts)
        b.sy = FloatArray(nVerts)
        b.sz = FloatArray(nVerts)
    }
    val sx = b.sx!!
    val sy = b.sy!!
    val sz = b.sz!!
    val ponyPivot = V3(0f, 1.63f, -0.09f)
    for (i in 0 until nVerts) {
        var rx = model.vx[i]; var ry = model.vy[i]; var rz = model.vz[i]
        val b0 = model.vb0[i].toInt() and 0xFF
        val b1 = model.vb1[i].toInt() and 0xFF
        val w0 = model.vw0[i]
        val fTag = model.vFingerTag[i].toInt() and 0xFF

        // C-infinity cylindrical finger & thumb wrap around bar/dumbbell handles on closed grips
        if (fTag != 0 && (b0 == 7 || b0 == 8)) {
            val fSlot = if (b0 == 7) 0 else 1
            val curl = curlPerSlot[fSlot]
            if (curl > 0.01f) {
                val rHa = restHead(b0); val rTa = restTail(b0)
                val rAlong = (rTa - rHa).unit()
                val rPalm = if (fSlot == 0) model.restPalmR else model.restPalmL
                val rAcross = rAlong.cross(rPalm).unit()
                if (fTag <= 100) {
                    val mcp = if (fSlot == 0) model.mcpR else model.mcpL
                    val dx = rx - mcp.x; val dy = ry - mcp.y; val dz = rz - mcp.z
                    val s = dx * rAlong.x + dy * rAlong.y + dz * rAlong.z
                    if (s > 0f) {
                        val u = dx * rAcross.x + dy * rAcross.y + dz * rAcross.z
                        val h = dx * rPalm.x + dy * rPalm.y + dz * rPalm.z
                        val kappa = curl / 0.022f
                        val rEff = 1f / kappa
                        val theta = (s * kappa).coerceAtMost(3.15f)
                        val d = rEff - h
                        val newAlong = d * sin(theta)
                        val newPalm = rEff - d * cos(theta)
                        rx = mcp.x + rAcross.x * u + rAlong.x * newAlong + rPalm.x * newPalm
                        ry = mcp.y + rAcross.y * u + rAlong.y * newAlong + rPalm.y * newPalm
                        rz = mcp.z + rAcross.z * u + rAlong.z * newAlong + rPalm.z * newPalm
                    }
                } else {
                    val thm = if (fSlot == 0) model.thumbR else model.thumbL
                    val inwardSign = if (fSlot == 0) -1f else 1f
                    val thAlong = (rAlong * 0.70f - rAcross * (inwardSign * 0.71f)).unit()
                    val thBend = (rPalm * 0.76f + rAcross * (inwardSign * 0.65f)).unit()
                    val thSide = thAlong.cross(thBend).unit()
                    val dx = rx - thm.x; val dy = ry - thm.y; val dz = rz - thm.z
                    val s = dx * thAlong.x + dy * thAlong.y + dz * thAlong.z
                    if (s > 0f) {
                        val u = dx * thSide.x + dy * thSide.y + dz * thSide.z
                        val h = dx * thBend.x + dy * thBend.y + dz * thBend.z
                        val kappa = curl / 0.026f
                        val rEff = 1f / kappa
                        val theta = (s * kappa).coerceAtMost(1.85f)
                        val d = rEff - h
                        val newAlong = d * sin(theta)
                        val newBend = rEff - d * cos(theta)
                        rx = thm.x + thSide.x * u + thAlong.x * newAlong + thBend.x * newBend
                        ry = thm.y + thSide.y * u + thAlong.y * newAlong + thBend.y * newBend
                        rz = thm.z + thSide.z * u + thAlong.z * newAlong + thBend.z * newBend
                    }
                }
            }
        }

        // Smooth ponytail drape over shoulder when against bench backrest or prone/supine
        if (!useMale && b0 == 0 && rz < -0.075f && ry < 1.68f && ponytailPull > 0.001f) {
            val dx = rx - ponyPivot.x; val dy = ry - ponyPivot.y; val dz = rz - ponyPivot.z
            val tailT = ((-dz).coerceAtLeast(0f) / 0.16f).coerceIn(0f, 1f)
            // Sweep ponytail sideward past the bench backrest (>0.24m lateral) and keep clear of floor
            rx = ponyPivot.x + dx + ponytailPull * (0.21f * tailT + 0.06f)
            ry = ponyPivot.y + dy + ponytailPull * 0.02f * tailT
            rz = ponyPivot.z + dz * (1f - 0.72f * ponytailPull) + ponytailPull * 0.05f
        }

        val blend = model.shoulderBlend[i]
        if (blend < 1f) {
            skinVertex(bones, b0, b1, w0, rx, ry, rz, sx, sy, sz, i, 1f)
        }
        if (blend > 0f) {
            val arm = if (rx < 0f) 3 else 4
            skinVertex(bones, arm, 2, model.shoulderArmWeight[i], rx, ry, rz, sx, sy, sz, i, blend)
        }
        // Elevate upper trapezius & clavicle shoulder girdle smoothly during positive shrug lift
        if (!anatomyOnly && pose.shoulderLift > 1e-4f) {
            val shY = (restHead(3).y + restHead(4).y) * 0.5f
            val chestWeight = (if (b0 == 2) w0 else 0f) + (if (b1 == 2 && b1 != b0) (1f - w0) else 0f)
            if (chestWeight > 0f) {
                val roundedField = shrugShoulderLiftWeight(rx,ry,shY)
                val lift = pose.shoulderLift * 0.42f * chestWeight * (1f - blend) * roundedField
                if (lift > 1e-5f) {
                    sx[i] += torsoUp.x * lift
                    sy[i] += torsoUp.y * lift
                    sz[i] += torsoUp.z * lift
                }
            }
        }
    }

    // Emit triangles cleanly into MeshBuilder
    val nTris = model.tv0.size
    for (ti in 0 until nTris) {
        val i0 = model.tv0[ti]; val i1 = model.tv1[ti]; val i2 = model.tv2[ti]
        val v0 = V3(sx[i0], sy[i0], sz[i0])
        val v1 = V3(sx[i1], sy[i1], sz[i1])
        val v2 = V3(sx[i2], sy[i2], sz[i2])

        val ux = v1.x - v0.x; val uy = v1.y - v0.y; val uz = v1.z - v0.z
        val wx = v2.x - v0.x; val wy = v2.y - v0.y; val wz = v2.z - v0.z
        val nx = uy * wz - uz * wy; val ny = uz * wx - ux * wz; val nz = ux * wy - uy * wx
        val lenSq = nx * nx + ny * ny + nz * nz
        val inv = if (lenSq > 1e-20f) 1f / sqrt(lenSq) else 0f
        val triN = if (inv > 0f) V3(nx * inv, ny * inv, nz * inv) else Y

        val tint = tints?.get(ti)
        b.faces.add(
            b.getFace(
                vertices = listOf(v0, v1, v2),
                color = tint?.color ?: baseColors[model.tPart[ti].toInt()],
                muscle = tint?.muscle,
                normals = listOf(triN, triN, triN),
                vertexColors = tint?.vertices,
            )
        )
    }
}

private fun skinVertex(
    bones: Array<Mat3Bone>, b0: Int, b1: Int, w0: Float, rx: Float, ry: Float, rz: Float,
    sx: FloatArray, sy: FloatArray, sz: FloatArray, i: Int, blend: Float,
) {
    val m0 = bones[b0]
    val x: Float
    val y: Float
    val z: Float
    if (w0 >= 0.996f || b0 == b1) {
        x = m0.m00 * rx + m0.m01 * ry + m0.m02 * rz + m0.tx
        y = m0.m10 * rx + m0.m11 * ry + m0.m12 * rz + m0.ty
        z = m0.m20 * rx + m0.m21 * ry + m0.m22 * rz + m0.tz
    } else {
        val m1 = bones[b1]
        val w1 = 1f - w0
        val dotQ = m0.qw * m1.qw + m0.qx * m1.qx + m0.qy * m1.qy + m0.qz * m1.qz
        val sign = if (dotQ < 0f) -w1 else w1
        var bw = m0.qw * w0 + m1.qw * sign
        var bx = m0.qx * w0 + m1.qx * sign
        var by = m0.qy * w0 + m1.qy * sign
        var bz = m0.qz * w0 + m1.qz * sign
        var bdw = m0.dw * w0 + m1.dw * sign
        var bdx = m0.dx * w0 + m1.dx * sign
        var bdy = m0.dy * w0 + m1.dy * sign
        var bdz = m0.dz * w0 + m1.dz * sign
        val qLen = sqrt((bw * bw + bx * bx + by * by + bz * bz).coerceAtLeast(1e-12f))
        val invQ = 1f / qLen
        bw *= invQ; bx *= invQ; by *= invQ; bz *= invQ
        bdw *= invQ; bdx *= invQ; bdy *= invQ; bdz *= invQ

        val c1x = by * rz - bz * ry
        val c1y = bz * rx - bx * rz
        val c1z = bx * ry - by * rx
        val c2x = by * c1z - bz * c1y
        val c2y = bz * c1x - bx * c1z
        val c2z = bx * c1y - by * c1x

        val dqtx = 2f * (-bdw * bx + bdx * bw - bdy * bz + bdz * by)
        val dqty = 2f * (-bdw * by + bdx * bz + bdy * bw - bdz * bx)
        val dqtz = 2f * (-bdw * bz - bdx * by + bdy * bx + bdz * bw)

        val sd0x = (m0.m00 - m0.r00) * rx + (m0.m01 - m0.r01) * ry + (m0.m02 - m0.r02) * rz + (m0.tx - m0.rtx)
        val sd0y = (m0.m10 - m0.r10) * rx + (m0.m11 - m0.r11) * ry + (m0.m12 - m0.r12) * rz + (m0.ty - m0.rty)
        val sd0z = (m0.m20 - m0.r20) * rx + (m0.m21 - m0.r21) * ry + (m0.m22 - m0.r22) * rz + (m0.tz - m0.rtz)

        val sd1x = (m1.m00 - m1.r00) * rx + (m1.m01 - m1.r01) * ry + (m1.m02 - m1.r02) * rz + (m1.tx - m1.rtx)
        val sd1y = (m1.m10 - m1.r10) * rx + (m1.m11 - m1.r11) * ry + (m1.m12 - m1.r12) * rz + (m1.ty - m1.rty)
        val sd1z = (m1.m20 - m1.r20) * rx + (m1.m21 - m1.r21) * ry + (m1.m22 - m1.r22) * rz + (m1.tz - m1.rtz)

        val dqx = rx + 2f * (bw * c1x + c2x) + dqtx + sd0x * w0 + sd1x * w1
        val dqy = ry + 2f * (bw * c1y + c2y) + dqty + sd0y * w0 + sd1y * w1
        val dqz = rz + 2f * (bw * c1z + c2z) + dqtz + sd0z * w0 + sd1z * w1

        // Compress extreme acute hip jackknives (>95 deg, e.g. Seated hamstring stretch) softly onto seated support without DQS lower-arc floor penetration
        val isHipJoint = (b0 == 1 && (b1 == 9 || b1 == 10)) || (b1 == 1 && (b0 == 9 || b0 == 10))
        val absDot = abs(dotQ)
        if (isHipJoint && absDot < 0.72f) {
            val lbsBlend = ((0.72f - absDot) / 0.40f).coerceIn(0f, 0.92f)
            val x0 = m0.m00 * rx + m0.m01 * ry + m0.m02 * rz + m0.tx
            val y0 = m0.m10 * rx + m0.m11 * ry + m0.m12 * rz + m0.ty
            val z0 = m0.m20 * rx + m0.m21 * ry + m0.m22 * rz + m0.tz
            val x1 = m1.m00 * rx + m1.m01 * ry + m1.m02 * rz + m1.tx
            val y1 = m1.m10 * rx + m1.m11 * ry + m1.m12 * rz + m1.ty
            val z1 = m1.m20 * rx + m1.m21 * ry + m1.m22 * rz + m1.tz
            x = dqx + ((x0 * w0 + x1 * w1) - dqx) * lbsBlend
            y = dqy + ((y0 * w0 + y1 * w1) - dqy) * lbsBlend
            z = dqz + ((z0 * w0 + z1 * w1) - dqz) * lbsBlend
        } else {
            x = dqx; y = dqy; z = dqz
        }
    }

    if (blend == 1f) {
        sx[i] = x
        sy[i] = y
        sz[i] = z
    } else {
        sx[i] += (x - sx[i]) * blend
        sy[i] += (y - sy[i]) * blend
        sz[i] += (z - sz[i]) * blend
    }
}
