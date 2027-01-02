package com.example.tamo

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.tamo.game.*
import com.example.tamo.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest

@Composable
fun App(
    onThemeChanged: (Boolean) -> Unit = {},
    previewRoute: String? = null,
    previewArg: String = "",
    previewTheme: String = "Dark",
    ggufBridge: LocalGgufBridge = UnboundGgufBridge,
    reminderPlanId: String? = null,
    onReminderOpened: () -> Unit = {},
) {
    InitializeFormStorage()
    val initial=remember { previewRoute?.let { key -> Route.entries.find { it.name == key }?.let { Screen(it,if(it==Route.SessionEdit&&previewArg.isBlank())"sample-edit" else previewArg) } } }
    val storage=rememberTrainingStorage()
    val loadedState by produceState<PrototypeState?>(null,storage,initial) {
        value = withContext(Dispatchers.Default) { PrototypeState(demo=initial!=null && initial.route!=Route.Stats).apply {
        if(initial==null) {
            storage.read()?.let{restoreText(it)}
            if (unlockedAchievements.isEmpty() && achievementHistory.isEmpty() &&
                (savedWorkouts.isNotEmpty() || savedActivities.isNotEmpty() || setupCompleted)
            ) {
                evaluateAchievements("startup-sync", epochMillis(), silent = true)
            }
        }
        else {
            onboarding=false;theme=previewTheme
            if(initial.route in listOf(Route.SessionEdit,Route.ExerciseProgress)){
                val timestamp=epochMillis()-86400000L
                val rows=mapOf("Barbell bench press" to listOf(SetRow("40","10",true),SetRow("45","8",true)))
                savedWorkouts.add(SavedWorkout("Sample workout",125,"Sample notes · isolated preview",rows,"sample-edit",timestamp,760.0,10))
                savedWorkouts.add(SavedWorkout("Earlier sample",120,"",mapOf("Barbell bench press" to listOf(SetRow("35","10",true))),"sample-earlier",timestamp-7*86400000L,350.0,5))
                sessions.add(0,Session("Sample workout","Workout","Sample","760 kg","02:05 · 2 sets","sample-edit",sample=true))
            }
            if(initial.route == Route.Share) {
                val timestamp=epochMillis()-3600000L
                savedActivities.add(0, SavedActivity("trail-demo","Running",1695,5.2,"Morning river bend jog",timestamp))
                shareSource="Outdoor activity";shareSessionId="trail-demo"
                shareRoute=defaultTrailForActivity("Running");shareRouteVisible=true
                shareTemplate="Black + red";shareLayout="Grid";shareCharacter=true
            }
            if(initial.route == Route.Game) {
                name = "Jayriec"; level = 8; coins = 1250
                gameRuns = 4; gameBestSeconds = 542; gameBestLevel = 14; gameBosses = 2
                folkloreMeta.totalKills = 418; folkloreMeta.totalSurvivalSeconds = 1840
                folkloreMeta.discoveredEnemies += listOf(EnemyType.Tiyanak, EnemyType.Duwende, EnemyType.Kapre, EnemyType.Tikbalang, EnemyType.Manananggal, EnemyType.Bakunawa)
                folkloreMeta.enemyKills[EnemyType.Tiyanak] = 85
                folkloreMeta.enemyKills[EnemyType.Kapre] = 24
                folkloreMeta.bossDefeats[EnemyType.Bakunawa] = 2
                folkloreMeta.unlockedEnemySkins += "tiyanak_cursed"
                folkloreMeta.unlockedRewards += listOf("skin:tiyanak_cursed", "title:forest_walker", "badge:barangay_shield")
                folkloreMeta.equippedTitle = "Forest Walker"
                folkloreMeta.equippedBadge = "Barangay Shield"
                folkloreMeta.pendingChests = 2
                folkloreMeta.cosmeticFragments = 145
                folkloreMeta.visitedRealms += listOf(RealmTheme.EnchantedForest, RealmTheme.MistMountain, RealmTheme.MoonlitMangrove)
                folkloreMeta.evaluateGameAchievements(gameBestSeconds, gameBosses)
            }
            if(initial.route == Route.Stats && previewArg.equals("empty", ignoreCase = true)) {
                empty = true
                onboarding = false; theme = previewTheme; setupCompleted = false; name = "Athlete"; weight = ""
                savedWorkouts.clear(); savedActivities.clear(); sessions.clear(); bodyEntries.clear(); bodyLogs.clear()
                unlockedAchievements.clear(); achievementHistory.clear(); recentAchievementUnlocks.clear()
            } else if(initial.route == Route.Stats) {
                // Populate real isolated preview fixtures across workouts, walking/jogging GPS routes, and body logs for verification
                name = "Jayriec"; level = 8; coins = 1250; weight = "68.3"; height = "172"; setupCompleted = true; guidedView = false
                val now = epochMillis()
                val day = 86_400_000L
                savedWorkouts.clear(); savedActivities.clear(); sessions.clear()
                savedWorkouts += SavedWorkout("Push Day", 2700, "Strong top set", mapOf(
                    "Barbell bench press" to listOf(SetRow("60", "8", true), SetRow("65", "8", true)),
                    "Dumbbell shoulder press" to listOf(SetRow("16", "10", true), SetRow("16", "10", true)),
                    "Triceps pushdown" to listOf(SetRow("22.5", "12", true))
                ), "pv-w2", now - 1 * day, 1520.0, 25)
                savedWorkouts += SavedWorkout("Pull & Legs", 2400, "", mapOf(
                    "Barbell squat" to listOf(SetRow("80", "8", true), SetRow("90", "6", true)),
                    "Lat pulldown" to listOf(SetRow("45", "10", true), SetRow("45", "10", true)),
                    "Plank" to listOf(SetRow("0", "60", true))
                ), "pv-w1", now - 3 * day, 1840.0, 25)
                savedWorkouts += SavedWorkout("Baseline Push", 1800, "", mapOf(
                    "Barbell bench press" to listOf(SetRow("45", "10", true), SetRow("50", "8", true))
                ), "pv-w0", now - 6 * day, 850.0, 15)

                val jogPts = listOf(
                    ShareRoutePoint(14.5600, 121.0180, 12.0, 0L),
                    ShareRoutePoint(14.5635, 121.0220, 16.5, 145_000L),
                    ShareRoutePoint(14.5620, 121.0270, 22.0, 295_000L),
                    ShareRoutePoint(14.5665, 121.0310, 18.0, 460_000L),
                    ShareRoutePoint(14.5710, 121.0290, 25.5, 620_000L),
                    ShareRoutePoint(14.5745, 121.0340, 20.0, 790_000L)
                )
                val walkPts = TrailPresets.getValue("City Loop").segments.first().mapIndexed { i, p ->
                    p.copy(eleM = 10.0 + (i % 3) * 4.0, timeMs = i * 240_000L)
                }
                savedActivities += SavedActivity("pv-a1", "Jogging", 790, 2.84, "Canal tempo loop", now - 2 * day, 20, jogPts)
                savedActivities += SavedActivity("pv-a0", "Walking", 1440, 2.15, "Recovery city walk", now - 4 * day, 24, walkPts)

                bodyLogs.clear(); bodyEntries.clear()
                addBodyMeasurement(BodyMeasurementEntry("b1", now - 14 * day, 69.5, 172.0, 81.0, 99.0, 35.0, 56.0, 95.0, "69.5 kg · Baseline"), "69.5 kg · Baseline")
                addBodyMeasurement(BodyMeasurementEntry("b2", now - 7 * day, 68.9, 172.0, 80.2, 99.5, 35.4, 56.2, 95.0, "68.9 kg · Week 1"), "68.9 kg · Week 1")
                addBodyMeasurement(BodyMeasurementEntry("b3", now - 1 * day, 68.3, 172.0, 79.4, 100.0, 35.8, 56.6, 94.8, "68.3 kg · Today"), "68.3 kg · Today")
                photos.clear(); progressPhotos.clear()
                photos += listOf("Progress · Week 4 (Today)", "Progress · Week 1 (Baseline)")
                evaluateAchievements("preview-sync", now, silent = true, awardXp = true)
                level = 8; xp = 380; coins = 1250
            }
            if (initial.route == Route.Map) {
                name = "Jayriec"; setupCompleted = true; guidedView = false
                if (previewArg.contains("online", ignoreCase = true)) onlineMapTiles = true
                val jogPts = listOf(
                    ShareRoutePoint(14.5600, 121.0180, 12.0, 0L),
                    ShareRoutePoint(14.5635, 121.0220, 16.5, 145_000L),
                    ShareRoutePoint(14.5620, 121.0270, 22.0, 295_000L),
                    ShareRoutePoint(14.5665, 121.0310, 18.0, 460_000L),
                    ShareRoutePoint(14.5710, 121.0290, 25.5, 620_000L),
                    ShareRoutePoint(14.5745, 121.0340, 20.0, 790_000L)
                )
                shareRoute = ShareRoute(listOf(jogPts))
            }
            if (initial.route in listOf(Route.ActivityPrefs, Route.ActivityPrep) && previewArg.contains("online", ignoreCase = true)) {
                onlineMapTiles = true
            }
        }
        } }
    }
    val state = loadedState
    if (state == null) {
        var showMark by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(150L)
            showMark = true
        }
        Surface(Modifier.fillMaxSize(), color = Color(0xFF101010), contentColor = Color(0xFFF5F5F7)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (showMark) {
                    Tamaraw(Modifier.size(110.dp))
                }
            }
        }
        return
    }
    val clockRunning = (state.workoutActive && !state.sessionPaused) ||
        (state.activityActive && !state.activityPaused) ||
        (state.restStarted && !state.restPaused)
    LaunchedEffect(state, clockRunning) {
        state.refreshClocks()
        if (clockRunning) {
            while (true) {
                kotlinx.coroutines.delay(250)
                state.refreshClocks()
            }
        }
    }
    val photoStorage = rememberPhotoStorage()
    LaunchedEffect(state, photoStorage, initial) {
        if (initial == null && state.photos.isNotEmpty()) {
            val loaded = withContext(Dispatchers.Default) { photoStorage.loadPhotos(state.photos.toList()) }
            loaded.forEach { (label, bmp) ->
                if (label !in state.progressPhotos) state.progressPhotos[label] = bmp
            }
        }
    }
    LaunchedEffect(state,initial) {
        if(initial==null)snapshotFlow{state.savedText()}.collectLatest{value->
            // Debounce text edits and the session clock; storage writes run off UI.
            kotlinx.coroutines.delay(250)
            try {withContext(Dispatchers.Default){storage.write(value)};state.storageError=false}
            catch(cancelled:kotlinx.coroutines.CancellationException){throw cancelled}
            catch(error:Exception){state.storageError=true}
        }
    }
    val reminders=rememberReminderController()
    val workoutFeedback=rememberWorkoutFeedback()
    LaunchedEffect(state.restFinishedSignal){
        if(state.restFinishedSignal>0){
            workoutFeedback.restFinished(state.sound, state.haptics)
        }
    }
    var currentDayKey by remember(state.stepResetNonce) { mutableStateOf(localDay()) }
    LaunchedEffect(state) {
        while (true) {
            delay(30_000L)
            val nowDay = localDay()
            if (nowDay != currentDayKey) currentDayKey = nowDay
        }
    }
    val stepCounter=rememberStepCounterController(currentDayKey, state.stepResetNonce)
    val locationTracker=rememberLocationTracker(allowOnlineMapTiles=state.onlineMapTiles)
    val coachModelManager=rememberCoachModelManager()
    val deviceDataCleaner=rememberDeviceDataCleaner()
    val mapTileCache=rememberMapTileCacheController()
    val appPermissions=rememberAppPermissionController()
    LaunchedEffect(state.reminders.toList(),reminders.allowed,initial){if(initial==null)reminders.schedule(state.reminders.toList())}
    val workoutReminders by remember(state) { derivedStateOf { state.workoutReminders() } }
    LaunchedEffect(workoutReminders, reminders.allowed, initial) {
        if (initial == null) reminders.scheduleWorkouts(workoutReminders)
    }
    LaunchedEffect(state.activityActive, state.autoPause, locationTracker.active, locationTracker.autoPaused) {
        if (state.activityActive && state.autoPause && locationTracker.active) {
            state.pauseActivity(locationTracker.autoPaused)
        }
    }
    val systemDark=isSystemInDarkTheme()
    val dark=when(state.theme){"Dark"->true;"Light"->false;else->systemDark}
    SideEffect { onThemeChanged(dark) }
    val flexStyle=state.flexThemeStyle(dark)
    val scheme=if(dark) darkColorScheme(
        primary=flexStyle.accentFill,onPrimary=flexStyle.onAccentFill,
        background=flexStyle.background,surface=flexStyle.background,
        surfaceContainer=flexStyle.cardSurface,surfaceVariant=flexStyle.cardHigh,
        surfaceContainerLowest=Color(0xFF050506),surfaceContainerLow=flexStyle.cardLow,
        surfaceContainerHigh=flexStyle.cardHigh,surfaceContainerHighest=flexStyle.cardHighest,
        secondary=Color(0xFFD0D0D4),tertiary=Color(0xFFD0D0D4),
        onSurface=Color(0xFFF5F5F7),onSurfaceVariant=Color(0xFF9E9EA6),
        outline=flexStyle.border,outlineVariant=flexStyle.borderVariant,
        secondaryContainer=flexStyle.cardHigh,onSecondaryContainer=Color.White,
    ) else lightColorScheme(
        primary=flexStyle.accentFill,onPrimary=flexStyle.onAccentFill,
        background=flexStyle.background,surface=flexStyle.background,
        surfaceContainer=flexStyle.cardSurface,surfaceVariant=flexStyle.cardHigh,
        surfaceContainerLowest=Color.White,surfaceContainerLow=flexStyle.cardLow,
        surfaceContainerHigh=flexStyle.cardHigh,surfaceContainerHighest=flexStyle.cardHighest,
        secondary=Color(0xFF4A4A4F),tertiary=Color(0xFF4A4A4F),
        onSurface=Color(0xFF0E0E10),onSurfaceVariant=Color(0xFF56565C),
        outline=flexStyle.border,outlineVariant=flexStyle.borderVariant,
        secondaryContainer=flexStyle.cardHigh,onSecondaryContainer=Color(0xFF0E0E10),
    )
    val fonts=tamoType()
    var previousLevel by remember { mutableIntStateOf(state.level) }
    var celebrating by remember { mutableStateOf(false) }
    LaunchedEffect(state.level) {
        val advanced=state.level>previousLevel
        previousLevel=state.level
        celebrating=advanced
        if(advanced) {
            if (initial == null && state.milestoneAlerts && reminders.allowed) {
                reminders.notifyEvent("Level ${state.level} reached!", "Your companion grew stronger. +100 bonus coins earned.")
            }
            kotlinx.coroutines.delay(2800);celebrating=false
        }
    }
    val changeExerciseAthlete=remember(state) { {variant:ExerciseAthleteVariant->state.selectExerciseAthlete(variant)} }
    MaterialTheme(colorScheme=scheme,typography=tamoTypography(fonts)) { CompositionLocalProvider(LocalTamoType provides fonts,LocalTamoFlexTheme provides flexStyle,LocalReducedMotion provides state.reducedMotion,LocalReminders provides reminders,LocalStepCounter provides stepCounter,LocalLocationTracker provides locationTracker,LocalCoachModelManager provides coachModelManager,LocalGgufBridgeProvider provides ggufBridge,LocalPhotoStorage provides photoStorage,LocalDeviceDataCleaner provides deviceDataCleaner,LocalMapTileCache provides mapTileCache,LocalAppPermissions provides appPermissions,com.example.tamo.character.LocalCharacterCelebrating provides celebrating,LocalExerciseAthleteVariant provides state.exerciseAthlete,LocalExerciseAthleteChange provides changeExerciseAthlete) {
        Surface(Modifier.fillMaxSize(),color=scheme.background){TamoPrototype(state,dark,initial,reminderPlanId,onReminderOpened)}
    } }
}
