package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.*

/**
 * Workout Journal Split Classification, Editorial Recap Cards, Tested-vs-Estimated 1RM Strength Breakdown,
 * Session Comparison, and Interactive Hiking Elevation Profile Charts.
 */

enum class WorkoutSplitKind(val badge: String, val tagline: String) {
    PushDay("PUSH DAY", "Chest · Shoulders · Triceps"),
    PullDay("PULL DAY", "Back · Rear Delts · Biceps"),
    LegDay("LEG DAY", "Quads · Hamstrings · Glutes · Calves"),
    UpperBody("UPPER BODY", "Torso · Arms Balance"),
    LowerBody("LOWER BODY", "Legs · Core Foundation"),
    FullBody("FULL BODY", "Compound Full-Spectrum Session"),
    CustomWorkout("CUSTOM SESSION", "Personalized Training Block")
}

data class ExerciseJournalLine(
    val name: String,
    val workingSets: Int,
    val warmupSets: Int,
    val totalReps: Int,
    val volumeKg: Double,
    val bestSetSummary: String,
    val achievedPr: Boolean
)

data class WorkoutComparisonDelta(
    val previousWorkoutId: String,
    val previousTitle: String,
    val previousDayLabel: String,
    val volumeDeltaKg: Double,
    val setsDelta: Int,
    val durationDeltaSec: Int
)

data class WorkoutJournalSummary(
    val split: WorkoutSplitKind,
    val exercisesCount: Int,
    val workingSetsCount: Int,
    val totalReps: Int,
    val volumeKg: Double,
    val prsCount: Int,
    val primaryRegions: Set<FlexMuscleRegion>,
    val secondaryRegions: Set<FlexMuscleRegion>,
    val exerciseLines: List<ExerciseJournalLine>,
    val comparison: WorkoutComparisonDelta?
)

data class ExercisePrBreakdown(
    val exercise: Exercise,
    val heaviestLoadKg: Double?,
    val heaviestReps: Int,
    val maxReps: Int,
    val testedOneRepMaxKg: Double?,
    val estimatedOneRepMaxKg: Double?,
    val bestSessionVolumeKg: Double,
    val weekBestLabel: String,
    val monthBestLabel: String,
    val allTimeBestLabel: String,
    val previousVsCurrentDelta: String,
    val sessionsCount: Int
)

fun classifyWorkoutSplit(
    title: String,
    primaryRegions: Set<FlexMuscleRegion>,
    secondaryRegions: Set<FlexMuscleRegion> = emptySet()
): WorkoutSplitKind {
    val t = title.lowercase()
    return when {
        "push" in t || ("chest" in t && "tricep" in t) -> WorkoutSplitKind.PushDay
        "pull" in t || ("back" in t && "bicep" in t) -> WorkoutSplitKind.PullDay
        "leg" in t || "quad" in t || "posterior" in t -> WorkoutSplitKind.LegDay
        "upper" in t -> WorkoutSplitKind.UpperBody
        "lower" in t -> WorkoutSplitKind.LowerBody
        "full" in t || "whole" in t -> WorkoutSplitKind.FullBody
        else -> {
            val all = primaryRegions + secondaryRegions
            val hasUpper = all.any { it in setOf(FlexMuscleRegion.Chest, FlexMuscleRegion.Back, FlexMuscleRegion.Shoulders, FlexMuscleRegion.Arms) }
            val hasLower = all.any { it in setOf(FlexMuscleRegion.Quadriceps, FlexMuscleRegion.Hamstrings, FlexMuscleRegion.Glutes, FlexMuscleRegion.Calves) }
            when {
                hasUpper && hasLower -> WorkoutSplitKind.FullBody
                hasLower && !hasUpper -> WorkoutSplitKind.LegDay
                FlexMuscleRegion.Chest in primaryRegions && FlexMuscleRegion.Back !in primaryRegions -> WorkoutSplitKind.PushDay
                FlexMuscleRegion.Back in primaryRegions && FlexMuscleRegion.Chest !in primaryRegions -> WorkoutSplitKind.PullDay
                hasUpper -> WorkoutSplitKind.UpperBody
                else -> WorkoutSplitKind.CustomWorkout
            }
        }
    }
}

private fun muscleToRegionList(m: Muscle): List<FlexMuscleRegion> = when (m) {
    Muscle.Pectorals -> listOf(FlexMuscleRegion.Chest)
    Muscle.Lats, Muscle.Rhomboids, Muscle.MidLowerTraps, Muscle.UpperTraps, Muscle.Erectors -> listOf(FlexMuscleRegion.Back)
    Muscle.FrontDelts, Muscle.SideDelts, Muscle.RearDelts, Muscle.RotatorCuff -> listOf(FlexMuscleRegion.Shoulders)
    Muscle.Biceps, Muscle.Brachialis, Muscle.Triceps, Muscle.ForearmFlexors, Muscle.Brachioradialis -> listOf(FlexMuscleRegion.Arms)
    Muscle.Abs, Muscle.Obliques, Muscle.Serratus -> listOf(FlexMuscleRegion.Abs)
    Muscle.Quads -> listOf(FlexMuscleRegion.Quadriceps)
    Muscle.Hamstrings -> listOf(FlexMuscleRegion.Hamstrings)
    Muscle.Glutes, Muscle.HipFlexors, Muscle.Adductors -> listOf(FlexMuscleRegion.Glutes)
    Muscle.Gastrocnemius, Muscle.Soleus, Muscle.TibialisAnterior -> listOf(FlexMuscleRegion.Calves)
}

fun PrototypeState.computeWorkoutJournalSummary(workout: SavedWorkout): WorkoutJournalSummary {
    val exByName = exercises.associateBy { it.name }
    val wUnit = normalizeWeightUnit(weightUnit)
    val primaryRegs = linkedSetOf<FlexMuscleRegion>()
    val secondaryRegs = linkedSetOf<FlexMuscleRegion>()

    // Prior workouts before this workout to detect real PRs strictly without hindsight inflation
    val priorWorkouts = savedWorkouts.filter {
        it.id != workout.id && (workout.timestamp == 0L || it.timestamp < workout.timestamp)
    }

    fun priorBestScore(exName: String): Pair<Double, Int> {
        var bestLoad = 0.0
        var bestReps = 0
        val ex = exByName[exName]
        priorWorkouts.forEach { pw ->
            pw.sets[exName].orEmpty().forEach { r ->
                if (r.done && r.kind != SetKind.WarmUp && r.validFor(ex)) {
                    val kg = r.kg.toDoubleOrNull() ?: 0.0
                    val rp = r.reps.toIntOrNull() ?: 0
                    if (kg > bestLoad) bestLoad = kg
                    if (rp > bestReps) bestReps = rp
                }
            }
        }
        return bestLoad to bestReps
    }

    val lines = ArrayList<ExerciseJournalLine>(workout.sets.size)
    var totalWorking = 0
    var totalReps = 0
    var prsHit = 0
    var exactVol = 0.0

    workout.sets.forEach { (exName, rows) ->
        val ex = exByName[exName]
        val validWorking = rows.filter { it.done && it.kind != SetKind.WarmUp && it.validFor(ex) }
        val validWarmup = rows.count { it.done && it.kind == SetKind.WarmUp && it.validFor(ex) }
        val validAll = rows.filter { it.done && it.validFor(ex) }
        if (validAll.isEmpty()) return@forEach

        val unilateral = if (ex?.unilateral() == true) 2 else 1
        val exReps = validWorking.sumOf { (it.reps.toIntOrNull() ?: 0) * unilateral }
        val exVol = validAll.sumOf { r ->
            val kg = r.kg.toDoubleOrNull() ?: 0.0
            val rp = r.reps.toIntOrNull() ?: 0
            kg * rp * unilateral
        }
        exactVol += exVol
        totalWorking += validWorking.size
        totalReps += exReps

        if (ex?.purpose() == ExercisePurpose.Strength || ex == null) {
            val targets = muscleTargetsFor(exName)
            if (targets != null) {
                primaryRegs.addAll(targets.primary.flatMap(::muscleToRegionList))
                secondaryRegs.addAll(targets.supporting.flatMap(::muscleToRegionList))
            } else {
                when (ex?.muscle) {
                    "Chest" -> primaryRegs.add(FlexMuscleRegion.Chest)
                    "Back" -> primaryRegs.add(FlexMuscleRegion.Back)
                    "Shoulders" -> primaryRegs.add(FlexMuscleRegion.Shoulders)
                    "Arms" -> primaryRegs.add(FlexMuscleRegion.Arms)
                    "Core" -> primaryRegs.add(FlexMuscleRegion.Abs)
                    "Legs" -> primaryRegs.add(FlexMuscleRegion.Quadriceps)
                }
            }
        }

        val bestRow = validWorking.maxWithOrNull(
            compareBy<SetRow>({ it.kg.toDoubleOrNull() ?: 0.0 }, { it.reps.toIntOrNull() ?: 0 })
        ) ?: validAll.first()
        val bestLoad = bestRow.kg.toDoubleOrNull() ?: 0.0
        val bestReps = bestRow.reps.toIntOrNull() ?: 0
        val bestSummary = when {
            ex?.tracking()?.timed() == true -> "${bestRow.reps} sec"
            ex?.tracking()?.loaded() == true && bestLoad > 0.0 -> "${formatLoadWithUnit(bestLoad, wUnit)} × $bestReps"
            else -> "$bestReps reps"
        }

        val (prevBestLoad, prevBestReps) = priorBestScore(exName)
        val isPr = priorWorkouts.any { exName in it.sets } && when {
            ex?.tracking()?.loaded() == true -> (bestLoad > prevBestLoad + 0.05) || (bestLoad >= prevBestLoad - 0.05 && bestReps > prevBestReps)
            else -> bestReps > prevBestReps && prevBestReps > 0
        }
        if (isPr) prsHit++

        lines += ExerciseJournalLine(
            name = exName,
            workingSets = validWorking.size,
            warmupSets = validWarmup,
            totalReps = exReps,
            volumeKg = exVol,
            bestSetSummary = bestSummary,
            achievedPr = isPr
        )
    }

    val cleanSecondary = (secondaryRegs - primaryRegs).toSet()
    val split = classifyWorkoutSplit(workout.title, primaryRegs, cleanSecondary)

    // Compare against the most recent previous session sharing title or split
    val prevComparable = priorWorkouts
        .sortedByDescending { it.timestamp }
        .firstOrNull { pw ->
            pw.title.equals(workout.title, ignoreCase = true) ||
                split == classifyWorkoutSplit(pw.title, emptySet())
        }
    val comparison = prevComparable?.let { pw ->
        val prevSetsCount = pw.sets.entries.sumOf { (n, rs) ->
            val ex = exByName[n]
            rs.count { it.done && it.kind != SetKind.WarmUp && it.validFor(ex) }
        }
        WorkoutComparisonDelta(
            previousWorkoutId = pw.id,
            previousTitle = pw.title,
            previousDayLabel = if (pw.timestamp > 0L) shortDay(localDay(pw.timestamp)) else "Previous",
            volumeDeltaKg = exactVol - pw.volumeKg,
            setsDelta = totalWorking - prevSetsCount,
            durationDeltaSec = workout.duration - pw.duration
        )
    }

    val effectiveVol = if (workout.volumeKg > 0.0 && exactVol <= 0.0) workout.volumeKg else exactVol

    return WorkoutJournalSummary(
        split = split,
        exercisesCount = lines.size,
        workingSetsCount = totalWorking,
        totalReps = totalReps,
        volumeKg = effectiveVol,
        prsCount = prsHit,
        primaryRegions = primaryRegs,
        secondaryRegions = cleanSecondary,
        exerciseLines = lines.sortedByDescending { it.volumeKg },
        comparison = comparison
    )
}

/**
 * Separates actual tested single-rep max (1-rep valid set) from Epley-estimated 1RM (2–12 reps),
 * never mislabeling an estimated projection as a tested 1RM.
 */
fun PrototypeState.computeExercisePrBreakdown(exercise: Exercise, nowMs: Long = epochMillis()): ExercisePrBreakdown {
    val wUnit = normalizeWeightUnit(weightUnit)
    val pts = exercisePoints(exercise.name, "Lifetime")
    val weekCutoff = nowMs - 7L * 86_400_000L
    val monthCutoff = nowMs - 30L * 86_400_000L

    var heaviestLoad: Double? = null
    var heaviestReps = 0
    var maxReps = 0
    var tested1Rm: Double? = null
    var est1Rm: Double? = null
    var bestVol = 0.0
    var weekBest = 0.0
    var monthBest = 0.0

    pts.forEach { p ->
        if (p.volume > bestVol) bestVol = p.volume
        val valid = p.rows.filter { it.done && it.kind != SetKind.WarmUp && it.validFor(exercise) }
        valid.forEach { r ->
            val kg = r.kg.toDoubleOrNull() ?: 0.0
            val reps = r.reps.toIntOrNull() ?: 0
            if (reps > maxReps) maxReps = reps
            if (exercise.tracking().loaded() && kg > 0.0) {
                val curHeaviest = heaviestLoad
                if (curHeaviest == null || kg > curHeaviest || (kg == curHeaviest && reps > heaviestReps)) {
                    heaviestLoad = kg
                    heaviestReps = reps
                }
                if (reps == 1 && (tested1Rm == null || kg > tested1Rm!!)) {
                    tested1Rm = kg
                } else if (reps in 2..12) {
                    val e = kg * (1.0 + reps / 30.0)
                    if (est1Rm == null || e > est1Rm!!) est1Rm = e
                }
                val ts = p.workout.timestamp
                if (ts >= weekCutoff && kg > weekBest) weekBest = kg
                if (ts >= monthCutoff && kg > monthBest) monthBest = kg
            } else {
                val ts = p.workout.timestamp
                if (ts >= weekCutoff && reps > weekBest) weekBest = reps.toDouble()
                if (ts >= monthCutoff && reps > monthBest) monthBest = reps.toDouble()
            }
        }
    }

    val loaded = exercise.tracking().loaded()
    val weekStr = if (weekBest > 0.0) (if (loaded) formatLoadWithUnit(weekBest, wUnit) else "${weekBest.roundToInt()} reps") else "—"
    val monthStr = if (monthBest > 0.0) (if (loaded) formatLoadWithUnit(monthBest, wUnit) else "${monthBest.roundToInt()} reps") else "—"
    val allTimeStr = when {
        loaded && heaviestLoad != null -> "${formatLoadWithUnit(heaviestLoad, wUnit)} × $heaviestReps"
        maxReps > 0 -> "$maxReps reps"
        else -> "—"
    }

    val stats = computeExerciseProgression(exercise.name, FlexPeriodWindow.ALL)
    return ExercisePrBreakdown(
        exercise = exercise,
        heaviestLoadKg = heaviestLoad,
        heaviestReps = heaviestReps,
        maxReps = maxReps,
        testedOneRepMaxKg = tested1Rm,
        estimatedOneRepMaxKg = est1Rm,
        bestSessionVolumeKg = bestVol,
        weekBestLabel = weekStr,
        monthBestLabel = monthStr,
        allTimeBestLabel = allTimeStr,
        previousVsCurrentDelta = stats.totalImprovementLabel,
        sessionsCount = pts.size
    )
}

/**
 * Editorial Workout Recap Card tailored by split type (Push / Pull / Leg / Upper / Lower / Full / Custom)
 * with optional gym photo header, TAMO athlete attribution, Doto split title,
 * 3-column metrics (DURATION / VOLUME / SETS), and top exercises breakdown.
 */
@Composable
fun EditorialWorkoutRecapCard(
    workoutTitle: String,
    timestampMs: Long,
    durationSec: Int,
    journal: WorkoutJournalSummary,
    athleteName: String,
    weightUnit: String,
    attachedPhoto: ImageBitmap? = null,
    darkCard: Boolean = true,
    compactBodyPreview: Boolean = true,
    female: Boolean = false,
    estKcal: Int = 0,
    holdSeconds: Int = 0,
    modifier: Modifier = Modifier
) {
    val mono = LocalTamoType.current.mono
    val wUnit = normalizeWeightUnit(weightUnit).uppercase()
    val bg = if (darkCard) Color(0xFF0C0D11) else Color(0xFFFAFAFA)
    val panelSurface = if (darkCard) Color(0xFF14151B) else Color(0xFFF0F0EC)
    val ink = if (darkCard) Color(0xFFF6F6F8) else Color(0xFF111114)
    val muted = if (darkCard) Color(0xFF9C9CA8) else Color(0xFF5A5A62)
    val border = if (darkCard) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)
    val accentBar = when (journal.split) {
        WorkoutSplitKind.PushDay -> Signal
        WorkoutSplitKind.PullDay -> Color(0xFF38BDF8)
        WorkoutSplitKind.LegDay -> Color(0xFFE0A938)
        WorkoutSplitKind.UpperBody -> Color(0xFF34D399)
        WorkoutSplitKind.LowerBody -> Color(0xFFF59E0B)
        WorkoutSplitKind.FullBody -> Color(0xFFA855F7)
        WorkoutSplitKind.CustomWorkout -> Signal
    }

    val durationText = remember(durationSec) {
        val h = durationSec / 3600
        val m = (durationSec % 3600) / 60
        when {
            h > 0 -> "${h}h ${m}m"
            durationSec in 1..59 -> clock(durationSec)
            else -> "${max(1, m)}m"
        }
    }
    val dateLabel = remember(timestampMs) {
        if (timestampMs > 0L) shortDay(localDay(timestampMs)).uppercase() else "TODAY"
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(IndustrialShape)
            .background(bg)
            .border(1.dp, border, IndustrialShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (attachedPhoto != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 260.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black)
            ) {
                Image(
                    bitmap = attachedPhoto,
                    contentDescription = "$workoutTitle gym photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Split signature strip + Athlete attribution
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.width(3.dp).height(14.dp).clip(CircleShape).background(accentBar))
                Text(
                    athleteName.ifBlank { "Athlete" },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (journal.prsCount > 0) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Signal.copy(alpha = 0.2f))
                            .border(1.dp, Signal.copy(alpha = 0.55f), CircleShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("${journal.prsCount} PR", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF7A7C))
                    }
                }
                Text(journal.split.badge, fontFamily = mono, fontSize = 9.5.sp, letterSpacing = 1.1.sp, color = accentBar, fontWeight = FontWeight.Bold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(dateLabel, fontFamily = mono, fontSize = 9.5.sp, letterSpacing = 1.1.sp, color = muted)
                if (estKcal > 0) {
                    Text("~${estKcal} KCAL · ${journal.exercisesCount} EX", fontFamily = mono, fontSize = 9.5.sp, color = muted)
                }
            }
            Text(
                workoutTitle,
                fontFamily = LocalTamoType.current.dots,
                fontSize = 23.sp,
                lineHeight = 27.sp,
                letterSpacing = (-0.2).sp,
                color = ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        HorizontalDivider(color = border.copy(alpha = 0.55f))

        // Editorial 3-column metrics (DURATION · VOLUME · SETS) inside recessed card shelf
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(panelSurface)
                .border(0.75.dp, border.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("DURATION", fontFamily = mono, fontSize = 9.sp, letterSpacing = 1.0.sp, color = muted)
                Text(durationText, fontFamily = LocalTamoType.current.heading, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ink)
            }
            Column(Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (journal.volumeKg > 0.0) "VOLUME" else "REPS", fontFamily = mono, fontSize = 9.sp, letterSpacing = 1.0.sp, color = muted)
                Text(
                    if (journal.volumeKg > 0.0) "${formatVolume(journal.volumeKg, weightUnit)} $wUnit" else "${journal.totalReps}",
                    fontFamily = LocalTamoType.current.heading,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    maxLines = 1
                )
            }
            Column(Modifier.weight(0.7f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("SETS", fontFamily = mono, fontSize = 9.sp, letterSpacing = 1.0.sp, color = muted)
                Text("${journal.workingSetsCount}", fontFamily = LocalTamoType.current.heading, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ink)
            }
        }

        if (holdSeconds > 0) {
            Text(
                "Timed work · $holdSeconds sec hold/carry excluded from repetition volume.",
                fontSize = 11.sp,
                color = muted
            )
        }

        if (journal.exerciseLines.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                journal.exerciseLines.take(5).forEach { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(line.name, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (line.achievedPr) {
                                    Text("PR", fontFamily = mono, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = flexAccentInk())
                                }
                            }
                            if (line.bestSetSummary.isNotBlank()) {
                                Text(
                                    "Best: ${line.bestSetSummary} · ${line.workingSets} ${if (line.workingSets == 1) "set" else "sets"}",
                                    fontFamily = mono,
                                    fontSize = 10.sp,
                                    color = muted,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (line.volumeKg > 0.0) "${formatVolume(line.volumeKg, weightUnit)} $wUnit" else "${line.totalReps} reps",
                            fontFamily = mono,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ink.copy(alpha = 0.82f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (compactBodyPreview && (journal.primaryRegions.isNotEmpty() || journal.secondaryRegions.isNotEmpty())) {
            HorizontalDivider(color = border.copy(alpha = 0.55f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("MUSCLES TRAINED", fontFamily = mono, fontSize = 9.5.sp, letterSpacing = 1.0.sp, color = muted)
                    Text(
                        journal.primaryRegions.joinToString(" · ") { it.title }.ifBlank { "General conditioning" },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ink
                    )
                    if (journal.secondaryRegions.isNotEmpty()) {
                        Text(
                            "Supporting: ${journal.secondaryRegions.joinToString(" · ") { it.title }}",
                            fontSize = 11.sp,
                            color = muted
                        )
                    }
                }
                Row(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(panelSurface)
                        .border(0.75.dp, border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnatomicalStickerSilhouette(female, journal.primaryRegions, journal.secondaryRegions, preferBack = false, darkSurface = darkCard, modifier = Modifier.width(38.dp).height(85.dp))
                    AnatomicalStickerSilhouette(female, journal.primaryRegions, journal.secondaryRegions, preferBack = true, darkSurface = darkCard, modifier = Modifier.width(38.dp).height(85.dp))
                }
            }
        }
    }
}

/**
 * Interactive Hiking Elevation Profile Chart with Distance on X-axis and Altitude on Y-axis.
 * Distinguishes Uphill (Signal Red) vs Downhill (Cyan) vs Flat (Slate) and lets users scrub/tap any section.
 */
@Composable
fun InteractiveElevationProfileChart(
    profilePoints: List<ElevationProfilePoint>,
    imperial: Boolean = false,
    altitudeSource: AltitudeSource = AltitudeSource.GpsFiltered,
    modifier: Modifier = Modifier
) {
    val mono = LocalTamoType.current.mono
    if (profilePoints.size < 2) {
        Panel(compact = true, modifier = modifier) {
            Kicker("ELEVATION PROFILE")
            Text(
                "No altitude points recorded for this session. Outdoor GPS hikes automatically capture elevation profile data.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var selectedIdx by remember(profilePoints.size) { mutableIntStateOf(profilePoints.lastIndex) }
    val minEle = remember(profilePoints) { profilePoints.minOf { it.elevationM } }
    val maxEle = remember(profilePoints) { profilePoints.maxOf { it.elevationM } }
    val totalDistKm = remember(profilePoints) { (profilePoints.last().distanceKm - profilePoints.first().distanceKm).coerceAtLeast(0.05) }
    val selected = profilePoints[selectedIdx.coerceIn(0, profilePoints.lastIndex)]
    val distScale = if (imperial) 0.621371 else 1.0
    val distUnit = if (imperial) "mi" else "km"

    Panel(dark = true, modifier = modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Kicker("ELEVATION PROFILE", red = true)
                Text(
                    "${selected.elevationM.roundToInt()} m alt · ${if (selected.gradientPct >= 0) "+" else ""}${number(selected.gradientPct)}% grade",
                    fontFamily = mono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            StatusPill(altitudeSource.badge, active = altitudeSource.measured)
        }

        val spanEle = (maxEle - minEle).coerceAtLeast(8.0)
        Box(
            Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF141418))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                .pointerInput(profilePoints) {
                    detectTapGestures { pos ->
                        val frac = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        selectedIdx = (frac * (profilePoints.size - 1)).roundToInt().coerceIn(0, profilePoints.lastIndex)
                    }
                }
                .pointerInput(profilePoints) {
                    detectHorizontalDragGestures { change, _ ->
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        selectedIdx = (frac * (profilePoints.size - 1)).roundToInt().coerceIn(0, profilePoints.lastIndex)
                    }
                }
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                fun xFor(pt: ElevationProfilePoint): Float =
                    (((pt.distanceKm - profilePoints.first().distanceKm) / totalDistKm).toFloat().coerceIn(0f, 1f)) * w
                fun yFor(ele: Double): Float =
                    h - (((ele - minEle) / spanEle).toFloat().coerceIn(0f, 1f)) * (h - 10f) - 5f

                // Grid lines
                for (g in 0..2) {
                    val gy = h * g / 2f
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1.dp.toPx())
                }

                // Soft under-curve fill
                val fillPath = Path().apply {
                    moveTo(xFor(profilePoints.first()), h)
                    profilePoints.forEach { pt -> lineTo(xFor(pt), yFor(pt.elevationM)) }
                    lineTo(xFor(profilePoints.last()), h)
                    close()
                }
                drawPath(fillPath, Brush.verticalGradient(listOf(Signal.copy(alpha = 0.28f), Color.Transparent)))

                // Colored uphill/downhill/flat route elevation segments
                for (i in 1 until profilePoints.size) {
                    val a = profilePoints[i - 1]
                    val b = profilePoints[i]
                    val segColor = when (b.direction) {
                        SlopeDirection.Uphill -> Signal
                        SlopeDirection.Downhill -> Color(0xFF38BDF8)
                        SlopeDirection.Flat -> Color(0xFFA0A0AA)
                    }
                    drawLine(
                        color = segColor,
                        start = Offset(xFor(a), yFor(a.elevationM)),
                        end = Offset(xFor(b), yFor(b.elevationM)),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Active scrub cursor
                val cx = xFor(selected)
                val cy = yFor(selected.elevationM)
                drawLine(Color.White.copy(alpha = 0.35f), Offset(cx, 0f), Offset(cx, h), strokeWidth = 1.dp.toPx())
                drawCircle(Color.Black, radius = 5.5.dp.toPx(), center = Offset(cx, cy))
                drawCircle(Signal, radius = 3.8.dp.toPx(), center = Offset(cx, cy))
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "At ${shareDistance(selected.distanceKm * distScale)} $distUnit · Min ${minEle.roundToInt()} m / Max ${maxEle.roundToInt()} m",
                fontFamily = mono,
                fontSize = 10.sp,
                color = Color(0xFFA0A0AA)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("UP", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Signal)
                Text("DOWN", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
            }
        }
    }
}
