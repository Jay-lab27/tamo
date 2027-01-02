package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Curated TAMO Flex accent palettes.
 * Every palette satisfies >= 4.5:1 WCAG AA contrast on both light and dark TAMO surfaces.
 */
enum class FlexAccentPalette(
    val id: String,
    val label: String,
    val tagline: String,
    val fillDark: Color,
    val onFillDark: Color,
    val fillLight: Color,
    val onFillLight: Color,
    val darkInk: Color,
    val lightInk: Color
) {
    Signal(
        id = "Signal",
        label = "Signal Red",
        tagline = "Nothing hardware crimson",
        fillDark = Color(0xFFD71921),
        onFillDark = Color.White,
        fillLight = Color(0xFFD71921),
        onFillLight = Color.White,
        darkInk = Color(0xFFFF6668),
        lightInk = Color(0xFF980D13)
    ),
    Gold(
        id = "Gold",
        label = "Champion Gold",
        tagline = "Apex amber highlight",
        fillDark = Color(0xFFE09F24),
        onFillDark = Color(0xFF101012),
        fillLight = Color(0xFF9E5A00),
        onFillLight = Color.White,
        darkInk = Color(0xFFF3B73F),
        lightInk = Color(0xFF754300)
    ),
    Cyan(
        id = "Cyan",
        label = "Telemetry Cyan",
        tagline = "Alpine sapphire instrument",
        fillDark = Color(0xFF0070AD),
        onFillDark = Color.White,
        fillLight = Color(0xFF0070AD),
        onFillLight = Color.White,
        darkInk = Color(0xFF56CCF2),
        lightInk = Color(0xFF004F85)
    ),
    Emerald(
        id = "Emerald",
        label = "Kinetic Green",
        tagline = "Endurance metabolic green",
        fillDark = Color(0xFF0B7A4B),
        onFillDark = Color.White,
        fillLight = Color(0xFF0B7A4B),
        onFillLight = Color.White,
        darkInk = Color(0xFF4ADE80),
        lightInk = Color(0xFF065B35)
    ),
    Mono(
        id = "Mono",
        label = "Obsidian Mono",
        tagline = "Pure titanium monochrome",
        fillDark = Color(0xFFE8E8EE),
        onFillDark = Color(0xFF0C0C0F),
        fillLight = Color(0xFF16161B),
        onFillLight = Color.White,
        darkInk = Color(0xFFF2F2F6),
        lightInk = Color(0xFF141418)
    );

    companion object {
        fun fromId(id: String): FlexAccentPalette =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Signal
    }
}

enum class FlexSurfaceFinish(
    val id: String,
    val label: String,
    val subtitle: String,
    val darkBg: Color,
    val darkCard: Color,
    val darkLow: Color,
    val darkHigh: Color,
    val darkHighest: Color,
    val darkBorder: Color,
    val darkBorderVariant: Color,
    val lightBg: Color,
    val lightCard: Color,
    val lightLow: Color,
    val lightHigh: Color,
    val lightHighest: Color,
    val lightBorder: Color,
    val lightBorderVariant: Color
) {
    Obsidian(
        id = "Obsidian",
        label = "Obsidian",
        subtitle = "Matte OLED black hardware",
        darkBg = Color.Black,
        darkCard = Color(0xFF121215),
        darkLow = Color(0xFF0E0F12),
        darkHigh = Color(0xFF1C1D22),
        darkHighest = Color(0xFF272830),
        darkBorder = Color(0xFF4D4E58),
        darkBorderVariant = Color(0xFF272830),
        lightBg = Color(0xFFF3F3F1),
        lightCard = Color(0xFFFFFFFF),
        lightLow = Color(0xFFF8F8F6),
        lightHigh = Color(0xFFEAEAE7),
        lightHighest = Color(0xFFDFDFDB),
        lightBorder = Color(0xFF8A8A91),
        lightBorderVariant = Color(0xFFDCDCD8)
    ),
    Carbon(
        id = "Carbon",
        label = "Carbon",
        subtitle = "Deep graphite contrast",
        darkBg = Color(0xFF08090C),
        darkCard = Color(0xFF14161D),
        darkLow = Color(0xFF101218),
        darkHigh = Color(0xFF1E212B),
        darkHighest = Color(0xFF292D3A),
        darkBorder = Color(0xFF525666),
        darkBorderVariant = Color(0xFF2C303C),
        lightBg = Color(0xFFEEEEEC),
        lightCard = Color(0xFFFCFCFA),
        lightLow = Color(0xFFF5F5F2),
        lightHigh = Color(0xFFE4E4E0),
        lightHighest = Color(0xFFD9D9D4),
        lightBorder = Color(0xFF83848C),
        lightBorderVariant = Color(0xFFD2D2CC)
    ),
    Editorial(
        id = "Editorial",
        label = "Editorial",
        subtitle = "Warm paper & studio ink",
        darkBg = Color(0xFF0C0C0E),
        darkCard = Color(0xFF151417),
        darkLow = Color(0xFF111013),
        darkHigh = Color(0xFF1E1D21),
        darkHighest = Color(0xFF28272C),
        darkBorder = Color(0xFF4E4D55),
        darkBorderVariant = Color(0xFF2A292F),
        lightBg = Color(0xFFEFECE4),
        lightCard = Color(0xFFF9F7F1),
        lightLow = Color(0xFFF4F1E8),
        lightHigh = Color(0xFFE6E2D6),
        lightHighest = Color(0xFFDCD7C9),
        lightBorder = Color(0xFF827F76),
        lightBorderVariant = Color(0xFFD3CEC0)
    );

    companion object {
        fun fromId(id: String): FlexSurfaceFinish =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Obsidian
    }
}

enum class FlexTitleFont(val id: String, val label: String, val subtitle: String) {
    Doto("Doto", "Doto Pixel", "Dot-matrix signature display"),
    Grotesk("Grotesk", "Grotesk", "Sharp modern geometric sans"),
    Mono("Mono", "Mono Tech", "Precision telemetry monospace");

    fun resolveFamily(tamoType: TamoType): FontFamily = when (this) {
        Doto -> tamoType.dots
        Grotesk -> tamoType.heading
        Mono -> tamoType.mono
    }

    companion object {
        fun fromId(id: String): FlexTitleFont =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Doto
    }
}

enum class FlexFrameStyle(
    val id: String,
    val label: String,
    val subtitle: String,
    val cardRadius: Dp,
    val tileRadius: Dp,
    val borderWidth: Dp
) {
    Hardware("Hardware", "Hardware", "Precision 14dp hairline frames", 14.dp, 12.dp, 1.dp),
    Editorial("Editorial", "Editorial", "Sharp magazine 10dp edges", 10.dp, 8.dp, 1.dp),
    Minimal("Minimal", "Minimal", "Clean 18dp quiet surfaces", 18.dp, 14.dp, 0.85.dp);

    companion object {
        fun fromId(id: String): FlexFrameStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Hardware
    }
}

enum class FlexAnatomyFinish(
    val id: String,
    val label: String,
    val subtitle: String
) {
    Sculpted("Sculpted", "Sculpted", "Solid accent & soft supporting fills"),
    Wireframe("Wireframe", "Wireframe", "Sharp luminous anatomical outlines"),
    Monochrome("Monochrome", "Mono Clinic", "Clinical white & slate contrast");

    companion object {
        fun fromId(id: String): FlexAnatomyFinish =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Sculpted
    }
}

enum class FlexAnatomyBuild(val id: String, val label: String) {
    Auto("Auto", "Match Profile"),
    Male("Male", "Male"),
    Female("Female", "Female");

    fun resolveFemale(profileFemale: Boolean): Boolean = when (this) {
        Auto -> profileFemale
        Male -> false
        Female -> true
    }

    companion object {
        fun fromId(id: String): FlexAnatomyBuild =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Auto
    }
}

enum class FlexAnatomyScale(val id: String, val label: String, val mul: Float) {
    Compact("Compact", "Compact", 0.84f),
    Standard("Standard", "Balanced", 1.0f),
    Hero("Hero", "Hero", 1.24f);

    companion object {
        fun fromId(id: String): FlexAnatomyScale =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Standard
    }
}

data class TamoFlexStyle(
    val dark: Boolean = true,
    val accent: FlexAccentPalette = FlexAccentPalette.Signal,
    val surface: FlexSurfaceFinish = FlexSurfaceFinish.Obsidian,
    val titleFont: FlexTitleFont = FlexTitleFont.Doto,
    val frameStyle: FlexFrameStyle = FlexFrameStyle.Hardware,
    val dotoHeaders: Boolean = true,
    val anatomyFinish: FlexAnatomyFinish = FlexAnatomyFinish.Sculpted,
    val anatomyFibers: Boolean = true,
    val anatomyBuild: FlexAnatomyBuild = FlexAnatomyBuild.Auto
) {
    val accentFill: Color get() = if (dark) accent.fillDark else accent.fillLight
    val onAccentFill: Color get() = if (dark) accent.onFillDark else accent.onFillLight
    val accentInk: Color get() = if (dark) accent.darkInk else accent.lightInk
    val background: Color get() = if (dark) surface.darkBg else surface.lightBg
    val cardSurface: Color get() = if (dark) surface.darkCard else surface.lightCard
    val cardLow: Color get() = if (dark) surface.darkLow else surface.lightLow
    val cardHigh: Color get() = if (dark) surface.darkHigh else surface.lightHigh
    val cardHighest: Color get() = if (dark) surface.darkHighest else surface.lightHighest
    val border: Color get() = if (dark) surface.darkBorder else surface.lightBorder
    val borderVariant: Color get() = if (dark) surface.darkBorderVariant else surface.lightBorderVariant
    val cardRadius: Dp get() = frameStyle.cardRadius
    val tileRadius: Dp get() = frameStyle.tileRadius
    val borderWidth: Dp get() = frameStyle.borderWidth

    fun headingFont(tamoType: TamoType): FontFamily =
        if (dotoHeaders && titleFont == FlexTitleFont.Doto) tamoType.dots
        else if (titleFont == FlexTitleFont.Mono) tamoType.mono
        else tamoType.heading

    companion object {
        val Default = TamoFlexStyle()
    }
}

val LocalTamoFlexTheme = staticCompositionLocalOf { TamoFlexStyle.Default }

@Composable
fun flexAccentFill(): Color = LocalTamoFlexTheme.current.accentFill

@Composable
fun flexAccentInk(): Color = LocalTamoFlexTheme.current.accentInk

data class FlexStudioPreset(
    val id: String,
    val name: String,
    val template: String,
    val layout: String,
    val accent: String,
    val font: String,
    val frame: String,
    val surface: String,
    val bodyMapSide: String,
    val showIdentity: Boolean = true,
    val showDate: Boolean = true,
    val showBreakdown: Boolean = true,
    val showDayCount: Boolean = true,
    val showRankBadge: Boolean = false,
    val builtIn: Boolean = false,
    val anatomyStyle: String = "App",
    val anatomyScale: String = "Standard"
)

internal val BuiltInFlexPresets = listOf(
    FlexStudioPreset(
        id = "preset_mirror_flex",
        name = "Mirror Flex",
        template = "Photo",
        layout = "Side",
        accent = "Signal",
        font = "Grotesk",
        frame = "Minimal",
        surface = "Obsidian",
        bodyMapSide = "Auto",
        showIdentity = false,
        showDate = false,
        showBreakdown = false,
        showDayCount = true,
        showRankBadge = false,
        builtIn = true
    ),
    FlexStudioPreset(
        id = "preset_strava_route",
        name = "Strava Sticker",
        template = "Transparent",
        layout = "Strava",
        accent = "Signal",
        font = "Grotesk",
        frame = "Minimal",
        surface = "Obsidian",
        bodyMapSide = "Off",
        showIdentity = false,
        showDate = false,
        showBreakdown = false,
        showDayCount = false,
        showRankBadge = false,
        builtIn = true
    ),
    FlexStudioPreset(
        id = "preset_ig_story",
        name = "IG Story Drop",
        template = "Photo",
        layout = "Strava",
        accent = "Signal",
        font = "Doto",
        frame = "Editorial",
        surface = "Obsidian",
        bodyMapSide = "Dual",
        showIdentity = true,
        showDate = true,
        showBreakdown = false,
        showDayCount = true,
        showRankBadge = false,
        builtIn = true
    ),
    FlexStudioPreset(
        id = "preset_rest_day",
        name = "Rest Day Calm",
        template = "Minimal",
        layout = "Stacked",
        accent = "Emerald",
        font = "Grotesk",
        frame = "Editorial",
        surface = "Editorial",
        bodyMapSide = "Off",
        showIdentity = true,
        showDate = true,
        showBreakdown = false,
        showDayCount = true,
        showRankBadge = false,
        builtIn = true
    ),
    FlexStudioPreset(
        id = "preset_journal_noir",
        name = "Journal Noir",
        template = "Editorial",
        layout = "Stacked",
        accent = "App",
        font = "Doto",
        frame = "Editorial",
        surface = "Obsidian",
        bodyMapSide = "Auto",
        showIdentity = true,
        showDate = true,
        showBreakdown = true,
        showDayCount = false,
        showRankBadge = false,
        builtIn = true
    ),
    FlexStudioPreset(
        id = "preset_built_sticker",
        name = "Built Sticker",
        template = "Transparent",
        layout = "Strava",
        accent = "Signal",
        font = "Grotesk",
        frame = "Minimal",
        surface = "Obsidian",
        bodyMapSide = "Dual",
        showIdentity = false,
        showDate = false,
        showBreakdown = false,
        showDayCount = true,
        showRankBadge = false,
        builtIn = true
    ),
    FlexStudioPreset(
        id = "preset_hardware_rank",
        name = "Obsidian Tech",
        template = "Black + red",
        layout = "Grid",
        accent = "Gold",
        font = "Mono",
        frame = "Hardware",
        surface = "Obsidian",
        bodyMapSide = "Dual",
        showIdentity = true,
        showDate = true,
        showBreakdown = true,
        showDayCount = true,
        showRankBadge = true,
        builtIn = true
    ),
    FlexStudioPreset(
        id = "preset_minimal_paper",
        name = "Paper Press",
        template = "Minimal",
        layout = "Stacked",
        accent = "Mono",
        font = "Grotesk",
        frame = "Editorial",
        surface = "Editorial",
        bodyMapSide = "Off",
        showIdentity = true,
        showDate = true,
        showBreakdown = true,
        showDayCount = false,
        showRankBadge = false,
        builtIn = true
    )
)

/** 1-tap workout split & day presets for effortless Instagram / Strava FLEX creation. */
data class FlexQuickDayOption(
    val id: String,
    val label: String,
    val headline: String,
    val splitKind: WorkoutSplitKind? = null,
    val primaryMuscles: Set<FlexMuscleRegion> = emptySet(),
    val secondaryMuscles: Set<FlexMuscleRegion> = emptySet()
)

internal val FlexQuickDayOptions = listOf(
    FlexQuickDayOption("auto", "Today", ""),
    FlexQuickDayOption(
        "push", "Push Day", "Push Day", WorkoutSplitKind.PushDay,
        setOf(FlexMuscleRegion.Chest, FlexMuscleRegion.Shoulders),
        setOf(FlexMuscleRegion.Arms)
    ),
    FlexQuickDayOption(
        "pull", "Pull Day", "Pull Day", WorkoutSplitKind.PullDay,
        setOf(FlexMuscleRegion.Back, FlexMuscleRegion.Arms),
        setOf(FlexMuscleRegion.Shoulders)
    ),
    FlexQuickDayOption(
        "legs", "Leg Day", "Leg Day", WorkoutSplitKind.LegDay,
        setOf(FlexMuscleRegion.Quadriceps, FlexMuscleRegion.Hamstrings, FlexMuscleRegion.Glutes),
        setOf(FlexMuscleRegion.Calves)
    ),
    FlexQuickDayOption(
        "upper", "Upper", "Upper Body", WorkoutSplitKind.UpperBody,
        setOf(FlexMuscleRegion.Chest, FlexMuscleRegion.Back, FlexMuscleRegion.Shoulders),
        setOf(FlexMuscleRegion.Arms)
    ),
    FlexQuickDayOption(
        "lower", "Lower", "Lower Body", WorkoutSplitKind.LowerBody,
        setOf(FlexMuscleRegion.Quadriceps, FlexMuscleRegion.Glutes, FlexMuscleRegion.Hamstrings),
        setOf(FlexMuscleRegion.Abs, FlexMuscleRegion.Calves)
    ),
    FlexQuickDayOption(
        "full", "Full Body", "Full Body", WorkoutSplitKind.FullBody,
        setOf(FlexMuscleRegion.Chest, FlexMuscleRegion.Back, FlexMuscleRegion.Quadriceps),
        setOf(FlexMuscleRegion.Shoulders, FlexMuscleRegion.Glutes, FlexMuscleRegion.Abs)
    ),
    FlexQuickDayOption(
        "arms", "Arms", "Arms & Shoulders", null,
        setOf(FlexMuscleRegion.Arms, FlexMuscleRegion.Shoulders),
        setOf(FlexMuscleRegion.Chest, FlexMuscleRegion.Back)
    ),
    FlexQuickDayOption(
        "core", "Core", "Core & Abs", null,
        setOf(FlexMuscleRegion.Abs),
        setOf(FlexMuscleRegion.Back)
    ),
    FlexQuickDayOption("rest", "Rest Day", "Rest Day"),
    FlexQuickDayOption("cardio", "Run / Hike", "Outdoor Move"),
    FlexQuickDayOption("pr", "PR", "New PR")
)

data class TodayFlexAutoMatch(
    val label: String,
    val badge: String,
    val source: String,
    val sessionId: String = "",
    val headline: String = "",
    val primaryMuscles: Set<FlexMuscleRegion> = emptySet(),
    val secondaryMuscles: Set<FlexMuscleRegion> = emptySet(),
    val route: ShareRoute? = null,
    val isScheduled: Boolean = false,
    val isRestDay: Boolean = false
)

internal fun PrototypeState.computeRoutineMuscleRegions(exerciseNames: List<String>): Pair<Set<FlexMuscleRegion>, Set<FlexMuscleRegion>> {
    fun toRegion(m: Muscle): FlexMuscleRegion = when (m) {
        Muscle.Pectorals -> FlexMuscleRegion.Chest
        Muscle.Lats, Muscle.Rhomboids, Muscle.MidLowerTraps, Muscle.UpperTraps, Muscle.Erectors -> FlexMuscleRegion.Back
        Muscle.FrontDelts, Muscle.SideDelts, Muscle.RearDelts, Muscle.RotatorCuff -> FlexMuscleRegion.Shoulders
        Muscle.Biceps, Muscle.Brachialis, Muscle.Triceps, Muscle.ForearmFlexors, Muscle.Brachioradialis -> FlexMuscleRegion.Arms
        Muscle.Abs, Muscle.Obliques, Muscle.Serratus -> FlexMuscleRegion.Abs
        Muscle.Quads -> FlexMuscleRegion.Quadriceps
        Muscle.Hamstrings -> FlexMuscleRegion.Hamstrings
        Muscle.Glutes, Muscle.HipFlexors, Muscle.Adductors -> FlexMuscleRegion.Glutes
        Muscle.Gastrocnemius, Muscle.Soleus, Muscle.TibialisAnterior -> FlexMuscleRegion.Calves
    }
    val primary = linkedSetOf<FlexMuscleRegion>()
    val secondary = linkedSetOf<FlexMuscleRegion>()
    exerciseNames.forEach { exName ->
        val targets = muscleTargetsFor(exName)
        if (targets != null) {
            targets.primary.forEach { primary += toRegion(it) }
            targets.supporting.forEach { secondary += toRegion(it) }
        } else {
            val ex = exercises.find { it.name.equals(exName, ignoreCase = true) }
            when (ex?.muscle?.lowercase()) {
                "chest" -> primary += FlexMuscleRegion.Chest
                "back" -> primary += FlexMuscleRegion.Back
                "shoulders" -> primary += FlexMuscleRegion.Shoulders
                "arms" -> primary += FlexMuscleRegion.Arms
                "core" -> primary += FlexMuscleRegion.Abs
                "legs" -> primary += listOf(FlexMuscleRegion.Quadriceps, FlexMuscleRegion.Hamstrings, FlexMuscleRegion.Glutes)
            }
        }
    }
    return primary to (secondary - primary)
}

/**
 * Automatically determines what the user should flex right now:
 * 1) Active workout in progress right now
 * 2) Workout completed today
 * 3) Outdoor activity completed today
 * 4) Today's planned workout, activity, or rest day from the user's schedule
 * 5) Latest completed session (or Rest Day if none)
 */
internal fun PrototypeState.resolveTodayFlex(today: String = localDay()): TodayFlexAutoMatch {
    if (workoutActive && !workoutSaved && workoutExercises.isNotEmpty()) {
        val (prim, sec) = computeRoutineMuscleRegions(workoutExercises.toList())
        return TodayFlexAutoMatch(
            label = workoutName.ifBlank { "Active Workout" },
            badge = "IN PROGRESS",
            source = "Body Map",
            headline = workoutName.ifBlank { "Active Workout" },
            primaryMuscles = prim,
            secondaryMuscles = sec,
            isScheduled = true
        )
    }

    val doneWorkoutToday = savedWorkouts.firstOrNull { it.timestamp > 0L && localDay(it.timestamp) == today }
    if (doneWorkoutToday != null) {
        val summary = computeWorkoutJournalSummary(doneWorkoutToday)
        return TodayFlexAutoMatch(
            label = doneWorkoutToday.title,
            badge = "LOGGED TODAY",
            source = "Workout",
            sessionId = doneWorkoutToday.id,
            headline = "",
            primaryMuscles = summary.primaryRegions,
            secondaryMuscles = summary.secondaryRegions
        )
    }

    val doneActivityToday = savedActivities.firstOrNull { it.timestamp > 0L && localDay(it.timestamp) == today }
    if (doneActivityToday != null) {
        val realRoute = doneActivityToday.routePoints.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
        return TodayFlexAutoMatch(
            label = doneActivityToday.type,
            badge = "LOGGED TODAY",
            source = "Outdoor activity",
            sessionId = doneActivityToday.id,
            route = realRoute
        )
    }

    val todayPlans = plans.filter { it.day == today && !it.skipped }
    val plannedWorkout = todayPlans.firstOrNull { it.kind == PlanKind.Workout }
    if (plannedWorkout != null) {
        val routine = routineForWorkout(plannedWorkout.title)
            ?: (routines + DemoRoutines).firstOrNull { it.name.equals(plannedWorkout.title, ignoreCase = true) }
        val (prim, sec) = if (routine != null) computeRoutineMuscleRegions(routine.exercises) else emptySet<FlexMuscleRegion>() to emptySet()
        return TodayFlexAutoMatch(
            label = plannedWorkout.title,
            badge = "TODAY'S PLAN",
            source = "Body Map",
            headline = plannedWorkout.title,
            primaryMuscles = prim,
            secondaryMuscles = sec,
            isScheduled = true
        )
    }

    val plannedActivity = todayPlans.firstOrNull { it.kind == PlanKind.Activity }
    if (plannedActivity != null) {
        return TodayFlexAutoMatch(
            label = plannedActivity.title,
            badge = "TODAY'S PLAN",
            source = "Outdoor activity",
            headline = plannedActivity.title,
            isScheduled = true
        )
    }

    val todayWd = if (validDay(today)) weekday(today) else 1
    if (todayPlans.any { it.kind == PlanKind.Rest } || (todayWd in restDays && setupWeekAssignments[todayWd].isNullOrBlank())) {
        return TodayFlexAutoMatch(
            label = "Rest Day",
            badge = "SCHEDULED REST",
            source = "Rest Day",
            headline = "Rest Day",
            isScheduled = true,
            isRestDay = true
        )
    }

    val assignedTitle = setupWeekAssignments[todayWd]?.takeIf { it.isNotBlank() }
    if (assignedTitle != null) {
        val routine = routineForWorkout(assignedTitle)
            ?: (routines + DemoRoutines).firstOrNull { it.name.equals(assignedTitle, ignoreCase = true) }
        val (prim, sec) = if (routine != null) computeRoutineMuscleRegions(routine.exercises) else emptySet<FlexMuscleRegion>() to emptySet()
        return TodayFlexAutoMatch(
            label = assignedTitle,
            badge = "TODAY'S SCHEDULE",
            source = "Body Map",
            headline = assignedTitle,
            primaryMuscles = prim,
            secondaryMuscles = sec,
            isScheduled = true
        )
    }

    val latestW = savedWorkouts.firstOrNull()
    if (latestW != null) {
        val summary = computeWorkoutJournalSummary(latestW)
        return TodayFlexAutoMatch(
            label = latestW.title,
            badge = "LATEST WORKOUT",
            source = "Workout",
            sessionId = latestW.id,
            primaryMuscles = summary.primaryRegions,
            secondaryMuscles = summary.secondaryRegions
        )
    }

    val latestA = savedActivities.firstOrNull()
    if (latestA != null) {
        val realRoute = latestA.routePoints.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
        return TodayFlexAutoMatch(
            label = latestA.type,
            badge = "LATEST ACTIVITY",
            source = "Outdoor activity",
            sessionId = latestA.id,
            route = realRoute
        )
    }

    return TodayFlexAutoMatch(
        label = "Rest Day",
        badge = "RECOVERY",
        source = "Rest Day",
        headline = "Rest Day",
        isRestDay = true
    )
}

internal fun PrototypeState.applyFlexTodayAuto(today: String = localDay()): TodayFlexAutoMatch {
    val match = resolveTodayFlex(today)
    shareRoute = match.route
    shareRouteVisible = match.route != null
    when {
        match.isRestDay -> {
            shareAnatomyCustomMuscles = false
            prepareFlexShare("Rest Day")
            shareCustomHeadline = "Rest Day"
            if (shareCustomCaption.isBlank()) {
                shareCustomCaption = "Recovery is part of the work."
            }
        }
        match.source == "Workout" && match.sessionId.isNotBlank() -> {
            shareAnatomyCustomMuscles = false
            prepareFlexShare("Workout", match.sessionId)
            if (shareCustomCaption == "Recovery is part of the work.") shareCustomCaption = ""
        }
        match.source == "Outdoor activity" -> {
            shareAnatomyCustomMuscles = false
            prepareFlexShare("Outdoor activity", match.sessionId, match.route)
            if (match.headline.isNotBlank()) shareCustomHeadline = match.headline
            if (shareCustomCaption == "Recovery is part of the work.") shareCustomCaption = ""
        }
        else -> {
            prepareFlexShare("Body Map")
            shareCustomHeadline = match.headline.ifBlank { match.label }
            if (shareCustomCaption == "Recovery is part of the work.") shareCustomCaption = ""
            if (match.primaryMuscles.isNotEmpty() || match.secondaryMuscles.isNotEmpty()) {
                shareAnatomyCustomMuscles = true
                shareCustomPrimaryMuscles.clear()
                shareCustomPrimaryMuscles.addAll(match.primaryMuscles)
                shareCustomSecondaryMuscles.clear()
                shareCustomSecondaryMuscles.addAll(match.secondaryMuscles)
                if (shareBodyMapSide == "Off") shareBodyMapSide = "Auto"
            }
        }
    }
    return match
}

internal fun PrototypeState.applyFlexQuickDay(option: FlexQuickDayOption) {
    when (option.id) {
        "auto" -> {
            applyFlexTodayAuto()
        }
        "rest" -> {
            shareAnatomyCustomMuscles = false
            prepareFlexShare("Rest Day")
            shareCustomHeadline = "Rest Day"
            if (shareCustomCaption.isBlank()) {
                shareCustomCaption = "Recovery is part of the work."
            }
        }
        "cardio" -> {
            shareAnatomyCustomMuscles = false
            val act = savedActivities.firstOrNull()
            val realRoute = act?.routePoints?.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
            prepareFlexShare("Outdoor activity", act?.id.orEmpty(), realRoute)
            if (act == null) shareCustomHeadline = "Outdoor Move"
            if (realRoute != null) {
                shareRouteVisible = true
            }
            if (shareCustomCaption == "Recovery is part of the work.") shareCustomCaption = ""
        }
        "pr" -> {
            shareAnatomyCustomMuscles = false
            prepareFlexShare("Exercise PR")
            if (shareCustomCaption == "Recovery is part of the work.") shareCustomCaption = ""
        }
        else -> {
            val today = localDay()
            val matchedWorkout = savedWorkouts.firstOrNull { w ->
                w.timestamp > 0L && localDay(w.timestamp) == today && matchesQuickDay(w, option)
            } ?: savedWorkouts.firstOrNull { w -> matchesQuickDay(w, option) }

            if (matchedWorkout != null) {
                shareAnatomyCustomMuscles = false
                prepareFlexShare("Workout", matchedWorkout.id)
                if (shareCustomCaption == "Recovery is part of the work.") shareCustomCaption = ""
            } else {
                prepareFlexShare("Body Map")
                shareCustomHeadline = option.headline
                if (shareCustomCaption == "Recovery is part of the work.") shareCustomCaption = ""
                if (option.primaryMuscles.isNotEmpty()) {
                    shareAnatomyCustomMuscles = true
                    shareCustomPrimaryMuscles.clear()
                    shareCustomPrimaryMuscles.addAll(option.primaryMuscles)
                    shareCustomSecondaryMuscles.clear()
                    shareCustomSecondaryMuscles.addAll(option.secondaryMuscles)
                    if (shareBodyMapSide == "Off") shareBodyMapSide = "Auto"
                }
            }
        }
    }
}

private fun PrototypeState.matchesQuickDay(w: SavedWorkout, option: FlexQuickDayOption): Boolean {
    val summary = computeWorkoutJournalSummary(w)
    return (option.splitKind != null && summary.split == option.splitKind) ||
        w.title.contains(option.label, ignoreCase = true) ||
        (option.id == "arms" && (w.title.contains("arm", ignoreCase = true) || w.title.contains("bicep", ignoreCase = true) || w.title.contains("tricep", ignoreCase = true) || w.title.contains("shoulder", ignoreCase = true))) ||
        (option.id == "core" && (w.title.contains("core", ignoreCase = true) || w.title.contains("ab", ignoreCase = true)))
}

internal fun PrototypeState.activeFlexQuickDayId(): String = when (shareSource) {
    "Rest Day" -> "rest"
    "Outdoor activity" -> "cardio"
    "Exercise PR" -> "pr"
    else -> {
        val h = shareCustomHeadline.trim().lowercase()
        when {
            "push" in h -> "push"
            "pull" in h -> "pull"
            "leg" in h -> "legs"
            "upper" in h -> "upper"
            "lower" in h -> "lower"
            "full" in h -> "full"
            "arm" in h || "shoulder" in h -> "arms"
            "core" in h || "ab" in h -> "core"
            else -> {
                val w = if (shareSessionId.isBlank()) savedWorkouts.firstOrNull()
                else savedWorkouts.firstOrNull { it.id == shareSessionId }
                if (w == null) "auto" else when (computeWorkoutJournalSummary(w).split) {
                    WorkoutSplitKind.PushDay -> "push"
                    WorkoutSplitKind.PullDay -> "pull"
                    WorkoutSplitKind.LegDay -> "legs"
                    WorkoutSplitKind.UpperBody -> "upper"
                    WorkoutSplitKind.LowerBody -> "lower"
                    WorkoutSplitKind.FullBody -> "full"
                    else -> "auto"
                }
            }
        }
    }
}
