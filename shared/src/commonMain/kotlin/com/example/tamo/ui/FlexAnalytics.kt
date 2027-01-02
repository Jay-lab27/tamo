package com.example.tamo.ui

import kotlin.math.*

/**
 * Pure analytics, chart aggregation, route split/elevation analysis, body measurement normalization,
 * muscle frequency heatmaps, personal journey milestones, and records board for TAMO FLEX.
 * Every computation is strictly backed by actual recorded user data — never fabricated.
 */

enum class FlexPeriodWindow(val shortLabel: String, val label: String, val days: Int) {
    D7("7D", "7 days", 7),
    D30("30D", "30 days", 30),
    D90("90D", "90 days", 90),
    Y1("1Y", "1 year", 365),
    ALL("ALL", "All time", 0)
}

enum class FlexChartMetric(val label: String, val unit: String) {
    Duration("Workout & cardio duration", "min"),
    WalkingDistance("Walking distance", "km"),
    JoggingDistance("Jogging & running distance", "km"),
    Sessions("Daily activity sessions", "sessions"),
    StrengthVolume("Training volume", "kg")
}

data class FlexActivityBucket(
    val label: String,
    val startDay: String,
    val endDay: String,
    val sessionsCount: Int,
    val workoutCount: Int,
    val activityCount: Int,
    val durationSec: Int,
    val walkingKm: Double,
    val joggingKm: Double,
    val cyclingOtherKm: Double,
    val volumeKg: Double,
    val activeDaysCount: Int
) {
    val totalDistanceKm: Double get() = walkingKm + joggingKm + cyclingOtherKm
    val durationMinutes: Int get() = (durationSec / 60).coerceAtLeast(0)
    fun valueFor(metric: FlexChartMetric, imperial: Boolean, weightUnit: String): Double = when (metric) {
        FlexChartMetric.Duration -> durationMinutes.toDouble()
        FlexChartMetric.WalkingDistance -> if (imperial) walkingKm * 0.621371 else walkingKm
        FlexChartMetric.JoggingDistance -> if (imperial) joggingKm * 0.621371 else joggingKm
        FlexChartMetric.Sessions -> sessionsCount.toDouble()
        FlexChartMetric.StrengthVolume -> convertKgToDisplayValue(volumeKg, weightUnit)
    }
}

data class FlexOverviewSummary(
    val workoutsCount: Int,
    val activitiesCount: Int,
    val totalSessions: Int,
    val totalDurationSec: Int,
    val totalDistanceKm: Double,
    val walkingDistanceKm: Double,
    val joggingDistanceKm: Double,
    val totalVolumeKg: Double,
    val estimatedCaloriesKcal: Int,
    val weeklyGoalCompleted: Int,
    val weeklyGoalTarget: Int,
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val activeDaysInWindow: Int,
    val sessionsDelta: Int?,
    val distanceDeltaKm: Double?,
    val volumeDeltaKg: Double?,
    val highlightLabel: String,
    val highlightValue: String
)

data class ExerciseProgressionStats(
    val exercise: Exercise,
    val points: List<ExercisePoint>,
    val previousLabel: String,
    val currentLabel: String,
    val bestLabel: String,
    val previousPrimaryVal: Double?,
    val currentPrimaryVal: Double?,
    val bestPrimaryVal: Double?,
    val totalImprovementLabel: String,
    val sessionsCount: Int,
    val totalWorkingSets: Int,
    val totalVolumeKg: Double
)

enum class FlexMuscleRegion(val title: String, val isBackDefault: Boolean) {
    Chest("Chest", false),
    Back("Back", true),
    Shoulders("Shoulders", false),
    Arms("Arms", false),
    Abs("Abs", false),
    Quadriceps("Quadriceps", false),
    Hamstrings("Hamstrings", true),
    Glutes("Glutes", true),
    Calves("Calves", true)
}

data class MuscleHeatDatum(
    val region: FlexMuscleRegion,
    val effectiveSets: Double,
    val intensity01: Float,
    val lastTrainedDaysAgo: Int?,
    val exerciseNames: List<String>
)

data class RouteSplit(
    val kmIndex: Int,
    val distanceKm: Double,
    val durationSec: Int?,
    val paceText: String,
    val elevationDeltaM: Double?
)

data class RouteElevationStats(
    val minEleM: Double,
    val maxEleM: Double,
    val gainM: Double,
    val lossM: Double,
    val samplesM: List<Double>
)

data class RouteAnalytics(
    val activity: SavedActivity,
    val distanceKm: Double,
    val hasGpsTrack: Boolean,
    val pointCount: Int,
    val avgPaceSecPerKm: Int?,
    val avgPaceText: String,
    val fastestSplitSecPerKm: Int?,
    val fastestSplitText: String,
    val splits: List<RouteSplit>,
    val hasTimedSplits: Boolean,
    val elevation: RouteElevationStats?,
    val estimatedKcal: Int,
    val vsTypeAvgDistDeltaKm: Double?
)

data class RouteComparisonResult(
    val first: RouteAnalytics,
    val second: RouteAnalytics,
    val distanceDeltaKm: Double,
    val durationDeltaSec: Int,
    val paceDeltaSecPerKm: Int?,
    val elevationGainDeltaM: Double?
)

data class JourneyMilestone(
    val id: String,
    val title: String,
    val detail: String,
    val statBadge: String,
    val timestampMs: Long,
    val icon: String,
    val isMajor: Boolean = false
)

data class PersonalRecordEntry(
    val title: String,
    val category: String,
    val valueText: String,
    val subtitle: String,
    val icon: String,
    val routeTarget: Route? = null,
    val routeArg: String = ""
)

fun PrototypeState.computeFlexOverview(
    window: FlexPeriodWindow,
    nowMs: Long = epochMillis(),
    todaySteps: Int = 0
): FlexOverviewSummary {
    val startMs = if (window == FlexPeriodWindow.ALL) 0L else (nowMs - window.days * 86_400_000L).coerceAtLeast(0L)
    val workouts = savedWorkouts.filter { it.timestamp in startMs..nowMs }
    val activities = savedActivities.filter { it.timestamp in startMs..nowMs }

    val wUnit = normalizeWeightUnit(weightUnit)
    val totalDur = workouts.sumOf { it.duration } + activities.sumOf { it.duration }
    val walkingKm = activities.filter { it.type == "Walking" }.sumOf { it.distanceKm() ?: 0.0 }
    val joggingKm = activities.filter { it.type == "Jogging" || it.type == "Running" }.sumOf { it.distanceKm() ?: 0.0 }
    val totalDist = activities.sumOf { it.distanceKm() ?: 0.0 }
    val totalVol = workouts.sumOf { it.volumeKg }

    val kg = bodyWeightKg()
    val actKcal = workouts.sumOf { it.estimatedKcal(kg) } + activities.sumOf { it.estimatedKcal(kg) } + (todaySteps.coerceAtLeast(0) * 0.04).toInt()

    val activeDays = (workouts.mapNotNull { w -> w.timestamp.takeIf { it > 0L }?.let { localDay(it) } } +
        activities.mapNotNull { a -> a.timestamp.takeIf { it > 0L }?.let { localDay(it) } }).toSet().size

    val achMetrics = computeAchievementMetrics(nowMs)
    val wp = weekProgress()

    var sessionsDelta: Int? = null
    var distDelta: Double? = null
    var volDelta: Double? = null
    if (window != FlexPeriodWindow.ALL) {
        val spanMs = window.days * 86_400_000L
        val prevStart = (startMs - spanMs).coerceAtLeast(0L)
        val prevW = savedWorkouts.filter { it.timestamp in prevStart until startMs }
        val prevA = savedActivities.filter { it.timestamp in prevStart until startMs }
        if (prevW.isNotEmpty() || prevA.isNotEmpty()) {
            sessionsDelta = (workouts.size + activities.size) - (prevW.size + prevA.size)
            distDelta = totalDist - prevA.sumOf { it.distanceKm() ?: 0.0 }
            volDelta = totalVol - prevW.sumOf { it.volumeKg }
        }
    }

    val topRecord = exerciseRecords().maxByOrNull { it.bestLoad ?: -1.0 }
    val highlightLabel: String
    val highlightValue: String
    when {
        topRecord?.bestLoad != null && topRecord.bestLoad > 0.0 -> {
            highlightLabel = "HEAVIEST PR · ${topRecord.name.uppercase()}"
            highlightValue = formatLoadWithUnit(topRecord.bestLoad, wUnit)
        }
        joggingKm + walkingKm > 0.0 -> {
            val bestRun = savedActivities.maxByOrNull { it.distanceKm() ?: 0.0 }
            val km = bestRun?.distanceKm() ?: 0.0
            highlightLabel = "BEST DISTANCE · ${(bestRun?.type ?: "ACTIVITY").uppercase()}"
            highlightValue = if (units == "Imperial") "${shareDistance(km * 0.621371)} mi" else "${shareDistance(km)} km"
        }
        else -> {
            highlightLabel = "MILESTONE PROGRESS"
            highlightValue = "${unlockedAchievements.size} / ${AchievementCatalog.size}"
        }
    }

    return FlexOverviewSummary(
        workoutsCount = workouts.size,
        activitiesCount = activities.size,
        totalSessions = workouts.size + activities.size,
        totalDurationSec = totalDur,
        totalDistanceKm = totalDist,
        walkingDistanceKm = walkingKm,
        joggingDistanceKm = joggingKm,
        totalVolumeKg = totalVol,
        estimatedCaloriesKcal = actKcal,
        weeklyGoalCompleted = wp.workouts,
        weeklyGoalTarget = weeklyTargets.workouts,
        currentStreakDays = achMetrics.currentStreakDays,
        bestStreakDays = achMetrics.bestStreakDays,
        activeDaysInWindow = activeDays,
        sessionsDelta = sessionsDelta,
        distanceDeltaKm = distDelta,
        volumeDeltaKg = volDelta,
        highlightLabel = highlightLabel,
        highlightValue = highlightValue
    )
}

fun PrototypeState.buildFlexActivitySeries(
    window: FlexPeriodWindow,
    nowMs: Long = epochMillis()
): List<FlexActivityBucket> {
    val todayStr = localDay(nowMs)
    val todayNum = dayNumber(todayStr)

    data class RangeSpec(val label: String, val startNum: Int, val endNum: Int)

    val specs: List<RangeSpec> = when (window) {
        FlexPeriodWindow.D7 -> (6 downTo 0).map { offset ->
            val dNum = todayNum - offset
            val dStr = dayFromNumber(dNum)
            val wd = WeekdayNames[weekday(dStr) - 1]
            RangeSpec(if (offset == 0) "Today" else wd, dNum, dNum)
        }
        FlexPeriodWindow.D30 -> (9 downTo 0).map { idx ->
            val endN = todayNum - idx * 3
            val startN = endN - 2
            val endStr = dayFromNumber(endN)
            val short = "${endStr.takeLast(2)}/${endStr.substring(5, 7)}"
            RangeSpec(if (idx == 0) "Now" else short, startN, endN)
        }
        FlexPeriodWindow.D90 -> (11 downTo 0).map { wBack ->
            val endN = todayNum - wBack * 7
            val startN = endN - 6
            val startStr = dayFromNumber(startN)
            val short = "${startStr.takeLast(2)}/${startStr.substring(5, 7)}"
            RangeSpec("W-${wBack}", startN, endN).copy(label = if (wBack == 0) "This W" else short)
        }
        FlexPeriodWindow.Y1 -> (11 downTo 0).map { mBack ->
            val approxEnd = todayNum - mBack * 30
            val approxStart = approxEnd - 29
            val midStr = dayFromNumber(approxEnd)
            val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            val mName = months.getOrElse(midStr.substring(5, 7).toInt() - 1) { "M" }
            RangeSpec(mName, approxStart, approxEnd)
        }
        FlexPeriodWindow.ALL -> {
            val allTs = (savedWorkouts.map { it.timestamp } + savedActivities.map { it.timestamp }).filter { it > 0L }
            val minNum = allTs.minOrNull()?.let { dayNumber(localDay(it)) } ?: (todayNum - 6)
            val totalDays = (todayNum - minNum + 1).coerceAtLeast(7)
            val bucketCount = 10
            val step = ((totalDays + bucketCount - 1) / bucketCount).coerceAtLeast(1)
            (0 until bucketCount).map { i ->
                val sNum = minNum + i * step
                val eNum = minOf(todayNum, sNum + step - 1)
                val sStr = dayFromNumber(sNum.coerceAtMost(todayNum))
                val short = "${sStr.takeLast(2)}/${sStr.substring(5, 7)}"
                RangeSpec(short, sNum, eNum)
            }.filter { it.startNum <= todayNum }
        }
    }

    val workoutByDay = savedWorkouts.filter { it.timestamp > 0L }.groupBy { dayNumber(localDay(it.timestamp)) }
    val activityByDay = savedActivities.filter { it.timestamp > 0L }.groupBy { dayNumber(localDay(it.timestamp)) }

    return specs.map { spec ->
        val dayNums = spec.startNum..spec.endNum
        val wList = dayNums.flatMap { workoutByDay[it].orEmpty() }
        val aList = dayNums.flatMap { activityByDay[it].orEmpty() }
        val activeDays = (wList.map { dayNumber(localDay(it.timestamp)) } +
            aList.map { dayNumber(localDay(it.timestamp)) }).toSet().size
        var walkKm = 0.0
        var jogKm = 0.0
        var otherKm = 0.0
        aList.forEach { a ->
            val d = a.distanceKm() ?: 0.0
            when (a.type) {
                "Walking" -> walkKm += d
                "Jogging", "Running" -> jogKm += d
                else -> otherKm += d
            }
        }
        FlexActivityBucket(
            label = spec.label,
            startDay = dayFromNumber(spec.startNum.coerceAtLeast(0)),
            endDay = dayFromNumber(spec.endNum.coerceAtLeast(0)),
            sessionsCount = wList.size + aList.size,
            workoutCount = wList.size,
            activityCount = aList.size,
            durationSec = wList.sumOf { it.duration } + aList.sumOf { it.duration },
            walkingKm = walkKm,
            joggingKm = jogKm,
            cyclingOtherKm = otherKm,
            volumeKg = wList.sumOf { it.volumeKg },
            activeDaysCount = activeDays
        )
    }
}

fun PrototypeState.computeExerciseProgression(
    exerciseName: String,
    window: FlexPeriodWindow
): ExerciseProgressionStats {
    val ex = exercises.firstOrNull { it.name == exerciseName } ?: exercises.first()
    val periodKey = when (window) {
        FlexPeriodWindow.D7 -> "Week"
        FlexPeriodWindow.D30 -> "Month"
        FlexPeriodWindow.D90 -> "Year"
        FlexPeriodWindow.Y1 -> "Year"
        FlexPeriodWindow.ALL -> "Lifetime"
    }
    val nowMs = epochMillis()
    val cutoffMs = if (window == FlexPeriodWindow.ALL) 0L else nowMs - window.days * 86_400_000L
    val pts = exercisePoints(ex.name, periodKey).filter { window == FlexPeriodWindow.ALL || it.workout.timestamp >= cutoffMs || it.workout.timestamp == 0L }
    val tracking = ex.tracking()
    val wUnit = normalizeWeightUnit(weightUnit)

    fun formatSetSummary(row: SetRow): String = when (tracking) {
        SetTracking.LoadAndReps -> "${kgTextToDisplay(row.kg, wUnit).ifBlank { "0" }} $wUnit × ${row.reps}"
        SetTracking.LoadAndSeconds -> "${kgTextToDisplay(row.kg, wUnit).ifBlank { "0" }} $wUnit · ${row.reps}s"
        SetTracking.Seconds -> "${row.reps} sec"
        SetTracking.Reps -> "${row.reps} reps"
    }

    fun bestRowFor(p: ExercisePoint): SetRow? = when (tracking) {
        SetTracking.LoadAndReps, SetTracking.LoadAndSeconds -> p.rows.maxByOrNull { r ->
            val kg = r.kg.toDoubleOrNull() ?: 0.0
            val rp = r.reps.toIntOrNull() ?: 0
            kg * 1000.0 + rp
        }
        else -> p.rows.maxByOrNull { it.reps.toIntOrNull() ?: 0 }
    }

    fun primaryMetricVal(p: ExercisePoint): Double = when (tracking) {
        SetTracking.LoadAndReps, SetTracking.LoadAndSeconds -> convertKgToDisplayValue(p.load, wUnit)
        SetTracking.Seconds -> p.seconds.toDouble()
        SetTracking.Reps -> p.reps.toDouble()
    }

    if (pts.isEmpty()) {
        return ExerciseProgressionStats(
            exercise = ex,
            points = emptyList(),
            previousLabel = "No baseline",
            currentLabel = "No sets",
            bestLabel = "No PR",
            previousPrimaryVal = null,
            currentPrimaryVal = null,
            bestPrimaryVal = null,
            totalImprovementLabel = "Log sets to measure improvement",
            sessionsCount = 0,
            totalWorkingSets = 0,
            totalVolumeKg = 0.0
        )
    }

    val latestPt = pts.last()
    val prevPt = if (pts.size >= 2) pts[pts.lastIndex - 1] else null
    val firstPt = pts.first()
    val prRow = pts.flatMap { it.rows }.let { rows ->
        if (tracking.loaded()) rows.maxByOrNull { (it.kg.toDoubleOrNull() ?: 0.0) * 1000.0 + (it.reps.toIntOrNull() ?: 0) }
        else rows.maxByOrNull { it.reps.toIntOrNull() ?: 0 }
    }

    val unitStr = if (tracking.loaded()) wUnit else if (tracking.timed()) "sec" else "reps"
    val curVal = primaryMetricVal(latestPt)
    val firstVal = primaryMetricVal(firstPt)
    val deltaFromFirst = curVal - firstVal
    val pct = if (firstVal > 0.01) ((deltaFromFirst / firstVal) * 100.0).roundToInt() else 0
    val improvement = when {
        pts.size < 2 -> "Baseline recorded · log 1 more session to track gains"
        abs(deltaFromFirst) >= 0.1 -> {
            val sign = if (deltaFromFirst > 0) "+" else ""
            val pctTag = if (pct != 0) " (${if (pct > 0) "+" else ""}$pct%)" else ""
            "$sign${number(deltaFromFirst)} $unitStr$pctTag since first log"
        }
        else -> {
            val volDelta = convertKgToDisplayValue(latestPt.volume - firstPt.volume, wUnit)
            val repDelta = latestPt.reps - firstPt.reps
            when {
                repDelta != 0 -> "${if (repDelta > 0) "+" else ""}$repDelta reps at same load"
                abs(volDelta) >= 1.0 -> "${if (volDelta > 0) "+" else ""}${number(volDelta)} $wUnit volume"
                else -> "Consistent output across ${pts.size} sessions"
            }
        }
    }

    return ExerciseProgressionStats(
        exercise = ex,
        points = pts,
        previousLabel = prevPt?.let { bestRowFor(it)?.let(::formatSetSummary) } ?: "First session",
        currentLabel = bestRowFor(latestPt)?.let(::formatSetSummary) ?: "—",
        bestLabel = prRow?.let(::formatSetSummary) ?: "—",
        previousPrimaryVal = prevPt?.let(::primaryMetricVal),
        currentPrimaryVal = curVal,
        bestPrimaryVal = pts.maxOf(::primaryMetricVal),
        totalImprovementLabel = improvement,
        sessionsCount = pts.size,
        totalWorkingSets = pts.sumOf { it.rows.size },
        totalVolumeKg = pts.sumOf { it.volume }
    )
}

fun PrototypeState.computeMuscleHeatMap(window: FlexPeriodWindow, nowMs: Long = epochMillis()): List<MuscleHeatDatum> {
    val startMs = if (window == FlexPeriodWindow.ALL) 0L else (nowMs - window.days * 86_400_000L).coerceAtLeast(0L)
    val workouts = savedWorkouts.filter { it.timestamp in startMs..nowMs }
    val exByName = exercises.associateBy { it.name }

    fun muscleToRegions(m: Muscle): List<FlexMuscleRegion> = when (m) {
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

    val totals = LinkedHashMap<FlexMuscleRegion, Double>().apply { FlexMuscleRegion.entries.forEach { this[it] = 0.0 } }
    val latestTs = LinkedHashMap<FlexMuscleRegion, Long>()
    val exLists = LinkedHashMap<FlexMuscleRegion, MutableSet<String>>().apply { FlexMuscleRegion.entries.forEach { this[it] = linkedSetOf() } }

    workouts.forEach { w ->
        w.sets.forEach { (exName, rows) ->
            val ex = exByName[exName] ?: return@forEach
            if (ex.purpose() != ExercisePurpose.Strength) return@forEach
            val workingCount = rows.count { it.done && it.kind != SetKind.WarmUp && it.validFor(ex) }
            if (workingCount <= 0) return@forEach
            val targets = muscleTargetsFor(ex.name)
            if (targets != null) {
                val primRegions = targets.primary.flatMap(::muscleToRegions).distinct()
                val supRegions = targets.supporting.flatMap(::muscleToRegions).distinct().filter { it !in primRegions }
                primRegions.forEach { reg ->
                    totals[reg] = (totals[reg] ?: 0.0) + workingCount.toDouble()
                    if (w.timestamp > (latestTs[reg] ?: 0L)) latestTs[reg] = w.timestamp
                    exLists[reg]?.add(exName)
                }
                supRegions.forEach { reg ->
                    totals[reg] = (totals[reg] ?: 0.0) + workingCount * 0.5
                    if (w.timestamp > (latestTs[reg] ?: 0L)) latestTs[reg] = w.timestamp
                    exLists[reg]?.add(exName)
                }
            } else {
                val fallback = when (ex.muscle) {
                    "Chest" -> FlexMuscleRegion.Chest
                    "Back" -> FlexMuscleRegion.Back
                    "Shoulders" -> FlexMuscleRegion.Shoulders
                    "Arms" -> FlexMuscleRegion.Arms
                    "Core" -> FlexMuscleRegion.Abs
                    "Legs" -> FlexMuscleRegion.Quadriceps
                    else -> null
                }
                fallback?.let { reg ->
                    totals[reg] = (totals[reg] ?: 0.0) + workingCount.toDouble()
                    if (w.timestamp > (latestTs[reg] ?: 0L)) latestTs[reg] = w.timestamp
                    exLists[reg]?.add(exName)
                }
            }
        }
    }

    val maxSets = (totals.values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val todayNum = dayNumber(localDay(nowMs))
    return FlexMuscleRegion.entries.map { reg ->
        val eff = totals[reg] ?: 0.0
        val lastAge = latestTs[reg]?.takeIf { it > 0L }?.let { (todayNum - dayNumber(localDay(it))).coerceAtLeast(0) }
        MuscleHeatDatum(
            region = reg,
            effectiveSets = eff,
            intensity01 = if (eff <= 0.0) 0f else (eff / maxSets).toFloat().coerceIn(0.12f, 1f),
            lastTrainedDaysAgo = lastAge,
            exerciseNames = exLists[reg]?.toList().orEmpty()
        )
    }
}

fun PrototypeState.computeRouteAnalytics(activity: SavedActivity): RouteAnalytics {
    val pts = activity.routePoints
    val hasGps = pts.size >= 2
    val distKm = if (hasGps) routeDistanceKm(pts) else (activity.distanceKm() ?: 0.0)
    val imperial = units == "Imperial"
    val paceUnitMetres = if (imperial) 1609.344 else 1000.0
    val paceUnitTag = if (imperial) "/mi" else "/km"

    val avgPaceSecPerKm = if (distKm >= 0.05 && activity.duration > 0) {
        (activity.duration / distKm).roundToInt().takeIf { it in 30..3600 }
    } else null
    val avgPaceText = if (distKm >= 0.05 && activity.duration > 0) {
        val secPerUnit = ((activity.duration / (distKm * 1000.0)) * paceUnitMetres).roundToInt()
        if (secPerUnit in 30..7200) "${clock(secPerUnit)} $paceUnitTag" else "—"
    } else "—"

    // Per-kilometer splits computed strictly when points carry real increasing timeMs timestamps
    val splits = mutableListOf<RouteSplit>()
    var hasTimedSplits = false
    if (pts.size >= 2) {
        val splitUnitM = 1000.0
        var accM = 0.0
        var splitStartM = 0.0
        var splitStartTimeMs = pts.first().timeMs
        var splitStartEle = pts.first().eleM
        var kmIdx = 1

        for (i in 1 until pts.size) {
            val prev = pts[i - 1]
            val cur = pts[i]
            val stepM = routeDistanceMeters(prev, cur)
            accM += stepM

            val splitSpanM = accM - splitStartM
            val isLast = i == pts.lastIndex
            if (splitSpanM >= splitUnitM || (isLast && splitSpanM >= 100.0)) {
                val dtMs = cur.timeMs - splitStartTimeMs
                val durSec = if (cur.timeMs > splitStartTimeMs && splitStartTimeMs >= 0L && pts.any { it.timeMs > 0L }) {
                    hasTimedSplits = true
                    (dtMs / 1000L).toInt().coerceAtLeast(1)
                } else null
                val splitKm = splitSpanM / 1000.0
                val normalizedSecPerKm = if (durSec != null && splitKm > 0.05) (durSec / splitKm).roundToInt() else null
                val paceDisplay = if (normalizedSecPerKm != null) {
                    val displaySec = if (imperial) (normalizedSecPerKm * 1.609344).roundToInt() else normalizedSecPerKm
                    "${clock(displaySec)} $paceUnitTag"
                } else "—"
                val eleDelta = if (splitStartEle != null && cur.eleM != null) cur.eleM - splitStartEle else null
                splits += RouteSplit(kmIdx, splitKm, durSec, paceDisplay, eleDelta)
                kmIdx++
                splitStartM = accM
                splitStartTimeMs = cur.timeMs
                splitStartEle = cur.eleM
            }
        }
    }

    val fastestSplitSec = splits
        .filter { it.distanceKm >= 0.85 && it.durationSec != null && it.durationSec > 0 }
        .minOfOrNull { ((it.durationSec!!) / it.distanceKm).roundToInt() }
    val fastestSplitText = if (fastestSplitSec != null) {
        val displaySec = if (imperial) (fastestSplitSec * 1.609344).roundToInt() else fastestSplitSec
        "${clock(displaySec)} $paceUnitTag"
    } else avgPaceText

    // Elevation stats strictly if >= 3 points carry valid elevation measurements
    val eleValues = pts.mapNotNull { it.eleM }
    val elevationStats = if (eleValues.size >= 3) {
        var gain = 0.0
        var loss = 0.0
        for (i in 1 until eleValues.size) {
            val d = eleValues[i] - eleValues[i - 1]
            // Smooth micro GPS altitude noise (+/- 0.8m) before summing gain/loss
            if (d > 0.8) gain += d else if (d < -0.8) loss += -d
        }
        val sampled = if (eleValues.size <= 32) eleValues else {
            val step = eleValues.size / 32.0
            (0 until 32).map { idx -> eleValues[(idx * step).toInt().coerceIn(0, eleValues.lastIndex)] }
        }
        RouteElevationStats(eleValues.min(), eleValues.max(), gain, loss, sampled)
    } else null

    val peerDistances = savedActivities.filter { it.id != activity.id && it.type == activity.type }.mapNotNull {
        if (it.routePoints.size >= 2) routeDistanceKm(it.routePoints) else it.distanceKm()
    }
    val avgDelta = if (peerDistances.isNotEmpty()) distKm - peerDistances.average() else null

    return RouteAnalytics(
        activity = activity,
        distanceKm = distKm,
        hasGpsTrack = hasGps,
        pointCount = pts.size,
        avgPaceSecPerKm = avgPaceSecPerKm,
        avgPaceText = avgPaceText,
        fastestSplitSecPerKm = fastestSplitSec,
        fastestSplitText = fastestSplitText,
        splits = splits,
        hasTimedSplits = hasTimedSplits,
        elevation = elevationStats,
        estimatedKcal = activity.estimatedKcal(bodyWeightKg()),
        vsTypeAvgDistDeltaKm = avgDelta
    )
}

fun compareRouteAnalytics(first: RouteAnalytics, second: RouteAnalytics): RouteComparisonResult {
    val paceDelta = if (first.avgPaceSecPerKm != null && second.avgPaceSecPerKm != null) {
        first.avgPaceSecPerKm - second.avgPaceSecPerKm
    } else null
    val eleDelta = if (first.elevation != null && second.elevation != null) {
        first.elevation.gainM - second.elevation.gainM
    } else null
    return RouteComparisonResult(
        first = first,
        second = second,
        distanceDeltaKm = first.distanceKm - second.distanceKm,
        durationDeltaSec = first.activity.duration - second.activity.duration,
        paceDeltaSecPerKm = paceDelta,
        elevationGainDeltaM = eleDelta
    )
}

fun PrototypeState.computeJourneyTimeline(): List<JourneyMilestone> {
    val list = mutableListOf<JourneyMilestone>()
    val imperial = units == "Imperial"
    val wUnit = normalizeWeightUnit(weightUnit)

    val sortedWorkouts = savedWorkouts.sortedBy { it.timestamp }
    val sortedActivities = savedActivities.sortedBy { it.timestamp }

    sortedWorkouts.firstOrNull()?.let { w ->
        list += JourneyMilestone(
            id = "j_first_workout",
            title = "First workout completed",
            detail = "${w.title} · ${clock(w.duration)}",
            statBadge = "${formatVolume(w.volumeKg, wUnit)} $wUnit",
            timestampMs = w.timestamp,
            icon = "train",
            isMajor = true
        )
    }

    sortedWorkouts.getOrNull(9)?.let { w ->
        list += JourneyMilestone(
            id = "j_ten_workouts",
            title = "10 workout sessions reached",
            detail = "Built real momentum with ${w.title}",
            statBadge = "10 WORKOUTS",
            timestampMs = w.timestamp,
            icon = "award",
            isMajor = true
        )
    }

    val longestWorkout = sortedWorkouts.maxByOrNull { it.duration }
    if (longestWorkout != null && sortedWorkouts.size >= 2) {
        list += JourneyMilestone(
            id = "j_longest_workout",
            title = "Longest strength session",
            detail = longestWorkout.title,
            statBadge = clock(longestWorkout.duration),
            timestampMs = longestWorkout.timestamp,
            icon = "clock"
        )
    }

    val walk5k = sortedActivities.firstOrNull { it.type == "Walking" && (it.distanceKm() ?: 0.0) >= 5.0 }
    if (walk5k != null) {
        val dKm = walk5k.distanceKm() ?: 5.0
        list += JourneyMilestone(
            id = "j_walk_5k",
            title = "First 5 km walk",
            detail = "Sustained stride in ${clock(walk5k.duration)}",
            statBadge = if (imperial) "${shareDistance(dKm * 0.621371)} mi" else "${shareDistance(dKm)} km",
            timestampMs = walk5k.timestamp,
            icon = "move",
            isMajor = true
        )
    }

    val jog1k = sortedActivities.firstOrNull { (it.type == "Jogging" || it.type == "Running") && (it.distanceKm() ?: 0.0) >= 1.0 }
    if (jog1k != null) {
        val dKm = jog1k.distanceKm() ?: 1.0
        list += JourneyMilestone(
            id = "j_jog_1k",
            title = "First 1 km jog",
            detail = "${jog1k.type} in ${clock(jog1k.duration)}",
            statBadge = if (imperial) "${shareDistance(dKm * 0.621371)} mi" else "${shareDistance(dKm)} km",
            timestampMs = jog1k.timestamp,
            icon = "route",
            isMajor = true
        )
    }

    val topRecord = exerciseRecords().maxByOrNull { it.bestLoad ?: -1.0 }
    if (topRecord != null && (topRecord.bestLoad ?: 0.0) > 0.0) {
        val latestW = sortedWorkouts.lastOrNull { topRecord.name in it.sets.keys }
        list += JourneyMilestone(
            id = "j_top_lift",
            title = "Peak lift milestone · ${topRecord.name}",
            detail = "${topRecord.sessions} saved sessions tracked",
            statBadge = formatLoadWithUnit(topRecord.bestLoad!!, wUnit),
            timestampMs = latestW?.timestamp ?: 0L,
            icon = "weight",
            isMajor = true
        )
    }

    achievementHistory.take(8).forEach { ach ->
        list += JourneyMilestone(
            id = "j_ach_${ach.achievementId}",
            title = "Unlocked · ${ach.title}",
            detail = "${ach.rarity.label} achievement",
            statBadge = "+${ach.xpAwarded} XP",
            timestampMs = ach.unlockedAtMs,
            icon = findAchievement(ach.achievementId)?.icon ?: "trophy"
        )
    }

    return list.distinctBy { it.id }.sortedByDescending { it.timestampMs }
}

fun PrototypeState.computePersonalRecordsBoard(): List<PersonalRecordEntry> {
    val wUnit = normalizeWeightUnit(weightUnit)
    val imperial = units == "Imperial"
    val distUnit = if (imperial) "mi" else "km"
    fun distVal(km: Double) = number(if (imperial) km * 0.621371 else km)

    val list = mutableListOf<PersonalRecordEntry>()

    // 1. Heaviest Lift
    var heavyEx = ""; var heavyKg = 0.0; var heavyReps = 0
    savedWorkouts.forEach { w ->
        w.sets.forEach { (name, rows) ->
            val ex = exercises.firstOrNull { it.name == name }
            if (ex?.tracking()?.loaded() == true) {
                rows.filter { it.done && it.kind != SetKind.WarmUp && it.validFor(ex) }.forEach { r ->
                    val kg = r.kg.toDoubleOrNull() ?: 0.0
                    if (kg > heavyKg) { heavyKg = kg; heavyEx = name; heavyReps = r.reps.toIntOrNull() ?: 0 }
                }
            }
        }
    }
    list += if (heavyKg > 0.0) {
        PersonalRecordEntry("Heaviest lift", "STRENGTH", formatLoadWithUnit(heavyKg, wUnit), "$heavyEx × $heavyReps reps", "weight", Route.ExerciseProgress, heavyEx)
    } else {
        PersonalRecordEntry("Heaviest lift", "STRENGTH", "—", "Log weighted sets to record", "weight", Route.Strength)
    }

    // 2. Most Repetitions in one working set
    var bestReps = 0; var bestRepEx = ""
    savedWorkouts.forEach { w ->
        w.sets.forEach { (name, rows) ->
            val ex = exercises.firstOrNull { it.name == name }
            if (ex?.tracking()?.timed() != true) {
                rows.filter { it.done && it.kind != SetKind.WarmUp && it.validFor(ex) }.forEach { r ->
                    val rp = r.reps.toIntOrNull() ?: 0
                    if (rp > bestReps) { bestReps = rp; bestRepEx = name }
                }
            }
        }
    }
    list += if (bestReps > 0) {
        PersonalRecordEntry("Most repetitions", "REPS", "$bestReps reps", bestRepEx, "bolt", Route.ExerciseProgress, bestRepEx)
    } else {
        PersonalRecordEntry("Most repetitions", "REPS", "—", "Complete a rep-based working set", "bolt", Route.Strength)
    }

    // 3. Highest Single-Session Volume
    val maxVolW = savedWorkouts.maxByOrNull { it.volumeKg }
    list += if (maxVolW != null && maxVolW.volumeKg > 0.0) {
        PersonalRecordEntry("Highest volume", "VOLUME", "${formatVolume(maxVolW.volumeKg, wUnit)} $wUnit", maxVolW.title, "stats", Route.HistoryDetail, maxVolW.id)
    } else {
        PersonalRecordEntry("Highest volume", "VOLUME", "—", "Log weighted workout volume", "stats", Route.Strength)
    }

    // 4. Longest Walk
    val longWalk = savedActivities.filter { it.type == "Walking" }.maxByOrNull { it.distanceKm() ?: 0.0 }
    val walkKm = longWalk?.distanceKm() ?: 0.0
    list += if (walkKm > 0.0) {
        PersonalRecordEntry("Longest walk", "WALKING", "${distVal(walkKm)} $distUnit", "${clock(longWalk!!.duration)} · ${longWalk.pace() ?: ""}", "move", Route.HistoryDetail, longWalk.id)
    } else {
        PersonalRecordEntry("Longest walk", "WALKING", "—", "Record a Walking session", "move", Route.Endurance)
    }

    // 5. Longest Jog / Run
    val longJog = savedActivities.filter { it.type == "Jogging" || it.type == "Running" }.maxByOrNull { it.distanceKm() ?: 0.0 }
    val jogKm = longJog?.distanceKm() ?: 0.0
    list += if (jogKm > 0.0) {
        PersonalRecordEntry("Longest jog / run", "JOGGING", "${distVal(jogKm)} $distUnit", "${clock(longJog!!.duration)} · ${longJog.pace() ?: ""}", "route", Route.HistoryDetail, longJog.id)
    } else {
        PersonalRecordEntry("Longest jog / run", "JOGGING", "—", "Record a Jogging or Running session", "route", Route.Endurance)
    }

    // 6. Fastest Kilometer (strictly from timed splits or verified >= 1 km run/jog pace)
    var bestPaceSec = Int.MAX_VALUE
    var bestPaceAct: SavedActivity? = null
    savedActivities.filter { it.type in listOf("Running", "Jogging") }.forEach { a ->
        val analytics = computeRouteAnalytics(a)
        val candidate = analytics.fastestSplitSecPerKm ?: analytics.avgPaceSecPerKm?.takeIf { (analytics.distanceKm) >= 1.0 }
        if (candidate != null && candidate in 120..1800 && candidate < bestPaceSec) {
            bestPaceSec = candidate
            bestPaceAct = a
        }
    }
    list += if (bestPaceAct != null && bestPaceSec < Int.MAX_VALUE) {
        val displaySec = if (imperial) (bestPaceSec * 1.609344).roundToInt() else bestPaceSec
        val unitTag = if (imperial) "/mi" else "/km"
        PersonalRecordEntry("Fastest kilometer", "SPEED", "${clock(displaySec)} $unitTag", "${bestPaceAct!!.type} · ${distVal(bestPaceAct!!.distanceKm() ?: 0.0)} $distUnit", "bolt", Route.HistoryDetail, bestPaceAct!!.id)
    } else {
        PersonalRecordEntry("Fastest kilometer", "SPEED", "—", "Run or jog at least 1 km to record", "bolt", Route.Endurance)
    }

    // 7. Longest Activity Duration
    val longW = savedWorkouts.maxByOrNull { it.duration }
    val longA = savedActivities.maxByOrNull { it.duration }
    val bestDurSec = maxOf(longW?.duration ?: 0, longA?.duration ?: 0)
    val bestDurTitle = if ((longW?.duration ?: 0) >= (longA?.duration ?: 0)) longW?.title.orEmpty() else longA?.type.orEmpty()
    val bestDurId = if ((longW?.duration ?: 0) >= (longA?.duration ?: 0)) longW?.id.orEmpty() else longA?.id.orEmpty()
    list += if (bestDurSec > 0) {
        PersonalRecordEntry("Longest duration", "ENDURANCE", clock(bestDurSec), bestDurTitle, "clock", Route.HistoryDetail, bestDurId)
    } else {
        PersonalRecordEntry("Longest duration", "ENDURANCE", "—", "Complete any timed session", "clock", Route.History)
    }

    // 8. Most Active Week
    val weekBuckets = linkedMapOf<String, Pair<Int, Int>>() // weekStart -> (sessions, seconds)
    savedWorkouts.filter { it.timestamp > 0L }.forEach { w ->
        val ws = weekStart(localDay(w.timestamp))
        val cur = weekBuckets[ws] ?: (0 to 0)
        weekBuckets[ws] = (cur.first + 1) to (cur.second + w.duration)
    }
    savedActivities.filter { it.timestamp > 0L }.forEach { a ->
        val ws = weekStart(localDay(a.timestamp))
        val cur = weekBuckets[ws] ?: (0 to 0)
        weekBuckets[ws] = (cur.first + 1) to (cur.second + a.duration)
    }
    val topWeek = weekBuckets.entries.maxWithOrNull(compareBy({ it.value.first }, { it.value.second }))
    list += if (topWeek != null) {
        PersonalRecordEntry("Most active week", "CONSISTENCY", "${topWeek.value.first} sessions", "${shortDay(topWeek.key)} · ${topWeek.value.second / 60} min total", "calendar", Route.History)
    } else {
        PersonalRecordEntry("Most active week", "CONSISTENCY", "—", "Train across a week to benchmark", "calendar", Route.History)
    }

    return list
}

fun PrototypeState.normalizedBodyLogs(): List<BodyMeasurementEntry> {
    if (bodyLogs.isNotEmpty()) {
        return bodyLogs.sortedBy { it.timestampMs }
    }
    // Parse legacy bodyEntries strings gracefully into chronological display logs
    val imperial = units == "Imperial"
    return bodyEntries.mapIndexedNotNull { idx, raw ->
        val numMatch = Regex("""(\d+(?:\.\d+)?)\s*(kg|lb)""", RegexOption.IGNORE_CASE).find(raw)
        val valNum = numMatch?.groupValues?.get(1)?.toDoubleOrNull()
        val unitStr = numMatch?.groupValues?.get(2)?.lowercase()
        val weightKg = when {
            valNum != null && unitStr == "lb" -> valNum * 0.45359237
            valNum != null -> valNum
            !imperial -> raw.substringBefore(" ").toDoubleOrNull()
            else -> null
        }
        val waistMatch = Regex("""Waist\s+(\d+(?:\.\d+)?)\s*(cm|in)""", RegexOption.IGNORE_CASE).find(raw)
        val waistCm = waistMatch?.let { m ->
            val v = m.groupValues[1].toDoubleOrNull() ?: return@let null
            if (m.groupValues[2].equals("in", true)) v * 2.54 else v
        }
        BodyMeasurementEntry(
            id = "legacy-$idx",
            timestampMs = (bodyEntries.size - idx).toLong(),
            weightKg = weightKg,
            waistCm = waistCm,
            summaryText = raw
        )
    }.sortedBy { it.timestampMs }
}
