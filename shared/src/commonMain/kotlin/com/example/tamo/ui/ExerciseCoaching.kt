package com.example.tamo.ui

data class ExerciseCoaching(val breathing: String, val prescription: String, val easier: String, val harder: String)

private val variationLinks = mapOf(
    "Wide-grip push-up" to ("Push-up" to "Archer push-up"),
    "Tempo push-up" to ("Push-up" to "Pause push-up"),
    "Pause push-up" to ("Push-up" to "Archer push-up"),
    "Archer push-up" to ("Wide-grip push-up" to "Pseudo planche push-up"),
    "Pseudo planche push-up" to ("Push-up" to "Increase the lean gradually"),
    "Prone Y raise" to ("Use a shorter arm reach" to "Increase the hold time"),
    "Prone T raise" to ("Prone W raise" to "Increase the hold time"),
    "Prone W raise" to ("Use a smaller arm lift" to "Prone T raise"),
    "Reverse snow angel" to ("Use a shorter sweep" to "Increase the sweep slowly"),
    "Frog pump" to ("Glute bridge" to "Single-leg glute bridge"),
    "Glute bridge march" to ("Glute bridge" to "Single-leg glute bridge"),
    "Squat pulse" to ("Bodyweight squat" to "Goblet squat"),
    "Jump squat" to ("Bodyweight squat" to "Increase repetitions gradually"),
    "Cossack squat" to ("Lateral lunge" to "Increase comfortable depth"),
    "Single-leg Romanian deadlift" to ("Romanian deadlift" to "Add a light dumbbell"),
    "Wall tibialis raise" to ("Stand closer to the wall" to "Increase the distance slightly"),
    "Plank reach" to ("Plank" to "Increase the reach hold"),
    "Side plank hip dips" to ("Side plank" to "Increase controlled range"),
    "Band face pull" to ("Use a lighter band" to "Increase band resistance gradually"),
    "Band lateral raise" to ("Use a lighter band" to "Increase band resistance gradually"),
    "Band squat" to ("Bodyweight squat" to "Increase band resistance gradually"),
    "Kettlebell goblet squat" to ("Bodyweight squat" to "Increase kettlebell load gradually"),
    "High-to-low cable fly" to ("Use a lighter load" to "Increase load gradually"),
    "Single-leg leg press" to ("Horizontal leg press" to "Increase load gradually"),
    "Pistol squat" to ("Bodyweight split squat" to "Increase controlled depth"),
    "Tuck front lever hold" to ("Scapular pull-up" to "Increase the tuck hold time")
)

fun Exercise.coaching(): ExerciseCoaching {
    val guide = guideFor(name)
    val breathing = if (tracking().timed()) "Breathe steadily throughout the hold."
        else when (guide?.movement) {
            Movement.Squat, Movement.Lunge, Movement.ForwardLunge, Movement.Hinge, Movement.Deadlift ->
                "Inhale and brace before lowering. Exhale as you return to standing."
            Movement.PushUp, Movement.Bench, Movement.ChestPress, Movement.ShoulderPress ->
                "Inhale on the lowering phase and exhale as you press."
            else -> "Exhale during the effort and inhale on the controlled return."
        }
    val links = variationLinks[name]
    val easier = links?.first ?: guide?.easier?.takeIf { it != name } ?: "Reduce the range or resistance"
    val harder = links?.second ?: guide?.harder?.takeIf { it != name } ?: "Increase control before adding resistance"
    val prescription = when (purpose()) {
        ExercisePurpose.WarmUp -> "1–2 easy rounds · ${reps} ${if (tracking().timed()) "seconds" else "reps"}"
        ExercisePurpose.Cooldown -> "1–2 comfortable holds · ${reps} seconds"
        ExercisePurpose.Cardio -> "Build a steady pace · ${reps} seconds"
        ExercisePurpose.Strength -> "Start with 2–3 sets · ${reps} ${if (tracking().timed()) "seconds" else "reps"}"
    }
    return ExerciseCoaching(breathing,prescription,easier,harder)
}
