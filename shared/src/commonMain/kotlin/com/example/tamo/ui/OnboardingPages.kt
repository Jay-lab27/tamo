package com.example.tamo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.character.CharacterMeshCache
import com.example.tamo.character.CharacterMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProfileValidation(
    val ageError: String = "",
    val heightError: String = "",
    val weightError: String = "",
    val targetWeightError: String = ""
) {
    val isValid: Boolean
        get() = ageError.isBlank() && heightError.isBlank() && weightError.isBlank() && targetWeightError.isBlank()
}

fun validateProfileInputs(
    units: String,
    age: String,
    height: String,
    weight: String,
    targetWeight: String,
    requireAll: Boolean = false
): ProfileValidation {
    val metric = units == "Metric"
    val ageErr = if (age.isBlank()) {
        if (requireAll) "Enter your age." else ""
    } else {
        val v = age.toIntOrNull()
        if (v == null || v !in 13..120) "Enter an age between 13 and 120." else ""
    }
    val heightErr = if (height.isBlank()) {
        if (requireAll) "Enter your height." else ""
    } else {
        val v = height.toDoubleOrNull()
        val range = if (metric) 50.0..260.0 else 20.0..105.0
        if (v == null || v !in range) {
            if (metric) "Enter height between 50 and 260 cm." else "Enter height between 20 and 105 in."
        } else ""
    }
    val weightRange = if (metric) 20.0..350.0 else 44.0..770.0
    val weightErr = if (weight.isBlank()) {
        if (requireAll) "Enter your weight." else ""
    } else {
        val v = weight.toDoubleOrNull()
        if (v == null || v !in weightRange) {
            if (metric) "Enter weight between 20 and 350 kg." else "Enter weight between 44 and 770 lb."
        } else ""
    }
    val targetErr = if (targetWeight.isBlank()) {
        ""
    } else {
        val v = targetWeight.toDoubleOrNull()
        if (v == null || v !in weightRange) {
            if (metric) "Enter target weight between 20 and 350 kg." else "Enter target weight between 44 and 770 lb."
        } else ""
    }
    return ProfileValidation(ageErr, heightErr, weightErr, targetErr)
}

internal fun PrototypeState.canContinueOnboardingStep(
    step: Route,
    validation: ProfileValidation,
    durationValid: Boolean,
    requiredPermissionsAllowed: Boolean = true
): Boolean = when (step) {
    Route.Personal -> name.trim().isNotBlank() &&
        age.isNotBlank() &&
        height.isNotBlank() &&
        weight.isNotBlank() &&
        (gender.equals("Male", ignoreCase = true) || gender.equals("Female", ignoreCase = true)) &&
        validation.isValid
    Route.Goals -> goals.isNotEmpty() && experience.isNotBlank() && activityLevel.isNotBlank()
    Route.Equipment -> {
        val maxRest = (7 - weeklyTargets.workouts.coerceIn(1, 6)).coerceAtLeast(1)
        workoutTypes.isNotEmpty() && restDays.size in 1..maxRest && durationValid
    }
    Route.OnboardingPrefs -> requiredPermissionsAllowed
    else -> true
}

internal val OnboardingFlowSteps = listOf(
    Route.Personal,
    Route.Goals,
    Route.Equipment,
    Route.Character,
    Route.OnboardingPrefs,
    Route.Ready
)

internal data class SplashAnimationConfig(
    val markDurationMs: Int,
    val wordDelayMs: Long,
    val wordDurationMs: Int,
    val tagDelayMs: Long,
    val tagDurationMs: Int,
    val holdAfterCompleteMs: Long
) {
    val animationFinishMs: Long
        get() = maxOf(
            markDurationMs.toLong(),
            wordDelayMs + wordDurationMs,
            tagDelayMs + tagDurationMs
        )
    val totalDurationMs: Long
        get() = animationFinishMs + holdAfterCompleteMs
}

internal fun splashAnimationConfig(reducedMotion: Boolean, onboardingOrRerun: Boolean): SplashAnimationConfig =
    if (reducedMotion) SplashAnimationConfig(0, 0L, 0, 0L, 0, 120L)
    else SplashAnimationConfig(
        markDurationMs = 280,
        wordDelayMs = 80L,
        wordDurationMs = 440,
        tagDelayMs = 300L,
        tagDurationMs = 220,
        holdAfterCompleteMs = if (onboardingOrRerun) 260L else 180L
    )

@Composable
internal fun TamoSplashScreen(s: PrototypeState, n: Navigator) {
    val cfg = remember(s.reducedMotion, s.onboarding, s.rerunSetup) {
        splashAnimationConfig(s.reducedMotion, s.onboarding || s.rerunSetup)
    }
    val tamarawProgress = remember { Animatable(if (s.reducedMotion) 1f else 0f) }
    val wordProgress = remember { Animatable(if (s.reducedMotion) 1f else 0f) }
    val tagProgress = remember { Animatable(if (s.reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (s.showCharacter || s.onboarding) {
            launch(Dispatchers.Default) {
                runCatching { CharacterMeshCache.get(s.appearance) }
            }
        }
        if (s.reducedMotion) {
            tamarawProgress.snapTo(1f)
            wordProgress.snapTo(1f)
            tagProgress.snapTo(1f)
        } else {
            coroutineScope {
                launch {
                    tamarawProgress.animateTo(
                        1f,
                        tween(durationMillis = cfg.markDurationMs, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    delay(cfg.wordDelayMs)
                    wordProgress.animateTo(
                        1f,
                        tween(durationMillis = cfg.wordDurationMs, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    delay(cfg.tagDelayMs)
                    tagProgress.animateTo(
                        1f,
                        tween(durationMillis = cfg.tagDurationMs, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
        delay(cfg.holdAfterCompleteMs)
        n.replaceStack(s.splashDestinationStack())
    }

    val markScale = 0.92f + (0.08f * tamarawProgress.value)
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(32.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(30.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Tamaraw(
                Modifier
                    .size(110.dp)
                    .graphicsLayer {
                        alpha = tamarawProgress.value
                        scaleX = markScale
                        scaleY = markScale
                    }
            )
            DotWord(
                "TAMO.",
                Modifier
                    .width(260.dp)
                    .height(65.dp)
                    .graphicsLayer { alpha = if (wordProgress.value > 0f) 1f else 0f },
                reveal = wordProgress.value
            )
            Text(
                "Train. Grow. Repeat.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer {
                    alpha = tagProgress.value
                    translationY = (1f - tagProgress.value) * 8f
                }
            )
        }
        Box(modifier = Modifier.graphicsLayer { alpha = tagProgress.value }) {
            Kicker("BY JWYETDEV")
        }
    }
}

@Composable
internal fun OnboardingFlow(screen: Screen, s: PrototypeState, n: Navigator) {
    if (screen.route == Route.Splash) {
        TamoSplashScreen(s, n)
        return
    }
    if (screen.route == Route.Intro) {
        QuickSetup(s, n)
        return
    }
    if (screen.route == Route.Welcome) {
        WelcomeOnboarding(
            onFullSetup = { n.go(Route.Personal) },
            onOpenLegal = { title -> n.go(Route.Legal, title) }
        )
        return
    }
    val activeRoute = if (screen.route == Route.Experience) Route.Goals else screen.route

    LaunchedEffect(activeRoute, s.onboarding, s.rerunSetup) {
        if (s.onboarding && !s.rerunSetup && activeRoute in OnboardingFlowSteps) {
            s.onboardingStep = activeRoute.name
        }
    }

    val step = OnboardingFlowSteps.indexOf(activeRoute).let { if (it >= 0) it + 1 else 0 }
    val validation = remember(s.units, s.age, s.height, s.weight, s.targetWeight) {
        validateProfileInputs(s.units, s.age, s.height, s.weight, s.targetWeight, requireAll = true)
    }
    val appPermissions = LocalAppPermissions.current
    val requiredPermissionsAllowed = !appPermissions.supported || appPermissions.allGranted
    var customMinutesValid by remember(activeRoute) { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            when {
                s.rerunSetup && activeRoute == Route.Personal -> TextButton(onClick = {
                    s.cancelRerunSetup()
                    n.popTo(Route.Settings)
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
                else -> TextButton(onClick = { n.back() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back") }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (s.rerunSetup && activeRoute != Route.Personal) {
                    TextButton(onClick = {
                        s.cancelRerunSetup()
                        n.popTo(Route.Settings)
                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
                }
                if (step > 0) Kicker("0$step / 06") else Kicker("BY JWYETDEV")
            }
        }
        if (step > 0) Progress(step / 6f)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (activeRoute) {
                Route.Personal -> PersonalOnboarding(s, validation)
                Route.Goals -> GoalsOnboarding(s, n)
                Route.Equipment -> EquipmentOnboarding(s, n) { customMinutesValid = it }
                Route.OnboardingPrefs -> PrefsOnboarding(s)
                Route.Ready -> ReadyOnboarding(s)
                else -> Unit
            }
        }

        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val canContinue = s.canContinueOnboardingStep(
                activeRoute,
                validation,
                customMinutesValid,
                requiredPermissionsAllowed
            )
            if (!canContinue) {
                val hint = when (activeRoute) {
                    Route.Personal -> "Complete your name, age, height, weight, and gender to continue."
                    Route.Goals -> "Select at least one fitness goal to continue."
                    Route.Equipment -> {
                        val maxRest = (7 - s.weeklyTargets.workouts.coerceIn(1, 6)).coerceAtLeast(1)
                        when {
                            s.workoutTypes.isEmpty() -> "Select at least 1 workout type to continue."
                            s.restDays.isEmpty() -> "Select at least 1 rest day to continue."
                            s.restDays.size > maxRest -> "Pick at most $maxRest rest day${if (maxRest == 1) "" else "s"} for a ${s.weeklyTargets.workouts}-day schedule."
                            else -> "Enter a valid workout duration between 5 and 180 minutes."
                        }
                    }
                    Route.OnboardingPrefs -> if (!requiredPermissionsAllowed) {
                        "Allow all device permissions above to continue setup."
                    } else ""
                    else -> ""
                }
                if (hint.isNotBlank()) {
                    Text(hint, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Primary(
                text = when (activeRoute) {
                    Route.Ready -> if (s.rerunSetup) "Save changes" else "Go to Home"
                    else -> "Continue"
                },
                enabled = canContinue,
                signal = activeRoute == Route.Ready
            ) {
                when (activeRoute) {
                    Route.Personal -> n.go(Route.Goals)
                    Route.Goals -> n.go(Route.Equipment)
                    Route.Equipment -> n.go(Route.Character)
                    Route.OnboardingPrefs -> n.go(Route.Ready)
                    Route.Ready -> {
                        val wasRerun = s.rerunSetup
                        s.finishOnboarding()
                        n.root(Route.Home)
                        if (wasRerun) n.notify("Setup updated")
                    }
                    else -> Unit
                }
            }
            if (activeRoute == Route.Ready && !s.rerunSetup) {
                Secondary("Start first workout") {
                    s.finishOnboarding()
                    n.root(Route.Home)
                    s.homeWorkout()?.let { n.go(Route.WorkoutPrep, it.reviewArg) }
                        ?: s.startingRoutine()?.let { n.go(Route.WorkoutPrep, it.name) }
                        ?: n.go(Route.Templates)
                }
            }
        }
    }
}

@Composable
private fun WelcomeOnboarding(
    onFullSetup: () -> Unit,
    onOpenLegal: (String) -> Unit = {}
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        val contentMinHeight = (maxHeight - 130.dp).coerceAtLeast(0.dp)
        val artHeight = (maxHeight * 0.22f).coerceIn(96.dp, 180.dp)
        val titleSize = if (maxWidth < 300.dp) 26.sp else 30.sp
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    .heightIn(min = contentMinHeight)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
            ) {
                TamarawDotMatrix(Modifier.fillMaxWidth().height(artHeight).padding(horizontal = 12.dp))
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Welcome to TAMO",
                        modifier = Modifier.fillMaxWidth(),
                        fontFamily = LocalTamoType.current.heading,
                        fontSize = titleSize,
                        lineHeight = (titleSize.value + 2f).sp,
                        letterSpacing = (-0.8).sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Offline workouts, 3D exercise guides, and GPS tracking.",
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WelcomeFeature("train", "Workouts & 3D guides", "Browse routines and interactive form demos.")
                    WelcomeFeature("clipboard", "Track lifts & routes", "Log sets, weights, steps, and outdoor runs offline.")
                    WelcomeFeature("coach", "TAMO Coach", "Ask training questions and generate sessions locally.")
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Primary("Full personalized setup", signal = true, onClick = onFullSetup)
                Text(
                    "Ages 13+ · Data stays locally on your device · General fitness guidance only",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { onOpenLegal("Privacy policy") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Privacy notice", fontSize = 12.sp) }
                    TextButton(
                        onClick = { onOpenLegal("Terms of use") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Terms of use", fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
private fun WelcomeFeature(icon: String, title: String, description: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerLow.copy(alpha = 0.6f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Glyph(icon, Modifier.size(22.dp), colors.onSurfaceVariant)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
            Text(description, fontSize = 12.sp, lineHeight = 16.sp, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun PersonalOnboarding(s: PrototypeState, validation: ProfileValidation) {
    Heading("Start with you.", "Needed so TAMO can decide the right exercises and intensity. Everything stays on your device.")
    OutlinedTextField(
        value = s.name,
        onValueChange = { if (it.length <= 40) s.name = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Your name") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        colors = tamoFieldColors()
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("MEASUREMENT UNITS")
        Chips(listOf("Metric", "Imperial"), s.units) { s.updateUnits(it) }
    }
    val metric = s.units == "Metric"
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ValidatedNumberField(
            label = "Age",
            value = s.age,
            error = if (s.age.isBlank()) "" else validation.ageError,
            decimal = false,
            modifier = Modifier.weight(1f)
        ) { s.age = it.filter(Char::isDigit).take(3) }
        if (metric) {
            ValidatedNumberField(
                label = "Height (cm)",
                value = s.height,
                error = if (s.height.isBlank()) "" else validation.heightError,
                decimal = true,
                modifier = Modifier.weight(1f)
            ) { s.height = filterDecimal(it) }
        } else {
            val totalInches = s.height.toDoubleOrNull()
            var feetText by remember(s.units) {
                mutableStateOf(totalInches?.let { (it.toInt() / 12).toString() }.orEmpty())
            }
            var inchText by remember(s.units) {
                mutableStateOf(totalInches?.let { (kotlin.math.round((it - (it.toInt() / 12) * 12) * 10.0) / 10.0).let { rem -> if (rem % 1.0 == 0.0) rem.toInt().toString() else rem.toString() } }.orEmpty())
            }
            fun syncImperialHeight(ftStr: String, inStr: String) {
                val ft = ftStr.toIntOrNull()
                val ins = inStr.toDoubleOrNull() ?: 0.0
                s.height = if (ft != null || inStr.isNotBlank()) ((ft ?: 0) * 12 + ins).toString() else ""
            }
            Row(Modifier.weight(1.3f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ValidatedNumberField(
                    label = "Ft",
                    value = feetText,
                    error = if (s.height.isBlank()) "" else validation.heightError,
                    decimal = false,
                    modifier = Modifier.weight(1f)
                ) {
                    feetText = it.filter(Char::isDigit).take(1)
                    syncImperialHeight(feetText, inchText)
                }
                ValidatedNumberField(
                    label = "In",
                    value = inchText,
                    error = "",
                    decimal = true,
                    modifier = Modifier.weight(1f)
                ) {
                    inchText = filterDecimal(it).take(4)
                    syncImperialHeight(feetText, inchText)
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ValidatedNumberField(
            label = if (metric) "Weight (kg)" else "Weight (lb)",
            value = s.weight,
            error = if (s.weight.isBlank()) "" else validation.weightError,
            decimal = true,
            modifier = Modifier.weight(1f)
        ) { s.weight = filterDecimal(it) }
        ValidatedNumberField(
            label = if (metric) "Goal weight (opt.)" else "Goal lb (opt.)",
            value = s.targetWeight,
            error = if (s.targetWeight.isBlank()) "" else validation.targetWeightError,
            decimal = true,
            modifier = Modifier.weight(1f)
        ) { s.targetWeight = filterDecimal(it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("GENDER")
        Chips(listOf("Male", "Female"), s.gender) { s.updateGender(it) }
    }
}

@Composable
private fun ValidatedNumberField(
    label: String,
    value: String,
    error: String,
    decimal: Boolean,
    modifier: Modifier = Modifier,
    onValue: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = modifier,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        isError = error.isNotBlank(),
        supportingText = if (error.isNotBlank()) { { Text(error, fontSize = 11.sp) } } else null,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = ImeAction.Next
        ),
        colors = tamoFieldColors()
    )
}

@Composable
private fun tamoFieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
)

private fun filterDecimal(input: String): String {
    var seenDot = false
    return buildString {
        input.forEach { c ->
            if (c.isDigit()) append(c)
            else if (c == '.' && !seenDot) {
                seenDot = true
                append(c)
            }
        }
    }.take(6)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalsOnboarding(s: PrototypeState, n: Navigator) {
    Heading("What moves you?", "Choose your goals, experience, and daily activity level.")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("PRIMARY FITNESS GOALS")
            Text("Select 1+", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val goalOptions = listOf(
            "Build strength",
            "Build muscle",
            "Improve endurance",
            "Manage weight",
            "Stay active",
            "Improve general fitness"
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            goalOptions.forEach { goal ->
                val selected = goal in s.goals
                ChipPill(goal, selected) {
                    if (selected) {
                        if (s.goals.size > 1) s.goals.remove(goal)
                        else n.notify("Keep at least one fitness goal selected.")
                    } else s.goals.add(goal)
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("EXPERIENCE LEVEL")
        val levels = listOf(
            "Beginner" to "New to training or building consistency.",
            "Intermediate" to "Comfortable with a regular routine.",
            "Advanced" to "Experienced and ready to refine your training."
        )
        Chips(levels.map { it.first }, s.experience) { level ->
            s.experience = level
            if (!s.setupCompleted) s.guidedView = level == "Beginner"
        }
        levels.firstOrNull { it.first == s.experience }?.second?.let { detail ->
            Text(detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("CURRENT ACTIVITY LEVEL")
        Chips(listOf("Sedentary", "Lightly active", "Moderately active", "Very active"), s.activityLevel) {
            s.activityLevel = it
            if (!s.setupCompleted) {
                s.dailyStepGoal = when (it) {
                    "Sedentary" -> 6000
                    "Lightly active" -> 8000
                    "Moderately active" -> 10000
                    else -> 12000
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EquipmentOnboarding(s: PrototypeState, n: Navigator, onDurationValid: (Boolean) -> Unit) {
    val modeEquipmentKey = Triple(s.trainingMode, s.homeGear, s.gymGear.toSet())
    var prevModeEquipmentKey by remember { mutableStateOf(modeEquipmentKey) }
    LaunchedEffect(modeEquipmentKey) {
        if (modeEquipmentKey != prevModeEquipmentKey) {
            prevModeEquipmentKey = modeEquipmentKey
            s.setupWeekAssignments.clear()
        }
    }
    Heading("Train your way.", "Set your space, equipment, and weekly schedule.")
    TrainingModeSelector(s)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("PREFERRED WORKOUT TYPES")
            Text("Select 1+", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val types = listOf("Strength", "Hypertrophy", "Calisthenics", "Cardio & Running", "Mobility & Yoga")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            types.forEach { type ->
                ChipPill(type, type in s.workoutTypes) {
                    if (type in s.workoutTypes) s.workoutTypes.remove(type) else s.workoutTypes.add(type)
                    s.setupWeekAssignments.clear()
                }
            }
        }
        Text(
            "Hypertrophy = build muscle size · Calisthenics = bodyweight & bar skills.",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("WEEKLY WORKOUT FREQUENCY")
        val freq = s.weeklyTargets.workouts.coerceIn(1, 6)
        Chips(listOf("1 day", "2 days", "3 days", "4 days", "5 days", "6 days"), if (freq == 1) "1 day" else "$freq days") { choice ->
            val count = choice.substringBefore(" ").toIntOrNull() ?: 4
            s.weeklyTargets = s.weeklyTargets.copy(workouts = count)
            val newMaxRest = (7 - count).coerceAtLeast(1)
            while (s.restDays.size > newMaxRest) {
                s.restDays.removeAt(0)
            }
            s.setupWeekAssignments.clear()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val presets = listOf(20, 30, 45, 60)
        var customMode by remember { mutableStateOf(s.preferredMinutes !in presets) }
        var customText by remember { mutableStateOf(if (s.preferredMinutes !in presets) s.preferredMinutes.toString() else "") }
        val parsed = customText.toIntOrNull()
        val customValid = !customMode || (parsed != null && parsed in 5..180)
        LaunchedEffect(customValid) { onDurationValid(customValid) }
        Kicker("PREFERRED WORKOUT DURATION")
        val selectedLabel = if (customMode) "Custom" else "${s.preferredMinutes} min"
        Chips(listOf("20 min", "30 min", "45 min", "60 min", "Custom"), selectedLabel) { choice ->
            if (choice == "Custom") {
                customMode = true
                if (customText.isBlank()) customText = s.preferredMinutes.toString()
            } else {
                customMode = false
                s.preferredMinutes = choice.substringBefore(" ").toIntOrNull() ?: 20
                s.setupWeekAssignments.clear()
            }
        }
        if (customMode) {
            val invalid = !customValid
            OutlinedTextField(
                value = customText,
                onValueChange = { raw ->
                    val filtered = raw.filter(Char::isDigit).take(3)
                    customText = filtered
                    filtered.toIntOrNull()?.takeIf { it in 5..180 }?.let {
                        s.preferredMinutes = it
                        s.setupWeekAssignments.clear()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Custom duration · minutes (5–180)") },
                singleLine = true,
                isError = invalid,
                supportingText = if (invalid) { { Text("Enter between 5 and 180 minutes.", fontSize = 11.5.sp) } } else null,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                colors = tamoFieldColors()
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val freq = s.weeklyTargets.workouts.coerceIn(1, 6)
        val maxRest = (7 - freq).coerceAtLeast(1)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Kicker("PREFERRED REST DAYS")
            Text(
                if (maxRest == 1) "Pick 1" else "Select 1–$maxRest",
                fontFamily = LocalTamoType.current.mono,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WeekdayNames.forEachIndexed { idx, label ->
                val dayNum = idx + 1
                val selected = dayNum in s.restDays
                ChipPill(label, selected) {
                    if (selected) {
                        s.restDays.remove(dayNum)
                        s.setupWeekAssignments.clear()
                    } else if (s.restDays.size < maxRest) {
                        s.restDays.add(dayNum)
                        s.setupWeekAssignments.clear()
                    } else if (maxRest == 1) {
                        s.restDays.clear()
                        s.restDays.add(dayNum)
                        s.setupWeekAssignments.clear()
                    } else {
                        n.notify("For $freq workout days, pick up to $maxRest rest day${if (maxRest == 1) "" else "s"}.")
                    }
                }
            }
        }
        val previewWorkouts = s.scheduledWorkoutWeekdays().joinToString(", ") { WeekdayNames[it - 1] }
        val previewRest = if (s.restDays.isEmpty()) "none" else s.restDays.sorted().joinToString(", ") { WeekdayNames[it - 1] }
        Text(
            "Workout days: $previewWorkouts · Rest days: $previewRest",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PrefsOnboarding(s: PrototypeState) {
    val reminderController = LocalReminders.current
    val stepController = LocalStepCounter.current
    val modelManager = LocalCoachModelManager.current
    val selectedModel = remember(s.coachModelId) {
        HuggingFaceGgufCatalog.find { it.id == s.coachModelId } ?: HuggingFaceGgufCatalog.first()
    }
    LaunchedEffect(selectedModel.id) {
        if (modelManager.modelPathIfDownloaded(selectedModel) == null && modelManager.hasBundledModel(selectedModel)) {
            modelManager.prepareBundledModel(selectedModel) { path ->
                if (path != null) s.coachUseLocalGguf = true
            }
        }
    }
    var reminderEnabled by remember { mutableStateOf(s.reminders.any { it.enabled }) }
    var reminderHour by remember { mutableIntStateOf(s.reminders.firstOrNull()?.hour ?: 18) }
    var reminderMinute by remember { mutableIntStateOf(s.reminders.firstOrNull()?.minute ?: 0) }

    Heading("Make it feel\nlike yours.", "Theme, logging style, and optional reminders.")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("APPEARANCE & THEME")
        Chips(listOf("System", "Light", "Dark"), s.theme) { s.theme = it }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("WORKOUT WEIGHTS")
        Chips(listOf("lb", "kg"), normalizeWeightUnit(s.weightUnit)) { s.weightUnit = normalizeWeightUnit(it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ToggleRow("Beginner-friendly view", s.guidedView, "Show one exercise at a time during workouts (switchable anytime).") { s.guidedView = it }
        ToggleRow("Show companion", s.showCharacter, "Keep your companion on Home and You.") { s.showCharacter = it }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Kicker("DAILY STEP GOAL")
        val stepOptions = listOf(6000, 8000, 10000, 12000)
        val selectedStepLabel = number(s.dailyStepGoal.toDouble())
        Chips(stepOptions.map { number(it.toDouble()) }, selectedStepLabel) { chosen ->
            s.dailyStepGoal = chosen.replace(",", "").toIntOrNull() ?: 8000
        }
        if (stepController.supported && !stepController.permissionGranted) {
            TextButton(onClick = { stepController.requestPermissionAndStart() }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Enable automatic hardware step counter")
            }
        }
    }

    Panel {
        ToggleRow("Workout reminders", reminderEnabled, "Gentle local alerts on this device.") { enabled ->
            reminderEnabled = enabled
            if (enabled) {
                val activeDays = (1..7).filter { it !in s.restDays }.ifEmpty { listOf(1, 3, 5) }.toSet()
                val existing = s.reminders.firstOrNull()
                if (existing == null) {
                    s.reminders.add(ReminderRule(title = "Time to move", days = activeDays, hour = reminderHour, minute = reminderMinute, enabled = true))
                } else {
                    s.reminders[0] = existing.copy(days = activeDays, hour = reminderHour, minute = reminderMinute, enabled = true)
                }
            } else {
                s.reminders.indices.forEach { i -> s.reminders[i] = s.reminders[i].copy(enabled = false) }
            }
        }
        if (reminderEnabled) {
            fun format12h(h: Int, m: Int): String {
                val amPm = if (h < 12) "AM" else "PM"
                val h12 = when {
                    h == 0 -> 12
                    h > 12 -> h - 12
                    else -> h
                }
                return "$h12:${m.toString().padStart(2, '0')} $amPm"
            }
            val currentTimeStr = "${reminderHour.toString().padStart(2, '0')}:${reminderMinute.toString().padStart(2, '0')}"
            Kicker("REMINDER TIME")
            Chips(
                listOf("06:00", "09:00", "12:00", "18:00", "21:00", "23:00"),
                currentTimeStr
            ) { chosen ->
                reminderHour = chosen.substringBefore(":").toIntOrNull() ?: 18
                reminderMinute = chosen.substringAfter(":", "0").toIntOrNull() ?: 0
                if (s.reminders.isNotEmpty()) {
                    s.reminders[0] = s.reminders[0].copy(hour = reminderHour, minute = reminderMinute, enabled = true)
                }
            }
            ReminderTimeChoice(
                time = currentTimeStr,
                label = "Custom time · $currentTimeStr (${format12h(reminderHour, reminderMinute)})",
                onChange = { picked ->
                    val parts = picked.split(":")
                    reminderHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 18
                    reminderMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    if (s.reminders.isNotEmpty()) {
                        s.reminders[0] = s.reminders[0].copy(hour = reminderHour, minute = reminderMinute, enabled = true)
                    } else {
                        val activeDays = (1..7).filter { it !in s.restDays }.ifEmpty { listOf(1, 3, 5) }.toSet()
                        s.reminders.add(ReminderRule(title = "Time to move", days = activeDays, hour = reminderHour, minute = reminderMinute, enabled = true))
                    }
                }
            )
            if (reminderController.supported && !reminderController.allowed) {
                Text(
                    "Allow notifications so TAMO can alert you on schedule.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Secondary("Allow notifications") { reminderController.requestPermission() }
            }
        }
    }
    val appPermissions = LocalAppPermissions.current
    if (appPermissions.supported) {
        AppPermissionsSection(permissions = appPermissions, compact = true)
    }
    Kicker("Offline by design. No account needed.")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadyOnboarding(s: PrototypeState) {
    val displayName = s.name.ifBlank { "Athlete" }
    val defaultSplit = remember(
        s.trainingMode, s.homeGear, s.gymGear.toList(), s.experience,
        s.workoutTypes.toList(), s.goals.toList(), s.preferredMinutes, s.weeklyTargets.workouts
    ) {
        s.tailoredStarterSplit(s.weeklyTargets.workouts.coerceIn(1, 6), registerCustom = false)
    }
    LaunchedEffect(s.setupWeekAssignments.isEmpty()) {
        if (s.setupWeekAssignments.isEmpty()) {
            val defaultWeekdays = s.scheduledWorkoutWeekdays()
            defaultWeekdays.forEachIndexed { idx, wd ->
                defaultSplit.getOrNull(idx)?.let { routine ->
                    s.setupWeekAssignments[wd] = routine.name
                }
            }
        }
    }
    val resolvedSchedule = remember(
        s.setupWeekAssignments.toMap(),
        s.restDays.toList(),
        s.trainingMode,
        s.homeGear,
        s.gymGear.toList(),
        s.experience,
        s.workoutTypes.toList(),
        s.goals.toList(),
        s.preferredMinutes,
        s.weeklyTargets.workouts
    ) {
        s.resolvedSetupSchedule(registerCustom = false)
    }
    val workoutWeekdays = resolvedSchedule.keys.toList()
    val starterSplit = resolvedSchedule.values.toList()
    val availableRoutines = remember(defaultSplit, s.routines.size, s.trainingMode, s.homeGear, s.gymGear.toList(), s.experience) {
        val base = (defaultSplit + s.starterRoutineCandidates() + s.routines + DemoRoutines).distinctBy { it.name }
        if (s.experience == "Beginner") base.filter { it.minutes <= 60 || it in defaultSplit || it in s.routines } else base
    }
    var editingWeekday by remember { mutableStateOf<Int?>(null) }
    var sheetError by remember { mutableStateOf<String?>(null) }
    val modelManager = LocalCoachModelManager.current
    val ggufBridge = LocalGgufBridgeProvider.current
    val selectedModel = remember(s.coachModelId) {
        HuggingFaceGgufCatalog.find { it.id == s.coachModelId } ?: HuggingFaceGgufCatalog.first()
    }
    val downloadedModelPath by produceState<String?>(null, selectedModel.id, modelManager.downloadingId, modelManager.statusMessage) {
        value = withContext(Dispatchers.Default) { modelManager.modelPathIfDownloaded(selectedModel) }
    }
    val fallbackBrief = remember(s.name, s.trainingMode, s.preferredMinutes, s.experience, starterSplit, workoutWeekdays) {
        PersonalCoachEngine.fallbackOnboardingBrief(s, starterSplit, workoutWeekdays)
    }
    var aiBrief by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { ggufBridge.cancel() }
    }

    LaunchedEffect(selectedModel.id, downloadedModelPath) {
        val modelPath = downloadedModelPath
        if (modelPath == null && modelManager.hasBundledModel(selectedModel)) {
            modelManager.prepareBundledModel(selectedModel) { path ->
                if (path != null) s.coachUseLocalGguf = true
            }
        } else if (modelPath != null && ggufBridge.isAvailable && aiBrief.isBlank() && !aiLoading) {
            s.coachUseLocalGguf = true
            aiLoading = true
            val prompt = PersonalCoachEngine.buildOnboardingPlanPrompt(s, starterSplit, workoutWeekdays)
            val generated = withContext(Dispatchers.Default) {
                runCatching {
                    val out = StringBuilder()
                    val raw = ggufBridge.generateStream(
                        modelPath = modelPath,
                        systemPrompt = CoachPromptBuilder.buildSystemPrompt("Tamo", s.level, displayName),
                        history = emptyList(),
                        userPrompt = prompt
                    ) { delta ->
                        out.append(delta)
                    }
                    PersonalCoachEngine.sanitizeGeneratedOutput(prompt, raw ?: out.toString())
                        .takeIf { it.isNotBlank() && !it.startsWith("No app action was confirmed") }
                }.getOrNull()
            }
            if (generated != null) aiBrief = generated
            aiLoading = false
        }
    }

    Kicker(if (s.rerunSetup) "SETUP UPDATED" else "YOUR NEXT CHAPTER", red = true)
    Heading(
        if (s.rerunSetup) "Looking good,\n$displayName." else "You're ready,\n$displayName.",
        if (s.rerunSetup) "Your updated preferences are ready to apply." else "Small steps. Stronger habits."
    )
    Avatar(s.appearance, 176.dp, motion = CharacterMotion.Celebrate, interactive = !s.reducedMotion)
    Panel {
        Kicker("${displayName.uppercase()} · PROFILE SUMMARY", red = true)
        StatPair(
            "${s.weeklyTargets.workouts} / wk",
            "TARGET WORKOUTS",
            "${s.preferredMinutes} min",
            "SESSION LENGTH"
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        Text(
            "Goal: ${s.goals.joinToString(", ").ifBlank { "Stay active" }}",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            "${s.experience} · ${s.trainingMode.label} · ${number(s.dailyStepGoal.toDouble())} daily steps · ${s.theme} theme",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Kicker("PLANNED WEEKLY WORKOUTS", red = true)
            Text(
                "Tap day to edit",
                fontFamily = LocalTamoType.current.mono,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..7).forEach { wd ->
                val assigned = resolvedSchedule[wd]
                val isRest = assigned == null && wd in s.restDays
                val rowBg = if (assigned != null) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.16f)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(rowBg)
                        .clickable {
                            sheetError = null
                            editingWeekday = wd
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        when {
                            assigned != null -> "${WeekdayNames[wd - 1]} · ${assigned.name}"
                            isRest -> "${WeekdayNames[wd - 1]} · Rest & recovery"
                            else -> "${WeekdayNames[wd - 1]} · Open day"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = if (assigned != null) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (assigned != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        when {
                            assigned != null -> "${assigned.minutes}m · ${assigned.exercises.size} ex · Edit"
                            isRest -> "Rest · Edit"
                            else -> "Open · Edit"
                        },
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 10.5.sp,
                        color = if (assigned != null) Signal else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        val aiTag = when {
            aiBrief.isNotBlank() -> "TAMO AI"
            aiLoading -> "TAMO AI · GENERATING PLAN BRIEF…"
            else -> "TAMO COACH BRIEF"
        }
        Kicker(aiTag, red = aiBrief.isNotBlank())
        Text(
            aiBrief.ifBlank { fallbackBrief },
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    val activeDay = editingWeekday
    if (activeDay != null) {
        val currentAssigned = resolvedSchedule[activeDay]
        val currentIsRest = currentAssigned == null && activeDay in s.restDays
        val isOnlyWorkoutDay = currentAssigned != null && resolvedSchedule.size <= 1
        ModalBottomSheet(
            onDismissRequest = { editingWeekday = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Kicker("EDIT ${WeekdayNames[activeDay - 1].uppercase()} PLAN", red = true)
                Text(
                    "Assign a workout routine or set ${WeekdayNames[activeDay - 1]} as a rest or open day.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipPill("Rest day", currentIsRest) {
                        if (s.setupWeekAssignments.isEmpty()) {
                            resolvedSchedule.forEach { (d, r) -> s.setupWeekAssignments[d] = r.name }
                        }
                        if (activeDay in s.setupWeekAssignments && s.setupWeekAssignments.size <= 1) {
                            sheetError = "Keep at least 1 workout day in your week."
                            return@ChipPill
                        }
                        s.setupWeekAssignments.remove(activeDay)
                        if (activeDay !in s.restDays) s.restDays.add(activeDay)
                        s.weeklyTargets = s.weeklyTargets.copy(workouts = s.setupWeekAssignments.size.coerceIn(1, 7))
                        editingWeekday = null
                    }
                    ChipPill("Open day", currentAssigned == null && !currentIsRest) {
                        if (s.setupWeekAssignments.isEmpty()) {
                            resolvedSchedule.forEach { (d, r) -> s.setupWeekAssignments[d] = r.name }
                        }
                        if (activeDay in s.setupWeekAssignments && s.setupWeekAssignments.size <= 1) {
                            sheetError = "Keep at least 1 workout day in your week."
                            return@ChipPill
                        }
                        s.setupWeekAssignments.remove(activeDay)
                        s.restDays.remove(activeDay)
                        s.weeklyTargets = s.weeklyTargets.copy(workouts = s.setupWeekAssignments.size.coerceIn(1, 7))
                        editingWeekday = null
                    }
                }
                if (isOnlyWorkoutDay || sheetError != null) {
                    Text(
                        sheetError ?: "This is your only scheduled workout day — pick another day before clearing it.",
                        fontSize = 11.5.sp,
                        color = Signal
                    )
                }
                Kicker("CHOOSE A WORKOUT")
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableRoutines.forEach { routine ->
                        val isSelected = currentAssigned?.name == routine.name
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) Signal else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (s.setupWeekAssignments.isEmpty()) {
                                        resolvedSchedule.forEach { (d, r) -> s.setupWeekAssignments[d] = r.name }
                                    }
                                    s.setupWeekAssignments[activeDay] = routine.name
                                    s.restDays.remove(activeDay)
                                    s.weeklyTargets = s.weeklyTargets.copy(workouts = s.setupWeekAssignments.size.coerceIn(1, 7))
                                    editingWeekday = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(routine.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${routine.focus} · ${routine.minutes}m · ${routine.exercises.size} exercises",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Text(
                                    "SELECTED",
                                    fontFamily = LocalTamoType.current.mono,
                                    fontSize = 10.sp,
                                    color = Signal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (!s.rerunSetup) {
        Text(
            "Everything stays offline on your device. Start your first workout now or explore Home.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        Text(
            "Your existing workout history, XP, level, coins, cosmetics, and achievements are preserved.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
