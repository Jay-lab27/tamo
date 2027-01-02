package com.example.tamo.ui

/** Range and tempo variations of existing, equipment-specific movement recipes. */
internal object TrainingVariationCatalog {
    private data class Family(val base: String, val lengthenedAtEnd: Boolean)
    internal enum class Style(val prefix: String, val cue: String) {
        Pause("Paused", "Pause briefly in the lengthened position without relaxing your support."),
        Eccentric("Slow-eccentric", "Take about three seconds to lower the load or return toward the lengthened position."),
        OneAndHalf("1.5-rep", "Perform one full repetition and an extra half repetition near the lengthened position."),
        Lengthened("Lengthened partial", "Work only through the half of the range nearest the lengthened position."),
        Shortened("Shortened partial", "Work only through the half of the range nearest the shortened position.")
    }
    private val families = listOf(
        Family("Barbell bench press", true), Family("Dumbbell bench press", true),
        Family("Incline dumbbell press", true), Family("Incline barbell bench press", true),
        Family("Decline barbell bench press", true), Family("Dumbbell chest fly", true),
        Family("Cable chest fly", false), Family("Pec deck fly", true), Family("Push-up", true),
        Family("Close-grip barbell bench press", true),
        Family("Lat pulldown", false), Family("Close-grip lat pulldown", false),
        Family("Seated cable row", false), Family("Barbell bent-over row", false),
        Family("Underhand barbell row", false), Family("Bent-over dumbbell row", false),
        Family("Chest-supported dumbbell row", false), Family("Straight-arm cable pulldown", false),
        Family("Resistance band row", false), Family("Resistance band pulldown", false),
        Family("Dumbbell shoulder press", false), Family("Barbell overhead press", false),
        Family("Seated dumbbell shoulder press", false), Family("Dumbbell lateral raise", false),
        Family("Dumbbell front raise", false), Family("Bent-over reverse fly", false),
        Family("Dumbbell curl", false), Family("Hammer curl", false), Family("Barbell curl", false),
        Family("EZ-bar curl", false), Family("Cable curl", false), Family("Incline dumbbell curl", false),
        Family("Triceps pushdown", false), Family("Dumbbell overhead triceps extension", true),
        Family("Barbell squat", true), Family("Bodyweight squat", true), Family("Goblet squat", true),
        Family("Romanian deadlift", true), Family("Dumbbell Romanian deadlift", true),
        Family("Barbell deadlift", true), Family("Sumo deadlift", true), Family("Horizontal leg press", false),
        Family("Leg extension", false), Family("Seated leg curl", false), Family("Lying leg curl", false),
        Family("Standing calf raise", false), Family("Seated calf raise", false),
        Family("Crunch", false), Family("Reverse crunch", false), Family("Cable crunch", false)
    )
    internal data class Variation(val base: String, val lengthenedAtEnd: Boolean, val style: Style) {
        val name = "${style.prefix} $base"
        val id = "exercise." + name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        fun position(phase: Float): Float {
            val end = if (lengthenedAtEnd) 1f else 0f
            val short = 1f - end
            val points = when (style) {
                Style.Pause -> if (lengthenedAtEnd)
                    listOf(0f to 0f, .40f to 1f, .60f to 1f, 1f to 0f)
                else listOf(0f to 0f, .20f to 0f, .60f to 1f, 1f to 0f)
                Style.Eccentric -> if (lengthenedAtEnd)
                    listOf(0f to 0f, .75f to 1f, 1f to 0f)
                else listOf(0f to 0f, .25f to 1f, 1f to 0f)
                Style.OneAndHalf -> if (lengthenedAtEnd)
                    listOf(0f to 0f, .30f to 1f, .50f to .5f, .70f to 1f, 1f to 0f)
                else listOf(0f to 0f, .20f to .5f, .40f to 0f, .70f to 1f, 1f to 0f)
                Style.Lengthened -> listOf(0f to .5f, .5f to end, 1f to .5f)
                Style.Shortened -> listOf(0f to short, .5f to .5f, 1f to short)
            }
            val (a,b) = points.zipWithNext().first { (a,b) -> phase >= a.first && phase <= b.first }
            return a.second + (b.second-a.second)*smoothStep((phase-a.first)/(b.first-a.first))
        }
    }
    val all: List<Variation> = families.flatMap { f -> Style.entries.map { Variation(f.base, f.lengthenedAtEnd, it) } }
    private val byName = all.associateBy { it.name }
    fun find(name: String) = byName[name]
    fun exercises(base: List<Exercise>): List<Exercise> {
        val byName = base.associateBy { it.name }
        return all.map { v ->
            val original = requireNotNull(byName[v.base]) { "Missing variation base: ${v.base}" }
            val harderTiming = v.style in setOf(Style.Pause,Style.Eccentric,Style.OneAndHalf)
            original.copy(name = v.name, reps = if (v.style == Style.OneAndHalf) "8" else original.reps,
                difficulty = if (harderTiming && original.difficulty == "Beginner") "Intermediate" else original.difficulty)
        }
    }
    fun entry(name: String): ExerciseEntry? {
        val v = find(name) ?: return null
        val base = DemoExercises.first { it.name == v.base }
        val guide = requireNotNull(guideFor(v.base))
        val targets = requireNotNull(muscleTargetsFor(v.base))
        val harderTiming = v.style in setOf(Style.Pause,Style.Eccentric,Style.OneAndHalf)
        val variationExercise = base.copy(name = name, reps = if (v.style == Style.OneAndHalf) "8" else base.reps,
            difficulty = if (harderTiming && base.difficulty == "Beginner") "Intermediate" else base.difficulty)
        return ExerciseEntry(variationExercise,
            guide.copy(steps = listOf(v.style.cue) + guide.steps, easier = v.base, harder = null),
            targets, base.requiredGymEquipment())
    }
    fun spec(v: Variation): ExerciseAnimationSpec {
        val base = AuthoredExerciseAnimations.first { it.name == v.base }
        return base.copy(id = v.id, name = v.name, cycleSeconds = when(v.style) {
            Style.Pause -> 5f
            Style.Eccentric -> 4f
            Style.OneAndHalf -> 6f
            else -> 3f
        }, sided = false, alternating = false, canonicalRight = false, motion = ExerciseMotion.Repetition)
    }
}
