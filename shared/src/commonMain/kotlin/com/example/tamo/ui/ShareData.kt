package com.example.tamo.ui

import kotlin.math.*

internal fun studioZoomStops(range: ClosedFloatingPointRange<Float>): List<Pair<Float, String>> {
    if (!range.start.isFinite() || !range.endInclusive.isFinite() || range.start <= 0f || range.endInclusive < range.start) return emptyList()
    val standard = listOf(1f, 1.5f, 2f, 3f, 5f).filter { it in range }
    val stops = buildList {
        if (range.start < 1f) add(range.start)
        addAll(standard)
        if (isEmpty()) add(range.start)
    }
    return stops.map { it to ((it * 10f).roundToInt() / 10f).toString().removeSuffix(".0") }
}

data class ShareMetric(val label:String,val value:String,val unit:String="")
/** Pan limits in frame-width/frame-height units, including the initial crop. */
fun sharePhotoPanLimits(photoRatio:Float,frameRatio:Float,zoom:Float):Pair<Float,Float> =
    ((max(1f,photoRatio/frameRatio)*zoom-1f)/2f).coerceAtLeast(0f) to
    ((max(1f,frameRatio/photoRatio)*zoom-1f)/2f).coerceAtLeast(0f)
data class ShareContent(val title:String,val metrics:List<ShareMetric>,val xp:Int=0,val hasData:Boolean=true)
fun shareDistance(value:Double):String {
    val rounded=(value*100).roundToLong();return "${rounded/100}.${(rounded%100).toString().padStart(2,'0')}"
}
fun shareDuration(seconds:Int):String {
    val s=seconds.coerceAtLeast(0)
    return if(s>=3600)"${s/3600}:${((s%3600)/60).toString().padStart(2,'0')}:${(s%60).toString().padStart(2,'0')}" else "${s/60}m ${s%60}s"
}
fun SavedActivity.shareContent(imperial:Boolean=false):ShareContent {
    val stats=mutableListOf<ShareMetric>();val def=activityDefinition(type)
    val km=distanceKm()?.takeIf{it.isFinite()&&it>=0}
    if(km!=null){
        val distance=if(imperial)km/1.609344 else km
        stats+=ShareMetric("Distance",shareDistance(distance),if(imperial)"mi" else "km")
        if(km>0&&duration>0){
            if(type in listOf("Cycling","Indoor cycling","Elliptical")){
                stats+=ShareMetric("Avg speed",number(distance*3600/duration),if(imperial)"mph" else "km/h")
            }else{
                val metres=if(imperial&&def.paceDistanceMetres==1000)1609.344 else def.paceDistanceMetres.toDouble()
                val sec=(duration/(km*1000)*metres).roundToInt()
                stats+=ShareMetric("Avg pace",clock(sec),if(metres==1609.344)"/mi" else if(metres==1000.0)"/km" else "/${metres.toInt()} m")
            }
        }
    }else if(metric!=null&&def.metric!=ActivityMetric.Time)stats+=ShareMetric(def.metric.label,number(metric),def.metric.unit)
    stats+=ShareMetric("Time",shareDuration(duration))
    return ShareContent(type,stats,rewardXp)
}
fun PrototypeState.shareContent():ShareContent {
    if(shareSource=="Outdoor activity"){
        val entry=if(shareSessionId.isBlank())savedActivities.firstOrNull() else savedActivities.find{it.id==shareSessionId}
        val base=entry?.shareContent(shareUnits=="Miles")?:return ShareContent("Your next move",emptyList(),hasData=false)
        val hikeExtra = if (entry.type == "Hiking") {
            val h = computeHikeAnalytics(entry)
            buildList {
                if (h.hasElevationData && h.elevationGainM >= 1.0) {
                    add(ShareMetric("Elev Gain", "+${h.elevationGainM.roundToInt()}", "m"))
                    h.maxAltitudeM?.let { add(ShareMetric("Peak Alt", "${it.roundToInt()}", "m")) }
                }
            }
        } else emptyList()
        val kcal=entry.estimatedKcal(bodyWeightKg(), activityHikeMeta[entry.id])
        val extra = hikeExtra + (if(shareCalories&&kcal>0) listOf(ShareMetric("Est. kcal",kcal.toString(),"kcal")) else emptyList())
        return if(extra.isNotEmpty()) base.copy(metrics=base.metrics+extra) else base
    }
    if(shareSource=="Rest Day") {
        val weekW = periodWorkouts("Week")
        val weekA = periodActivities("Week")
        val weekTotal = weekW.size + weekA.size
        val targetW = weeklyTargets.workouts.coerceAtLeast(1)
        val weekVolKg = weekW.sumOf { it.volumeKg }
        val wUnit = normalizeWeightUnit(weightUnit)
        val overview = computeFlexOverview(FlexPeriodWindow.D7)
        val metrics = mutableListOf(
            ShareMetric("Week", "$weekTotal/$targetW", if (targetW == 1) "session" else "sessions"),
            ShareMetric("Streak", "${overview.currentStreakDays}", "days")
        )
        if (weekVolKg > 0.0) {
            metrics += ShareMetric("7d Volume", formatVolume(weekVolKg, wUnit), wUnit)
        } else {
            val activeSec = weekW.sumOf { it.duration } + weekA.sumOf { it.duration }
            metrics += ShareMetric("7d Active", shareDuration(activeSec))
        }
        metrics += ShareMetric("Status", "Recovery")
        return ShareContent("Rest Day", metrics, xp = 0, hasData = true)
    }
    if(shareSource=="Rank") {
        val rank = computeTamoRank()
        val verifiedCount = rank.qualifiedWorkouts + rank.qualifiedActivities
        val metrics = mutableListOf(
            ShareMetric("Rank Tier", rank.displayTitle),
            ShareMetric("Score", "${rank.totalScore}", "/1000"),
            ShareMetric("Level", level.toString()),
            ShareMetric("Verified", "$verifiedCount", if (verifiedCount == 1) "session" else "sessions")
        )
        return ShareContent("TAMO Rank", metrics, xp = 0, hasData = true)
    }
    if(shareSource=="Body Map") {
        val w = if(shareSessionId.isBlank()) savedWorkouts.firstOrNull() else savedWorkouts.find{ it.id == shareSessionId }
        val customMode = shareAnatomyCustomMuscles || shareCustomHeadline.isNotBlank()
        if (w != null && !customMode) {
            val summary = computeWorkoutJournalSummary(w)
            val metrics = listOf(
                ShareMetric("Duration", shareDuration(w.duration)),
                ShareMetric("Exercises", summary.exercisesCount.toString()),
                ShareMetric("Sets", summary.workingSetsCount.toString()),
                ShareMetric("Focus", summary.primaryRegions.joinToString(" · ") { it.title }.ifBlank { summary.split.badge })
            )
            return ShareContent("DAY ${savedWorkouts.size.coerceAtLeast(1)} · BODY MAP", metrics, xp = w.rewardXp, hasData = true)
        }
        val titleHint = shareCustomHeadline.trim()
        if (workoutActive && !workoutSaved && workoutExercises.isNotEmpty() && (titleHint.isBlank() || titleHint.equals(workoutName, ignoreCase = true))) {
            val (prim, _) = computeRoutineMuscleRegions(workoutExercises.toList())
            val focusText = prim.take(2).joinToString(" · ") { it.title }.ifBlank { "Training" }
            val liveMetrics = listOf(
                ShareMetric("Focus", focusText),
                ShareMetric("Time", shareDuration(sessionSeconds)),
                ShareMetric("Sets Done", completedSets.toString()),
                ShareMetric("Status", "In Progress")
            )
            return ShareContent(workoutName.ifBlank { "Active Session" }, liveMetrics, hasData = true)
        }
        if (customMode) {
            val primList = shareCustomPrimaryMuscles.toList()
            val secList = shareCustomSecondaryMuscles.filter { it !in primList }
            val focusLabel = primList.take(2).joinToString(" · ") { it.title }
                .ifBlank { secList.take(2).joinToString(" · ") { it.title } }
                .ifBlank { "Full Body" }
            val matchedRoutine = (routines + DemoRoutines).firstOrNull { r ->
                titleHint.isNotBlank() && (r.name.equals(titleHint, ignoreCase = true) || r.name.contains(titleHint, ignoreCase = true))
            }
            val todayPlanMatches = titleHint.isNotBlank() && (
                plans.any { it.day == localDay() && !it.skipped && it.title.equals(titleHint, ignoreCase = true) } ||
                    setupWeekAssignments[weekday(localDay())]?.equals(titleHint, ignoreCase = true) == true
                )
            val statusVal = if (todayPlanMatches) "Today's Plan" else "Session Ready"
            val metrics = buildList {
                add(ShareMetric("Target", focusLabel))
                if (matchedRoutine != null) {
                    add(ShareMetric("Est. Time", "${matchedRoutine.minutes}m"))
                    add(ShareMetric("Exercises", matchedRoutine.exercises.size.toString()))
                } else {
                    add(ShareMetric("Zones", "${(primList.size + secList.size).coerceAtLeast(1)} active"))
                }
                add(ShareMetric("Status", statusVal))
            }
            return ShareContent(titleHint.ifBlank { "Body Map" }, metrics, hasData = true)
        }
        val heat30 = computeMuscleHeatMap(FlexPeriodWindow.D30).filter { it.effectiveSets > 0.5 }
        val topFocus = heat30.sortedByDescending { it.effectiveSets }.take(2).joinToString(" · ") { it.region.title }.ifBlank { "Ready to Train" }
        return ShareContent("30D BODY MAP", listOf(
            ShareMetric("Active Zones", "${heat30.size}/9"),
            ShareMetric("Top Focus", topFocus),
            ShareMetric("Workouts", savedWorkouts.size.toString())
        ), hasData = true)
    }
    if(shareSource=="Character")return ShareContent("Growing with you",listOf(ShareMetric("Level",level.toString()),ShareMetric("Saved sessions",(savedWorkouts.size+savedActivities.size).toString())))
    if(shareSource=="Exercise PR") {
        val records = exerciseRecords()
        val picked = if (shareSessionId.isNotBlank()) {
            records.firstOrNull { it.name.equals(shareSessionId, ignoreCase = true) }
        } else {
            records.maxWithOrNull(compareBy<ExerciseRecord>({ it.bestLoad ?: -1.0 }, { it.bestReps }, { it.bestSeconds }))
        } ?: return ShareContent("Exercise PR", emptyList(), hasData = false)
        val wUnit = normalizeWeightUnit(weightUnit)
        val ex = exercises.find { it.name == picked.name }
        val workingRows = savedWorkouts.flatMap { w ->
            w.sets[picked.name].orEmpty().filter { it.done && it.kind != SetKind.WarmUp && it.validFor(ex) }
        }
        val metrics = mutableListOf<ShareMetric>()
        if (picked.bestLoad != null && picked.bestLoad > 0.0) {
            metrics += ShareMetric("Best lift", formatLoad(picked.bestLoad, wUnit), wUnit)
            val bestE1rm = workingRows.mapNotNull { it.estimated1RmKg() }.maxOrNull()
            if (bestE1rm != null && bestE1rm > picked.bestLoad + 0.1) {
                metrics += ShareMetric("Est. 1RM", formatLoad(bestE1rm, wUnit), wUnit)
            }
            metrics += if (picked.bestSeconds > 0) ShareMetric("Best hold", "${picked.bestSeconds}s")
                else ShareMetric("Best reps", picked.bestReps.toString())
        } else if (picked.bestSeconds > 0) {
            metrics += ShareMetric("Best hold", picked.bestSeconds.toString(), "sec")
        } else {
            metrics += ShareMetric("Best set", picked.bestReps.toString(), "reps")
        }
        metrics += ShareMetric("Sessions", picked.sessions.toString())
        return ShareContent("PR · ${picked.name}", metrics, xp = 0, hasData = true)
    }
    if(shareSource=="Bukang-Liwayway") {
        if (shareSessionId.startsWith("bestiary:")) {
            val typeName = shareSessionId.removePrefix("bestiary:")
            val enemy = com.example.tamo.game.EnemyType.entries.firstOrNull { it.name == typeName }
            if (enemy != null) {
                val slain = folkloreMeta.enemyKills[enemy] ?: folkloreMeta.bossDefeats[enemy] ?: 0
                val discCount = folkloreMeta.discoveredEnemies.size
                val metrics = listOf(
                    ShareMetric("Class", enemy.category.label),
                    ShareMetric(if (enemy.boss) "Defeated" else "Slain", slain.toString()),
                    ShareMetric("Bestiary", "$discCount/${com.example.tamo.game.EnemyType.entries.size}")
                )
                return ShareContent("Bestiary · ${enemy.title}", metrics, hasData = enemy in folkloreMeta.discoveredEnemies || slain > 0)
            }
        }
        val bestSec = maxOf(gameBestSeconds, lastHuntSeconds)
        val hasGame = gameRuns > 0 || bestSec > 0 || folkloreMeta.totalKills > 0 || lastHuntSeconds > 0
        if (!hasGame) return ShareContent("Bukang-Liwayway", emptyList(), hasData = false)
        val metrics = if (lastHuntSeconds > 0) {
            listOf(
                ShareMetric("Survived", shareDuration(lastHuntSeconds)),
                ShareMetric("Slain", lastHuntKills.toString()),
                ShareMetric("Stage", lastHuntStage.toString())
            ) + if (lastHuntBosses > 0) listOf(ShareMetric("Bosses", lastHuntBosses.toString()))
                else listOf(ShareMetric("Bestiary", "${folkloreMeta.discoveredEnemies.size}/${com.example.tamo.game.EnemyType.entries.size}"))
        } else {
            listOf(
                ShareMetric("Best hunt", shareDuration(bestSec)),
                ShareMetric("Slain", folkloreMeta.totalKills.toString()),
                ShareMetric("Bosses", gameBosses.toString()),
                ShareMetric("Bestiary", "${folkloreMeta.discoveredEnemies.size}/${com.example.tamo.game.EnemyType.entries.size}")
            )
        }
        val title = if (lastHuntSeconds > 0) "Hunt · $lastHuntModeTitle" else "Bukang-Liwayway"
        return ShareContent(title, metrics, xp = lastHuntXp, hasData = true)
    }
    if(shareSource.endsWith("recap")){
        val period=shareSource.substringBefore(" ");val w=periodWorkouts(period);val a=periodActivities(period)
        val distance=a.sumOf{it.distanceKm()?:0.0};val miles=shareUnits=="Miles"
        val kcal=w.sumOf{it.estimatedKcal(bodyWeightKg())}+a.sumOf{it.estimatedKcal(bodyWeightKg())}
        val metrics=listOf(ShareMetric("Sessions",(w.size+a.size).toString()),ShareMetric("Active time",shareDuration(w.sumOf{it.duration}+a.sumOf{it.duration})),ShareMetric("Distance",shareDistance(if(miles)distance/1.609344 else distance),if(miles)"mi" else "km"))+if(shareCalories&&kcal>0)listOf(ShareMetric("Est. kcal",kcal.toString(),"kcal")) else emptyList()
        return ShareContent(shareSource,metrics,w.sumOf{it.rewardXp}+a.sumOf{it.rewardXp},w.isNotEmpty()||a.isNotEmpty())
    }
    if(shareSource!="Workout"){
        val gameFeat = com.example.tamo.game.GameAchievementCatalog.firstOrNull {
            (it.id == shareSource || it.title == shareSource) && it.id in folkloreMeta.unlockedGameAchievements
        }
        if (gameFeat != null) {
            val metrics = listOf(
                ShareMetric("Rarity", gameFeat.rarity.label),
                ShareMetric("Category", gameFeat.category.label),
                ShareMetric("Reward", "+${gameFeat.rewardFragments}F")
            )
            return ShareContent(gameFeat.title, metrics, xp = gameFeat.rewardCoins, hasData = true)
        }
        val legacy=currentBadges().find{it.name==shareSource&&it.progress>=1}
        val ach=achievementSnapshots().find{(it.definition.id==shareSource||it.definition.title==shareSource||it.definition.legacyBadgeName==shareSource)&&it.unlocked}
        if (ach != null) {
            val metrics = mutableListOf(ShareMetric("Rarity", ach.definition.rarity.label), ShareMetric("Milestone", ach.progressText))
            metrics += ShareMetric("Reward", "+${ach.definition.xpReward} XP")
            return ShareContent(ach.definition.title, metrics, ach.unlocked.let { ach.definition.xpReward }, hasData = true)
        }
        val subtitle = legacy?.target?.takeIf { it.isNotBlank() } ?: "Unlocked"
        return ShareContent(shareSource,if(legacy!=null)listOf(ShareMetric("Milestone",subtitle))else emptyList(),hasData=legacy!=null)
    }
    val w=if(shareSessionId.isBlank())savedWorkouts.firstOrNull() else savedWorkouts.find{it.id==shareSessionId}
    return w?.let{
        var reps=0;var seconds=0;var workingCount=0
        var topScore=-1.0;var topEx="";var topDetail=""
        it.sets.forEach{(name,rows)->val exercise=exercises.find{e->e.name==name};rows.filter{r->r.done&&r.kind==SetKind.Working&&r.validFor(exercise)}.forEach{row->
            workingCount++
            val value=(row.reps.toIntOrNull()?:0)*if(exercise?.unilateral()==true)2 else 1
            if(exercise?.tracking()?.timed()==true)seconds+=value else reps+=value
            val kgVal=row.kg.toDoubleOrNull()?:0.0
            val repVal=row.reps.toIntOrNull()?:0
            val score=if(kgVal>0.0) kgVal*(1.0+repVal/30.0)+1000.0 else repVal.toDouble()
            if(score>topScore){
                topScore=score
                topEx=name
                val wU=normalizeWeightUnit(weightUnit)
                topDetail=when {
                    kgVal>0.0 -> "${formatLoad(kgVal, wU)} $wU × $repVal"
                    exercise?.tracking()?.timed()==true -> "${repVal}s"
                    else -> "$repVal reps"
                }
            }
        }}
        val totalDone=it.sets.values.flatten().count{r->r.done}
        val wUnit=normalizeWeightUnit(weightUnit)
        val effort=when {
            it.volumeKg>0 -> ShareMetric("Volume",formatVolume(it.volumeKg, wUnit),wUnit)
            reps>0 -> ShareMetric("Repetitions",reps.toString())
            seconds>0 -> ShareMetric("Hold time",shareDuration(seconds))
            else -> ShareMetric("Sets done",totalDone.toString())
        }
        val kcal=it.estimatedKcal(bodyWeightKg())
        val countLabel = if (workingCount > 0) ShareMetric("Working sets",workingCount.toString()) else ShareMetric("Completed sets",totalDone.toString())
        val topMetric = if (workingCount > 0 && topEx.isNotBlank()) listOf(ShareMetric("Top lift", "${topEx.take(14)}${if (topEx.length > 14) "…" else ""} · $topDetail")) else emptyList()
        val finalMetrics = listOf(ShareMetric("Time",shareDuration(it.duration)),effort,countLabel) + (if(shareCalories&&kcal>0)listOf(ShareMetric("Est. kcal",kcal.toString(),"kcal")) else emptyList()) + topMetric
        ShareContent(it.title,finalMetrics,it.rewardXp)
    }
        ?:ShareContent("Your next session",emptyList(),hasData=false)
}
data class ShareRoutePoint(
    val lat: Double,
    val lon: Double,
    val eleM: Double? = null,
    val timeMs: Long = 0L
)
data class ShareRoute(val segments:List<List<ShareRoutePoint>>) {
    val pointCount get()=segments.sumOf{it.size}
}
/** No XML entity expansion or network access. Bounded input; preserves track gaps and optional elevation. */
fun parseShareGpx(text:String):ShareRoute {
    require(text.length<=5_000_000){"Choose a GPX file under 5 MB."}
    require(Regex("""<(?:[\w-]+:)?gpx\b""",RegexOption.IGNORE_CASE).containsMatchIn(text)){"This is not a GPX file."}
    require(!text.contains("<!DOCTYPE",true)){"GPX document types are not supported."}
    val clean=text.replace(Regex("""<!--[\s\S]*?-->"""),"")
    require(Regex("""</(?:[\w-]+:)?gpx\s*>""",RegexOption.IGNORE_CASE).containsMatchIn(clean)){"Incomplete GPX file."}
    val pieces=Regex("""</(?:[\w-]+:)?(?:trkseg|rte)\s*>""",RegexOption.IGNORE_CASE).split(clean)
    val ptRegex=Regex("""<(?:[\w-]+:)?(trkpt|rtept)\b([^>]*)>""",RegexOption.IGNORE_CASE)
    val eleRegex=Regex("""<(?:[\w-]+:)?ele\b[^>]*>\s*([^<\s]+)\s*</(?:[\w-]+:)?ele\s*>""",RegexOption.IGNORE_CASE)
    var count=0
    val segments=pieces.mapNotNull{piece->
        val points=ptRegex.findAll(piece).map{tag->
            require(++count<=20000){"Route has too many points (maximum 20,000)."}
            val tagName=tag.groupValues[1]
            fun coordinate(key:String):Double {
                val value=Regex("""\b$key\s*=\s*["']([^"']+)["']""",RegexOption.IGNORE_CASE).find(tag.groupValues[2])?.groupValues?.get(1)?.toDoubleOrNull()
                require(value!=null&&value.isFinite()){"Invalid route coordinates."};return value
            }
            val eleVal=if (!tag.value.trimEnd().endsWith("/>")) {
                val start=tag.range.last + 1
                val closeTag="</$tagName"
                val end=piece.indexOf(closeTag,start,ignoreCase=true).takeIf{it>=0}?:piece.length
                val inner=piece.substring(start,min(end,start+400))
                eleRegex.find(inner)?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf{it.isFinite()&&it in -500.0..9000.0}
            } else null
            ShareRoutePoint(coordinate("lat"),coordinate("lon"),eleM=eleVal).also{require(it.lat in -90.0..90.0&&it.lon in -180.0..180.0){"Invalid route coordinates."}}
        }.toList()
        points.takeIf{it.size>=2}
    }
    require(segments.isNotEmpty()){"No track or route points found."}
    return ShareRoute(segments)
}
internal fun routeDistanceMeters(a:ShareRoutePoint,b:ShareRoutePoint):Double {
    val p=PI/180;val h=sin((b.lat-a.lat)*p/2).pow(2)+cos(a.lat*p)*cos(b.lat*p)*sin((b.lon-a.lon)*p/2).pow(2)
    return 6371000*2*asin(sqrt(h.coerceIn(0.0,1.0)))
}
internal fun routeDistanceKm(points:List<ShareRoutePoint>):Double {
    var totalM=0.0
    for(i in 1 until points.size) totalM+=routeDistanceMeters(points[i-1],points[i])
    return totalM/1000.0
}
/** Remove 200 m at each end. Short routes disappear rather than expose an endpoint. */
fun ShareRoute.privateSegments(hideEnds:Boolean):List<List<ShareRoutePoint>> {
    if(!hideEnds)return segments
    var travelled=0.0
    val indexed=segments.map{part->part.mapIndexed{i,p->if(i>0)travelled+=routeDistanceMeters(part[i-1],p);travelled to p}}
    if(travelled<=400)return emptyList()
    return indexed.mapNotNull{part->part.filter{it.first>=200&&it.first<=travelled-200}.map{it.second}.takeIf{it.size>=2}}
}
data class ShareRouteXY(val x:Float,val y:Float)
/** Equal-aspect Mercator projection with longitude unwrapping for dateline tracks. */
fun projectShareRoute(segments:List<List<ShareRoutePoint>>):List<List<ShareRouteXY>> {
    if(segments.isEmpty())return emptyList()
    var previous=segments.first().firstOrNull()?.lon?:return emptyList()
    val raw=segments.map{part->part.map{p->
        var lon=p.lon;while(lon-previous>180)lon-=360;while(lon-previous< -180)lon+=360;previous=lon
        lon*PI/180 to -ln(tan(PI/4+p.lat.coerceIn(-85.0,85.0)*PI/360))
    }}
    val all=raw.flatten();val minX=all.minOf{it.first};val minY=all.minOf{it.second}
    val dx=all.maxOf{it.first}-minX;val dy=all.maxOf{it.second}-minY;val span=max(dx,dy).coerceAtLeast(1e-8)
    return raw.map{part->part.map{ShareRouteXY(((it.first-minX+(span-dx)/2)/span).toFloat(),((it.second-minY+(span-dy)/2)/span).toFloat())}}
}

val TrailPresets: Map<String, ShareRoute> = mapOf(
    "City Loop" to ShareRoute(listOf(listOf(
        ShareRoutePoint(14.5547, 121.0244), ShareRoutePoint(14.5592, 121.0246),
        ShareRoutePoint(14.5598, 121.0310), ShareRoutePoint(14.5555, 121.0332),
        ShareRoutePoint(14.5522, 121.0295), ShareRoutePoint(14.5544, 121.0248)
    ))),
    "River Bend" to ShareRoute(listOf(listOf(
        ShareRoutePoint(14.5600, 121.0180), ShareRoutePoint(14.5635, 121.0220),
        ShareRoutePoint(14.5620, 121.0270), ShareRoutePoint(14.5665, 121.0310),
        ShareRoutePoint(14.5710, 121.0290), ShareRoutePoint(14.5745, 121.0340)
    ))),
    "Park Oval" to ShareRoute(listOf(listOf(
        ShareRoutePoint(14.5800, 121.0500), ShareRoutePoint(14.5835, 121.0512),
        ShareRoutePoint(14.5850, 121.0545), ShareRoutePoint(14.5835, 121.0578),
        ShareRoutePoint(14.5800, 121.0590), ShareRoutePoint(14.5765, 121.0578),
        ShareRoutePoint(14.5750, 121.0545), ShareRoutePoint(14.5765, 121.0512),
        ShareRoutePoint(14.5798, 121.0502)
    ))),
    "Out & Back" to ShareRoute(listOf(listOf(
        ShareRoutePoint(14.5400, 121.0100), ShareRoutePoint(14.5440, 121.0135),
        ShareRoutePoint(14.5485, 121.0160), ShareRoutePoint(14.5530, 121.0205),
        ShareRoutePoint(14.5488, 121.0168), ShareRoutePoint(14.5442, 121.0142),
        ShareRoutePoint(14.5405, 121.0106)
    ))),
    "Ridge Trail" to ShareRoute(listOf(listOf(
        ShareRoutePoint(14.6100, 121.1100), ShareRoutePoint(14.6130, 121.1140),
        ShareRoutePoint(14.6115, 121.1180), ShareRoutePoint(14.6160, 121.1210),
        ShareRoutePoint(14.6145, 121.1255), ShareRoutePoint(14.6195, 121.1285)
    )))
)

fun defaultTrailForActivity(activityType: String): ShareRoute = when (activityType) {
    "Cycling" -> TrailPresets.getValue("City Loop")
    "Hiking" -> TrailPresets.getValue("Ridge Trail")
    "Running" -> TrailPresets.getValue("River Bend")
    else -> TrailPresets.getValue("Park Oval")
}
