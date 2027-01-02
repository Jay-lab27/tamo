package com.example.tamo.ui

/** Major surface regions, independent of the broad catalog filters.
 * Deep muscles are represented by their surface projection, not a dissection. */
enum class Muscle(val label: String) {
    Pectorals("Pectorals"), FrontDelts("Anterior deltoids"), SideDelts("Lateral deltoids"), RearDelts("Posterior deltoids"),
    Biceps("Biceps"), Brachialis("Brachialis"), Triceps("Triceps"),
    ForearmFlexors("Forearm / grip flexors"), Brachioradialis("Brachioradialis"),
    Lats("Latissimus dorsi"), Rhomboids("Rhomboids"), MidLowerTraps("Middle/lower trapezius"), UpperTraps("Upper trapezius"),
    RotatorCuff("Shoulder external rotators"), Erectors("Spinal erectors"),
    Abs("Abdominals"), Obliques("Obliques"), Serratus("Serratus anterior"),
    Glutes("Gluteus maximus"), Quads("Quadriceps"), Hamstrings("Hamstrings"),
    Adductors("Hip adductors"), Gastrocnemius("Gastrocnemius"), Soleus("Soleus"), HipFlexors("Hip flexors"), TibialisAnterior("Tibialis anterior")
}
enum class MuscleRole { Primary, Supporting }
data class MuscleTargets(val primary: Set<Muscle>,val supporting: Set<Muscle> = emptySet(),val emphasis: String = "") {
    fun role(muscle: Muscle?) = when(muscle) { in primary -> MuscleRole.Primary; in supporting -> MuscleRole.Supporting; else -> null }
    fun primaryLabel()=primary.joinToString(" · "){it.label}
    fun supportingLabel()=supporting.joinToString(" · "){it.label}
}

/** Explicit coverage: a new/custom name never inherits a guessed muscle map.
 * Reviewed sources and the full exercise audit are in docs/muscle-highlights.md. */
private fun authoredMuscleTargetsFor(name: String): MuscleTargets? {
    fun targets(vararg primary: Muscle,supporting: Set<Muscle> = emptySet(),emphasis: String = "") = MuscleTargets(primary.toSet(),supporting,emphasis)
    return when(name) {
        "Barbell bench press", "Dumbbell bench press", "Machine chest press" -> targets(Muscle.Pectorals,supporting=setOf(Muscle.FrontDelts,Muscle.Triceps))
        "Incline dumbbell press" -> targets(Muscle.Pectorals,supporting=setOf(Muscle.FrontDelts,Muscle.Triceps),emphasis="Upper-chest emphasis within the pectorals.")
        "Close-grip barbell bench press" -> targets(Muscle.Triceps,supporting=setOf(Muscle.Pectorals,Muscle.FrontDelts))
        "Push-up", "Knee push-up", "Incline push-up" -> targets(Muscle.Pectorals,Muscle.Triceps,supporting=setOf(Muscle.FrontDelts,Muscle.Serratus,Muscle.Abs))
        "Dumbbell shoulder press" -> targets(Muscle.FrontDelts,Muscle.SideDelts,supporting=setOf(Muscle.Triceps,Muscle.UpperTraps,Muscle.Serratus))
        "Pike push-up" -> targets(Muscle.FrontDelts,supporting=setOf(Muscle.SideDelts,Muscle.Triceps,Muscle.Serratus,Muscle.UpperTraps))
        "Dumbbell lateral raise" -> targets(Muscle.SideDelts,supporting=setOf(Muscle.UpperTraps,Muscle.FrontDelts))
        "Dumbbell curl", "Resistance band curl", "Cable curl" -> targets(Muscle.Biceps,supporting=setOf(Muscle.Brachialis,Muscle.Brachioradialis))
        "Hammer curl" -> targets(Muscle.Brachialis,Muscle.Brachioradialis,supporting=setOf(Muscle.Biceps),emphasis="Neutral grip emphasizes brachialis and brachioradialis; biceps still assist.")
        "Triceps pushdown", "Dumbbell overhead triceps extension" -> targets(Muscle.Triceps)
        "Lat pulldown", "Resistance band pulldown", "Pull-up" -> targets(Muscle.Lats,supporting=setOf(Muscle.Biceps,Muscle.Brachialis,Muscle.Rhomboids,Muscle.MidLowerTraps,Muscle.RearDelts,Muscle.ForearmFlexors))
        "Seated cable row", "Resistance band row", "Inverted row" -> targets(Muscle.Lats,Muscle.Rhomboids,supporting=setOf(Muscle.MidLowerTraps,Muscle.Biceps,Muscle.Brachialis,Muscle.RearDelts))
        "Bent-over dumbbell row" -> targets(Muscle.Lats,Muscle.Rhomboids,supporting=setOf(Muscle.MidLowerTraps,Muscle.Biceps,Muscle.Brachialis,Muscle.RearDelts,Muscle.Erectors))
        "Cable face pull" -> targets(Muscle.RearDelts,Muscle.Rhomboids,supporting=setOf(Muscle.MidLowerTraps,Muscle.RotatorCuff,Muscle.Biceps),emphasis="Rear shoulders and scapular retractors; not the whole back.")
        "Dead hang" -> targets(Muscle.ForearmFlexors,supporting=setOf(Muscle.Lats,Muscle.MidLowerTraps),emphasis="Grip is the main demand. Shoulder stabilizers assist a controlled hang; this is not a pull-up.")
        "Barbell squat", "Goblet squat" -> targets(Muscle.Quads,Muscle.Glutes,supporting=setOf(Muscle.Adductors,Muscle.Abs,Muscle.Erectors))
        "Bodyweight squat" -> targets(Muscle.Quads,Muscle.Glutes,supporting=setOf(Muscle.Adductors,Muscle.Abs))
        "Reverse lunge", "Dumbbell reverse lunge" -> targets(Muscle.Quads,Muscle.Glutes,supporting=setOf(Muscle.Adductors,Muscle.Hamstrings,Muscle.Abs))
        "Romanian deadlift", "Dumbbell Romanian deadlift" -> targets(Muscle.Hamstrings,Muscle.Glutes,supporting=setOf(Muscle.Erectors,Muscle.Adductors,Muscle.ForearmFlexors,Muscle.UpperTraps))
        "Horizontal leg press" -> targets(Muscle.Quads,Muscle.Glutes,supporting=setOf(Muscle.Adductors,Muscle.Hamstrings,Muscle.Abs),emphasis="A general stance is shown; foot placement and depth change emphasis.")
        "Leg extension" -> targets(Muscle.Quads)
        "Seated leg curl" -> targets(Muscle.Hamstrings,supporting=setOf(Muscle.Gastrocnemius))
        "Glute bridge" -> targets(Muscle.Glutes,supporting=setOf(Muscle.Hamstrings,Muscle.Abs,Muscle.Erectors,Muscle.Adductors))
        "Standing calf raise", "Dumbbell calf raise" -> targets(Muscle.Gastrocnemius,supporting=setOf(Muscle.Soleus),emphasis="Straight-knee calf raises emphasize gastrocnemius; soleus also works.")
        "Plank" -> targets(Muscle.Abs,Muscle.Obliques,supporting=setOf(Muscle.Serratus,Muscle.Glutes),emphasis="Abdominals include a surface projection of the deeper transverse abdominis.")
        else -> expandedEntry(name)?.targets ?: budgetMuscleTargetsFor(name)
    }
}

private fun budgetMuscleTargetsFor(name:String):MuscleTargets? {
    fun same(original:String)=authoredMuscleTargetsFor(original)
    fun targets(vararg primary:Muscle,supporting:Set<Muscle> = emptySet(),emphasis:String="")=MuscleTargets(primary.toSet(),supporting,emphasis)
    return when(name) {
        "Barbell bent-over row","Underhand barbell row","One-arm dumbbell row","Landmine T-bar row"->same("Bent-over dumbbell row")
        "Barbell deadlift"->targets(Muscle.Glutes,Muscle.Hamstrings,Muscle.Erectors,supporting=setOf(Muscle.Quads,Muscle.Adductors,Muscle.ForearmFlexors,Muscle.UpperTraps,Muscle.Lats))
        "Sumo deadlift"->targets(Muscle.Glutes,Muscle.Hamstrings,Muscle.Quads,supporting=setOf(Muscle.Erectors,Muscle.Adductors,Muscle.ForearmFlexors,Muscle.UpperTraps))
        "Incline barbell bench press"->same("Incline dumbbell press")
        "Decline barbell bench press","Smith machine bench press"->same("Barbell bench press")
        "Dumbbell chest fly","Cable chest fly","Pec deck fly"->targets(Muscle.Pectorals,supporting=setOf(Muscle.FrontDelts))
        "Barbell overhead press","Seated dumbbell shoulder press"->same("Dumbbell shoulder press")
        "Dumbbell front raise"->targets(Muscle.FrontDelts,supporting=setOf(Muscle.Serratus,Muscle.UpperTraps))
        "Bent-over reverse fly"->targets(Muscle.RearDelts,supporting=setOf(Muscle.Rhomboids,Muscle.MidLowerTraps))
        "Dumbbell shrug","Barbell shrug"->targets(Muscle.UpperTraps,supporting=setOf(Muscle.ForearmFlexors))
        "Barbell curl","EZ-bar curl","EZ-bar preacher curl","Concentration curl","Incline dumbbell curl"->same("Dumbbell curl")
        "Reverse barbell curl"->same("Hammer curl")?.copy(emphasis="An overhand grip emphasizes brachioradialis and brachialis; keep wrists neutral.")
        "Lying EZ-bar triceps extension","Dumbbell triceps kickback","Rope triceps pushdown","Cable overhead triceps extension"->same("Triceps pushdown")
        "Chin-up"->same("Pull-up")?.copy(emphasis="Underhand grip increases elbow-flexor contribution; lats remain a main pulling muscle.")
        "Parallel-bar dip"->targets(Muscle.Pectorals,Muscle.Triceps,supporting=setOf(Muscle.FrontDelts),emphasis="A slight forward lean is shown. Torso angle and depth change chest/triceps emphasis.")
        "Dumbbell Bulgarian split squat","Dumbbell step-up"->same("Dumbbell reverse lunge")
        "Barbell hip thrust"->same("Glute bridge")
        "Lying leg curl"->same("Seated leg curl")
        "Seated calf raise"->targets(Muscle.Soleus,supporting=setOf(Muscle.Gastrocnemius),emphasis="Bent knees reduce gastrocnemius contribution and emphasize soleus.")
        "Smith machine squat","Barbell front squat"->same("Barbell squat")
        "45-degree leg press"->same("Horizontal leg press")
        "Crunch","Cable crunch"->targets(Muscle.Abs,supporting=setOf(Muscle.Obliques))
        "Reverse crunch"->targets(Muscle.Abs,supporting=setOf(Muscle.Obliques,Muscle.HipFlexors),emphasis="Curling the pelvis trains the abdominals; hip flexors assist positioning the legs.")
        "Hanging knee raise"->targets(Muscle.Abs,Muscle.HipFlexors,supporting=setOf(Muscle.Obliques,Muscle.ForearmFlexors,Muscle.Lats),emphasis="Finish with pelvic curl to involve the abdominals; lifting knees alone is mainly hip flexion.")
        else->null
    }
}

private val authoredMuscleTargets by lazy { DemoExercises.filter { TrainingVariationCatalog.find(it.name) == null }.mapNotNull{e->authoredMuscleTargetsFor(e.name)?.let{e.name to it}}.toMap() }
fun muscleTargetsFor(name:String):MuscleTargets?=authoredMuscleTargets[name] ?: expandedEntry(name)?.targets
