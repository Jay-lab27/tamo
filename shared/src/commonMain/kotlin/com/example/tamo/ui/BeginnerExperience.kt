package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.example.tamo.character.*
import kotlin.math.abs

internal fun Routine.isHomeOnlyTemplate(): Boolean =
    name.startsWith("Home ", ignoreCase = true) ||
        name == "Bodyweight Workout" ||
        name == "Upper — Home Bodyweight" ||
        name == "PPL — Dumbbell Push" ||
        name == "PPL — Dumbbell Pull" ||
        name == "PPL — Dumbbell Legs" ||
        focus.contains("home ", ignoreCase = true) ||
        focus.contains("no equipment", ignoreCase = true)

internal fun Routine.usesDedicatedGymGear(allExercises: List<Exercise>): Boolean =
    exercises.any { exName ->
        allExercises.firstOrNull { it.name == exName }?.equipment in setOf(
            "Barbell", "Cable", "Machine", "Smith machine", "EZ-bar", "Kettlebell", "Dip bars"
        )
    }

private fun PrototypeState.effectiveTargetLevels(): Set<String> = when (experience) {
    "Advanced" -> setOf("Advanced", "Intermediate")
    "Intermediate" -> setOf("Intermediate", "Beginner")
    else -> setOf("Beginner")
}

private fun PrototypeState.routineScore(r: Routine, preferredName: String): Int {
    var score = 0
    val hay = "${r.name} ${r.focus}".lowercase()
    if (trainingMode == TrainingMode.Gym) {
        if (r.isHomeOnlyTemplate()) score += 100
        val nonBodyweightCount = r.exercises.count { exName ->
            exercises.firstOrNull { it.name == exName }?.equipment != "Bodyweight"
        }
        if (nonBodyweightCount >= 3) score -= 7
        else if (r.usesDedicatedGymGear(exercises)) score -= 5
        else if ("Mobility" !in r.focus && "Cardio" !in r.focus) score += 45
    }
    if (r.exercises.size >= 5) score -= 2
    else if (r.exercises.size <= 3 && r.minutes >= 20) score += 4
    if (r.effectiveDifficulty().equals(experience, ignoreCase = true)) score -= 3
    workoutTypes.forEach { t ->
        val keys = when (t) {
            "Strength" -> listOf("strength", "push", "pull", "leg", "full body", "upper", "lower", "barbell")
            "Hypertrophy" -> listOf("hypertrophy", "chest", "back", "arm", "shoulder", "quad", "posterior", "push", "pull", "ppl")
            "Calisthenics" -> listOf("calisthenics", "bodyweight", "foundations")
            "Cardio & Running" -> listOf("cardio", "conditioning", "jump rope", "hiit", "endurance", "sprint")
            "Mobility & Yoga" -> listOf("mobility", "stretch", "yoga", "recovery", "posture", "cooldown")
            else -> emptyList()
        }
        if (keys.any { it in hay }) score -= 4
    }
    if ("Build muscle" in goals && ("upper" in hay || "push" in hay || "pull" in hay || "hypertrophy" in hay || "chest" in hay || "back" in hay)) score -= 2
    if ("Build strength" in goals && ("strength" in hay || "full body" in hay || "leg" in hay || "barbell" in hay)) score -= 2
    if ("Improve endurance" in goals && ("conditioning" in hay || "cardio" in hay || "circuit" in hay)) score -= 2
    if ("Manage weight" in goals && ("full body" in hay || "conditioning" in hay || "express" in hay)) score -= 2
    if (r.name == preferredName) score -= 2
    return score
}

private fun idealExerciseCountFor(minutes: Int): Int = when {
    minutes <= 15 -> 3
    minutes <= 25 -> 4
    minutes <= 40 -> 5
    minutes <= 75 -> 6
    minutes <= 120 -> 8
    else -> 10
}

/** Choose an existing template tailored to equipment, experience level, workout types, and goals. */
fun PrototypeState.startingRoutine():Routine? {
    val gear=if(trainingMode==TrainingMode.Gym)availableGymEquipment(gymGear.toSet())else homeEquipment(homeGear)
    val mobilityOnly = workoutTypes.isNotEmpty() && workoutTypes.all { it == "Mobility & Yoga" }
    val cardioOnly = workoutTypes.isNotEmpty() && workoutTypes.all { it == "Cardio & Running" }
    val compatible=(DemoRoutines+routines).distinctBy{it.name}.filter{r->
        r.minutes >= 10 &&
            (mobilityOnly || (!r.focus.startsWith("Warm-up", ignoreCase = true) && !r.focus.startsWith("Cooldown", ignoreCase = true))) &&
            r.matches(trainingMode,homeGear,gymGear.toSet(),exercises) &&
            r.exercises.all{name->exercises.find{it.name==name}?.requiredGymEquipment()?.all{it in gear}==true}
    }
    val targetLevels=effectiveTargetLevels()
    val available=compatible.filter{it.effectiveDifficulty() in targetLevels}.ifEmpty{compatible}
    val gymPreferred=if(trainingMode==TrainingMode.Gym && !mobilityOnly && !cardioOnly) {
        available.filter {
            !it.isHomeOnlyTemplate() &&
                (gear.isEmpty() || it.exercises.count { exName -> exercises.find { it.name == exName }?.equipment != "Bodyweight" } >= 2)
        }.ifEmpty {
            available.filter { !it.isHomeOnlyTemplate() }.ifEmpty { available }
        }
    } else available
    val timeCap = if (trainingMode == TrainingMode.Gym && !mobilityOnly && !cardioOnly && preferredMinutes < 40) {
        preferredMinutes + 20
    } else {
        preferredMinutes
    }
    val within=gymPreferred.filter{it.minutes<=timeCap}.ifEmpty{gymPreferred}
    val preferred=when {
        mobilityOnly -> "Morning Mobility & Yoga Flow"
        "Cardio & Running" in workoutTypes && workoutTypes.size == 1 && "Jump rope" in gear -> "Jump Rope Conditioning"
        trainingMode == TrainingMode.Home -> when(homeGear){"Dumbbells","Bench + dumbbells"->"Home Dumbbells";"Resistance bands"->"Home Resistance Bands";"Jump rope"->"Jump Rope Conditioning";else->"Home Foundations"}
        trainingMode == TrainingMode.Calisthenics -> "Calisthenics Foundations"
        else -> when {
            preferredMinutes >= 55 -> "PPL — Push (Gym 60m)"
            preferredMinutes >= 40 -> "Gym Machines"
            preferredMinutes >= 28 -> "Full Body — 30-Min Express Gym"
            else -> "Bakal Basics A"
        }
    }
    val idealCount = idealExerciseCountFor(preferredMinutes)
    return within.minWithOrNull(compareBy<Routine>(
        { routineScore(it, preferred) },
        { abs(it.minutes - preferredMinutes) },
        { abs(it.exercises.size - idealCount) },
        { it.name }
    ))
}

internal fun PrototypeState.scheduledWorkoutWeekdays(): List<Int> {
    val target = weeklyTargets.workouts.coerceIn(1, 6)
    val open = (1..7).filter { it !in restDays }
    val fixed = when (target) {
        1 -> listOf(1).takeIf { it.all(open::contains) }
        2 -> listOf(1, 4).takeIf { it.all(open::contains) }
        3 -> listOf(1, 3, 5).takeIf { it.all(open::contains) }
            ?: listOf(2, 4, 6).takeIf { it.all(open::contains) }
        4 -> listOf(1, 2, 4, 5).takeIf { it.all(open::contains) }
        5 -> listOf(1, 2, 3, 4, 5).takeIf { it.all(open::contains) }
        6 -> listOf(1, 2, 3, 4, 5, 6).takeIf { it.all(open::contains) }
        else -> null
    }
    if (fixed != null) return fixed
    val picked = mutableListOf<Int>()
    if (open.size >= target) {
        for (i in 0 until target) {
            val idx = ((i * open.size.toDouble()) / target.toDouble()).toInt().coerceIn(0, open.lastIndex)
            var candidate = open[idx]
            if (candidate in picked) {
                candidate = open.first { it !in picked }
            }
            picked += candidate
        }
        return picked.sorted()
    }
    if (open.isEmpty()) return listOf(1)
    return open
}

private fun exerciseMovementTier(ex: Exercise): Int {
    if (ex.muscle == "Core") return 3
    val n = ex.name.lowercase()
    val isPrimaryCompound = listOf("squat", "deadlift", "leg press", "bench press", "overhead press", "shoulder press", "pulldown", "row", "pull-up", "chin-up", "dip", "hip thrust", "lunge", "push-up", "thruster").any { it in n }
    if (isPrimaryCompound) return 0
    val isIsolation = listOf("curl", "pushdown", "extension", "raise", "fly", "kickback", "shrug", "abduction", "adduction", "calf").any { it in n }
    return if (isIsolation) 2 else 1
}

private enum class SplitDirection { Push, Pull, Mixed }

private fun exerciseSplitDirection(ex: Exercise): SplitDirection {
    val n = ex.name.lowercase()
    val primary = muscleTargetsFor(ex.name)?.primary.orEmpty()
    return when (ex.muscle) {
        "Chest" -> SplitDirection.Push
        "Back" -> SplitDirection.Pull
        "Shoulders" -> {
            if ("reverse" in n || "face pull" in n || "pull-apart" in n ||
                (Muscle.RearDelts in primary && Muscle.FrontDelts !in primary && Muscle.SideDelts !in primary)
            ) SplitDirection.Pull else SplitDirection.Push
        }
        "Arms" -> {
            when {
                "curl" in n || Muscle.Biceps in primary -> SplitDirection.Pull
                "tricep" in n || "pushdown" in n || "dip" in n || "kickback" in n ||
                    "french" in n || "skull" in n || "close-grip" in n || Muscle.Triceps in primary -> SplitDirection.Push
                else -> SplitDirection.Mixed
            }
        }
        else -> SplitDirection.Mixed
    }
}

private fun PrototypeState.buildCustomSetupRoutine(
    title: String,
    focus: String,
    targetMuscles: List<String>,
    gear: Set<String>,
    purposeFilter: ExercisePurpose? = ExercisePurpose.Strength
): Routine {
    val targetLevels = effectiveTargetLevels()
    val splitIntent = when {
        "Push" in title -> SplitDirection.Push
        "Pull" in title -> SplitDirection.Pull
        else -> SplitDirection.Mixed
    }
    val pool = exercises.filter { ex ->
        (purposeFilter == null || ex.purpose() == purposeFilter) &&
            ex.matches(trainingMode, homeGear, gear) &&
            ex.requiredGymEquipment().all { it in gear } &&
            when (splitIntent) {
                SplitDirection.Push -> exerciseSplitDirection(ex) != SplitDirection.Pull
                SplitDirection.Pull -> exerciseSplitDirection(ex) != SplitDirection.Push
                SplitDirection.Mixed -> true
            }
    }
    val preferredPool = if (trainingMode == TrainingMode.Gym && purposeFilter == ExercisePurpose.Strength) {
        pool.filter { it.equipment != "Bodyweight" || it.muscle == "Core" }.ifEmpty { pool }
    } else pool
    val targetCount = idealExerciseCountFor(preferredMinutes)
    val equipmentRank: (Exercise) -> Int = { ex ->
        when (ex.equipment) {
            "Barbell", "Machine", "Cable" -> 0
            "Dumbbells", "EZ-bar", "Smith machine" -> 1
            else -> 2
        }
    }
    val chosen = mutableListOf<Exercise>()
    for (muscle in targetMuscles) {
        if (chosen.size >= targetCount) break
        val candidates = preferredPool
            .filter { it.muscle == muscle && it !in chosen }
            .sortedWith(compareBy({ exerciseMovementTier(it) }, { if (it.difficulty in targetLevels) 0 else 1 }, equipmentRank, { it.name }))
        if (muscle == "Legs") {
            val quad = candidates.firstOrNull { val n = it.name.lowercase(); "squat" in n || "press" in n || "lunge" in n }
            val hinge = candidates.firstOrNull {
                val n = it.name.lowercase()
                it != quad && ("deadlift" in n || "curl" in n || "bridge" in n || "thrust" in n)
            }
            quad?.let { chosen += it }
            if (chosen.size < targetCount) hinge?.let { chosen += it }
        } else {
            candidates.firstOrNull()?.let { chosen += it }
        }
    }
    if (chosen.size < targetCount) {
        preferredPool
            .filter { it !in chosen && it.muscle in targetMuscles }
            .sortedWith(compareBy({ exerciseMovementTier(it) }, { if (it.difficulty in targetLevels) 0 else 1 }, equipmentRank, { it.name }))
            .take(targetCount - chosen.size)
            .forEach { chosen += it }
    }
    if (chosen.size < targetCount) {
        preferredPool
            .filter { it !in chosen }
            .sortedWith(compareBy({ exerciseMovementTier(it) }, { if (it.difficulty in targetLevels) 0 else 1 }, { it.name }))
            .take(targetCount - chosen.size)
            .forEach { chosen += it }
    }
    val ordered = chosen.sortedWith(compareBy({ exerciseMovementTier(it) }, { if (it.muscle == "Core") 1 else 0 }))
    val sets = when {
        preferredMinutes <= 20 -> 2
        preferredMinutes <= 30 -> 3
        "Build strength" in goals || experience == "Advanced" -> 4
        else -> 3
    }
    val reps = when {
        "Build strength" in goals -> 8
        "Improve endurance" in goals || "Manage weight" in goals -> 12
        else -> 10
    }
    val rest = when {
        preferredMinutes <= 25 -> 60
        "Build strength" in goals -> 105
        "Improve endurance" in goals -> 60
        else -> 90
    }
    return Routine(
        name = title,
        focus = focus,
        minutes = preferredMinutes.coerceIn(10, 120),
        exercises = ordered.map { it.name }.ifEmpty { listOf("Bodyweight squat", "Push-up", "Plank") },
        difficulty = experience,
        setCount = sets,
        repetitions = reps,
        rest = rest,
        template = false
    )
}

internal fun PrototypeState.tailoredStarterSplit(count: Int, registerCustom: Boolean = true): List<Routine> {
    if (count <= 0) return emptyList()
    val gear = if (trainingMode == TrainingMode.Gym) availableGymEquipment(gymGear.toSet()) else homeEquipment(homeGear)
    val targetLevels = effectiveTargetLevels()
    val mobilitySelected = "Mobility & Yoga" in workoutTypes
    val mobilityOnly = workoutTypes.isNotEmpty() && workoutTypes.all { it == "Mobility & Yoga" }
    val cardioSelected = "Cardio & Running" in workoutTypes
    val cardioOnly = workoutTypes.isNotEmpty() && workoutTypes.all { it == "Cardio & Running" }
    val pool = (DemoRoutines + routines).distinctBy { it.name }.filter { r ->
        r.minutes >= 15 &&
            (mobilitySelected || (!r.focus.startsWith("Warm-up", ignoreCase = true) && !r.focus.startsWith("Cooldown", ignoreCase = true))) &&
            r.matches(trainingMode, homeGear, gear, exercises) &&
            r.exercises.all { exName -> exercises.find { it.name == exName }?.requiredGymEquipment()?.all { it in gear } == true } &&
            (trainingMode != TrainingMode.Gym || mobilityOnly || cardioOnly || (!r.isHomeOnlyTemplate() && (gear.isEmpty() || r.exercises.any { exName -> exercises.find { it.name == exName }?.equipment != "Bodyweight" })))
    }
    val levelPool = pool.filter { it.effectiveDifficulty() in targetLevels }.ifEmpty { pool }
    val ranked = levelPool.sortedWith(
        compareBy<Routine>(
            { routineScore(it, "") },
            { abs(it.minutes - preferredMinutes) },
            { it.name }
        )
    )

    if (mobilityOnly) {
        val mobilityPool = (DemoRoutines + routines).distinctBy { it.name }.filter { r ->
            ("mobility" in r.name.lowercase() || "yoga" in r.name.lowercase() || "posture" in r.name.lowercase() || "recovery" in r.name.lowercase()) &&
                r.matches(trainingMode, homeGear, gear, exercises)
        }.ifEmpty { listOf(buildCustomSetupRoutine("Mobility & Recovery · ${preferredMinutes}m", "Mobility & Yoga / joints & posture", listOf("Back", "Legs", "Shoulders", "Chest"), gear, purposeFilter = null)) }
        return List(count) { i -> mobilityPool[i % mobilityPool.size] }
    }
    if (cardioOnly) {
        val cardioPool = (DemoRoutines + routines).distinctBy { it.name }.filter { r ->
            val hay = "${r.name} ${r.focus}".lowercase()
            ("cardio" in hay || "conditioning" in hay || "jump rope" in hay || "sprint" in hay) &&
                r.matches(trainingMode, homeGear, gear, exercises) &&
                (experience != "Beginner" || r.minutes <= 60)
        }.ifEmpty {
            val cardioMoves = listOf("High knees", "Jumping jack", "Mountain climber", "Plank", "Bodyweight squat")
                .filter { m -> exercises.any { it.name == m && it.matches(trainingMode, homeGear, gear) } }
                .ifEmpty { listOf("Bodyweight squat", "Plank") }
            val customCardio = Routine(
                name = "Cardio & Conditioning · ${preferredMinutes}m",
                focus = "Cardio & endurance intervals",
                minutes = preferredMinutes.coerceIn(10, 90),
                exercises = cardioMoves,
                difficulty = experience,
                setCount = if (preferredMinutes <= 20) 2 else 3,
                repetitions = 15,
                rest = 45
            )
            if (registerCustom && routines.none { it.name == customCardio.name }) routines.add(customCardio)
            listOf(customCardio)
        }
        return List(count) { i -> cardioPool[i % cardioPool.size] }
    }

    val result = mutableListOf<Routine>()
    if (trainingMode == TrainingMode.Gym && !cardioOnly) {
        val splitSpecs = when {
            count == 1 -> listOf(
                Triple("Gym Full Body · ${preferredMinutes}m", "Full-body compound foundation", listOf("Legs", "Chest", "Back", "Shoulders", "Core"))
            )
            count == 2 -> listOf(
                Triple("Gym Upper Body · ${preferredMinutes}m", "Chest, back & shoulders", listOf("Chest", "Back", "Shoulders", "Arms")),
                Triple("Gym Lower & Core · ${preferredMinutes}m", "Legs, posterior chain & trunk", listOf("Legs", "Core", "Back"))
            )
            count == 3 -> listOf(
                Triple("Gym Push · ${preferredMinutes}m", "Chest, shoulders & triceps", listOf("Chest", "Shoulders", "Arms", "Core")),
                Triple("Gym Pull · ${preferredMinutes}m", "Back, rear delts & biceps", listOf("Back", "Arms", "Shoulders", "Core")),
                Triple("Gym Legs & Core · ${preferredMinutes}m", "Quads, hamstrings, glutes & core", listOf("Legs", "Core"))
            )
            count == 4 -> listOf(
                Triple("Gym Upper A · ${preferredMinutes}m", "Strength upper focus", listOf("Chest", "Back", "Shoulders", "Arms")),
                Triple("Gym Lower A · ${preferredMinutes}m", "Quad & glute focus", listOf("Legs", "Core")),
                Triple("Gym Upper B · ${preferredMinutes}m", "Back, chest & arms", listOf("Back", "Chest", "Arms", "Shoulders")),
                Triple("Gym Lower B · ${preferredMinutes}m", "Posterior chain & core", listOf("Legs", "Core"))
            )
            count == 5 -> listOf(
                Triple("Gym Upper A · ${preferredMinutes}m", "Upper strength & pull balance", listOf("Chest", "Back", "Shoulders", "Arms")),
                Triple("Gym Lower A · ${preferredMinutes}m", "Squat, hinge & core", listOf("Legs", "Core")),
                Triple("Gym Push · ${preferredMinutes}m", "Chest, shoulders & triceps", listOf("Chest", "Shoulders", "Arms")),
                Triple("Gym Pull · ${preferredMinutes}m", "Back, rear delts & biceps", listOf("Back", "Arms")),
                Triple("Gym Legs & Core · ${preferredMinutes}m", "Lower posterior chain & trunk", listOf("Legs", "Core"))
            )
            else -> listOf(
                Triple("Gym Push A · ${preferredMinutes}m", "Chest, shoulders & triceps", listOf("Chest", "Shoulders", "Arms")),
                Triple("Gym Pull A · ${preferredMinutes}m", "Back, rear delts & biceps", listOf("Back", "Arms")),
                Triple("Gym Legs A · ${preferredMinutes}m", "Quads, glutes & calves", listOf("Legs", "Core")),
                Triple("Gym Push B · ${preferredMinutes}m", "Upper chest & overhead focus", listOf("Chest", "Shoulders", "Arms")),
                Triple("Gym Pull B · ${preferredMinutes}m", "Horizontal rows & biceps", listOf("Back", "Arms")),
                Triple("Gym Legs B · ${preferredMinutes}m", "Hamstrings, glutes & core", listOf("Legs", "Core"))
            )
        }
        val bucketCandidates = splitSpecs.mapIndexed { idx, (customTitle, customFocus, muscles) ->
            val minExercises = idealExerciseCountFor(preferredMinutes).coerceAtMost(5)
            val fromCatalog = ranked.firstOrNull { r ->
                r !in result && r.exercises.size >= minExercises && abs(r.minutes - preferredMinutes) <= 15 && when {
                    count == 1 -> r.name.contains("Full Body", true) || r.name.contains("Machines", true)
                    count == 3 && idx == 0 -> r.name.contains("Push", true) || r.name.contains("Chest", true) || r.name.contains("Upper", true) || r.name.contains("Full Body", true)
                    count == 3 && idx == 1 -> r.name.contains("Pull", true) || r.name.contains("Back", true) || r.name.contains("Gym Accessories", true)
                    count == 3 && idx == 2 -> r.name.contains("Leg", true) || r.name.contains("Lower", true) || r.name.contains("Posterior", true) || r.name.contains("Glutes", true)
                    count >= 5 && "Push" in customTitle -> r.name.contains("Push", true) || r.name.contains("Chest", true)
                    count >= 5 && "Pull" in customTitle -> r.name.contains("Pull", true) || r.name.contains("Back", true)
                    count >= 5 && "Legs" in customTitle -> r.name.contains("Leg", true) || r.name.contains("Lower", true)
                    else -> r.name.contains(customFocus.substringBefore(","), true)
                }
            }
            val picked = fromCatalog ?: buildCustomSetupRoutine(customTitle, customFocus, muscles, gear).also { custom ->
                if (registerCustom && routines.none { it.name == custom.name } && DemoRoutines.none { it.name == custom.name }) {
                    routines.add(custom)
                }
            }
            result += picked
            picked
        }.toMutableList()
        if (mobilitySelected && bucketCandidates.size >= 2) {
            DemoRoutines.firstOrNull { it.name == "Morning Mobility & Yoga Flow" }?.let { mob ->
                bucketCandidates[bucketCandidates.lastIndex] = mob
            }
        }
        return List(count) { i -> bucketCandidates[i % bucketCandidates.size] }
    }

    val distinct = ranked.take(count).toMutableList()
    if (distinct.isEmpty()) {
        val fallback = buildCustomSetupRoutine("${trainingMode.label} Starter · ${preferredMinutes}m", "${goals.firstOrNull() ?: "Full body"} · ${preferredMinutes} min", listOf("Chest", "Legs", "Back", "Core"), gear)
        if (registerCustom && routines.none { it.name == fallback.name }) routines.add(fallback)
        distinct += fallback
    }
    if (mobilitySelected && distinct.size >= 2) {
        DemoRoutines.firstOrNull { it.name == "Morning Mobility & Yoga Flow" && it.matches(trainingMode, homeGear, gear, exercises) }?.let { mob ->
            if (mob !in distinct) distinct[distinct.lastIndex] = mob
        }
    }
    return List(count) { i -> distinct[i % distinct.size] }
}

internal fun PrototypeState.starterRoutineCandidates(): List<Routine> {
    val gear = if (trainingMode == TrainingMode.Gym) availableGymEquipment(gymGear.toSet()) else homeEquipment(homeGear)
    val targetLevels = effectiveTargetLevels()
    val pool = (DemoRoutines + routines).distinctBy { it.name }.filter { r ->
        r.minutes >= 15 &&
            (r.focus.contains("Mobility", ignoreCase = true) || (!r.focus.startsWith("Warm-up", ignoreCase = true) && !r.focus.startsWith("Cooldown", ignoreCase = true))) &&
            (experience != "Beginner" || r.minutes <= 60 || r.name in routines.map { it.name }) &&
            r.matches(trainingMode, homeGear, gear, exercises) &&
            r.exercises.all { exName -> exercises.find { it.name == exName }?.requiredGymEquipment()?.all { it in gear } == true } &&
            (trainingMode != TrainingMode.Gym || r.focus.contains("Mobility", ignoreCase = true) || (!r.isHomeOnlyTemplate() && (gear.isEmpty() || r.exercises.any { exName -> exercises.find { it.name == exName }?.equipment != "Bodyweight" })))
    }
    return pool.sortedWith(
        compareBy<Routine>(
            { if (it.effectiveDifficulty() in targetLevels) 0 else 1 },
            { routineScore(it, "") },
            { abs(it.minutes - preferredMinutes) },
            { it.name }
        )
    )
}

internal fun PrototypeState.resolvedSetupSchedule(registerCustom: Boolean): Map<Int, Routine> {
    val count = weeklyTargets.workouts.coerceIn(1, 6)
    if (setupWeekAssignments.isEmpty()) {
        val workoutWeekdays = scheduledWorkoutWeekdays()
        val split = tailoredStarterSplit(workoutWeekdays.size, registerCustom = registerCustom)
        return workoutWeekdays.mapIndexed { idx, wd -> wd to split[idx] }.toMap()
    }
    val defaultPool = (tailoredStarterSplit(count, registerCustom = registerCustom) +
        tailoredStarterSplit(4, registerCustom = false) +
        tailoredStarterSplit(6, registerCustom = false)).distinctBy { it.name }
    val allCatalog = (routines + DemoRoutines + defaultPool).distinctBy { it.name }
    val mapped = linkedMapOf<Int, Routine>()
    for (wd in 1..7) {
        if (wd in restDays) continue
        val assignedName = setupWeekAssignments[wd]?.takeIf { it.isNotBlank() } ?: continue
        val found = allCatalog.firstOrNull { it.name == assignedName }
        if (found != null) {
            if (registerCustom && routines.none { it.name == found.name } && DemoRoutines.none { it.name == found.name }) {
                routines.add(found)
            }
            mapped[wd] = found
        }
    }
    return mapped
}

internal fun PrototypeState.ensurePersonalizedWeekPlan(today: String = localDay()) {
    val start = weekStart(today)
    val weekDays = (0..6).map { plusDays(start, it) }.toSet()
    // Clear unlogged onboarding-generated plans for this week so re-running setup replaces them cleanly.
    plans.removeAll { it.day in weekDays && it.logId.isBlank() && (it.notes.startsWith("Tailored setup") || it.notes.startsWith("Setup rest day")) }

    val splitByWeekday = resolvedSetupSchedule(registerCustom = true)
    val cardioOnly = setupWeekAssignments.isEmpty() && workoutTypes.isNotEmpty() && workoutTypes.all { it == "Cardio & Running" }

    var cardioIndex = 0
    for (offset in 0..6) {
        val day = plusDays(start, offset)
        val wd = weekday(day)
        if (plans.any { it.day == day }) continue
        val planned = when {
            wd in restDays -> PlannedSession(
                day = day,
                kind = PlanKind.Rest,
                title = "Rest & recovery",
                notes = "Setup rest day · light walk or stretching"
            )
            wd in splitByWeekday -> {
                val routine = splitByWeekday.getValue(wd)
                if (cardioOnly && (cardioIndex++ % 2 == 0)) {
                    val actName = if (experience == "Beginner") "Walking" else "Running"
                    PlannedSession(
                        day = day,
                        kind = PlanKind.Activity,
                        title = actName,
                        notes = "Tailored setup · Cardio & Running · ${preferredMinutes}m"
                    )
                } else {
                    PlannedSession(
                        day = day,
                        kind = PlanKind.Workout,
                        title = routine.name,
                        notes = "Tailored setup · ${trainingMode.label} · ${routine.minutes}m"
                    )
                }
            }
            else -> null
        }
        if (planned != null) putPlan(planned)
    }

    // If all scheduled workouts this week were earlier days (e.g. setting up on Saturday/Sunday),
    // schedule next week's MWF/target workouts so Home immediately has an upcoming Planned Workout.
    val hasUpcomingWorkout = plans.any { it.day >= today && it.kind == PlanKind.Workout && !it.skipped && it.logId.isBlank() }
    if (!hasUpcomingWorkout && splitByWeekday.isNotEmpty()) {
        val nextStart = plusDays(start, 7)
        for (offset in 0..6) {
            val day = plusDays(nextStart, offset)
            val wd = weekday(day)
            if (plans.any { it.day == day }) continue
            val routine = splitByWeekday[wd]
            if (routine != null) {
                putPlan(
                    PlannedSession(
                        day = day,
                        kind = PlanKind.Workout,
                        title = routine.name,
                        notes = "Tailored setup · ${trainingMode.label} · ${routine.minutes}m"
                    )
                )
            } else if (wd in restDays) {
                putPlan(
                    PlannedSession(
                        day = day,
                        kind = PlanKind.Rest,
                        title = "Rest & recovery",
                        notes = "Setup rest day · light walk or stretching"
                    )
                )
            }
        }
    }
}
fun PrototypeState.completeQuickSetup(goal:String,mode:TrainingMode,minutes:Int, selectedHomeGear:String = homeGear) {
    require(goal in listOf("Stay active","Build strength","Improve endurance")&&minutes in 1..180)
    if(!setupCompleted||trainingMode!=mode){
        if(mode==TrainingMode.Gym){gymGear.clear();gymGear.addAll(BakalBasicsEquipment)}
    }
    if (mode == TrainingMode.Home) homeGear = selectedHomeGear
    trainingMode=mode;goals.clear();goals.add(goal);preferredMinutes=minutes
    if(!setupCompleted)guidedView=experience=="Beginner"
    onboarding=false;setupCompleted=true
}
fun PrototypeState.nextUnfinishedExercise():Int=workoutExercises.indexOfFirst{name->sets[name].isNullOrEmpty()||sets[name].orEmpty().any{!it.done}}.takeIf{it>=0}?:workoutExercises.lastIndex.coerceAtLeast(0)
val PrototypeState.hasTraining get()=savedWorkouts.isNotEmpty()||savedActivities.isNotEmpty()
fun PrototypeState.beginReviewedWorkout(routine:Routine,warmups:List<String>,cooldowns:List<String>,planId:String="",sessionExercises:List<String>?=null){
    startWorkout(routine,warmups,cooldowns,planId,sessionExercises)
}

@Composable fun QuickSetup(s:PrototypeState,n:Navigator){
    var goal by remember{mutableStateOf(s.goals.firstOrNull{it in listOf("Stay active","Build strength","Improve endurance")} ?:"Stay active")}
    var place by remember{mutableStateOf(if(s.setupCompleted)s.trainingMode else TrainingMode.Home)}
    var minutesText by remember{mutableStateOf(s.preferredMinutes.toString())}
    val minutes = minutesText.toIntOrNull()?.takeIf { it in 1..180 }
    var gear by remember{mutableStateOf(s.homeGear)}
    var draftName by remember{mutableStateOf(s.name)}
    var draftExp by remember{mutableStateOf(s.experience)}
    var draftLook by remember{mutableStateOf(s.appearance)}
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal=24.dp)) {
      TextButton(onClick={n.back()}, modifier = Modifier.heightIn(min = 48.dp)){Text("Back")}
      Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom=12.dp),
          verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Heading("Quick start","Choose your training space, goal, and time available.")
        val goals=mapOf("Stay active" to "Stay active","Get stronger" to "Build strength","Build stamina" to "Improve endurance")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Section("Where you train");Chips(TrainingMode.entries.map{it.label},place.label){place=TrainingMode.entries.first{p->p.label==it}}
        }
        if (place == TrainingMode.Home) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Section("Equipment at home")
                ChipStrip(HomeEquipmentChoices, gear) { gear = it }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Section("Training goal");Chips(goals.keys.toList(),goals.entries.first{it.value==goal}.key){goal=goals.getValue(it)}
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Section("Time available")
            val presetLabel = if (minutes != null) "$minutes min" else ""
            Chips(listOf("5 min","15 min","20 min","30 min","45 min","60 min"), presetLabel){minutesText=it.substringBefore(" ")}
        }
        Disclosure("Enter a custom time") {
            Field("Minutes (1–180)",minutesText, keyboardType = KeyboardType.Number, isError = minutes == null, supportingText = if (minutes == null) "Enter between 1 and 180 minutes." else ""){ minutesText=it.filter(Char::isDigit).take(3) }
        }
        Disclosure("Personalize · optional"){
            Field("Preferred name · optional",draftName){draftName=it}
            Kicker("TRAINING EXPERIENCE");Chips(listOf("Beginner","Intermediate","Advanced"),draftExp){draftExp=it}
            Kicker("YOUR COMPANION");Chips(CharacterType.entries.map{it.label},draftLook.type.label){label->draftLook=CharacterAppearance.starter(CharacterType.entries.first{it.label==label})}
            Text("Free outfits, hair and colors are always available in You.",fontSize=12.sp)
        }
      }
      HorizontalDivider()
      Column(Modifier.fillMaxWidth().padding(vertical=8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          if(minutes==null) Text("Enter between 1 and 180 minutes.",color=MaterialTheme.colorScheme.error,fontSize=12.sp)
          fun commitPersonalize() {
              s.name = draftName.trim()
              s.experience = draftExp
              s.guidedView = draftExp == "Beginner"
              s.appearance = draftLook
          }
          Primary("Review my workout",enabled=minutes!=null,signal=true) {
              commitPersonalize()
              s.completeQuickSetup(goal,place,requireNotNull(minutes),gear);n.root(Route.Home)
              s.startingRoutine()?.let{n.go(Route.WorkoutPrep,it.name)} ?: n.go(Route.Templates)
          }
          TextButton(enabled = minutes != null, onClick={
              commitPersonalize()
              s.completeQuickSetup(goal,place,requireNotNull(minutes),gear);n.root(Route.Home)
          }, modifier=Modifier.fillMaxWidth().heightIn(min = 48.dp)){Text("Go to Home")}
      }
    }
}

@Composable fun StartingSession(s:PrototypeState,n:Navigator){
    if(s.workoutActive&&!s.workoutSaved){
        Panel(dark=true,accent=true){
            StatusPill("SESSION IN PROGRESS",active=true)
            Text(s.workoutName,fontFamily=LocalTamoType.current.heading,fontSize=24.sp,fontWeight=FontWeight.Bold)
            Text("${s.completedSets} sets recorded · ${clock(s.sessionSeconds)}",fontFamily=LocalTamoType.current.mono,fontSize=12.sp)
            Primary("Resume workout",signal=true){s.pauseWorkout(false);n.go(Route.Workout)}
        }
        return
    }
    val plannedPick = s.homeWorkout()?.takeIf { !it.repeat }
    val routine = plannedPick?.routine ?: s.startingRoutine()
    val plan = plannedPick?.plan
    Panel(dark=true, accent=true){
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            val kickerLabel = when {
                plan != null && plan.day == localDay() -> "TODAY'S PLANNED SESSION"
                plan != null -> "NEXT PLANNED SESSION · ${shortDay(plan.day).uppercase()}"
                s.hasTraining -> "YOUR NEXT SESSION"
                else -> "YOUR FIRST SESSION"
            }
            DotLabel(kickerLabel, color = signalInk())
            if (routine != null) {
                Text("${routine.minutes} MIN", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if(routine!=null){
            Text(routine.name,fontFamily=LocalTamoType.current.heading,fontSize=24.sp,fontWeight=FontWeight.Bold)
            Text("${routine.exercises.size} exercises · ${s.trainingMode.label} · ${routine.effectiveDifficulty()}",fontFamily=LocalTamoType.current.mono,fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                routine.exercises.forEachIndexed { idx, ex ->
                    Box(
                        Modifier.clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("${idx + 1}. $ex", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    }
                }
            }
            Primary("Review workout",signal=true){n.go(Route.WorkoutPrep, plannedPick?.reviewArg ?: routine.name)}
        }else{Text("Choose a routine for your equipment.");Primary("Browse workouts",signal=true){n.go(Route.Templates)}}
    }
}
@Composable fun GuidedMain(route:Route,s:PrototypeState,n:Navigator, screenArg: String = ""){
    val w=s.periodWorkouts("Week");val a=s.periodActivities("Week")
    when(route){
        Route.Home->HomeDashboard(s,n)
        Route.Train->{
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Kicker("TRAINING / GUIDED", red = true)
                    Heading("Put in the work.")
                }
                StatusPill(s.trainingMode.label.uppercase(), active = s.workoutActive && !s.workoutSaved)
            }
            StartingSession(s,n)
            Disclosure("Change training setup"){
                TrainingModeSelector(s)
                Kicker("TIME YOU HAVE (1–180 MIN)")
                ChipStrip(listOf("5 min","15 min","20 min","30 min","45 min","60 min","90 min","120 min","180 min"),"${s.preferredMinutes} min"){s.preferredMinutes=it.substringBefore(" ").toInt()}
                var customMin by remember(s.preferredMinutes){mutableStateOf(s.preferredMinutes.toString())}
                val customParsed = customMin.toIntOrNull()
                val customInvalid = customMin.isNotBlank() && (customParsed == null || customParsed !in 1..180)
                Field("Custom minutes (1–180)",customMin, keyboardType = KeyboardType.Number, isError = customInvalid, supportingText = if (customInvalid) "Enter 1 to 180 minutes." else ""){v->val digits=v.filter(Char::isDigit).take(3);customMin=digits;digits.toIntOrNull()?.takeIf{it in 1..180}?.let{s.preferredMinutes=it}}
            }
            Section("Quick templates", "See all", index = "01") { n.go(Route.Templates) }
            val guidedRoutines = remember(s.routines.toList(), s.trainingMode, s.homeGear, s.gymGear.toList()) {
                (s.routines + DemoRoutines).distinctBy { it.name }
                    .filter { it.matches(s.trainingMode, s.homeGear, s.gymGear.toSet(), s.exercises) }
                    .take(5)
            }
            if (guidedRoutines.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    guidedRoutines.forEachIndexed { idx, r ->
                        RoutineTile(r, index = "0${idx + 1}") { n.go(Route.Routine, r.name) }
                    }
                }
            }
            Section("Training hub", index = "02")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile("All workouts", "Matched to your setup", "train", badge = "BROWSE", modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.Templates) }
                    BentoTile("Create routine", "Build custom sets", "plus", badge = "NEW", modifier = Modifier.weight(1f).fillMaxHeight()) { s.editRoutine(null); n.go(Route.RoutineEdit) }
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile("Planner", "Week & rest days", "calendar", modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.Planner) }
                    BentoTile("Exercise guides", "3D form & cues", "play", badge = "3D", modifier = Modifier.weight(1f).fillMaxHeight()) { n.go(Route.Library) }
                }
            }
            Disclosure("More training tools"){
                MenuRow("Weekly fitness goals","Adjust your weekly targets.","stats"){n.go(Route.FitnessGoals)}
                MenuRow("Progressions & technique","Explore movement pathways.","play"){n.go(Route.Progressions)}
                MenuRow("Warm-up & cooldown","Browse optional preparation.","clock"){n.go(Route.Templates,"Warm-up")}
            }
        }
        Route.Move->{
            val stepCtrl = LocalStepCounter.current
            val todaySteps = s.effectiveStepsToday(stepCtrl.sensorStepsToday)
            val stepFrac = (todaySteps.toFloat() / s.dailyStepGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
            val imperial = s.units == "Imperial"
            val distKm = a.sumOf { it.distanceKm() ?: 0.0 }
            val distVal = if (imperial) distKm * 0.621371 else distKm
            val distUnit = if (imperial) "mi" else "km"
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Kicker("MOVE / OFFLINE", red = true)
                    Heading("Go your own way.","Time your activity. Add distance if measured.")
                }
                StatusPill(if (s.activityActive) "LIVE TIMER" else "READY", active = s.activityActive)
            }
            Panel(Modifier.clickable { n.go(Route.Steps) }, dark = true) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    DotRingGauge(stepFrac, Modifier.size(68.dp), dotCount = 20) {
                        DotValue("${(stepFrac * 100).toInt()}%", fontSize = 14.sp)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Kicker("TODAY'S STEPS · ${s.dailyStepGoal} GOAL", red = stepCtrl.active)
                        Text(number(todaySteps.toDouble()), fontFamily = LocalTamoType.current.heading, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("${number(distVal)} $distUnit this week · ${a.size} sessions", fontFamily = LocalTamoType.current.mono, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("STEPS →", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = signalInk())
                }
            }
            if(s.activityActive)Primary("Resume activity", signal = true){n.go(Route.ActivityLive)}
            Section("Quick launch", index = "01")
            val common=listOf("Walking","Running","Cycling","Yoga")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                common.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { name ->
                            val def = activityDefinition(name)
                            BentoTile(
                                title = name,
                                subtitle = if (def.metric == ActivityMetric.Time) "Timer + notes" else "GPS + pace",
                                icon = if (name == "Cycling") "cycle" else "move",
                                badge = "PREP",
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) { n.go(Route.ActivityPrep, name) }
                        }
                    }
                }
            }
            Disclosure("All activities (${ActivityDefinitions.size})"){
                var query by remember{mutableStateOf("")};Field("Find an activity",query){query=it}
                val filtered = ActivityDefinitions.filter{it.name.contains(query,true)&&(query.isNotBlank()||it.name !in common)}
                if (filtered.isEmpty()) Text("No activities match \"$query\".", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else filtered.forEach{activity->MenuRow(activity.name,"Time + your recorded measurements","move","Prep"){n.go(Route.ActivityPrep,activity.name)}}
            }
            Section("Utilities & sharing", index = "02")
            GroupedPanel {
                CompactRow("Trail flex story","Photo, stats & trail outline","share"){
                    val latestAct = s.savedActivities.firstOrNull()
                    val realRoute = latestAct?.routePoints?.takeIf { it.size >= 2 }?.let { ShareRoute(listOf(it)) }
                    s.shareSource="Outdoor activity";s.shareSessionId=latestAct?.id.orEmpty()
                    s.shareRoute=realRoute;s.shareRouteVisible=realRoute != null;s.shareTemplateEnabled=true
                    if (realRoute != null) s.shareLayout = "Grid"
                    n.go(Route.Share)
                }
                CompactRow("Log a completed activity","Backdate or add manually","plus", divider = s.savedActivities.isNotEmpty() || s.sessions.any{it.kind!="Workout"}){n.go(Route.ManualActivity)}
                if (s.savedActivities.isNotEmpty() || s.sessions.any{it.kind!="Workout"}) {
                    CompactRow("Activity history","Review your saved sessions.","calendar", divider = false){n.go(Route.History,"Outdoor")}
                }
            }
        }
        Route.Stats->{
            FlexHubScreen(s, n, initialArg = screenArg)
        }
        Route.You->YouDashboard(s,n)
        else->Unit
    }
}

@Composable fun GuidedWorkout(s:PrototypeState,n:Navigator,scroll:ScrollState){
    val feedback=rememberWorkoutFeedback()
    var index by remember(s.workoutName){mutableIntStateOf(s.nextUnfinishedExercise())}
    index=index.coerceIn(0,s.workoutExercises.lastIndex)
    val name=s.workoutExercises[index];val exercise=s.exercises.find{it.name==name}?:Exercise(name,"Custom","Bodyweight")
    val tracking=exercise.tracking();val rows=s.rows(name)
    val focus=LocalFocusManager.current
    LaunchedEffect(index,name) {
        focus.clearFocus()
        scroll.scrollTo(0)
    }
    val logged=rows.count{it.done&&it.validFor(exercise)}
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        s.workoutExercises.forEachIndexed { i, exName ->
            val ex = s.exercises.find { it.name == exName }
            val exRows = s.rows(exName)
            val allDone = exRows.isNotEmpty() && exRows.all { it.done && it.validFor(ex) }
            val selected = i == index
            Box(
                Modifier.heightIn(min = 48.dp).clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.onSurface else if (allDone) Signal.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, if (selected) MaterialTheme.colorScheme.onSurface else if (allDone) Signal.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable { index = i }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (allDone && !selected) "${i + 1} ✓" else "${i + 1}",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.surface else if (allDone) signalInk() else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
    Kicker("EXERCISE ${index+1} / ${s.workoutExercises.size} · ${clock(s.sessionSeconds)}",red=true)
    if (s.restStarted && s.restRemaining > 0) {
        Panel(compact = true) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Kicker("REST TIMER", red = true)
                    Text(clock(s.restRemaining), fontFamily = LocalTamoType.current.mono, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { s.adjustRest(-15) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("-15s") }
                    TextButton(onClick = { s.adjustRest(15) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("+15s") }
                    TextButton(onClick = { s.stopRest() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Skip", color = signalInk()) }
                }
            }
        }
    }
    Heading(exercise.displayName(),"${exercise.equipmentLabel()} · $logged/${rows.size} sets logged")
    var showGuidedSwap by remember(s.workoutName, name){mutableStateOf(false)}
    var showGuidedDemo by remember(s.workoutName, name){mutableStateOf(false)}
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp), itemVerticalAlignment=Alignment.CenterVertically) {
        if(exercise.animationSpec()!=null) {
            TextButton(onClick={showGuidedDemo=!showGuidedDemo},modifier=Modifier.heightIn(min=48.dp),shape=TileShape,contentPadding=PaddingValues(horizontal=8.dp,vertical=4.dp)) {
                ExerciseThumbnail(exercise,Modifier.size(44.dp))
                Spacer(Modifier.width(8.dp))
                Text(if(showGuidedDemo)"Hide demo" else "Form demo")
            }
        }
        TextButton(onClick={showGuidedSwap=!showGuidedSwap},modifier=Modifier.heightIn(min=48.dp)){Text(if(showGuidedSwap)"Close swap" else "Swap exercise")}
        TextButton(onClick={s.startRest(s.restFor(name));n.go(Route.Rest)},modifier=Modifier.heightIn(min=48.dp)){Text("Rest ${s.restFor(name)}s")}
    }
    if(showGuidedSwap) {
        ExerciseSwapSheet(
            currentExercise=exercise,
            s=s,
            excludeNames=s.workoutExercises.toSet(),
            standalone=true,
            onSwap={alt->
                val doSwap = {
                    if(s.swapWorkoutExercise(index,alt.name)){showGuidedSwap=false;n.notify("Swapped ${exercise.displayName()} → ${alt.displayName()}")}
                    else n.notify("${alt.displayName()} is already in this session")
                }
                if (rows.any { it.done }) {
                    n.confirm("Swap ${exercise.displayName()}?", "This replaces ${exercise.displayName()} with ${alt.displayName()} and clears its logged sets in this session.", "Swap") { doSwap() }
                } else doSwap()
            },
            onBrowseAll={showGuidedSwap=false;n.go(Route.Library,"swap-workout:$index")},
            onClose={showGuidedSwap=false}
        )
    }
    if(showGuidedDemo) ExerciseDemonstration(exercise, compact = true, onFullGuide = {n.go(Route.Exercise,name)})
    if(!showGuidedDemo&&!showGuidedSwap)guideFor(name)?.let{
        Text(it.setup,fontSize=12.sp,lineHeight=16.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Section("Log your sets")
    Text("Tap a set number box to switch between Working, Warm-up (WU), or Drop set (DS).", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if(exercise.unilateral())Text("Values are per side. Complete both sides before marking a set.",fontSize=12.sp)
    if(tracking.loaded()&&exercise.loadNote().isNotBlank()){
        val barbellSuffix = if (exercise.equipment in setOf("Barbell", "EZ-bar")) " Standard Olympic barbell weighs 20 kg (45 lb)." else ""
        Text("${exercise.loadNote()}$barbellSuffix",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val wUnit=normalizeWeightUnit(s.weightUnit)
    val previous = workoutSetHistory(s, exercise, rows)
    rows.forEachIndexed { i, row ->
        key(exercise.name, i) {
            WorkoutSetEditor(s, n, exercise, i, row, previous.getOrNull(i), wUnit, setLabel = {
                Box {
                    var options by remember(name, i) { mutableStateOf(false) }
                    val isTagged = row.kind != SetKind.Working
                    Box(
                        Modifier.size(48.dp).clip(TileShape)
                            .background(if (isTagged) Signal.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, if (isTagged) Signal.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant, TileShape)
                            .clickable { options = true }
                            .semantics { contentDescription = "Set ${i + 1} options" },
                        contentAlignment = Alignment.Center
                    ) {
                        val badge = when (row.kind) { SetKind.WarmUp -> "WU"; SetKind.DropSet -> "DS"; SetKind.Working -> "${i + 1}" }
                        Text(badge, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = LocalTamoType.current.mono, color = if (isTagged) signalInk() else MaterialTheme.colorScheme.onSurface)
                    }
                    DropdownMenu(expanded = options, onDismissRequest = { options = false }) {
                        DropdownMenuItem(text = { Text("Working set") }, onClick = {
                            options = false; s.changeSet(name, i) { it.copy(kind = SetKind.Working) }
                        })
                        DropdownMenuItem(text = { Text("Warm-up set (WU)") }, onClick = {
                            options = false; s.changeSet(name, i) { it.copy(kind = SetKind.WarmUp) }
                        })
                        DropdownMenuItem(text = { Text("Drop set (DS)") }, onClick = {
                            options = false; s.changeSet(name, i) { it.copy(kind = SetKind.DropSet) }
                        })
                        DropdownMenuItem(text = { Text("Remove set") }, onClick = {
                            options = false
                            if (!row.done) {
                                s.sets[name] = s.rows(name).filterIndexed { index, _ -> index != i }
                            } else {
                                n.confirm("Remove set ${i + 1}?", "Its logged values will be removed from this workout.", "Remove") {
                                    s.sets[name] = s.rows(name).filterIndexed { index, _ -> index != i }
                                }
                            }
                        })
                    }
                }
            }) { feedback.setCompleted(s.haptics) }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = {
            val prevRow = s.rows(name).lastOrNull()
            s.sets[name] = s.rows(name) + SetRow(prevRow?.kg ?: exercise.weight, prevRow?.reps ?: exercise.reps)
        }, modifier = Modifier.heightIn(min = 48.dp)) { Text("+ Add set") }
        if (s.workoutExercises.size > 1) {
            TextButton(onClick = {
                n.confirm("Remove ${exercise.displayName()}?", "Its sets will be removed from this session.", "Remove") {
                    s.workoutExercises.remove(name)
                    s.sets.remove(name)
                }
            }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Remove exercise", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
    QuickSetAdjustBar(exercise, s, n)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (index > 0) Secondary("Previous", Modifier.weight(1f)) { index-- }
        if (index < s.workoutExercises.lastIndex) Secondary("Next exercise", Modifier.weight(1f)) { index++ }
    }
    Disclosure("Session options"){
        Field("Session notes · optional",s.workoutNotes, singleLine = false){s.workoutNotes=it}
        Secondary("Add an exercise"){n.go(Route.Library,"workout")}
        Secondary("Use full list view"){s.guidedView=false;n.notify("Full list view enabled. Switch back anytime via Options.")}
        TextButton(onClick={n.confirm("Discard workout?","This removes the unfinished session.","Discard"){s.discardWorkout();n.root(Route.Train)}},modifier=Modifier.heightIn(min=48.dp)){Text("Discard workout", color = MaterialTheme.colorScheme.error)}
    }
}

@Composable fun WorkoutPreparation(screen:Screen,s:PrototypeState,n:Navigator){
    val plan=s.plans.find{screen.arg=="plan:${it.id}"}
    val name=plan?.title?:screen.arg
    val template=if(name.isBlank()){
        if(s.guidedView)s.startingRoutine() else s.quickRoutine()
    } else (s.routines+DemoRoutines).firstOrNull{it.name==name}
    var replaceConfirmed by remember(screen.arg) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding().padding(horizontal=16.dp)) {
        if(plan!=null&&s.workoutActive&&!s.workoutSaved&&!replaceConfirmed){
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Heading(plan.title,"You already have an active workout: ${s.workoutName}.")
                Primary("Resume current workout", signal = true){s.pauseWorkout(false);n.go(Route.Workout)}
                Secondary("Prepare ${plan.title} instead"){replaceConfirmed = true}
            }
        } else if(template==null){
            Empty("Workout unavailable","Choose a workout or edit the plan that linked to it.",
                if(plan==null)"Browse workouts" else "Edit the plan"){
                if(plan==null)n.go(Route.Templates) else n.go(Route.PlanEdit,plan.id)
            }
        }else WorkoutPreparationContent(template,plan?.id.orEmpty(),s,n)
    }
}

@Composable
private fun ColumnScope.WorkoutPreparationContent(template:Routine,planId:String,s:PrototypeState,n:Navigator){
    val routine = template.copy(exercises = n.prepExerciseOrder ?: template.exercises)
    val warmups=n.prepWarmups;val cooldowns=n.prepCooldowns
    var swapIdx by remember(routine.name){mutableIntStateOf(-1)}
    val missing=routine.exercises.mapNotNull{name->s.exercises.find{it.name==name}}
        .filter{!it.matches(s.trainingMode,s.homeGear,s.gymGear.toSet())}
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=12.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
    Heading(routine.name,"${routine.minutes} min estimated · ${routine.exercises.size} exercises · ${routine.effectiveDifficulty()}")
    Section("Exercise order")
    routine.exercises.forEachIndexed{i,name->val exercise=s.exercises.find{it.name==name};val p=exercise?.let{routine.prescription(it)}
        val available=exercise?.matches(s.trainingMode,s.homeGear,s.gymGear.toSet())!=false
        Panel {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(Modifier.weight(1f).clickable(onClickLabel="Open exercise details"){n.go(Route.Exercise,name)},
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(exercise!=null) ExerciseThumbnail(exercise,Modifier.size(48.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Text("${i+1}. ${exercise?.displayName()?:name}",fontWeight=FontWeight.SemiBold,fontSize=14.sp)
                        Text(if(p==null)"Custom exercise" else "${p.sets} × ${p.reps} ${if(p.timed)"sec" else "reps"}",fontSize=12.sp,
                            color=MaterialTheme.colorScheme.onSurfaceVariant)
                        if(exercise!=null) Text(
                            if(available)exercise.equipmentLabel() else "Needs ${exercise.equipmentLabel()}",
                            fontSize=12.sp,color=if(available)MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick={swapIdx=if(swapIdx==i)-1 else i},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=8.dp)){Text(if(swapIdx==i)"Close" else "Swap",fontSize=12.sp)}
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (i > 0) TextButton(onClick = {
                    n.prepExerciseOrder = routine.exercises.toMutableList().apply { add(i - 1, removeAt(i)) }
                    swapIdx = -1
                }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Move up", fontSize = 12.sp) }
                if (i < routine.exercises.lastIndex) TextButton(onClick = {
                    n.prepExerciseOrder = routine.exercises.toMutableList().apply { add(i + 1, removeAt(i)) }
                    swapIdx = -1
                }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Move down", fontSize = 12.sp) }
                if (routine.exercises.size > 1) TextButton(onClick = {
                    n.prepExerciseOrder = routine.exercises.toMutableList().apply { removeAt(i) }
                    swapIdx = -1
                }, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Remove", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            if(swapIdx==i && exercise!=null) {
                ExerciseSwapSheet(
                    currentExercise=exercise,
                    s=s,
                    excludeNames=routine.exercises.toSet(),
                    onSwap={alt->n.prepExerciseOrder=routine.exercises.toMutableList().apply{this[i]=alt.name};swapIdx=-1;n.notify("Swapped ${exercise.displayName()} → ${alt.displayName()}")},
                    onBrowseAll={swapIdx=-1;n.prepExerciseOrder=routine.exercises;n.go(Route.Library,"swap-prep:$i")},
                    onClose={swapIdx=-1}
                )
            }
        }
    }
    Secondary("+ Add exercise") {
        n.prepExerciseOrder = routine.exercises
        swapIdx = -1
        n.go(Route.Library, "prep")
    }
    if(missing.isNotEmpty()){
        Text("Check your equipment for: ${missing.joinToString{it.displayName()}}",color=MaterialTheme.colorScheme.error)
        Secondary("Auto-swap missing exercises"){
            val (adapted,swaps)=s.autoSwapMissingExercises(routine,saveToRoutine=false)
            n.prepExerciseOrder=adapted.exercises
            swapIdx=-1
            if(swaps.isNotEmpty())n.notify("Swapped ${swaps.size}: ${swaps.joinToString{ "${it.first} → ${it.second}" }}")
        }
    }
    val prepCount=warmups.size+cooldowns.size
    Disclosure(if(prepCount==0)"Add a warm-up or cooldown" else "Warm-up & cooldown · $prepCount selected"){
        listOf(ExercisePurpose.WarmUp to warmups,ExercisePurpose.Cooldown to cooldowns).forEach{(purpose,selected)->
            Section(if(purpose==ExercisePurpose.WarmUp)"Warm-up" else "Cooldown")
            val options = s.exercises.filter{it.purpose()==purpose&&it.matches(s.trainingMode,s.homeGear,s.gymGear.toSet())&&it.name !in routine.exercises}
            if(options.isEmpty())Text("No matching exercises for this equipment.")
            options.forEach{exercise->
                ToggleRow(exercise.displayName(),exercise.name in selected,"${exercise.reps} ${if(exercise.tracking().timed())"seconds" else "reps"}"){if(it)selected.add(exercise.name)else selected.remove(exercise.name)}
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Secondary("Save as my routine", Modifier.weight(1f)) {
            s.editRoutineFromTemplate(routine, warmups.toList(), cooldowns.toList())
            n.go(Route.RoutineEdit)
        }
        Secondary("Schedule plan", Modifier.weight(1f)) {
            n.go(Route.PlanEdit, "routine:${routine.name}")
        }
    }
    if(s.guidedView) Text("A set is one round. Reps are the repetitions in that round.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider()
    Column(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
        if(missing.isNotEmpty())Text("Swap unavailable exercises to begin.",fontSize=12.sp,color=MaterialTheme.colorScheme.error)
        Primary("Begin workout",enabled=missing.isEmpty(),signal=true){
            val begin={s.beginReviewedWorkout(template,warmups.toList(),cooldowns.toList(),planId,routine.exercises);n.go(Route.Workout)}
            if(s.workoutActive&&!s.workoutSaved)n.confirm("Replace unfinished workout?","Your current unsaved session will be removed.","Replace",begin)else begin()
        }
    }
}
@Composable fun GuidedSummary(s:PrototypeState,n:Navigator){
    if (s.workoutSaved) SavedWorkoutActions(s, n)
    else Heading("Review workout", s.workoutName)
    val summaryUnit=normalizeWeightUnit(s.weightUnit)
    Panel{
        StatPair(clock(s.sessionSeconds),"TIME",s.completedSets.toString(),"SETS LOGGED")
        if(s.weightedSession)Text("${formatVolume(s.volumeExact, summaryUnit)} $summaryUnit total recorded load volume",fontSize=12.sp)
        else Text(if(s.timedSession)"${s.completedHoldSeconds} seconds held" else "${s.completedRepetitions} repetitions recorded",fontSize=12.sp)
        val estKcal = SavedWorkout(s.workoutName, s.sessionSeconds, "", emptyMap(), "", 0L, s.volumeExact, 0).estimatedKcal(s.bodyWeightKg())
        Text("~${estKcal} est. kcal burned", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if(!s.workoutSaved){
        Text(if(s.completedSets==0)"Log at least one set before saving." else "Your completed sets will appear in History.",fontSize=13.sp)
        WorkoutSummaryExtras(s, n)
        SaveWorkoutActions(s, n)
    }else{
        val saved=s.savedWorkouts.firstOrNull()
        ShareSavedWorkout(s, n)
        if(s.showCharacter)Panel{
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Box(Modifier.width(65.dp)){Avatar(s.appearance,85.dp,idle=!s.reducedMotion)}
                Column(Modifier.weight(1f)){Kicker("GROW AS YOU GO");Text("+${saved?.rewardXp?:0} XP added to your companion.",fontSize=13.sp);TextButton(onClick={n.go(Route.Wardrobe)},modifier=Modifier.heightIn(min=48.dp)){Text("Open wardrobe")}}
            }
        }
    }
}
