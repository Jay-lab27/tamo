package com.example.tamo.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.tamo.character.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Stable
class Navigator(initial: Screen? = null) {
    val stack = mutableStateListOf(Screen(Route.Home)).apply {
        if(initial == null) {clear();add(Screen(Route.Splash))}
        else if(initial.route != Route.Home) add(initial)
    }
    var message by mutableStateOf("")
    var dialog by mutableStateOf<Confirm?>(null)
    var supportDialog by mutableStateOf(false)
    var sheet by mutableStateOf("")
    var plateCalculatorWeight by mutableStateOf("")
    var backGuard by mutableStateOf<(() -> Boolean)?>(null)
    val current get() = stack.last()
    var prepExerciseOrder by mutableStateOf<List<String>?>(null)
    var pendingWorkoutExercise by mutableStateOf<String?>(null)
    val prepWarmups = mutableStateListOf<String>()
    val prepCooldowns = mutableStateListOf<String>()
    fun go(route: Route, arg: String = "") {
        val resolved = when (route) {
            Route.Experience -> Route.Goals
            Route.Tokens -> Route.ShopEarn
            Route.Devices -> Route.Health
            Route.Backup, Route.Restore -> Route.Data
            Route.Widgets -> Route.Appearance
            Route.ShopCollections -> Route.Shop
            Route.ShopWishlist -> Route.Shop
            Route.SharePreview, Route.Gallery -> Route.Share
            else -> route
        }
        val resolvedArg = when (route) {
            Route.ShopCollections -> "Collections"
            Route.ShopWishlist -> "Wishlist"
            else -> arg
        }
        if (resolved == Route.WorkoutPrep) {
            prepExerciseOrder = null
            prepWarmups.clear()
            prepCooldowns.clear()
        }
        val target = Screen(resolved, resolvedArg)
        if (stack.lastOrNull() == target && resolved !in setOf(Route.Workout, Route.Rest)) return
        stack.add(target)
    }
    fun back() {
        if (backGuard?.invoke() == true) return
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
    fun forceBack() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    fun popTo(route: Route) { while (stack.size > 1 && stack.last().route != route) stack.removeAt(stack.lastIndex) }
    fun root(route: Route) { stack.clear();stack.add(Screen(route)) }
    fun replaceStack(routes: List<Route>) { stack.clear(); routes.ifEmpty { listOf(Route.Home) }.forEach { stack.add(Screen(it)) } }
    fun notify(text: String) { message=text }
    fun confirm(title: String, detail: String, action: String = "Confirm", onConfirm: () -> Unit) { dialog=Confirm(title,detail,action,onConfirm) }
}
data class Confirm(val title: String, val detail: String, val action: String, val onConfirm: () -> Unit)

private val OnboardingRoutes = setOf(
    Route.Splash, Route.Welcome, Route.Intro, Route.Personal,
    Route.Goals, Route.Experience, Route.Equipment, Route.OnboardingPrefs, Route.Ready
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TamoPrototype(state: PrototypeState, dark: Boolean, initial: Screen? = null, reminderPlanId: String? = null, onReminderOpened: () -> Unit = {}) {
    val nav=remember { Navigator(initial) }
    val photoStorage = LocalPhotoStorage.current
    val appPermissions = LocalAppPermissions.current
    val hostScope = rememberCoroutineScope()
    var showPermissionsPrompt by remember { mutableStateOf(false) }
    LaunchedEffect(initial, nav.current.route, state.onboarding, state.permissionsPrompted, appPermissions.supported, appPermissions.missingCount) {
        if (initial == null &&
            nav.current.route == Route.Home &&
            !state.onboarding &&
            !state.permissionsPrompted &&
            appPermissions.supported &&
            appPermissions.missingCount > 0
        ) {
            delay(450L)
            showPermissionsPrompt = true
        }
    }
    LaunchedEffect(reminderPlanId) {
        if (reminderPlanId != null) {
            if (initial == null && !state.onboarding) {
                val destination = state.workoutReminderDestination(reminderPlanId)
                if (destination != null) {
                    nav.root(Route.Home)
                    nav.go(destination.route, destination.arg)
                } else nav.notify("This workout plan is no longer available.")
            }
            onReminderOpened()
        }
    }
    val current=nav.current
    val main=current.route in MainRoutes
    val showBottomTabs = main || current.route == Route.Stats
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val onboarding=current.route in OnboardingRoutes
    val snackbar=remember { SnackbarHostState() }
    val depthHistory = remember { mutableStateMapOf<Screen, Int>() }
    SideEffect { depthHistory[current] = nav.stack.size }
    LaunchedEffect(nav.message) {
        if(nav.message.isNotBlank()) { val msg=nav.message;nav.message="";snackbar.showSnackbar(msg) }
    }
    CharacterBackHandler(nav.stack.size>1 && current.route!=Route.Character) {
        if (state.rerunSetup && current.route == Route.Personal) {
            state.cancelRerunSetup()
            nav.popTo(Route.Settings)
        } else {
            nav.back()
        }
    }
    if(current.route==Route.Character) {
        LaunchedEffect(state.onboarding, state.rerunSetup) {
            if (state.onboarding && !state.rerunSetup) state.onboardingStep = Route.Character.name
        }
        CharacterEditor(dark,{state.theme=if(dark) "Light" else "Dark"},state.appearance,
            initialStep=if(current.arg=="wardrobe")2 else 0,
            level=state.level,
            onCancel=if(state.rerunSetup) { { state.cancelRerunSetup(); nav.popTo(Route.Settings) } } else null,
            onFinished={ state.appearance=state.sanitizeOwnedLook(it);if(!state.exerciseAthleteCustom && state.gender.equals("Prefer not to say", ignoreCase = true)) state.exerciseAthlete=defaultExerciseAthleteFor(state.gender,state.appearance.type);if(state.onboarding||state.rerunSetup)nav.go(Route.OnboardingPrefs) else {nav.back();nav.notify("Character saved")} },
            onExit={nav.back()},
            stepLabel=if(state.onboarding || state.rerunSetup)"04 / 06" else null,
            onSkip=if(state.onboarding && !state.rerunSetup) { { nav.go(Route.OnboardingPrefs) } } else null)
    } else Box(Modifier.fillMaxSize()) {
        Scaffold(
        containerColor=MaterialTheme.colorScheme.background,
        contentWindowInsets=WindowInsets(0,0,0,0),
        snackbarHost={
            SnackbarHost(snackbar, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { data ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(flexAccentFill()))
                    Text(
                        data.visuals.message,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        topBar={if(!onboarding && current.route!=Route.ActivityLive && current.route!=Route.Map && current.route!=Route.Game && current.route!=Route.Share && current.route!=Route.Camera) AppBar(state,nav,main)},
        bottomBar={if(showBottomTabs && !(current.route == Route.Coach && imeOpen)) BottomTabs(nav) else if(current.route==Route.Workout && !imeOpen) Column(Modifier.background(MaterialTheme.colorScheme.background).navigationBarsPadding()){
            HorizontalDivider()
            if (state.restStarted) {
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal=16.dp),
                    horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    TextButton(onClick={nav.go(Route.Rest)},modifier=Modifier.weight(1f).heightIn(min=48.dp)) {
                        Text(
                            if (state.restRemaining == 0) "Rest complete · tap to open"
                            else "${if(state.restPaused) "Rest paused" else "Rest"} · ${clock(state.restRemaining)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (state.restRemaining == 0) Signal else MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.restRemaining > 0) {
                            TextButton(onClick={state.adjustRest(-15)},modifier=Modifier.heightIn(min=48.dp)){Text("−15s")}
                            TextButton(onClick={state.adjustRest(15)},modifier=Modifier.heightIn(min=48.dp)){Text("+15s")}
                        } else {
                            TextButton(onClick={state.startRest()},modifier=Modifier.heightIn(min=48.dp)){Text("Restart")}
                        }
                        TextButton(onClick={state.stopRest()},modifier=Modifier.heightIn(min=48.dp)){Text(if (state.restRemaining == 0) "Dismiss" else "Skip")}
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),
                verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick={state.pauseWorkout(!state.sessionPaused)},modifier=Modifier.heightIn(min=48.dp)){Text(if(state.sessionPaused)"Resume" else "Pause")}
                Primary(
                    text = if (state.completedSets > 0) "Finish (${state.completedSets})" else "Log 1 set to finish",
                    Modifier.weight(1f),
                    signal = state.completedSets > 0,
                    enabled = state.completedSets > 0
                ) {
                    state.pauseWorkout(true)
                    nav.go(Route.WorkoutDone)
                }
            }
        }},
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (state.storageError) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Local saving failed. Your current session remains open; check available device storage.",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            AnimatedContent(current, transitionSpec = {
                val dur = TamoMotion.duration(TamoMotion.MediumMs, state.reducedMotion)
                val modalRoutes = setOf(Route.Workout, Route.ActivityLive, Route.Map, Route.Game, Route.Share, Route.Camera, Route.WorkoutDone, Route.Rest)
                when {
                    dur == 0 -> fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    initialState.route == Route.Splash -> fadeIn(tween(260, easing = TamoMotion.Easing)) togetherWith fadeOut(tween(180))
                    targetState.route in MainRoutes && initialState.route in MainRoutes ->
                        (fadeIn(tween(160, easing = TamoMotion.Easing)) + scaleIn(tween(160, easing = TamoMotion.Easing), initialScale = 0.985f)) togetherWith
                            fadeOut(tween(110))
                    targetState.route in modalRoutes ->
                        (fadeIn(tween(dur, easing = TamoMotion.Easing)) + slideInVertically(tween(dur, easing = TamoMotion.Easing)) { it / 14 }) togetherWith
                            fadeOut(tween(120))
                    else -> {
                        val goingBack = (depthHistory[targetState] ?: 1) < (depthHistory[initialState] ?: 1)
                        val offsetSign = if (goingBack) -1 else 1
                        (fadeIn(tween(dur, easing = TamoMotion.Easing)) + slideInHorizontally(tween(dur, easing = TamoMotion.Easing)) { offsetSign * it / 12 }) togetherWith
                            (fadeOut(tween(120)) + slideOutHorizontally(tween(120, easing = TamoMotion.Easing)) { -offsetSign * it / 16 })
                    }
                }
            }, modifier=Modifier.weight(1f).fillMaxWidth()) { screen ->
            val screenMain = screen.route in MainRoutes
            if(screen.route in OnboardingRoutes) OnboardingFlow(screen,state,nav)
            else if(screen.route==Route.Coach) CoachPage(state,nav)
            else if(screen.route in setOf(Route.Wardrobe, Route.Shop, Route.ShopCollections, Route.ShopWishlist)) ShopPage(screen,state,nav)
            else if(screen.route==Route.Share) SharingPage(screen,state,nav)
            else if(screen.route==Route.Camera) ProgressCamera(onBack = { nav.back() }, onSave = { photo ->
                if (screen.arg.startsWith("workout:")) {
                    val workoutTargetId = screen.arg.removePrefix("workout:")
                    val base = "Workout · ${trainingTimestamp()}"
                    var label = base
                    var suffix = 2
                    while (label in state.progressPhotos || label in state.photos) { label = "$base ($suffix)"; suffix++ }
                    state.progressPhotos[label] = photo
                    if (workoutTargetId == "pending") {
                        state.pendingWorkoutPhotoLabels.add(label)
                    } else {
                        state.attachWorkoutPhotoLabel(workoutTargetId, label)
                    }
                    hostScope.launch(Dispatchers.Default) { photoStorage.savePhoto(label, photo) }
                    nav.back()
                    nav.notify("Workout photo attached")
                } else {
                    val base = "Progress · ${trainingTimestamp()}"
                    var label = base
                    var suffix = 2
                    while (label in state.photos) { label = "$base ($suffix)"; suffix++ }
                    state.photos.add(0, label)
                    state.progressPhotos[label] = photo
                    hostScope.launch(Dispatchers.Default) { photoStorage.savePhoto(label, photo) }
                    nav.back()
                    nav.notify("Progress photo added")
                }
            })
            else if(screen.route==Route.ActivityLive) LiveGpsTrackingScreen(state,nav)
            else if(screen.route==Route.Map) FullScreenRouteMapScreen(state,nav, historyOnly = screen.arg.startsWith("history"))
            else if(screen.route==Route.Game) com.example.tamo.game.FolkloreGameScreen(state,nav,screen.arg)
            else if(screen.route==Route.WorkoutPrep) WorkoutPreparation(screen,state,nav)
            else {
              val scroll = rememberScrollState()
              Column(Modifier.fillMaxSize().let{if(!screenMain&&screen.route!=Route.Workout)it.navigationBarsPadding() else it}
                  .imePadding().verticalScroll(scroll).padding(horizontal=16.dp,vertical=14.dp),
                  verticalArrangement=Arrangement.spacedBy(if(screen.route==Route.Workout) 12.dp else 14.dp)) {
                when(screen.route) {
                    Route.Home,Route.Train,Route.Move,Route.Stats,Route.You -> MainPage(screen.route,state,nav,screen.arg)
                    Route.Progressions,Route.Templates,Route.Routine,Route.RoutineEdit,Route.Library,Route.Exercise,Route.CustomExercise,Route.Workout,Route.WorkoutDone,Route.Rest -> TrainingPage(screen,state,nav,scroll)
                    Route.ActivityPrep,Route.ActivityLive,Route.ActivityDone,Route.ManualActivity,Route.Map -> MovementPage(screen,state,nav)
                    Route.Strength,Route.Muscles,Route.MuscleDetail,Route.Endurance,Route.Body,Route.Measurement,Route.Photos,Route.Compare,Route.History,Route.HistoryDetail -> AnalyticsPage(screen,state,nav)
                    Route.Planner,Route.PlanDay,Route.PlanEdit,Route.FitnessGoals,Route.GoalEdit,Route.Reminders,Route.ReminderEdit -> PlanningPage(screen,state,nav)
                    Route.ExerciseProgress,Route.SessionEdit -> ProgressEditingPage(screen,state,nav)
                    Route.Wardrobe,Route.Shop,Route.ShopItem,Route.Tokens,Route.ShopCollections,Route.ShopWishlist,Route.ShopEarn,Route.ShopUnlock -> ShopPage(screen,state,nav)
                    Route.Profile,Route.Achievements,Route.Achievement,Route.Level,Route.Rank,Route.RankCalculator -> PersonalPage(screen,state,nav)
                    Route.Steps -> StepMonitorPage(state,nav)
                    Route.Share,Route.SharePreview,Route.Camera,Route.Gallery -> SharingPage(screen,state,nav)
                    else -> SettingsPage(screen,state,nav)
                }
              }
            }
            }
        }
    }
    val activeToast = state.recentAchievementUnlocks.firstOrNull()
    LaunchedEffect(activeToast?.achievementId, activeToast?.unlockedAtMs) {
        if (activeToast != null) {
            if (state.sound) runCatching { playWorkoutBeep() }
            delay(3400L)
            state.recentAchievementUnlocks.remove(activeToast)
        }
    }
    AnimatedVisibility(
        visible = activeToast != null && current.route !in OnboardingRoutes,
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 62.dp, start = 16.dp, end = 16.dp),
        enter = slideInVertically(tween(TamoMotion.duration(260, state.reducedMotion), easing = TamoMotion.Easing)) { -it } +
            fadeIn(tween(TamoMotion.duration(220, state.reducedMotion))),
        exit = slideOutVertically(tween(TamoMotion.duration(180, state.reducedMotion))) { -it } +
            fadeOut(tween(TamoMotion.duration(160, state.reducedMotion)))
    ) {
        activeToast?.let { toast ->
            val def = findAchievement(toast.achievementId)
            val rarity = toast.rarity
            val isSpecial = def?.isHidden == true || rarity in setOf(AchievementRarity.Rare, AchievementRarity.Epic, AchievementRarity.Legendary)
            Row(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clip(IndustrialShape)
                    .background(Color(0xFF141417))
                    .border(1.5.dp, rarity.accentColor.copy(alpha = 0.78f), IndustrialShape)
                    .clickable {
                        state.recentAchievementUnlocks.remove(toast)
                        nav.go(Route.Achievement, toast.achievementId)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(rarity.accentColor.copy(alpha = 0.14f))
                        .border(1.dp, rarity.accentColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSpecial && !state.reducedMotion) {
                        val pulse by rememberInfiniteTransition(label = "ach_toast_burst").animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Restart),
                            label = "ach_particle"
                        )
                        Canvas(Modifier.fillMaxSize()) {
                            val r = size.minDimension * (0.28f + 0.2f * pulse)
                            val a = (1f - pulse).coerceIn(0f, 0.85f)
                            for (k in 0 until 6) {
                                val ang = (k * 60.0) * kotlin.math.PI / 180.0
                                drawCircle(
                                    color = rarity.accentColor.copy(alpha = a),
                                    radius = 1.6.dp.toPx(),
                                    center = androidx.compose.ui.geometry.Offset(
                                        (center.x + r * kotlin.math.cos(ang)).toFloat(),
                                        (center.y + r * kotlin.math.sin(ang)).toFloat()
                                    )
                                )
                            }
                        }
                    }
                    Glyph(def?.icon ?: "award", Modifier.size(20.dp), rarity.accentColor)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (def?.isHidden == true) "SECRET DISCOVERED · ${rarity.label.uppercase()}" else "ACHIEVEMENT UNLOCKED · ${rarity.label.uppercase()}",
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.1.sp,
                        color = rarity.accentColor
                    )
                    Text(
                        toast.title,
                        fontFamily = LocalTamoType.current.heading,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF5F5F7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "+${toast.xpAwarded} XP",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = rarity.accentColor
                )
            }
        }
    }
    }
    if (showPermissionsPrompt) {
        AppPermissionsPromptSheet(
            permissions = appPermissions,
            onDismiss = {
                state.permissionsPrompted = true
                showPermissionsPrompt = false
            }
        )
    }
    if (nav.supportDialog) {
        TamoFeedbackWebsiteDialog(
            darkSurface = dark,
            appArea = TamoSupportConfig.APP_NAME,
            onOpenFeedbackForm = { nav.go(Route.Feedback) },
            onOpenAbout = { nav.go(Route.About) },
            onNotify = { nav.notify(it) },
            onDismiss = { nav.supportDialog = false }
        )
    }
    nav.dialog?.let { d ->
        AlertDialog(
            onDismissRequest={nav.dialog=null},
            shape=IndustrialShape,
            containerColor=MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
            title={
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Kicker("CONFIRM ACTION", red = true)
                    Text(d.title,fontFamily=LocalTamoType.current.heading,fontWeight=FontWeight.Bold,fontSize=19.sp)
                }
            },
            text={Text(d.detail,Modifier.heightIn(max=220.dp).verticalScroll(rememberScrollState()),fontSize=14.sp,lineHeight=20.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)},
            confirmButton={TextButton(onClick={nav.dialog=null;d.onConfirm()}, modifier=Modifier.heightIn(min=48.dp)){Text(d.action,fontWeight=FontWeight.SemiBold,color=signalInk())}},
            dismissButton={TextButton(onClick={nav.dialog=null}, modifier=Modifier.heightIn(min=48.dp)){Text("Cancel",color=MaterialTheme.colorScheme.onSurfaceVariant)}}
        )
    }
    if(nav.sheet.isNotBlank()) ModalBottomSheet(
        onDismissRequest={nav.sheet=""},
        containerColor=MaterialTheme.colorScheme.surfaceContainer,
        shape=RoundedCornerShape(topStart=24.dp,topEnd=24.dp),
        dragHandle={
            Box(Modifier.padding(top=10.dp,bottom=4.dp).width(36.dp).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
        }
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=16.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Heading(nav.sheet)
            when(nav.sheet) {
                "Notifications" -> if(state.notices.isEmpty()) Empty("All caught up","Your next update will appear here.") else {
                    GroupedPanel {
                        state.notices.forEachIndexed { idx, notice ->
                            Text(notice, fontSize = 13.5.sp, lineHeight = 19.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp))
                            if (idx < state.notices.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        }
                    }
                    Secondary("Mark all as read") {state.notices.clear();nav.sheet=""}
                }
                "Workout options" -> {
                    Secondary(if (state.guidedView) "Switch to full list view" else "Switch to guided view") {
                        state.guidedView = !state.guidedView
                        nav.sheet = ""
                        nav.notify(if (state.guidedView) "Guided view enabled" else "Full list view enabled")
                    }
                    Secondary("Add exercise") { nav.sheet = ""; nav.go(Route.Library, "workout") }
                    Secondary("Weight unit · ${normalizeWeightUnit(state.weightUnit).uppercase()}") {
                        state.weightUnit = if (normalizeWeightUnit(state.weightUnit) == "lb") "kg" else "lb"
                        nav.notify("Workout weights set to ${state.weightUnit.uppercase()}")
                    }
                    Secondary("Open rest timer") {nav.sheet="";nav.go(Route.Rest)}
                    Secondary("Plate calculator") {nav.plateCalculatorWeight="";nav.sheet="Plate calculator"}
                    Secondary("Discard workout") {nav.sheet="";nav.confirm("Discard this workout?","Your unfinished sets and workout notes will be removed.","Discard"){state.discardWorkout();nav.root(Route.Train)}}
                }
                "Plate calculator" -> {
                    var calcUnit by remember(state.weightUnit) { mutableStateOf(normalizeWeightUnit(state.weightUnit)) }
                    val initialTarget = remember(nav.plateCalculatorWeight) {
                        val kgVal = nav.plateCalculatorWeight.toDoubleOrNull()
                        if (kgVal != null && kgVal > 0.0) number(convertKgToDisplayValue(kgVal, calcUnit))
                        else if (calcUnit == "lb") "135" else "60"
                    }
                    var targetInput by remember(nav.plateCalculatorWeight) { mutableStateOf(initialTarget) }
                    var barWeight by remember(calcUnit) { mutableDoubleStateOf(if (calcUnit == "lb") 45.0 else 20.0) }
                    val bars = if (calcUnit == "lb") listOf(45.0 to "45 lb bar", 35.0 to "35 lb bar", 25.0 to "25 lb EZ") else listOf(20.0 to "20 kg bar", 15.0 to "15 kg bar", 10.0 to "10 kg EZ")
                    val maxTotal = if (calcUnit == "lb") 900.0 else 400.0
                    val parsed = targetInput.toDoubleOrNull()
                    val target = (parsed ?: barWeight).coerceIn(barWeight, maxTotal)
                    val perSide = ((target - barWeight) / 2.0).coerceAtLeast(0.0)
                    val availablePlates = if (calcUnit == "lb") listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5) else listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
                    var rem = perSide + 1e-6
                    val breakdown = buildList {
                        availablePlates.forEach { p ->
                            val count = (rem / p).toInt()
                            if (count > 0) {
                                add("$count × ${number(p)} $calcUnit")
                                rem -= count * p
                            }
                        }
                    }
                    val achievedPerSide = (perSide - (rem - 1e-6).coerceAtLeast(0.0)).coerceAtLeast(0.0)
                    val achievedTotal = barWeight + achievedPerSide * 2.0
                    val remainderTotal = target - achievedTotal
                    Chips(listOf("kg", "lb"), calcUnit) { chosen ->
                        val nextUnit = normalizeWeightUnit(chosen)
                        if (nextUnit != calcUnit) {
                            val currentVal = targetInput.toDoubleOrNull()
                            if (currentVal != null && currentVal > 0.0) {
                                val converted = if (nextUnit == "lb") currentVal * 2.2046226218 else currentVal / 2.2046226218
                                targetInput = number(converted)
                            }
                            calcUnit = nextUnit
                        }
                    }
                    Field("Target weight ($calcUnit)", targetInput, keyboardType = KeyboardType.Decimal) { raw ->
                        targetInput = raw.filter { c -> c.isDigit() || c == '.' }
                    }
                    val step = if (calcUnit == "lb") 5.0 else 2.5
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(-step * 2, -step, step, step * 2).forEach { delta ->
                            ChipPill("${if (delta > 0) "+" else ""}${number(delta)}", false) {
                                val next = ((parsed ?: barWeight) + delta).coerceIn(barWeight, maxTotal)
                                targetInput = number(next)
                            }
                        }
                    }
                    Chips(bars.map { it.second }, bars.firstOrNull { it.first == barWeight }?.second ?: "") { label ->
                        bars.firstOrNull { it.second == label }?.let { barWeight = it.first }
                    }
                    Stat(number(achievedTotal), "ACHIEVABLE WEIGHT", calcUnit)
                    if (remainderTotal > 0.05) {
                        Text("Closest plate match is ${number(achievedTotal)} $calcUnit (${number(remainderTotal)} $calcUnit shy of ${number(target)} $calcUnit).", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                    Text(
                        if (achievedPerSide <= 0.0) "${number(barWeight)} $calcUnit empty bar"
                        else "Each side (${number(achievedPerSide)} $calcUnit): ${breakdown.joinToString(" + ")}",
                        fontSize = 14.sp
                    )
                    Primary("Done") { nav.sheet = "" }
                }
                else -> {Primary("Got it"){nav.sheet=""}}
            }
        }
    }
}
@Composable
private fun AppBar(s: PrototypeState,n: Navigator,main: Boolean) {
    val activeWorkout = s.workoutActive && !s.workoutSaved && n.current.route !in setOf(Route.Workout, Route.Rest, Route.WorkoutDone)
    val activeMove = s.activityActive && !s.activitySaved && n.current.route != Route.ActivityLive
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start=if(main) 16.dp else 4.dp, end=if(main) 8.dp else 16.dp).heightIn(min=56.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(main) 2.dp else 6.dp)) {
            if(!main) IconAction("back","Go back"){n.back()} else Tamaraw(Modifier.size(28.dp))
            Box(Modifier.weight(1f).padding(start=4.dp)) {
                if(main) DotLabel("TAMO.", size = 16.sp) else Text(sectionName(n.current.route), maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = LocalTamoType.current.mono, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.4.sp)
            }
            if (activeWorkout || activeMove) {
                val target = if (activeWorkout) Route.Workout else Route.ActivityLive
                val timerText = if (activeWorkout) clock(s.sessionSeconds) else clock(s.activitySeconds)
                val accent = flexAccentFill()
                Row(
                    Modifier
                        .heightIn(min = 36.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.5f), CircleShape)
                        .clickable { n.go(target) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                    Text(
                        timerText,
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = signalInk()
                    )
                }
            }
            if(main) {
                if (!activeWorkout && !activeMove) {
                    Row(
                        Modifier
                            .heightIn(min = 32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .clickable { n.go(Route.Stats) }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(flexAccentFill()))
                        Text("FLEX", fontFamily = LocalTamoType.current.mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                IconAction("feedback","Feedback and website"){n.supportDialog=true}
                Box {
                    IconAction("bell","Notifications"){n.sheet="Notifications"}
                    if (s.notices.isNotEmpty()) {
                        Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp).size(7.dp).clip(CircleShape).background(flexAccentFill()))
                    }
                }
                IconAction("settings","Settings"){n.go(Route.Settings)}
            } else if(n.current.route==Route.Workout) IconAction("settings","Workout options"){n.sheet="Workout options"}
        }
        HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=0.55f))
    }
}
fun sectionName(r: Route): String = when(r) {
    Route.ActivityLive->"ACTIVITY TIMER";Route.Workout->"WORKOUT";Route.Settings->"SETTINGS";Route.Coach->"PERSONAL COACH";Route.Steps->"STEPS"
    Route.Health->"PERMISSIONS & SENSORS"
    Route.Share,Route.SharePreview->"TAMO / FLEX";Route.Stats->"TAMO · FLEX";Route.Rank->"FITNESS RANK";Route.Wardrobe,Route.Shop,Route.ShopCollections,Route.ShopWishlist,Route.ShopItem->"WARDROBE & SHOP"
    else->r.name.replace(Regex("([a-z])([A-Z])"),"$1 $2").uppercase()
}
@Composable
private fun BottomTabs(nav: Navigator) {
    val systemNavigation = rememberSystemNavigationMode()
    val buttonNavigation = systemNavigation == SystemNavigationMode.Buttons
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val dur = TamoMotion.duration(TamoMotion.FastMs, reduced)
    val flexStyle = LocalTamoFlexTheme.current
    val dockShape = if (buttonNavigation) RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        else RoundedCornerShape((flexStyle.cardRadius + 6.dp).coerceAtLeast(16.dp))
    val tabShape = RoundedCornerShape(flexStyle.cardRadius.coerceAtLeast(12.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .background(if (buttonNavigation) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent)
            .navigationBarsPadding()
            .padding(horizontal = if (buttonNavigation) 0.dp else 12.dp, vertical = if (buttonNavigation) 0.dp else 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f), dockShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainRoutes.forEach { route ->
                val selected=nav.current.route==route || (nav.current.route==Route.Stats && route==Route.You)
                val pillBg by animateColorAsState(if(selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent, tween(dur), label = "tab_bg")
                val indicatorColor by animateColorAsState(if(selected) flexStyle.accentFill else Color.Transparent, tween(dur), label = "tab_dot")
                val iconScale by animateFloatAsState(if (selected && !reduced) 1.08f else 1f, tween(dur, easing = TamoMotion.Easing), label = "tab_scale")
                val interaction = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .tamoPressScale(interaction, pressedScale = 0.96f)
                        .clip(tabShape)
                        .background(pillBg)
                        .selectable(
                            selected = selected,
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                            role = Role.Tab,
                            onClick = {
                                if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                nav.root(route)
                            }
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.width(14.dp).height(2.5.dp).clip(CircleShape).background(indicatorColor))
                    Glyph(
                        route.name.lowercase(),
                        Modifier.size(20.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                        if(selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        route.name.uppercase(),
                        fontFamily=LocalTamoType.current.mono,
                        fontSize=9.5.sp,
                        letterSpacing=0.3.sp,
                        maxLines=1,
                        softWrap=false,
                        overflow=TextOverflow.Ellipsis,
                        fontWeight=if(selected) FontWeight.Bold else FontWeight.Medium,
                        color=if(selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
@Composable
fun SelectOption(title: String, selected: Boolean, detail: String = "", multi: Boolean = false, onClick: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val dur = TamoMotion.duration(TamoMotion.FastMs, reduced)
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(if(selected)MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow, tween(dur), label = "opt_bg")
    val border by animateColorAsState(if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, tween(dur), label = "opt_border")
    Row(Modifier.fillMaxWidth().tamoPressScale(interaction).clip(TileShape)
        .background(bg)
        .border(if(selected)1.5.dp else 1.dp, border, TileShape)
        .selectable(selected=selected,interactionSource=interaction,indication=LocalIndication.current,role=if(multi)Role.Checkbox else Role.RadioButton,onClick=onClick)
        .padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(title,fontWeight=FontWeight.SemiBold);if(detail.isNotBlank())Text(detail,fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
        NothingCheckIndicator(selected = selected, multi = multi)
    }
}
