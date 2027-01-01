package com.example.tamo.ui

import kotlin.math.*

/**
 * Pure, deterministic outdoor elevation, gradient, and hiking analytics engine.
 * Filters GPS altitude noise and unrealistic vertical spikes without inventing
 * precision or fabricating missing sensor data.
 */

enum class AltitudeSource(val label: String, val badge: String, val measured: Boolean) {
    BarometerFused("Barometer + GPS", "BARO+GPS", true),
    GpsFiltered("GPS Altitude", "GPS ALT", true),
    Estimated("Estimated Route Profile", "ESTIMATED", false),
    Unavailable("Altitude Unavailable", "NO ALT", false)
}

enum class ElevationQuality(val label: String) {
    High("HIGH"),
    Fair("FAIR"),
    Low("LOW"),
    Unavailable("UNAVAILABLE")
}

data class HikeTelemetryMeta(
    val elevationGainM: Double = 0.0,
    val elevationLossM: Double = 0.0,
    val minAltitudeM: Double? = null,
    val maxAltitudeM: Double? = null,
    val avgGradientPct: Double = 0.0,
    val maxGradientPct: Double = 0.0,
    val verticalAscentMph: Double = 0.0,
    val altitudeSource: AltitudeSource = AltitudeSource.Unavailable,
    val elevationQuality: ElevationQuality = ElevationQuality.Unavailable
)

enum class SlopeDirection { Uphill, Downhill, Flat }

data class ElevationProfilePoint(
    val distanceKm: Double,
    val elevationM: Double,
    val gradientPct: Double,
    val timeSec: Int,
    val direction: SlopeDirection
)

data class FilteredElevationResult(
    val smoothedElevationsM: List<Double>,
    val cumulativeGainM: Double,
    val cumulativeLossM: Double,
    val minAltitudeM: Double,
    val maxAltitudeM: Double,
    val avgGradientPct: Double,
    val maxGradientPct: Double,
    val verticalAscentMph: Double,
    val source: AltitudeSource,
    val quality: ElevationQuality,
    val profilePoints: List<ElevationProfilePoint>
)

data class HikeAnalytics(
    val activityId: String,
    val distanceKm: Double,
    val durationSec: Int,
    val avgSpeedKmh: Double,
    val avgPaceSecPerKm: Int?,
    val avgPaceText: String,
    val hasGpsRoute: Boolean,
    val hasElevationData: Boolean,
    val elevationGainM: Double,
    val elevationLossM: Double,
    val minAltitudeM: Double?,
    val maxAltitudeM: Double?,
    val avgGradientPct: Double,
    val maxGradientPct: Double,
    val verticalAscentMph: Double,
    val estimatedKcal: Int,
    val altitudeSource: AltitudeSource,
    val elevationQuality: ElevationQuality,
    val profilePoints: List<ElevationProfilePoint>,
    val totalUphillKm: Double,
    val totalDownhillKm: Double
)

data class HikeComparisonResult(
    val latest: HikeAnalytics,
    val previous: HikeAnalytics,
    val distanceDeltaKm: Double,
    val durationDeltaSec: Int,
    val gainDeltaM: Double,
    val maxAltitudeDeltaM: Double?,
    val speedDeltaKmh: Double
)

/** Standard ISA barometric altitude relative change in metres from sea-level reference. */
fun pressureHpaToAltitudeMeters(pressureHpa: Float): Double {
    val safe = pressureHpa.toDouble().coerceIn(250.0, 1100.0)
    return 44330.0 * (1.0 - (safe / 1013.25).pow(0.19029495718))
}

/**
 * Cleans raw GPS/barometric elevation series against vertical velocity spikes and standing jitter,
 * computes hysteresis-filtered cumulative gain/loss, min/max altitude, and uphill/downhill gradients.
 */
fun filterElevationTrack(
    points: List<ShareRoutePoint>,
    durationSec: Int = 0,
    sourceHint: AltitudeSource = AltitudeSource.GpsFiltered,
    accuracyMeters: Float? = null
): FilteredElevationResult? {
    val indexedEle = points.mapIndexedNotNull { idx, pt ->
        val ele = pt.eleM?.takeIf { it.isFinite() && it in -420.0..8850.0 } ?: return@mapIndexedNotNull null
        idx to ele
    }
    if (indexedEle.size < 2) return null

    // 1. Clamp isolated single-sample vertical velocity spikes (> 2.8–3.8 m/s instantaneous vertical velocity),
    // scaling linearly with interval dtSec up to 1,200 m so multi-minute sparse GPX segments are never crushed.
    val despiked = DoubleArray(indexedEle.size)
    despiked[0] = indexedEle[0].second
    for (i in 1 until indexedEle.size) {
        val prevIdx = indexedEle[i - 1].first
        val curIdx = indexedEle[i].first
        val raw = indexedEle[i].second
        val prevEle = despiked[i - 1]
        val dtSec = ((points[curIdx].timeMs - points[prevIdx].timeMs).takeIf { it > 0L }?.div(1000.0)) ?: 5.0
        val horizM = routeDistanceMeters(points[prevIdx], points[curIdx]).coerceAtLeast(0.0)
        // Account for both vertical ascent rate and realistic steep terrain (~65 deg max slope)
        val verticalLimit = if (sourceHint == AltitudeSource.BarometerFused) dtSec * 2.8 else dtSec * 3.8
        val terrainLimit = horizM * 1.15
        val maxAllowedJump = maxOf(verticalLimit, terrainLimit).coerceIn(if (sourceHint == AltitudeSource.BarometerFused) 4.0 else 6.0, 1200.0)
        val d = raw - prevEle
        despiked[i] = if (abs(d) > maxAllowedJump) {
            val nextEle = indexedEle.getOrNull(i + 1)?.second
            if (nextEle != null && abs(nextEle - prevEle) <= maxAllowedJump * 1.4) {
                (prevEle + nextEle) * 0.5
            } else {
                prevEle + d.coerceIn(-maxAllowedJump, maxAllowedJump)
            }
        } else {
            raw
        }
    }

    // 2. Build cumulative distance first so we only apply low-pass jitter smoothing on dense tracks (< 80 m/pt)
    val cumulativeDistM = DoubleArray(points.size)
    for (i in 1 until points.size) {
        val d = routeDistanceMeters(points[i - 1], points[i])
        cumulativeDistM[i] = cumulativeDistM[i - 1] + if (d in 0.0..2000.0) d else 0.0
    }
    val avgSpanM = if (indexedEle.size > 1) {
        (cumulativeDistM[indexedEle.last().first] - cumulativeDistM[indexedEle.first().first]) / (indexedEle.size - 1)
    } else 0.0

    val smoothed = DoubleArray(despiked.size)
    if (avgSpanM >= 80.0) {
        // Sparse waypoints (>= 80 m spacing): preserve true recorded peak & valley altitudes without flat-topping
        for (i in despiked.indices) smoothed[i] = despiked[i]
    } else {
        for (i in despiked.indices) {
            val p = despiked[(i - 1).coerceAtLeast(0)]
            val c = despiked[i]
            val n = despiked[(i + 1).coerceAtMost(despiked.lastIndex)]
            smoothed[i] = if (sourceHint == AltitudeSource.BarometerFused) {
                p * 0.15 + c * 0.70 + n * 0.15
            } else {
                p * 0.25 + c * 0.50 + n * 0.25
            }
        }
    }

    // 3. Cumulative ascent/descent with noise-floor hysteresis deadband
    val deadbandM = if (sourceHint == AltitudeSource.BarometerFused) 0.8 else 2.2
    var anchorEle = smoothed[0]
    var cumGain = 0.0
    var cumLoss = 0.0
    for (i in 1 until smoothed.size) {
        val delta = smoothed[i] - anchorEle
        if (delta >= deadbandM) {
            cumGain += delta
            anchorEle = smoothed[i]
        } else if (delta <= -deadbandM) {
            cumLoss += -delta
            anchorEle = smoothed[i]
        }
    }

    // 4. Build per-sample cumulative distance and section gradients

    val profile = ArrayList<ElevationProfilePoint>(indexedEle.size)
    var lastProfDist = cumulativeDistM[indexedEle[0].first]
    var lastProfEle = smoothed[0]
    var maxGradPct = 0.0
    var absGradWeightedSum = 0.0
    var gradDistSum = 0.0

    val firstTimeSec = (points[indexedEle[0].first].timeMs / 1000L).toInt().coerceAtLeast(0)
    profile += ElevationProfilePoint(
        distanceKm = cumulativeDistM[indexedEle[0].first] / 1000.0,
        elevationM = smoothed[0],
        gradientPct = 0.0,
        timeSec = firstTimeSec,
        direction = SlopeDirection.Flat
    )

    for (k in 1 until indexedEle.size) {
        val ptIdx = indexedEle[k].first
        val dM = cumulativeDistM[ptIdx]
        val ele = smoothed[k]
        val spanM = (dM - lastProfDist).coerceAtLeast(0.0)
        val rawSlopePct = if (spanM >= 15.0) {
            (((ele - lastProfEle) / spanM) * 100.0).coerceIn(-45.0, 45.0)
        } else 0.0
        if (spanM >= 15.0) {
            if (abs(rawSlopePct) > maxGradPct) maxGradPct = abs(rawSlopePct)
            absGradWeightedSum += abs(rawSlopePct) * spanM
            gradDistSum += spanM
            lastProfDist = dM
            lastProfEle = ele
        }
        val dir = when {
            rawSlopePct >= 2.0 -> SlopeDirection.Uphill
            rawSlopePct <= -2.0 -> SlopeDirection.Downhill
            else -> SlopeDirection.Flat
        }
        profile += ElevationProfilePoint(
            distanceKm = dM / 1000.0,
            elevationM = ele,
            gradientPct = rawSlopePct,
            timeSec = (points[ptIdx].timeMs / 1000L).toInt().coerceAtLeast(0),
            direction = dir
        )
    }

    val totalDistM = cumulativeDistM.lastOrNull() ?: 0.0
    val avgGrad = when {
        gradDistSum > 20.0 -> absGradWeightedSum / gradDistSum
        totalDistM >= 50.0 -> (((cumGain + cumLoss) / totalDistM) * 100.0).coerceIn(0.0, 45.0)
        else -> 0.0
    }

    val activeHours = when {
        durationSec > 60 -> durationSec / 3600.0
        points.last().timeMs > points.first().timeMs + 60_000L ->
            (points.last().timeMs - points.first().timeMs) / 3_600_000.0
        else -> 0.0
    }
    val ascentMph = if (activeHours > 0.01 && cumGain > 0.0) cumGain / activeHours else 0.0

    val quality = when {
        sourceHint == AltitudeSource.Unavailable -> ElevationQuality.Unavailable
        !sourceHint.measured -> ElevationQuality.Low
        sourceHint == AltitudeSource.BarometerFused && indexedEle.size >= 4 -> ElevationQuality.High
        accuracyMeters != null && accuracyMeters <= 12f && indexedEle.size >= 5 -> ElevationQuality.High
        indexedEle.size >= 4 -> ElevationQuality.Fair
        else -> ElevationQuality.Low
    }

    return FilteredElevationResult(
        smoothedElevationsM = smoothed.toList(),
        cumulativeGainM = cumGain,
        cumulativeLossM = cumLoss,
        minAltitudeM = smoothed.minOrNull() ?: indexedEle[0].second,
        maxAltitudeM = smoothed.maxOrNull() ?: indexedEle[0].second,
        avgGradientPct = avgGrad,
        maxGradientPct = maxGradPct,
        verticalAscentMph = ascentMph,
        source = sourceHint,
        quality = quality,
        profilePoints = downSampleElevationProfile(profile, maxSamples = 64)
    )
}

private fun downSampleElevationProfile(
    raw: List<ElevationProfilePoint>,
    maxSamples: Int
): List<ElevationProfilePoint> {
    if (raw.size <= maxSamples) return raw
    val out = ArrayList<ElevationProfilePoint>(maxSamples)
    val step = (raw.size - 1).toDouble() / (maxSamples - 1)
    for (i in 0 until maxSamples) {
        val idx = (i * step).roundToInt().coerceIn(0, raw.lastIndex)
        out += raw[idx]
    }
    return out
}

/** Hiking calorie estimate incorporating uphill vertical work (inspired by Pandolf/Minetti load-free grade cost). */
fun estimateHikingKcal(durationSec: Int, distanceKm: Double, elevationGainM: Double, bodyWeightKg: Double): Int {
    if (durationSec <= 0) return 0
    val hours = durationSec / 3600.0
    val weight = bodyWeightKg.coerceIn(35.0, 220.0)
    val baseMet = activityMet("Hiking")
    val baseKcal = (baseMet * 3.5 * weight / 200.0) * (durationSec / 60.0)
    // Mechanical work against gravity: m*g*h with ~24% human muscular efficiency (~1 kcal ≈ 4184 J -> ~0.0097 * weight * gainM)
    val uphillBonusKcal = (elevationGainM.coerceAtLeast(0.0) * weight * 0.0095).coerceAtMost(hours * 600.0)
    val speedBonus = if (hours > 0.05 && distanceKm / hours > 4.8) 1.0 + ((distanceKm / hours - 4.8) * 0.12).coerceAtMost(0.35) else 1.0
    return ((baseKcal * speedBonus) + uphillBonusKcal).roundToInt().coerceAtLeast(1)
}

fun PrototypeState.computeHikeAnalytics(activity: SavedActivity): HikeAnalytics {
    val imperial = units == "Imperial"
    val paceUnitMetres = if (imperial) 1609.344 else 1000.0
    val paceTag = if (imperial) "/mi" else "/km"
    val hasGps = activity.routePoints.size >= 2
    val distKm = if (hasGps) routeDistanceKm(activity.routePoints) else (activity.distanceKm() ?: 0.0)
    val duration = activity.duration.coerceAtLeast(0)
    val avgSpeedKmh = if (duration > 0 && distKm > 0.0) distKm / (duration / 3600.0) else 0.0

    val avgPaceSecPerKm = if (distKm >= 0.05 && duration > 0) {
        (duration / distKm).roundToInt().takeIf { it in 60..7200 }
    } else null
    val avgPaceText = if (distKm >= 0.05 && duration > 0) {
        val secPerUnit = ((duration / (distKm * 1000.0)) * paceUnitMetres).roundToInt()
        if (secPerUnit in 60..14400) "${clock(secPerUnit)} $paceTag" else "—"
    } else "—"

    val persistedMeta = activityHikeMeta[activity.id]
    val sourceHint = persistedMeta?.altitudeSource
        ?: if (activity.routePoints.any { it.eleM != null }) AltitudeSource.GpsFiltered else AltitudeSource.Unavailable

    val filtered = filterElevationTrack(activity.routePoints, durationSec = duration, sourceHint = sourceHint)
    val effectiveGain = filtered?.cumulativeGainM ?: persistedMeta?.elevationGainM ?: 0.0
    val effectiveLoss = filtered?.cumulativeLossM ?: persistedMeta?.elevationLossM ?: 0.0
    val minAlt = filtered?.minAltitudeM ?: persistedMeta?.minAltitudeM
    val maxAlt = filtered?.maxAltitudeM ?: persistedMeta?.maxAltitudeM
    val avgGrad = filtered?.avgGradientPct ?: persistedMeta?.avgGradientPct ?: 0.0
    val maxGrad = filtered?.maxGradientPct ?: persistedMeta?.maxGradientPct ?: 0.0
    val ascentMph = filtered?.verticalAscentMph ?: persistedMeta?.verticalAscentMph ?: 0.0
    val finalSource = filtered?.source ?: persistedMeta?.altitudeSource ?: AltitudeSource.Unavailable
    val finalQuality = filtered?.quality ?: persistedMeta?.elevationQuality ?: ElevationQuality.Unavailable
    val hasEle = filtered != null || (persistedMeta != null && persistedMeta.altitudeSource != AltitudeSource.Unavailable)

    var uphillKm = 0.0
    var downhillKm = 0.0
    val profile = filtered?.profilePoints.orEmpty()
    for (i in 1 until profile.size) {
        val segDist = (profile[i].distanceKm - profile[i - 1].distanceKm).coerceAtLeast(0.0)
        when (profile[i].direction) {
            SlopeDirection.Uphill -> uphillKm += segDist
            SlopeDirection.Downhill -> downhillKm += segDist
            SlopeDirection.Flat -> Unit
        }
    }

    val kcal = estimateHikingKcal(duration, distKm, effectiveGain, bodyWeightKg())

    return HikeAnalytics(
        activityId = activity.id,
        distanceKm = distKm,
        durationSec = duration,
        avgSpeedKmh = avgSpeedKmh,
        avgPaceSecPerKm = avgPaceSecPerKm,
        avgPaceText = avgPaceText,
        hasGpsRoute = hasGps,
        hasElevationData = hasEle,
        elevationGainM = effectiveGain,
        elevationLossM = effectiveLoss,
        minAltitudeM = minAlt,
        maxAltitudeM = maxAlt,
        avgGradientPct = avgGrad,
        maxGradientPct = maxGrad,
        verticalAscentMph = ascentMph,
        estimatedKcal = kcal,
        altitudeSource = finalSource,
        elevationQuality = finalQuality,
        profilePoints = profile,
        totalUphillKm = uphillKm,
        totalDownhillKm = downhillKm
    )
}

fun PrototypeState.compareLastTwoHikes(): HikeComparisonResult? {
    val hikes = savedActivities
        .filter { it.type == "Hiking" && it.duration >= 60 }
        .sortedByDescending { it.timestamp }
    if (hikes.size < 2) return null
    val latest = computeHikeAnalytics(hikes[0])
    val prev = computeHikeAnalytics(hikes[1])
    val maxAltDelta = if (latest.maxAltitudeM != null && prev.maxAltitudeM != null) {
        latest.maxAltitudeM - prev.maxAltitudeM
    } else null
    return HikeComparisonResult(
        latest = latest,
        previous = prev,
        distanceDeltaKm = latest.distanceKm - prev.distanceKm,
        durationDeltaSec = latest.durationSec - prev.durationSec,
        gainDeltaM = latest.elevationGainM - prev.elevationGainM,
        maxAltitudeDeltaM = maxAltDelta,
        speedDeltaKmh = latest.avgSpeedKmh - prev.avgSpeedKmh
    )
}

fun PrototypeState.monthlyHikingSummary(nowMs: Long = epochMillis()): Triple<Int, Double, Double> {
    val cutoff = nowMs - 30L * 86_400_000L
    val monthHikes = savedActivities.filter { it.type == "Hiking" && it.duration >= 60 && (it.timestamp == 0L || it.timestamp >= cutoff) }
    var distKm = 0.0
    var gainM = 0.0
    monthHikes.forEach { a ->
        val analytics = computeHikeAnalytics(a)
        distKm += analytics.distanceKm
        gainM += analytics.elevationGainM
    }
    return Triple(monthHikes.size, distKm, gainM)
}
