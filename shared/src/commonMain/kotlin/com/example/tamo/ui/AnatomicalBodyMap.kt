package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

/**
 * Precision TAMO vector anatomy map supporting:
 * - Anatomically proportioned Front & Back athletic human views (side-by-side OR flippable)
 * - Segmented multi-head muscle geometry (clavicular/sternal pecs, 8-pack abs, serrated obliques,
 *   3-head quads + VMO teardrop, twin scapular rhomboids, V-taper lats, horseshoe triceps,
 *   gluteus medius/maximus, dual hamstrings & twin gastrocnemius heads + Achilles)
 * - Male & Female skeletal/muscular proportions matching ExerciseAthleteVariant
 * - 3 truthful modes: Primary/Secondary highlight, Stimulus Heatmap, Rank-Tier Overlay
 * - Interactive muscle tap detection + compact Share-Sticker silhouettes
 */

enum class MuscleMapVisualMode {
    PrimarySecondary,
    StimulusHeatmap,
    RankTier
}

enum class AnatomicalZone(
    val region: FlexMuscleRegion,
    val label: String,
    val backView: Boolean
) {
    Chest(FlexMuscleRegion.Chest, "Chest / Pectorals", false),
    FrontSideDelts(FlexMuscleRegion.Shoulders, "Front & Side Delts", false),
    Biceps(FlexMuscleRegion.Arms, "Biceps", false),
    ForearmsFront(FlexMuscleRegion.Arms, "Forearms", false),
    Abs(FlexMuscleRegion.Abs, "Abdominals", false),
    Obliques(FlexMuscleRegion.Abs, "Obliques", false),
    Quads(FlexMuscleRegion.Quadriceps, "Quadriceps", false),
    Adductors(FlexMuscleRegion.Glutes, "Hip Adductors", false),
    CalvesFront(FlexMuscleRegion.Calves, "Tibialis & Calves", false),

    UpperTraps(FlexMuscleRegion.Back, "Upper Trapezius", true),
    RearDelts(FlexMuscleRegion.Shoulders, "Rear Delts", true),
    MidBack(FlexMuscleRegion.Back, "Rhomboids & Mid Traps", true),
    Lats(FlexMuscleRegion.Back, "Latissimus Dorsi", true),
    Triceps(FlexMuscleRegion.Arms, "Triceps", true),
    ForearmsBack(FlexMuscleRegion.Arms, "Forearm Extensors", true),
    Erectors(FlexMuscleRegion.Back, "Spinal Erectors", true),
    Glutes(FlexMuscleRegion.Glutes, "Glutes", true),
    Hamstrings(FlexMuscleRegion.Hamstrings, "Hamstrings", true),
    CalvesBack(FlexMuscleRegion.Calves, "Gastrocnemius & Soleus", true)
}

data class AnatomicalMuscleVisualState(
    val primaryRegions: Set<FlexMuscleRegion> = emptySet(),
    val secondaryRegions: Set<FlexMuscleRegion> = emptySet(),
    val heatData: Map<FlexMuscleRegion, MuscleHeatDatum> = emptyMap(),
    val rankTiers: Map<FlexMuscleRegion, TamoRankTier?> = emptyMap(),
    val primaryZones: Set<AnatomicalZone> = emptySet(),
    val secondaryZones: Set<AnatomicalZone> = emptySet()
)

data class ExerciseAnatomyMapping(
    val primaryZones: Set<AnatomicalZone>,
    val secondaryZones: Set<AnatomicalZone>,
    val primaryLabel: String,
    val supportingLabel: String,
    val zoneMuscles: Map<AnatomicalZone, List<String>>,
    val emphasis: String = ""
)

private fun muscleToAnatomicalZones(m: Muscle): List<AnatomicalZone> = when (m) {
    Muscle.Pectorals -> listOf(AnatomicalZone.Chest)
    Muscle.FrontDelts, Muscle.SideDelts, Muscle.RotatorCuff -> listOf(AnatomicalZone.FrontSideDelts)
    Muscle.RearDelts -> listOf(AnatomicalZone.RearDelts)
    Muscle.Biceps, Muscle.Brachialis -> listOf(AnatomicalZone.Biceps)
    Muscle.Triceps -> listOf(AnatomicalZone.Triceps)
    Muscle.ForearmFlexors, Muscle.Brachioradialis -> listOf(AnatomicalZone.ForearmsFront, AnatomicalZone.ForearmsBack)
    Muscle.UpperTraps -> listOf(AnatomicalZone.UpperTraps)
    Muscle.Rhomboids, Muscle.MidLowerTraps -> listOf(AnatomicalZone.MidBack)
    Muscle.Lats -> listOf(AnatomicalZone.Lats)
    Muscle.Erectors -> listOf(AnatomicalZone.Erectors)
    Muscle.Abs, Muscle.HipFlexors -> listOf(AnatomicalZone.Abs)
    Muscle.Obliques, Muscle.Serratus -> listOf(AnatomicalZone.Obliques)
    Muscle.Quads -> listOf(AnatomicalZone.Quads)
    Muscle.Hamstrings -> listOf(AnatomicalZone.Hamstrings)
    Muscle.Glutes -> listOf(AnatomicalZone.Glutes)
    Muscle.Adductors -> listOf(AnatomicalZone.Adductors)
    Muscle.Gastrocnemius, Muscle.Soleus -> listOf(AnatomicalZone.CalvesBack, AnatomicalZone.CalvesFront)
    Muscle.TibialisAnterior -> listOf(AnatomicalZone.CalvesFront)
}

fun exerciseAnatomyMapping(
    exerciseName: String,
    fallbackGroup: String = "",
    targets: MuscleTargets? = muscleTargetsFor(exerciseName)
): ExerciseAnatomyMapping {
    if (targets != null) {
        val primZones = linkedSetOf<AnatomicalZone>()
        val secZones = linkedSetOf<AnatomicalZone>()
        val byZone = linkedMapOf<AnatomicalZone, MutableList<String>>()
        targets.primary.forEach { m ->
            muscleToAnatomicalZones(m).forEach { z ->
                primZones += z
                byZone.getOrPut(z) { mutableListOf() }.let { if (m.label !in it) it += m.label }
            }
        }
        targets.supporting.forEach { m ->
            muscleToAnatomicalZones(m).forEach { z ->
                if (z !in primZones) secZones += z
                byZone.getOrPut(z) { mutableListOf() }.let { if (m.label !in it) it += m.label }
            }
        }
        return ExerciseAnatomyMapping(
            primaryZones = primZones,
            secondaryZones = secZones,
            primaryLabel = targets.primaryLabel(),
            supportingLabel = targets.supportingLabel(),
            zoneMuscles = byZone,
            emphasis = targets.emphasis
        )
    }
    val fallbackPrim = when (fallbackGroup) {
        "Chest" -> setOf(AnatomicalZone.Chest)
        "Back" -> setOf(AnatomicalZone.Lats, AnatomicalZone.MidBack)
        "Shoulders" -> setOf(AnatomicalZone.FrontSideDelts, AnatomicalZone.RearDelts)
        "Arms" -> setOf(AnatomicalZone.Biceps, AnatomicalZone.Triceps)
        "Core" -> setOf(AnatomicalZone.Abs, AnatomicalZone.Obliques)
        "Legs" -> setOf(AnatomicalZone.Quads, AnatomicalZone.Hamstrings, AnatomicalZone.Glutes)
        "Full Body / Conditioning" -> setOf(AnatomicalZone.Chest, AnatomicalZone.Lats, AnatomicalZone.Quads, AnatomicalZone.Abs)
        else -> emptySet()
    }
    val byZone = fallbackPrim.associateWith { listOf(it.label) }
    return ExerciseAnatomyMapping(
        primaryZones = fallbackPrim,
        secondaryZones = emptySet(),
        primaryLabel = fallbackGroup.ifBlank { "General movement" },
        supportingLabel = "",
        zoneMuscles = byZone
    )
}

fun routineAnatomyMapping(exercises: List<Exercise>): ExerciseAnatomyMapping {
    val primZones = linkedSetOf<AnatomicalZone>()
    val secZones = linkedSetOf<AnatomicalZone>()
    val primNames = linkedSetOf<String>()
    val secNames = linkedSetOf<String>()
    val byZone = linkedMapOf<AnatomicalZone, MutableList<String>>()
    exercises.forEach { e ->
        val m = exerciseAnatomyMapping(e.name, e.muscle)
        primZones.addAll(m.primaryZones)
        secZones.addAll(m.secondaryZones)
        if (m.primaryLabel.isNotBlank()) primNames.addAll(m.primaryLabel.split(" · "))
        if (m.supportingLabel.isNotBlank()) secNames.addAll(m.supportingLabel.split(" · "))
        m.zoneMuscles.forEach { (z, names) ->
            val list = byZone.getOrPut(z) { mutableListOf() }
            names.forEach { if (it !in list) list += it }
        }
    }
    val cleanSec = (secZones - primZones).toSet()
    val cleanSecNames = (secNames - primNames).toList()
    return ExerciseAnatomyMapping(
        primaryZones = primZones,
        secondaryZones = cleanSec,
        primaryLabel = primNames.take(5).joinToString(" · "),
        supportingLabel = cleanSecNames.take(5).joinToString(" · "),
        zoneMuscles = byZone
    )
}

private data class ZonePoly(
    val zone: AnatomicalZone,
    val centerX: Float,
    val centerY: Float,
    val polygons: List<List<Pair<Float, Float>>>,
    val striations: List<Pair<Pair<Float, Float>, Pair<Float, Float>>> = emptyList()
)

private data class AnatomyProportions(
    val shW: Float,
    val chestW: Float,
    val waistW: Float,
    val hipW: Float,
    val legW: Float,
    val neckW: Float,
    val headW: Float,
    val jawWidth: Float,
    val trapTopY: Float,
    val pecDropY: Float
)

private fun anatomyProportions(female: Boolean): AnatomyProportions = if (female) {
    AnatomyProportions(
        shW = 0.89f,
        chestW = 0.87f,
        waistW = 0.79f,
        hipW = 1.04f,
        legW = 1.00f,
        neckW = 0.84f,
        headW = 0.96f,
        jawWidth = 0.90f,
        trapTopY = 42.5f,
        pecDropY = 64.5f
    )
} else {
    AnatomyProportions(
        shW = 1.05f,
        chestW = 1.03f,
        waistW = 0.91f,
        hipW = 0.94f,
        legW = 1.03f,
        neckW = 1.06f,
        headW = 1.00f,
        jawWidth = 1.02f,
        trapTopY = 40.0f,
        pecDropY = 69.5f
    )
}

/**
 * Shared perceptual heat ramp for Stimulus Heatmap mode so anatomical regions and legend swatches match cleanly.
 */
internal fun stimulusHeatColor(
    effectiveSets: Double,
    accent: Color,
    effectiveMono: Boolean,
    darkSurface: Boolean
): Color {
    val inactive = if (darkSurface) Color(0xFF1E2028) else Color(0xFFD2D3DA)
    if (effectiveSets <= 0.1) return inactive
    if (effectiveMono) {
        val base = if (darkSurface) Color(0xFFF3F4F6) else Color(0xFF141417)
        return when {
            effectiveSets < 4.0 -> base.copy(alpha = 0.34f)
            effectiveSets < 9.0 -> base.copy(alpha = 0.66f)
            else -> base
        }
    }
    return when {
        effectiveSets < 4.0 -> Color(0xFF3E688E)
        effectiveSets < 9.0 -> Color(0xFFE07D38)
        else -> accent
    }
}

/**
 * Builds crisp, interlocking organic muscle shapes in a 120 x 270 canvas space (X=60 spine center).
 * Distinct balanced Male and Female skeletal/muscular proportions with continuous arm-torso integration
 * and smooth natural athletic hip-thigh-calf curves.
 */
private fun buildAnatomicalZones(isBack: Boolean, female: Boolean): List<ZonePoly> {
    val p = anatomyProportions(female)
    val shW = p.shW
    val chestW = p.chestW
    val waistW = p.waistW
    val hipW = p.hipW
    val legW = p.legW
    val neckW = p.neckW

    fun sx(x: Float, factor: Float): Float = 60f + (x - 60f) * factor
    fun mirror(pts: List<Pair<Float, Float>>): List<Pair<Float, Float>> =
        pts.map { (x, y) -> (120f - x) to y }

    fun dual(pts: List<Pair<Float, Float>>) = listOf(pts, mirror(pts))
    fun dualLines(segs: List<Pair<Pair<Float, Float>, Pair<Float, Float>>>): List<Pair<Pair<Float, Float>, Pair<Float, Float>>> =
        segs + segs.map { (a, b) -> ((120f - a.first) to a.second) to ((120f - b.first) to b.second) }

    return if (!isBack) {
        // 1. Pectoralis Major (Male: broad sculpted chest · Female: curved anatomical pectoral contour)
        val pecL = if (female) {
            listOf(
                sx(58.4f, 1f) to 50.0f,
                sx(50.5f, chestW) to 48.2f,
                sx(42.0f, chestW) to 49.5f,
                sx(37.5f, shW) to 53.5f,
                sx(38.2f, chestW) to 60.0f,
                sx(43.8f, chestW) to p.pecDropY,
                sx(52.5f, chestW) to (p.pecDropY + 0.6f),
                sx(58.4f, 1f) to (p.pecDropY - 2.0f)
            )
        } else {
            listOf(
                sx(58.4f, 1f) to 48.2f,
                sx(47.0f, chestW) to 46.8f,
                sx(36.0f, shW) to 50.5f,
                sx(34.8f, shW) to 60.2f,
                sx(39.8f, chestW) to (p.pecDropY - 1.5f),
                sx(50.0f, chestW) to p.pecDropY,
                sx(58.4f, 1f) to (p.pecDropY - 2.2f)
            )
        }
        val pecStriations = dualLines(listOf((sx(56.5f, 1f) to 54.5f) to (sx(40.5f, chestW) to 57.5f)))

        // 2. Anterior & Lateral Deltoid Cap (smooth organic shoulder curve hugging upper arm)
        val deltL = listOf(
            sx(35.8f, shW) to 45.8f,
            sx(29.0f, shW) to 48.5f,
            sx(24.5f, shW) to 55.2f,
            sx(23.8f, shW) to 64.2f,
            sx(27.5f, shW) to 70.2f,
            sx(33.0f, shW) to 64.2f,
            sx(34.5f, shW) to 53.5f
        )
        val deltStriations = dualLines(listOf((sx(30f, shW) to 49.5f) to (sx(27f, shW) to 65f)))

        // 3. Biceps Brachii (tucked naturally alongside torso without detached oval gaps)
        val bicepL = listOf(
            sx(33.2f, shW) to 66.5f,
            sx(27.8f, shW) to 71.5f,
            sx(23.6f, shW) to 68.5f,
            sx(21.6f, shW) to 81.0f,
            sx(21.4f, shW) to 92.5f,
            sx(24.8f, shW) to 95.5f,
            sx(29.0f, shW) to 92.0f,
            sx(31.8f, shW) to 79.0f
        )
        val bicepStriations = dualLines(listOf((sx(27.2f, shW) to 73.5f) to (sx(25.2f, shW) to 91.5f)))

        // 4. Forearm Flexors & Brachioradialis (natural athletic length to wrist)
        val forearmL = listOf(
            sx(28.5f, shW) to 96.5f,
            sx(21.5f, shW) to 96.0f,
            sx(18.0f, shW) to 105.0f,
            sx(16.2f, shW) to 118.0f,
            sx(15.6f, shW) to 129.0f,
            sx(20.0f, shW) to 129.5f,
            sx(23.4f, shW) to 117.5f,
            sx(27.2f, shW) to 106.0f
        )
        val forearmStriations = dualLines(listOf((sx(21.8f, shW) to 100f) to (sx(18.2f, shW) to 124f)))

        // 5. Rectus Abdominis (organic sculpted 4-row paired blocks inside ribcage)
        val abTop = if (female) 68.5f else 71.0f
        val abRow1 = listOf(sx(52.2f, waistW) to abTop, sx(58.6f, 1f) to (abTop - 0.8f), sx(58.6f, 1f) to (abTop + 9.5f), sx(51.8f, waistW) to (abTop + 9.5f))
        val abRow2 = listOf(sx(51.8f, waistW) to (abTop + 11.2f), sx(58.6f, 1f) to (abTop + 11.2f), sx(58.6f, 1f) to (abTop + 21.5f), sx(52.0f, waistW) to (abTop + 21.5f))
        val abRow3 = listOf(sx(52.2f, waistW) to (abTop + 23.2f), sx(58.6f, 1f) to (abTop + 23.2f), sx(58.6f, 1f) to (abTop + 34.0f), sx(52.8f, waistW) to (abTop + 34.0f))
        val abLower = listOf(sx(53.2f, waistW) to (abTop + 35.8f), sx(58.6f, 1f) to (abTop + 35.8f), sx(58.6f, 1f) to 123.5f, sx(55.5f, waistW) to 118.5f)
        val absAll = dual(abRow1) + dual(abRow2) + dual(abRow3) + dual(abLower)

        // 6. External Obliques & Serratus Anterior ribs along flank
        val obliqueL = listOf(
            sx(41.2f, chestW) to (abTop - 0.5f),
            sx(50.2f, waistW) to (abTop + 1.5f),
            sx(50.6f, waistW) to 95.5f,
            sx(53.5f, waistW) to 116.5f,
            sx(56.2f, waistW) to 125.0f,
            sx(45.5f, hipW) to 119.5f,
            sx(42.5f, waistW) to 101.5f,
            sx(40.5f, chestW) to 84.5f
        )
        val obliqueStriations = dualLines(
            listOf(
                (sx(42.5f, chestW) to 76.5f) to (sx(49.2f, waistW) to 80.5f),
                (sx(43.0f, waistW) to 84.5f) to (sx(49.6f, waistW) to 88.5f)
            )
        )

        // 7. Adductors (smooth medial thigh contour eliminating spiky V notch)
        val adductorL = listOf(
            sx(58.5f, 1f) to 133.5f,
            sx(54.0f, hipW) to 131.0f,
            sx(51.5f, legW) to 151.5f,
            sx(52.5f, legW) to 164.5f,
            sx(56.6f, 1f) to 147.0f
        )

        // 8. Quadriceps: smooth interlocking Vastus Lateralis sweep + Rectus Femoris + VMO teardrop
        val vastusLatL = listOf(
            sx(42.2f, hipW) to 127.0f,
            sx(38.2f, hipW) to 139.0f,
            sx(37.8f, legW) to 157.5f,
            sx(40.4f, legW) to 176.5f,
            sx(44.2f, legW) to 178.0f,
            sx(45.5f, legW) to 149.0f
        )
        val rectusFemL = listOf(
            sx(49.5f, hipW) to 126.0f,
            sx(43.8f, hipW) to 128.0f,
            sx(46.2f, legW) to 153.0f,
            sx(45.6f, legW) to 177.0f,
            sx(49.2f, legW) to 180.5f,
            sx(51.8f, legW) to 152.5f
        )
        val vmoL = listOf(
            sx(52.2f, legW) to 154.5f,
            sx(49.8f, legW) to 167.0f,
            sx(49.8f, legW) to 181.5f,
            sx(53.8f, legW) to 181.5f,
            sx(55.4f, legW) to 168.5f
        )
        val quadAll = dual(vastusLatL) + dual(rectusFemL) + dual(vmoL)

        // 9. Calves Front: Tibialis Anterior + fuller athletic Medial Gastrocnemius flare
        val tibialisL = listOf(
            sx(41.8f, legW) to 196.5f,
            sx(45.8f, legW) to 196.5f,
            sx(46.4f, 1f) to 223.5f,
            sx(45.0f, 1f) to 239.5f,
            sx(42.6f, 1f) to 239.5f,
            sx(40.2f, legW) to 215.5f
        )
        val medCalfL = listOf(
            sx(47.4f, legW) to 197.5f,
            sx(52.8f, legW) to 204.0f,
            sx(52.6f, legW) to 219.5f,
            sx(47.6f, 1f) to 231.5f
        )

        listOf(
            ZonePoly(AnatomicalZone.Chest, 48f, 57f, dual(pecL), pecStriations),
            ZonePoly(AnatomicalZone.FrontSideDelts, 29f, 57f, dual(deltL), deltStriations),
            ZonePoly(AnatomicalZone.Biceps, 26f, 81f, dual(bicepL), bicepStriations),
            ZonePoly(AnatomicalZone.ForearmsFront, 21f, 113f, dual(forearmL), forearmStriations),
            ZonePoly(AnatomicalZone.Abs, 60f, 94f, absAll),
            ZonePoly(AnatomicalZone.Obliques, 47f, 95f, dual(obliqueL), obliqueStriations),
            ZonePoly(AnatomicalZone.Quads, 46f, 154f, quadAll),
            ZonePoly(AnatomicalZone.Adductors, 55f, 144f, dual(adductorL)),
            ZonePoly(AnatomicalZone.CalvesFront, 46f, 216f, dual(tibialisL) + dual(medCalfL))
        )
    } else {
        // BACK VIEW
        val trapL = listOf(
            sx(59.2f, 1f) to 32.8f,
            sx(54.2f, neckW) to 34.8f,
            sx(48.0f, shW) to p.trapTopY,
            sx(38.0f, shW) to 45.2f,
            sx(44.5f, shW) to 50.8f,
            sx(59.2f, 1f) to 54.8f
        )

        val rearDeltL = listOf(
            sx(36.8f, shW) to 45.8f,
            sx(28.5f, shW) to 48.5f,
            sx(24.0f, shW) to 56.0f,
            sx(23.6f, shW) to 65.2f,
            sx(30.2f, shW) to 68.5f,
            sx(35.8f, shW) to 59.5f
        )

        val midTrapLowerL = listOf(
            sx(59.2f, 1f) to 56.2f,
            sx(45.5f, shW) to 52.2f,
            sx(47.0f, 1f) to 66.8f,
            sx(52.8f, 1f) to 81.5f,
            sx(59.2f, 1f) to 85.2f
        )
        val infraspinatusL = listOf(
            sx(44.2f, shW) to 52.8f,
            sx(36.8f, shW) to 58.2f,
            sx(37.2f, shW) to 67.5f,
            sx(45.6f, 1f) to 66.8f
        )
        val midBackAll = dual(midTrapLowerL) + dual(infraspinatusL)

        val latL = listOf(
            sx(36.5f, shW) to 66.2f,
            sx(45.6f, 1f) to 68.8f,
            sx(51.4f, 1f) to 83.5f,
            sx(52.4f, waistW) to 103.5f,
            sx(44.5f, waistW) to 102.8f,
            sx(40.2f, chestW) to 86.2f,
            sx(35.2f, shW) to 72.5f
        )
        val latStriations = dualLines(listOf((sx(38.2f, shW) to 73.5f) to (sx(49.5f, waistW) to 94f)))

        val erectorL = listOf(
            sx(59f, 1f) to 86.8f,
            sx(53.8f, waistW) to 84.5f,
            sx(52.8f, waistW) to 107.0f,
            sx(55.5f, hipW) to 116.5f,
            sx(59f, 1f) to 115.5f
        )

        val tricepLatL = listOf(
            sx(29.0f, shW) to 68.5f,
            sx(23.5f, shW) to 67.5f,
            sx(21.4f, shW) to 81.0f,
            sx(24.0f, shW) to 90.5f,
            sx(28.2f, shW) to 85.8f
        )
        val tricepLongL = listOf(
            sx(34.5f, shW) to 65.5f,
            sx(29.8f, shW) to 69.0f,
            sx(28.5f, shW) to 86.8f,
            sx(25.2f, shW) to 94.5f,
            sx(29.2f, shW) to 94.2f,
            sx(32.5f, shW) to 80.5f
        )

        val forearmBackL = listOf(
            sx(28.5f, shW) to 96.5f,
            sx(21.5f, shW) to 96.0f,
            sx(17.8f, shW) to 106.0f,
            sx(16.0f, shW) to 119.5f,
            sx(15.6f, shW) to 129.0f,
            sx(20.0f, shW) to 129.5f,
            sx(23.4f, shW) to 116.5f,
            sx(27.2f, shW) to 105.0f
        )

        val gluteMedL = listOf(
            sx(53.2f, waistW) to 114.5f,
            sx(43.8f, hipW) to 115.5f,
            sx(39.4f, hipW) to 123.5f,
            sx(45.5f, hipW) to 125.0f,
            sx(54.2f, hipW) to 120.5f
        )
        val gluteMaxL = listOf(
            sx(58.8f, 1f) to 119.5f,
            sx(45.5f, hipW) to 125.5f,
            sx(39.0f, hipW) to 126.0f,
            sx(38.2f, hipW) to 137.5f,
            sx(41.5f, hipW) to 144.2f,
            sx(54.0f, hipW) to 144.8f,
            sx(58.8f, 1f) to 138.5f
        )

        val bicepFemL = listOf(
            sx(45.5f, hipW) to 146.5f,
            sx(39.0f, hipW) to 146.0f,
            sx(38.4f, legW) to 166.0f,
            sx(40.8f, legW) to 182.5f,
            sx(45.0f, legW) to 182.5f,
            sx(46.0f, legW) to 163.0f
        )
        val semitendL = listOf(
            sx(54.0f, hipW) to 146.5f,
            sx(47.0f, hipW) to 147.0f,
            sx(47.0f, legW) to 166.5f,
            sx(48.0f, legW) to 182.5f,
            sx(52.8f, legW) to 180.5f,
            sx(55.4f, legW) to 160.0f
        )

        val gastroLatL = listOf(
            sx(44.8f, legW) to 192.5f,
            sx(40.2f, legW) to 200.5f,
            sx(39.8f, legW) to 214.0f,
            sx(43.2f, 1f) to 221.5f,
            sx(45.8f, 1f) to 211.5f
        )
        val gastroMedL = listOf(
            sx(50.8f, legW) to 193.0f,
            sx(46.6f, legW) to 196.0f,
            sx(46.6f, 1f) to 214.5f,
            sx(48.6f, 1f) to 224.0f,
            sx(52.8f, legW) to 214.5f,
            sx(52.8f, legW) to 202.0f
        )
        val achillesL = listOf(
            sx(48.0f, 1f) to 224.5f,
            sx(43.6f, 1f) to 222.5f,
            sx(44.2f, 1f) to 243.5f,
            sx(47.6f, 1f) to 243.5f
        )

        listOf(
            ZonePoly(AnatomicalZone.UpperTraps, 60f, 44f, dual(trapL)),
            ZonePoly(AnatomicalZone.RearDelts, 29f, 57f, dual(rearDeltL)),
            ZonePoly(AnatomicalZone.MidBack, 52f, 67f, midBackAll),
            ZonePoly(AnatomicalZone.Lats, 44f, 85f, dual(latL), latStriations),
            ZonePoly(AnatomicalZone.Erectors, 55f, 101f, dual(erectorL)),
            ZonePoly(AnatomicalZone.Triceps, 27f, 80f, dual(tricepLatL) + dual(tricepLongL)),
            ZonePoly(AnatomicalZone.ForearmsBack, 21f, 113f, dual(forearmBackL)),
            ZonePoly(AnatomicalZone.Glutes, 48f, 131f, dual(gluteMedL) + dual(gluteMaxL)),
            ZonePoly(AnatomicalZone.Hamstrings, 46f, 165f, dual(bicepFemL) + dual(semitendL)),
            ZonePoly(AnatomicalZone.CalvesBack, 46f, 214f, dual(gastroLatL) + dual(gastroMedL) + dual(achillesL))
        )
    }
}

/**
 * Smooth closed Catmull-Rom cubic Bezier path generator for organic anatomical muscle bellies & human silhouette.
 * `tension` controls curve roundness (0.42 = organic muscle sweep, 0.25 = crisper tendinous separation).
 */
private fun buildAnatomicalPath(
    pts: List<Pair<Float, Float>>,
    sx: Float,
    sy: Float,
    softness: Float = 0.36f
): Path {
    val p = Path()
    val n = pts.size
    if (n < 3) return p
    val k = (softness * 1.15f).coerceIn(0.14f, 0.50f)

    p.moveTo(pts[0].first * sx, pts[0].second * sy)
    for (i in 0 until n) {
        val p0 = pts[(i - 1 + n) % n]
        val p1 = pts[i]
        val p2 = pts[(i + 1) % n]
        val p3 = pts[(i + 2) % n]

        val c1x = p1.first + (p2.first - p0.first) * (k / 2.2f)
        val c1y = p1.second + (p2.second - p0.second) * (k / 2.2f)
        val c2x = p2.first - (p3.first - p1.first) * (k / 2.2f)
        val c2y = p2.second - (p3.second - p1.second) * (k / 2.2f)

        p.cubicTo(
            c1x * sx, c1y * sy,
            c2x * sx, c2y * sy,
            p2.first * sx, p2.second * sy
        )
    }
    p.close()
    return p
}

private fun DrawScope.drawBodyBaseSilhouette(
    isBack: Boolean,
    female: Boolean,
    outlineColor: Color,
    bodyFill: Color,
    scaleX: Float,
    scaleY: Float
) {
    val p = anatomyProportions(female)
    val shW = p.shW
    val chestW = p.chestW
    val waistW = p.waistW
    val hipW = p.hipW
    val legW = p.legW
    val headW = p.headW
    val jawW = p.jawWidth
    val neckW = p.neckW
    fun sxv(x: Float, f: Float) = 60f + (x - 60f) * f
    fun sx(x: Float, f: Float) = 60f + (x - 60f) * f

    // 1. Sculpted Human Cranium & Jawline (balanced athletic proportions)
    val headPts = listOf(
        60f to 5.5f,
        sxv(67.6f, headW) to 7.8f,
        sxv(70.5f, headW) to 14.5f,
        sxv(69.6f, jawW) to 21.2f,
        sxv(66.8f, jawW) to 26.8f,
        sxv(62.8f, jawW) to 30.6f,
        60f to 31.2f,
        sxv(57.2f, jawW) to 30.6f,
        sxv(53.2f, jawW) to 26.8f,
        sxv(50.4f, jawW) to 21.2f,
        sxv(49.5f, headW) to 14.5f,
        sxv(52.4f, headW) to 7.8f
    )
    val headPath = buildAnatomicalPath(headPts, scaleX, scaleY, softness = 0.40f)
    drawPath(headPath, color = bodyFill)
    drawPath(headPath, color = outlineColor, style = Stroke(width = 1.05.dp.toPx(), join = StrokeJoin.Round))

    // Subtle ear contours
    val earOff = 10.4f * headW
    drawOval(
        color = bodyFill,
        topLeft = Offset((60f - earOff - 1.7f) * scaleX, 15.5f * scaleY),
        size = Size(2.1f * scaleX, 5.0f * scaleY)
    )
    drawOval(
        color = bodyFill,
        topLeft = Offset((60f + earOff - 0.4f) * scaleX, 15.5f * scaleY),
        size = Size(2.1f * scaleX, 5.0f * scaleY)
    )
    drawOval(
        color = outlineColor.copy(alpha = 0.65f),
        topLeft = Offset((60f - earOff - 1.7f) * scaleX, 15.5f * scaleY),
        size = Size(2.1f * scaleX, 5.0f * scaleY),
        style = Stroke(0.7.dp.toPx())
    )
    drawOval(
        color = outlineColor.copy(alpha = 0.65f),
        topLeft = Offset((60f + earOff - 0.4f) * scaleX, 15.5f * scaleY),
        size = Size(2.1f * scaleX, 5.0f * scaleY),
        style = Stroke(0.7.dp.toPx())
    )

    // 2. Smooth Continuous Athletic Human Contour (relaxed arms tucked cleanly beside torso, proportional hands/calves)
    val leftSide = listOf(
        sxv(54.8f, neckW) to 28.5f,
        sxv(54.2f, neckW) to 36.2f,
        sxv(45.5f, shW) to p.trapTopY,
        sxv(35.0f, shW) to 45.2f,
        sxv(24.0f, shW) to 51.5f,
        sxv(22.2f, shW) to 64.0f,
        sxv(20.2f, shW) to 81.0f,
        sxv(20.4f, shW) to 93.8f,
        sxv(16.6f, shW) to 107.0f,
        sxv(14.8f, shW) to 129.0f,
        // Streamlined natural hand silhouette
        sxv(13.0f, shW) to 134.5f,
        sxv(12.2f, shW) to 142.5f,
        sxv(14.8f, shW) to 145.5f,
        sxv(18.0f, shW) to 142.5f,
        sxv(19.6f, shW) to 135.5f,
        sxv(21.4f, shW) to 135.8f,
        sxv(20.6f, shW) to 130.5f,
        // Inner forearm & arm flowing naturally into axillary fold (no empty armpit gap)
        sxv(24.0f, shW) to 116.0f,
        sxv(28.5f, shW) to 100.5f,
        sxv(30.4f, shW) to 93.5f,
        sxv(33.4f, shW) to 79.0f,
        sxv(36.2f, shW) to 67.5f,
        // Torso waist -> smooth iliac -> trochanter/hip -> outer thigh (zero sharp pinch spikes!)
        sxv(38.8f, chestW) to 72.5f,
        sx(40.2f, waistW) to 88.0f,
        sx(40.8f, waistW) to 102.5f,
        sx(38.4f, hipW) to 120.5f,
        sx(37.2f, hipW) to 135.0f,
        // Outer leg: quad sweep -> knee -> fuller athletic gastroc -> ankle -> foot
        sx(36.8f, legW) to 155.5f,
        sx(39.4f, legW) to 176.0f,
        sx(40.5f, legW) to 188.0f,
        sx(38.8f, legW) to 206.0f,
        sx(39.6f, legW) to 221.5f,
        sx(42.6f, if (female) 1.01f else 0.99f) to 244.0f,
        41.0f to 256.5f,
        42.6f to 262.0f,
        49.2f to 262.0f,
        50.2f to 256.5f,
        48.6f to 244.5f,
        // Inner leg: medial calf curve -> inner knee -> fuller inner thigh -> pelvis saddle
        53.8f to 216.0f,
        54.0f to 204.0f,
        51.8f to 188.0f,
        55.0f to 171.0f,
        56.8f to 153.5f,
        58.8f to 145.0f
    )

    val rightSide = leftSide.asReversed().map { (x, y) -> (120f - x) to y }
    val bodyOutline = buildAnatomicalPath(leftSide + rightSide, scaleX, scaleY, softness = 0.34f)
    drawPath(bodyOutline, color = bodyFill)
    drawPath(bodyOutline, color = outlineColor, style = Stroke(width = 1.05.dp.toPx(), join = StrokeJoin.Round))

    // 3. Subtle Clinical Anatomical Guide Lines (clavicles, sternum/linea alba, refined knee tendinous ticks)
    val guideColor = outlineColor.copy(alpha = 0.42f)
    val thin = 0.70.dp.toPx()
    if (!isBack) {
        drawLine(guideColor, Offset(55.5f * scaleX, 32f * scaleY), Offset(60f * scaleX, 41.5f * scaleY), thin)
        drawLine(guideColor, Offset(64.5f * scaleX, 32f * scaleY), Offset(60f * scaleX, 41.5f * scaleY), thin)
        drawLine(guideColor, Offset(60f * scaleX, 42f * scaleY), Offset(sxv(37.5f, shW) * scaleX, 45f * scaleY), thin)
        drawLine(guideColor, Offset(60f * scaleX, 42f * scaleY), Offset(sxv(82.5f, shW) * scaleX, 45f * scaleY), thin)
        drawLine(guideColor, Offset(60f * scaleX, 47f * scaleY), Offset(60f * scaleX, 124f * scaleY), thin)
        // Subtle anatomical knee arcs instead of cartoon circles
        listOf(45.8f, 74.2f).forEach { kx ->
            drawArc(
                color = guideColor,
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset((kx - 3.2f) * scaleX, 184.5f * scaleY),
                size = Size(6.4f * scaleX, 4.5f * scaleY),
                style = Stroke(thin, cap = StrokeCap.Round)
            )
            drawArc(
                color = guideColor.copy(alpha = 0.28f),
                startAngle = 30f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset((kx - 2.8f) * scaleX, 187.5f * scaleY),
                size = Size(5.6f * scaleX, 4.2f * scaleY),
                style = Stroke(thin, cap = StrokeCap.Round)
            )
        }
    } else {
        drawLine(guideColor, Offset(60f * scaleX, 31.5f * scaleY), Offset(60f * scaleX, 118f * scaleY), thin)
        drawLine(guideColor, Offset(sxv(47f, shW) * scaleX, 53f * scaleY), Offset(sxv(37f, shW) * scaleX, 57f * scaleY), thin)
        drawLine(guideColor, Offset(sxv(73f, shW) * scaleX, 53f * scaleY), Offset(sxv(83f, shW) * scaleX, 57f * scaleY), thin)
        listOf(45.8f, 74.2f).forEach { kx ->
            drawLine(guideColor, Offset((kx - 3.4f) * scaleX, 187.5f * scaleY), Offset((kx + 3.4f) * scaleX, 187.5f * scaleY), thin, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun AnatomicalSilhouettePanel(
    isBack: Boolean,
    female: Boolean,
    mode: MuscleMapVisualMode,
    visualState: AnatomicalMuscleVisualState,
    selectedRegion: FlexMuscleRegion?,
    highlightPrimaryRed: Boolean,
    darkSurface: Boolean,
    onSelectRegion: ((FlexMuscleRegion, AnatomicalZone) -> Unit)?,
    accentOverride: Color? = null,
    anatomyFinish: FlexAnatomyFinish = LocalTamoFlexTheme.current.anatomyFinish,
    showStriations: Boolean = LocalTamoFlexTheme.current.anatomyFibers,
    buildOverride: FlexAnatomyBuild? = null,
    selectedZone: AnatomicalZone? = null,
    modifier: Modifier = Modifier
) {
    val flexTheme = LocalTamoFlexTheme.current
    val resolvedFemale = (buildOverride ?: flexTheme.anatomyBuild).resolveFemale(female)
    val accentColor = accentOverride ?: flexTheme.accentFill
    val zones = remember(isBack, resolvedFemale) { buildAnatomicalZones(isBack, resolvedFemale) }
    val bodyFill = if (darkSurface) Color(0xFF101115) else Color(0xFFE7E7E3)
    val baseLine = if (darkSurface) Color(0xFF42434E) else Color(0xFF9C9CA4)
    val seamLine = if (darkSurface) Color(0xFF0A0B0E) else Color(0xFFB5B5BC)
    val inactiveFill = if (darkSurface) Color(0xFF21222A) else Color(0xFFD2D2CC)
    val effectiveMono = anatomyFinish == FlexAnatomyFinish.Monochrome || !highlightPrimaryRed
    val useZoneLevel = visualState.primaryZones.isNotEmpty() || visualState.secondaryZones.isNotEmpty()
    val primaryFill = when {
        effectiveMono -> if (darkSurface) Color(0xFFF3F4F6) else Color(0xFF141417)
        else -> accentColor.copy(alpha = 0.84f)
    }
    val secondaryFill = when {
        effectiveMono -> if (darkSurface) Color(0xFF7D7E89) else Color(0xFF787880)
        else -> if (darkSurface) Color(0xFF477299) else Color(0xFF5D87B0)
    }

    Box(modifier.semantics { contentDescription = if (isBack) "Back anatomical muscle map" else "Front anatomical muscle map" }) {
        Canvas(
            Modifier
                .fillMaxSize()
                .then(
                    if (onSelectRegion != null) {
                        Modifier.pointerInput(zones) {
                            detectTapGestures { pos ->
                                val normX = (pos.x / size.width.coerceAtLeast(1)) * 120f
                                val normY = (pos.y / size.height.coerceAtLeast(1)) * 270f
                                val hit = zones.minByOrNull { z ->
                                    val dx = z.centerX - normX
                                    val dy = z.centerY - normY
                                    val symDx = (120f - z.centerX) - normX
                                    min(dx * dx + dy * dy, symDx * symDx + dy * dy)
                                }
                                if (hit != null) onSelectRegion(hit.zone.region, hit.zone)
                            }
                        }
                    } else Modifier
                )
        ) {
            val sx = size.width / 120f
            val sy = size.height / 270f

            drawBodyBaseSilhouette(isBack, resolvedFemale, baseLine, bodyFill, sx, sy)

            zones.forEach { zonePoly ->
                val reg = zonePoly.zone.region
                val isSelected = if (selectedZone != null) zonePoly.zone == selectedZone else selectedRegion == reg
                val isPrimary = if (useZoneLevel) zonePoly.zone in visualState.primaryZones else reg in visualState.primaryRegions
                val isSecondary = if (useZoneLevel) !isPrimary && zonePoly.zone in visualState.secondaryZones else !isPrimary && reg in visualState.secondaryRegions
                val isWireframe = anatomyFinish == FlexAnatomyFinish.Wireframe
                val activeIntensity = when (mode) {
                    MuscleMapVisualMode.PrimarySecondary -> when {
                        isPrimary -> 1.0f
                        isSecondary -> 0.55f
                        else -> 0f
                    }
                    MuscleMapVisualMode.StimulusHeatmap -> {
                        val eff = visualState.heatData[reg]?.effectiveSets ?: 0.0
                        when {
                            eff <= 0.1 -> 0f
                            eff < 4.0 -> 0.35f
                            eff < 9.0 -> 0.70f
                            else -> 1.0f
                        }
                    }
                    MuscleMapVisualMode.RankTier -> if (visualState.rankTiers[reg] != null) 1.0f else 0f
                }
                val baseColor = when (mode) {
                    MuscleMapVisualMode.PrimarySecondary -> when {
                        isPrimary -> primaryFill
                        isSecondary -> secondaryFill
                        else -> inactiveFill
                    }
                    MuscleMapVisualMode.StimulusHeatmap -> {
                        val eff = visualState.heatData[reg]?.effectiveSets ?: 0.0
                        stimulusHeatColor(eff, accentColor, effectiveMono, darkSurface)
                    }
                    MuscleMapVisualMode.RankTier -> {
                        val tier = visualState.rankTiers[reg]
                        if (tier != null) {
                            if (effectiveMono) primaryFill else tier.accentColor
                        } else inactiveFill
                    }
                }
                val selectedTint = if (effectiveMono) primaryFill else accentColor
                val fillColor = when {
                    isWireframe && activeIntensity > 0f -> baseColor.copy(alpha = if (darkSurface) 0.18f else 0.14f)
                    isWireframe && isSelected -> selectedTint.copy(alpha = if (darkSurface) 0.16f else 0.12f)
                    isWireframe -> Color.Transparent
                    isSelected -> lerp(baseColor, selectedTint, 0.22f)
                    else -> baseColor
                }

                val strokeColor = when {
                    isSelected -> selectedTint.copy(alpha = if (darkSurface) 0.96f else 0.90f)
                    isWireframe && activeIntensity > 0f -> when (mode) {
                        MuscleMapVisualMode.RankTier -> visualState.rankTiers[reg]?.accentColor ?: accentColor
                        else -> if (effectiveMono) primaryFill else accentColor
                    }.copy(alpha = if (activeIntensity >= 0.85f) 0.94f else 0.58f)
                    isWireframe -> baseLine.copy(alpha = 0.56f)
                    isPrimary && mode == MuscleMapVisualMode.PrimarySecondary && !effectiveMono ->
                        lerp(accentColor, Color.White, 0.16f).copy(alpha = 0.92f)
                    isSecondary && mode == MuscleMapVisualMode.PrimarySecondary && !effectiveMono ->
                        Color(0xFF7CA6CC).copy(alpha = 0.72f)
                    activeIntensity > 0f -> seamLine.copy(alpha = 0.72f)
                    else -> seamLine.copy(alpha = 0.78f)
                }
                val strokeWidth = when {
                    isSelected -> 1.35.dp.toPx()
                    isPrimary && mode == MuscleMapVisualMode.PrimarySecondary && !effectiveMono -> 1.15.dp.toPx()
                    isWireframe && activeIntensity >= 0.85f -> 1.25.dp.toPx()
                    isWireframe && activeIntensity > 0f -> 0.95.dp.toPx()
                    else -> 0.75.dp.toPx()
                }
                val zoneSoftness = if (zonePoly.zone == AnatomicalZone.Abs) 0.24f else 0.38f

                zonePoly.polygons.forEach { pts ->
                    if (pts.size >= 3) {
                        val p = buildAnatomicalPath(pts, sx, sy, softness = zoneSoftness)
                        if (isSelected) {
                            drawPath(
                                p,
                                color = selectedTint.copy(alpha = if (darkSurface) 0.24f else 0.16f),
                                style = Stroke(width = 2.8.dp.toPx(), join = StrokeJoin.Round)
                            )
                        } else if (isPrimary && mode == MuscleMapVisualMode.PrimarySecondary && !effectiveMono && !isWireframe) {
                            drawPath(
                                p,
                                color = accentColor.copy(alpha = if (darkSurface) 0.18f else 0.12f),
                                style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round)
                            )
                        }
                        if (fillColor.alpha > 0.005f) {
                            if (!isWireframe && anatomyFinish == FlexAnatomyFinish.Sculpted) {
                                drawPath(
                                    p,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            fillColor.copy(alpha = (fillColor.alpha * 1.0f).coerceAtMost(1f)),
                                            lerp(fillColor, Color.Black, if (darkSurface) 0.20f else 0.08f)
                                        )
                                    )
                                )
                            } else {
                                drawPath(p, color = fillColor)
                            }
                        }
                        drawPath(p, color = strokeColor, style = Stroke(width = strokeWidth, join = StrokeJoin.Round))
                    }
                }
                if (showStriations) {
                    zonePoly.striations.forEach { (start, end) ->
                        drawLine(
                            color = strokeColor.copy(alpha = if (isWireframe && activeIntensity > 0f) 0.78f else 0.65f),
                            start = Offset(start.first * sx, start.second * sy),
                            end = Offset(end.first * sx, end.second * sy),
                            strokeWidth = 0.65.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

/**
 * Editorial monochrome + Flex Accent side-by-side Front & Back Anatomical Body Map card
 * matching the Nothing-OS / TAMO aesthetic and `[ PRIMARY / SECONDARY ]` look.
 */
@Composable
fun AnatomicalDualBodyMapCard(
    title: String = "BODY MAP",
    subtitleTag: String = "[ PRIMARY / SECONDARY ]",
    caption: String = "Bright zones show the main target. Dim zones show supporting work.",
    female: Boolean,
    mode: MuscleMapVisualMode,
    visualState: AnatomicalMuscleVisualState,
    selectedRegion: FlexMuscleRegion? = null,
    highlightPrimaryRed: Boolean = true,
    darkCard: Boolean = true,
    onSelectRegion: ((FlexMuscleRegion, AnatomicalZone) -> Unit)? = null,
    anatomyFinish: FlexAnatomyFinish = LocalTamoFlexTheme.current.anatomyFinish,
    showStriations: Boolean = LocalTamoFlexTheme.current.anatomyFibers,
    buildOverride: FlexAnatomyBuild? = null,
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val bg = if (darkCard) Color(0xFF0D0D10) else MaterialTheme.colorScheme.surfaceContainerLow
    val panelBg = if (darkCard) Color(0xFF151519) else MaterialTheme.colorScheme.surface
    val border = if (darkCard) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant
    val labelInk = if (darkCard) Color(0xFFA0A0AA) else MaterialTheme.colorScheme.onSurfaceVariant
    val mono = LocalTamoType.current.mono

    Column(
        modifier
            .fillMaxWidth()
            .clip(IndustrialShape)
            .background(bg)
            .border(1.dp, border, IndustrialShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontFamily = mono, fontSize = 10.sp, letterSpacing = 1.3.sp, color = labelInk, fontWeight = FontWeight.Bold)
            Text(subtitleTag, fontFamily = mono, fontSize = 10.sp, letterSpacing = 1.0.sp, color = labelInk)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("FRONT" to false, "BACK" to true).forEach { (sideLabel, isBack) ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(panelBg)
                        .border(1.dp, border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(sideLabel, fontFamily = mono, fontSize = 9.5.sp, letterSpacing = 1.4.sp, color = labelInk)
                    AnatomicalSilhouettePanel(
                        isBack = isBack,
                        female = female,
                        mode = mode,
                        visualState = visualState,
                        selectedRegion = selectedRegion,
                        highlightPrimaryRed = highlightPrimaryRed,
                        darkSurface = darkCard,
                        onSelectRegion = onSelectRegion,
                        accentOverride = accentOverride,
                        anatomyFinish = anatomyFinish,
                        showStriations = showStriations,
                        buildOverride = buildOverride,
                        modifier = Modifier.width(108.dp).height(243.dp)
                    )
                }
            }
        }
        if (mode == MuscleMapVisualMode.StimulusHeatmap) {
            val resolvedAccent = accentOverride ?: LocalTamoFlexTheme.current.accentFill
            val isMono = anatomyFinish == FlexAnatomyFinish.Monochrome || !highlightPrimaryRed
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "Untrained" to stimulusHeatColor(0.0, resolvedAccent, isMono, darkCard),
                    "Light" to stimulusHeatColor(2.0, resolvedAccent, isMono, darkCard),
                    "Moderate" to stimulusHeatColor(6.0, resolvedAccent, isMono, darkCard),
                    "High" to stimulusHeatColor(10.0, resolvedAccent, isMono, darkCard)
                ).forEach { (lbl, clr) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(clr)
                                .border(0.5.dp, border, RoundedCornerShape(2.dp))
                        )
                        Text(lbl, fontFamily = mono, fontSize = 9.sp, color = labelInk)
                    }
                }
            }
        }
        if (caption.isNotBlank()) {
            Text(caption, fontSize = 11.5.sp, lineHeight = 16.sp, color = labelInk)
        }
    }
}

/**
 * Single flippable Front <-> Back Anatomical Inspector for Rank Screen.
 */
@Composable
fun AnatomicalFlippableBodyMap(
    female: Boolean,
    mode: MuscleMapVisualMode,
    visualState: AnatomicalMuscleVisualState,
    selectedRegion: FlexMuscleRegion? = null,
    highlightPrimaryRed: Boolean = true,
    darkSurface: Boolean = true,
    onSelectRegion: ((FlexMuscleRegion, AnatomicalZone) -> Unit)? = null,
    onOpenProgression: (() -> Unit)? = null,
    anatomyFinish: FlexAnatomyFinish = LocalTamoFlexTheme.current.anatomyFinish,
    showStriations: Boolean = LocalTamoFlexTheme.current.anatomyFibers,
    buildOverride: FlexAnatomyBuild? = null,
    modifier: Modifier = Modifier
) {
    var showBack by remember { mutableStateOf(false) }
    val mono = LocalTamoType.current.mono
    val border = if (darkSurface) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AnatomicalSilhouettePanel(
            isBack = showBack,
            female = female,
            mode = mode,
            visualState = visualState,
            selectedRegion = selectedRegion,
            highlightPrimaryRed = highlightPrimaryRed,
            darkSurface = darkSurface,
            onSelectRegion = onSelectRegion,
            anatomyFinish = anatomyFinish,
            showStriations = showStriations,
            buildOverride = buildOverride,
            modifier = Modifier.width(166.dp).height(374.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .heightIn(min = 38.dp)
                    .clip(CircleShape)
                    .background(if (darkSurface) Color(0xFF1A1B22) else MaterialTheme.colorScheme.surfaceContainer)
                    .border(0.75.dp, border, CircleShape)
                    .clickable { showBack = !showBack }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val iconTint = if (darkSurface) Color.White else MaterialTheme.colorScheme.onSurface
                Canvas(Modifier.size(14.dp)) {
                    val w = size.width; val h = size.height; val st = 1.4.dp.toPx()
                    drawLine(iconTint, Offset(w * 0.15f, h * 0.35f), Offset(w * 0.85f, h * 0.35f), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(iconTint, Offset(w * 0.65f, h * 0.18f), Offset(w * 0.85f, h * 0.35f), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(iconTint, Offset(w * 0.85f, h * 0.65f), Offset(w * 0.15f, h * 0.65f), strokeWidth = st, cap = StrokeCap.Round)
                    drawLine(iconTint, Offset(w * 0.35f, h * 0.82f), Offset(w * 0.15f, h * 0.65f), strokeWidth = st, cap = StrokeCap.Round)
                }
                Text(
                    if (showBack) "BACK VIEW · FLIP" else "FRONT VIEW · FLIP",
                    fontFamily = mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (darkSurface) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
            if (onOpenProgression != null) {
                Row(
                    Modifier
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .background(if (darkSurface) Color(0xFF1A1B22) else MaterialTheme.colorScheme.surfaceContainer)
                        .border(0.75.dp, border, CircleShape)
                        .clickable(onClick = onOpenProgression)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TREND →", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = signalInk())
                }
            }
        }
    }
}

/**
 * Sleek segmented control track (`Male | Female`, `Rank Tiers | 30D Heat`) avoiding pill clutter.
 */
@Composable
internal fun AnatomySegmentedSwitch(
    options: List<Pair<String, Boolean>>,
    onSelectIndex: (Int) -> Unit,
    darkSurface: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    modifier: Modifier = Modifier
) {
    val mono = LocalTamoType.current.mono
    val trackBg = if (darkSurface) Color(0xFF15161C) else MaterialTheme.colorScheme.surfaceContainerLow
    val trackBorder = if (darkSurface) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outlineVariant
    val activeBg = if (darkSurface) Color(0xFF282A35) else MaterialTheme.colorScheme.surface
    val activeFg = if (darkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val mutedFg = if (darkSurface) Color(0xFF8C8D98) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(trackBg)
            .border(1.dp, trackBorder, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { idx, (lbl, selected) ->
            Row(
                Modifier
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(if (selected) activeBg else Color.Transparent)
                    .clickable { onSelectIndex(idx) }
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (selected) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(LocalTamoFlexTheme.current.accentFill))
                }
                Text(
                    lbl,
                    fontFamily = mono,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) activeFg else mutedFg,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
internal fun AnatomyBuildSelectorRow(
    resolvedFemale: Boolean,
    label: String = "BUILD",
    onSelect: (FlexAnatomyBuild) -> Unit
) {
    val mono = LocalTamoType.current.mono
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontFamily = mono,
            fontSize = 9.5.sp,
            letterSpacing = 1.1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AnatomySegmentedSwitch(
            options = listOf("Male" to !resolvedFemale, "Female" to resolvedFemale),
            onSelectIndex = { idx -> onSelect(if (idx == 0) FlexAnatomyBuild.Male else FlexAnatomyBuild.Female) }
        )
    }
}

/**
 * Compact crisp anatomical figure for workout recap stickers & photo overlays.
 */
@Composable
fun AnatomicalStickerSilhouette(
    female: Boolean,
    primaryRegions: Set<FlexMuscleRegion>,
    secondaryRegions: Set<FlexMuscleRegion>,
    preferBack: Boolean = false,
    darkSurface: Boolean = true,
    accentOverride: Color? = null,
    highlightPrimaryRed: Boolean = true,
    anatomyFinish: FlexAnatomyFinish = LocalTamoFlexTheme.current.anatomyFinish,
    showStriations: Boolean = LocalTamoFlexTheme.current.anatomyFibers,
    buildOverride: FlexAnatomyBuild? = null,
    modifier: Modifier = Modifier
) {
    AnatomicalSilhouettePanel(
        isBack = preferBack,
        female = female,
        mode = MuscleMapVisualMode.PrimarySecondary,
        visualState = AnatomicalMuscleVisualState(primaryRegions, secondaryRegions),
        selectedRegion = null,
        highlightPrimaryRed = highlightPrimaryRed,
        darkSurface = darkSurface,
        onSelectRegion = null,
        accentOverride = accentOverride,
        anatomyFinish = anatomyFinish,
        showStriations = showStriations,
        buildOverride = buildOverride,
        modifier = modifier
    )
}

/**
 * Interactive Front & Back Target Muscle Anatomy Card for Exercises & Routines.
 * Highlights exact anatomical muscle heads (Primary glowing accent vs Supporting slate-blue)
 * and lets athletes tap any muscle group to inspect its role & open targeted exercises.
 */
@Composable
fun ExerciseTargetAnatomyCard(
    title: String = "TARGET MUSCLES",
    mapping: ExerciseAnatomyMapping,
    female: Boolean,
    cooldownFocus: Boolean = false,
    onSelectBuild: ((FlexAnatomyBuild) -> Unit)? = null,
    onInspectRegion: ((FlexMuscleRegion) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val mono = LocalTamoType.current.mono
    val flexTheme = LocalTamoFlexTheme.current
    val resolvedFemale = flexTheme.anatomyBuild.resolveFemale(female)
    val accent = flexTheme.accentFill
    val bg = Color(0xFF0D0E12)
    val panelBg = Color(0xFF14151B)
    val border = Color.White.copy(alpha = 0.13f)
    val muted = Color(0xFFA0A0AA)
    val defaultZone = remember(mapping) {
        mapping.primaryZones.firstOrNull() ?: mapping.secondaryZones.firstOrNull()
    }
    var tappedZone by remember(mapping) { mutableStateOf(defaultZone) }
    val visualState = remember(mapping) {
        AnatomicalMuscleVisualState(
            primaryZones = mapping.primaryZones,
            secondaryZones = mapping.secondaryZones
        )
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(IndustrialShape)
            .background(bg)
            .border(1.dp, border, IndustrialShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                Text(title, fontFamily = mono, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            if (onSelectBuild != null) {
                AnatomySegmentedSwitch(
                    options = listOf("M" to !resolvedFemale, "F" to resolvedFemale),
                    onSelectIndex = { idx -> onSelectBuild(if (idx == 0) FlexAnatomyBuild.Male else FlexAnatomyBuild.Female) },
                    darkSurface = true
                )
            } else {
                Text(if (resolvedFemale) "[ FEMALE ]" else "[ MALE ]", fontFamily = mono, fontSize = 9.5.sp, color = muted)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("FRONT" to false, "BACK" to true).forEach { (sideLabel, isBack) ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(panelBg)
                        .border(0.75.dp, border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(sideLabel, fontFamily = mono, fontSize = 9.5.sp, letterSpacing = 1.4.sp, color = muted)
                    AnatomicalSilhouettePanel(
                        isBack = isBack,
                        female = resolvedFemale,
                        mode = MuscleMapVisualMode.PrimarySecondary,
                        visualState = visualState,
                        selectedRegion = null,
                        selectedZone = tappedZone,
                        highlightPrimaryRed = true,
                        darkSurface = true,
                        onSelectRegion = { _, zone -> tappedZone = zone },
                        modifier = Modifier.width(108.dp).height(243.dp)
                    )
                }
            }
        }

        // Clear 3-swatch Target Role Legend
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(
                Triple(if (cooldownFocus) "Focus" else "Primary", accent, true),
                Triple(if (cooldownFocus) "Related" else "Supporting", Color(0xFF477299), false),
                Triple("Rested", Color(0xFF21222A), false)
            ).forEach { (lbl, clr, _) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(clr).border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(2.dp)))
                    Text(lbl, fontFamily = mono, fontSize = 9.5.sp, color = Color(0xFFB4B6C0))
                }
            }
        }

        // Interactive Tapped Zone Inspector
        tappedZone?.let { zone ->
            val roleLabel = when {
                zone in mapping.primaryZones -> if (cooldownFocus) "STRETCH FOCUS" else "PRIMARY TARGET"
                zone in mapping.secondaryZones -> if (cooldownFocus) "RELATED REGION" else "SUPPORTING SYNERGIST"
                else -> "NOT TARGETED"
            }
            val roleColor = when {
                zone in mapping.primaryZones -> flexTheme.accentInk
                zone in mapping.secondaryZones -> Color(0xFF7CA6CC)
                else -> muted
            }
            val muscleNames = mapping.zoneMuscles[zone]?.joinToString(" · ").orEmpty()
            HorizontalDivider(color = border)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(zone.label.uppercase(), fontFamily = mono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("· $roleLabel", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = roleColor)
                    }
                    Text(
                        if (muscleNames.isNotBlank()) muscleNames else "Tap a highlighted muscle group to inspect.",
                        fontSize = 11.5.sp,
                        color = muted
                    )
                }
                if (onInspectRegion != null) {
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF1D1E26))
                            .border(0.75.dp, border, CircleShape)
                            .clickable { onInspectRegion(zone.region) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("Details →", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = flexTheme.accentInk)
                    }
                }
            }
        }

        if (mapping.primaryLabel.isNotBlank() || mapping.supportingLabel.isNotBlank() || mapping.emphasis.isNotBlank()) {
            HorizontalDivider(color = border.copy(alpha = 0.65f))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (mapping.primaryLabel.isNotBlank()) {
                    Text(
                        "${if (cooldownFocus) "Focus" else "Primary"}: ${mapping.primaryLabel}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                if (mapping.supportingLabel.isNotBlank()) {
                    Text(
                        "Supporting: ${mapping.supportingLabel}",
                        fontSize = 11.5.sp,
                        color = muted
                    )
                }
                if (mapping.emphasis.isNotBlank()) {
                    Text(mapping.emphasis, fontSize = 11.sp, color = Color(0xFFB4B6C0))
                }
            }
        }
    }
}

/**
 * Compact dual Front + Back glowing mini preview strip for Routine cards & Exercise Progress headers.
 */
@Composable
fun AnatomicalSilhouetteStripPreview(
    female: Boolean,
    mapping: ExerciseAnatomyMapping,
    modifier: Modifier = Modifier
) {
    val visual = remember(mapping) {
        AnatomicalMuscleVisualState(primaryZones = mapping.primaryZones, secondaryZones = mapping.secondaryZones)
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(false, true).forEach { isBack ->
            AnatomicalSilhouettePanel(
                isBack = isBack,
                female = female,
                mode = MuscleMapVisualMode.PrimarySecondary,
                visualState = visual,
                selectedRegion = null,
                highlightPrimaryRed = true,
                darkSurface = true,
                onSelectRegion = null,
                modifier = Modifier.width(24.dp).height(54.dp)
            )
        }
    }
}
