package com.example.tamo.ui

import androidx.compose.ui.graphics.Color
import kotlin.math.*

/**
 * Deterministic, transparent, multi-pillar fitness ranking engine for TAMO.
 *
 * Ranks: Bronze -> Silver -> Gold -> Platinum -> Diamond -> Elite -> Champion.
 * Scoring spans 0..1000 normalized Rank Points across 5 fair pillars so lighter lifters,
 * calisthenics athletes, runners, hikers, and strength trainees advance without weight bias
 * or duplicate-submission farming.
 */

enum class TamoRankTier(
    val title: String,
    val minScore: Int,
    val nextThreshold: Int,
    val accentColor: Color,
    val emblemSides: Int
) {
    Bronze("Bronze", 0, 120, Color(0xFFA97142), 5),
    Silver("Silver", 120, 250, Color(0xFFA6AAB4), 6),
    Gold("Gold", 250, 400, Color(0xFFE0A938), 6),
    Platinum("Platinum", 400, 550, Color(0xFF38BDF8), 7),
    Diamond("Diamond", 550, 700, Color(0xFFA855F7), 8),
    Elite("Elite", 700, 850, Color(0xFFFF6668), 8),
    Champion("Champion", 850, 1000, Color(0xFFD71921), 10)
}

data class RankPillarBreakdown(
    val id: String,
    val title: String,
    val points: Int,
    val maxPoints: Int,
    val summaryValue: String,
    val formulaNote: String
) {
    val progress: Float get() = if (maxPoints <= 0) 0f else (points.toFloat() / maxPoints).coerceIn(0f, 1f)
}

data class RankSimulatorInput(
    val weeklySessionsTarget: Int = 0,
    val extraWeeksConsistent: Int = 0,
    val extraPrsCount: Int = 0,
    val extraHikeElevationM: Int = 0,
    val extraCardioKm: Int = 0
)

data class TamoRankSnapshot(
    val tier: TamoRankTier,
    val division: String,
    val displayTitle: String,
    val totalScore: Int,
    val tierProgress: Float,
    val pointsToNextTier: Int,
    val nextRankLabel: String,
    val pillars: List<RankPillarBreakdown>,
    val qualifiedWorkouts: Int,
    val qualifiedActivities: Int,
    val recentMilestones: List<String>
)

private val RANK_DIVISION_NUMERALS = listOf("III", "II", "I")

fun rankTierForScore(score: Int): TamoRankTier =
    TamoRankTier.entries.lastOrNull { score >= it.minScore } ?: TamoRankTier.Bronze

fun PrototypeState.computeTamoRank(
    sim: RankSimulatorInput? = null,
    nowMs: Long = epochMillis()
): TamoRankSnapshot {
    val exByName = exercises.associateBy { it.name }
    val bodyKg = bodyWeightKg().coerceIn(35.0, 220.0)
    val metricNow = computeAchievementMetrics(nowMs)

    // 1. Filter strictly valid, non-farmable workouts & activities (daily cap = 2 each per calendar day)
    val workoutCountsByDay = HashMap<String, Int>()
    val qualifiedWorkouts = savedWorkouts
        .sortedBy { it.timestamp }
        .filter { w ->
            val validSets = w.sets.entries.sumOf { (exName, rows) ->
                val ex = exByName[exName]
                rows.count { it.done && it.validFor(ex) }
            }
            val validDuration = w.duration >= 120 || validSets >= 2
            if (validSets <= 0 || !validDuration) return@filter false
            val dayKey = if (w.timestamp > 0L) localDay(w.timestamp) else "undated-${w.id.take(4)}"
            val prev = workoutCountsByDay[dayKey] ?: 0
            if (prev >= 2) false else {
                workoutCountsByDay[dayKey] = prev + 1
                true
            }
        }

    val actCountsByDay = HashMap<String, Int>()
    val qualifiedActivities = savedActivities
        .sortedBy { it.timestamp }
        .filter { a ->
            val dist = a.routePoints.takeIf { it.size >= 2 }?.let { routeDistanceKm(it) } ?: (a.distanceKm() ?: 0.0)
            val def = ActivityDefinitions.find { it.name == a.type }
            val meetsMetric = if (def?.metric == ActivityMetric.Kilometres) dist >= 0.05 || a.routePoints.size >= 2 else true
            if (a.duration < 180 || !meetsMetric) return@filter false
            val dayKey = if (a.timestamp > 0L) localDay(a.timestamp) else "undated-${a.id.take(4)}"
            val prev = actCountsByDay[dayKey] ?: 0
            if (prev >= 2) false else {
                actCountsByDay[dayKey] = prev + 1
                true
            }
        }

    val extraSessions = if (sim != null) {
        (sim.weeklySessionsTarget.coerceIn(0, 7) * sim.extraWeeksConsistent.coerceIn(0, 52))
    } else 0

    // Pillar 1: Consistency (0..260 pts) — rewards rolling 30d sustainable cadence (~16 days/mo) + streaks
    val cutoff30 = nowMs - 30L * 86_400_000L
    val activeDays30 = (qualifiedWorkouts.filter { it.timestamp >= cutoff30 }.map { localDay(it.timestamp) } +
        qualifiedActivities.filter { it.timestamp >= cutoff30 }.map { localDay(it.timestamp) })
        .toSet().size
    val simActiveDaysAdd = if (sim != null) min(10, sim.extraWeeksConsistent * min(4, sim.weeklySessionsTarget)) else 0
    val effActiveDays30 = (activeDays30 + simActiveDaysAdd).coerceAtMost(22)
    val streakContribution = min(65, (metricNow.bestStreakDays + (sim?.extraWeeksConsistent ?: 0) * 3) * 3)
    val perfectWeekBonus = min(55, (metricNow.perfectWeekMetCount + (sim?.extraWeeksConsistent ?: 0) / 2) * 14)
    val consistencyPts = ((effActiveDays30 / 18.0).coerceAtMost(1.0) * 140.0).roundToInt() + streakContribution + perfectWeekBonus
    val boundedConsistency = consistencyPts.coerceIn(0, 260)

    // Pillar 2: Session Volume & Quality (0..200 pts) — smooth sqrt scaling so beginners earn Bronze/Silver early
    val totalQualified = qualifiedWorkouts.size + qualifiedActivities.size + extraSessions
    val sessionPts = (sqrt(totalQualified.toDouble()) * 24.5).roundToInt().coerceIn(0, 200)

    // Pillar 3: Relative Strength Progression & PRs (0..220 pts) — body-weight fair (ratio + rep overload + distinct PRs)
    var bestRelRatio = 0.0
    qualifiedWorkouts.forEach { w ->
        w.sets.forEach { (exName, rows) ->
            val ex = exByName[exName] ?: return@forEach
            if (ex.purpose() != ExercisePurpose.Strength || !ex.tracking().loaded()) return@forEach
            rows.filter { it.done && it.kind != SetKind.WarmUp && it.validFor(ex) }.forEach { r ->
                val e1rm = r.estimated1RmKg() ?: 0.0
                val rel = e1rm / bodyKg
                if (rel > bestRelRatio) bestRelRatio = rel
            }
        }
    }
    val prsCount = metricNow.personalRecordEventsCount + (sim?.extraPrsCount ?: 0)
    val overloadCount = metricNow.progressionImprovementCount + (sim?.extraPrsCount ?: 0)
    val relScore = ((bestRelRatio / 2.0).coerceAtMost(1.0) * 75.0).roundToInt()
    val prScore = (sqrt(prsCount.toDouble()) * 26.0).roundToInt().coerceAtMost(85)
    val varietyScore = min(60, metricNow.distinctRecordExercisesCount * 5 + min(15, overloadCount * 2))
    val strengthPts = (relScore + prScore + varietyScore).coerceIn(0, 220)

    // Pillar 4: Endurance, Cardio & Hiking Elevation (0..170 pts)
    val totalCardioKm = qualifiedActivities.sumOf { a ->
        a.routePoints.takeIf { it.size >= 2 }?.let { routeDistanceKm(it) } ?: (a.distanceKm() ?: 0.0)
    } + (sim?.extraCardioKm ?: 0)
    val totalHikeEleGainM = metricNow.hikingTotalElevationGainM + (sim?.extraHikeElevationM ?: 0)
    val totalMoveHours = qualifiedActivities.sumOf { it.duration } / 3600.0
    val distPts = (sqrt(totalCardioKm) * 8.5).roundToInt().coerceAtMost(75)
    val elePts = (sqrt(totalHikeEleGainM) * 1.15).roundToInt().coerceAtMost(60)
    val durPts = (sqrt(totalMoveHours) * 9.0).roundToInt().coerceAtMost(35)
    val endurancePts = (distPts + elePts + durPts).coerceIn(0, 170)

    // Pillar 5: Mastery, Muscle Balance & Achievements (0..150 pts)
    val heat30 = computeMuscleHeatMap(FlexPeriodWindow.D30, nowMs)
    val trainedRegions = heat30.count { it.effectiveSets >= 2.0 }
    val balancePts = ((trainedRegions / 9.0) * 45.0).roundToInt()
    val achPts = ((achievementCompletionPercent() / 100.0) * 70.0).roundToInt()
    val companionPts = ((level - 1).coerceAtLeast(0) * 3).coerceAtMost(35)
    val masteryPts = (balancePts + achPts + companionPts).coerceIn(0, 150)

    val totalScore = (boundedConsistency + sessionPts + strengthPts + endurancePts + masteryPts).coerceIn(0, 1000)
    val tier = rankTierForScore(totalScore)
    val span = (tier.nextThreshold - tier.minScore).coerceAtLeast(1)
    val inTierFrac = ((totalScore - tier.minScore).toFloat() / span).coerceIn(0f, 1f)
    val divIndex = when {
        tier == TamoRankTier.Champion && totalScore >= 960 -> 2
        inTierFrac < 0.34f -> 0
        inTierFrac < 0.67f -> 1
        else -> 2
    }
    val division = RANK_DIVISION_NUMERALS[divIndex]
    val nextTier = TamoRankTier.entries.getOrNull(tier.ordinal + 1)
    val nextTargetScore = if (divIndex < 2) {
        tier.minScore + (((divIndex + 1) * span) / 3.0).roundToInt()
    } else {
        nextTier?.minScore ?: 1000
    }
    val pointsToNext = (nextTargetScore - totalScore).coerceAtLeast(0)
    val nextLabel = when {
        totalScore >= 1000 -> "Peak Rank Reached"
        divIndex < 2 -> "${tier.title.uppercase()} ${RANK_DIVISION_NUMERALS[divIndex + 1]}"
        nextTier != null -> "${nextTier.title.uppercase()} III"
        else -> "CHAMPION APEX"
    }

    val pillars = listOf(
        RankPillarBreakdown(
            id = "consistency",
            title = "Consistency & Streaks",
            points = boundedConsistency,
            maxPoints = 260,
            summaryValue = "$effActiveDays30 active days (30D) · ${metricNow.bestStreakDays}d best streak",
            formulaNote = "Counts max 1 active day per calendar date; rest days protect your recovery."
        ),
        RankPillarBreakdown(
            id = "sessions",
            title = "Completed Training",
            points = sessionPts,
            maxPoints = 200,
            summaryValue = "${qualifiedWorkouts.size} workouts · ${qualifiedActivities.size} outdoor/cardio",
            formulaNote = "Only verified sets & sessions >= 2–3 min count; capped at 2 workouts/day to stop farming."
        ),
        RankPillarBreakdown(
            id = "strength",
            title = "Progression & PRs",
            points = strengthPts,
            maxPoints = 220,
            summaryValue = "${metricNow.personalRecordEventsCount} PR events · ${metricNow.distinctRecordExercisesCount} lifts",
            formulaNote = "Normalized by est. 1RM / bodyweight ratio + personal progression deltas (weight-fair)."
        ),
        RankPillarBreakdown(
            id = "endurance",
            title = "Endurance & Elevation",
            points = endurancePts,
            maxPoints = 170,
            summaryValue = "${number(totalCardioKm)} km · +${totalHikeEleGainM.roundToInt()} m climbed",
            formulaNote = "Rewards verified trail distance, mountain elevation gain, and active duration."
        ),
        RankPillarBreakdown(
            id = "mastery",
            title = "Balance & Mastery",
            points = masteryPts,
            maxPoints = 150,
            summaryValue = "$trainedRegions/9 muscles balanced · ${achievementCompletionPercent()}% achievements",
            formulaNote = "Combines 30-day anatomical coverage, unlocked milestones, and Companion growth."
        )
    )

    val recentMilestones = buildList {
        achievementHistory.take(3).forEach { add("${it.title} (+${it.xpAwarded} XP)") }
        if (metricNow.personalRecordEventsCount > 0) {
            add("${metricNow.personalRecordEventsCount} strength PRs logged across ${metricNow.distinctRecordExercisesCount} exercises")
        }
        if (metricNow.hikingTotalElevationGainM >= 10.0) {
            add("+${metricNow.hikingTotalElevationGainM.roundToInt()} m cumulative hiking ascent")
        }
    }

    return TamoRankSnapshot(
        tier = tier,
        division = division,
        displayTitle = "${tier.title.uppercase()} $division",
        totalScore = totalScore,
        tierProgress = inTierFrac,
        pointsToNextTier = pointsToNext,
        nextRankLabel = nextLabel,
        pillars = pillars,
        qualifiedWorkouts = qualifiedWorkouts.size,
        qualifiedActivities = qualifiedActivities.size,
        recentMilestones = recentMilestones
    )
}

/**
 * Computes honest per-muscle mastery tiers from real 30-day working sets so anatomical
 * Rank-Tier overlays remain grounded in measured volume.
 */
fun PrototypeState.computeMuscleRankTiers(nowMs: Long = epochMillis()): Map<FlexMuscleRegion, TamoRankTier?> {
    val heat = computeMuscleHeatMap(FlexPeriodWindow.D30, nowMs)
    return heat.associate { d ->
        val s = d.effectiveSets
        val tier = when {
            s < 1.0 -> null
            s < 4.0 -> TamoRankTier.Bronze
            s < 8.0 -> TamoRankTier.Silver
            s < 14.0 -> TamoRankTier.Gold
            s < 22.0 -> TamoRankTier.Platinum
            s < 32.0 -> TamoRankTier.Diamond
            s < 44.0 -> TamoRankTier.Elite
            else -> TamoRankTier.Champion
        }
        d.region to tier
    }
}
