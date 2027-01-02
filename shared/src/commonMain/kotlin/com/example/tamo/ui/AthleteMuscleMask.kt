package com.example.tamo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import kotlin.math.max

/**
 * Anatomical surface projections in the Blender athlete's rest coordinates.
 * Evaluate at shared vertices, so changing triangulation, pose or clothing
 * material cannot change which side of a region boundary a vertex belongs to.
 */
internal class AthleteMuscleMask(private val model: BakedBlenderAthlete) {
    private val coverage = Array(Muscle.entries.size) { ByteArray(model.vx.size) }

    init {
        val eligible = BooleanArray(model.vx.size)
        for (face in model.tPart.indices) if (BlenderPart.canHighlight(model.tPart[face].toInt())) {
            eligible[model.tv0[face]] = true
            eligible[model.tv1[face]] = true
            eligible[model.tv2[face]] = true
        }
        val shoulder = model.restHead(4)
        val torsoHeight = model.restTailY[1] - model.restHeadY[1]
        val limbFrames = listOf(3, 5, 9, 11).associateWith { bone ->
            Array(2) { side ->
                val root = model.restHead(bone + side)
                val delta = model.restTail(bone + side) - root
                LimbFrame(root, delta.unit(), delta.length(), if (side == 0) -1f else 1f)
            }
        }
        for (vertex in eligible.indices) {
            if (!eligible[vertex]) continue
            val point = V3(model.vx[vertex], model.vy[vertex], model.vz[vertex])
            val side = if (point.x < 0f) 0 else 1
            val x = abs(point.x)
            val width = x / shoulder.x
            val height = (point.y - model.restHeadY[1]) / torsoHeight
            val front = point.z
            val arm = limbFrames.getValue(3)[side].coordinates(point)
            val forearm = limbFrames.getValue(5)[side].coordinates(point)
            val thigh = limbFrames.getValue(9)[side].coordinates(point)
            val calf = limbFrames.getValue(11)[side].coordinates(point)

            fun mask(muscle: Muscle, strength: Float) {
                coverage[muscle.ordinal][vertex] = (255f * strength + .5f).toInt().toByte()
            }
            fun torso(cx: Float, cy: Float, rx: Float, ry: Float) = patch(width, height, cx, cy, rx, ry)
            val chest = feather(front, .022f, .068f)
            val back = feather(-front, .020f, .060f)
            val deltoid = patch(x - shoulder.x, point.y - shoulder.y, .037f, -.017f, .086f, .104f)
            // Restrict the shoulder cap to the outside/front/back, away from the axillary fold.
            mask(Muscle.FrontDelts, deltoid * feather(arm.front, .004f, .032f))
            mask(Muscle.SideDelts, deltoid * feather(arm.outside, .009f, .034f) *
                (1f - feather(abs(arm.front), .029f, .062f)))
            mask(Muscle.RearDelts, deltoid * feather(-arm.front, .008f, .035f))
            mask(Muscle.Pectorals, torso(.47f, .73f, .49f, .21f) * chest)
            mask(Muscle.Serratus, torso(.79f, .50f, .27f, .20f) * feather(front, -.019f, .060f))
            mask(Muscle.Abs, torso(0f, .38f, .50f, .28f) * chest)
            mask(Muscle.Obliques, torso(.68f, .31f, .34f, .26f) * feather(front, -.035f, .048f))
            mask(Muscle.UpperTraps, torso(.29f, .94f, .58f, .20f) *
                max(back, feather(height, .91f, 1.04f) * feather(-front, -.050f, .005f)))
            mask(Muscle.MidLowerTraps, torso(0f, .63f, .58f, .29f) * back)
            mask(Muscle.Rhomboids, torso(.48f, .76f, .33f, .16f) * back)
            mask(Muscle.Lats, torso(.64f, .47f, .44f, .30f) * back)
            mask(Muscle.RotatorCuff, torso(.83f, .76f, .29f, .18f) * feather(-front, .007f, .040f))
            mask(Muscle.Erectors, torso(0f, .30f, .38f, .29f) * back)

            mask(Muscle.Biceps, arm.band(.26f, .89f, .105f) * feather(arm.front, .007f, .031f))
            mask(Muscle.Triceps, arm.band(.18f, .95f, .110f) * feather(-arm.front, .007f, .031f))
            mask(Muscle.Brachialis, arm.band(.46f, .97f, .095f) * feather(arm.outside, .010f, .030f) *
                feather(arm.front, -.022f, .009f))
            mask(Muscle.Brachioradialis, forearm.band(.04f, .71f, .080f) * feather(forearm.outside, .007f, .027f))
            mask(Muscle.ForearmFlexors, forearm.band(.10f, .91f, .080f) * feather(forearm.front, .004f, .022f))

            mask(Muscle.Glutes, torso(.51f, .035f, .56f, .21f) * feather(-front, .022f, .057f))
            mask(Muscle.HipFlexors, torso(.42f, .075f, .39f, .15f) * feather(front, .034f, .071f))
            mask(Muscle.Quads, thigh.band(.12f, .93f, .145f) * feather(thigh.front, -.003f, .040f))
            mask(Muscle.Hamstrings, thigh.band(.16f, .91f, .145f) * feather(-thigh.front, .002f, .037f))
            mask(Muscle.Adductors, thigh.band(.11f, .76f, .115f) * feather(-thigh.outside, .018f, .041f))
            mask(Muscle.Gastrocnemius, calf.band(.08f, .56f, .085f) * feather(-calf.front, .004f, .033f))
            mask(Muscle.Soleus, calf.band(.45f, .77f, .085f) * feather(-calf.front, .005f, .026f))
            mask(Muscle.TibialisAnterior, calf.band(.10f, .79f, .070f) * feather(calf.front, .008f, .028f))
        }
    }

    fun strength(muscle: Muscle, vertex: Int): Int = coverage[muscle.ordinal][vertex].toInt() and 255

    private class LimbFrame(val root: V3, val axis: V3, val length: Float, val sign: Float) {
        private val anterior = (Z - axis * axis.dot(Z)).unit()
        private val lateral = anterior.cross(axis) * sign
        fun coordinates(point: V3): LimbPoint {
            val delta = point - root
            return LimbPoint(delta.dot(axis) / length, delta.dot(anterior), delta.dot(lateral))
        }
    }

    private data class LimbPoint(val fraction: Float, val front: Float, val outside: Float) {
        fun band(start: Float, end: Float, radius: Float): Float =
            feather(fraction, start, start + .09f) * (1f - feather(fraction, end - .09f, end)) *
                (1f - feather(front * front + outside * outside, radius * radius * .75f, radius * radius))
    }
}

private fun feather(value: Float, start: Float, end: Float): Float = smoothStep((value - start) / (end - start))

private fun patch(x: Float, y: Float, cx: Float, cy: Float, rx: Float, ry: Float): Float {
    val dx = (x - cx) / rx
    val dy = (y - cy) / ry
    return smoothStep((1f - dx * dx - dy * dy) / .36f)
}

internal data class AthleteMuscleSelection(val targets: MuscleTargets, val leftOnly: Set<Muscle>, val rightOnly: Set<Muscle>) {
    fun includes(muscle: Muscle, x: Float): Boolean =
        when (muscle) {
            in leftOnly -> x < 0f
            in rightOnly -> x > 0f
            else -> true
        }
}

private val athleteMuscleSelections by lazy {
    DemoExercises.mapNotNull { exercise ->
        val spec = exercise.animationSpec() ?: return@mapNotNull null
        val targets = muscleTargetsFor(spec.name) ?: return@mapNotNull null
        val selection = canonicalMuscleSelection(spec, targets)
        spec.id to (selection to selection.copy(leftOnly = selection.rightOnly, rightOnly = selection.leftOnly))
    }.toMap()
}

/** The pose recipe selects the working limb. Mirroring reflects the already
 * colored surface together with the equipment, so the selection mirrors once. */
internal fun athleteMuscleSelection(exercise: Exercise, flipLR: Boolean): AthleteMuscleSelection? {
    val spec = exercise.animationSpec() ?: return null
    val pair = athleteMuscleSelections[spec.id] ?: return null
    return if (flipLR) pair.second else pair.first
}

private fun canonicalMuscleSelection(spec: ExerciseAnimationSpec, targets: MuscleTargets): AthleteMuscleSelection {
    val all = targets.primary + targets.supporting
    val working = when (spec.movement) {
        Movement.OneArmRow -> all - Muscle.Erectors - Muscle.MidLowerTraps
        Movement.SidePlank -> all - Muscle.Abs
        Movement.BirdDog -> setOf(Muscle.Glutes)
        Movement.DeadBug -> setOf(Muscle.HipFlexors)
        Movement.LateralLunge -> all - Muscle.Abs - Muscle.Adductors
        Movement.Lunge, Movement.ForwardLunge, Movement.SplitSquat, Movement.StepUp,
        Movement.KneeHug, Movement.CableKickback, Movement.DonkeyKick, Movement.FireHydrant ->
            all - Muscle.Abs - Muscle.Obliques - Muscle.Adductors
        Movement.LegSwing, Movement.SingleCalf, Movement.QuadStretch, Movement.AnkleRock,
        Movement.CalfStretch, Movement.HipFlexorStretch, Movement.ChestStretch, Movement.Kickback -> all
        else -> when (spec.id) {
            "exercise.concentration_curl", "exercise.single_arm_cable_lateral_raise" -> all
            "exercise.single_leg_glute_bridge" -> setOf(Muscle.Glutes, Muscle.Hamstrings)
            else -> emptySet()
        }
    }
    val opposite = when (spec.movement) {
        Movement.BirdDog -> setOf(Muscle.FrontDelts)
        Movement.LateralLunge -> setOf(Muscle.Adductors)
        else -> emptySet()
    }
    return if (spec.canonicalRight) AthleteMuscleSelection(targets, opposite, working)
    else AthleteMuscleSelection(targets, working, opposite)
}

internal data class AthleteFaceTint(val color: Color, val vertices: List<Color>?, val muscle: Muscle)

internal fun BakedBlenderAthlete.buildMuscleTints(
    selection: AthleteMuscleSelection,
    baseColors: Array<Color>,
): Array<AthleteFaceTint?> {
    val masks = muscleMask
    val primary = IntArray(vx.size)
    val supporting = IntArray(vx.size)
    val strongest = arrayOfNulls<Muscle>(vx.size)
    for (muscle in selection.targets.supporting + selection.targets.primary) {
        val weights = if (muscle in selection.targets.primary) primary else supporting
        for (vertex in vx.indices) {
            val strength = masks.strength(muscle, vertex)
            if (strength <= weights[vertex] || !selection.includes(muscle, vx[vertex])) continue
            weights[vertex] = strength
            if (primary[vertex] == 0 || weights === primary) strongest[vertex] = muscle
        }
    }
    return Array(tPart.size) { face ->
        val part = tPart[face].toInt()
        if (!BlenderPart.canHighlight(part)) return@Array null
        val a = tv0[face]
        val b = tv1[face]
        val c = tv2[face]
        fun strength(i: Int) = max(primary[i], supporting[i])
        val best = if (strength(a) >= max(strength(b), strength(c))) a else if (strength(b) >= strength(c)) b else c
        val muscle = strongest[best] ?: return@Array null
        fun color(i: Int): Color {
            if (primary[i] == 255) return PrimaryMuscleColor
            val support = when (supporting[i]) {
                0 -> baseColors[part]
                255 -> SupportingMuscleColor
                else -> lerp(baseColors[part], SupportingMuscleColor, supporting[i] / 255f)
            }
            return if (primary[i] == 0) support else lerp(support, PrimaryMuscleColor, primary[i] / 255f)
        }
        val c0 = color(a)
        val c1 = color(b)
        val c2 = color(c)
        if (c0 == c1 && c1 == c2) AthleteFaceTint(c0, null, muscle)
        else AthleteFaceTint(lerp(lerp(c0, c1, .5f), c2, 1f / 3f), listOf(c0, c1, c2), muscle)
    }
}
