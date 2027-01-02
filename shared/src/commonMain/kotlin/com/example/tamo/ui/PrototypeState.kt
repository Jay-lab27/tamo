package com.example.tamo.ui

import androidx.compose.runtime.*
import com.example.tamo.character.*
import kotlin.math.roundToInt

enum class Route {
    Splash, Welcome, Intro, Personal, Goals, Experience, Equipment, Character, OnboardingPrefs, Ready,
    Home, Train, Move, Stats, You, Templates, Routine, RoutineEdit, Library, Exercise,
    CustomExercise, Workout, WorkoutDone, Rest, ActivityPrep, ActivityLive, ActivityDone,
    ManualActivity, Map, Camera, Strength, Muscles, MuscleDetail, Endurance, Body,
    Measurement, Photos, Compare, History, HistoryDetail, Profile, Wardrobe, Shop,
    ShopItem, Tokens, Achievements, Achievement, Level, Share, SharePreview, Gallery,
    Settings, Appearance, Units, WorkoutPrefs, ActivityPrefs, Notifications, Accessibility,
    Privacy, Data, Backup, Restore, Health, Devices, Account, Help, Feedback, About,
    Legal, Credits, Widgets, Progressions, Planner, PlanDay, PlanEdit, FitnessGoals, GoalEdit, ExerciseProgress, SessionEdit, WorkoutPrep, Reminders, ReminderEdit, ShopCollections, ShopWishlist, ShopEarn, ShopUnlock, Coach, Steps, Game, Rank, RankCalculator
}
data class Screen(val route: Route, val arg: String = "")
val MainRoutes = listOf(Route.Home, Route.Train, Route.Move, Route.Coach, Route.You)

data class Exercise(val name: String, val muscle: String, val equipment: String, val difficulty: String = "Beginner", val reps: String = "10", val weight: String = "20", val custom: Boolean = false, val customTracking: SetTracking? = null)
data class Routine(val name: String, val focus: String, val minutes: Int, val exercises: List<String>, val difficulty: String = "Beginner", val setCount: Int = 3, val repetitions: Int = 10, val rest: Int = 90,val template:Boolean=false, val exerciseTargets:Map<String,Int> = emptyMap(), val exerciseSetCounts:Map<String,Int> = emptyMap(), val exerciseRest:Map<String,Int> = emptyMap())
data class Session(val title: String, val kind: String, val date: String, val value: String, val detail: String,val id:String=kotlin.random.Random.nextLong().toString(16),val sample:Boolean=false)
data class Badge(val name: String, val detail: String, val progress: Float, val target: String, val icon: String)

private val BaseDemoExercises: List<Exercise> = listOf(
    Exercise("Barbell bench press", "Chest", "Barbell", "Intermediate", "10", "30"),
    Exercise("Dumbbell shoulder press", "Shoulders", "Dumbbells", "Beginner", "12", "8"),
    Exercise("Incline dumbbell press", "Chest", "Dumbbells", "Intermediate", "10", "12"),
    Exercise("Triceps pushdown", "Arms", "Cable", "Beginner", "12", "15"),
    Exercise("Barbell squat", "Legs", "Barbell", "Intermediate", "8", "40"),
    Exercise("Romanian deadlift", "Legs", "Barbell", "Intermediate", "10", "40"),
    Exercise("Lat pulldown", "Back", "Cable", "Beginner", "12", "25"),
    Exercise("Seated cable row", "Back", "Cable", "Beginner", "12", "25"),
    Exercise("Dumbbell curl", "Arms", "Dumbbells", "Beginner", "12", "10"),
    Exercise("Push-up", "Chest", "Bodyweight", "Beginner", "12", "0"),
    Exercise("Bodyweight squat", "Legs", "Bodyweight", "Beginner", "15", "0"),
    Exercise("Plank", "Core", "Bodyweight", "Beginner", "30", "0"),
    Exercise("Incline push-up", "Chest", "Bodyweight", "Beginner", "10", "0"),
    Exercise("Knee push-up", "Chest", "Bodyweight", "Beginner", "10", "0"),
    Exercise("Pike push-up", "Shoulders", "Bodyweight", "Intermediate", "8", "0"),
    Exercise("Pull-up", "Back", "Pull-up bar", "Intermediate", "6", "0"),
    Exercise("Dead hang", "Back", "Pull-up bar", "Beginner", "20", "0"),
    Exercise("Inverted row", "Back", "Low bar", "Beginner", "10", "0"),
    Exercise("Reverse lunge", "Legs", "Bodyweight", "Beginner", "10", "0"),
    Exercise("Glute bridge", "Legs", "Bodyweight", "Beginner", "12", "0"),
    Exercise("Standing calf raise", "Legs", "Bodyweight", "Beginner", "15", "0"),
    Exercise("Goblet squat", "Legs", "Dumbbells", "Beginner", "10", "10"),
    Exercise("Resistance band row", "Back", "Resistance bands", "Beginner", "12", "0"),
    Exercise("Resistance band curl", "Arms", "Resistance bands", "Beginner", "12", "0"),
    Exercise("Resistance band pulldown", "Back", "Resistance bands", "Beginner", "12", "0"),
    Exercise("Dumbbell bench press", "Chest", "Dumbbells", "Beginner", "10", "10"),
    Exercise("Close-grip barbell bench press", "Arms", "Barbell", "Intermediate", "10", "25"),
    Exercise("Hammer curl", "Arms", "Dumbbells", "Beginner", "12", "8"),
    Exercise("Cable curl", "Arms", "Cable", "Beginner", "12", "12"),
    Exercise("Dumbbell Romanian deadlift", "Legs", "Dumbbells", "Intermediate", "10", "12"),
    Exercise("Dumbbell reverse lunge", "Legs", "Dumbbells", "Intermediate", "10", "8"),
    Exercise("Dumbbell calf raise", "Legs", "Dumbbells", "Beginner", "15", "8"),
    Exercise("Machine chest press", "Chest", "Machine", "Beginner", "12", "20"),
    Exercise("Horizontal leg press", "Legs", "Machine", "Beginner", "12", "40"),
    Exercise("Leg extension", "Legs", "Machine", "Beginner", "12", "15"),
    Exercise("Seated leg curl", "Legs", "Machine", "Beginner", "12", "15"),
    Exercise("Dumbbell lateral raise", "Shoulders", "Dumbbells", "Beginner", "12", "4"),
    Exercise("Cable face pull", "Back", "Cable", "Intermediate", "12", "10"),
    Exercise("Bent-over dumbbell row", "Back", "Dumbbells", "Intermediate", "10", "12"),
    Exercise("Dumbbell overhead triceps extension", "Arms", "Dumbbells", "Intermediate", "12", "8"),
) + BudgetGymExercises + ExpandedExercises
val DemoExercises: List<Exercise> = BaseDemoExercises + TrainingVariationCatalog.exercises(BaseDemoExercises)
val DemoRoutines = (listOf(
    Routine("Push Day", "Chest / shoulders / triceps", 45, listOf("Barbell bench press", "Incline dumbbell press", "Dumbbell shoulder press", "Dumbbell lateral raise", "Triceps pushdown"), "Intermediate"),
    Routine("Pull Day", "Back / biceps", 45, listOf("Lat pulldown", "Seated cable row", "One-arm dumbbell row", "Hammer curl", "Dumbbell curl")),
    Routine("Leg Day", "Quads / hamstrings / calves", 50, listOf("Barbell squat", "Romanian deadlift", "Leg extension", "Seated leg curl", "Dumbbell calf raise"), "Intermediate"),
    Routine("Upper Body", "Chest / back / shoulders / arms", 45, listOf("Barbell bench press", "Lat pulldown", "Dumbbell shoulder press", "Seated cable row", "Dumbbell curl", "Triceps pushdown")),
    Routine("Lower Body", "Legs / core", 45, listOf("Barbell squat", "Romanian deadlift", "Dumbbell reverse lunge", "Seated leg curl", "Plank")),
    Routine("Full Body", "Whole body", 50, listOf("Barbell squat", "Barbell bench press", "Lat pulldown", "Romanian deadlift", "Dumbbell shoulder press", "Plank")),
    Routine("Home Workout", "Minimal space / no equipment", 25, listOf("Push-up", "Bodyweight squat", "Reverse lunge", "Superman hold", "Plank")),
    Routine("Beginner Workout", "Build your foundation", 20, listOf("Bodyweight squat", "Push-up", "Dumbbell curl")),
    Routine("Bodyweight Workout", "No equipment / whole body", 25, listOf("Incline push-up", "Bodyweight squat", "Glute bridge", "Mountain climber", "Side plank")),
    Routine("Home Foundations", "No equipment / beginner", 20, listOf("Wall push-up", "Bodyweight squat", "Glute bridge", "Plank")),
    Routine("Home Dumbbells", "Dumbbells / full body", 30, listOf("Goblet squat", "Dumbbell shoulder press", "Dumbbell curl", "Dumbbell lateral raise", "Reverse lunge")),
    Routine("Home Resistance Bands", "Resistance bands / upper body", 25, listOf("Resistance band row", "Resistance band curl", "Resistance band pulldown", "Bodyweight squat")),
    Routine("Calisthenics Foundations", "Bodyweight / no bar required", 25, listOf("Push-up", "Bodyweight squat", "Pike push-up", "Plank")),
    Routine("Calisthenics Pull", "Pull-up bar / low bar", 30, listOf("Pull-up", "Inverted row", "Hanging leg raise", "Dead hang"), "Intermediate"),
    Routine("Chest & Triceps", "Chest / triceps", 45, listOf("Dumbbell bench press", "Incline dumbbell press", "Dumbbell chest fly", "Close-grip barbell bench press", "Triceps pushdown"), "Intermediate"),
    Routine("Back & Biceps", "Back / biceps", 40, listOf("Lat pulldown", "Seated cable row", "Dumbbell shrug", "Hammer curl", "Cable curl")),
    Routine("Shoulder Session", "Shoulders / upper back", 40, listOf("Dumbbell shoulder press", "Dumbbell lateral raise", "Bent-over reverse fly", "Cable face pull", "Dumbbell shrug")),
    Routine("Arm Session", "Biceps / triceps", 30, listOf("Hammer curl", "Cable curl", "Dumbbell overhead triceps extension", "Triceps pushdown")),
    Routine("Quad-Focused Legs", "Quads / calves", 45, listOf("Goblet squat", "Horizontal leg press", "Leg extension", "Dumbbell reverse lunge", "Dumbbell calf raise"), "Intermediate"),
    Routine("Posterior Chain", "Hamstrings / glutes", 40, listOf("Dumbbell Romanian deadlift", "Barbell hip thrust", "Seated leg curl", "Back extension"), "Intermediate"),
    Routine("Dumbbell Full Body", "Whole body / dumbbells and bench", 45, listOf("Goblet squat", "Dumbbell bench press", "Bent-over dumbbell row", "Dumbbell Romanian deadlift", "Dumbbell shoulder press", "Hammer curl"), "Intermediate"),
    Routine("Gym Machines", "Whole body / machines", 45, listOf("Machine chest press", "Lat pulldown", "Horizontal leg press", "Leg extension", "Seated leg curl")),
    Routine("Upper Body B", "Chest / back / shoulders / arms", 45, listOf("Dumbbell bench press", "Bent-over dumbbell row", "Dumbbell shoulder press", "Dumbbell lateral raise", "Hammer curl")),
    Routine("Lower Body B", "Legs / core", 45, listOf("Horizontal leg press", "Leg extension", "Seated leg curl", "Dumbbell calf raise", "Plank")),
    Routine("Cardio Starter", "Walking, running and low-impact conditioning", 25, listOf("Brisk walking", "Running", "High knees", "Jumping jack")),
    Routine("Mobility & Yoga Flow", "Foundational standing and floor poses", 25, listOf("Warrior I", "Warrior II", "Triangle pose", "Tree pose", "Downward-facing dog", "Child's pose")),
    Routine("Pilates Core Flow", "Core control and posterior-chain endurance", 25, listOf("Pilates hundred", "Pilates single-leg stretch", "Pilates roll-up", "Side-lying leg lift", "Pilates swimming")),
    Routine("Gym Cardio Circuit", "Treadmill, bike, rower and elliptical", 30, listOf("Treadmill walking", "Stationary cycling", "Rowing machine", "Elliptical trainer"), "Beginner", 1, 1, 30),
) + BudgetGymRoutines + ExpandedRoutines).map{it.copy(template=true)}
val DemoSessions = listOf(
    Session("Push Day", "Workout", "Today · 08:24", "3,840 kg", "42 min · 12 sets"),
    Session("Evening run", "Running", "Yesterday · 17:36", "5.24 km", "32:48 · 6:16 /km"),
    Session("Pull Day", "Workout", "04 Dec · 07:30", "4,120 kg", "46 min · 12 sets"),
    Session("Morning walk", "Walking", "03 Dec · 06:15", "3.80 km", "41:20 · 10:53 /km"),
    Session("Leg Day", "Workout", "02 Dec · 08:05", "4,840 kg", "51 min · 15 sets"),
    Session("Weekend ride", "Cycling", "30 Nov · 06:40", "15.46 km", "52:10 · 17.8 km/h"),
)
val DemoBadges = listOf(
    Badge("First lift", "Complete your first workout.", 1f, "1 / 1 workout", "train"),
    Badge("On the move", "Save your first activity.", 1f, "1 / 1 walk", "move"),
    Badge("Runner's start", "Finish your first run.", 1f, "1 / 1 run", "route"),
    Badge("Two wheels", "Record your first cycling activity.", 1f, "1 / 1 ride", "cycle"),
    Badge("Heavy duty", "Lift 150,000 kg in total.", .856f, "128,450 / 150,000 kg", "weight"),
    Badge("Going places", "Cover 300 kilometres.", .819f, "245.8 / 300 km", "map"),
    Badge("New record", "Establish working-set records for 10 exercises.", 1f, "16 / 10 records", "award"),
    Badge("Show up", "Save 4 sessions in the past 7 days.", .75f, "3 / 4 days", "calendar"),
    Badge("Level ten", "Reach character level 10.", .8f, "Level 8 / 10", "level"),
    Badge("Fresh fit", "Own 5 cosmetic pieces.", .6f, "3 / 5 pieces", "shirt"),
)
val DemoCosmetics get()=CosmeticCatalog
val ActivityTypes get()=ActivityDefinitions.map{it.name}

@Stable
class RoutineDraft(routine: Routine?) {
    var sets by mutableStateOf((routine?.setCount ?: 3).toString())
    var reps by mutableStateOf((routine?.repetitions ?: 10).toString())
    var rest by mutableStateOf((routine?.rest ?: 90).toString())
    var duration by mutableStateOf((routine?.minutes ?: 10).toString())
    val exerciseTargets = mutableStateMapOf<String,String>().apply {
        routine?.exerciseTargets?.forEach { (name, target) -> put(name, target.toString()) }
    }
    val exerciseSetCounts = mutableStateMapOf<String,String>().apply {
        routine?.exerciseSetCounts?.forEach { (name, count) -> put(name, count.toString()) }
    }
    val exerciseRest = mutableStateMapOf<String,String>().apply {
        routine?.exerciseRest?.forEach { (name, sec) -> put(name, sec.toString()) }
    }
}

@Stable
class PrototypeState(val demo:Boolean=true,private val wallNow:()->Long={epochMillis()}, private val now:()->Long={monotonicMillis()}) {
    private val workoutClock=SessionClock(now)
    private val activityClock=SessionClock(now)
    private val restClock=SessionClock(now)
    private var activeRoutine:Routine?=null
    internal var repeatWorkoutId by mutableStateOf("")
    var workoutActive by mutableStateOf(false)
    var activityActive by mutableStateOf(false)
    var activityUsesGps by mutableStateOf(true)
    var activitySessionToken by mutableIntStateOf(0)
    var activityCountdown by mutableIntStateOf(0)
    var activityMetric by mutableStateOf("")
    var activityNotes by mutableStateOf("")
    var activeRestSeconds by mutableIntStateOf(90)
    var restStarted by mutableStateOf(false)
    var restPaused by mutableStateOf(false)
    var restDuration by mutableIntStateOf(90)
    var restRemaining by mutableIntStateOf(90)
    internal var restEndsAt by mutableStateOf(0L)
    internal var coachRestChange by mutableStateOf<Pair<Int,Int>?>(null)
    var name by mutableStateOf(if(demo)"Jayriec" else "")
    var age by mutableStateOf(if(demo)"24" else "")
    var height by mutableStateOf(if(demo)"172" else "")
    var weight by mutableStateOf(if(demo)"68.5" else "")
    var targetWeight by mutableStateOf("")
    var gender by mutableStateOf("Prefer not to say")
    var exerciseAthlete by mutableStateOf(defaultExerciseAthleteFor(gender))
    var exerciseAthleteCustom by mutableStateOf(false)
    var units by mutableStateOf("Metric")
    var weightUnit by mutableStateOf("lb")
    var experience by mutableStateOf("Beginner")
    var activityLevel by mutableStateOf("Moderately active")
    var characterName by mutableStateOf("")
    var onboardingStep by mutableStateOf("")
    var rerunSetup by mutableStateOf(false)
    private var setupSnapshot: SetupSnapshot? = null
    var guidedView by mutableStateOf(true)
    var preferredMinutes by mutableIntStateOf(20)
    var setupCompleted by mutableStateOf(false)
    var trainingMode by mutableStateOf(TrainingMode.Gym)
    val workoutTypes = mutableStateListOf<String>()
    val restDays = mutableStateListOf<Int>()
    internal val setupWeekAssignments = mutableStateMapOf<Int, String>()
    var coachModelId by mutableStateOf("qwen2.5-0.5b-q4")
    var coachCustomGgufPath by mutableStateOf("")
    var coachUseLocalGguf by mutableStateOf(false)
    val coachMessages = mutableStateListOf<CoachChatMessage>()
    val coachThreads = mutableStateListOf<CoachChatThread>()
    val coachMemoryEntries = mutableStateListOf<CoachMemoryEntry>()
    val coachMemoryFacts = mutableStateListOf<String>()
    val soreMuscleTimestamps = mutableStateMapOf<String, Long>()
    var reportedFatigueAtMs by mutableLongStateOf(0L)
    val coachRecommendedLoadsKg = mutableStateMapOf<String, Double>()
    val foodLogs = mutableStateListOf<FoodLogEntry>()
    var activeCoachThreadId by mutableStateOf("")
    var coachContext = CoachConversationContext()

    internal fun syncLegacyMemoryFacts() {
        coachMemoryFacts.clear()
        coachMemoryEntries.take(12).forEach { coachMemoryFacts.add(it.text) }
    }

    fun activeSoreMuscles(nowMs: Long = wallNow()): Set<String> {
        val ttlMs = 48L * 3600L * 1000L
        return soreMuscleTimestamps
            .filterValues { ts -> ts > 0L && (nowMs - ts) in 0L..ttlMs }
            .keys
            .toSet()
    }

    fun reportTemporarySoreness(muscle: String, nowMs: Long = wallNow()) {
        if (muscle.isNotBlank()) soreMuscleTimestamps[muscle] = nowMs
    }

    fun clearTemporarySoreness(muscle: String? = null) {
        if (muscle == null) soreMuscleTimestamps.clear() else soreMuscleTimestamps.remove(muscle)
        if (muscle == null) reportedFatigueAtMs = 0L
    }

    fun isFatiguedRecently(nowMs: Long = wallNow()): Boolean =
        reportedFatigueAtMs > 0L && (nowMs - reportedFatigueAtMs) in 0L..(24L * 3600L * 1000L)

    fun rememberCoachMemory(
        category: MemoryCategory,
        key: String,
        text: String,
        nowMs: Long = wallNow()
    ): CoachMemorySaveResult {
        val cleaned = text.trim().replace(Regex("\\s+"), " ").take(96)
        if (cleaned.length < 3) return CoachMemorySaveResult.IGNORED
        val exactDup = coachMemoryEntries.firstOrNull { it.text.equals(cleaned, ignoreCase = true) }
        if (exactDup != null) return CoachMemorySaveResult.ALREADY_EXISTS

        val canonicalKey = key.trim().lowercase()
        val sameKeyIdx = if (canonicalKey.isNotBlank()) {
            coachMemoryEntries.indexOfFirst { it.key.equals(canonicalKey, ignoreCase = true) }
        } else -1

        val id = "mem-${nowMs}-${canonicalKey.hashCode().toUInt()}"
        val entry = CoachMemoryEntry(
            id = id,
            category = category,
            key = canonicalKey.ifBlank { "fact.${coachMemoryEntries.size + 1}" },
            text = cleaned,
            updatedAtMs = nowMs
        )
        val result = if (sameKeyIdx >= 0) {
            coachMemoryEntries.removeAt(sameKeyIdx)
            coachMemoryEntries.add(0, entry)
            CoachMemorySaveResult.UPDATED
        } else {
            if (coachMemoryEntries.size >= 16) coachMemoryEntries.removeAt(coachMemoryEntries.lastIndex)
            coachMemoryEntries.add(0, entry)
            CoachMemorySaveResult.ADDED
        }
        syncLegacyMemoryFacts()
        return result
    }

    fun removeCoachMemoryByKey(key: String): Boolean {
        val removed = coachMemoryEntries.removeAll { it.key.equals(key, ignoreCase = true) }
        if (removed) syncLegacyMemoryFacts()
        return removed
    }

    fun rememberCoachFact(fact: String): Boolean {
        val (cat, key) = classifyCoachMemory(fact)
        return rememberCoachMemory(cat, key, fact) != CoachMemorySaveResult.IGNORED
    }

    fun forgetCoachFact(fact: String) {
        coachMemoryEntries.removeAll { it.text.equals(fact, ignoreCase = true) || it.id == fact }
        syncLegacyMemoryFacts()
    }

    fun forgetCoachMemoryEntry(id: String) {
        coachMemoryEntries.removeAll { it.id == id }
        syncLegacyMemoryFacts()
    }

    fun syncActiveCoachThread(nowMs: Long = 0L) {
        if (activeCoachThreadId.isBlank()) {
            val id = "chat-${nowMs.takeIf { it > 0L } ?: (coachThreads.size + 1)}"
            activeCoachThreadId = id
        }
        val firstUserText = coachMessages.firstOrNull { it.fromUser }?.text?.trim().orEmpty()
        val autoTitle = if (firstUserText.isNotBlank()) {
            firstUserText.take(32).let { if (firstUserText.length > 32) "$it…" else it }
        } else {
            "New Chat"
        }
        val existingIdx = coachThreads.indexOfFirst { it.id == activeCoachThreadId }
        val currentMsgs = coachMessages.toList()
        if (existingIdx >= 0) {
            val prev = coachThreads[existingIdx]
            val resolvedTitle = if (prev.title == "New Chat" && firstUserText.isNotBlank()) autoTitle else prev.title
            coachThreads[existingIdx] = prev.copy(
                title = resolvedTitle,
                messages = currentMsgs,
                updatedAtMs = if (nowMs > 0L) nowMs else prev.updatedAtMs
            )
        } else {
            coachThreads.add(0, CoachChatThread(id = activeCoachThreadId, title = autoTitle, messages = currentMsgs, updatedAtMs = nowMs))
        }
    }

    fun startNewCoachChat(openingMessage: CoachChatMessage? = null, nowMs: Long = 0L) {
        if (coachMessages.any { it.fromUser }) {
            syncActiveCoachThread(nowMs)
        } else if (activeCoachThreadId.isNotBlank()) {
            // Keep empty placeholder clean instead of piling up empty "New Chat" threads
            coachThreads.removeAll { it.id == activeCoachThreadId && it.messages.none { m -> m.fromUser } }
        }
        val newId = "chat-${nowMs.takeIf { it > 0L } ?: (coachThreads.size + 1)}-${coachThreads.size}"
        activeCoachThreadId = newId
        coachContext = CoachConversationContext()
        coachMessages.clear()
        if (openingMessage != null) coachMessages.add(openingMessage)
        coachThreads.add(0, CoachChatThread(id = newId, title = "New Chat", messages = coachMessages.toList(), updatedAtMs = nowMs))
    }

    fun switchCoachThread(threadId: String) {
        if (threadId == activeCoachThreadId) return
        if (coachMessages.any { it.fromUser }) {
            syncActiveCoachThread()
        }
        val target = coachThreads.firstOrNull { it.id == threadId } ?: return
        activeCoachThreadId = target.id
        coachContext = CoachConversationContext()
        coachMessages.clear()
        coachMessages.addAll(target.messages)
    }

    fun renameCoachThread(threadId: String, newTitle: String): Boolean {
        val cleaned = newTitle.trim()
        if (cleaned.isBlank()) return false
        val idx = coachThreads.indexOfFirst { it.id == threadId }
        if (idx < 0) return false
        coachThreads[idx] = coachThreads[idx].copy(title = cleaned.take(48))
        return true
    }

    fun deleteCoachThread(threadId: String, fallbackOpening: CoachChatMessage? = null) {
        val wasActive = threadId == activeCoachThreadId
        coachThreads.removeAll { it.id == threadId }
        if (wasActive) {
            val next = coachThreads.firstOrNull()
            if (next != null) {
                activeCoachThreadId = next.id
                coachContext = CoachConversationContext()
                coachMessages.clear()
                coachMessages.addAll(next.messages)
            } else {
                activeCoachThreadId = ""
                startNewCoachChat(fallbackOpening)
            }
        }
    }
    var dailyStepGoal by mutableIntStateOf(8000)
    var manualStepsDay by mutableStateOf(localDay())
    var manualStepsToday by mutableIntStateOf(0)

    fun effectiveStepsToday(sensorSteps: Int): Int {
        val today = localDay()
        val manual = if (manualStepsDay == today) manualStepsToday else 0
        return (sensorSteps.coerceAtLeast(0) + manual.coerceAtLeast(0))
    }

    fun addManualSteps(delta: Int) {
        val today = localDay()
        if (manualStepsDay != today) {
            manualStepsDay = today
            manualStepsToday = 0
        }
        manualStepsToday = (manualStepsToday + delta).coerceIn(0, 100_000)
    }
    var homeGear by mutableStateOf("No equipment")
    val gymGear = mutableStateListOf(*GymEquipment.toTypedArray())
    val calisthenicsGear = mutableStateListOf<String>()
    fun trainingEquipment(): Set<String> = if (trainingMode == TrainingMode.Calisthenics) calisthenicsGear.toSet() else gymGear.toSet()
    fun availableTrainingEquipment(): Set<String> = when (trainingMode) {
        TrainingMode.Gym -> availableGymEquipment(gymGear.toSet())
        TrainingMode.Home -> homeEquipment(homeGear)
        TrainingMode.Calisthenics -> calisthenicsGear.toSet() + setOf("Wall", "Doorway")
    }
    val goals = mutableStateListOf("Stay active")
    val equipment = mutableStateListOf("Dumbbells")
    var appearance by mutableStateOf(CharacterAppearance(hair = HairStyle.Fade))
    var onboarding by mutableStateOf(true)
    var coins by mutableIntStateOf(if(demo)1250 else 0)
    var tokens by mutableIntStateOf(if(demo)50 else 0)
    var level by mutableIntStateOf(if(demo)8 else 1)
    var xp by mutableIntStateOf(if(demo)380 else 0)
    var companionStats by mutableStateOf(CompanionStats())
    var gameBestSeconds by mutableIntStateOf(0)
    var gameBestLevel by mutableIntStateOf(0)
    var gameRuns by mutableIntStateOf(0)
    var gameBosses by mutableIntStateOf(0)
    var gameStarter by mutableStateOf("Asin")
    var gameMusicVol by mutableStateOf(0.75f)
    var gameSfxVol by mutableStateOf(0.85f)
    var gameMasterVol by mutableStateOf(1.0f)
    var gameVoiceVol by mutableStateOf(0.90f)
    var gameMuted by mutableStateOf(false)
    var gameGraphicsQuality by mutableIntStateOf(2) // 0 Low, 1 Med, 2 High
    var gameVfxQuality by mutableIntStateOf(2) // 0 Low, 1 Med, 2 High
    var gameScreenShake by mutableStateOf(true)
    var gameDamageNumbers by mutableStateOf(true)
    var gamePerformanceMode by mutableStateOf(false)
    var gameAutoPause by mutableStateOf(true)
    var gameDamageIndicators by mutableStateOf(true)
    var gameFloatingDamage by mutableStateOf(true)
    var gameAimAssist by mutableStateOf(true)
    var gameTouchSensitivity by mutableStateOf(1.0f)
    var gameControlLayout by mutableIntStateOf(0) // 0 Dynamic Floating, 1 Anchored Left Thumb
    var gameButtonSize by mutableIntStateOf(1) // 0 Compact, 1 Standard, 2 Large
    var gameVibration by mutableStateOf(true)
    var gameHighReadability by mutableStateOf(false)
    var gameColorMode by mutableIntStateOf(0) // 0 Standard, 1 Deuteranopia, 2 Protanopia, 3 Tritanopia
    var gameMightRank by mutableIntStateOf(0)
    var gameSpeedRank by mutableIntStateOf(0)
    var gameHpRank by mutableIntStateOf(0)
    var gameMagnetRank by mutableIntStateOf(0)
    var gameLuckRank by mutableIntStateOf(0)
    var gameRevivalRank by mutableIntStateOf(0)
    val folkloreMeta = com.example.tamo.game.FolkloreMetaState()
    var folkloreMetaVersion by mutableIntStateOf(0)
    fun touchFolkloreMeta() { folkloreMetaVersion++ }
    var lastHuntModeTitle by mutableStateOf("Endless Survival")
    var lastHuntSeconds by mutableIntStateOf(0)
    var lastHuntKills by mutableIntStateOf(0)
    var lastHuntStage by mutableIntStateOf(1)
    var lastHuntBosses by mutableIntStateOf(0)
    var lastHuntXp by mutableIntStateOf(0)
    // TAMO opens in dark mode on a fresh profile. Users can still switch to
    // System or Light during setup or from Settings.
    var theme by mutableStateOf("Dark")
    var reducedMotion by mutableStateOf(false)
    var showCharacter by mutableStateOf(true)
    var sound by mutableStateOf(true)
    var haptics by mutableStateOf(true)
    var milestoneAlerts by mutableStateOf(true)
    var recapAlerts by mutableStateOf(true)
    var showPrevious by mutableStateOf(true)
    var autoStartRest by mutableStateOf(true)
    var prefillPrevious by mutableStateOf(false)
    var restFinishedSignal by mutableIntStateOf(0)
    var separateWarmups by mutableStateOf(true)
    var notifications by mutableStateOf(false)
    var autoPause by mutableStateOf(true)
    var countdown by mutableStateOf(true)
    var restSeconds by mutableIntStateOf(90)
    var heavyLifterTargetKg by mutableDoubleStateOf(100.0)
    var earlyBirdStartHour by mutableIntStateOf(5)
    var earlyBirdEndHour by mutableIntStateOf(10)
    var nightWarriorStartHour by mutableIntStateOf(19)
    var nightWarriorEndHour by mutableIntStateOf(23)
    var stepResetNonce by mutableIntStateOf(0)
    internal var evaluatingAchievements = false
    var hideRouteEnds by mutableStateOf(true)
    var photoPrivate by mutableStateOf(true)
    var onlineMapTiles by mutableStateOf(true)
    var permissionsPrompted by mutableStateOf(false)
    var language by mutableStateOf("English")
    var empty by mutableStateOf(false)
    var previewMode by mutableStateOf("Populated")
    var period by mutableStateOf("Week")
    var sessionSeconds by mutableIntStateOf(0)
    var sessionPaused by mutableStateOf(false)
    var activitySeconds by mutableIntStateOf(0)
    var activityPaused by mutableStateOf(false)
    var workoutName by mutableStateOf("Push Day")
    var sessionSetCount by mutableIntStateOf(3)
    var sessionReps by mutableStateOf<String?>(null)
    var activityType by mutableStateOf("Running")
    var workoutNotes by mutableStateOf("")
    var workoutSaved by mutableStateOf(false)
    var activitySaved by mutableStateOf(false)
    var routineName by mutableStateOf("My routine")
    var routineDraft by mutableStateOf(RoutineDraft(null))
        private set

    fun editRoutine(routine: Routine?) {
        routineDraft = RoutineDraft(routine)
        routineName = routine?.name ?: "My routine"
        routineExercises.clear()
        routineExercises.addAll(routine?.exercises.orEmpty())
    }
    val routineExercises = mutableStateListOf("Push-up", "Bodyweight squat", "Plank")
    val routines = mutableStateListOf(*DemoRoutines.take(3).toTypedArray())
    val exercises = mutableStateListOf(*DemoExercises.toTypedArray())
    var storageError by mutableStateOf(false)
    val savedWorkouts = mutableStateListOf<SavedWorkout>()
    val savedActivities = mutableStateListOf<SavedActivity>()
    val plans = mutableStateListOf<PlannedSession>()
    var weeklyTargets by mutableStateOf(WeeklyTargets())
    val reminders = mutableStateListOf<ReminderRule>()
    val preparationExercises = mutableStateListOf<String>()
    var activeWorkoutPlanId by mutableStateOf("")
    var activeActivityPlanId by mutableStateOf("")
    val sessions = mutableStateListOf(*(if(demo)DemoSessions.map{it.copy(sample=true)} else emptyList()).toTypedArray())
    val favorites = mutableStateListOf("Barbell bench press")
    val owned = mutableStateListOf<String>()
    val wishlist = mutableStateListOf<String>()
    val purchases = mutableStateListOf<CosmeticPurchase>()
    val coinBonuses = mutableStateListOf<CoinBonus>()
    var savingFor by mutableStateOf("")
    val savedOutfits = mutableStateListOf<CharacterAppearance>()
    val workoutExercises = mutableStateListOf(*DemoRoutines.first().exercises.toTypedArray())
    val sets = mutableStateMapOf<String, List<SetRow>>()
    val pendingFormReports = mutableStateListOf<FormReport>()
    fun clearPendingFormReports() {
        pendingFormReports.mapNotNull { it.videoId }.forEach(::deleteFormVideo)
        pendingFormReports.clear()
    }
    fun addFormReport(report: FormReport) {
        val previous = pendingFormReports.find { it.exercise == report.exercise && it.setIndex == report.setIndex }
        previous?.videoId?.let(::deleteFormVideo)
        if (previous != null) pendingFormReports.remove(previous)
        pendingFormReports.add(report)
    }
    fun removeWorkoutSet(name: String, index: Int) {
        sets[name] = rows(name).filterIndexed { i, _ -> i != index }
        val updated = pendingFormReports.mapNotNull { report ->
            when {
                report.exercise != name || report.setIndex < index -> report
                report.setIndex == index -> { report.videoId?.let(::deleteFormVideo); null }
                else -> report.copy(setIndex = report.setIndex - 1)
            }
        }
        pendingFormReports.clear()
        pendingFormReports.addAll(updated)
    }
    val bodyEntries = mutableStateListOf(*(if(demo)listOf("68.5 kg · Today", "68.8 kg · 29 Nov", "69.2 kg · 22 Nov") else emptyList()).toTypedArray())
    val bodyLogs = mutableStateListOf<BodyMeasurementEntry>()
    fun addBodyMeasurement(entry: BodyMeasurementEntry, summaryLabel: String) {
        bodyLogs.add(0, entry)
        bodyEntries.add(0, summaryLabel)
        entry.weightKg?.let { wKg ->
            weight = if (units == "Imperial") number(wKg / 0.45359237) else number(wKg)
        }
        entry.heightCm?.let { hCm ->
            height = if (units == "Imperial") number(hCm / 2.54) else number(hCm)
        }
    }
    fun deleteBodyMeasurement(indexInBodyEntries: Int) {
        if (indexInBodyEntries in bodyEntries.indices) {
            val removedLabel = bodyEntries.removeAt(indexInBodyEntries)
            val logIdx = bodyLogs.indexOfFirst { it.summaryText == removedLabel }
            if (logIdx >= 0) bodyLogs.removeAt(logIdx)
        }
    }
    val photos = mutableStateListOf<String>()
    val progressPhotos = mutableStateMapOf<String, androidx.compose.ui.graphics.ImageBitmap>()
    var shareTemplate by mutableStateOf("Editorial")
    var shareTemplateEnabled by mutableStateOf(true)
    var shareFilter by mutableStateOf("Original")
    var shareRatio by mutableStateOf("Story")
    var shareCharacter by mutableStateOf(false)
    var shareBrand by mutableStateOf(true)
    var shareXp by mutableStateOf(false)
    var shareCalories by mutableStateOf(true)
    var shareWhite by mutableStateOf(true)
    var sharePosition by mutableFloatStateOf(.72f)
    var shareSource by mutableStateOf("Workout")
    var shareSessionId by mutableStateOf("")
    var shareUnits by mutableStateOf("Kilometres")
    var sharePhoto by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    var shareRoute by mutableStateOf<ShareRoute?>(null)
    var shareRouteVisible by mutableStateOf(true)
    var shareLayout by mutableStateOf("Stacked")
    var shareScrim by mutableFloatStateOf(.25f)
    var sharePhotoZoom by mutableFloatStateOf(1f)
    var sharePhotoX by mutableFloatStateOf(0f)
    var sharePhotoY by mutableFloatStateOf(0f)
    var shareAdjustPhoto by mutableStateOf(false)
    val shareHiddenMetrics = mutableStateListOf<String>()
    var photoBackground by mutableStateOf(false)
    // Customizable App-Wide Flex Aesthetic
    var flexAccent by mutableStateOf("Signal")
    var flexSurface by mutableStateOf("Obsidian")
    var flexTitleFont by mutableStateOf("Doto")
    var flexFrameStyle by mutableStateOf("Hardware")
    var flexDotoHeaders by mutableStateOf(true)
    var flexAnatomyFinish by mutableStateOf("Sculpted")
    var flexAnatomyFibers by mutableStateOf(true)
    var flexAnatomyBuild by mutableStateOf("Auto")
    // Customizable Flex Studio Card Aesthetic
    var shareAccent by mutableStateOf("App")
    var shareFont by mutableStateOf("Doto")
    var shareFrame by mutableStateOf("Editorial")
    var shareCardSurface by mutableStateOf("Obsidian")
    var shareBodyMapSide by mutableStateOf("Auto")
    var shareAnatomyStyle by mutableStateOf("App")
    var shareAnatomyBuild by mutableStateOf("App")
    var shareAnatomyFibers by mutableStateOf(true)
    var shareAnatomyScale by mutableStateOf("Standard")
    var shareAnatomyCustomMuscles by mutableStateOf(false)
    val shareCustomPrimaryMuscles = mutableStateListOf<FlexMuscleRegion>()
    val shareCustomSecondaryMuscles = mutableStateListOf<FlexMuscleRegion>()
    var shareShowIdentity by mutableStateOf(true)
    var shareShowDate by mutableStateOf(true)
    var shareShowBreakdown by mutableStateOf(true)
    var shareShowDayCount by mutableStateOf(false)
    var shareShowRankBadge by mutableStateOf(false)
    var shareCustomHeadline by mutableStateOf("")
    var shareCustomCaption by mutableStateOf("")
    var shareOverlayAnchor by mutableStateOf("Left")
    var sharePhotoFlipped by mutableStateOf(false)
    var shareWorkoutPhotoAutoAppliedId by mutableStateOf("")
    val flexSavedPresets = mutableStateListOf<FlexStudioPreset>()

    fun flexThemeStyle(dark: Boolean): TamoFlexStyle = TamoFlexStyle(
        dark = dark,
        accent = FlexAccentPalette.fromId(flexAccent),
        surface = FlexSurfaceFinish.fromId(flexSurface),
        titleFont = FlexTitleFont.fromId(flexTitleFont),
        frameStyle = FlexFrameStyle.fromId(flexFrameStyle),
        dotoHeaders = flexDotoHeaders,
        anatomyFinish = FlexAnatomyFinish.fromId(flexAnatomyFinish),
        anatomyFibers = flexAnatomyFibers,
        anatomyBuild = FlexAnatomyBuild.fromId(flexAnatomyBuild)
    )

    fun effectiveShareAccent(dark: Boolean = true): FlexAccentPalette {
        val raw = if (shareAccent == "App") flexAccent else shareAccent
        return FlexAccentPalette.fromId(raw)
    }

    fun effectiveShareAnatomyFinish(): FlexAnatomyFinish {
        val raw = if (shareAnatomyStyle == "App") flexAnatomyFinish else shareAnatomyStyle
        return FlexAnatomyFinish.fromId(raw)
    }

    fun effectiveShareAnatomyBuild(): FlexAnatomyBuild {
        val raw = if (shareAnatomyBuild == "App") flexAnatomyBuild else shareAnatomyBuild
        return FlexAnatomyBuild.fromId(raw)
    }

    fun toggleCustomFlexMuscle(region: FlexMuscleRegion) {
        shareAnatomyCustomMuscles = true
        when (region) {
            in shareCustomPrimaryMuscles -> {
                shareCustomPrimaryMuscles.remove(region)
                if (region !in shareCustomSecondaryMuscles) shareCustomSecondaryMuscles.add(region)
            }
            in shareCustomSecondaryMuscles -> {
                shareCustomSecondaryMuscles.remove(region)
            }
            else -> {
                shareCustomPrimaryMuscles.add(region)
            }
        }
    }

    fun applyFlexLookToApp() {
        if (shareAccent != "App") {
            flexAccent = FlexAccentPalette.fromId(shareAccent).id
        }
        flexTitleFont = FlexTitleFont.fromId(shareFont).id
        flexFrameStyle = FlexFrameStyle.entries.firstOrNull { it.id.equals(shareFrame, ignoreCase = true) }?.id ?: "Hardware"
        flexSurface = FlexSurfaceFinish.entries.firstOrNull { it.id.equals(shareCardSurface, ignoreCase = true) }?.id ?: flexSurface
        if (shareAnatomyStyle != "App") {
            flexAnatomyFinish = FlexAnatomyFinish.fromId(shareAnatomyStyle).id
        }
        if (shareAnatomyBuild != "App") {
            flexAnatomyBuild = FlexAnatomyBuild.fromId(shareAnatomyBuild).id
        }
        flexAnatomyFibers = shareAnatomyFibers
    }

    fun applyFlexPreset(preset: FlexStudioPreset) {
        shareTemplate = preset.template
        shareLayout = preset.layout
        shareAccent = preset.accent
        shareFont = preset.font
        shareFrame = preset.frame
        shareCardSurface = preset.surface
        shareBodyMapSide = preset.bodyMapSide
        shareAnatomyStyle = preset.anatomyStyle
        shareAnatomyScale = preset.anatomyScale
        shareShowIdentity = preset.showIdentity
        shareShowDate = preset.showDate
        shareShowBreakdown = preset.showBreakdown
        shareShowDayCount = preset.showDayCount
        shareShowRankBadge = preset.showRankBadge
        shareTemplateEnabled = true
        photoBackground = preset.template == "Photo"
    }

    fun saveCurrentFlexPreset(presetName: String): FlexStudioPreset {
        val cleanName = presetName.trim().ifBlank { "Custom Flex ${flexSavedPresets.size + 1}" }.take(28)
        val preset = FlexStudioPreset(
            id = "user_${wallNow()}_${kotlin.random.Random.nextInt(1000, 9999)}",
            name = cleanName,
            template = shareTemplate,
            layout = shareLayout,
            accent = shareAccent,
            font = shareFont,
            frame = shareFrame,
            surface = shareCardSurface,
            bodyMapSide = shareBodyMapSide,
            showIdentity = shareShowIdentity,
            showDate = shareShowDate,
            showBreakdown = shareShowBreakdown,
            showDayCount = shareShowDayCount,
            showRankBadge = shareShowRankBadge,
            builtIn = false,
            anatomyStyle = shareAnatomyStyle,
            anatomyScale = shareAnatomyScale
        )
        flexSavedPresets.removeAll { it.name.equals(cleanName, ignoreCase = true) }
        flexSavedPresets.add(0, preset)
        if (flexSavedPresets.size > 16) {
            flexSavedPresets.subList(16, flexSavedPresets.size).clear()
        }
        return preset
    }

    fun deleteFlexPreset(id: String) {
        flexSavedPresets.removeAll { it.id == id }
    }

    fun prepareFlexShare(source: String, sessionId: String = "", route: ShareRoute? = null) {
        shareSource = source
        shareSessionId = sessionId
        shareCustomHeadline = ""
        shareTemplateEnabled = true
        shareRoute = route
        shareRouteVisible = route != null
        if (route != null && shareLayout == "Stacked") {
            shareLayout = "Grid"
        }
        when (source) {
            "Character" -> {
                shareTemplate = if (sharePhoto != null) "Photo" else "Character"
                shareCharacter = true
            }
            "Rank", "Body Map" -> {
                if (sharePhoto == null) {
                    shareTemplate = if (source == "Rank") "Black + red" else "Editorial"
                }
            }
            "Rest Day" -> {
                if (sharePhoto == null) {
                    shareTemplate = "Minimal"
                    shareLayout = "Stacked"
                    shareBodyMapSide = "Off"
                }
            }
            else -> {
                if (sharePhoto == null && shareTemplate == "Photo") {
                    shareTemplate = "Editorial"
                }
            }
        }
        photoBackground = shareTemplate == "Photo"
    }
    var widgetOrder by mutableStateOf(false)
    val notices = mutableStateListOf(*(if(demo)listOf("Sample · Your weekly recap is ready", "Sample · Three sessions. One strong week.") else emptyList()).toTypedArray())
    val unlockedAchievements = mutableStateMapOf<String, AchievementUnlock>()
    val achievementHistory = mutableStateListOf<AchievementHistoryEntry>()
    val recentAchievementUnlocks = mutableStateListOf<AchievementHistoryEntry>()
    fun quickRoutine():Routine = when(trainingMode) {
            TrainingMode.Gym -> {
                val gymPool = exercises.filter { it.purpose() == ExercisePurpose.Strength && it.matches(TrainingMode.Gym, homeGear, gymGear.toSet()) }
                val allowedDiffs = when (experience) {
                    "Advanced" -> setOf("Advanced", "Intermediate", "Beginner")
                    "Intermediate" -> setOf("Intermediate", "Beginner")
                    else -> setOf("Beginner")
                }
                val picks = listOf("Legs", "Chest", "Back", "Shoulders", "Core").mapNotNull { m ->
                    gymPool.firstOrNull { it.muscle == m && it.equipment != "Bodyweight" && it.difficulty in allowedDiffs }
                        ?: gymPool.firstOrNull { it.muscle == m && it.equipment != "Bodyweight" }
                        ?: gymPool.firstOrNull { it.muscle == m }
                }.distinctBy { it.name }.ifEmpty { listOf(gymPool.firstOrNull() ?: exercises.first()) }
                Routine("Quick Gym Session","Your gym setup",preferredMinutes.coerceIn(15, 60),picks.map { it.name },difficulty=experience,setCount=3,repetitions=10,rest=restSeconds)
            }
            TrainingMode.Home -> DemoRoutines.first { it.name==when(homeGear){"Dumbbells"->"Home Dumbbells";"Resistance bands"->"Home Resistance Bands";"Sliders"->"Home Hamstrings / Sliders";"Bench + dumbbells"->"Chest / Incline Dumbbells";"Bar + bands"->"Pull-up Preparation";"Kettlebell"->"Home Kettlebell & Core";"Jump rope"->"Jump Rope Conditioning";"Ab wheel"->"Ab Wheel & Core";else->"Home Foundations"} }
            TrainingMode.Calisthenics -> DemoRoutines.first { it.name=="Calisthenics Foundations" }
        }
    fun startWorkout(routine: Routine?,warmups:List<String> = emptyList(),cooldowns:List<String> = emptyList(),planId:String="",sessionExercises:List<String>?=null) {
        val selected=routine ?: quickRoutine()
        repeatWorkoutId=""
        preparationExercises.clear();preparationExercises.addAll((warmups+cooldowns).filter{name->exercises.any{it.name==name&&it.purpose()!=ExercisePurpose.Strength}})
        activeWorkoutPlanId=planId
        workoutName = selected.name
        activeRoutine=selected
        activeRestSeconds=selected.rest
        sessionSetCount=selected.setCount
        sessionReps=if(routine==null)null else selected.repetitions.toString()
        workoutExercises.clear(); workoutExercises.addAll((warmups.filter{it in preparationExercises}+(sessionExercises ?: selected.exercises)+cooldowns.filter{it in preparationExercises}).distinct())
        clearPendingFormReports()
        sets.clear();workoutNotes=""; sessionSeconds = 0; sessionPaused = false; workoutSaved = false;workoutActive=true;workoutClock.start();stopRest()
    }
    /** Add a movement to this session without changing the routine or existing sets. */
    fun addWorkoutExercise(name: String): Boolean {
        if (!workoutActive || workoutSaved || name in workoutExercises || exercises.none { it.name == name }) return false
        workoutExercises.add(name)
        sets[name] = initialWorkoutRows(name)
        return true
    }

    fun rows(exercise: String): List<SetRow> = sets.getOrPut(exercise) { initialWorkoutRows(exercise) }

    private fun initialWorkoutRows(name: String, count: Int? = null): List<SetRow> {
        val exercise = exercises.find { it.name == name }
        val prep = name in preparationExercises
        val prescription = exercise?.let {
            if (prep) Prescription(1, it.reps.toIntOrNull() ?: 20, 30, it.tracking().timed())
            else activeRoutine?.prescription(it)
        }
        val approvedLoadKg = if (!prep && exercise?.tracking()?.loaded() == true) coachRecommendedLoadsKg[name] else null
        val approvedKgText = approvedLoadKg?.let { kgVal ->
            val r = (kgVal * 10.0).roundToInt() / 10.0
            if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()
        }
        val default = SetRow(
            kg = approvedKgText ?: if (guidedView && exercise?.tracking()?.loaded() == true) "" else exercise?.weight ?: "0",
            reps = prescription?.reps?.toString()
                ?: if (exercise?.tracking()?.timed() == true) exercise.reps else sessionReps ?: exercise?.reps ?: "10",
            kind = if (exercise?.purpose() == ExercisePurpose.WarmUp) SetKind.WarmUp else SetKind.Working,
        )
        val recorded = exercise?.let { repeatSource()?.sets?.get(name)?.filter { row -> row.done && row.validFor(it) } }.orEmpty()
        val repeated = recorded.mapIndexed { index, row -> (row.workoutIndex ?: index) to row }.toMap()
        val defaultCount = if (activeRoutine?.focus == "Last workout" && repeated.isNotEmpty()) 0
            else count ?: prescription?.sets ?: sessionSetCount
        val defaults = List(maxOf(defaultCount, (repeated.keys.maxOrNull() ?: -1) + 1)) { default }
        if (repeatWorkoutId.isNotEmpty()) return defaults.mapIndexed { index, row ->
            repeated[index]?.copy(done = false, workoutIndex = null) ?: row
        }
        if (exercise == null || prep || !(guidedView || prefillPrevious || experience != "Beginner")) return defaults
        return defaults.zip(previousSetsForRows(exercise, defaults)) { row, previous ->
            val base = previous?.copy(done = false, workoutIndex = null) ?: row
            if (approvedKgText != null && base.kind == SetKind.Working) base.copy(kg = approvedKgText) else base
        }
    }
    internal fun beginnerStarterKg(exercise: Exercise): String {
        val raw = exercise.weight.toDoubleOrNull() ?: 0.0
        if (raw <= 0.0) return exercise.weight
        return when (exercise.equipment) {
            "Barbell" -> "20"
            "EZ-bar" -> "10"
            "Dumbbells" -> number((kotlin.math.round((raw * 0.6).coerceAtLeast(2.0) * 2.0) / 2.0))
            else -> number((kotlin.math.round((raw * 0.7).coerceAtLeast(5.0) * 2.0) / 2.0))
        }
    }
    fun detectPersonalRecords(saved: SavedWorkout? = null): List<Pair<String, String>> {
        val current = saved?.sets ?: workoutExercises.associateWith { sets[it].orEmpty() }
        val prs = mutableListOf<Pair<String, String>>()
        for ((name, rows) in current) {
            val e = exercises.find { it.name == name } ?: continue
            val working = rows.filter { it.done && it.kind != SetKind.WarmUp && it.validFor(e) }
            if (working.isEmpty()) continue
            val priorWorking = savedWorkouts.flatMap { w ->
                if (w.id == saved?.id) emptyList()
                else w.sets[name].orEmpty().filter { it.done && it.kind != SetKind.WarmUp && it.validFor(e) }
            }
            if (priorWorking.isEmpty()) continue
            if (e.tracking() == SetTracking.LoadAndReps) {
                val priorBestKg = priorWorking.maxOfOrNull { it.kg.toDoubleOrNull() ?: 0.0 } ?: 0.0
                val currentBestKg = working.maxOfOrNull { it.kg.toDoubleOrNull() ?: 0.0 } ?: 0.0
                val priorBestE1rm = priorWorking.mapNotNull { it.estimated1RmKg() }.maxOrNull() ?: 0.0
                val currentBestE1rm = working.mapNotNull { it.estimated1RmKg() }.maxOrNull() ?: 0.0
                val repPrSet = working.filter { r ->
                    val kg = r.kg.toDoubleOrNull() ?: 0.0
                    val reps = r.reps.toIntOrNull() ?: 0
                    val priorAtOrAbove = priorWorking.filter { (it.kg.toDoubleOrNull() ?: 0.0) >= kg - 1e-6 }.maxOfOrNull { it.reps.toIntOrNull() ?: 0 } ?: 0
                    priorAtOrAbove > 0 && reps > priorAtOrAbove
                }.maxByOrNull { it.estimated1RmKg() ?: 0.0 }
                when {
                    priorBestKg > 0.0 && currentBestKg > priorBestKg ->
                        prs += e.displayName() to "${formatLoadWithUnit(currentBestKg, weightUnit)} PR"
                    repPrSet != null -> {
                        val kg = repPrSet.kg.toDoubleOrNull() ?: 0.0
                        prs += e.displayName() to "${formatLoadWithUnit(kg, weightUnit)} × ${repPrSet.reps} Rep PR"
                    }
                    priorBestE1rm > 0.0 && currentBestE1rm > priorBestE1rm + 0.2 ->
                        prs += e.displayName() to "Est. 1RM ${formatLoadWithUnit(currentBestE1rm, weightUnit)} PR"
                }
            } else if (e.tracking() == SetTracking.LoadAndSeconds) {
                val priorBestKg = priorWorking.maxOfOrNull { it.kg.toDoubleOrNull() ?: 0.0 } ?: 0.0
                val currentBestKg = working.maxOfOrNull { it.kg.toDoubleOrNull() ?: 0.0 } ?: 0.0
                val priorBestSec = priorWorking.maxOfOrNull { it.reps.toIntOrNull() ?: 0 } ?: 0
                val currentBestSec = working.maxOfOrNull { it.reps.toIntOrNull() ?: 0 } ?: 0
                val priorBestWork = priorWorking.maxOfOrNull { (it.kg.toDoubleOrNull() ?: 0.0) * (it.reps.toIntOrNull() ?: 0) } ?: 0.0
                val currentBestWork = working.maxOfOrNull { (it.kg.toDoubleOrNull() ?: 0.0) * (it.reps.toIntOrNull() ?: 0) } ?: 0.0
                when {
                    priorBestKg > 0.0 && currentBestKg > priorBestKg ->
                        prs += e.displayName() to "${formatLoadWithUnit(currentBestKg, weightUnit)} PR"
                    priorBestWork > 0.0 && currentBestWork > priorBestWork + 1.0 ->
                        prs += e.displayName() to "${formatLoadWithUnit(currentBestKg, weightUnit)} · $currentBestSec sec PR"
                    priorBestSec > 0 && currentBestSec > priorBestSec ->
                        prs += e.displayName() to "$currentBestSec sec PR"
                }
            } else {
                val priorBestReps = priorWorking.maxOfOrNull { it.reps.toIntOrNull() ?: 0 } ?: 0
                val currentBestReps = working.maxOfOrNull { it.reps.toIntOrNull() ?: 0 } ?: 0
                if (priorBestReps > 0 && currentBestReps > priorBestReps) {
                    val unit = if (e.tracking().timed()) "sec" else "reps"
                    prs += e.displayName() to "$currentBestReps $unit PR"
                }
            }
        }
        return prs
    }
    fun hasRoutineChanges(): Boolean {
        val base = activeRoutine ?: return false
        val currentStrength = workoutExercises.filter { it !in preparationExercises }
        return currentStrength.isNotEmpty() && currentStrength != base.exercises
    }
    fun saveWorkoutOrderToRoutine(): Boolean {
        val base = activeRoutine ?: return false
        val currentStrength = workoutExercises.filter { it !in preparationExercises }
        if (currentStrength.isEmpty()) return false
        val updated = base.copy(exercises = currentStrength)
        val idx = routines.indexOfFirst { it.name == base.name }
        if (idx >= 0) routines[idx] = updated else routines.add(0, updated)
        activeRoutine = updated
        return true
    }
    fun changeSet(exercise: String, index: Int, change: (SetRow) -> SetRow) {
        sets[exercise] = rows(exercise).mapIndexed { i,s -> if (i == index) change(s) else s }
    }
    fun replaceRoutineExercise(routine: Routine, index: Int, newExerciseName: String): Routine? {
        if (index !in routine.exercises.indices) return null
        if (exercises.none { it.name == newExerciseName }) return null
        val updatedExercises = routine.exercises.toMutableList().apply { this[index] = newExerciseName }
        val updated = routine.copy(exercises = updatedExercises)
        val existingIdx = routines.indexOfFirst { it.name == routine.name }
        if (existingIdx >= 0) routines[existingIdx] = updated else routines.add(0, updated)
        return updated
    }
    fun toggleRoutineExercise(routine: Routine, exerciseName: String): Pair<Routine, Boolean>? {
        if (exercises.none { it.name == exerciseName }) return null
        val exists = exerciseName in routine.exercises
        if (exists && routine.exercises.size <= 1) return null
        val updatedExercises = if (exists) routine.exercises - exerciseName else routine.exercises + exerciseName
        val updated = routine.copy(exercises = updatedExercises)
        val existingIdx = routines.indexOfFirst { it.name == routine.name }
        if (existingIdx >= 0) routines[existingIdx] = updated else routines.add(0, updated)
        return updated to !exists
    }
    fun editRoutineFromTemplate(
        template: Routine,
        warmups: List<String> = emptyList(),
        cooldowns: List<String> = emptyList()
    ) {
        val base = "My ${template.name}"
        var candidate = base
        var suffix = 2
        val taken = (routines + DemoRoutines).map { it.name.lowercase() }.toSet()
        while (candidate.lowercase() in taken) {
            candidate = "$base $suffix"
            suffix++
        }
        routineDraft = RoutineDraft(template)
        routineName = candidate
        routineExercises.clear()
        routineExercises.addAll((warmups + template.exercises + cooldowns).distinct())
    }
    fun resetRoutineToDefault(routineName: String): Boolean {
        if (DemoRoutines.none { it.name == routineName }) return false
        return routines.removeAll { it.name == routineName }
    }
    fun autoSwapMissingExercises(routine: Routine, saveToRoutine: Boolean = true): Pair<Routine, List<Pair<String, String>>> {
        val currentList = routine.exercises.toMutableList()
        val swaps = mutableListOf<Pair<String, String>>()
        val gymSet = trainingEquipment()
        for (i in currentList.indices) {
            val oldName = currentList[i]
            val ex = exercises.find { it.name == oldName } ?: continue
            if (!ex.matches(trainingMode, homeGear, gymSet)) {
                val alt = suggestedAlternativesFor(
                    target = ex,
                    allExercises = exercises,
                    mode = trainingMode,
                    homeGear = homeGear,
                    gymGear = gymSet,
                    excludeNames = currentList.toSet(),
                    requireEquivalent = true,
                    limit = 1
                ).firstOrNull() ?: continue
                currentList[i] = alt.name
                swaps.add(oldName to alt.name)
            }
        }
        if (swaps.isEmpty()) return routine to emptyList()
        val updated = routine.copy(exercises = currentList)
        if (saveToRoutine) {
            val existingIdx = routines.indexOfFirst { it.name == routine.name }
            if (existingIdx >= 0) routines[existingIdx] = updated else routines.add(0, updated)
        }
        return updated to swaps
    }
    fun swapWorkoutExercise(index: Int, newExerciseName: String): Boolean {
        if (index !in workoutExercises.indices) return false
        val oldName = workoutExercises[index]
        if (oldName == newExerciseName || newExerciseName in workoutExercises) return false
        val newEx = exercises.find { it.name == newExerciseName } ?: return false
        val count = (sets[oldName]?.size ?: rows(oldName).size).coerceAtLeast(1)
        val wasPrep = preparationExercises.remove(oldName)
        if (wasPrep && (newEx.purpose() == ExercisePurpose.WarmUp || newEx.purpose() == ExercisePurpose.Cooldown)) preparationExercises.add(newExerciseName)
        workoutExercises[index] = newExerciseName
        sets.remove(oldName)
        sets[newExerciseName] = initialWorkoutRows(newExerciseName, count)
        return true
    }
    val completedSets get() = sets.entries.sumOf{(name,rows)->rows.count{it.done&&it.validFor(exercises.find{e->e.name==name})}}
    val weightedSession get() = workoutExercises.any { name -> exercises.find{it.name==name}?.tracking()==SetTracking.LoadAndReps }
    val timedSession get() = workoutExercises.isNotEmpty() && workoutExercises.all { name -> exercises.find{it.name==name}?.tracking()?.timed()==true }
    val completedHoldSeconds get() = sets.entries.sumOf { (name,rows) ->
        val e=exercises.find{it.name==name};if(e?.tracking()?.timed()==true)rows.filter{it.done&&it.validFor(e)}.sumOf{(it.reps.toIntOrNull()?:0)*if(e.unilateral())2 else 1} else 0
    }
    val completedRepetitions get() = sets.entries.sumOf { (name,rows) ->
        val e=exercises.find{it.name==name};if(e?.tracking()?.timed()==true)0 else rows.filter{it.done&&it.validFor(e)}.sumOf{(it.reps.toIntOrNull()?:0)*if(e?.unilateral()==true)2 else 1}
    }
    val volumeExact get()=workoutVolume(sets.toMap(),exercises)
    val volume get()=volumeExact.toInt()
    val activityHikeMeta = mutableStateMapOf<String, HikeTelemetryMeta>()
    val workoutPhotoMap = mutableStateMapOf<String, List<String>>()
    val pendingWorkoutPhotoLabels = mutableStateListOf<String>()

    fun attachWorkoutPhotoLabel(workoutId: String, label: String) {
        if (workoutId.isBlank() || label.isBlank()) return
        val cur = workoutPhotoMap[workoutId].orEmpty()
        if (label !in cur) workoutPhotoMap[workoutId] = cur + label
    }

    fun removeWorkoutPhotoLabel(workoutId: String, label: String) {
        val cur = workoutPhotoMap[workoutId].orEmpty()
        if (label in cur) {
            val next = cur - label
            if (next.isEmpty()) workoutPhotoMap.remove(workoutId) else workoutPhotoMap[workoutId] = next
        }
    }

    val workoutReward get()=if(workoutSaved)0 else (completedSets*5).coerceAtMost(50)
    fun saveWorkout():Boolean {
        if(workoutSaved||completedSets==0)return false
        pauseWorkout(true)
        val id=kotlin.random.Random.nextLong().toString(16)
        val nowTs=wallNow()
        val reward=workoutReward
        val recorded = workoutExercises.associateWith { name ->
            val exercise = exercises.find { it.name == name }
            sets[name].orEmpty().mapIndexedNotNull { index, row ->
                row.takeIf { it.done && it.validFor(exercise) }?.copy(workoutIndex = index)
            }
        }.filterValues { it.isNotEmpty() }
        val reports = pendingFormReports.filter { report ->
            recorded[report.exercise]?.any { it.workoutIndex == report.setIndex } == true
        }
        pendingFormReports.filter { it !in reports }.mapNotNull { it.videoId }.forEach(::deleteFormVideo)
        savedWorkouts.add(0,SavedWorkout(workoutName,sessionSeconds,workoutNotes,recorded,id,nowTs,volumeExact,reward,reports))
        pendingFormReports.clear()
        if (pendingWorkoutPhotoLabels.isNotEmpty()) {
            workoutPhotoMap[id] = pendingWorkoutPhotoLabels.distinct()
            pendingWorkoutPhotoLabels.clear()
        }
        val displayVol = "${formatVolume(volumeExact, weightUnit)} ${normalizeWeightUnit(weightUnit)}"
        sessions.add(0,Session(workoutName,"Workout",trainingTimestamp(),if(weightedSession&&volume>0)displayVol else if(timedSession)"$completedHoldSeconds sec" else "$completedRepetitions reps","${clock(sessionSeconds)} · $completedSets sets",id))
        linkPlan(activeWorkoutPlanId,id);empty=false;earn(reward);coins+=reward/5;workoutSaved=true;workoutActive=false;stopRest();grantTrainingBonuses(id);evaluateAchievements(id, nowTs);return true
    }
    fun discardWorkout(){workoutClock.pause();stopRest();clearPendingFormReports();sets.clear();workoutExercises.clear();workoutNotes="";pendingWorkoutPhotoLabels.clear();sessionSeconds=0;sessionPaused=true;workoutSaved=true;workoutActive=false}
    fun pauseWorkout(paused:Boolean){if(paused)workoutClock.pause() else workoutClock.resume();sessionSeconds=workoutClock.seconds;sessionPaused=paused}
    fun startActivity(type:String=activityType,planId:String="",useGps:Boolean=true){activitySessionToken++;activeActivityPlanId=planId;activityType=type;activityUsesGps=useGps;activityMetric="";activityNotes="";activitySeconds=0;activityPaused=false;activitySaved=false;activityActive=true;activityClock.start(if(countdown)3 else 0);activityCountdown=activityClock.countdown}
    fun pauseActivity(paused:Boolean){if(paused)activityClock.pause() else activityClock.resume();activitySeconds=activityClock.seconds;activityPaused=paused}
    fun discardActivity(){activitySessionToken++;activityClock.pause();activityActive=false;activitySaved=true;activityPaused=true;activitySeconds=0;activityMetric="";activityNotes=""}
    fun saveActivity(type:String=activityType,duration:Int=activitySeconds,metricText:String=activityMetric,notes:String=activityNotes,timestamp:Long=wallNow(),fromTimer:Boolean=true,entryId:String?=null,planId:String?=null,routePoints:List<ShareRoutePoint> = emptyList(),hikeMeta:HikeTelemetryMeta? = null):Boolean {
        val definition=ActivityDefinitions.find{it.name==type}?:return false
        if(duration !in 1..604800|| (metricText.isNotBlank()&&definition.metric!=ActivityMetric.Time&&definition.parseMetric(metricText)==null))return false
        if((fromTimer&&activitySaved)||(entryId!=null&&savedActivities.any{it.id==entryId}))return false
        val value=definition.parseMetric(metricText)
        val reward=if(duration<60)0 else (duration/60).coerceIn(1,30)
        val id=entryId?:kotlin.random.Random.nextLong().toString(16)
        val savedAct = SavedActivity(id,type,duration,value,notes,timestamp,reward,routePoints.toList())
        savedActivities.add(0, savedAct)
        val resolvedHikeMeta = if (type == "Hiking") {
            hikeMeta ?: filterElevationTrack(routePoints, durationSec = duration)?.let {
                HikeTelemetryMeta(
                    elevationGainM = it.cumulativeGainM,
                    elevationLossM = it.cumulativeLossM,
                    minAltitudeM = it.minAltitudeM,
                    maxAltitudeM = it.maxAltitudeM,
                    avgGradientPct = it.avgGradientPct,
                    maxGradientPct = it.maxGradientPct,
                    verticalAscentMph = it.verticalAscentMph,
                    altitudeSource = it.source,
                    elevationQuality = it.quality
                )
            }
        } else hikeMeta
        if (resolvedHikeMeta != null) {
            activityHikeMeta[id] = resolvedHikeMeta
        }
        val detailSuffix = when {
            type == "Hiking" && resolvedHikeMeta != null && resolvedHikeMeta.elevationGainM >= 1.0 ->
                "+${resolvedHikeMeta.elevationGainM.roundToInt()} m climb · ${if(routePoints.size>=2) "${routePoints.size} pts" else "route"}"
            routePoints.size>=2 -> "GPS route (${routePoints.size} pts)"
            else -> "entered metrics"
        }
        val dateLabel = if (fromTimer) trainingTimestamp() else "${localDay(timestamp)} · ${localTime(timestamp)}"
        val newSession = Session(type,type,dateLabel,if(value!=null)definition.metricText(value) else clock(duration),"${clock(duration)} · ${if(fromTimer)"Timed" else "Manual"} · $detailSuffix",id)
        val tsLookup = (savedWorkouts.associate { it.id to it.timestamp } + savedActivities.associate { it.id to it.timestamp })
        val insertIdx = if (fromTimer) 0 else sessions.indexOfFirst { !it.sample && (tsLookup[it.id] ?: Long.MAX_VALUE) <= timestamp }.let { if (it < 0) sessions.indexOfLast { !it.sample }.let { last -> if (last < 0) 0 else last + 1 } else it }
        sessions.add(insertIdx, newSession)
        if(planId!=null)linkPlan(planId,id);empty=false;earn(reward);coins+=reward/5;if(fromTimer){linkPlan(activeActivityPlanId,id);activitySaved=true;activityActive=false;activityClock.pause();activitySessionToken++};grantTrainingBonuses(id);evaluateAchievements(id, timestamp);return true
    }
    fun refreshClocks(){
        if(workoutActive){sessionSeconds=workoutClock.seconds}
        if(activityActive){activitySeconds=activityClock.seconds;activityCountdown=activityClock.countdown}
        if(restStarted&&!restPaused){
            val wasRemaining = restRemaining
            restRemaining=(restDuration-restClock.seconds).coerceAtLeast(0)
            if(restRemaining==0){
                restClock.pause();restPaused=true;restEndsAt=0L
                if(wasRemaining>0){restFinishedSignal++}
            }
        }
    }
    fun restoreClocks() {
        activeRoutine = (routines + DemoRoutines).find { it.name == workoutName }
        workoutClock.restore(sessionSeconds)
        activityClock.restore(activitySeconds)
        sessionPaused = true
        activityPaused = true
        if (!restStarted) {
            stopRest()
            return
        }
        if (!restPaused && restEndsAt > 0L) {
            restRemaining = ((restEndsAt - wallNow()).coerceIn(0L, restDuration * 1000L) + 999L)
                .div(1000L).toInt()
        }
        restClock.restore((restDuration - restRemaining).coerceAtLeast(0))
        if (restPaused || restEndsAt == 0L || restRemaining == 0) {
            restPaused = true
            restEndsAt = 0L
        } else {
            restClock.resume()
        }
    }
    fun restFor(name:String)=if(name in preparationExercises)30 else exercises.find{it.name==name}?.let{activeRoutine?.prescription(it)?.rest}?:activeRestSeconds

    fun startRest(seconds: Int = activeRestSeconds) {
        restDuration = seconds.coerceIn(0, 3600)
        restRemaining = restDuration
        restStarted = true
        restPaused = restRemaining == 0
        restEndsAt = if (restPaused) 0L else wallNow() + restRemaining * 1000L
        restClock.start()
        if (restPaused) restClock.pause()
    }

    fun pauseRest(paused: Boolean) {
        if (!restStarted || paused == restPaused || (!paused && restRemaining == 0)) return
        if (paused) {
            restClock.pause()
            restRemaining = (restDuration - restClock.seconds).coerceAtLeast(0)
            restEndsAt = 0L
        } else {
            restEndsAt = wallNow() + restRemaining * 1000L
            restClock.resume()
        }
        restPaused = paused
    }

    fun adjustRest(seconds: Int) {
        val wasZero = restRemaining == 0 && restPaused
        val elapsed = restClock.seconds
        val next = (restDuration + seconds).coerceIn(elapsed, elapsed + 3600)
        if (!restPaused) restEndsAt += (next - restDuration) * 1000L
        restDuration = next
        restRemaining = restDuration - elapsed
        if (restRemaining == 0) {
            restClock.pause()
            restPaused = true
            restEndsAt = 0L
        } else if (wasZero && seconds > 0) {
            restPaused = false
            restEndsAt = wallNow() + restRemaining * 1000L
            restClock.resume()
        }
    }

    fun stopRest() {
        restClock.restore(0)
        restStarted = false
        restPaused = true
        restRemaining = 0
        restEndsAt = 0L
    }
    val xpTarget get() = companionXpForLevel(level)
    fun earn(amount: Int) {
        if (amount <= 0) return
        xp += amount
        while (xp >= xpTarget) { xp -= xpTarget; level++; coins += 100 }
        if (!evaluatingAchievements && level >= 10 && "dev_level_ten" !in unlockedAchievements) {
            evaluateAchievements("level-$level", wallNow())
        }
    }
    val totalStatPointsEarned get() = (level - 1).coerceAtLeast(0) * 3
    val spentStatPoints get() = companionStats.spent()
    val unspentStatPoints get() = (totalStatPointsEarned - spentStatPoints).coerceAtLeast(0)
    fun allocateStat(stat: CompanionStat): Boolean {
        if (unspentStatPoints <= 0) return false
        companionStats = companionStats.increment(stat)
        return true
    }
    fun resetCompanionStats() {
        companionStats = CompanionStats()
    }
    fun bodyWeightKg(): Double {
        val raw = weight.toDoubleOrNull() ?: return 70.0
        val kg = if (units == "Imperial") raw * 0.45359237 else raw
        return kg.takeIf { it.isFinite() && it in 30.0..250.0 } ?: 70.0
    }
    fun estimatedKcal(period: String, stepsToday: Int = 0): Int {
        val kg = bodyWeightKg()
        val wKcal = periodWorkouts(period).sumOf { it.estimatedKcal(kg) }
        val aKcal = periodActivities(period).sumOf { it.estimatedKcal(kg) }
        val stepKcal = if (period in listOf("Day", "Week", "Month", "Year", "Lifetime")) (stepsToday.coerceAtLeast(0) * 0.04).toInt() else 0
        return wKcal + aKcal + stepKcal
    }
    fun updateUnits(value: String) {
        if(value==units) return
        val metric=value=="Metric"
        fun number(v: Double): String = (kotlin.math.round(v*10.0)/10.0).toString()
        weight.toDoubleOrNull()?.let { weight=number(if(metric)it/2.20462 else it*2.20462) }
        targetWeight.toDoubleOrNull()?.let { targetWeight=number(if(metric)it/2.20462 else it*2.20462) }
        height.toDoubleOrNull()?.let { height=number(if(metric)it*2.54 else it/2.54) }
        units=value
        if (!metric) weightUnit = "lb"
        shareUnits=if(metric)"Kilometres" else "Miles"
    }
    fun useProfileEquipment() {
        trainingMode=if("Full gym access" in equipment)TrainingMode.Gym else TrainingMode.Home
        homeGear=when {"Dumbbells" in equipment->"Dumbbells";"Resistance bands" in equipment->"Resistance bands";else->"No equipment"}
    }
    fun updateGender(value: String) {
        val changed = !gender.equals(value, ignoreCase = true)
        gender = value
        if (changed) {
            exerciseAthlete = defaultExerciseAthleteFor(value, appearance.type)
            exerciseAthleteCustom = false
        }
    }
    fun selectExerciseAthlete(variant: ExerciseAthleteVariant) {
        exerciseAthlete = variant
        exerciseAthleteCustom = true
    }
    fun beginRerunSetup() {
        setupSnapshot = SetupSnapshot(
            name = name, age = age, height = height, weight = weight, targetWeight = targetWeight,
            gender = gender, exerciseAthlete = exerciseAthlete, exerciseAthleteCustom = exerciseAthleteCustom,
            units = units, experience = experience, activityLevel = activityLevel,
            characterName = characterName, guidedView = guidedView, preferredMinutes = preferredMinutes,
            trainingMode = trainingMode, homeGear = homeGear, gymGear = gymGear.toList(),
            goals = goals.toList(), equipment = equipment.toList(), workoutTypes = workoutTypes.toList(),
            restDays = restDays.toList(), setupWeekAssignments = setupWeekAssignments.toMap(),
            weeklyTargets = weeklyTargets, appearance = appearance,
            theme = theme, showCharacter = showCharacter, dailyStepGoal = dailyStepGoal,
            reminders = reminders.toList(), plans = plans.toList(), routines = routines.toList()
        )
        rerunSetup = true
        onboardingStep = Route.Personal.name
    }
    fun cancelRerunSetup() {
        setupSnapshot?.let { snap ->
            name = snap.name; age = snap.age; height = snap.height; weight = snap.weight
            targetWeight = snap.targetWeight; gender = snap.gender
            exerciseAthlete = snap.exerciseAthlete; exerciseAthleteCustom = snap.exerciseAthleteCustom
            units = snap.units
            experience = snap.experience; activityLevel = snap.activityLevel
            characterName = snap.characterName; guidedView = snap.guidedView
            preferredMinutes = snap.preferredMinutes; trainingMode = snap.trainingMode
            homeGear = snap.homeGear
            gymGear.clear(); gymGear.addAll(snap.gymGear)
            goals.clear(); goals.addAll(snap.goals)
            equipment.clear(); equipment.addAll(snap.equipment)
            workoutTypes.clear(); workoutTypes.addAll(snap.workoutTypes)
            restDays.clear(); restDays.addAll(snap.restDays)
            setupWeekAssignments.clear(); setupWeekAssignments.putAll(snap.setupWeekAssignments)
            weeklyTargets = snap.weeklyTargets
            appearance = sanitizeOwnedLook(snap.appearance)
            theme = snap.theme; showCharacter = snap.showCharacter
            dailyStepGoal = snap.dailyStepGoal
            reminders.clear(); reminders.addAll(snap.reminders)
            plans.clear(); plans.addAll(snap.plans)
            routines.clear(); routines.addAll(snap.routines)
        }
        setupSnapshot = null
        rerunSetup = false
        onboardingStep = ""
    }
    fun finishOnboarding() {
        appearance = sanitizeOwnedLook(appearance)
        val shouldGeneratePlan = !setupCompleted || rerunSetup || plans.none { it.kind == PlanKind.Workout }
        val wasCompleted = setupCompleted
        val wasFreshProfile = !wasCompleted && !rerunSetup && level == 1 && xp == 0 && savedWorkouts.isEmpty() && savedActivities.isEmpty()
        setupSnapshot = null
        rerunSetup = false
        onboarding = false
        setupCompleted = true
        onboardingStep = ""
        if (shouldGeneratePlan) {
            ensurePersonalizedWeekPlan()
            setupWeekAssignments.clear()
        }
        evaluateAchievements("onboarding", wallNow(), silent = !wasFreshProfile, awardXp = wasFreshProfile)
    }
    fun splashDestinationStack(): List<Route> {
        if (!onboarding && !rerunSetup) return listOf(Route.Home)
        val normalizedStep = if (onboardingStep == Route.Experience.name) Route.Goals.name else onboardingStep
        val resumeOrder = listOf(Route.Personal, Route.Goals, Route.Equipment, Route.Character, Route.OnboardingPrefs, Route.Ready)
        val idx = resumeOrder.indexOfFirst { it.name == normalizedStep }
        return if (idx >= 0) listOf(Route.Welcome) + resumeOrder.take(idx + 1) else listOf(Route.Welcome)
    }

    companion object {
        /**
         * Progressive Companion XP threshold from [level] to `[level] + 1`:
         * - Lv 1 → 2: 500 XP
         * - Lv 2 → 3: 1,000 XP
         * - Lv 3 → 4: 1,600 XP
         * - Lv 4 → 5: 2,300 XP
         * Each subsequent level increases the XP requirement by an extra `+100`
         * (`+500`, `+600`, `+700`, `+800`, ...) so leveling takes sustained training.
         */
        fun companionXpForLevel(level: Int): Int {
            val safe = level.coerceAtLeast(1)
            val k = safe - 1
            return 500 + k * 450 + k * k * 50
        }
    }
}
private data class SetupSnapshot(
    val name: String, val age: String, val height: String, val weight: String, val targetWeight: String,
    val gender: String, val exerciseAthlete: ExerciseAthleteVariant, val exerciseAthleteCustom: Boolean,
    val units: String, val experience: String, val activityLevel: String,
    val characterName: String, val guidedView: Boolean, val preferredMinutes: Int,
    val trainingMode: TrainingMode, val homeGear: String, val gymGear: List<String>,
    val goals: List<String>, val equipment: List<String>, val workoutTypes: List<String>,
    val restDays: List<Int>, val setupWeekAssignments: Map<Int, String>,
    val weeklyTargets: WeeklyTargets, val appearance: CharacterAppearance,
    val theme: String, val showCharacter: Boolean, val dailyStepGoal: Int,
    val reminders: List<ReminderRule>,
    val plans: List<PlannedSession>,
    val routines: List<Routine>
)
enum class CompanionStat(val label: String, val detail: String) {
    Strength("Strength", "Power & heavy lifting"),
    Agility("Agility", "Balance, control & mobility"),
    Speed("Speed", "Pace & explosive output"),
    Health("Health", "Vitality & recovery")
}
data class CompanionStats(val strength: Int = 5, val agility: Int = 5, val speed: Int = 5, val health: Int = 5) {
    fun value(stat: CompanionStat): Int = when (stat) {
        CompanionStat.Strength -> strength
        CompanionStat.Agility -> agility
        CompanionStat.Speed -> speed
        CompanionStat.Health -> health
    }
    fun increment(stat: CompanionStat): CompanionStats = when (stat) {
        CompanionStat.Strength -> copy(strength = strength + 1)
        CompanionStat.Agility -> copy(agility = agility + 1)
        CompanionStat.Speed -> copy(speed = speed + 1)
        CompanionStat.Health -> copy(health = health + 1)
    }
    fun spent(): Int = (strength - 5) + (agility - 5) + (speed - 5) + (health - 5)
    fun valid(level: Int): Boolean = strength >= 5 && agility >= 5 && speed >= 5 && health >= 5 && spent() <= (level - 1).coerceAtLeast(0) * 3
}
fun activityMet(type: String): Double = when (type) {
    "Running" -> 9.8
    "Jogging" -> 7.0
    "Cycling" -> 7.5
    "Walking" -> 3.5
    "Hiking" -> 6.0
    "Treadmill" -> 7.5
    "Indoor cardio" -> 6.5
    "Jump rope" -> 10.0
    "Swimming" -> 7.0
    "Indoor cycling" -> 6.8
    "Yoga" -> 2.8
    else -> 4.5
}
fun SavedWorkout.estimatedKcal(weightKg: Double): Int {
    val met = if (volumeKg > 0.0) 5.5 else 4.5
    return ((met * 3.5 * weightKg / 200.0) * (duration.coerceAtLeast(0) / 60.0)).toInt()
}
fun SavedActivity.estimatedKcal(weightKg: Double): Int = estimatedKcal(weightKg, null)
fun SavedActivity.estimatedKcal(weightKg: Double, hikeMeta: HikeTelemetryMeta?): Int {
    if (type == "Hiking") {
        val dist = routePoints.takeIf { it.size >= 2 }?.let { routeDistanceKm(it) } ?: (distanceKm() ?: 0.0)
        val gain = hikeMeta?.elevationGainM ?: filterElevationTrack(routePoints, duration)?.cumulativeGainM ?: 0.0
        return estimateHikingKcal(duration, dist, gain, weightKg)
    }
    val met = activityMet(type)
    return ((met * 3.5 * weightKg / 200.0) * (duration.coerceAtLeast(0) / 60.0)).toInt()
}
data class BodyMeasurementEntry(
    val id: String = kotlin.random.Random.nextLong().toString(16),
    val timestampMs: Long = 0L,
    val weightKg: Double? = null,
    val heightCm: Double? = null,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val armsCm: Double? = null,
    val thighsCm: Double? = null,
    val hipsCm: Double? = null,
    val summaryText: String = ""
)
enum class SetKind { Working, WarmUp, DropSet }
data class SetRow(val kg: String, val reps: String, val done: Boolean = false,val kind:SetKind=SetKind.Working,
    val workoutIndex: Int? = null, val rpe: String = "")
data class FoodLogEntry(
    val meal: String,
    val foodName: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val day: String = localDay()
)
fun clock(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val sec = safe % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
    else "${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
}
fun routine(name: String) = DemoRoutines.find { it.name == name } ?: DemoRoutines.first()
fun badge(name: String) = DemoBadges.find { it.name == name } ?: DemoBadges.first()
fun cosmetic(name: String) = DemoCosmetics.find { it.name == name } ?: DemoCosmetics.first()
