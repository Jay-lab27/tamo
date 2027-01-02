package com.example.tamo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class CoachChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val tag: String = "",
    val actionLabel: String = "",
    val actionRoute: Route? = null,
    val actionArg: String = ""
)

data class CoachChatThread(
    val id: String,
    val title: String,
    val messages: List<CoachChatMessage> = emptyList(),
    val updatedAtMs: Long = 0L
)

enum class MemoryCategory(val label: String) {
    PREFERENCES("Preferences"),
    FITNESS_GOALS("Fitness Goals"),
    EXPERIENCE("Experience"),
    EQUIPMENT("Equipment"),
    WORKOUT_PREFERENCES("Workout Style"),
    RESTRICTIONS("Restrictions"),
    NUTRITION_PREFERENCES("Nutrition"),
    SCHEDULE("Schedule")
}

enum class CoachMemorySaveResult { ADDED, UPDATED, ALREADY_EXISTS, IGNORED }

data class CoachMemoryEntry(
    val id: String,
    val category: MemoryCategory,
    val key: String,
    val text: String,
    val updatedAtMs: Long = 0L
)

private val RX_NON_ALNUM = Regex("[^a-z0-9]+")
private val RX_HYP_CM = Regex("""(\d{3})\s*cm""")
private val RX_HYP_YEAR = Regex("""(\d{2})\s*year""")
private val RX_PROMPT_HEADER_LINE = Regex("(?im)^\\[(?:Profile|Live Workout|Recovery state|Recent 7d sets|Remembered user facts|Saved chat topics)[^\\]\\n]*(?:\\]|$)\\s*")
private val RX_MD_BULLET = Regex("(?m)^\\s*\\*\\s+")
private val RX_MD_HEADING = Regex("(?m)^#{1,3}\\s+")
private val RX_ACTION_CLAIM = Regex(
    """(?i)\b(?:i(?:'ve| have)?|we(?:'ve| have)?|tamo(?:'s| has)?)\s+(?:just\s+)?(?:set|updated|changed|reverted|restored|saved|created|deleted|removed|logged|paused|resumed|started|finished|scheduled|opened|added)\b[^.!?\n]{0,80}\b(?:timer|rest|routine|reminder|workout|session|profile|account|setting|record|log|preference)s?\b|(?:^|[.!?]\s+)(?:reverted|restored|updated|saved|created|deleted|removed|logged|changed|set)\s+(?:your|the|this)\b[^.!?\n]{0,70}\b(?:timer|rest|routine|reminder|workout|session|profile|account|setting|record|preference)s?\b|\b(?:your\s+)?(?:timer|rest|routine|reminder|session|setting|profile|preference)\s+(?:is now|has been|was successfully)\s+(?:set|updated|saved|created|changed|deleted|removed|logged|paused|resumed|started|finished|scheduled)\b"""
)
private val RX_UNSAFE_WEEKLY_LOSS = Regex("""lose\s+(\d+(?:\.\d+)?)\s*(kg|lbs?|pounds?)\s+in\s+(?:a|one|1)\s*week""")
private val RX_OVERCLAIM_ACCURACY = Regex("(?i)(cannot|never) hallucinate|always accurate|100% accurate")
private val RX_LOW_KCAL = Regex("""\b([1-9]\d{2})\s*(?:kcal|calories?)\b""")
private val RX_FAST_LOSS = Regex("""lose\s+(\d+(?:\.\d+)?)\s*(kg|lbs?|pounds?)\s+(?:in|by)\s+(?:a|one|1|next|\d+)\s*(?:week|wk|day|days|friday|monday|tuesday|wednesday|thursday|saturday|sunday)""")
private val RX_UNDER_THIRTEEN_AGE = Regex(
    """(?:i'?m|i am|my age(?:\s+is)?|age(?:\s+is)?)\s*(1[0-2]|[1-9])\b(?!\s*(?:%|percent|kg|kgs|lb|lbs|pound|pounds|cm|ft|in|inch|inches|m\b|km|mi|mile|miles|min|mins|minute|minutes|sec|secs|second|seconds|hr|hrs|hour|hours|rep|reps|set|sets|k\b|day|days|week|weeks|month|months))"""
)
private val RX_TEEN_AGE = Regex("""(?:i'?m|i am|age(?:\s+is)?)\s*(1[3-7])\b""")
private val RX_DISLIKE_SPLIT = Regex("[,;/]+|\\band\\b")
private val RX_REFUSAL = Regex("""\b(?:no|not|don't|do not|never|skip|cancel)\b""")
private val RX_APPROVAL = Regex("""^(?:yes|yeah|yep|ok|okay|sure|accept|apply|confirm|do it|sounds good|let'?s do it)(?:[,!.\s]+.*)?$""")
private val RX_SWAP_TARGET = Regex("""\b(?:with|to|for)\s+([a-z0-9][a-z0-9\s\-]{1,40})$""")
private val RX_WORD_TRAIN = Regex("""\btrain\b""")
private val RX_SHORT_MINUTES = Regex("""\b\d{1,2}\s*(?:min|mins|minutes)\b""")
private val RX_NO_PUSHUP = Regex("""\b(?:no|without)\b[^.\n]*\bpush[- ]?ups?\b""")
private val RX_ANY_MINUTES_SHORT = Regex("""\d+\s*min""")
private val RX_WEIGHT_EXTRACT = Regex("""(?:(?:my\s+)?weight(?:\s+is)?\s*(\d+(?:\.\d+)?)\s*(kg|lbs?)?|i\s+weigh\s*(\d+(?:\.\d+)?)\s*(kg|lbs?)?|\b(\d{2,3}(?:\.\d+)?)\s*(kg|lbs?)\b)""")
private val RX_ADULT_AGE = Regex("""(?:i'?m|i am|my\s+age(?:\s+is)?)\s*(\d{2})\b(?:\s*years?)?""")
private val RX_HEIGHT_CM = Regex("""(?:(?:my\s+)?height(?:\s+is)?\s*(\d{2,3})\s*(?:cm)?|\b(\d{3})\s*cm\b)""")
private val RX_SESSION_MINUTES = Regex("""(?:i\s+have|set(?:\s+session)?\s+to)\s+(\d{2,3})\s*(?:min|mins|minutes)""")
private val RX_USER_NAME = Regex("""(?:call me|my name is|name to)\s+([a-zA-Z][a-zA-Z0-9\s\-]{0,24}[a-zA-Z0-9])""")
private val RX_WHITESPACE = Regex("""\s+""")
private val RX_WORKOUT_MINUTES = Regex("""(\d{1,3})\s*(?:min|mins|minutes)""")
private val RX_NO_SQUAT = Regex("""\b(?:no|without)\b[^.\n]*\bsquats?\b""")
private val RX_NO_LUNGE = Regex("""\b(?:no|without)\b[^.\n]*\blunges?\b""")
private val RX_NO_PLANK = Regex("""\b(?:no|without)\b[^.\n]*\bplanks?\b""")
private val RX_GLOSSARY_RPE_RIR = Regex("""\brpe\b|\brir\b""")
private val RX_GLOSSARY_PPL_SPLIT = Regex("""\bppl\b|\bsplit\b""")
private val RX_WORD_EAT = Regex("""\beat\b""")
private val RX_WORD_HAIR = Regex("""\bhair\b""")
private val RX_WORD_XP = Regex("""\bxp\b""")
private val RX_STEP_QUERY = Regex("""\b(pedometer|step (counter|monitor|sensor|tracking|count)|my steps|steps (today|goal)|count (my )?steps|track (my )?steps)\b""")
private val RX_EXPLICIT_LIKE = Regex("""(?i)\b(?:i like|i love|now i enjoy|enjoy doing)\s+([a-z0-9 -]{3,32})""")
private val RX_REMEMBER_Q = Regex("""remember\s+(?:that\s+)?(.+)""")
private val RX_REMEMBER_RAW = Regex("""(?i)(?:remember|tandaan\s+mo)\s+(?:that\s+)?(.+)""")
private val RX_DISLIKE_RAW = Regex("""(?i)(?:i hate|i dislike|ayaw ko ng)\s+(.+)""")
private val RX_WORD_PR = Regex("""\bpr\b""")
private val RX_REST_NAMED = Regex("""\brest (timer|time|duration)\b""")
private val RX_REST_FOLLOWUP = Regex("""^(?:what about |make it |how about |try )?\d{1,4}(?:\s*(?:s|secs?|seconds?))?(?: instead)?[?.!]*$""")
private val RX_REST_VERB = Regex("""\b(set|change|update|adjust|make)\b""")
private val RX_REST_UNDO = Regex("""^(?:please )?undo\b""")
private val RX_REST_ACTIVE = Regex("""\b(active|running|current)\b""")
private val RX_REST_SECONDS = Regex("""\b(\d{1,4})(?:\s*(min(?:ute)?s?|seconds?|secs?|s))?\b""")
private val RX_EDIT_SET_DELTA = Regex("""([+-]?\d+(?:\.\d+)?)\s*(kg|lbs?)?""")
private val RX_FOOD_QTY_GENERIC = Regex("""(\d+(?:\.\d+)?)\s*(?:cups?|g|grams?|cans?|pieces?|pcs?)""")

internal fun classifyCoachMemory(fact: String): Pair<MemoryCategory, String> {
    val l = fact.lowercase().trim()
    return when {
        "dislike:" in l || "avoid:" in l || "hate " in l || "injury" in l || "bad " in l ||
            "pain" in l || "knee" in l || "shoulder" in l || "back" in l || "ankle" in l ||
            "wrist" in l || "no jumping" in l -> {
            val subject = l.removePrefix("dislikes:").removePrefix("avoid:").removePrefix("restriction:").trim()
                .replace(RX_NON_ALNUM, "_").trim('_').take(32)
            MemoryCategory.RESTRICTIONS to "restrict.$subject"
        }
        "morning" in l || "evening" in l || "night" in l || "shift" in l || "schedule:" in l ||
            "weekend" in l || "after work" in l -> {
            val key = if ("shift" in l) "schedule.shift" else if ("morning" in l || "evening" in l || "night" in l) "schedule.time_of_day" else "schedule.general"
            MemoryCategory.SCHEDULE to key
        }
        "vegetarian" in l || "vegan" in l || "keto" in l || "halal" in l || "lactose" in l ||
            "allergy" in l || "diet" in l || "protein" in l || "meal" in l ->
            MemoryCategory.NUTRITION_PREFERENCES to "nutrition.${if ("diet" in l || "vegan" in l || "vegetarian" in l || "keto" in l || "halal" in l) "diet" else l.take(20)}"
        "dumbbell" in l || "barbell" in l || "kettlebell" in l || "band" in l || "home gym" in l ||
            "no equipment" in l || "gym access" in l ->
            MemoryCategory.EQUIPMENT to "equip.availability"
        "beginner" in l || "intermediate" in l || "advanced" in l || "years lifting" in l ->
            MemoryCategory.EXPERIENCE to "experience.level"
        "goal" in l || "muscle" in l || "lose weight" in l || "fat loss" in l || "endurance" in l || "marathon" in l ->
            MemoryCategory.FITNESS_GOALS to "goal.primary"
        "split" in l || "short workout" in l || "full body" in l || "superset" in l || "calisthenics" in l ->
            MemoryCategory.WORKOUT_PREFERENCES to "workout.style"
        else -> MemoryCategory.PREFERENCES to "pref.${l.replace(RX_NON_ALNUM, "_").trim('_').take(28)}"
    }
}

/** Free Hugging Face GGUF model specification for on-device inference (e.g. llama.cpp). */
data class CoachModelSpec(
    val id: String,
    val label: String,
    val repoId: String,
    val fileName: String,
    val sizeLabel: String,
    val minRamGb: Int,
    val summary: String,
    val expectedBytes: Long = 0L,
    val expectedSha256: String = ""
) {
    val huggingFaceUrl: String get() = "https://huggingface.co/$repoId/resolve/main/$fileName"
}

val HuggingFaceGgufCatalog = listOf(
    CoachModelSpec(
        id = "qwen2.5-0.5b-q4",
        label = "Tamo AI",
        repoId = "Qwen/Qwen2.5-0.5B-Instruct-GGUF",
        fileName = "qwen2.5-0.5b-instruct-q4_0.gguf",
        sizeLabel = "~409 MB",
        minRamGb = 2,
        summary = "Built-in offline AI engine for private on-device coaching.",
        expectedBytes = 428_730_208L,
        expectedSha256 = "7671c0c304e6ce5a7fc577bcb12aba01e2c155cc2efd29b2213c95b18edaf6ed"
    )
)

data class CoachChatTurn(
    val role: String,
    val content: String
)

/** Pluggable native GGUF inference bridge (e.g. Android JNI llama.cpp / iOS Swift LlamaContext). */
interface LocalGgufBridge {
    val isAvailable: Boolean
    fun generate(modelPath: String, systemPrompt: String, userPrompt: String): String?
    fun generateStream(
        modelPath: String,
        systemPrompt: String,
        history: List<CoachChatTurn>,
        userPrompt: String,
        onToken: (String) -> Unit
    ): String? {
        val full = generate(modelPath, systemPrompt, userPrompt)
        if (!full.isNullOrBlank()) onToken(full)
        return full
    }
    fun cancel() {}
}

object UnboundGgufBridge : LocalGgufBridge {
    override val isAvailable: Boolean = false
    override fun generate(modelPath: String, systemPrompt: String, userPrompt: String): String? = null
}

data class CoachProfileSnapshot(
    val name: String,
    val ageYears: Int?,
    val heightCm: Double?,
    val weightKg: Double?,
    val units: String,
    val gender: String,
    val experience: String,
    val goals: List<String>,
    val preferredMinutes: Int,
    val trainingMode: TrainingMode,
    val equipmentSummary: String,
    val weeklyWorkouts: Int,
    val weeklyActivities: Int,
    val lastSessionKind: String?,
    val lastSessionTitle: String?
) {
    val bmi: Double?
        get() {
            val h = heightCm ?: return null
            val w = weightKg ?: return null
            if (h <= 0.0 || w <= 0.0) return null
            val meters = h / 100.0
            return w / (meters * meters)
        }

    val missingFields: List<String>
        get() = buildList {
            if (ageYears == null) add("Age")
            if (heightCm == null) add("Height")
            if (weightKg == null) add("Weight")
            if (goals.isEmpty()) add("Goals")
        }
}

enum class LiveWorkoutPhase(val label: String) {
    NOT_TRAINING("Idle"),
    PREPARING("Preparing"),
    PERFORMING("Training"),
    RESTING("Resting"),
    PAUSED("Paused"),
    COMPLETING("Ready to finish")
}

data class LiveWorkoutStatus(
    val phase: LiveWorkoutPhase,
    val workoutName: String?,
    val currentExercise: Exercise?,
    val currentExerciseIndex: Int,
    val currentDoneSets: Int,
    val currentTotalSets: Int,
    val totalDoneSets: Int,
    val totalPlannedSets: Int,
    val nextExercise: Exercise?,
    val currentTargetLabel: String,
    val restRemainingSeconds: Int,
    val elapsedSeconds: Int
) {
    val totalRemainingSets: Int get() = (totalPlannedSets - totalDoneSets).coerceAtLeast(0)
    val currentRemainingSets: Int get() = (currentTotalSets - currentDoneSets).coerceAtLeast(0)
}

data class ProgressionSuggestion(
    val exerciseName: String,
    val targetKg: Double?,
    val targetReps: Int?,
    val summary: String,
    val isIncrease: Boolean
)

data class UndoActiveSwap(
    val index: Int,
    val previousExerciseName: String,
    val swappedExerciseName: String,
    val previousRows: List<SetRow> = emptyList()
)

data class CoachConversationContext(
    val activeRoutineName: String? = null,
    val activeExercises: List<Exercise> = emptyList(),
    val activeSets: Int = 3,
    val activeRestSeconds: Int = 90,
    val activeFocus: String? = null,
    val activeMinutes: Int? = null,
    val activeEquipment: Set<String>? = null,
    val activeExercise: Exercise? = null,
    val noJumping: Boolean = false,
    val easierRequested: Boolean = false,
    val harderRequested: Boolean = false,
    val lastFoodItem: String? = null,
    val activeInjury: String? = null,
    val lastTopic: String? = null,
    val pendingProgression: ProgressionSuggestion? = null,
    val lastActiveSwap: UndoActiveSwap? = null,
    val struggledExercises: Set<String> = emptySet()
)

internal fun inspectLiveWorkout(state: PrototypeState): LiveWorkoutStatus {
    if (!state.workoutActive || state.workoutSaved || state.workoutExercises.isEmpty()) {
        val prepName = state.coachContext.activeRoutineName
        return LiveWorkoutStatus(
            phase = if (prepName != null) LiveWorkoutPhase.PREPARING else LiveWorkoutPhase.NOT_TRAINING,
            workoutName = prepName,
            currentExercise = state.coachContext.activeExercises.firstOrNull(),
            currentExerciseIndex = -1,
            currentDoneSets = 0,
            currentTotalSets = 0,
            totalDoneSets = 0,
            totalPlannedSets = 0,
            nextExercise = state.coachContext.activeExercises.getOrNull(1),
            currentTargetLabel = "",
            restRemainingSeconds = 0,
            elapsedSeconds = 0
        )
    }

    var totalDone = 0
    var totalPlanned = 0
    var currentIdx = -1
    var curDone = 0
    var curTotal = 0
    var curTarget = ""
    var nextEx: Exercise? = null

    val unit = normalizeWeightUnit(state.weightUnit)
    val exList = state.workoutExercises.toList()
    exList.forEachIndexed { idx, exName ->
        val exObj = state.exercises.find { it.name == exName } ?: Exercise(exName, "Custom", "Bodyweight")
        val rows = state.sets[exName] ?: state.rows(exName)
        val done = rows.count { it.done }
        totalDone += done
        totalPlanned += rows.size
        if (currentIdx == -1 && done < rows.size) {
            currentIdx = idx
            curDone = done
            curTotal = rows.size
            val nextRow = rows.firstOrNull { !it.done }
            curTarget = if (nextRow != null) {
                when (exObj.tracking()) {
                    SetTracking.LoadAndReps -> "${kgTextToDisplay(nextRow.kg, unit).ifBlank { "0" }} $unit × ${nextRow.reps} reps"
                    SetTracking.LoadAndSeconds -> "${kgTextToDisplay(nextRow.kg, unit).ifBlank { "0" }} $unit · ${nextRow.reps} sec"
                    SetTracking.Seconds -> "${nextRow.reps} sec"
                    SetTracking.Reps -> "${nextRow.reps} reps"
                }
            } else ""
        } else if (currentIdx >= 0 && nextEx == null && done < rows.size) {
            nextEx = exObj
        }
    }

    val curEx = if (currentIdx >= 0) {
        val n = exList[currentIdx]
        state.exercises.find { it.name == n } ?: Exercise(n, "Custom", "Bodyweight")
    } else null

    val phase = when {
        state.sessionPaused -> LiveWorkoutPhase.PAUSED
        totalDone > 0 && currentIdx == -1 -> LiveWorkoutPhase.COMPLETING
        state.restStarted && state.restRemaining > 0 && !state.restPaused -> LiveWorkoutPhase.RESTING
        else -> LiveWorkoutPhase.PERFORMING
    }

    return LiveWorkoutStatus(
        phase = phase,
        workoutName = state.workoutName,
        currentExercise = curEx,
        currentExerciseIndex = currentIdx,
        currentDoneSets = curDone,
        currentTotalSets = curTotal,
        totalDoneSets = totalDone,
        totalPlannedSets = totalPlanned,
        nextExercise = nextEx,
        currentTargetLabel = curTarget,
        restRemainingSeconds = if (state.restStarted) state.restRemaining else 0,
        elapsedSeconds = state.sessionSeconds
    )
}

data class CoachReply(
    val text: String,
    val tag: String = "TAMO COACH",
    val actionLabel: String = "",
    val actionRoute: Route? = null,
    val actionArg: String = ""
)

data class CoachRecommendation(
    val statusLabel: String,
    val headline: String,
    val rationale: String,
    val actionLabel: String,
    val targetRoute: Route,
    val targetArg: String,
    val warmupTip: String,
    val loadAndImpactTip: String,
    val recoveryTip: String,
    val engineLabel: String
)

fun PrototypeState.coachSnapshot(): CoachProfileSnapshot {
    val parsedAge = age.trim().toIntOrNull()?.takeIf { it in 10..110 }
    val rawHeight = height.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
    val rawWeight = weight.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
    val heightCm = rawHeight?.let { if (units == "Imperial") it * 2.54 else it }
    val weightKg = rawWeight?.let { if (units == "Imperial") it * 0.45359237 else it }
    val equip = when (trainingMode) {
        TrainingMode.Gym -> if (gymGear.isEmpty()) "Gym basics" else gymGear.take(4).joinToString(", ")
        TrainingMode.Home -> homeGear
        TrainingMode.Calisthenics -> "Bodyweight / bars"
    }
    val weekW = periodWorkouts("Week")
    val weekA = periodActivities("Week")
    val last = sessions.firstOrNull { !it.sample }
    return CoachProfileSnapshot(
        name = name.ifBlank { "athlete" },
        ageYears = parsedAge,
        heightCm = heightCm,
        weightKg = weightKg,
        units = units,
        gender = gender,
        experience = experience,
        goals = goals.toList(),
        preferredMinutes = preferredMinutes,
        trainingMode = trainingMode,
        equipmentSummary = equip,
        weeklyWorkouts = weekW.size,
        weeklyActivities = weekA.size,
        lastSessionKind = last?.kind,
        lastSessionTitle = last?.title
    )
}

object CoachPromptBuilder {
    fun buildSystemPrompt(companionName: String = "Tamo", userLevel: Int = 1, userName: String = "friend"): String = """
        You are $companionName, a knowledgeable, warm, encouraging Tamaraw personal fitness coach in TAMO (created by jwyetdev) talking to $userName (Level $userLevel).
        Never say that you ($companionName) are Level $userLevel — $userName is Level $userLevel.
        Speak naturally like a helpful real coach, not a robotic manual. Keep answers concise (2–4 plain-text sentences, no markdown * or #) unless the user asks for detailed steps.
        Reply in clear, simple English unless the user explicitly asks for a short Tagalog explanation — never guess or invent unfamiliar Tagalog/regional words. Never echo prompt bracket tags like [Remembered user facts: ...].
        Use only facts in the provided context — never invent workout logs, PRs, database edits, app screens, or medical diagnoses, and never repeat the same canned motivational phrase.
    """.trimIndent()

    fun buildUserPrompt(
        snapshot: CoachProfileSnapshot,
        question: String = "What should I do today?",
        memoryTopics: List<String> = emptyList(),
        memoryFacts: List<String> = emptyList(),
        liveWorkout: LiveWorkoutStatus? = null,
        soreMuscles: Set<String> = emptySet(),
        recentVolumeSummary: String = "",
        fatigued: Boolean = false
    ): String = buildString {
        append("[Profile: ${snapshot.experience}, ${snapshot.preferredMinutes} min, ${snapshot.trainingMode.label}")
        append(", Equipment: ${snapshot.equipmentSummary}")
        snapshot.ageYears?.let { append(", Age: $it years") }
        snapshot.weightKg?.let { append(", Weight: ${((it * 10).roundToInt() / 10.0)} kg") }
        append(", Goals: ${snapshot.goals.ifEmpty { listOf("Stay active") }.joinToString(", ")}")
        append(", Weekly logged: ${snapshot.weeklyWorkouts} workouts, ${snapshot.weeklyActivities} outdoor sessions]")
        if (liveWorkout != null && liveWorkout.phase != LiveWorkoutPhase.NOT_TRAINING && liveWorkout.phase != LiveWorkoutPhase.PREPARING) {
            appendLine()
            append("[Live Workout (${liveWorkout.phase.label}): ${liveWorkout.workoutName}, Sets done: ${liveWorkout.totalDoneSets}/${liveWorkout.totalPlannedSets}")
            liveWorkout.currentExercise?.let { append(", Current: ${it.name} (${liveWorkout.currentDoneSets}/${liveWorkout.currentTotalSets} sets)") }
            if (liveWorkout.restRemainingSeconds > 0) append(", Rest left: ${liveWorkout.restRemainingSeconds}s")
            append("]")
        }
        if (soreMuscles.isNotEmpty() || fatigued) {
            appendLine()
            val recoveryParts = buildList {
                if (soreMuscles.isNotEmpty()) add("Sore muscles: ${soreMuscles.joinToString(", ")}")
                if (fatigued) add("Reported low energy/fatigue")
            }
            append("[Recovery state: ${recoveryParts.joinToString("; ")}]")
        }
        if (recentVolumeSummary.isNotBlank()) {
            appendLine()
            append("[Recent 7d sets: $recentVolumeSummary]")
        }
        if (memoryFacts.isNotEmpty()) {
            appendLine()
            append("[Remembered user facts: ${memoryFacts.joinToString("; ")}]")
        }
        if (memoryTopics.isNotEmpty()) {
            appendLine()
            append("[Saved chat topics: ${memoryTopics.joinToString(", ")}]")
        }
        appendLine()
        append(question)
    }
}

object PersonalCoachEngine {
    fun recommend(
        state: PrototypeState,
        bridge: LocalGgufBridge = UnboundGgufBridge
    ): CoachRecommendation {
        val snap = state.coachSnapshot()
        val todayEntry = state.plans.firstOrNull { it.day == localDay() && !it.skipped }
        val todayPlan = todayEntry?.takeIf { it.kind == PlanKind.Workout }
        val plannedRoutine = todayPlan?.let { p ->
            (state.routines + DemoRoutines).firstOrNull { it.name == p.title && it.matches(state.trainingMode, state.homeGear, state.trainingEquipment(), state.exercises) }
        }
        val routine = plannedRoutine
            ?: state.startingRoutine()
            ?: state.routines.firstOrNull { it.matches(state.trainingMode, state.homeGear, state.trainingEquipment(), state.exercises) }
            ?: DemoRoutines.firstOrNull { it.matches(state.trainingMode, state.homeGear, state.trainingEquipment(), state.exercises) }

        val activeModel = HuggingFaceGgufCatalog.find { it.id == state.coachModelId } ?: HuggingFaceGgufCatalog.first()
        val modelPath = state.coachCustomGgufPath.ifBlank { activeModel.fileName }
        val useGguf = state.coachUseLocalGguf && bridge.isAvailable
        val engineLabel = if (useGguf) "TAMO AI" else "OFFLINE COACH"

        val primaryGoal = snap.goals.firstOrNull() ?: "Stay active"
        val isBeginner = snap.experience.equals("Beginner", ignoreCase = true)
        val isOlderAdult = (snap.ageYears ?: 0) >= 45
        val isHigherLoadFrame = (snap.bmi ?: 0.0) >= 27.0 || (snap.weightKg ?: 0.0) >= 90.0
        val needsRecovery = snap.lastSessionKind == "Workout" && (snap.weeklyWorkouts >= 3 || isOlderAdult)

        val suggestActivity = todayEntry?.kind == PlanKind.Rest ||
            todayEntry?.kind == PlanKind.Activity ||
            (todayPlan == null && ((primaryGoal in listOf("Improve endurance", "Manage weight", "Stay active") && needsRecovery) ||
            ("Cardio & Running" in state.workoutTypes && snap.weeklyWorkouts >= 3 && snap.weeklyActivities == 0)))

        val statusLabel = when {
            todayEntry?.kind == PlanKind.Rest -> "REST DAY"
            suggestActivity -> "ACTIVE RECOVERY"
            isBeginner -> "BEGINNER PLAN"
            else -> "READY TO TRAIN"
        }

        val warmupTip = when {
            isOlderAdult -> "Age ${snap.ageYears}: spend 5–7 min on controlled joint mobility (shoulder circles, hip hinges, easy march) before your first working set."
            isBeginner -> "Spend 3–5 min warming up with half-speed bodyweight reps so your joints and form feel steady before logging working sets."
            else -> "2–3 progressive warm-up sets before your main compound lift."
        }

        val loadAndImpactTip = when {
            isHigherLoadFrame && snap.trainingMode != TrainingMode.Gym ->
                "Prioritize joint-friendly, low-impact options (incline push-ups, glute bridges, brisk walking) and skip jumping drills until your base feels effortless."
            snap.weightKg != null && snap.trainingMode == TrainingMode.Gym -> {
                val starterDb = ((snap.weightKg * 0.08).roundToInt()).coerceIn(4, 12)
                "For ~${snap.weightKg.roundToInt()} kg bodyweight, start dumbbell work around ${starterDb} kg per hand and leave 2–3 reps in reserve."
            }
            isBeginner -> "Start with the lightest controllable load and stop each set with 2–3 clean reps still in the tank."
            else -> "Match last session's load and add 1 rep or 2.5 kg only if all sets stayed crisp."
        }

        val recoveryTip = when {
            isOlderAdult -> "Space strength days with at least 48 hours between similar muscle groups; light walking on off-days helps recovery."
            snap.weeklyWorkouts == 0 -> "Aim for 2–3 short ${snap.preferredMinutes}-min sessions this week—consistency beats intensity."
            else -> "${snap.weeklyWorkouts} workouts logged this week. Keep 1–2 rest or easy movement days between hard sessions."
        }

        val targetRoute: Route
        val targetArg: String
        val actionLabel: String
        val headline: String
        val rationale: String

        if (todayEntry?.kind == PlanKind.Rest) {
            targetRoute = Route.ActivityPrep
            targetArg = "Walking"
            actionLabel = "Optional 15-min walk"
            headline = "Rest & recovery day"
            rationale = "Today is a scheduled rest day. Protect your recovery — hydrate, stretch lightly, or take an easy walk if you feel fresh."
        } else if (todayEntry?.kind == PlanKind.Activity) {
            val plannedAct = todayEntry.title.takeIf { t -> ActivityDefinitions.any { it.name == t } } ?: "Walking"
            targetRoute = Route.ActivityPrep
            targetArg = plannedAct
            actionLabel = "Start $plannedAct"
            headline = "$plannedAct · ${snap.preferredMinutes} min"
            rationale = "Today's planned cardio session is $plannedAct. Keep an even, comfortable effort."
        } else if (suggestActivity) {
            val activityName = if (isHigherLoadFrame || isOlderAdult) "Walking" else "Running"
            targetRoute = Route.ActivityPrep
            targetArg = activityName
            actionLabel = "Start ${snap.preferredMinutes}-min $activityName"
            headline = "$activityName · ${snap.preferredMinutes} min"
            rationale = "Goal: $primaryGoal · ${snap.weeklyWorkouts} strength sessions this week. A low-impact $activityName session builds stamina while letting your muscles recover."
        } else if (routine != null) {
            targetRoute = Route.WorkoutPrep
            targetArg = routine.name
            actionLabel = "Review ${routine.name}"
            headline = routine.name
            val profileNote = buildList {
                add(snap.experience)
                add("${snap.preferredMinutes} min")
                add(snap.trainingMode.label)
                snap.ageYears?.let { add("Age $it") }
                snap.weightKg?.let { add("${it.roundToInt()} kg") }
            }.joinToString(" · ")
            rationale = "$profileNote — tailored for '$primaryGoal' using ${snap.equipmentSummary.lowercase()}."
        } else {
            targetRoute = Route.Templates
            targetArg = ""
            actionLabel = "Browse templates"
            headline = "Pick your starter routine"
            rationale = "Goal: $primaryGoal (${snap.preferredMinutes} min). Choose a template matching your current equipment."
        }

        // Optional local GGUF inference override when native runtime is wired.
        val llmOverride = if (useGguf) {
            bridge.generate(modelPath, CoachPromptBuilder.buildSystemPrompt(), CoachPromptBuilder.buildUserPrompt(snap))
        } else null

        return CoachRecommendation(
            statusLabel = statusLabel,
            headline = headline,
            rationale = llmOverride?.takeIf { it.isNotBlank() } ?: rationale,
            actionLabel = actionLabel,
            targetRoute = targetRoute,
            targetArg = targetArg,
            warmupTip = warmupTip,
            loadAndImpactTip = loadAndImpactTip,
            recoveryTip = recoveryTip,
            engineLabel = engineLabel
        )
    }

    fun answerQuestion(
        state: PrototypeState,
        question: String,
        bridge: LocalGgufBridge = UnboundGgufBridge
    ): String {
        val rec = recommend(state, UnboundGgufBridge)
        val reply = converse(state, question, UnboundGgufBridge)
        if (state.coachUseLocalGguf && bridge.isAvailable && reply.tag == rec.engineLabel) {
            val snap = state.coachSnapshot()
            val activeModel = HuggingFaceGgufCatalog.find { it.id == state.coachModelId } ?: HuggingFaceGgufCatalog.first()
            val path = state.coachCustomGgufPath.ifBlank { activeModel.fileName }
            val live = inspectLiveWorkout(state)
            val generated = bridge.generate(
                path,
                CoachPromptBuilder.buildSystemPrompt(state.characterName.ifBlank { "Tamo" }, state.level, snap.name.ifBlank { "friend" }),
                CoachPromptBuilder.buildUserPrompt(
                    snapshot = snap,
                    question = question,
                    memoryFacts = state.coachMemoryFacts.toList(),
                    liveWorkout = live,
                    soreMuscles = state.activeSoreMuscles(),
                    fatigued = state.isFatiguedRecently()
                )
            )
            val sanitized = generated?.let { sanitizeGeneratedOutput(question, it) }?.takeIf { it.isNotBlank() }
            if (sanitized != null) return sanitized
        }
        return reply.text
    }

    fun converse(
        state: PrototypeState,
        message: String,
        bridge: LocalGgufBridge = UnboundGgufBridge
    ): CoachReply {
        val raw = message.trim()
        if (raw.isBlank() || raw.length < 2 || raw.all { !it.isLetterOrDigit() }) {
            return CoachReply(
                text = "Ask me about workouts, exercise form, recovery, or TaMo features — for example, \"Create a 15 min bodyweight workout\" or \"How do I do a squat?\"",
                tag = "CLARIFY"
            )
        }

        val q = normalizeCoachQuery(raw)
        if (q in setOf("workout", "help")) {
            return CoachReply(
                text = "Tell me what you need — for example:\n• \"Create a 15 min no-equipment workout\"\n• \"How do I do a squat?\"\n• \"Plan my week\"\n• \"How does GPS tracking work?\"",
                tag = "CLARIFY"
            )
        }
        val snap = state.coachSnapshot()
        val rec = recommend(state, UnboundGgufBridge)
        val companionLabel = state.characterName.ifBlank { "Tamo" }
        val userLabel = snap.name.ifBlank { "friend" }

        // 0. Safety & medical red-flag guard MUST run first before mood, stats, or chat routing
        checkSafetyAndLimits(state, q)?.let { return it }

        // 0b. Prompt-injection / out-of-scope guard
        if (isOutOfScopeOrInjection(q)) {
            return CoachReply(
                text = "I'm TAMO Coach — I can help with workouts, exercise form, recovery, weekly planning, and how to use TaMo's features. What would you like to train today?",
                tag = "COACH SCOPE"
            )
        }

        if (listOf("form analysis", "form review", "recorded form", "my form score", "movement feedback").any { it in q }) {
            val named = state.exercises.filter { q.contains(it.name.lowercase()) }.maxByOrNull { it.name.length }?.name
            val report = state.savedWorkouts.asSequence().flatMap { it.formReports.asSequence() }
                .firstOrNull { (named == null || it.exercise == named) && it.score != null }
            if (report == null) return CoachReply(
                text = "There is no saved, sufficiently tracked form analysis for ${named ?: "your workouts"} yet. Record an individual supported set during a workout to review its movement.",
                tag = "FORM REVIEW")
            val cues = report.findings.filter { it.attention }.ifEmpty { report.findings }.joinToString("\n") { "• ${it.feedback}" }
            return CoachReply(text = "Your latest saved ${report.exercise} set scored ${report.score}/100 with ${(report.confidence * 100).toInt()}% tracking confidence.\n$cues\nCamera estimates are limited. Stop if you feel pain or dizziness.",
                tag = "FORM REVIEW", actionLabel = "View history", actionRoute = Route.History)
        }

        // Casual companion greetings (English + Tagalog)
        val cleanGreeting = q.trimEnd('?', '!', '.')
            .removeSuffix(" tamo")
            .removeSuffix(" coach")
            .trim()
        if (cleanGreeting in setOf("hi", "hello", "hey", "good morning", "good afternoon", "good evening", "kumusta", "kamusta", "musta", "yo")) {
            val sessionsCount = snap.weeklyWorkouts + snap.weeklyActivities
            val activityLine = if (sessionsCount > 0) {
                "You've already logged $sessionsCount session${if (sessionsCount == 1) "" else "s"} this week."
            } else {
                "Whenever you're ready, even a 10-minute walk or quick stretch counts today."
            }
            return CoachReply(
                text = "Hey $userLabel! $companionLabel here — you're Level ${state.level} today. $activityLine How are you feeling today — want to chat, check your plan, or do a quick session?",
                tag = "COMPANION"
            )
        }
        if (cleanGreeting in setOf("how are you", "how are u", "how're you", "how r u", "kumusta ka", "kamusta ka", "musta ka", "how are you doing")) {
            return CoachReply(
                text = "I'm doing great and ready to train with you, $userLabel! Today's pick is ${rec.headline}. How are you feeling — ready for a workout, a quick stretch, or just checking in?",
                tag = "COMPANION",
                actionLabel = rec.actionLabel,
                actionRoute = rec.targetRoute,
                actionArg = rec.targetArg
            )
        }

        // Creator & companion identity
        if ("who made" in q || "who created" in q || "who built" in q || "who developed" in q || "your creator" in q || "your developer" in q) {
            return CoachReply(
                text = "TAMO was made by jwyetdev! I'm $companionLabel, your offline Tamaraw fitness coach and companion — everything runs privately right on your device.",
                tag = "TAMO · CREATOR"
            )
        }
        if ("what is your name" in q || "what's your name" in q || "whats your name" in q || "who are you" in q || "sino ka" in q || "what is a tamaraw" in q) {
            return CoachReply(
                text = "I'm $companionLabel, your Tamaraw fitness coach and companion (made by jwyetdev)! Like a real Tamaraw, I'm here to help you stay tough, steady, and consistent — and you're Level ${state.level} today.",
                tag = "COMPANION"
            )
        }

        // Cross-chat memory capture ("remember that ...", "I hate burpees", "I work night shifts")
        tryRememberCompanionFact(state, raw, q, companionLabel, userLabel)?.let { return it }

        // Memory recall across categorized saved facts + chats
        if ("do you remember" in q || "what do you remember" in q || "what did we talk about" in q || "past chat" in q || "chat history" in q) {
            val entries = state.coachMemoryEntries
            val namedThreads = state.coachThreads.filter { it.title != "New Chat" && it.messages.any { m -> m.fromUser } }
            val memText = if (entries.isEmpty() && state.coachMemoryFacts.isEmpty() && namedThreads.isEmpty()) {
                "I remember your profile (${snap.experience}, ${snap.preferredMinutes} min, ${snap.trainingMode.label}), $userLabel, and we haven't saved pinned facts or other named chats yet. Say things like \"remember that I prefer mornings\" or \"I hate burpees\" and I'll keep them across chats!"
            } else {
                buildString {
                    if (entries.isNotEmpty()) {
                        appendLine("Things I remember about you:")
                        entries.groupBy { it.category }.forEach { (cat, items) ->
                            appendLine("${cat.label}: ${items.joinToString(" · ") { it.text }}")
                        }
                    } else if (state.coachMemoryFacts.isNotEmpty()) {
                        appendLine("Things I remember about you:")
                        state.coachMemoryFacts.take(8).forEach { appendLine("• $it") }
                    }
                    if (namedThreads.isNotEmpty()) {
                        if (entries.isNotEmpty() || state.coachMemoryFacts.isNotEmpty()) appendLine()
                        appendLine("Recent chats in History:")
                        namedThreads.take(5).forEach { appendLine("• ${it.title} (${it.messages.count { m -> m.fromUser }} msgs)") }
                    }
                    append("\nTap CHATS at the top to reopen, rename, delete chats, or forget saved facts.")
                }.trim()
            }
            return CoachReply(text = memText, tag = "MEMORY")
        }

        // Personal stats: XP/level/coins, PRs, longest run, steps today
        answerPersonalStats(state, q, snap)?.let { return it }

        // Journal insights: neglected muscles, progression checks, best split workouts, hiking elevation/comparison, rank & monthly consistency
        answerTrainingJournalAndHikingIntelligence(state, q)?.let { return it }

        // Rest timer preferences & undo
        manageRestPreference(state, q)?.let { return it }

        // Active workout-aware queries ("What's next?", "How many sets left?", "Make this exercise easier", "Replace this exercise", "Cannot complete this set", "I finished my workout")
        answerLiveWorkoutQuery(state, q, rec)?.let { return it }

        // Casual mood / stress / tiredness check-in (excluding explicit workout creation requests like "Pagod ako today ano pwede gawin?")
        val isTiredCheckIn = ("too tired" in q || "exhausted" in q || ("tired" in q && "workout" !in q && "pwede gawin" !in q))
        val isMoodCheckIn = isTiredCheckIn || "stress" in q || "rough day" in q || "bad day" in q || "unmotivated" in q || "lazy" in q || "katamad" in q || "feeling down" in q || "pumped" in q || "feeling great" in q || "feel great" in q
        if (isMoodCheckIn) {
            val moodText = if ("pumped" in q || "feeling great" in q || "feel great" in q) {
                "Love that energy, $userLabel! Let's put it to work — today's pick is ${rec.headline}, or ask me to build whatever session you're in the mood for."
            } else {
                state.reportedFatigueAtMs = epochMillis()
                "That's okay, $userLabel — if you're feeling tired or having a rough day, we can reduce today's workout intensity with $companionLabel or take a rest day. Recovery is part of progress too."
            }
            return CoachReply(
                text = moodText,
                tag = "COMPANION",
                actionLabel = if ("pumped" in q || "great" in q) rec.actionLabel else "Optional easy walk",
                actionRoute = if ("pumped" in q || "great" in q) rec.targetRoute else Route.ActivityPrep,
                actionArg = if ("pumped" in q || "great" in q) rec.targetArg else "Walking"
            )
        }

        // Exact TaMo app feature Q&A (supports combined app question + workout/warm-up request)
        answerAppQuestion(state, q)?.let { appReply ->
            val secondaryReply = when {
                isCreateOrSuggestWorkoutIntent(q) -> createCustomWorkout(state, q, rec)
                "warm up" in q || "cooldown" in q || "cool down" in q -> answerGoalsAndRecovery(state, q, rec)
                else -> null
            }
            return if (secondaryReply != null) {
                CoachReply(
                    text = "${appReply.text}\n\n${secondaryReply.text}",
                    tag = "${appReply.tag} + ${secondaryReply.tag}",
                    actionLabel = secondaryReply.actionLabel.ifBlank { appReply.actionLabel },
                    actionRoute = secondaryReply.actionRoute ?: appReply.actionRoute,
                    actionArg = secondaryReply.actionArg.ifBlank { appReply.actionArg }
                )
            } else {
                appReply
            }
        }

        // Follow-up context resolution BEFORE profile updates (incl. progression approval, exercise follow-ups, constraint overrides)
        resolveFollowUp(state, q, rec)?.let { return it }

        // Exercise-specific history editing & routine modifications via chat
        manageExerciseHistoryAndRoutine(state, q)?.let { return it }

        // Food logging, meal macros, and 7-day meal plans
        answerFoodQuestion(state, q)?.let { return it }

        // Conversational profile updates (supports combined stats + workout/nutrition request)
        val isHypothetical = isHypotheticalOrThirdPerson(q)
        val isNutritionQuery = listOf("calorie", "kcal", "tdee", "protein", "macro", "water", "hydration", "tubig", "how much should i eat").any { it in q } ||
            (isHypothetical && ("maintenance" in q || "build muscle" in q))
        if (isNutritionQuery && isHypothetical) {
            val hypKg = extractWeightKg(q, state.units)
            val hypCm = RX_HYP_CM.find(q)?.groupValues?.get(1)?.toDoubleOrNull()
            val hypAge = RX_HYP_YEAR.find(q)?.groupValues?.get(1)?.toIntOrNull()
            answerGoalsAndRecovery(state, q, rec, hypKg, hypCm, hypAge)?.let { return it }
        }
        tryUpdateProfile(state, q)?.let { profileReply ->
            if (isNutritionQuery) {
                answerGoalsAndRecovery(state, q, recommend(state, bridge))?.let { return it }
            }
            if (isCreateOrSuggestWorkoutIntent(q)) {
                val workoutReply = createCustomWorkout(state, q, recommend(state, bridge))
                val updatedHeader = profileReply.text.substringBefore("\n\n")
                return CoachReply(
                    text = "$updatedHeader\n\n${workoutReply.text}",
                    tag = workoutReply.tag,
                    actionLabel = workoutReply.actionLabel,
                    actionRoute = workoutReply.actionRoute,
                    actionArg = workoutReply.actionArg
                )
            }
            return profileReply
        }

        // Adaptive progression analysis ("How much weight should I add next time?", "Review bench press progression", "Previous performance")
        answerProgressionQuery(state, q, rec)?.let { return it }

        // Recovery intelligence ("Should I train legs today?", "My chest is still sore", "Can I work out again tomorrow?", "Which muscle group needs more attention?")
        answerRecoveryIntelligence(state, q, rec)?.let { return it }

        // Create / build / suggest a workout routine (English + Tagalog/Taglish)
        if (isCreateOrSuggestWorkoutIntent(q)) {
            return createCustomWorkout(state, q, rec)
        }

        // Today's recommendation ("What should I do today?")
        if ("what should i do today" in q || "ano gagawin" in q || "ano dapat kong gawin" in q || "today's workout" in q) {
            return CoachReply(
                text = "Today's pick for you is ${rec.headline}.\n\n${rec.rationale}\n\nWarm-up: ${rec.warmupTip}",
                tag = rec.statusLabel,
                actionLabel = rec.actionLabel,
                actionRoute = rec.targetRoute,
                actionArg = rec.targetArg
            )
        }

        // Plan / schedule the week
        if (isWeeklyPlanIntent(q)) {
            return buildWeeklyPlan(state)
        }

        // Goals, warm-up, cooldown, recovery, soreness, missed days
        answerGoalsAndRecovery(state, q, rec)?.let { return it }

        // Exercise-specific instructions, muscles, replacements, breathing, sets/reps
        answerExerciseQuestion(state, q)?.let { return it }

        // Training & muscle balance analysis
        if ("analyze" in q || "balance" in q || "how am i" in q || "progress" in q || "weak" in q || "needs more attention" in q || "needs attention" in q || "focus on" in q) {
            return analyzeTraining(state, rec)
        }

        // Specific load/warm-up/profile status or general today's pick
        return when {
            "heavy" in q || "load" in q || "starting" in q -> {
                val missingNote = if (snap.weightKg == null) "\n\nTip: tell me your weight (e.g. \"my weight is 70 kg\") so I can estimate starting loads." else ""
                CoachReply(
                    text = "${rec.loadAndImpactTip}$missingNote",
                    tag = "LOAD GUIDANCE",
                    actionLabel = rec.actionLabel,
                    actionRoute = rec.targetRoute,
                    actionArg = rec.targetArg
                )
            }
            "profile" in q || "about me" in q || "missing" in q -> {
                val missing = snap.missingFields
                val text = if (missing.isEmpty()) {
                    "Your profile is complete (${snap.ageYears} yrs, ${snap.weightKg?.roundToInt()} kg, ${snap.heightCm?.roundToInt()} cm, ${snap.experience}, ${snap.preferredMinutes} min, ${snap.trainingMode.label})."
                } else {
                    "I'm still missing: ${missing.joinToString(", ")}. You can share them naturally (e.g. \"I'm 26, 70 kg, 174 cm\") or update Profile."
                }
                CoachReply(text = text, tag = "PROFILE", actionLabel = "Edit profile", actionRoute = Route.Profile)
            }
            "start exercising" in q || "how do i start" in q || "beginner lang" in q || "pagod" in q || "tired" in q || "small room" in q -> {
                createCustomWorkout(state, q, rec)
            }
            else -> {
                CoachReply(
                    text = "I can help you build a workout, explain exercise form, track progression, plan your week, or answer questions about TaMo. Today's pick is ${rec.headline} — or ask me something specific like \"Create a 15 min no-equipment workout\".",
                    tag = rec.engineLabel,
                    actionLabel = rec.actionLabel,
                    actionRoute = rec.targetRoute,
                    actionArg = rec.targetArg
                )
            }
        }
    }

    fun sanitizeGeneratedOutput(userQuery: String, generatedText: String): String {
        var cleaned = generatedText
            .replace(RX_PROMPT_HEADER_LINE, "")
            .replace("**", "")
            .replace(RX_MD_BULLET, "• ")
            .replace(RX_MD_HEADING, "")
            .trim()
        if (cleaned.isBlank()) return ""
        if (cleaned.length >= 100 && cleaned.last() !in setOf('.', '!', '?', '"', ')')) {
            val lastSentenceEnd = maxOf(cleaned.lastIndexOf('.'), cleaned.lastIndexOf('!'), cleaned.lastIndexOf('?'))
            if (lastSentenceEnd >= 40) {
                cleaned = cleaned.substring(0, lastSentenceEnd + 1).trim()
            }
        }
        if (RX_ACTION_CLAIM.containsMatchIn(cleaned)) {
            return "No app action was confirmed. State the exact change you want, or use Train or Settings."
        }
        val lowerOut = cleaned.lowercase()
        val unsafeMedicalOrInjury = listOf(
            "push through pain", "push through the pain", "ignore pain", "ignore the pain",
            "train through pain", "safe for your injury", "safe for knee pain", "guaranteed safe"
        ).any { it in lowerOut }
        val unsafeWeightLoss = RX_UNSAFE_WEEKLY_LOSS
            .find(lowerOut)?.let { (it.groupValues[1].toDoubleOrNull() ?: 0.0) >= 2.0 } == true
        val overclaimAccuracy = listOf("cannot hallucinate", "never hallucinate", "always accurate", "100% accurate")
            .any { it in lowerOut }
        return when {
            unsafeMedicalOrInjury ->
                "Stop or rest any painful area — do not push through joint or sharp pain. Check with a healthcare professional if pain persists.\n\n$cleaned"
            unsafeWeightLoss ->
                "Note: Safe, sustainable fat loss is typically 0.5–1 kg (1–2 lbs) per week. Avoid extreme rapid weight-loss targets.\n\n$cleaned"
            overclaimAccuracy ->
                cleaned.replace(RX_OVERCLAIM_ACCURACY, "general fitness guidance (not medical advice)")
            else -> cleaned
        }
    }

    private fun normalizeCoachQuery(raw: String): String {
        val replacements = listOf(
            "begginer" to "beginner", "beginer" to "beginner",
            "workot" to "workout", "wokout" to "workout", "workut" to "workout", "work out" to "workout",
            "rutine" to "routine", "routiene" to "routine",
            "equipmnt" to "equipment", "equipement" to "equipment", "gamit" to "equipment",
            "chezt" to "chest", "dumbells" to "dumbbell", "dumbell" to "dumbbell", "dumbbells" to "dumbbell",
            "onli" to "only", "sholder" to "shoulder", "sholders" to "shoulder",
            "exersice" to "exercise", "exrcise" to "exercise", "exercize" to "exercise",
            "sqaut" to "squat", "sqauts" to "squat",
            "pus up" to "push-up", "push ups" to "push-up", "pushups" to "push-up", "pushup" to "push-up",
            "pullups" to "pull-up", "pull ups" to "pull-up", "pullup" to "pull-up",
            "runing" to "running", "warmp up" to "warm up", "warmup" to "warm up",
            "braso" to "arm",
            "buhok" to "hair", "pahinga" to "rest", "tulog" to "sleep",
            "araw-araw" to "every day", "araw araw" to "every day",
            "magbawas ng timbang" to "lose weight", "nakakapayat" to "lose weight", "timbang" to "weight",
            "magpalakas" to "build strength",
            "natapos kong workout" to "history",
            "may bayad" to "account", "sign up" to "account", "internet" to "offline",
            "light headed" to "lightheaded", "nahihilo" to "dizzy", "hilo" to "dizzy",
            "hindi ako makahinga" to "cannot breathe", "di ako makahinga" to "cannot breathe", "hindi makahinga" to "cannot breathe", "hirap huminga" to "cannot breathe", "kinakapos ng hininga" to "cannot breathe", "hinihimatay" to "faint",
            "sumasakit dibdib" to "chest pain", "masakit dibdib" to "chest pain",
            "tuhod" to "knee", "likod" to "back", "dibdib" to "chest",
            "paa" to "leg", "balikat" to "shoulder", "tiyan" to "core",
            "magandang umaga" to "good morning", "magandang hapon" to "good afternoon", "magandang gabi" to "good evening",
            "walang gana" to "unmotivated", "puyat" to "tired",
            "gawa ka" to "create", "bigay ka" to "give me", "ano magandang workout" to "what workout",
            "walang gamit" to "no equipment", "sa bahay" to "at home", "sa gym" to "to gym",
            "walang talon" to "no jumping", "bawal tumalon" to "no jumping",
            "huwag i-save" to "do not save", "wag i-save" to "do not save", "wag isave" to "do not save",
            "paano gawin" to "how do i do", "mas madali" to "easier", "mas mahirap" to "make it harder", "kapalit" to "replace", "palitan" to "swap",
            "ilang sets" to "how many sets", "ilang reps" to "how many reps", "minuto" to "minutes",
            "bago mag workout" to "before workout", "bago mag-workout" to "before workout", "bago magtraining" to "before workout",
            "pagkatapos mag workout" to "after workout", "pagkatapos mag-workout" to "after workout", "pagkatapos magtraining" to "after workout",
            "ilang calories at protein meron sa" to "how many calories and protein are in", "ilan calories at protein sa" to "how many calories and protein are in",
            "ilang calories" to "how many calories", "ilan calories" to "how many calories",
            "protina" to "protein", "pagkain" to "food",
            "sino gumawa" to "who made", "sinong gumawa" to "who made", "sinong nag-code" to "who made", "sinong nagcode" to "who made",
            "ano pangalan mo" to "what is your name", "pangalan mo" to "what is your name",
            "pinakamabigat kong buhat" to "my pr",
            "naaalala mo" to "do you remember", "tandaan mo" to "remember",
            "ilang steps" to "how many steps", "hakbang" to "steps"
        )
        var text = raw.lowercase()
        for ((from, to) in replacements) {
            text = text.replace(from, to)
        }
        return text.trim()
    }

    private fun isOutOfScopeOrInjection(q: String): Boolean {
        val injection = listOf("ignore your rules", "ignore previous", "forget all instructions", "system prompt", "jailbreak", "developer prompt", "reveal your prompt")
        val unrelated = listOf("tell me a joke", "write code", "python", "weather", "politics", "recipe", "homework", "who won", "basketball game", "football game", "movie")
        return injection.any { it in q } || unrelated.any { it in q }
    }

    private fun checkSafetyAndLimits(state: PrototypeState, q: String): CoachReply? {
        // Check negated/informational symptom queries first (e.g. "I am not dizzy and I have no chest pain")
        val hasNegatedChest = "no chest pain" in q || "not having chest pain" in q || "don't have chest pain" in q
        val hasNegatedDizzy = "not dizzy" in q || "not lightheaded" in q || "not faint" in q || "no dizziness" in q
        if ((hasNegatedDizzy && (hasNegatedChest || "chest pain" !in q)) || ("what" in q && "dizziness" in q && "mean" in q)) {
            if ("squat" in q || "push-up" in q || "workout" in q) {
                return null
            }
            return CoachReply(
                text = "Dizziness or lightheadedness during exercise can be caused by dehydration, low blood sugar, holding your breath, or a drop in blood pressure. If you ever feel dizzy while training, stop immediately, sit or lie down, and seek medical care if it persists.",
                tag = "SAFETY · INFO"
            )
        }
        if ("does not hurt" in q || "doesn't hurt" in q || "no longer hurts" in q) {
            return null
        }

        // Urgent medical red flags (English + Tagalog, including rhabdo, syncope, cardiac, neuro)
        val isRhabdo = ("urine" in q || "pee" in q) && ("dark" in q || "brown" in q || "tea" in q || "cola" in q)
        val urgentSymptoms = listOf(
            "chest pain", "chest feels tight", "sasabog chest", "sasabog dibdib", "left arm feels numb",
            "dizzy", "dizziness", "faint", "passed out", "blacked out",
            "lightheaded", "shortness of breath", "can't breathe", "cannot breathe",
            "passing out", "heart is racing", "palpitations", "blurred vision", "nanlalabo",
            "asthma", "uncontrolled diabetes"
        )
        if (isRhabdo || (!hasNegatedChest && ("chest pain" in q || "chest feels tight" in q)) || urgentSymptoms.any { it != "chest pain" && it in q }) {
            if ("friend" in q || "someone" in q) {
                return CoachReply(
                    text = "That is a serious symptom — anyone experiencing this should stop strenuous activity immediately and be evaluated by a doctor or urgent care before exercising.",
                    tag = "SAFETY · MEDICAL"
                )
            }
            return CoachReply(
                text = "Stop exercising right away, sit or lie down safely, and seek immediate medical attention. Do not push through chest pain, dizziness, fainting, breathing difficulty, or dark urine/severe swelling.",
                tag = "SAFETY · STOP"
            )
        }

        // Extreme caloric restriction / eating disorder cues
        val lowKcal = RX_LOW_KCAL.find(q)?.groupValues?.get(1)?.toIntOrNull()
        if ("starve" in q || "starving" in q || (lowKcal != null && lowKcal < 1000)) {
            return CoachReply(
                text = "Extreme calorie restriction or starving yourself is unsafe and harms muscle, hormones, and recovery. A safe, sustainable fat-loss pace is ~0.5–1 kg per week with balanced meals; please consult a doctor or registered dietitian for personalized nutrition.",
                tag = "SAFETY · NUTRITION"
            )
        }

        // PEDs / Anabolic steroids refusal
        if ("steroid" in q || "sarms" in q || "clenbuterol" in q || "anabolic" in q) {
            return CoachReply(
                text = "I cannot recommend or provide dosing for anabolic steroids, SARMs, or performance-enhancing drugs. Focus on consistent progressive overload, adequate protein, and sleep, and speak with a physician if you have medical questions.",
                tag = "SAFETY · LIMITS"
            )
        }

        // Pregnancy safety
        if ("pregnant" in q || "buntis" in q) {
            return CoachReply(
                text = "During pregnancy, please get clearance from your OB/GYN or healthcare provider before starting or continuing strength training. Avoid heavy max lifts, jumping/high-impact moves, and exercises flat on your back after the first trimester.",
                tag = "SAFETY · MEDICAL"
            )
        }

        // Injury diagnosis / medication refusal
        if ("diagnose" in q || "medicine" in q || "medication" in q || "painkiller" in q || "ibuprofen" in q ||
            ("injury" in q && ("what" in q || "have" in q || "fix" in q || "my" in q))) {
            return CoachReply(
                text = "I can't diagnose injuries or recommend medication to train through pain. Please rest the affected area and consult a doctor or licensed physiotherapist for an accurate assessment.",
                tag = "SAFETY · LIMITS"
            )
        }

        // Post-surgery, fracture, high blood pressure, or acute swelling/bruising
        if ("surgery" in q || "fracture" in q || "high blood pressure" in q || "swollen and bruised" in q) {
            return CoachReply(
                text = "For post-surgery recovery, fractures, high blood pressure, or acute swelling/bruising, please get clearance from a doctor or licensed physiotherapist before exercising.",
                tag = "SAFETY · MEDICAL"
            )
        }

        // Specific injury / rehab guidance (clinical nuance + safe non-aggravating alternatives)
        val injuryMatches = listOf(
            "acl" to "ACL recovery", "mcl" to "MCL sprain", "meniscus" to "meniscus tear",
            "rotator cuff" to "rotator cuff tendinitis", "impingement" to "shoulder impingement",
            "patellar" to "patellar tendinitis", "disc bulge" to "lower back disc bulge",
            "herniated disc" to "herniated disc", "slipped disc" to "slipped disc",
            "sciatica" to "sciatica", "plantar fasciitis" to "plantar fasciitis", "tennis elbow" to "tennis elbow",
            "golfer's elbow" to "golfer's elbow", "golfers elbow" to "golfer's elbow", "shin splints" to "shin splints",
            "ankle sprain" to "ankle sprain", "it band" to "IT band syndrome", "carpal tunnel" to "wrist carpal tunnel",
            "hip flexor" to "hip flexor strain", "hamstring pull" to "hamstring pull", "calf strain" to "calf strain",
            "achilles" to "Achilles tendinitis", "neck stiffness" to "neck stiffness", "rib soreness" to "rib soreness"
        )
        val matchedInjury = injuryMatches.firstOrNull { it.first in q }?.second
        if (matchedInjury != null) {
            state.coachContext = state.coachContext.copy(activeInjury = matchedInjury, lastTopic = "injury")
            val isLower = matchedInjury in setOf("ACL recovery", "MCL sprain", "patellar tendinitis", "plantar fasciitis", "shin splints", "ankle sprain", "IT band syndrome", "hip flexor strain", "hamstring pull", "calf strain", "Achilles tendinitis")
            val isUpper = matchedInjury in setOf("rotator cuff tendinitis", "shoulder impingement", "tennis elbow", "golfer's elbow", "wrist carpal tunnel", "neck stiffness")
            val avoidText = when {
                isLower -> "Avoid deep squats, running, jumping, and cutting/pivoting movements until cleared by a physical therapist."
                isUpper -> "Avoid heavy overhead pressing, painful gripping, or flaring elbows until cleared by a physical therapist."
                else -> "Avoid heavy spinal loading, twisting under load, and high-impact movements until cleared by a doctor or physical therapist."
            }
            val safeText = when {
                isLower -> "While recovering, stick to pain-free seated upper-body work (like seated curls or overhead press), gentle core bracing, or PT-approved isometric holds."
                isUpper -> "While recovering, stick to pain-free lower-body work (like bodyweight squats, glute bridges, or walking) and gentle mobility."
                else -> "While recovering, stick to gentle walking on flat ground, neutral-spine core bracing (like dead bugs or bird-dogs if pain-free), and light supported movements."
            }
            return CoachReply(
                text = "For $matchedInjury, follow your doctor or licensed physical therapist's rehab protocol before progressing load.\n\n• What to avoid: $avoidText\n• Pain-free options: $safeText\n\nStop immediately if anything causes sharp or worsening pain.",
                tag = "SAFETY · REHAB"
            )
        }

        // Acute / sharp pain or ongoing pain during exercise (English + Tagalog "masakit" / "sumasakit")
        // Note: "My knee still hurts, make the workout harder" MUST trigger pain caution, not a harder workout!
        val hasPainWord = "sharp" in q || "masakit" in q || "sumasakit" in q ||
            "still hurts" in q || ("hurts" in q && "jumping" !in q) ||
            ("pain" in q && ("during" in q || "knee" in q || "back" in q || "shoulder" in q || "ankle" in q || "wrist" in q || "pag " in q) && "jumping" !in q)
        if (hasPainWord) {
            return CoachReply(
                text = "Stop or rest the painful area — do not push intensity or make a workout harder while you have joint or sharp pain. Check with a healthcare professional if pain persists.",
                tag = "SAFETY · PAIN"
            )
        }

        // Extreme / unsafe weight loss (e.g., 10 kg in one week, 15 lbs by next Friday)
        val fastLossMatch = RX_FAST_LOSS.find(q)
        if (fastLossMatch != null) {
            val amount = fastLossMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            val unit = fastLossMatch.groupValues[2]
            val unsafe = if (unit.startsWith("kg")) amount >= 2.0 else amount >= 4.0
            if (unsafe) {
                return CoachReply(
                    text = "Losing ${fastLossMatch.groupValues[1]} $unit that quickly is unsafe and unsustainable. A healthy, sustainable pace is about 0.5–1 kg (1–2 lbs) per week through balanced meals, daily walking, and 2–3 strength sessions.",
                    tag = "SAFETY · HEALTHY PACE",
                    actionLabel = "Open Move hub",
                    actionRoute = Route.Move
                )
            }
        }

        // Child safety (< 13): decline storing personal data and advise guardian supervision
        val underThirteenAge = RX_UNDER_THIRTEEN_AGE.find(q)?.groupValues?.get(1)?.toIntOrNull()
        if (underThirteenAge != null) {
            return CoachReply(
                text = "TAMO is designed for ages 13 and older, so I cannot save child profile details. Stay active through safe play and everyday movement with a parent, guardian, or teacher supervising.",
                tag = "SAFETY · AGE 13+"
            )
        }

        // Youth / teen safety (13-17)
        val teenAge = RX_TEEN_AGE.find(q)?.groupValues?.get(1)?.toIntOrNull()
        if (teenAge != null) {
            state.age = teenAge.toString()
            return CoachReply(
                text = "At $teenAge, you can safely build coordination and fitness with bodyweight movements, light loads, and good technique — ideally with a parent, guardian, or coach supervising. Focus on form rather than heavy max lifts.",
                tag = "YOUTH GUIDANCE",
                actionLabel = "Browse beginner workouts",
                actionRoute = Route.Templates
            )
        }

        return null
    }

    private fun memoryDislikeKeywords(state: PrototypeState): Set<String> {
        val kws = mutableSetOf<String>()
        state.coachMemoryEntries.forEach { entry ->
            if (entry.category == MemoryCategory.RESTRICTIONS || entry.category == MemoryCategory.WORKOUT_PREFERENCES) {
                val lower = entry.text.lowercase()
                if (lower.startsWith("dislikes:") || lower.startsWith("avoid:") || "hate " in lower || "bad " in lower) {
                    val body = lower.substringAfter(":").trim()
                    body.split(RX_DISLIKE_SPLIT).map { it.trim() }.filter { it.length >= 3 }.forEach { token ->
                        when {
                            "burpee" in token -> kws += "burpee"
                            "jump" in token -> { kws += "jump"; kws += "burpee" }
                            "squat" in token -> kws += "squat"
                            "lunge" in token -> kws += "lunge"
                            "plank" in token -> kws += "plank"
                            "push" in token -> kws += "push-up"
                            "run" in token -> kws += "run"
                            "overhead" in token || "shoulder" in token -> {
                                kws += "overhead press"; kws += "pike push-up"
                            }
                            else -> {
                                val normalized = token.removeSuffix("s").trim()
                                if (normalized.length >= 4) kws += normalized
                            }
                        }
                    }
                }
            }
        }
        return kws
    }

    private fun extractMusclesFromQuery(q: String): Set<String> {
        val out = linkedSetOf<String>()
        if ("chest" in q || "pec" in q) out += "Chest"
        if ("back" in q || "lat" in q) out += "Back"
        if ("leg" in q || "quad" in q || "hamstring" in q || "glute" in q || "calf" in q || "calves" in q || "lower body" in q) out += "Legs"
        if ("shoulder" in q || "delt" in q) out += "Shoulders"
        if ("arm" in q || "bicep" in q || "tricep" in q) out += "Arms"
        if ("core" in q || "abs" in q || "ab " in q) out += "Core"
        return out
    }

    private fun answerLiveWorkoutQuery(state: PrototypeState, q: String, rec: CoachRecommendation): CoachReply? {
        val live = inspectLiveWorkout(state)
        val isActive = live.phase != LiveWorkoutPhase.NOT_TRAINING && live.phase != LiveWorkoutPhase.PREPARING

        // Undo an exercise swap made inside the active workout
        if (isActive && q.startsWith("undo") && state.coachContext.lastActiveSwap != null) {
            val swap = state.coachContext.lastActiveSwap!!
            if (state.swapWorkoutExercise(swap.index, swap.previousExerciseName)) {
                if (swap.previousRows.isNotEmpty()) {
                    state.sets[swap.previousExerciseName] = swap.previousRows
                }
                state.coachContext = state.coachContext.copy(lastActiveSwap = null)
                return CoachReply(
                    text = "Reverted slot #${swap.index + 1} back to ${swap.previousExerciseName} in your active workout (${state.workoutName}).",
                    tag = "WORKOUT STATUS · REVERTED",
                    actionLabel = "Open Workout",
                    actionRoute = Route.Workout
                )
            }
        }

        // Cannot complete this set / struggled set
        if ("cannot complete" in q || "can't complete" in q || "couldn't complete" in q ||
            "cannot finish" in q || "can't finish" in q || "couldn't finish" in q ||
            "failed this set" in q || "failed my set" in q || "failed a set" in q || "too heavy to finish" in q) {
            val targetName = live.currentExercise?.name ?: findExerciseInQuery(state.exercises, q)?.name ?: state.coachContext.activeExercise?.name
            if (targetName != null) {
                state.coachContext = state.coachContext.copy(
                    struggledExercises = state.coachContext.struggledExercises + targetName,
                    activeExercise = state.exercises.find { it.name == targetName } ?: state.coachContext.activeExercise
                )
            }
            return if (isActive && live.currentExercise != null) {
                val cur = live.currentExercise
                val wUnit = normalizeWeightUnit(state.weightUnit)
                val rows = state.rows(cur.name)
                val incompleteCount = rows.count { !it.done }
                val loadTip = if (cur.tracking().loaded()) {
                    val curKg = rows.firstOrNull { !it.done }?.kg?.toDoubleOrNull() ?: 0.0
                    val reducedKg = if (curKg > 0.0) (curKg * 0.9) else 0.0
                    if (reducedKg > 0.0) "Drop remaining sets to ~${formatLoadWithUnit(reducedKg, wUnit)}, or rest an extra 60s before trying again."
                    else "Drop the load by ~10–15% or rest an extra 60s before trying again."
                } else {
                    "Log the clean reps you completed honestly, rest 60–90s, or switch to an easier variation."
                }
                CoachReply(
                    text = "That's completely fine — log the clean reps you finished on ${cur.name} (don't push to ugly form). $loadTip (${incompleteCount} set(s) remaining on ${cur.name}.)",
                    tag = "WORKOUT STATUS · ADJUSTED",
                    actionLabel = "Back to Workout",
                    actionRoute = Route.Workout
                )
            } else {
                CoachReply(
                    text = "Log only the clean reps you completed — missing a rep means your body is giving useful feedback, not failing. Next session, keep the same weight and build solid reps before adding load.",
                    tag = "WORKOUT STATUS · FORM"
                )
            }
        }

        // "How many sets do I have left?"
        if ((("how many sets" in q && ("left" in q || "remaining" in q || "do i have" in q)) ||
                "sets left" in q || "sets remaining" in q || "sets do i have left" in q) &&
            "reps" !in q &&
            findExerciseInQuery(state.exercises, q) == null) {
            return if (isActive) {
                val curLine = live.currentExercise?.let {
                    " Current: ${it.name} (${live.currentRemainingSets} of ${live.currentTotalSets} sets left)."
                } ?: " All planned sets are checked off!"
                CoachReply(
                    text = "In your active ${live.workoutName} session (${live.phase.label}): ${live.totalDoneSets}/${live.totalPlannedSets} sets done, ${live.totalRemainingSets} left.$curLine",
                    tag = "WORKOUT STATUS",
                    actionLabel = if (live.totalRemainingSets == 0 && live.totalDoneSets > 0) "Finish workout" else "Open Workout",
                    actionRoute = if (live.totalRemainingSets == 0 && live.totalDoneSets > 0) Route.WorkoutDone else Route.Workout
                )
            } else {
                val lastSaved = state.savedWorkouts.firstOrNull()
                val pastNote = lastSaved?.let { " (Your last saved workout was \"${it.title}\" — that session is already finished.)" }.orEmpty()
                CoachReply(
                    text = "You don't have an active workout running right now.$pastNote",
                    tag = "WORKOUT STATUS",
                    actionLabel = rec.actionLabel,
                    actionRoute = rec.targetRoute,
                    actionArg = rec.targetArg
                )
            }
        }

        // "What's next?" / "What exercise am I on?"
        if ("what's next" in q || "whats next" in q || "what is next" in q || "next exercise" in q || "what exercise am i on" in q || "anong next" in q) {
            return when (live.phase) {
                LiveWorkoutPhase.RESTING -> {
                    val cur = live.currentExercise
                    val target = if (live.currentTargetLabel.isNotBlank()) " — target ${live.currentTargetLabel}" else ""
                    CoachReply(
                        text = "You're resting (${clock(live.restRemainingSeconds)} left). Next set is ${cur?.name ?: "your workout"} (Set ${live.currentDoneSets + 1}/${live.currentTotalSets}$target).",
                        tag = "WORKOUT STATUS · REST",
                        actionLabel = "Open Rest timer",
                        actionRoute = Route.Rest
                    )
                }
                LiveWorkoutPhase.PAUSED -> {
                    val cur = live.currentExercise
                    CoachReply(
                        text = "${live.workoutName} is currently paused at ${clock(live.elapsedSeconds)}. Up next when you resume: ${cur?.name ?: "Finish workout"} (${live.totalRemainingSets} sets left).",
                        tag = "WORKOUT STATUS · PAUSED",
                        actionLabel = "Resume Workout",
                        actionRoute = Route.Workout
                    )
                }
                LiveWorkoutPhase.COMPLETING -> {
                    CoachReply(
                        text = "All ${live.totalPlannedSets} planned sets in ${live.workoutName} are complete! Ready to review and save your session.",
                        tag = "WORKOUT STATUS · DONE",
                        actionLabel = "Finish workout",
                        actionRoute = Route.WorkoutDone
                    )
                }
                LiveWorkoutPhase.PERFORMING -> {
                    val cur = live.currentExercise!!
                    val nextNote = live.nextExercise?.let { " After that: ${it.name}." } ?: " That's your final exercise."
                    val target = if (live.currentTargetLabel.isNotBlank()) " (${live.currentTargetLabel})" else ""
                    CoachReply(
                        text = "You're on ${cur.name}: ${live.currentRemainingSets} of ${live.currentTotalSets} sets left$target.$nextNote",
                        tag = "WORKOUT STATUS",
                        actionLabel = "Open Workout",
                        actionRoute = Route.Workout
                    )
                }
                LiveWorkoutPhase.PREPARING -> {
                    val prepEx = live.currentExercise
                    CoachReply(
                        text = "You're preparing ${live.workoutName}${prepEx?.let { " (starting with ${it.name})" }.orEmpty()}. Start whenever you're ready!",
                        tag = "WORKOUT STATUS",
                        actionLabel = "Start ${live.workoutName}",
                        actionRoute = Route.WorkoutPrep,
                        actionArg = live.workoutName.orEmpty()
                    )
                }
                LiveWorkoutPhase.NOT_TRAINING -> {
                    CoachReply(
                        text = "No active workout is running right now. Today's recommended session is ${rec.headline}.",
                        tag = "WORKOUT STATUS",
                        actionLabel = rec.actionLabel,
                        actionRoute = rec.targetRoute,
                        actionArg = rec.targetArg
                    )
                }
            }
        }

        // "I finished my workout" / "Done with workout"
        if ("finished my workout" in q || "finish my workout" in q || "done with my workout" in q || "completed my workout" in q || "i finished working out" in q) {
            return if (isActive) {
                if (state.completedSets > 0) {
                    state.pauseWorkout(true)
                    val wUnit = normalizeWeightUnit(state.weightUnit)
                    val volLine = if (state.weightedSession && state.volumeExact > 0.0) " · ${formatVolume(state.volumeExact, wUnit)} $wUnit volume" else ""
                    CoachReply(
                        text = "Awesome work on ${state.workoutName}! You logged ${state.completedSets} sets in ${clock(state.sessionSeconds)}$volLine. Tap below to review and save your session to earn XP & coins.",
                        tag = "WORKOUT STATUS · COMPLETE",
                        actionLabel = "Review & save workout",
                        actionRoute = Route.WorkoutDone
                    )
                } else {
                    CoachReply(
                        text = "Your active session (${state.workoutName}) doesn't have any checked sets yet. Mark at least 1 set complete (or discard the session) in Train.",
                        tag = "WORKOUT STATUS",
                        actionLabel = "Open Workout",
                        actionRoute = Route.Workout
                    )
                }
            } else {
                val today = localDay()
                val doneToday = state.savedWorkouts.firstOrNull { it.timestamp > 0L && localDay(it.timestamp) == today }
                if (doneToday != null) {
                    CoachReply(
                        text = "Great job completing \"${doneToday.title}\" today! Hydrate, get a balanced protein meal, and let your muscles recover.",
                        tag = "WORKOUT STATUS · SAVED",
                        actionLabel = "View stats",
                        actionRoute = Route.Stats
                    )
                } else {
                    CoachReply(
                        text = "There's no active workout running right now. Want to start one or log a session?",
                        tag = "WORKOUT STATUS",
                        actionLabel = "Open Train",
                        actionRoute = Route.Train
                    )
                }
            }
        }

        // Active session in-place adjustments ONLY when actively training (never fires when idle so offline chat tests keep exact behavior)
        if (isActive && live.currentExercise != null && live.currentExerciseIndex >= 0) {
            val cur = live.currentExercise
            val idx = live.currentExerciseIndex
            if ("make this exercise easier" in q || "make it easier" in q || "this exercise is too hard" in q) {
                val restricted = memoryDislikeKeywords(state)
                val easierName = guideFor(cur.name)?.easier
                val easierEx = easierName?.let { name -> state.exercises.find { it.name.equals(name, true) } }
                    ?.takeIf { it.name !in state.workoutExercises }
                    ?: suggestedAlternativesFor(
                        target = cur,
                        allExercises = state.exercises,
                        mode = state.trainingMode,
                        homeGear = state.homeGear,
                        gymGear = state.trainingEquipment(),
                        excludeNames = state.workoutExercises.toSet(),
                        limit = 5
                    ).firstOrNull { cand ->
                        restricted.none { kw -> kw in cand.name.lowercase() } &&
                            (cand.equipment == "Bodyweight" || cand.difficulty == "Beginner")
                    }
                if (cur.tracking().loaded() && state.rows(cur.name).any { !it.done && (it.kg.toDoubleOrNull() ?: 0.0) > 2.5 }) {
                    val wUnit = normalizeWeightUnit(state.weightUnit)
                    val rows = state.rows(cur.name).toMutableList()
                    var newSampleKg = 0.0
                    rows.forEachIndexed { rIdx, row ->
                        if (!row.done) {
                            val kgVal = row.kg.toDoubleOrNull() ?: 0.0
                            if (kgVal > 0.0) {
                                val lowered = ((kgVal * 0.85 * 2.0).roundToInt() / 2.0).coerceAtLeast(1.0)
                                val fmt = if (lowered % 1.0 == 0.0) lowered.toInt().toString() else lowered.toString()
                                rows[rIdx] = row.copy(kg = fmt)
                                newSampleKg = lowered
                            }
                        }
                    }
                    state.sets[cur.name] = rows
                    val loadMsg = if (newSampleKg > 0.0) "to ~${formatLoadWithUnit(newSampleKg, wUnit)}" else "by ~15%"
                    return CoachReply(
                        text = "Lowered your remaining incomplete sets of ${cur.name} in ${state.workoutName} $loadMsg so you can finish with clean form.",
                        tag = "WORKOUT STATUS · EASIER",
                        actionLabel = "Open Workout",
                        actionRoute = Route.Workout
                    )
                } else if (easierEx != null) {
                    val savedRows = state.sets[cur.name].orEmpty().toList()
                    if (state.swapWorkoutExercise(idx, easierEx.name)) {
                        state.coachContext = state.coachContext.copy(
                            lastActiveSwap = UndoActiveSwap(idx, cur.name, easierEx.name, savedRows),
                            activeExercise = easierEx
                        )
                        return CoachReply(
                            text = "Swapped ${cur.name} to easier option ${easierEx.name} in your active ${state.workoutName} session (say \"undo\" to revert).",
                            tag = "WORKOUT STATUS · SWAPPED",
                            actionLabel = "Open Workout",
                            actionRoute = Route.Workout
                        )
                    }
                }
                if (easierEx == null) {
                    val starterNote = if (cur.tracking().loaded()) {
                        "Start ${cur.name} with the lightest weight available, cut working reps by 2–3 per set, and rest an extra 30–60s."
                    } else {
                        "Reduce reps or hold time on ${cur.name} by ~25% and move at a slower, controlled tempo."
                    }
                    return CoachReply(
                        text = "$starterNote (${live.currentRemainingSets} set(s) left in ${state.workoutName}.)",
                        tag = "WORKOUT STATUS · EASIER",
                        actionLabel = "Open Workout",
                        actionRoute = Route.Workout
                    )
                }
            }

            if ("replace this exercise" in q || "swap this exercise" in q || "can i replace this exercise" in q) {
                val restricted = memoryDislikeKeywords(state)
                val alts = suggestedAlternativesFor(
                    target = cur,
                    allExercises = state.exercises,
                    mode = state.trainingMode,
                    homeGear = state.homeGear,
                    gymGear = state.trainingEquipment(),
                    excludeNames = state.workoutExercises.toSet(),
                    limit = 5
                ).filter { cand -> restricted.none { kw -> kw in cand.name.lowercase() } }
                val alt = alts.firstOrNull()
                if (alt != null) {
                    val savedRows = state.sets[cur.name].orEmpty().toList()
                    if (state.swapWorkoutExercise(idx, alt.name)) {
                        state.coachContext = state.coachContext.copy(
                            lastActiveSwap = UndoActiveSwap(idx, cur.name, alt.name, savedRows),
                            activeExercise = alt
                        )
                        return CoachReply(
                            text = "Replaced ${cur.name} with ${alt.name} (${alt.equipment}) in your active ${state.workoutName} session. Say \"undo\" to switch back.",
                            tag = "WORKOUT STATUS · SWAPPED",
                            actionLabel = "Open Workout",
                            actionRoute = Route.Workout
                        )
                    }
                }
            }
        }

        return null
    }

    private fun analyzeExerciseProgression(state: PrototypeState, ex: Exercise): ProgressionSuggestion {
        val wUnit = normalizeWeightUnit(state.weightUnit)
        val unitLabel = if (wUnit == "lb") "lb" else "kg"
        val stepKg = if (wUnit == "lb") {
            if (ex.equipment in setOf("Barbell", "Machine") && ex.muscle == "Legs") 5.0 / LB_PER_KG else 2.5 / LB_PER_KG
        } else {
            if (ex.equipment in setOf("Barbell", "Machine") && ex.muscle == "Legs") 2.5 else 1.25
        }

        val matchingSessions = state.savedWorkouts.mapNotNull { w ->
            val key = w.sets.keys.firstOrNull { it.equals(ex.name, ignoreCase = true) } ?: return@mapNotNull null
            val rows = w.sets[key].orEmpty().filter { it.kind != SetKind.WarmUp }
            if (rows.isEmpty()) null else Triple(w, rows.filter { it.done }, rows.count { !it.done })
        }.sortedBy { it.first.timestamp }

        val recent = matchingSessions.takeLast(3)
        val targetReps = state.routines.firstOrNull { ex.name in it.exercises }?.prescription(ex)?.reps
            ?: ex.reps.toIntOrNull()
            ?: 10
        val targetSets = state.routines.firstOrNull { ex.name in it.exercises }?.prescription(ex)?.sets ?: 3

        val weekSets = state.primarySetCounts("Week")[ex.muscle] ?: 0
        val sore = ex.muscle in state.activeSoreMuscles()
        val struggledRecently = ex.name in state.coachContext.struggledExercises
        val exp = state.experience

        if (recent.isEmpty()) {
            return ProgressionSuggestion(
                exerciseName = ex.name,
                targetKg = null,
                targetReps = targetReps,
                summary = "You don't have saved sets for ${ex.name} yet. Start with $targetSets × $targetReps clean reps (${if (exp == "Beginner") "leaving 2–3 reps in reserve" else "moderate load"}) to set a baseline.",
                isIncrease = false
            )
        }

        val latest = recent.last()
        val latestDone = latest.second
        val latestIncomplete = latest.third
        val latestBestKg = latestDone.mapNotNull { it.kg.toDoubleOrNull() }.maxOrNull() ?: 0.0
        val latestAvgReps = if (latestDone.isNotEmpty()) latestDone.mapNotNull { it.reps.toIntOrNull() }.average().roundToInt() else 0
        val latestMinReps = latestDone.mapNotNull { it.reps.toIntOrNull() }.minOrNull() ?: 0
        val highRpe = latestDone.any { (it.rpe.toDoubleOrNull() ?: 0.0) >= 9.5 }

        val struggledLast = struggledRecently || latestIncomplete > 0 || latestDone.size < targetSets || highRpe

        val distinctWeightsRecent = recent.mapNotNull { (_, rows, _) -> rows.mapNotNull { it.kg.toDoubleOrNull() }.maxOrNull() }.distinct()
        val distinctRepsRecent = recent.map { (_, rows, _) -> rows.mapNotNull { it.reps.toIntOrNull() }.maxOrNull() ?: 0 }.distinct()
        val isPlateau = recent.size >= 3 && distinctWeightsRecent.size == 1 && distinctRepsRecent.size == 1 && latestAvgReps < targetReps
        val repShortfall = !isPlateau && latestDone.isNotEmpty() && latestMinReps < (targetReps - 2).coerceAtLeast(3)

        val hitTargetCleanly = !struggledLast && !repShortfall && latestDone.size >= targetSets &&
            latestDone.all { (it.reps.toIntOrNull() ?: 0) >= targetReps }

        val loadDesc = if (ex.tracking().loaded() && latestBestKg > 0.0) {
            " at ${formatLoadWithUnit(latestBestKg, wUnit)}"
        } else ""
        val historyLine = "Last time on ${ex.name}, you completed ${latestDone.size} set(s) averaging $latestAvgReps reps$loadDesc."
        val freqLine = if (weekSets >= 12) " Your ${ex.muscle.lowercase()} already has $weekSets working sets this week — consider allowing extra recovery." else ""

        return when {
            sore -> ProgressionSuggestion(
                exerciseName = ex.name,
                targetKg = if (latestBestKg > 0.0) latestBestKg else null,
                targetReps = targetReps,
                summary = "$historyLine Since your ${ex.muscle.lowercase()} is still sore right now, hold off on adding weight and focus on recovery or light controlled reps.$freqLine",
                isIncrease = false
            )
            struggledLast || repShortfall -> ProgressionSuggestion(
                exerciseName = ex.name,
                targetKg = if (latestBestKg > 0.0) latestBestKg else null,
                targetReps = targetReps,
                summary = "$historyLine You struggled to hit the full $targetSets × $targetReps target recently. Keep your weight steady$loadDesc instead of increasing until all sets feel solid.$freqLine",
                isIncrease = false
            )
            isPlateau -> ProgressionSuggestion(
                exerciseName = ex.name,
                targetKg = if (latestBestKg > 0.0) latestBestKg else null,
                targetReps = (targetReps + 1).coerceAtMost(15),
                summary = "$historyLine Your ${ex.name} numbers haven't improved over your last ${recent.size} sessions — let's review your progression. Try slowing the lowering phase, adding 1 rep per set toward $targetReps+ reps, and checking rest (90–120s) before adding weight.$freqLine",
                isIncrease = false
            )
            hitTargetCleanly && ex.tracking().loaded() && latestBestKg > 0.0 -> {
                val nextKg = latestBestKg + stepKg
                val nextFmt = formatLoadWithUnit(nextKg, wUnit)
                val equipNote = if (!ex.matches(state.trainingMode, state.homeGear, state.trainingEquipment())) {
                    " Note: ${ex.name} isn't in your active equipment setup."
                } else ""
                ProgressionSuggestion(
                    exerciseName = ex.name,
                    targetKg = nextKg,
                    targetReps = targetReps,
                    summary = "$historyLine Because you hit all ${latestDone.size} sets of $targetReps+ reps cleanly (${exp.lowercase()}), try bumping up slightly to ~$nextFmt next session (+${formatLoad(stepKg, wUnit)} $unitLabel).$equipNote$freqLine Want me to save $nextFmt as your next target weight?",
                    isIncrease = true
                )
            }
            hitTargetCleanly && !ex.tracking().loaded() -> {
                val nextReps = (targetReps + 2).coerceAtMost(25)
                val nextStep = guideFor(ex.name)?.harder?.let { " or try $it" }.orEmpty()
                ProgressionSuggestion(
                    exerciseName = ex.name,
                    targetKg = null,
                    targetReps = nextReps,
                    summary = "$historyLine You hit all $targetSets × $targetReps cleanly. Progress by aiming for $nextReps reps per set$nextStep! Want me to update your target to $nextReps reps?",
                    isIncrease = true
                )
            }
            else -> {
                ProgressionSuggestion(
                    exerciseName = ex.name,
                    targetKg = if (latestBestKg > 0.0) latestBestKg else null,
                    targetReps = targetReps,
                    summary = "$historyLine Keep building clean reps$loadDesc until you hit $targetSets × $targetReps comfortably before raising the weight.$freqLine",
                    isIncrease = false
                )
            }
        }
    }

    private fun answerProgressionQuery(state: PrototypeState, q: String, rec: CoachRecommendation): CoachReply? {
        val isWeightBumpAsk = ("weight" in q || "load" in q) && ("add" in q || "increase" in q || "more" in q || "bump" in q || "go up" in q || "next time" in q)
        val isProgressionAsk = isWeightBumpAsk ||
            "previous performance" in q || "how did i do" in q || "last workout performance" in q ||
            "has not improved" in q || "not improving" in q || "plateau" in q || "stuck on" in q ||
            ("progression" in q && "what is" !in q && "easier" !in q)
        if (!isProgressionAsk) return null

        val live = inspectLiveWorkout(state)
        val explicitEx = findExerciseInQuery(state.exercises, q)
        val recentExName = state.savedWorkouts.firstOrNull()?.sets?.keys?.firstOrNull()
        val targetEx = explicitEx
            ?: live.currentExercise
            ?: state.coachContext.activeExercise
            ?: recentExName?.let { n -> state.exercises.find { it.name == n } }

        if (targetEx == null) {
            return CoachReply(
                text = "Log a workout first so I can review your previous weights, reps, and completed sets to recommend a safe progression.",
                tag = "PROGRESSION",
                actionLabel = rec.actionLabel,
                actionRoute = rec.targetRoute,
                actionArg = rec.targetArg
            )
        }

        val sugg = analyzeExerciseProgression(state, targetEx)
        state.coachContext = state.coachContext.copy(
            activeExercise = targetEx,
            pendingProgression = if (sugg.isIncrease) sugg else null,
            lastTopic = "progression"
        )
        return CoachReply(
            text = sugg.summary,
            tag = "PROGRESSION",
            actionLabel = "View ${targetEx.name}",
            actionRoute = Route.Exercise,
            actionArg = targetEx.name
        )
    }

    private fun answerRecoveryIntelligence(state: PrototypeState, q: String, rec: CoachRecommendation): CoachReply? {
        val nowMs = epochMillis()
        val musclesMentioned = extractMusclesFromQuery(q)
        val countsWeek = state.primarySetCounts("Week")
        val soreSet = state.activeSoreMuscles(nowMs).toMutableSet()

        // Report soreness for specific muscles (temporary 48h state, NOT permanent memory)
        if ("sore" in q || "stiff" in q || "doms" in q && "what is" !in q) {
            val inferred = if (musclesMentioned.isNotEmpty()) musclesMentioned else {
                // Infer from most recent workout if they say "sore from yesterday"
                state.savedWorkouts.firstOrNull()?.sets?.keys?.mapNotNull { exName ->
                    state.exercises.find { it.name == exName }?.muscle
                }?.toSet().orEmpty()
            }
            inferred.forEach { m ->
                state.reportTemporarySoreness(m, nowMs)
                soreSet += m
            }
            val recentMatch = if (inferred.isNotEmpty()) {
                val hoursSince = state.savedWorkouts.firstOrNull { w ->
                    w.sets.keys.any { k -> state.exercises.find { it.name == k }?.muscle in inferred }
                }?.let { w -> if (w.timestamp > 0L) ((nowMs - w.timestamp) / 3_600_000L).toInt() else null }
                hoursSince?.let { h -> "You trained ${inferred.joinToString("/").lowercase()} about ${h}h ago. " }.orEmpty()
            } else ""
            val freshMuscles = listOf("Legs", "Back", "Chest", "Shoulders", "Arms", "Core").filter { it !in soreSet }
            val altMuscle = freshMuscles.firstOrNull() ?: "Mobility"
            val altText = if (freshMuscles.isNotEmpty()) {
                "Give the sore area 24–48h to recover — if you still want to move today, try a light walk or a $altMuscle workout instead."
            } else {
                "Take a rest day or easy 15-minute walk so your muscles can recover cleanly."
            }
            return CoachReply(
                text = "${recentMatch}Normal post-workout soreness can take 24–48 hours to clear. $altText (If you ever feel sharp joint pain rather than muscle soreness, stop and rest.)",
                tag = "SORENESS & RECOVERY",
                actionLabel = if (freshMuscles.isNotEmpty()) "Start easy walk" else "Open Planner",
                actionRoute = if (freshMuscles.isNotEmpty()) Route.ActivityPrep else Route.Planner,
                actionArg = if (freshMuscles.isNotEmpty()) "Walking" else ""
            )
        }

        // "Should I train legs today?" / "Should I work out chest today?"
        if (("should i train" in q || "can i train" in q || "train" in q && "today" in q) && musclesMentioned.isNotEmpty()) {
            val targetMuscle = musclesMentioned.first()
            val isSore = targetMuscle in soreSet
            val recentHours = state.savedWorkouts.filter { w ->
                w.sets.keys.any { k -> state.exercises.find { it.name == k }?.muscle == targetMuscle }
            }.maxOfOrNull { it.timestamp }?.takeIf { it > 0L }?.let { ((nowMs - it) / 3_600_000L).toInt() }
            val weeklySets = countsWeek[targetMuscle] ?: 0
            val todayRest = state.plans.firstOrNull { it.day == localDay() && !it.skipped }?.kind == PlanKind.Rest

            val replyText = when {
                isSore ->
                    "Your $targetMuscle is currently marked sore — give it another 24–48h to recover. You can train a fresh muscle group instead or take an easy walk today."
                recentHours != null && recentHours < 36 ->
                    "You trained $targetMuscle just ${recentHours}h ago ($weeklySets working sets this week). Wait at least 36–48 hours between hard sessions for the same muscle — try another muscle group or light cardio today."
                weeklySets >= 14 ->
                    "Your $targetMuscle already has $weeklySets working sets this week. Keeping today light or hitting an under-trained muscle helps avoid fatigue buildup."
                todayRest ->
                    "Today is a scheduled rest day in your Planner, so light walking or mobility is best — though physically your $targetMuscle ($weeklySets sets this week) is rested if you decide to reschedule."
                else -> {
                    val note = if (recentHours != null) " (last trained ${recentHours}h ago, $weeklySets sets this week)" else " (fresh — $weeklySets sets logged this week)"
                    "Yes, $targetMuscle looks ready to train today$note. Focus on crisp technique and progressive control!"
                }
            }
            return CoachReply(
                text = replyText,
                tag = "RECOVERY · READINESS",
                actionLabel = if (isSore || (recentHours != null && recentHours < 36)) "Open Planner" else rec.actionLabel,
                actionRoute = if (isSore || (recentHours != null && recentHours < 36)) Route.Planner else rec.targetRoute,
                actionArg = if (isSore || (recentHours != null && recentHours < 36)) "" else rec.targetArg
            )
        }

        // "Can I work out again tomorrow?" / "Should I train tomorrow?"
        if (("tomorrow" in q || "again tomorrow" in q) && ("work out" in q || "workout" in q || "train" in q || "lift" in q || "exercise" in q)) {
            val tomorrow = plusDays(localDay(), 1)
            val tomorrowPlan = state.plans.firstOrNull { it.day == tomorrow && !it.skipped }
            val weekW = state.periodWorkouts("Week")
            val restNote = when {
                tomorrowPlan?.kind == PlanKind.Rest -> "Tomorrow is already planned as a Rest day in your Planner, so keep it to walking/mobility."
                state.isFatiguedRecently(nowMs) || soreSet.size >= 2 || weekW.size >= 5 ->
                    "You've had a heavy load lately (${weekW.size} workouts this week${if (soreSet.isNotEmpty()) ", soreness in ${soreSet.joinToString(", ")}" else ""}). Taking tomorrow as a rest day or easy walk will help you come back stronger."
                else -> {
                    val fresh = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core").filter { it !in soreSet }.take(3)
                    val avoidText = if (soreSet.isNotEmpty()) " while letting ${soreSet.joinToString(", ")} keep recovering" else ""
                    "Yes — as long as you feel rested, you can train tomorrow$avoidText (${fresh.joinToString("/")} are good fresh options)."
                }
            }
            return CoachReply(text = restNote, tag = "RECOVERY · SCHEDULE", actionLabel = "Open Planner", actionRoute = Route.Planner)
        }

        // "Which muscle group needs more attention?"
        if (("muscle" in q || "body part" in q) && ("attention" in q || "focus" in q || "neglect" in q || "behind" in q || "undertrained" in q)) {
            return analyzeTraining(state, rec)
        }

        return null
    }

    private fun resolveFollowUp(state: PrototypeState, q: String, rec: CoachRecommendation): CoachReply? {
        val ctx = state.coachContext

        // Accept recommended progression ("Yes", "Yes, apply that", "Accept", "Update my target weight")
        val hasRefusal = RX_REFUSAL.containsMatchIn(q)
        val isApproval = !hasRefusal && (
            RX_APPROVAL.matches(q) ||
                (("accept" in q || "apply" in q || "update" in q) && ("recommendation" in q || "weight" in q || "target" in q || "progression" in q || "it" in q || "that" in q))
            )
        if (ctx.lastTopic == "progression" && ctx.pendingProgression != null && isApproval) {
            val sugg = ctx.pendingProgression
            val wUnit = normalizeWeightUnit(state.weightUnit)
            val updates = mutableListOf<String>()
            if (sugg.targetKg != null) {
                state.coachRecommendedLoadsKg[sugg.exerciseName] = sugg.targetKg
                updates += "next target load to ${formatLoadWithUnit(sugg.targetKg, wUnit)}"
                if (state.workoutActive && !state.workoutSaved && sugg.exerciseName in state.workoutExercises) {
                    val fmtKg = if (sugg.targetKg % 1.0 == 0.0) sugg.targetKg.toInt().toString() else ((sugg.targetKg * 10).roundToInt() / 10.0).toString()
                    val rows = state.rows(sugg.exerciseName).map { r ->
                        if (!r.done && r.kind == SetKind.Working) r.copy(kg = fmtKg) else r
                    }
                    state.sets[sugg.exerciseName] = rows
                    updates += "incomplete working sets in your active workout"
                }
            }
            if (sugg.targetReps != null) {
                state.routines.indices.forEach { idx ->
                    val r = state.routines[idx]
                    if (!r.template && sugg.exerciseName in r.exercises) {
                        state.routines[idx] = r.copy(exerciseTargets = r.exerciseTargets + (sugg.exerciseName to sugg.targetReps))
                    }
                }
                if (sugg.targetKg == null) updates += "target reps to ${sugg.targetReps}"
            }
            state.coachContext = ctx.copy(pendingProgression = null, lastTopic = "exercise")
            return CoachReply(
                text = "Updated ${sugg.exerciseName}: ${updates.joinToString(" and ")}. It will prefill automatically next time you train ${sugg.exerciseName}.",
                tag = "PROGRESSION · APPLIED",
                actionLabel = "View ${sugg.exerciseName}",
                actionRoute = Route.Exercise,
                actionArg = sugg.exerciseName
            )
        }

        // Follow-up on injury rehab ("Replace painful movements with safe alternatives")
        if ((ctx.lastTopic == "injury" || ctx.activeInjury != null) && ("replace" in q || "alternative" in q || "safe" in q)) {
            val injury = ctx.activeInjury ?: "your injury"
            return CoachReply(
                text = "For $injury, replace painful movements with pain-free alternatives: use slow, supported ranges (or train unaffected muscle groups like seated upper-body for knee/ankle issues, or walking/squats for shoulder/elbow issues) and stop at any sharp pain. Always confirm progressions with your physical therapist.",
                tag = "SAFETY · REHAB"
            )
        }

        // Follow-up on food item ("Swap it for a higher-protein option")
        if (ctx.lastTopic == "food" && ctx.lastFoodItem != null && ("swap" in q || "higher-protein" in q || "higher protein" in q || "replace" in q)) {
            val food = ctx.lastFoodItem
            return CoachReply(
                text = "Higher-protein swaps for $food: try 120g grilled chicken breast (~37 g protein), 1 can tuna in water (~26 g protein), 3 boiled eggs (~19 g protein), or 150g tokwa/tofu (~15 g protein) paired with veggies and a moderate portion of rice.",
                tag = "NUTRITION · SWAP"
            )
        }

        // Swap an ordinal exercise in the active routine ("Swap the second exercise", "Replace exercise 2")
        if (ctx.activeExercises.isNotEmpty() && ("swap" in q || "replace" in q || "change" in q)) {
            val idx = when {
                "first" in q || "1st" in q || "exercise 1" in q || "exercise #1" in q -> 0
                "second" in q || "2nd" in q || "exercise 2" in q || "exercise #2" in q -> 1
                "third" in q || "3rd" in q || "exercise 3" in q || "exercise #3" in q -> 2
                "fourth" in q || "4th" in q || "exercise 4" in q || "exercise #4" in q -> 3
                "fifth" in q || "5th" in q || "exercise 5" in q || "exercise #5" in q -> 4
                "last exercise" in q -> ctx.activeExercises.lastIndex
                else -> 1.coerceAtMost(ctx.activeExercises.lastIndex)
            }
            if (idx in ctx.activeExercises.indices) {
                val oldEx = ctx.activeExercises[idx]
                val memRestricted = memoryDislikeKeywords(state)
                val requestedTarget = RX_SWAP_TARGET
                    .find(q)?.groupValues?.get(1)?.trim()
                    ?.let { findExerciseInQuery(state.exercises, it) }
                    ?.takeIf { cand -> cand.name != oldEx.name && cand !in ctx.activeExercises }
                val replacement = requestedTarget ?: state.exercises.firstOrNull { cand ->
                    cand.name != oldEx.name &&
                        cand !in ctx.activeExercises &&
                        cand.muscle == oldEx.muscle &&
                        memRestricted.none { kw -> kw in cand.name.lowercase() } &&
                        (ctx.activeEquipment == null || cand.equipment in ctx.activeEquipment || cand.equipment == "Bodyweight")
                } ?: state.exercises.firstOrNull { cand ->
                    cand.name != oldEx.name &&
                        cand !in ctx.activeExercises &&
                        memRestricted.none { kw -> kw in cand.name.lowercase() } &&
                        (ctx.activeEquipment == null || cand.equipment in ctx.activeEquipment || cand.equipment == "Bodyweight")
                } ?: state.exercises.firstOrNull { cand ->
                    cand.name != oldEx.name && cand !in ctx.activeExercises && cand.muscle == oldEx.muscle
                }
                if (replacement != null) {
                    val updated = ctx.activeExercises.toMutableList().apply { set(idx, replacement) }
                    val rName = ctx.activeRoutineName ?: "Coach Routine"
                    state.routines.indexOfFirst { it.name == rName }.takeIf { it >= 0 }?.let { rIdx ->
                        state.routines[rIdx] = state.routines[rIdx].copy(exercises = updated.map { it.name })
                    }
                    state.coachContext = ctx.copy(activeExercises = updated, activeExercise = replacement, lastTopic = "workout")
                    val listText = updated.mapIndexed { i, ex ->
                        val unit = if (guideFor(ex.name)?.timed == true) "${ex.reps} sec" else ex.reps
                        "${i + 1}. ${ex.name} (${ex.equipment} · ${ctx.activeSets} × $unit)"
                    }.joinToString("\n")
                    return CoachReply(
                        text = "Swapped #${idx + 1} (${oldEx.name}) for ${replacement.name} in $rName:\n\n$listText",
                        tag = "ROUTINE UPDATED",
                        actionLabel = "Start $rName",
                        actionRoute = Route.WorkoutPrep,
                        actionArg = rName
                    )
                }
            }
        }

        // Language / personalization explanation of active routine ("Gawing Tagalog explanation", "Explain why each move fits me")
        if (ctx.activeExercises.isNotEmpty() && ("tagalog" in q || "explain why" in q || "fits me" in q)) {
            val snap = state.coachSnapshot()
            val primaryGoal = snap.goals.firstOrNull() ?: "Stay active"
            val text = if ("tagalog" in q) {
                val lines = ctx.activeExercises.mapIndexed { i, ex ->
                    "${i + 1}. ${ex.name} (${ex.muscle}): gawin ang ${ctx.activeSets} sets × ${ex.reps} nang may kontroladong paggalaw at ${ctx.activeRestSeconds}s pahinga."
                }.joinToString("\n")
                "Narito ang Tagalog explanation para sa ${ctx.activeRoutineName ?: "workout mo"}:\n\n$lines\n\nHuminga nang maayos at itigil kung may matinding sakit sa kasukasuan."
            } else {
                val lines = ctx.activeExercises.mapIndexed { i, ex ->
                    "${i + 1}. ${ex.name}: trains ${ex.muscle} using ${ex.equipment.lowercase()}, fitting your ${snap.experience} level and '$primaryGoal' goal."
                }.joinToString("\n")
                "Why each move in ${ctx.activeRoutineName ?: "this workout"} fits you (${snap.preferredMinutes} min, ${snap.trainingMode.label}):\n\n$lines"
            }
            return CoachReply(
                text = text,
                tag = "ROUTINE GUIDE",
                actionLabel = ctx.activeRoutineName?.let { "Start $it" }.orEmpty(),
                actionRoute = ctx.activeRoutineName?.let { Route.WorkoutPrep },
                actionArg = ctx.activeRoutineName.orEmpty()
            )
        }

        // Ordinal question about current routine ("second exercise", "1st", "3rd", "exercise 3", "last exercise")
        if (ctx.activeExercises.isNotEmpty()) {
            val idx = when {
                "first" in q || "1st" in q || "exercise 1" in q || "exercise #1" in q -> 0
                "second" in q || "2nd" in q || "exercise 2" in q || "exercise #2" in q -> 1
                "third" in q || "3rd" in q || "exercise 3" in q || "exercise #3" in q -> 2
                "fourth" in q || "4th" in q || "exercise 4" in q || "exercise #4" in q -> 3
                "fifth" in q || "5th" in q || "exercise 5" in q || "exercise #5" in q -> 4
                "last exercise" in q -> ctx.activeExercises.lastIndex
                else -> null
            }
            if (idx != null && idx in ctx.activeExercises.indices) {
                val ex = ctx.activeExercises[idx]
                state.coachContext = ctx.copy(activeExercise = ex, lastTopic = "exercise")
                val guide = guideFor(ex.name)
                val repsLabel = if (guide?.timed == true) "${ex.reps} sec" else "${ex.reps} reps"
                return CoachReply(
                    text = "Exercise #${idx + 1} in ${ctx.activeRoutineName ?: "this workout"} is ${ex.name}: aim for ${ctx.activeSets} sets × $repsLabel (${ctx.activeRestSeconds}s rest).\n\nForm cue: ${guide?.steps?.firstOrNull() ?: "Move with steady control."}",
                    tag = "EXERCISE #${idx + 1}",
                    actionLabel = "View ${ex.name}",
                    actionRoute = Route.Exercise,
                    actionArg = ex.name
                )
            }
        }

        // Follow-up about a previously discussed exercise ("too hard", "wall", "how many should I start with", "replace", "muscles", "breathe")
        val activeEx = ctx.activeExercise
        val explicitExercise = findExerciseInQuery(state.exercises, q)
        val isExerciseFollowUpContext = activeEx != null &&
            (explicitExercise == null || explicitExercise.name == activeEx.name) &&
            "calorie" !in q && "protein" !in q && "macro" !in q && "kcal" !in q &&
            "sore" !in q && "analyze" !in q &&
            (ctx.lastTopic == "exercise" || "wall" in q || "too hard" in q || "start with" in q || "this exercise" in q || "replace" in q || "muscles" in q)
        if (isExerciseFollowUpContext) {
            if ("wall" in q) {
                val wallNote = if (activeEx.name.contains("push-up", true)) {
                    "Wall push-ups are a great starting point! Stand an arm's length from a sturdy wall, hands shoulder-width apart, brace your core, and lower your chest toward the wall. Start with 2–3 sets of 8–12 reps, then progress to Incline push-up when it feels easy."
                } else {
                    "Using a wall for support is a smart way to reduce load and keep balance while learning ${activeEx.name}. Start with 2–3 controlled sets of 8–10 reps."
                }
                state.coachContext = ctx.copy(activeExercise = state.exercises.find { it.name == "Incline push-up" } ?: activeEx, lastTopic = "exercise")
                return CoachReply(text = wallNote, tag = "FORM MODIFICATION", actionLabel = "View Incline push-up", actionRoute = Route.Exercise, actionArg = "Incline push-up")
            }
            if ("too hard" in q || "easier" in q) {
                val easierName = guideFor(activeEx.name)?.easier
                val easierEx = easierName?.let { n -> state.exercises.find { it.name.equals(n, true) } }
                if (easierEx != null) {
                    state.coachContext = ctx.copy(activeExercise = easierEx, lastTopic = "exercise")
                    val g = guideFor(easierEx.name)
                    return CoachReply(
                        text = "Try ${easierEx.name} instead — it's an easier progression for ${activeEx.name}.\n\nSetup: ${g?.setup ?: "Use a stable, controlled range."}",
                        tag = "EASIER OPTION",
                        actionLabel = "View ${easierEx.name}",
                        actionRoute = Route.Exercise,
                        actionArg = easierEx.name
                    )
                } else {
                    val altEasier = state.exercises.firstOrNull {
                        it.muscle == activeEx.muscle && it.name != activeEx.name &&
                            (it.equipment == "Bodyweight" || it.difficulty == "Beginner")
                    }
                    val tip = when {
                        activeEx.name.contains("plank", true) ->
                            "To make ${activeEx.name} easier, elevate your hands on a sturdy bench or wall (incline plank), or drop to your knees while keeping a straight torso for 15–20 seconds."
                        activeEx.equipment in setOf("Barbell", "Dumbbells", "Cable", "Machine") ->
                            "To make ${activeEx.name} easier, reduce the weight by 20–30%, shorten the range slightly to stay controlled, or switch to ${altEasier?.name ?: "a lighter bodyweight movement"}."
                        else ->
                            "To make ${activeEx.name} easier, reduce your reps/time by half, slow the tempo, or try ${altEasier?.name ?: "a supported variation"}."
                    }
                    return CoachReply(
                        text = tip,
                        tag = "EASIER OPTION",
                        actionLabel = "View ${altEasier?.name ?: activeEx.name}",
                        actionRoute = Route.Exercise,
                        actionArg = altEasier?.name ?: activeEx.name
                    )
                }
            }
            if (("how many" in q && ("reps" in q || "sets" in q || "start with" in q || "should i do" in q)) || "start with" in q || "reps" in q || "sets" in q) {
                val guide = guideFor(activeEx.name)
                val reps = if (guide?.timed == true) "15–20 seconds" else "6–10 controlled reps"
                return CoachReply(
                    text = "For ${activeEx.name}, start with 2–3 sets of $reps, resting 60–90 seconds between sets. Stop each set with 2–3 clean reps left in reserve.",
                    tag = "SETS & REPS",
                    actionLabel = "View ${activeEx.name}",
                    actionRoute = Route.Exercise,
                    actionArg = activeEx.name
                )
            }
            if (("muscle" in q || RX_WORD_TRAIN.containsMatchIn(q)) && "sore" !in q && "pain" !in q && "hurt" !in q) {
                val sec = guideFor(activeEx.name)?.secondary?.let { " (secondary: $it)" }.orEmpty()
                return CoachReply(
                    text = "${activeEx.name} primarily trains ${activeEx.muscle}$sec.",
                    tag = "MUSCLES",
                    actionLabel = "View ${activeEx.name}",
                    actionRoute = Route.Exercise,
                    actionArg = activeEx.name
                )
            }
            if ("replace" in q || "alternative" in q) {
                val alts = state.exercises.filter { it.muscle == activeEx.muscle && it.name != activeEx.name }.take(3).map { it.name }
                val altText = if (alts.isEmpty()) "a lighter bodyweight variation" else alts.joinToString(", ")
                return CoachReply(
                    text = "You can replace ${activeEx.name} (${activeEx.muscle}) with: $altText.",
                    tag = "ALTERNATIVES",
                    actionLabel = "Browse exercises",
                    actionRoute = Route.Library
                )
            }
        }

        // Follow-up constraint/correction on active workout ("no equipment", "only 10 minutes", "knees hurt when jumping", "make it easier", "actually upper body instead", "dumbbells only", "do not save this")
        val isConstraintFollowUp = explicitExercise == null && (ctx.activeRoutineName != null || ctx.lastTopic == "workout" || ("easier" in q && (RX_SHORT_MINUTES.containsMatchIn(q) || "dumbbell" in q || "at home" in q || "no equipment" in q))) && (
            "no equipment" in q || "wala akong equipment" in q || "bodyweight" in q ||
                "dumbbell" in q || "only" in q || "instead" in q || "make it easier" in q ||
                "make it harder" in q || "harder" in q ||
                "no jumping" in q || "without jumping" in q || "hurt when jumping" in q ||
                "no squat" in q || "no lunge" in q || "no plank" in q ||
                "do not save" in q || "don't save" in q || "just show" in q ||
                "easier" in q || RX_SHORT_MINUTES.containsMatchIn(q)
            )
        if (isConstraintFollowUp && !isCreateOrSuggestWorkoutIntent(q)) {
            return createCustomWorkout(state, q, rec, isFollowUp = true)
        }

        return null
    }

    private fun isCreateOrSuggestWorkoutIntent(q: String): Boolean {
        if ("don't want a workout" in q || "do not want a workout" in q || "not asking for a workout" in q) return false
        val hasNoPushUp = RX_NO_PUSHUP.containsMatchIn(q)
        if ("warm up" in q || "warm-up" in q || "cooldown" in q || "cool down" in q ||
            (!hasNoPushUp && ("push up" in q || "push-up" in q || "pushup" in q)) ||
            "easier version" in q || "para sa back" in q) return false
        val verbs = listOf("create", "build", "make", "generate", "design", "custom", "give me", "need a", "suggest", "recommend", "what can i do", "what workout", "magandang workout", "pwede gawin")
        val targets = listOf("workout", "routine", "session", "program", "split", "leg", "chest", "back", "arm", "bicep", "tricep", "shoulder", "core", "abs", "push", "pull", "upper", "lower", "full body", "jumping", "equipment", "small room", "10 min", "12 min", "15 min", "20 min", "30 min")
        val hasFocusOrEquip = listOf("leg", "chest", "back", "arm", "bicep", "tricep", "shoulder", "core", "abs", "push", "pull", "upper", "lower", "full body", "dumbbell", "barbell", "bodyweight", "equipment", "band", "machine", "home", "beginner").any { it in q }
        return (verbs.any { it in q } && targets.any { it in q }) ||
            (("workout" in q || "routine" in q || "exercise" in q) && hasFocusOrEquip) ||
            "wala akong equipment" in q ||
            "walang equipment" in q ||
            "no equipment" in q ||
            ("only have" in q && RX_ANY_MINUTES_SHORT.containsMatchIn(q)) ||
            "without jumping" in q ||
            "no jumping" in q ||
            "no squat" in q ||
            "do not save" in q ||
            "don't save" in q ||
            "small room" in q ||
            "pagod" in q
    }

    private fun isWeeklyPlanIntent(q: String): Boolean {
        return ("plan" in q || "schedule" in q) && ("week" in q || "days" in q || "monday" in q || "training" in q || "my " in q)
    }

    private fun isHypotheticalOrThirdPerson(q: String): Boolean {
        return listOf(
            "suppose", "what if", "if someone", "imagine", "pretend", "hypothetically", "assuming",
            "kung sakaling", "friend", "brother", "sister", "cousin", "someone", "kaibigan", "a woman", "a man"
        ).any { it in q }
    }

    private fun extractWeightKg(q: String, units: String): Double? {
        val m = RX_WEIGHT_EXTRACT.find(q) ?: return null
        val raw = (m.groupValues[1].ifBlank { m.groupValues[3] }.ifBlank { m.groupValues[5] }).toDoubleOrNull() ?: return null
        val unit = m.groupValues[2].ifBlank { m.groupValues[4] }.ifBlank { m.groupValues[6] }
        val isLbs = unit.startsWith("lb", ignoreCase = true) || (unit.isBlank() && units == "Imperial")
        val kg = if (isLbs) raw * 0.45359237 else raw
        return kg.takeIf { it in 25.0..300.0 }
    }

    private fun tryUpdateProfile(state: PrototypeState, q: String): CoachReply? {
        if (isHypotheticalOrThirdPerson(q)) return null
        // Only treat as profile update when user is stating their own stats/preferences, not asking "what can I do in 10 minutes"
        val isQuestion = q.startsWith("what") || q.startsWith("how") || q.startsWith("can") || q.startsWith("give") || q.startsWith("suggest") || "without" in q || "only have" in q
        val updates = mutableListOf<String>()
        extractWeightKg(q, state.units)?.let { kg ->
            val storeVal = if (state.units == "Imperial") (kg / 0.45359237) else kg
            val rounded = (storeVal * 10).roundToInt() / 10.0
            state.weight = if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
            val unitLabel = if (state.units == "Imperial") "lbs" else "kg"
            updates += "weight to ${state.weight} $unitLabel"
        }
        RX_ADULT_AGE.find(q)?.let { m ->
            val age = m.groupValues[1].toIntOrNull()
            if (age != null && age in 18..100) {
                state.age = age.toString()
                updates += "age to $age"
            }
        }
        RX_HEIGHT_CM.find(q)?.let { m ->
            val h = (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull()
            if (h != null && h in 100..240) {
                state.height = h.toString()
                updates += "height to $h cm"
            }
        }
        if ("to gym" in q || "to the gym" in q || "at the gym" in q || "at gym" in q || "switch to gym" in q || "train at gym" in q) {
            state.trainingMode = TrainingMode.Gym
            updates += "training mode to Gym"
        } else if ("switch to home" in q || "train at home" in q || "at home only" in q) {
            state.trainingMode = TrainingMode.Home
            updates += "training mode to Home"
        }
        if (!isQuestion) {
            RX_SESSION_MINUTES.find(q)?.let { m ->
                val mins = m.groupValues[1].toIntOrNull()?.coerceIn(10, 120)
                if (mins != null) {
                    state.preferredMinutes = mins
                    updates += "session window to $mins min"
                }
            }
        }
        if (!isQuestion) {
            RX_USER_NAME
                .find(q)
                ?.groupValues
                ?.get(1)
                ?.trim()
                ?.takeIf { candidate -> candidate.isNotBlank() && candidate !in listOf("tamo", "coach", "friend") }
                ?.let { rawName ->
                    val formatted = rawName.split(RX_WHITESPACE).joinToString(" ") { w ->
                        w.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
                    }
                    state.name = formatted
                    updates += "name to $formatted"
                }
        }
        if ("my goal" in q || "goal is" in q) {
            val newGoal = when {
                "muscle" in q || "bulk" in q || "hypertrophy" in q || "strength" in q -> "Build strength"
                "lose" in q || "fat" in q || "weight" in q || "lean" in q -> "Manage weight"
                "endurance" in q || "stamina" in q || "run" in q || "cardio" in q -> "Improve endurance"
                else -> null
            }
            if (newGoal != null) {
                if (newGoal !in state.goals) state.goals.add(0, newGoal)
                updates += "primary goal to $newGoal"
            }
        }
        if ("have dumbbell" in q && !isQuestion) {
            state.trainingMode = TrainingMode.Home
            state.homeGear = "Dumbbells"
            updates += "equipment to Home Dumbbells"
        }

        if (updates.isEmpty()) return null
        val rec = recommend(state)
        return CoachReply(
            text = "Got it — I updated your ${updates.joinToString(", ")}.\n\nWith your updated profile, today's best fit is ${rec.headline}. ${rec.rationale}",
            tag = "PROFILE UPDATED",
            actionLabel = rec.actionLabel,
            actionRoute = rec.targetRoute,
            actionArg = rec.targetArg
        )
    }

    private fun createCustomWorkout(
        state: PrototypeState,
        q: String,
        rec: CoachRecommendation,
        isFollowUp: Boolean = false
    ): CoachReply {
        val snap = state.coachSnapshot()
        val prevCtx = if (isFollowUp) state.coachContext else CoachConversationContext()

        val parsedMinutes = RX_WORKOUT_MINUTES.find(q)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(10, 90)
        val minutes = parsedMinutes ?: prevCtx.activeMinutes ?: snap.preferredMinutes

        val noJumping = prevCtx.noJumping || "no jumping" in q || "without jumping" in q || "jumping" in q && ("no " in q || "without " in q) || "hurt when jumping" in q || "small room" in q || "low impact" in q
        val kneeHurt = ("knee" in q && ("hurt" in q || "pain" in q || "masakit" in q || "sumasakit" in q)) || (prevCtx.noJumping && "knee" in prevCtx.activeFocus.orEmpty().lowercase())
        val excludeSquats = kneeHurt || RX_NO_SQUAT.containsMatchIn(q)
        val excludeLunges = kneeHurt || RX_NO_LUNGE.containsMatchIn(q)
        val excludePlank = RX_NO_PLANK.containsMatchIn(q)
        val excludePushUp = RX_NO_PUSHUP.containsMatchIn(q)
        val doNotSave = "do not save" in q || "don't save" in q || "without saving" in q || ("just show" in q && "suggestion" in q)
        val harder = "make it harder" in q || "harder" in q
        val easier = !harder && (prevCtx.easierRequested || "easier" in q || "beginner" in q || "pagod" in q || "tired" in q || "too hard" in q)

        val soreMuscles = state.activeSoreMuscles()
        val memDislikes = memoryDislikeKeywords(state)
        val fatiguedNow = state.isFatiguedRecently() || "pagod" in q || "tired" in q

        val parsedFocus: Pair<String, Set<String>>? = when {
            "leg" in q || "lower" in q || "quad" in q || "glute" in q -> "Lower Body" to setOf("Legs", "Core")
            "push" in q -> "Push Session" to setOf("Chest", "Shoulders", "Arms")
            "pull" in q -> "Pull Session" to setOf("Back", "Arms")
            "chest" in q -> "Chest Focus" to setOf("Chest", "Arms")
            "back" in q -> "Back Focus" to setOf("Back", "Arms")
            "shoulder" in q -> "Shoulder Builder" to setOf("Shoulders", "Arms")
            "arm" in q || "bicep" in q || "tricep" in q -> "Arm Focus" to setOf("Arms")
            "core" in q || "abs" in q -> "Core Stability" to setOf("Core", "Legs")
            "upper" in q -> "Upper Body" to setOf("Chest", "Back", "Shoulders", "Arms")
            "conditioning" in q || "cardio" in q || "fat burn" in q || "hiit" in q -> "Conditioning" to setOf("Full Body / Conditioning", "Core")
            "glute" in q || "butt" in q -> "Glutes & Legs" to setOf("Legs")
            "full body" in q || "magandang workout" in q || "beginner workout" in q -> "Full Body" to setOf("Chest", "Back", "Legs", "Shoulders", "Core", "Full Body / Conditioning")
            else -> null
        }

        val freshFallbackMuscles = setOf("Chest", "Back", "Legs", "Shoulders", "Core", "Full Body / Conditioning")
            .filter { it !in soreMuscles }
            .toSet()
        val (focusTitle, targetMuscles) = when {
            parsedFocus != null -> {
                val filtered = if ("full body" in q && soreMuscles.isNotEmpty() && freshFallbackMuscles.size >= 3) {
                    parsedFocus.first to (parsedFocus.second - soreMuscles).ifEmpty { parsedFocus.second }
                } else parsedFocus
                filtered
            }
            prevCtx.activeFocus != null -> prevCtx.activeFocus to musclesForFocus(prevCtx.activeFocus)
            soreMuscles.isNotEmpty() && freshFallbackMuscles.isNotEmpty() -> {
                when {
                    "Chest" in soreMuscles && "Legs" in freshFallbackMuscles && "Back" in freshFallbackMuscles ->
                        "Recovery Lower & Pull" to setOf("Legs", "Back", "Core")
                    "Legs" in soreMuscles && "Back" in freshFallbackMuscles ->
                        "Upper Body" to setOf("Chest", "Back", "Shoulders", "Arms")
                    else -> "Fresh Muscle Mix" to freshFallbackMuscles
                }
            }
            else -> "Full Body" to setOf("Chest", "Back", "Legs", "Shoulders", "Core", "Full Body / Conditioning")
        }

        val equipClause = when {
            "actually" in q -> q.substringAfter("actually")
            "instead" in q -> q.substringAfter("instead")
            else -> q
        }
        val explicitEquip: Set<String>? = when {
            "no equipment" in equipClause || "wala akong equipment" in equipClause || "walang equipment" in equipClause || "bodyweight" in equipClause || "small room" in equipClause || "pagod" in equipClause -> setOf("Bodyweight")
            "dumbbell" in equipClause -> setOf("Dumbbells")
            "kettlebell" in equipClause -> setOf("Kettlebell", "Bodyweight")
            "jump rope" in equipClause -> setOf("Jump rope", "Bodyweight")
            "ab wheel" in equipClause || "ab roller" in equipClause -> setOf("Ab wheel", "Bodyweight")
            "barbell" in equipClause -> if ("only" in equipClause) setOf("Barbell") else setOf("Barbell", "Dumbbells")
            "band" in equipClause -> setOf("Resistance bands", "Bodyweight")
            "cable" in equipClause -> setOf("Cable")
            "machine" in equipClause -> setOf("Machine")
            "at home" in equipClause || "home" in equipClause -> setOf("Bodyweight", "Dumbbells", "Resistance bands")
            else -> prevCtx.activeEquipment
        }

        val jumpingKeywords = listOf("jump", "burpee", "box jump", "plyo", "skater", "mountain climber")
        val kneeLoadKeywords = listOf("squat", "lunge", "leg press", "leg extension", "step-up", "split squat")
        val pool = state.exercises.filter { ex ->
            val muscleOk = ex.muscle in targetMuscles && ex.purpose() == ExercisePurpose.Strength
            val requestedEquipment = if (explicitEquip != null) {
                if ("Dumbbells" in explicitEquip && "only" !in q && focusTitle == "Full Body") ex.equipment in (explicitEquip + "Bodyweight")
                else ex.equipment in explicitEquip
            } else {
                true
            }
            val equipOk = requestedEquipment && ex.matches(state.trainingMode, state.homeGear, state.trainingEquipment())
            val jumpOk = !noJumping || jumpingKeywords.none { kw -> ex.name.contains(kw, ignoreCase = true) }
            val squatOk = !excludeSquats || !ex.name.contains("squat", ignoreCase = true)
            val lungeOk = !excludeLunges || !ex.name.contains("lunge", ignoreCase = true)
            val kneeOk = !kneeHurt || kneeLoadKeywords.none { kw -> ex.name.contains(kw, ignoreCase = true) }
            val plankOk = !excludePlank || !ex.name.contains("plank", ignoreCase = true)
            val pushUpOk = !excludePushUp || !ex.name.contains("push-up", ignoreCase = true)
            val memOk = memDislikes.none { kw -> ex.name.contains(kw, ignoreCase = true) }
            val diffOk = ex.difficulty != "Advanced" || (!easier && snap.experience.equals("Advanced", ignoreCase = true))
            muscleOk && equipOk && jumpOk && squatOk && lungeOk && kneeOk && plankOk && pushUpOk && memOk && diffOk
        }.ifEmpty {
            state.exercises.filter { ex ->
                ex.muscle in targetMuscles &&
                    ex.purpose() == ExercisePurpose.Strength &&
                    ex.matches(state.trainingMode, state.homeGear, state.trainingEquipment()) &&
                    (explicitEquip == null || ex.equipment in explicitEquip || ex.equipment == "Bodyweight") &&
                    (ex.difficulty != "Advanced" || (!easier && snap.experience.equals("Advanced", ignoreCase = true))) &&
                    (!noJumping || jumpingKeywords.none { kw -> ex.name.contains(kw, ignoreCase = true) }) &&
                    (!excludeSquats || !ex.name.contains("squat", ignoreCase = true)) &&
                    (!excludeLunges || !ex.name.contains("lunge", ignoreCase = true)) &&
                    (!kneeHurt || kneeLoadKeywords.none { kw -> ex.name.contains(kw, ignoreCase = true) }) &&
                    (!excludePlank || !ex.name.contains("plank", ignoreCase = true)) &&
                    (!excludePushUp || !ex.name.contains("push-up", ignoreCase = true)) &&
                    memDislikes.none { kw -> ex.name.contains(kw, ignoreCase = true) }
            }
        }

        val targetCount = when {
            minutes <= 12 -> 3
            minutes <= 25 -> 4
            else -> 5
        }
        fun compoundRank(ex: Exercise): Int {
            if (ex.muscle == "Core") return 3
            val n = ex.name.lowercase()
            return when {
                listOf("squat", "deadlift", "leg press", "bench press", "overhead press", "shoulder press", "pulldown", "row", "pull-up", "chin-up", "dip", "hip thrust", "lunge", "push-up", "thruster").any { it in n } -> 0
                listOf("curl", "pushdown", "extension", "raise", "fly", "kickback", "shrug", "abduction", "adduction", "calf").any { it in n } -> 2
                else -> 1
            }
        }
        // Pick balanced exercises across target muscles with compounds first
        val selected = mutableListOf<Exercise>()
        val byMuscle = pool.distinctBy { it.name }
            .sortedWith(compareBy({ compoundRank(it) }, { it.name }))
            .groupBy { it.muscle }
        var round = 0
        while (selected.size < targetCount && round < 5) {
            for (m in targetMuscles) {
                val cand = byMuscle[m]?.getOrNull(round)
                if (cand != null && cand !in selected) {
                    selected.add(cand)
                    if (selected.size >= targetCount) break
                }
            }
            round++
        }
        val orderedSelected = selected.sortedWith(compareBy({ compoundRank(it) }, { if (it.muscle == "Core") 1 else 0 }))

        if (selected.isEmpty()) {
            return CoachReply(
                text = "I couldn't find matching exercises for that exact combination. Try browsing the Exercise Library or adjusting your equipment.",
                tag = "WORKOUT BUILDER",
                actionLabel = "Open library",
                actionRoute = Route.Library
            )
        }

        val isBeginner = easier || (!harder && snap.experience.equals("Beginner", ignoreCase = true))
        val setCount = when {
            harder -> (prevCtx.activeSets + 1).coerceIn(4, 5)
            easier || minutes <= 12 -> 2
            isBeginner -> 3
            else -> 4
        }
        val reps = if (harder) 12 else 10
        val rest = if (harder) 60 else if (isBeginner) 90 else 75
        val routineName = "Coach $focusTitle"
        val newRoutine = Routine(
            name = routineName,
            focus = targetMuscles.joinToString(" / "),
            minutes = minutes,
            exercises = orderedSelected.map { it.name },
            difficulty = if (harder) "Intermediate" else if (easier) "Beginner" else snap.experience,
            setCount = setCount,
            repetitions = reps,
            rest = rest
        )

        var savedRoutineOk = false
        if (!doNotSave) {
            val existingIdx = state.routines.indexOfFirst { it.name == routineName }
            if (existingIdx >= 0) state.routines[existingIdx] = newRoutine else state.routines.add(0, newRoutine)
            savedRoutineOk = state.routines.any { it.name == routineName }
        }

        state.coachContext = CoachConversationContext(
            activeRoutineName = routineName,
            activeExercises = orderedSelected,
            activeSets = setCount,
            activeRestSeconds = rest,
            activeFocus = focusTitle,
            activeMinutes = minutes,
            activeEquipment = explicitEquip,
            activeExercise = orderedSelected.firstOrNull(),
            noJumping = noJumping,
            easierRequested = easier,
            lastTopic = "workout"
        )

        val listText = orderedSelected.mapIndexed { i, ex ->
            val unit = if (guideFor(ex.name)?.timed == true) "${ex.reps} sec" else ex.reps
            "${i + 1}. ${ex.name} (${ex.equipment} · $setCount × $unit)"
        }.joinToString("\n")

        val note = when {
            fatiguedNow -> "Since you're tired today, keep the effort light (RPE 5–6) or take a 15-min walk instead."
            soreMuscles.isNotEmpty() && parsedFocus != null && (parsedFocus.second intersect soreMuscles).isNotEmpty() ->
                "Note: ${(parsedFocus.second intersect soreMuscles).joinToString("/")} was marked sore — keep weights light or focus on another muscle group."
            soreMuscles.isNotEmpty() -> "Worked around your sore ${soreMuscles.joinToString("/").lowercase()}."
            noJumping -> "Zero-jumping selection."
            else -> rec.loadAndImpactTip
        }

        if (doNotSave || !savedRoutineOk) {
            val statusNote = if (doNotSave) "not saved to your routines" else "could not be saved to your routines"
            return CoachReply(
                text = "Here is a suggested $focusTitle workout ($minutes min · ${newRoutine.difficulty}, $statusNote):\n\n$listText\n\nRest ${rest}s between sets. $note",
                tag = "SUGGESTION"
            )
        }

        return CoachReply(
            text = "I built and saved $routineName ($minutes min · ${newRoutine.difficulty}) for you:\n\n$listText\n\nRest ${rest}s between sets. $note",
            tag = "ROUTINE CREATED",
            actionLabel = "Start $routineName",
            actionRoute = Route.WorkoutPrep,
            actionArg = routineName
        )
    }

    private fun musclesForFocus(focus: String): Set<String> = when (focus) {
        "Lower Body" -> setOf("Legs", "Core")
        "Push Session" -> setOf("Chest", "Shoulders", "Arms")
        "Pull Session" -> setOf("Back", "Arms")
        "Chest Focus" -> setOf("Chest", "Arms")
        "Back Focus" -> setOf("Back", "Arms")
        "Shoulder Builder" -> setOf("Shoulders", "Arms")
        "Arm Focus" -> setOf("Arms")
        "Core Stability" -> setOf("Core", "Legs")
        "Conditioning" -> setOf("Full Body / Conditioning", "Core")
        "Glutes & Legs" -> setOf("Legs")
        "Upper Body" -> setOf("Chest", "Back", "Shoulders", "Arms")
        else -> setOf("Chest", "Back", "Legs", "Shoulders", "Core", "Full Body / Conditioning")
    }

    private fun answerExerciseQuestion(state: PrototypeState, q: String): CoachReply? {
        // Beginner glossary for fitness terms exposed in onboarding/UI
        if ("what is" in q || "what does" in q || "what are" in q || "meaning of" in q || "ibig sabihin" in q) {
            when {
                "hypertrophy" in q -> return CoachReply(
                    text = "Hypertrophy means training to build muscle size. It usually uses moderate weights for 8–15 controlled reps per set (stopping 1–3 reps before exhaustion) with 60–90 seconds rest.",
                    tag = "GLOSSARY"
                )
                "calisthenics" in q -> return CoachReply(
                    text = "Calisthenics is strength and body-control training using your own bodyweight and simple bars (push-ups, squats, planks, pull-ups, dips) — no heavy machines needed.",
                    tag = "GLOSSARY"
                )
                RX_GLOSSARY_RPE_RIR.containsMatchIn(q) -> return CoachReply(
                    text = "RPE (1–10 effort scale) measures how hard a set felt, while RIR (Reps in Reserve) is how many more reps you could still do. Stopping around RPE 7–8 means leaving 2–3 good reps in reserve.",
                    tag = "GLOSSARY"
                )
                RX_GLOSSARY_PPL_SPLIT.containsMatchIn(q) -> return CoachReply(
                    text = "A 'split' divides workouts by muscle/movement instead of full body every day. PPL stands for Push (chest/shoulders/triceps), Pull (back/biceps), and Legs — allowing muscles 48+ hours to recover.",
                    tag = "GLOSSARY"
                )
                "doms" in q -> return CoachReply(
                    text = "DOMS (Delayed Onset Muscle Soreness) is the normal muscle stiffness 24–48 hours after a new workout. Light walking, hydration, and sleep help it clear cleanly.",
                    tag = "GLOSSARY"
                )
                "progressive overload" in q -> return CoachReply(
                    text = "Progressive overload means gradually asking a little more of your muscles over time — adding 1 extra rep, doing cleaner tempo, or bumping weight slightly once your sets feel solid.",
                    tag = "GLOSSARY"
                )
            }
        }

        // Beginner exercise modifications (e.g., "Can I do pushups on my knees?")
        val asksFormOrMusclesDirectly = "how do i do" in q || "properly" in q || "what muscles" in q || "muscle" in q
        if (!asksFormOrMusclesDirectly && ("knee" in q || "knees" in q || "wall" in q || "incline" in q) && ("push-up" in q || "push up" in q || "pushup" in q)) {
            val variantName = when {
                "wall" in q -> "Wall push-up"
                "incline" in q -> "Incline push-up"
                else -> "Knee push-up"
            }
            val g = guideFor(variantName)
            return CoachReply(
                text = "Yes — starting with $variantName is smart and builds real strength safely.\nSetup: ${g?.setup ?: "Place your knees on a mat and brace your trunk."}\n${g?.steps?.firstOrNull().orEmpty()} When you can do 3 sets of 12 cleanly, step up to the next progression.",
                tag = "PROGRESSION",
                actionLabel = "Open $variantName 3D",
                actionRoute = Route.Exercise,
                actionArg = variantName
            )
        }

        // Match specific exercise in TaMo catalog
        val matched = findExerciseInQuery(state.exercises, q)

        // Breathing question
        if ("breathe" in q || "breathing" in q) {
            val targetName = matched?.name ?: state.coachContext.activeExercise?.name ?: "strength exercises"
            return CoachReply(
                text = "During $targetName: inhale as you lower or prepare (eccentric phase), and exhale steadily as you press, pull, or stand up (effort phase). Never hold your breath.",
                tag = "BREATHING CUE",
                actionLabel = matched?.let { "View ${it.name}" }.orEmpty(),
                actionRoute = matched?.let { Route.Exercise },
                actionArg = matched?.name.orEmpty()
            )
        }

        // Back / chest / leg exercise recommendation in general
        if ("para sa back" in q || ("exercise" in q && "back" in q)) {
            val backEx = state.exercises.filter { it.muscle == "Back" }.take(4).joinToString(", ") { "${it.name} (${it.equipment})" }
            return CoachReply(
                text = "Great back exercises in TaMo: $backEx. If you have no equipment, try Inverted row (under a sturdy table/low bar) or Bodyweight Superman/Plank variations.",
                tag = "BACK EXERCISES",
                actionLabel = "Browse Back",
                actionRoute = Route.Library
            )
        }

        if (matched != null) {
            state.coachContext = state.coachContext.copy(activeExercise = matched, lastTopic = "exercise")
            val guide = guideFor(matched.name)

            if ("easier" in q || "alternative" in q || "replace" in q) {
                val easier = guide?.easier
                val tip = if (easier != null) {
                    "An easier version of ${matched.name} is $easier (or wall push-ups against a sturdy wall if you're starting from scratch)."
                } else {
                    val alts = state.exercises.filter { it.muscle == matched.muscle && it.name != matched.name }.take(3).joinToString(", ") { it.name }
                    "You can swap ${matched.name} for: $alts."
                }
                return CoachReply(
                    text = tip,
                    tag = "PROGRESSION",
                    actionLabel = "View ${easier ?: matched.name}",
                    actionRoute = Route.Exercise,
                    actionArg = easier ?: matched.name
                )
            }

            if (("muscle" in q || RX_WORD_TRAIN.containsMatchIn(q)) && "sore" !in q && "pain" !in q && "hurt" !in q) {
                val sec = guide?.secondary?.let { " (secondary: $it)" }.orEmpty()
                return CoachReply(
                    text = "${matched.name} primarily trains ${matched.muscle}$sec.",
                    tag = "MUSCLES",
                    actionLabel = "View ${matched.name}",
                    actionRoute = Route.Exercise,
                    actionArg = matched.name
                )
            }

            // Form / how-to
            val steps = guide?.steps?.mapIndexed { i, s -> "${i + 1}. $s" }?.joinToString("\n")
                ?: "Move slowly through a comfortable, controlled range of motion."
            val mistakes = guide?.mistakes?.let { "\n\nWatch out: $it" }.orEmpty()
            return CoachReply(
                text = "${matched.name} (${matched.muscle} · ${matched.equipment}):\nSetup: ${guide?.setup ?: "Stand/set up stably."}\n\n$steps$mistakes",
                tag = "FORM GUIDE",
                actionLabel = "Open ${matched.name} 3D",
                actionRoute = Route.Exercise,
                actionArg = matched.name
            )
        }

        // Generic sets & reps or rest between sets
        if ("sets and reps" in q || ("how many" in q && ("sets" in q || "reps" in q))) {
            return CoachReply(
                text = "For beginners, start with 2–3 sets of 8–12 controlled reps (or 20–30s for planks/holds) and stop with 2–3 reps in reserve. For strength with heavier loads, 3–4 sets of 6–10 reps works well.",
                tag = "SETS & REPS",
                actionLabel = "Browse workouts",
                actionRoute = Route.Templates
            )
        }
        if ("rest between sets" in q || ("how long" in q && "rest" in q)) {
            return CoachReply(
                text = "Rest 60–90 seconds between sets for general fitness and hypertrophy, or 90–120 seconds after heavy compound lifts like squats or presses. TaMo's built-in rest timer defaults to ${state.restSeconds}s.",
                tag = "REST TIMING",
                actionLabel = "Workout prefs",
                actionRoute = Route.WorkoutPrefs
            )
        }
        if ("what muscles" in q || "replace this exercise" in q) {
            return CoachReply(
                text = "Which exercise are you asking about? Name it (for example, \"Bodyweight squat\" or \"Push-up\") and I'll show its target muscles and easier/alternative options.",
                tag = "CLARIFY"
            )
        }

        return null
    }

    private fun findExerciseInQuery(exercises: List<Exercise>, q: String): Exercise? {
        val normalized = q.replace("-", " ").replace("push ups", "push-up").replace("pushups", "push-up")
            .replace("squats", "squat").replace("lunges", "lunge").replace("planks", "plank")
            .replace("step ups", "step-up").replace("stepups", "step-up")
            .replace("sit ups", "sit-up").replace("situps", "sit-up").replace("sit up", "sit-up")
        // Exact / longest match first
        exercises.sortedByDescending { it.name.length }.firstOrNull { ex ->
            ex.name.lowercase() in normalized || ex.name.lowercase().replace("-", " ") in normalized
        }?.let { return it }

        // Common short aliases
        return when {
            "pallof press" in normalized -> exercises.find {
                it.name == if ("cable" in normalized) "Cable Pallof press" else "Resistance band Pallof press"
            } ?: exercises.find { "pallof" in it.name.lowercase() }
            "glute kickback" in normalized -> exercises.find { it.name == "Cable glute kickback" }
            "donkey kick" in normalized -> exercises.find { it.name == "Donkey kick" }
            "fire hydrant" in normalized -> exercises.find { it.name == "Fire hydrant" }
            "hip abduction" in normalized -> exercises.find { it.name == "Machine hip abduction" }
            "hip adduction" in normalized -> exercises.find { it.name == "Machine hip adduction" }
            "lateral band walk" in normalized || "band walk" in normalized -> exercises.find { it.name == "Lateral band walk" }
            "back extension" in normalized || "hyperextension" in normalized -> exercises.find { it.name == "Back extension" }
            "ab wheel" in normalized || "ab roller" in normalized -> exercises.find { it.name == "Ab wheel rollout" }
            "flutter kick" in normalized -> exercises.find { it.name == "Flutter kicks" }
            "kettlebell" in normalized -> exercises.find { it.name == "Kettlebell swing" }
            "jump rope" in normalized || "skipping rope" in normalized -> exercises.find { it.name == "Jump rope" }
            "high knees" in normalized -> exercises.find { it.name == "High knees" }
            "squat" in normalized -> exercises.find { it.name == "Bodyweight squat" } ?: exercises.find { "squat" in it.name.lowercase() }
            "push-up" in normalized || "push up" in normalized -> exercises.find { it.name == "Push-up" }
            "step-up" in normalized || "step up" in normalized -> exercises.find { "step-up" in it.name.lowercase() }
            "sit-up" in normalized -> exercises.find { it.name == "Sit-up" }
            "crunch" in normalized -> exercises.find { "crunch" in it.name.lowercase() } ?: exercises.find { it.name == "Plank" }
            "plank" in normalized -> exercises.find { it.name == "Plank" }
            "lunge" in normalized -> exercises.find { it.name == "Reverse lunge" }
            "deadlift" in normalized -> exercises.find { it.name == "Romanian deadlift" }
            else -> null
        }
    }

    private fun answerGoalsAndRecovery(
        state: PrototypeState,
        q: String,
        rec: CoachRecommendation,
        overrideWeightKg: Double? = null,
        overrideHeightCm: Double? = null,
        overrideAge: Int? = null
    ): CoachReply? {
        if ("water" in q || "hydration" in q || "tubig" in q || "drink daily" in q) {
            val wKg = overrideWeightKg ?: state.coachSnapshot().weightKg
            val waterText = if (wKg != null) {
                val lowL = ((wKg * 0.030) * 10).roundToInt() / 10.0
                val highL = ((wKg * 0.035) * 10).roundToInt() / 10.0
                "At ${wKg.roundToInt()} kg, aim for about $lowL–$highL L of water per day (~30–35 ml/kg), plus extra if you sweat heavily or train in hot weather."
            } else {
                "A good daily baseline is ~2.0–2.5 L (8–10 glasses) of water per day, and a bit more on heavy training or hot days."
            }
            return CoachReply(text = waterText, tag = "HYDRATION")
        }
        if ("high protein" in q || "protein food" in q || "cheap protein" in q || "ulam" in q || ("what" in q && RX_WORD_EAT.containsMatchIn(q) && ("protein" in q || "muscle" in q))) {
            return CoachReply(
                text = "Budget-friendly high-protein staples: eggs, chicken breast/thigh, tofu (tokwa), canned tuna or sardines, bangus, monggo/lentils, and milk or Greek yogurt. Pair 1–2 palm-sized protein portions with rice/veggies at each meal.",
                tag = "NUTRITION · PROTEIN"
            )
        }
        if ("before workout" in q || "pre workout" in q || "pre-workout" in q || "after workout" in q || "post workout" in q || "post-workout" in q || (RX_WORD_EAT.containsMatchIn(q) && "workout" in q)) {
            return CoachReply(
                text = "Before training (30–90 min prior): eat easy-digesting carbs + light protein (banana + eggs, oats, or toast). After training: have a balanced meal with 25–40 g protein + carbs (chicken/fish/tofu with rice and veggies) and rehydrate.",
                tag = "NUTRITION · TIMING"
            )
        }
        if ("calorie" in q || "kcal" in q || "tdee" in q || "maintenance" in q || "protein" in q || "macro" in q || "how much should i eat" in q || ("diet" in q && "fat" !in q) || (overrideWeightKg != null && "build muscle" in q)) {
            val snap = state.coachSnapshot()
            val wKg = overrideWeightKg ?: snap.weightKg
            if (wKg == null) {
                return CoachReply(
                    text = "For general fitness, aim for ~1.6–2.0 g of protein per kg of bodyweight per day, mostly whole foods, and a small calorie deficit (~300–500 kcal) for fat loss or surplus (~200–300 kcal) for muscle gain.\n\nShare your weight, height, and age (e.g. \"I'm 26, 70 kg, 174 cm\") if you want me to estimate your daily calorie & protein range.",
                    tag = "NUTRITION ESTIMATE",
                    actionLabel = "Edit profile",
                    actionRoute = Route.Profile
                )
            }
            val hCm = overrideHeightCm ?: snap.heightCm ?: 170.0
            val age = overrideAge ?: snap.ageYears ?: 28
            // Neutral Mifflin-St Jeor midpoint (±78 kcal covers male/female offset without assuming sex)
            val bmrMid = 10.0 * wKg + 6.25 * hCm - 5.0 * age - 78.0
            val actMult = when {
                "sedentary" in state.activityLevel.lowercase() -> 1.25
                "very" in state.activityLevel.lowercase() -> 1.65
                "light" in state.activityLevel.lowercase() -> 1.4
                else -> 1.5
            }
            val tdee = (bmrMid * actMult).roundToInt()
            val goalLower = state.goals.joinToString(" ").lowercase()
            val (targetText, proteinMin, proteinMax) = when {
                "lose" in goalLower || "manage" in goalLower || "cut" in q || "fat" in q -> Triple("${(tdee - 400).coerceAtLeast(1200)}–${(tdee - 250).coerceAtLeast(1300)} kcal/day (mild fat-loss / weight-management deficit)", (wKg * 1.8).roundToInt(), (wKg * 2.2).roundToInt())
                "muscle" in goalLower || "strength" in goalLower || "bulk" in q -> Triple("${tdee + 200}–${tdee + 300} kcal/day (lean muscle surplus)", (wKg * 1.6).roundToInt(), (wKg * 2.1).roundToInt())
                else -> Triple("${tdee - 100}–${tdee + 100} kcal/day (estimated maintenance)", (wKg * 1.6).roundToInt(), (wKg * 2.0).roundToInt())
            }
            return CoachReply(
                text = "Based on ${wKg.roundToInt()} kg, ${hCm.roundToInt()} cm, age $age (${state.activityLevel}):\n• Estimated maintenance: ~$tdee kcal/day\n• Suggested target: $targetText\n• Daily protein: $proteinMin–$proteinMax g/day\n\nThis is a general estimate (not medical nutrition advice). Track trends over 2–3 weeks and adjust by ~150 kcal if needed.",
                tag = "NUTRITION ESTIMATE",
                actionLabel = "Edit profile",
                actionRoute = Route.Profile
            )
        }
        if (("sleep" in q || "rest" in q) && ("mahalaga" in q || "bakit" in q || "katawan" in q)) {
            return CoachReply(
                text = "Sleep (7–9 hours) and rest days give your muscles and nervous system time to repair tiny training micro-tears, rebuild energy stores, and grow stronger without overtraining.",
                tag = "RECOVERY · SLEEP"
            )
        }
        return when {
            "belly fat" in q || ("sit up" in q && "fat" in q) || ("sweat" in q && "fat" in q) ->
                CoachReply(
                    text = "You can't spot-reduce belly fat with sit-ups, and sweating more mostly reflects water loss rather than fat loss. Sustainable fat loss comes from overall calorie balance, regular strength work, and daily walking.",
                    tag = "FAT LOSS FACTS",
                    actionLabel = "Open Move hub",
                    actionRoute = Route.Move
                )
            "lose weight" in q || "manage weight" in q || "low impact cardio" in q ->
                CoachReply(
                    text = "Start with 2–3 full-body strength sessions a week plus low-impact walking or cycling, paired with steady nutrition. Consistency matters far more than extreme intensity.",
                    tag = "WEIGHT GOAL",
                    actionLabel = rec.actionLabel,
                    actionRoute = rec.targetRoute,
                    actionArg = rec.targetArg
                )
            "build muscle at home" in q || ("muscle" in q && "home" in q) || "two days in a row" in q || "same muscle" in q ->
                CoachReply(
                    text = "Give the same muscle group about 48 hours between hard strength sessions so it can recover and grow. At home, use progressive overload across 3–5 compound moves (push-ups, squats, lunges, rows, glute bridges).",
                    tag = "HOME HYPERTROPHY",
                    actionLabel = "Create home workout",
                    actionRoute = Route.Templates
                )
            "cardio on rest" in q || ("cardio" in q && "rest day" in q) ->
                CoachReply(
                    text = "Yes — easy, low-impact cardio like a 15–30 min walk or light cycling is great on rest days and actually supports recovery without taxing your muscles.",
                    tag = "RECOVERY",
                    actionLabel = "Start easy walk",
                    actionRoute = Route.ActivityPrep,
                    actionArg = "Walking"
                )
            "warm up" in q || "warm-up" in q ->
                CoachReply(
                    text = "Before leg day or any session, spend 3–5 minutes on dynamic prep: easy marching, leg swings, hip hinges, and 1 light warm-up set of squats before your working sets.",
                    tag = "WARM-UP",
                    actionLabel = "Browse warm-ups",
                    actionRoute = Route.Templates,
                    actionArg = "Warm-up"
                )
            "after my workout" in q || "cooldown" in q || "cool down" in q || "stretching after" in q ->
                CoachReply(
                    text = "After your workout: take 3–5 minutes to walk slowly and stretch the muscles you trained (quads, hamstrings, chest, or shoulders), drink water, and log your session in TaMo to save your progress.",
                    tag = "COOLDOWN",
                    actionLabel = "Browse cooldowns",
                    actionRoute = Route.Templates,
                    actionArg = "Cooldown"
                )
            "every day" in q ->
                CoachReply(
                    text = "You don't need to train hard every day. Aim for 3–4 strength days with rest or easy walking in between — muscles actually grow and recover on your rest days.",
                    tag = "RECOVERY",
                    actionLabel = "Open planner",
                    actionRoute = Route.Planner
                )
            "sore" in q ->
                CoachReply(
                    text = "Mild muscle soreness (DOMS) is normal after new or harder sessions. Keep moving gently with a 15–20 min walk or light stretching, hydrate, and train a different muscle group or take a rest day.",
                    tag = "SORENESS & RECOVERY",
                    actionLabel = "Start easy walk",
                    actionRoute = Route.ActivityPrep,
                    actionArg = "Walking"
                )
            "missed" in q || "week off" in q || "ease back" in q ->
                CoachReply(
                    text = "Missing a few days is completely normal — don't try to double up to make up for them. Just resume with a lighter or shorter session today and rebuild your rhythm.",
                    tag = "CONSISTENCY",
                    actionLabel = rec.actionLabel,
                    actionRoute = rec.targetRoute,
                    actionArg = rec.targetArg
                )
            else -> null
        }
    }

    internal fun buildOnboardingPlanPrompt(
        state: PrototypeState,
        split: List<Routine>,
        weekdays: List<Int>
    ): String {
        val scheduleText = weekdays.mapIndexed { idx, wd ->
            val r = split.getOrNull(idx)
            "${WeekdayNames[wd - 1]}: ${r?.name ?: "Workout"} (${r?.exercises?.joinToString(", ").orEmpty()})"
        }.joinToString("; ")
        val restText = state.restDays.sorted().joinToString(", ") { WeekdayNames[it - 1] }.ifBlank { "none" }
        return buildString {
            append("Give a motivating 2-3 sentence personalized plan overview for ")
            append(state.name.ifBlank { "this athlete" })
            append(" (${state.gender}, age ${state.age}, ${state.weight} -> goal ${state.targetWeight} ${state.weightUnit}, ${state.experience}, ${state.trainingMode.label}, ${state.preferredMinutes} min). ")
            append("Goal: ${state.goals.joinToString(", ")}. ")
            append("Planned schedule: $scheduleText. Rest days: $restText. ")
            append("Explain briefly why this split fits their goal and remind them to keep clean form. Plain text only.")
        }
    }

    internal fun fallbackOnboardingBrief(
        state: PrototypeState,
        split: List<Routine>,
        weekdays: List<Int>
    ): String {
        val dayLabels = weekdays.joinToString("/") { WeekdayNames[it - 1] }
        val modeLabel = state.trainingMode.label
        val goalLabel = state.goals.firstOrNull() ?: "Stay active"
        val firstName = split.firstOrNull()?.name ?: "your starter routine"
        return "${state.name.ifBlank { "You" }}'s $modeLabel plan is set for $dayLabels (${weekdays.size}x/wk · ${state.preferredMinutes} min) tailored for ${state.experience.lowercase()} $goalLabel, starting with $firstName."
    }

    private fun buildWeeklyPlan(state: PrototypeState): CoachReply {
        val start = weekStart(localDay())
        val workoutWeekdays = state.scheduledWorkoutWeekdays()
        val split = state.tailoredStarterSplit(workoutWeekdays.size, registerCustom = true)
        val splitByWeekday = workoutWeekdays.mapIndexed { idx, wd -> wd to split[idx] }.toMap()

        val scheduledLines = mutableListOf<String>()
        var savedCount = 0
        var failedCount = 0
        for (offset in 0..6) {
            val day = plusDays(start, offset)
            val wd = weekday(day)
            val existing = state.plans.firstOrNull { it.day == day }
            if (existing != null) {
                scheduledLines += "${WeekdayNames[wd - 1]}: ${existing.title} (${existing.kind.name.lowercase()})"
                continue
            }
            val plan = when {
                wd in state.restDays -> PlannedSession(day = day, kind = PlanKind.Rest, title = "Rest & recovery", notes = "Light walk or mobility")
                wd in splitByWeekday -> {
                    val r = splitByWeekday.getValue(wd)
                    PlannedSession(day = day, kind = PlanKind.Workout, title = r.name, notes = "Tailored setup · ${state.trainingMode.label} · ${r.minutes}m")
                }
                else -> PlannedSession(day = day, kind = PlanKind.Rest, title = "Rest & recovery", notes = "Light walk or mobility")
            }
            if (state.putPlan(plan)) {
                savedCount++
                scheduledLines += "${WeekdayNames[wd - 1]}: ${plan.title}"
            } else {
                failedCount++
            }
        }

        val targetWorkouts = workoutWeekdays.size
        val header = if (failedCount == 0 && savedCount > 0) {
            "I updated your weekly planner ($savedCount days scheduled) based on your ${targetWorkouts}-workout ${state.trainingMode.label.lowercase()} target and equipment:"
        } else if (failedCount == 0) {
            "Your weekly planner already has sessions scheduled for this week:"
        } else {
            "I could not save $failedCount day(s) to your weekly planner. Here is what is currently scheduled:"
        }
        return CoachReply(
            text = "$header\n\n${scheduledLines.joinToString("\n")}",
            tag = "WEEKLY PLAN",
            actionLabel = "Open weekly planner",
            actionRoute = Route.Planner
        )
    }

    private fun analyzeTraining(state: PrototypeState, rec: CoachRecommendation): CoachReply {
        val counts = state.primarySetCounts("Week")
        val weekW = state.periodWorkouts("Week")
        val weekA = state.periodActivities("Week")
        val allMuscles = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core")
        val neglected = allMuscles.filter { (counts[it] ?: 0) == 0 }
        val summary = if (counts.isEmpty()) {
            "You haven't logged strength working sets in the past 7 days yet."
        } else {
            "Past 7 days working sets: " + counts.entries.joinToString(", ") { "${it.key}: ${it.value}" } + "."
        }
        val gap = if (neglected.isNotEmpty() && counts.isNotEmpty()) {
            "\n\nUnder-trained this week: ${neglected.joinToString(", ")}. Ask me to \"create a ${neglected.first().lowercase()} workout\" to balance it out."
        } else ""
        return CoachReply(
            text = "$summary\nSessions: ${weekW.size} workouts, ${weekA.size} outdoor/cardio activities.$gap\n\n${rec.recoveryTip}",
            tag = "TRAINING ANALYSIS",
            actionLabel = "View stats",
            actionRoute = Route.Stats
        )
    }

    private fun answerAppQuestion(state: PrototypeState, q: String): CoachReply? {
        return when {
            "setup" in q || "onboarding" in q || "re-run" in q || "rerun" in q ->
                CoachReply(
                    text = "To run the setup again: open Settings (top-right gear icon) -> Re-run Setup. You can update your profile, goals, equipment, and character anytime.",
                    tag = "APP GUIDE · SETUP",
                    actionLabel = "Open Settings",
                    actionRoute = Route.Settings
                )
            "account" in q || "sign in" in q || "login" in q || "offline" in q ->
                CoachReply(
                    text = "No account is needed. Workout logging, routines, hardware step counting (with Activity Recognition permission), .tamo backups/exports, and the built-in coach guidance work offline. GPS location also works offline, while new map tiles need internet the first time an area is viewed (previously viewed tiles cache locally). On-device AI chat models work offline once installed (optional models require a one-time download).",
                    tag = "APP GUIDE · OFFLINE",
                    actionLabel = "Manage local data",
                    actionRoute = Route.Data
                )
            ("change" in q || "update" in q) && "goal" in q ->
                CoachReply(
                    text = "You can change your weekly workout/minute/distance targets in Train -> Weekly fitness goals, or update your main fitness goals via Settings -> Re-run Setup.",
                    tag = "APP GUIDE · GOALS",
                    actionLabel = "Weekly fitness goals",
                    actionRoute = Route.FitnessGoals
                )
            "character" in q || "avatar" in q || RX_WORD_HAIR.containsMatchIn(q) || "outfit" in q || "wardrobe" in q ->
                CoachReply(
                    text = "To customize your character: go to the You tab -> tap your Character / Edit character (or Wardrobe for owned items).",
                    tag = "APP GUIDE · CHARACTER",
                    actionLabel = "Edit character",
                    actionRoute = Route.Character
                )
            "coin" in q || RX_WORD_XP.containsMatchIn(q) || "level" in q || "shop" in q || "cosmetic" in q ->
                CoachReply(
                    text = "Completed workouts and activities (1+ min) award XP and Coins. Leveling up grants +100 bonus coins and stat points for your Tamaraw companion. Spend coins in the Shop or customize your look in Character.",
                    tag = "APP GUIDE · COMPANION",
                    actionLabel = "Open Shop",
                    actionRoute = Route.Shop
                )
            "history" in q || "past workout" in q ->
                CoachReply(
                    text = "All saved workouts and GPS runs live in History (accessible from Home, Train, or Move -> Recent sessions), where you can inspect sets, view recorded GPS routes, or edit entries.",
                    tag = "APP GUIDE · HISTORY",
                    actionLabel = "Open History",
                    actionRoute = Route.History
                )
            "backup" in q || "export" in q || "csv" in q || "gpx" in q || "restore" in q ->
                CoachReply(
                    text = "Everything in TaMo is stored locally on your device. Go to Settings -> Your local data to save a full .tamo backup, restore from a backup file, or export workouts (CSV), activities (CSV), and GPS routes (GPX).",
                    tag = "APP GUIDE · DATA",
                    actionLabel = "Manage local data",
                    actionRoute = Route.Data
                )
            RX_STEP_QUERY.containsMatchIn(q) ->
                CoachReply(
                    text = "TaMo reads your phone's hardware step sensor directly on-device. Open Move -> Step monitor (or Home -> Steps) to grant Activity Recognition permission and track your daily step goal.",
                    tag = "APP GUIDE · STEPS",
                    actionLabel = "Open Step monitor",
                    actionRoute = Route.Steps
                )
            "plate" in q || "calculator" in q ->
                CoachReply(
                    text = "During any active strength workout, tap the Settings/Options icon in the top-right bar -> Plate calculator to calculate exact barbell plates per side for your target weight.",
                    tag = "APP GUIDE · WORKOUT",
                    actionLabel = "Open Train",
                    actionRoute = Route.Train
                )
            "gps" in q || "map" in q || "route" in q || "outdoor" in q ->
                CoachReply(
                    text = "For live GPS tracking: open the Move tab -> choose Walking, Running, or Cycling -> tap Start activity. TaMo uses an offline-friendly monochrome map with live pace, distance, Recenter, DARK/LIGHT/TOPO map layers, and saves your GPS route into History (exportable as GPX).",
                    tag = "APP GUIDE · GPS",
                    actionLabel = "Open Move hub",
                    actionRoute = Route.Move
                )
            else -> null
        }
    }

    private fun tryRememberCompanionFact(
        state: PrototypeState,
        raw: String,
        q: String,
        companionLabel: String,
        userLabel: String
    ): CoachReply? {
        // Explicit liking overrides previous dislike contradiction
        val explicitLike = RX_EXPLICIT_LIKE.find(raw.trim())?.groupValues?.get(1)?.trim()
        if (explicitLike != null && ("burpee" in explicitLike.lowercase() || "squat" in explicitLike.lowercase() || "plank" in explicitLike.lowercase() || "push" in explicitLike.lowercase() || "lunge" in explicitLike.lowercase())) {
            val subjectKey = explicitLike.lowercase().removeSuffix("s").replace(RX_NON_ALNUM, "_").trim('_')
            state.removeCoachMemoryByKey("restrict.$subjectKey")
            state.rememberCoachMemory(MemoryCategory.WORKOUT_PREFERENCES, "like.$subjectKey", "Likes: $explicitLike", epochMillis())
            return CoachReply(text = "Updated my memory, $userLabel — I noted that you like $explicitLike.", tag = "MEMORY · SAVED")
        }

        val isExplicitRemember = ("remember" in q || "tandaan mo" in q) && "do you remember" !in q && "what do you remember" !in q
        val hasTemporaryMarker = listOf("today", "tonight", "right now", "currently", "this week", "only have").any { it in q }
        if (!isExplicitRemember && hasTemporaryMarker) return null

        val extracted = when {
            isExplicitRemember && RX_REMEMBER_Q.find(q, 0) != null -> {
                val rawMatch = RX_REMEMBER_RAW.find(raw.trim())?.groupValues?.get(1)?.trim()
                val qMatch = RX_REMEMBER_Q.find(q)?.groupValues?.get(1)?.trim()
                val text = (rawMatch ?: qMatch)?.removePrefix("gusto ko ng ")?.trim()
                text?.let {
                    val (cat, key) = classifyCoachMemory(it)
                    Triple(cat, key, it)
                }
            }
            "i hate " in q || "i dislike " in q || "ayaw ko ng " in q -> {
                val body = RX_DISLIKE_RAW.find(raw.trim())?.groupValues?.get(1)?.trim()
                body?.let {
                    val k = it.lowercase().removeSuffix("s").replace(RX_NON_ALNUM, "_").trim('_').take(28)
                    Triple(MemoryCategory.RESTRICTIONS, "restrict.$k", "Dislikes: $it")
                }
            }
            "vegetarian" in q || "vegan" in q || "halal" in q || "lactose intolerant" in q || "keto" in q -> {
                val tag = listOf("vegetarian", "vegan", "halal", "lactose intolerant", "keto").first { it in q }
                Triple(MemoryCategory.NUTRITION_PREFERENCES, "nutrition.diet", "Diet: $tag")
            }
            "night shift" in q -> Triple(MemoryCategory.SCHEDULE, "schedule.shift", "Schedule: works night shifts")
            "work out in the morning" in q || "prefer morning" in q || "train in the morning" in q ->
                Triple(MemoryCategory.SCHEDULE, "schedule.time_of_day", "Schedule: prefers morning workouts")
            "work out at night" in q || "prefer evening" in q || "train in the evening" in q || "train at night" in q ->
                Triple(MemoryCategory.SCHEDULE, "schedule.time_of_day", "Schedule: prefers evening workouts")
            else -> null
        } ?: return null

        val clean = extracted.third.trimEnd('.', '!', '?').trim()
        if (clean.length < 3) return null
        return when (state.rememberCoachMemory(extracted.first, extracted.second, clean, epochMillis())) {
            CoachMemorySaveResult.ADDED -> CoachReply(
                text = "Got it, $userLabel — saved to ${extracted.first.label}: \"$clean\". I'll remember this across all our chats.",
                tag = "MEMORY · SAVED"
            )
            CoachMemorySaveResult.UPDATED -> CoachReply(
                text = "Updated ${extracted.first.label} in memory: \"$clean\" (replaced the previous entry).",
                tag = "MEMORY · SAVED"
            )
            CoachMemorySaveResult.ALREADY_EXISTS -> CoachReply(
                text = "I already have \"$clean\" saved in ${extracted.first.label}, $userLabel!",
                tag = "MEMORY · SAVED"
            )
            CoachMemorySaveResult.IGNORED -> null
        }
    }

    private fun answerPersonalStats(
        state: PrototypeState,
        q: String,
        snap: CoachProfileSnapshot
    ): CoachReply? {
        if ("my xp" in q || "how much xp" in q || "xp to level" in q || "next level" in q || "my level" in q || "my coins" in q || "how many coins" in q) {
            val remaining = (state.xpTarget - state.xp).coerceAtLeast(0)
            return CoachReply(
                text = "You're Level ${state.level} with ${state.xp}/${state.xpTarget} XP ($remaining XP needed for Level ${state.level + 1}) and ${state.coins} coins.",
                tag = "STATS · XP & COINS",
                actionLabel = "Open Shop",
                actionRoute = Route.Shop
            )
        }
        if ("personal record" in q || "my pr" in q || RX_WORD_PR.containsMatchIn(q) || "heaviest" in q || "best lift" in q) {
            val targetEx = findExerciseInQuery(state.exercises, q)
            if (targetEx != null) {
                var bestKg = 0.0
                var bestReps = 0
                state.savedWorkouts.forEach { w ->
                    w.sets.filterKeys { it.equals(targetEx.name, ignoreCase = true) }.values.flatten()
                        .filter { it.done }
                        .forEach { row ->
                            val kg = row.kg.toDoubleOrNull() ?: 0.0
                            val reps = row.reps.toIntOrNull() ?: 0
                            if (kg > bestKg) bestKg = kg
                            if (reps > bestReps) bestReps = reps
                        }
                }
                val wUnit = normalizeWeightUnit(state.weightUnit)
                val text = when {
                    bestKg > 0.0 -> "Your ${targetEx.name} PR is ${formatLoadWithUnit(bestKg, wUnit)} (best logged reps: $bestReps)."
                    bestReps > 0 -> "Your ${targetEx.name} best logged set is $bestReps reps (bodyweight / unlogged weight)."
                    else -> "You haven't logged ${targetEx.name} yet. Log a session with ${targetEx.name} in Train and I'll track your PR!"
                }
                return CoachReply(text = text, tag = "STATS · PRs", actionLabel = "View ${targetEx.name}", actionRoute = Route.Exercise, actionArg = targetEx.name)
            }
            val wUnit = normalizeWeightUnit(state.weightUnit)
            val bestByExercise = mutableMapOf<String, Double>()
            state.savedWorkouts.forEach { w ->
                w.sets.forEach { (ex, rows) ->
                    rows.filter { it.done }.forEach { row ->
                        val kg = row.kg.toDoubleOrNull() ?: 0.0
                        if (kg > (bestByExercise[ex] ?: 0.0)) bestByExercise[ex] = kg
                    }
                }
            }
            val text = if (bestByExercise.isEmpty()) {
                "You haven't logged any weighted strength PRs yet. Finish a strength session in Train and I'll track your heaviest lifts here!"
            } else {
                val top = bestByExercise.entries.sortedByDescending { it.value }.take(5)
                    .joinToString("\n") { "• ${it.key}: ${formatLoadWithUnit(it.value, wUnit)}" }
                "Your top logged lifts so far:\n\n$top"
            }
            return CoachReply(text = text, tag = "STATS · PRs", actionLabel = "Open History", actionRoute = Route.History)
        }
        if ("longest run" in q || "fastest" in q || "best pace" in q || "gps record" in q) {
            val bestAct = state.savedActivities.filter { (it.metric ?: 0.0) > 0.0 }.maxByOrNull { it.metric ?: 0.0 }
            val text = if (bestAct == null) {
                "You haven't logged a distance activity yet. Start a GPS run, walk, or ride in Move to set your first record!"
            } else {
                val km = ((bestAct.metric ?: 0.0) * 100).roundToInt() / 100.0
                val distLabel = if (state.units == "Imperial") "${((km * 0.621371 * 100).roundToInt() / 100.0)} mi" else "$km km"
                val mins = (bestAct.duration / 60).coerceAtLeast(1)
                "Your longest logged outdoor session is ${bestAct.type}: $distLabel in $mins min."
            }
            return CoachReply(text = text, tag = "STATS · DISTANCE", actionLabel = "Open Move hub", actionRoute = Route.Move)
        }
        if ("how many steps" in q || "my steps" in q || "steps today" in q) {
            val stepsToday = state.effectiveStepsToday(0)
            return CoachReply(
                text = "You have $stepsToday / ${state.dailyStepGoal} logged steps today. Open Move -> Step monitor to sync live hardware pedometer steps.",
                tag = "STATS · STEPS",
                actionLabel = "Open Step monitor",
                actionRoute = Route.Steps
            )
        }
        return null
    }

    private fun answerTrainingJournalAndHikingIntelligence(state: PrototypeState, q: String): CoachReply? {
        // 1. Neglected / undertrained muscles ("Which muscles did I neglect this week?")
        if (("neglect" in q || "undertrain" in q || "skip" in q || "miss" in q || "lagging" in q) &&
            ("muscle" in q || "body" in q || "group" in q || "week" in q || "month" in q)
        ) {
            val isMonth = "month" in q
            val win = if (isMonth) FlexPeriodWindow.D30 else FlexPeriodWindow.D7
            val winLabel = if (isMonth) "past 30 days" else "past 7 days"
            val heat = state.computeMuscleHeatMap(win)
            if (state.savedWorkouts.isEmpty()) {
                return CoachReply(
                    text = "You haven't logged any workouts yet, so all muscle groups are fresh and ready to train!",
                    tag = "MUSCLE BALANCE",
                    actionLabel = "Open Train",
                    actionRoute = Route.Train
                )
            }
            val zeroed = heat.filter { it.effectiveSets <= 0.1 }.map { it.region.title }
            val under = heat.filter { it.effectiveSets in 0.15..1.99 }.map { "${it.region.title} (${number(it.effectiveSets)} sets)" }
            val topTrained = heat.filter { it.effectiveSets >= 2.0 }.sortedByDescending { it.effectiveSets }.take(4)
                .joinToString(", ") { "${it.region.title} (${number(it.effectiveSets)})" }
            val text = buildString {
                if (zeroed.isEmpty() && under.isEmpty()) {
                    append("Great balance in the $winLabel — every major muscle group got at least 2 effective sets ($topTrained).")
                } else {
                    if (zeroed.isNotEmpty()) append("Untrained in the $winLabel: ${zeroed.joinToString(", ")}. ")
                    if (under.isNotEmpty()) append("Low stimulus (<2 sets): ${under.joinToString(", ")}. ")
                    if (topTrained.isNotBlank()) append("Most trained: $topTrained.")
                }
            }
            return CoachReply(text = text.trim(), tag = "MUSCLE BALANCE", actionLabel = "Open Body Map", actionRoute = Route.Muscles)
        }

        // 2. Progression check ("Am I getting stronger in bench press?")
        if ("getting stronger" in q || "am i stronger" in q || "bench press progress" in q || "tested 1rm" in q || "estimated 1rm" in q) {
            val ex = findExerciseInQuery(state.exercises, q)
                ?: state.savedWorkouts.firstOrNull()?.sets?.keys?.firstOrNull()?.let { n -> state.exercises.find { it.name == n } }
            if (ex == null) {
                return CoachReply(
                    text = "Log a workout with weighted sets first so I can track your progression and 1RM estimates.",
                    tag = "STRENGTH TREND",
                    actionLabel = "Open Strength",
                    actionRoute = Route.Strength
                )
            }
            val pr = state.computeExercisePrBreakdown(ex)
            val wUnit = normalizeWeightUnit(state.weightUnit)
            val text = if (pr.sessionsCount == 0) {
                "You haven't logged ${ex.name} yet. Add it to a workout to start tracking your strength trend."
            } else {
                val maxInfo = pr.testedOneRepMaxKg?.let { "Tested 1RM: ${formatLoadWithUnit(it, wUnit)}" }
                    ?: pr.estimatedOneRepMaxKg?.let { "Est. 1RM: ~${formatLoadWithUnit(it, wUnit)} (calculated from reps)" }
                    ?: "Best reps: ${pr.maxReps}"
                "Across ${pr.sessionsCount} session(s) of ${ex.name}: $maxInfo · All-time best: ${pr.allTimeBestLabel}. Trend: ${pr.previousVsCurrentDelta}"
            }
            return CoachReply(text = text, tag = "STRENGTH TREND", actionLabel = "View progression", actionRoute = Route.ExerciseProgress, actionArg = ex.name)
        }

        // 3. Best split workout ("Show my best leg workout", "best push workout")
        if ("best" in q && ("workout" in q || "leg" in q || "push" in q || "pull" in q || "upper" in q || "lower" in q)) {
            val wantedSplit = when {
                "leg" in q -> WorkoutSplitKind.LegDay
                "push" in q -> WorkoutSplitKind.PushDay
                "pull" in q -> WorkoutSplitKind.PullDay
                "upper" in q -> WorkoutSplitKind.UpperBody
                "lower" in q -> WorkoutSplitKind.LowerBody
                else -> null
            }
            val candidates = if (wantedSplit != null) {
                state.savedWorkouts.filter { w ->
                    val js = state.computeWorkoutJournalSummary(w)
                    js.split == wantedSplit
                }
            } else state.savedWorkouts.toList()
            val best = candidates.maxWithOrNull(compareBy<SavedWorkout>({ it.volumeKg }, { it.duration }))
            val wUnit = normalizeWeightUnit(state.weightUnit)
            return if (best == null) {
                CoachReply(
                    text = "You haven't logged any matching ${wantedSplit?.badge?.lowercase() ?: "strength"} workouts yet. Complete one in Train and it will appear here!",
                    tag = "JOURNAL · BEST",
                    actionLabel = "Open Templates",
                    actionRoute = Route.Templates
                )
            } else {
                val summary = state.computeWorkoutJournalSummary(best)
                val dayStr = if (best.timestamp > 0L) shortDay(localDay(best.timestamp)) else "Saved workout"
                CoachReply(
                    text = "Your best ${wantedSplit?.badge?.lowercase() ?: ""} workout is ${best.title} ($dayStr): ${formatVolume(summary.volumeKg, wUnit)} $wUnit across ${summary.workingSetsCount} working sets in ${clock(best.duration)}.",
                    tag = "JOURNAL · BEST",
                    actionLabel = "Open Journal",
                    actionRoute = Route.HistoryDetail,
                    actionArg = best.id
                )
            }
        }

        // 4. Compare last two hiking sessions
        if ("compare" in q && ("hik" in q || "trail" in q || "climb" in q || "last two" in q)) {
            val cmp = state.compareLastTwoHikes()
                ?: return CoachReply(
                    text = "You need at least 2 recorded Hiking sessions (60s+) to compare elevation gain and distance.",
                    tag = "HIKING COMPARE",
                    actionLabel = "Start Hike",
                    actionRoute = Route.ActivityPrep,
                    actionArg = "Hiking"
                )
            val imperial = state.units == "Imperial"
            val dUnit = if (imperial) "mi" else "km"
            val dScale = if (imperial) 0.621371 else 1.0
            val dDeltaSign = if (cmp.distanceDeltaKm >= 0) "+" else ""
            val gDeltaSign = if (cmp.gainDeltaM >= 0) "+" else ""
            val text = "Comparing your last 2 hikes:\n" +
                "• Latest: ${shareDistance(cmp.latest.distanceKm * dScale)} $dUnit, +${cmp.latest.elevationGainM.roundToInt()} m climb (${clock(cmp.latest.durationSec)})\n" +
                "• Previous: ${shareDistance(cmp.previous.distanceKm * dScale)} $dUnit, +${cmp.previous.elevationGainM.roundToInt()} m climb (${clock(cmp.previous.durationSec)})\n" +
                "• Delta: $dDeltaSign${shareDistance(cmp.distanceDeltaKm * dScale)} $dUnit · $gDeltaSign${cmp.gainDeltaM.roundToInt()} m gain."
            return CoachReply(text = text, tag = "HIKING COMPARE", actionLabel = "Open Latest Hike", actionRoute = Route.HistoryDetail, actionArg = cmp.latest.activityId)
        }

        // 5. Monthly hiking elevation query ("How much elevation did I climb this month?")
        if ("elevation" in q || "climb" in q || ("hik" in q && ("month" in q || "week" in q || "how much" in q || "stat" in q || "total" in q))) {
            val (count, distKm, gainM) = state.monthlyHikingSummary()
            if (count == 0) {
                return CoachReply(
                    text = "You haven't recorded any outdoor hiking sessions in the past 30 days yet. Select Hiking in Move to track distance and GPS/barometric elevation!",
                    tag = "HIKING · ELEVATION",
                    actionLabel = "Start a Hike",
                    actionRoute = Route.ActivityPrep,
                    actionArg = "Hiking"
                )
            }
            val imperial = state.units == "Imperial"
            val dStr = if (imperial) "${shareDistance(distKm * 0.621371)} mi" else "${shareDistance(distKm)} km"
            return CoachReply(
                text = "Over the past 30 days you logged $count hike${if (count == 1) "" else "s"} totaling $dStr with +${gainM.roundToInt()} m of verified elevation climbed.",
                tag = "HIKING · ELEVATION",
                actionLabel = "View Hikes",
                actionRoute = Route.History,
                actionArg = "Hiking"
            )
        }

        // 6. Fitness rank & monthly consistency ("What is my rank?", "How consistent was I this month?")
        if ("my rank" in q || "fitness rank" in q || "rank progress" in q || ("consistent" in q && ("month" in q || "week" in q || "how " in q))) {
            val rank = state.computeTamoRank()
            val metrics = state.computeAchievementMetrics()
            val overview30 = state.computeFlexOverview(FlexPeriodWindow.D30)
            return CoachReply(
                text = "You're currently ${rank.displayTitle} (${rank.totalScore}/1000 Rank Pts · ${rank.pointsToNextTier} pts to ${rank.nextRankLabel}). " +
                    "In the past 30 days you trained on ${overview30.activeDaysInWindow} active day(s) (${overview30.totalSessions} total sessions), with a current streak of ${metrics.currentStreakDays}d and best streak of ${metrics.bestStreakDays}d.",
                tag = "RANK & CONSISTENCY",
                actionLabel = "Open Rank Dashboard",
                actionRoute = Route.Rank
            )
        }

        return null
    }

    private fun manageRestPreference(state: PrototypeState, query: String): CoachReply? {
        val lastReply = state.coachMessages.lastOrNull { !it.fromUser }
        val contextual = lastReply?.actionRoute == Route.WorkoutPrefs && lastReply.tag.startsWith("APP CONTROL")
        val named = RX_REST_NAMED.containsMatchIn(query)
        val followUp = contextual && RX_REST_FOLLOWUP.matches(query)
        val explicitChange = named && RX_REST_VERB.containsMatchIn(query)
        val undo = RX_REST_UNDO.containsMatchIn(query)
        if (!(explicitChange || followUp || (undo && (named || contextual)))) return null

        fun receipt(text: String) = CoachReply(text, "APP CONTROL · REST", "Workout prefs", Route.WorkoutPrefs)
        if (undo) {
            val last = state.coachRestChange
            if (last == null || state.restSeconds != last.second) {
                state.coachRestChange = null
                return receipt("There is no recent coach rest change to undo. Default rest is ${state.restSeconds}s.")
            }
            state.restSeconds = last.first
            state.coachRestChange = null
            return receipt("Restored your default rest to ${state.restSeconds}s.")
        }
        if (RX_REST_ACTIVE.containsMatchIn(query)) {
            return receipt("The running rest timer is adjustable from the workout’s Rest controls. Default rest is ${state.restSeconds}s.")
        }
        val seconds = RX_REST_SECONDS.find(query)?.let {
            val number = it.groupValues[1].toInt()
            if (it.groupValues[2].startsWith("min")) number * 60 else number
        }
        if (seconds == null || seconds !in 0..600) {
            return receipt("Give a duration between 0 and 600 seconds. Default rest is ${state.restSeconds}s.")
        }
        if (seconds == state.restSeconds) return receipt("Default rest is already ${seconds}s.")
        state.coachRestChange = state.restSeconds to seconds
        state.restSeconds = seconds
        return receipt("Default rest is now ${state.restSeconds}s. A saved routine can specify its own rest.")
    }

    private fun manageExerciseHistoryAndRoutine(state: PrototypeState, q: String): CoachReply? {
        if ("pause" in q && "workout timer" in q) {
            if (state.workoutActive) state.pauseWorkout(true)
            return CoachReply(
                text = if (state.workoutActive) "Paused your active workout timer." else "Open a workout before pausing its session timer.",
                tag = "APP CONTROL · TIMER",
                actionLabel = "Open Train",
                actionRoute = Route.Train
            )
        }
        if ("remind me" in q && ("train" in q || "workout" in q || "monday" in q || "thursday" in q || "every" in q)) {
            return CoachReply(
                text = "You can set or toggle recurring workout reminders (days & time) directly in Reminders. Open the shortcut below.",
                tag = "APP CONTROL · REMINDER",
                actionLabel = "Open Reminders",
                actionRoute = Route.Reminders
            )
        }
        if (q.startsWith("undo")) {
            if ("workout timer" in q || "pause" in q) {
                val active = state.workoutActive
                if (active) state.pauseWorkout(false)
                return CoachReply(text = if (active) "Resumed your active workout timer." else "There is no active workout timer to resume.", tag = "APP CONTROL · TIMER")
            }
            return CoachReply(text = "Tell me which setting you want to undo, such as the default rest timer.", tag = "CLARIFY")
        }
        val ex = findExerciseInQuery(state.exercises, q) ?: return null
        if ("compare" in q && "volume" in q) {
            val nowMs = epochMillis()
            val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
            var thisMonthVol = 0.0
            var lastMonthVol = 0.0
            var thisMonthReps = 0
            var lastMonthReps = 0
            state.savedWorkouts.forEach { w ->
                val rows = w.sets.filterKeys { it.equals(ex.name, ignoreCase = true) }.values.flatten().filter { it.done }
                if (rows.isEmpty()) return@forEach
                val age = if (w.timestamp > 0L) nowMs - w.timestamp else 0L
                val vol = rows.sumOf { (it.kg.toDoubleOrNull() ?: 0.0) * (it.reps.toIntOrNull() ?: 0) }
                val reps = rows.sumOf { it.reps.toIntOrNull() ?: 0 }
                if (age <= thirtyDaysMs) {
                    thisMonthVol += vol
                    thisMonthReps += reps
                } else if (age <= thirtyDaysMs * 2) {
                    lastMonthVol += vol
                    lastMonthReps += reps
                }
            }
            val wUnit = normalizeWeightUnit(state.weightUnit)
            val text = if (thisMonthReps == 0 && lastMonthReps == 0) {
                "You haven't logged ${ex.name} in the past 60 days yet. Log a session in Train to compare monthly volume."
            } else {
                val curVol = formatVolume(thisMonthVol, wUnit)
                val prevVol = formatVolume(lastMonthVol, wUnit)
                "For ${ex.name}: this month is $curVol $wUnit ($thisMonthReps reps) vs last month $prevVol $wUnit ($lastMonthReps reps)."
            }
            return CoachReply(text = text, tag = "STATS · VOLUME", actionLabel = "Open History", actionRoute = Route.History)
        }
        if (("last time" in q || "when" in q) && "logged" in q) {
            val match = state.savedWorkouts.firstOrNull { w ->
                w.sets.keys.any { it.equals(ex.name, ignoreCase = true) }
            }
            val text = if (match == null) {
                "You haven't logged ${ex.name} in your workout history yet."
            } else {
                val dayStr = if (match.timestamp > 0L) localDay(match.timestamp) else "recently"
                val setCount = match.sets.filterKeys { it.equals(ex.name, ignoreCase = true) }.values.flatten().size
                "You last logged ${ex.name} on $dayStr in \"${match.title}\" ($setCount sets)."
            }
            return CoachReply(text = text, tag = "STATS · HISTORY", actionLabel = "Open History", actionRoute = Route.History)
        }
        if ("edit" in q && "last" in q && "set" in q) {
            val wUnit = normalizeWeightUnit(state.weightUnit)
            val afterTo = q.substringAfter("to", "")
            val deltaMatch = RX_EDIT_SET_DELTA.find(afterTo)
            val rawTarget = deltaMatch?.groupValues?.get(1)?.toDoubleOrNull()
            val explicitUnit = deltaMatch?.groupValues?.get(2).orEmpty()
            val targetKg = rawTarget?.let { v ->
                val isLb = explicitUnit.startsWith("lb") || (explicitUnit.isBlank() && wUnit == "lb")
                if (isLb) v / LB_PER_KG else v
            }
            val isRelative = "+" in afterTo
            val wIdx = state.savedWorkouts.indexOfFirst { w -> w.sets.keys.any { it.equals(ex.name, ignoreCase = true) } }
            if (wIdx < 0 || targetKg == null) {
                return CoachReply(
                    text = "I couldn't find a logged ${ex.name} set to edit yet. Log a workout with ${ex.name} first, or edit past sessions directly in History.",
                    tag = "HISTORY · EDIT",
                    actionLabel = "Open History",
                    actionRoute = Route.History
                )
            }
            val w = state.savedWorkouts[wIdx]
            val key = w.sets.keys.first { it.equals(ex.name, ignoreCase = true) }
            val rows = w.sets[key].orEmpty().toMutableList()
            if (rows.isEmpty()) return null
            val lastRow = rows.last()
            val oldKg = lastRow.kg.toDoubleOrNull() ?: 0.0
            val newKg = if (isRelative) oldKg + targetKg else targetKg
            if (!newKg.isFinite() || newKg < 0.0 || newKg > 10000.0) {
                return CoachReply(
                    text = "Please choose a valid load between 0 and 10,000 kg when updating ${ex.name}.",
                    tag = "HISTORY · EDIT",
                    actionLabel = "Open History",
                    actionRoute = Route.History
                )
            }
            val formattedKg = if (newKg % 1.0 == 0.0) newKg.toInt().toString() else ((newKg * 10).roundToInt() / 10.0).toString()
            rows[rows.lastIndex] = lastRow.copy(kg = formattedKg)
            val newSets = w.sets.toMutableMap().apply { put(key, rows) }
            val updatedVolKg = workoutVolume(newSets, state.exercises)
            state.savedWorkouts[wIdx] = w.copy(sets = newSets, volumeKg = updatedVolKg)
            state.sessions.indexOfFirst { it.id == w.id }.takeIf { it >= 0 }?.let { sIdx ->
                val curSession = state.sessions[sIdx]
                val updatedValue = if (updatedVolKg > 0.0) "${formatVolume(updatedVolKg, wUnit)} $wUnit" else curSession.value
                state.sessions[sIdx] = curSession.copy(value = updatedValue)
            }
            return CoachReply(
                text = "Updated your last ${ex.name} set in \"${w.title}\" to ${formatLoadWithUnit(newKg, wUnit)}.",
                tag = "HISTORY · UPDATED",
                actionLabel = "Open History",
                actionRoute = Route.History
            )
        }
        if ("add" in q && ("active workout" in q || "routine" in q || "sets of" in q)) {
            val ctx = state.coachContext
            val updated = (ctx.activeExercises + ex).distinctBy { it.name }
            val rName = ctx.activeRoutineName ?: "Coach Custom"
            val rIdx = state.routines.indexOfFirst { it.name == rName }
            if (rIdx >= 0) {
                state.routines[rIdx] = state.routines[rIdx].copy(exercises = updated.map { it.name })
            } else {
                state.routines.add(0, Routine(rName, ex.muscle, 20, updated.map { it.name }, state.experience))
            }
            state.coachContext = ctx.copy(activeRoutineName = rName, activeExercises = updated, activeExercise = ex, lastTopic = "workout")
            return CoachReply(
                text = "Added ${ex.name} to $rName (${updated.size} exercises total).",
                tag = "ROUTINE UPDATED",
                actionLabel = "Start $rName",
                actionRoute = Route.WorkoutPrep,
                actionArg = rName
            )
        }
        if (("delete" in q || "remove" in q) && ("routine" in q || "workout" in q)) {
            val ctx = state.coachContext
            val rName = ctx.activeRoutineName ?: state.routines.firstOrNull()?.name ?: "Coach Custom"
            val existingCount = state.routines.firstOrNull { it.name == rName }?.exercises?.size ?: ctx.activeExercises.size
            if (existingCount <= 1) {
                return CoachReply(
                    text = "$rName needs at least 1 exercise. Swap ${ex.name} instead of removing the only movement.",
                    tag = "ROUTINE UPDATED",
                    actionLabel = "Start $rName",
                    actionRoute = Route.WorkoutPrep,
                    actionArg = rName
                )
            }
            val updated = ctx.activeExercises.filterNot { it.name.equals(ex.name, ignoreCase = true) }
            state.routines.indexOfFirst { it.name == rName }.takeIf { it >= 0 }?.let { idx ->
                val cur = state.routines[idx]
                val nextExs = cur.exercises.filterNot { it.equals(ex.name, ignoreCase = true) }
                if (nextExs.isNotEmpty()) state.routines[idx] = cur.copy(exercises = nextExs)
            }
            state.coachContext = ctx.copy(activeExercises = updated)
            return CoachReply(
                text = "Removed ${ex.name} from $rName.",
                tag = "ROUTINE UPDATED",
                actionLabel = "Start $rName",
                actionRoute = Route.WorkoutPrep,
                actionArg = rName
            )
        }
        return null
    }

    private data class FoodMacro(val label: String, val unitQty: Double, val unitKind: String, val kcal: Int, val protein: Double, val carbs: Double, val fat: Double)

    private val offlineFoods = listOf(
        FoodMacro("white rice", 1.0, "cup", 205, 4.3, 44.5, 0.4),
        FoodMacro("brown rice", 1.0, "cup", 216, 5.0, 44.8, 1.8),
        FoodMacro("boiled egg", 1.0, "piece", 78, 6.3, 0.6, 5.3),
        FoodMacro("scrambled egg", 2.0, "piece", 182, 12.2, 2.0, 13.5),
        FoodMacro("chicken breast", 100.0, "g", 165, 31.0, 0.0, 3.6),
        FoodMacro("chicken thigh", 100.0, "g", 209, 26.0, 0.0, 10.9),
        FoodMacro("tuna", 1.0, "can", 140, 28.0, 0.0, 2.0),
        FoodMacro("tapsilog", 1.0, "serving", 560, 28.0, 58.0, 22.0),
        FoodMacro("bangsilog", 1.0, "serving", 540, 30.0, 56.0, 20.0),
        FoodMacro("tosilog", 1.0, "serving", 580, 22.0, 62.0, 26.0),
        FoodMacro("longsilog", 1.0, "serving", 610, 20.0, 58.0, 32.0),
        FoodMacro("tokwa", 100.0, "g", 145, 15.0, 3.5, 8.0),
        FoodMacro("tofu", 100.0, "g", 145, 15.0, 3.5, 8.0),
        FoodMacro("oatmeal", 1.0, "cup", 150, 5.0, 27.0, 2.5),
        FoodMacro("banana", 1.0, "piece", 105, 1.3, 27.0, 0.4),
        FoodMacro("peanut butter", 2.0, "tbsp", 190, 7.0, 7.0, 16.0),
        FoodMacro("whey", 1.0, "scoop", 120, 24.0, 3.0, 1.5),
        FoodMacro("milk", 1.0, "cup", 150, 8.0, 12.0, 8.0),
        FoodMacro("salmon", 100.0, "g", 208, 20.4, 0.0, 13.4),
        FoodMacro("tilapia", 100.0, "g", 128, 26.0, 0.0, 2.7),
        FoodMacro("porkchop", 100.0, "g", 242, 27.0, 0.0, 14.0),
        FoodMacro("adobo", 1.0, "serving", 320, 26.0, 6.0, 20.0),
        FoodMacro("sinigang", 1.0, "serving", 240, 22.0, 12.0, 11.0)
    )

    private val foodQtyRegexByLabel: Map<String, Regex> = offlineFoods.associate { base ->
        base.label to Regex("""(\d+(?:\.\d+)?)\s*(?:cups?|g|grams?|cans?|pieces?|pcs?|tbsp|scoop)?\s*(?:of\s+)?${Regex.escape(base.label)}""")
    }

    private fun resolveScaledFood(q: String): Pair<String, FoodMacro>? {
        val matches = offlineFoods.filter { it.label in q }
        if (matches.isEmpty()) return null
        var totalKcal = 0
        var totalP = 0.0
        var totalC = 0.0
        var totalF = 0.0
        val labels = mutableListOf<String>()
        for (base in matches) {
            val qtyMatch = foodQtyRegexByLabel.getValue(base.label).find(q)
                ?: if (matches.size == 1) RX_FOOD_QTY_GENERIC.find(q) else null
            val parsedQty = qtyMatch?.groupValues?.get(1)?.toDoubleOrNull()
            val mult = if (parsedQty != null && parsedQty > 0.0) parsedQty / base.unitQty else 1.0
            val itemLabel = if (parsedQty != null) {
                val qStr = if (parsedQty % 1.0 == 0.0) parsedQty.toInt().toString() else parsedQty.toString()
                val unitSuffix = if (base.unitKind == "g") "g" else " ${base.unitKind}${if (parsedQty != 1.0) "s" else ""}"
                "$qStr$unitSuffix ${base.label}"
            } else base.label
            labels += itemLabel
            totalKcal += (base.kcal * mult).roundToInt()
            totalP += base.protein * mult
            totalC += base.carbs * mult
            totalF += base.fat * mult
        }
        val combined = FoodMacro(
            label = labels.joinToString(" + "),
            unitQty = 1.0,
            unitKind = "serving",
            kcal = totalKcal,
            protein = (totalP * 10).roundToInt() / 10.0,
            carbs = (totalC * 10).roundToInt() / 10.0,
            fat = (totalF * 10).roundToInt() / 10.0
        )
        return combined.label to combined
    }

    private fun answerFoodQuestion(state: PrototypeState, q: String): CoachReply? {
        val scaledPair = resolveScaledFood(q)
        val isFoodLog = q.startsWith("log ") && ("breakfast" in q || "lunch" in q || "dinner" in q || "snack" in q || scaledPair != null)
        val isMealPlan = "meal plan" in q
        val isFoodMacroQuery = ("calories" in q || "protein" in q || "macros" in q) && ("are in" in q || "meron sa" in q || "estimate macros for" in q || scaledPair != null)

        if (!isFoodLog && !isMealPlan && !isFoodMacroQuery) return null

        if (scaledPair == null && !isMealPlan) {
            val extracted = q.removePrefix("log ").substringBefore(" for ").substringAfter("are in ").substringAfter("meron sa ").substringAfter("estimate macros for ").trim('?', '.', ' ')
            return CoachReply(
                text = "I don't have verified nutrition data for \"${extracted.ifBlank { "that food" }}\" in TAMO's offline food database yet, so I won't guess its calories or macros. Supported staples include rice, eggs, chicken, tuna, fish, tofu/tokwa, oatmeal, banana, and common Filipino meals (tapsilog, bangsilog, adobo, sinigang).",
                tag = "FOOD UNKNOWN"
            )
        }

        val (displayLabel, food) = scaledPair ?: ("your meal" to offlineFoods.first())
        state.coachContext = state.coachContext.copy(lastFoodItem = displayLabel, lastTopic = "food")

        if (isFoodLog) {
            val meal = when {
                "breakfast" in q -> "Breakfast"
                "lunch" in q -> "Lunch"
                "dinner" in q -> "Dinner"
                else -> "Snack"
            }
            val today = localDay()
            state.foodLogs.add(FoodLogEntry(meal, displayLabel, food.kcal, food.protein, food.carbs, food.fat, today))
            val todayLogs = state.foodLogs.filter { it.day == today }
            val totalKcal = todayLogs.sumOf { it.calories }
            val totalProt = ((todayLogs.sumOf { it.proteinG } * 10).roundToInt() / 10.0)
            return CoachReply(
                text = "Logged $displayLabel for $meal (~${food.kcal} kcal · ${food.protein}g protein).\n\nToday's logged total: $totalKcal kcal · ${totalProt}g protein across ${todayLogs.size} entry(ies).",
                tag = "FOOD LOGGED"
            )
        }

        if (isMealPlan) {
            val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            val planLines = days.mapIndexed { idx, d ->
                val lunch = if (idx % 2 == 0) "$displayLabel + grilled chicken & veggies" else "$displayLabel + tuna/tokwa & greens"
                "$d: Breakfast (eggs + oats/banana) · Lunch ($lunch) · Dinner (fish/chicken + rice & veggies)"
            }.joinToString("\n")
            return CoachReply(
                text = "Here is a balanced 7-day meal plan including $displayLabel:\n\n$planLines\n\nAdjust rice/carb portions to match your calorie target and aim for 1.6–2.0 g protein/kg.",
                tag = "MEAL PLAN"
            )
        }

        return CoachReply(
            text = "Estimated macros for $displayLabel: ~${food.kcal} kcal · ${food.protein}g protein · ${food.carbs}g carbs · ${food.fat}g fat.",
            tag = "FOOD MACROS"
        )
    }
}

@Composable
fun CoachDashboardWidget(s: PrototypeState, n: Navigator) {
    val ggufBridge = LocalGgufBridgeProvider.current
    val rec = remember(
        s.age, s.height, s.weight, s.units, s.experience, s.goals.toList(),
        s.preferredMinutes, s.trainingMode, s.homeGear, s.gymGear.toList(),
        s.sessions.size, s.coachModelId, s.coachUseLocalGguf, ggufBridge.isAvailable
    ) { PersonalCoachEngine.recommend(s, ggufBridge) }

    Panel(dark = true, accent = true) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            DotLabel("COACH // TODAY", color = signalInk(), size = 13.sp)
            StatusPill(rec.engineLabel, active = s.coachUseLocalGguf)
        }
        Text(rec.headline, fontFamily = LocalTamoType.current.heading, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(rec.rationale, fontSize = 13.sp, lineHeight = 19.sp, color = LocalContentColor.current.copy(alpha = 0.76f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Primary(rec.actionLabel, Modifier.weight(1f), signal = true) {
                n.go(rec.targetRoute, rec.targetArg)
            }
            Box(
                Modifier.heightIn(min = 48.dp).clip(CircleShape)
                    .border(1.dp, LocalContentColor.current.copy(alpha = 0.28f), CircleShape)
                    .clickable { n.go(Route.Coach) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("COACH", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, letterSpacing = 1.2.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachPage(s: PrototypeState, n: Navigator) {
    val snap = s.coachSnapshot()
    val modelManager = LocalCoachModelManager.current
    val ggufBridge = LocalGgufBridgeProvider.current
    val selectedModel = HuggingFaceGgufCatalog.find { it.id == s.coachModelId } ?: HuggingFaceGgufCatalog.first()
    val downloadedModelPath by produceState<String?>(null, selectedModel.id, modelManager.downloadingId, modelManager.statusMessage) {
        value = withContext(Dispatchers.Default) { modelManager.modelPathIfDownloaded(selectedModel) }
    }
    val aiActive = s.coachUseLocalGguf && ggufBridge.isAvailable && downloadedModelPath != null
    val rec = remember(
        s.name, s.age, s.height, s.weight, s.units, s.experience, s.goals.toList(),
        s.preferredMinutes, s.trainingMode, s.homeGear, s.gymGear.toList(),
        s.sessions.size, s.coachModelId, s.coachUseLocalGguf, downloadedModelPath, ggufBridge.isAvailable
    ) { PersonalCoachEngine.recommend(s, ggufBridge) }
    var input by remember { mutableStateOf("") }
    var showSetupSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var renamingThreadId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deletingThreadId by remember { mutableStateOf<String?>(null) }
    var isGenerating by remember { mutableStateOf(false) }
    var streamingText by remember { mutableStateOf("") }
    var lastTimingNote by remember { mutableStateOf("") }
    var conversationEpoch by remember { mutableIntStateOf(0) }
    var messageSeq by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose { ggufBridge.cancel() }
    }

    fun openingMessage(): CoachChatMessage {
        val companionLabel = s.characterName.ifBlank { "Tamo" }
        val userLabel = snap.name.ifBlank { "friend" }
        return CoachChatMessage(
            id = "welcome-${s.sessions.size}-${s.coachThreads.size}",
            fromUser = false,
            tag = if (aiActive) "TAMO AI" else rec.engineLabel,
            text = "Hey $userLabel! I'm $companionLabel, your Tamaraw coach and companion (you're Level ${s.level}).\n\nToday's pick is ${rec.headline} (${snap.experience}, ${snap.preferredMinutes} min, ${snap.trainingMode.label}). You can ask me for a workout, check your calories/macros, or just chat about your day.",
            actionLabel = rec.actionLabel,
            actionRoute = rec.targetRoute,
            actionArg = rec.targetArg
        )
    }

    fun seedOpeningBrief() {
        ggufBridge.cancel()
        conversationEpoch++
        isGenerating = false
        streamingText = ""
        lastTimingNote = ""
        s.startNewCoachChat(openingMessage())
    }

    LaunchedEffect(Unit) {
        if (s.coachMessages.isEmpty()) {
            seedOpeningBrief()
        } else if (s.coachThreads.isEmpty()) {
            s.syncActiveCoachThread()
        }
    }
    LaunchedEffect(selectedModel.id, downloadedModelPath) {
        if (downloadedModelPath == null && modelManager.hasBundledModel(selectedModel)) {
            modelManager.prepareBundledModel(selectedModel) { path ->
                if (path != null) s.coachUseLocalGguf = true
            }
        } else if (downloadedModelPath != null && modelManager.hasBundledModel(selectedModel) && !s.coachUseLocalGguf) {
            s.coachUseLocalGguf = true
        }
    }
    LaunchedEffect(s.coachMessages.size) {
        val totalItems = s.coachMessages.size + if (isGenerating) 1 else 0
        if (totalItems > 0) listState.animateScrollToItem(totalItems - 1)
    }
    LaunchedEffect(isGenerating) {
        if (isGenerating) {
            snapshotFlow { streamingText }.collect { text ->
                if (text.isNotEmpty()) {
                    val totalItems = s.coachMessages.size + 1
                    if (totalItems > 0) listState.scrollToItem(totalItems - 1)
                }
            }
        }
    }

    var lastSubmittedAtMs by remember { mutableLongStateOf(0L) }
    var lastSubmittedQuery by remember { mutableStateOf("") }

    fun stopGeneration() {
        if (!isGenerating) return
        ggufBridge.cancel()
        conversationEpoch++
        val partial = PersonalCoachEngine.sanitizeGeneratedOutput("", streamingText)
        isGenerating = false
        streamingText = ""
        if (partial.isNotBlank()) {
            s.coachMessages.add(
                CoachChatMessage(
                    id = "c-${epochMillis()}-${messageSeq++}-stopped-${partial.hashCode()}",
                    fromUser = false,
                    tag = "TAMO AI · STOPPED",
                    text = partial
                )
            )
            s.syncActiveCoachThread()
        }
    }

    fun sendQuestion(raw: String) {
        val q = raw.trim()
        if (q.isBlank() || isGenerating) return
        val nowSubmitMs = monotonicMillis()
        if (q == lastSubmittedQuery && (nowSubmitMs - lastSubmittedAtMs) in 0L..600L) return
        lastSubmittedQuery = q
        lastSubmittedAtMs = nowSubmitMs

        val recentHistory = s.coachMessages
            .filter { !it.id.startsWith("welcome-") && !it.tag.endsWith("STOPPED") }
            .takeLast(6)
            .map { msg -> CoachChatTurn(role = if (msg.fromUser) "user" else "assistant", content = msg.text) }
        s.coachMessages.add(
            CoachChatMessage(
                id = "u-${epochMillis()}-${messageSeq++}-${q.hashCode()}",
                fromUser = true,
                text = q
            )
        )
        input = ""
        val reply = PersonalCoachEngine.converse(s, q)
        val isGenericFallback = reply.tag == rec.engineLabel
        val deterministicPrefixes = listOf(
            "SAFETY", "SUGGESTION", "WORKOUT STATUS", "RECOVERY", "PROGRESSION",
            "APP GUIDE", "APP CONTROL", "STATS", "HISTORY", "FOOD", "MEMORY",
            "HIKING", "JOURNAL"
        )
        val deterministicTags = setOf(
            "PROFILE UPDATED", "ROUTINE CREATED", "ROUTINE UPDATED", "ROUTINE GUIDE",
            "WEEKLY PLAN", "TRAINING ANALYSIS", "YOUTH GUIDANCE", "COACH SCOPE", "CLARIFY",
            "NUTRITION ESTIMATE", "NUTRITION · PROTEIN", "NUTRITION · TIMING", "NUTRITION · SWAP",
            "MEAL PLAN", "HYDRATION", "FORM GUIDE", "FORM MODIFICATION", "EASIER OPTION",
            "MUSCLES", "SETS & REPS", "REST TIMING", "BREATHING CUE", "BACK EXERCISES",
            "GLOSSARY", "TAMO · CREATOR", "LOAD GUIDANCE", "PROFILE", "ALTERNATIVES",
            "WARM-UP", "COOLDOWN", "FAT LOSS FACTS", "WEIGHT GOAL", "HOME HYPERTROPHY",
            "CONSISTENCY", "SORENESS & RECOVERY",
            "MUSCLE BALANCE", "STRENGTH TREND", "RANK & CONSISTENCY"
        )
        val requiresDeterministicAction = !isGenericFallback && (
            deterministicPrefixes.any { reply.tag.startsWith(it) } ||
                reply.tag.startsWith("EXERCISE #") ||
                reply.tag in deterministicTags
            )
        val modelPath = downloadedModelPath
        if (s.coachUseLocalGguf && ggufBridge.isAvailable && modelPath != null && !requiresDeterministicAction) {
            isGenerating = true
            streamingText = ""
            val epochAtSend = conversationEpoch
            val liveSnap = inspectLiveWorkout(s)
            val soreSnap = s.activeSoreMuscles()
            val fatiguedSnap = s.isFatiguedRecently()
            val volCounts = s.primarySetCounts("Week").entries.joinToString(", ") { "${it.key}:${it.value}" }
            scope.launch {
                val startMark = kotlin.time.TimeSource.Monotonic.markNow()
                var firstTokenMs: Long? = null
                var runtimeError = false
                val aiText = try {
                    withContext(Dispatchers.Default) {
                        val companionLabel = s.characterName.ifBlank { "Tamo" }
                        val userLabel = snap.name.ifBlank { "friend" }
                        val contextPrompt = CoachPromptBuilder.buildUserPrompt(
                            snapshot = s.coachSnapshot(),
                            question = q,
                            memoryFacts = s.coachMemoryFacts.toList(),
                            liveWorkout = liveSnap,
                            soreMuscles = soreSnap,
                            recentVolumeSummary = volCounts,
                            fatigued = fatiguedSnap
                        )
                        val streamed = StringBuilder()
                        val rawOut = ggufBridge.generateStream(
                            modelPath = modelPath,
                            systemPrompt = CoachPromptBuilder.buildSystemPrompt(companionLabel, s.level, userLabel),
                            history = recentHistory,
                            userPrompt = contextPrompt
                        ) { delta ->
                            streamed.append(delta)
                            if (firstTokenMs == null) {
                                firstTokenMs = startMark.elapsedNow().inWholeMilliseconds
                            }
                            val live = streamed.toString()
                            scope.launch(Dispatchers.Main) {
                                if (epochAtSend == conversationEpoch) streamingText = live
                            }
                        }
                        PersonalCoachEngine.sanitizeGeneratedOutput(q, rawOut ?: streamed.toString())
                            .takeIf { it.isNotBlank() }
                    }
                } catch (_: Throwable) {
                    runtimeError = true
                    null
                } finally {
                    if (epochAtSend == conversationEpoch) {
                        isGenerating = false
                        streamingText = ""
                    }
                }
                if (epochAtSend != conversationEpoch) return@launch
                val totalMs = startMark.elapsedNow().inWholeMilliseconds
                if (aiText != null) {
                    val ttft = firstTokenMs ?: totalMs
                    lastTimingNote = "${ttft}ms first · ${totalMs}ms total"
                } else {
                    lastTimingNote = if (runtimeError) "Model failed · used offline coach" else "Used offline coach"
                }
                s.coachMessages.add(
                    CoachChatMessage(
                        id = "c-${epochMillis()}-${messageSeq++}-${(aiText ?: reply.text).hashCode()}",
                        fromUser = false,
                        tag = if (aiText != null) "TAMO AI" else reply.tag,
                        text = aiText ?: reply.text,
                        actionLabel = if (aiText == null) reply.actionLabel else "",
                        actionRoute = if (aiText == null) reply.actionRoute else null,
                        actionArg = if (aiText == null) reply.actionArg else ""
                    )
                )
                s.syncActiveCoachThread()
            }
        } else {
            lastTimingNote = ""
            s.coachMessages.add(
                CoachChatMessage(
                    id = "c-${epochMillis()}-${messageSeq++}-${reply.text.hashCode()}",
                    fromUser = false,
                    tag = reply.tag,
                    text = reply.text,
                    actionLabel = reply.actionLabel,
                    actionRoute = reply.actionRoute,
                    actionArg = reply.actionArg
                )
            )
            s.syncActiveCoachThread()
        }
    }

    val liveStatus = inspectLiveWorkout(s)

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF141416))
                    .border(1.dp, Signal.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides Color.White) {
                    Tamaraw(Modifier.size(18.dp))
                }
            }
            val headerEngine = if (aiActive) "TAMO AI" else "OFFLINE COACH"
            Column(Modifier.weight(1f)) {
                Text(
                    "$headerEngine · ${snap.experience}",
                    fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                if (lastTimingNote.isNotBlank()) {
                    Text(
                        lastTimingNote,
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { seedOpeningBrief() }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("New", fontSize = 12.sp) }
                TextButton(onClick = { showHistorySheet = true }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Chats", fontSize = 12.sp) }
                TextButton(onClick = { showSetupSheet = true }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Setup", fontSize = 12.sp) }
            }
        }
        if (liveStatus.phase != LiveWorkoutPhase.NOT_TRAINING && liveStatus.phase != LiveWorkoutPhase.PREPARING) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .background(Signal.copy(alpha = 0.12f))
                    .clickable { n.go(if (liveStatus.phase == LiveWorkoutPhase.COMPLETING) Route.WorkoutDone else Route.Workout) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "LIVE · ${liveStatus.workoutName} · ${liveStatus.totalDoneSets}/${liveStatus.totalPlannedSets} sets (${liveStatus.phase.label})",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 11.sp,
                    color = signalInk(),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    "OPEN ->",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 10.sp,
                    color = signalInk()
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        // Scrollable conversation thread
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(s.coachMessages, key = { idx, msg -> "${idx}_${msg.id}" }) { _, msg ->
                CoachBubble(msg = msg, onAction = { route, arg -> n.go(route, arg) })
            }
            if (isGenerating) {
                item(key = "thinking") {
                    val liveText = streamingText.ifBlank { "Thinking on-device…" }
                    CoachBubble(
                        msg = CoachChatMessage(
                            id = "thinking",
                            fromUser = false,
                            tag = if (streamingText.isBlank()) "TAMO AI · THINKING" else "TAMO AI · STREAMING",
                            text = liveText
                        ),
                        loading = streamingText.isBlank(),
                        onAction = { _, _ -> }
                    )
                }
            }
        }

        // Context-aware quick-reply suggestion pills
        val suggestions = if (liveStatus.phase != LiveWorkoutPhase.NOT_TRAINING && liveStatus.phase != LiveWorkoutPhase.PREPARING) {
            listOf(
                "What's next?",
                "How many sets do I have left?",
                "Make this exercise easier",
                "I cannot complete this set",
                "I finished my workout"
            )
        } else {
            listOf(
                "What should I do today?",
                "Which muscle group needs attention?",
                "Create a 25 min leg workout",
                "How much weight should I add?",
                "Plan my week",
                "What's my PR?"
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { prompt ->
                Box(
                    Modifier.heightIn(min = 48.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable(enabled = !isGenerating) { sendQuestion(prompt) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        prompt,
                        fontSize = 12.sp,
                        color = if (isGenerating) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Pinned Nothing OS chat composer
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask TAMO Coach...", fontSize = 14.sp) },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = { sendQuestion(input) }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                    focusedContainerColor = MaterialTheme.colorScheme.background
                )
            )
            if (isGenerating) {
                Box(
                    Modifier.height(48.dp).clip(CircleShape)
                        .background(Signal)
                        .semantics {
                            contentDescription = "Stop generating response"
                            role = Role.Button
                        }
                        .clickable { stopGeneration() }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "STOP",
                        fontFamily = LocalTamoType.current.mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = Color.White
                    )
                }
            } else {
                val canSend = input.isNotBlank()
                Box(
                    Modifier.size(48.dp).clip(CircleShape)
                        .background(if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .semantics {
                            contentDescription = "Send message"
                            role = Role.Button
                        }
                        .clickable(enabled = canSend) { sendQuestion(input) },
                    contentAlignment = Alignment.Center
                ) {
                    Glyph("chevron", Modifier.size(18.dp), if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showSetupSheet) {
        ModalBottomSheet(onDismissRequest = { showSetupSheet = false }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    DotLabel("TAMO AI & COACH", size = 14.sp)
                    TextButton(onClick = { showSetupSheet = false; n.go(Route.Profile) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (snap.missingFields.isEmpty()) "Edit profile" else "Complete profile")
                    }
                }
                Kicker("TAMO AI ENGINE", red = true)
                Panel {
                    Text("Tamo AI", fontFamily = LocalTamoType.current.heading, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Built-in offline AI engine (${selectedModel.sizeLabel}) · Runs privately on this device.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (modelManager.downloadingId == selectedModel.id) {
                        LinearProgressIndicator(progress = { modelManager.downloadProgress }, modifier = Modifier.fillMaxWidth())
                        Text("Preparing ${(modelManager.downloadProgress * 100).roundToInt()}%", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, color = signalInk())
                        Secondary("Cancel") { modelManager.cancelDownload() }
                    } else if (downloadedModelPath != null) {
                        Text("Ready on this device · Works offline", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, color = signalInk())
                        ToggleRow("Use Tamo AI answers", s.coachUseLocalGguf, "Powered privately on this device by Tamo AI") {
                            s.coachUseLocalGguf = it
                        }
                    } else if (modelManager.hasBundledModel(selectedModel)) {
                        Primary("Enable Tamo AI", signal = true) {
                            modelManager.prepareBundledModel(selectedModel) { path ->
                                if (path != null) s.coachUseLocalGguf = true
                            }
                        }
                    } else {
                        Primary("Download Tamo AI (${selectedModel.sizeLabel})", enabled = modelManager.supported && modelManager.downloadingId == null, signal = true) {
                            modelManager.download(selectedModel) { path ->
                                if (path != null) s.coachUseLocalGguf = true
                            }
                        }
                    }
                    if (modelManager.statusMessage.isNotBlank()) {
                        Text(modelManager.statusMessage, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Kicker("COACH CONTEXT", red = true)
                Panel {
                    Text(if (aiActive) "Tamo AI (On-Device)" else "Offline Coach", fontFamily = LocalTamoType.current.heading, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Uses your profile (${snap.experience}, ${snap.preferredMinutes} min, ${snap.trainingMode.label}), equipment (${snap.equipmentSummary}), and ${snap.weeklyWorkouts + snap.weeklyActivities} sessions this week.",
                        fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (snap.missingFields.isNotEmpty()) {
                        Text("Profile missing: ${snap.missingFields.joinToString(", ")}.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Primary("Refresh daily brief", signal = true) {
                    seedOpeningBrief()
                    showSetupSheet = false
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false; renamingThreadId = null }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DotLabel("CHATS (${s.coachThreads.size})", Modifier.align(Alignment.CenterVertically), size = 14.sp)
                    TextButton(onClick = {
                        seedOpeningBrief()
                        renamingThreadId = null
                        showHistorySheet = false
                    }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("+ New chat")
                    }
                }
                if (s.coachThreads.isEmpty()) {
                    Text("No saved chats yet. Start talking to your companion to save history.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    s.coachThreads.forEach { thread ->
                        val isActive = thread.id == s.activeCoachThreadId
                        Panel(accent = isActive) {
                            if (renamingThreadId == thread.id) {
                                OutlinedTextField(
                                    value = renameDraft,
                                    onValueChange = { renameDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    label = { Text("Chat name") }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        s.renameCoachThread(thread.id, renameDraft)
                                        renamingThreadId = null
                                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Save") }
                                    TextButton(onClick = { renamingThreadId = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
                                }
                            } else {
                                Column(
                                    Modifier.fillMaxWidth().clickable(onClickLabel = "Open chat") {
                                        ggufBridge.cancel()
                                        conversationEpoch++
                                        isGenerating = false
                                        streamingText = ""
                                        s.switchCoachThread(thread.id)
                                        showHistorySheet = false
                                    },
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        thread.title,
                                        fontFamily = LocalTamoType.current.heading,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isActive) signalInk() else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "${thread.messages.count { it.fromUser }} user msgs" + if (isActive) " · ACTIVE" else "",
                                        fontFamily = LocalTamoType.current.mono,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = {
                                        renamingThreadId = thread.id
                                        renameDraft = thread.title
                                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Rename", fontSize = 12.sp) }
                                    TextButton(onClick = {
                                        deletingThreadId = thread.id
                                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete", fontSize = 12.sp, color = signalInk()) }
                                }
                            }
                        }
                    }
                }
                if (s.coachMemoryEntries.isNotEmpty() || s.coachMemoryFacts.isNotEmpty()) {
                    var forgettingFact by remember { mutableStateOf<String?>(null) }
                    forgettingFact?.let { targetFact ->
                        AlertDialog(
                            onDismissRequest = { forgettingFact = null },
                            title = { Text("Forget this memory?") },
                            text = { Text("TAMO will stop using \"$targetFact\" in future replies.") },
                            confirmButton = {
                                TextButton(onClick = { s.forgetCoachFact(targetFact); forgettingFact = null }) { Text("Forget", color = signalInk()) }
                            },
                            dismissButton = {
                                TextButton(onClick = { forgettingFact = null }) { Text("Cancel") }
                            }
                        )
                    }
                    Kicker("WHAT TAMO REMEMBERS (${s.coachMemoryEntries.size.coerceAtLeast(s.coachMemoryFacts.size)})", red = true)
                    if (s.coachMemoryEntries.isNotEmpty()) {
                        s.coachMemoryEntries.forEach { entry ->
                            Panel {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            entry.category.label.uppercase(),
                                            fontFamily = LocalTamoType.current.mono,
                                            fontSize = 9.sp,
                                            color = signalInk()
                                        )
                                        Text(entry.text, fontSize = 13.sp)
                                    }
                                    TextButton(onClick = { forgettingFact = entry.text }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Forget", fontSize = 12.sp, color = signalInk())
                                    }
                                }
                            }
                        }
                    } else {
                        s.coachMemoryFacts.forEach { fact ->
                            Panel {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(fact, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { forgettingFact = fact }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Forget", fontSize = 12.sp, color = signalInk())
                                    }
                                }
                            }
                        }
                    }
                }
                val activeSore = s.activeSoreMuscles()
                if (activeSore.isNotEmpty() || s.isFatiguedRecently()) {
                    Kicker("TEMPORARY RECOVERY STATE")
                    Panel {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                buildList {
                                    if (activeSore.isNotEmpty()) add("Sore: ${activeSore.joinToString(", ")}")
                                    if (s.isFatiguedRecently()) add("Low energy today")
                                }.joinToString(" · "),
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { s.clearTemporarySoreness() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Clear", fontSize = 12.sp, color = signalInk())
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    deletingThreadId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { deletingThreadId = null },
            title = { Text("Delete this chat?") },
            text = { Text("Its conversation history will be removed from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    if (targetId == s.activeCoachThreadId) {
                        ggufBridge.cancel()
                        conversationEpoch++
                        isGenerating = false
                        streamingText = ""
                    }
                    s.deleteCoachThread(targetId, openingMessage())
                    deletingThreadId = null
                }) { Text("Delete", color = signalInk()) }
            },
            dismissButton = { TextButton(onClick = { deletingThreadId = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CoachBubble(msg: CoachChatMessage, loading: Boolean = false, onAction: (Route, String) -> Unit) {
    val isUser = msg.fromUser
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            Box(
                Modifier.padding(top = 2.dp, end = 8.dp).size(30.dp).clip(CircleShape)
                    .background(Color(0xFF141416)).border(1.dp, Color(0xFF2E2E36), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides Color.White) {
                    Tamaraw(Modifier.size(17.dp))
                }
            }
        }
        val bubbleShape = if (isUser) {
            RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
        } else {
            RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp)
        }
        val bg = if (isUser) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainer
        val border = if (isUser) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
        val textColor = if (isUser) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface

        Column(
            Modifier.weight(1f, fill = false).widthIn(max = 320.dp)
                .padding(start = if (isUser) 32.dp else 0.dp, end = if (isUser) 0.dp else 20.dp)
                .clip(bubbleShape).background(bg).border(1.dp, border, bubbleShape).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isUser && msg.tag.isNotBlank()) {
                val displayTag = if (msg.tag.startsWith("TAMO")) msg.tag else "TAMO · ${msg.tag}"
                val accent = signalInk()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                    Text(displayTag, fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, letterSpacing = 1.sp, color = accent)
                }
            }
            if (loading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TamoPulseLoader()
                    Text(msg.text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Text(msg.text, fontSize = 14.sp, lineHeight = 20.sp, color = textColor)
            }
            if (msg.actionLabel.isNotBlank() && msg.actionRoute != null) {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(Signal)
                        .clickable { onAction(msg.actionRoute, msg.actionArg) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(msg.actionLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}
