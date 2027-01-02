package com.example.tamo.ui

/** Practical gym staples, not a claimed national popularity ranking. */
val BudgetGymExercises = listOf(
    Exercise("Barbell bent-over row","Back","Barbell","Intermediate","10","30"),
    Exercise("Underhand barbell row","Back","Barbell","Intermediate","10","30"),
    Exercise("One-arm dumbbell row","Back","Dumbbells","Beginner","10","12"),
    Exercise("Barbell deadlift","Legs","Barbell","Intermediate","6","60"),
    Exercise("Sumo deadlift","Legs","Barbell","Intermediate","6","60"),
    Exercise("Incline barbell bench press","Chest","Barbell","Intermediate","10","30"),
    Exercise("Decline barbell bench press","Chest","Barbell","Intermediate","10","30"),
    Exercise("Dumbbell chest fly","Chest","Dumbbells","Intermediate","12","6"),
    Exercise("Cable chest fly","Chest","Cable","Intermediate","12","5"),
    Exercise("Pec deck fly","Chest","Machine","Beginner","12","15"),
    Exercise("Barbell overhead press","Shoulders","Barbell","Intermediate","8","20"),
    Exercise("Seated dumbbell shoulder press","Shoulders","Dumbbells","Beginner","10","10"),
    Exercise("Dumbbell front raise","Shoulders","Dumbbells","Beginner","12","4"),
    Exercise("Bent-over reverse fly","Shoulders","Dumbbells","Intermediate","12","4"),
    Exercise("Dumbbell shrug","Back","Dumbbells","Beginner","12","10"),
    Exercise("Barbell shrug","Back","Barbell","Beginner","12","25"),
    Exercise("Barbell curl","Arms","Barbell","Beginner","12","15"),
    Exercise("EZ-bar curl","Arms","EZ-bar","Beginner","12","15"),
    Exercise("EZ-bar preacher curl","Arms","EZ-bar","Beginner","12","10"),
    Exercise("Concentration curl","Arms","Dumbbells","Beginner","12","6"),
    Exercise("Incline dumbbell curl","Arms","Dumbbells","Intermediate","12","6"),
    Exercise("Reverse barbell curl","Arms","Barbell","Intermediate","12","10"),
    Exercise("Lying EZ-bar triceps extension","Arms","EZ-bar","Intermediate","12","10"),
    Exercise("Dumbbell triceps kickback","Arms","Dumbbells","Beginner","12","4"),
    Exercise("Rope triceps pushdown","Arms","Cable","Beginner","12","10"),
    Exercise("Cable overhead triceps extension","Arms","Cable","Intermediate","12","10"),
    Exercise("Chin-up","Back","Pull-up bar","Intermediate","6","0"),
    Exercise("Parallel-bar dip","Chest","Dip bars","Intermediate","8","0"),
    Exercise("Dumbbell Bulgarian split squat","Legs","Dumbbells","Intermediate","10","8"),
    Exercise("Barbell hip thrust","Legs","Barbell","Intermediate","10","30"),
    Exercise("Lying leg curl","Legs","Machine","Beginner","12","15"),
    Exercise("Seated calf raise","Legs","Machine","Beginner","15","15"),
    Exercise("Smith machine squat","Legs","Smith machine","Intermediate","10","20"),
    Exercise("Smith machine bench press","Chest","Smith machine","Intermediate","10","20"),
    Exercise("Crunch","Core","Bodyweight","Beginner","15","0"),
    Exercise("Reverse crunch","Core","Bodyweight","Beginner","12","0"),
    Exercise("Hanging knee raise","Core","Pull-up bar","Intermediate","10","0"),
    Exercise("Cable crunch","Core","Cable","Intermediate","12","10"),
    Exercise("Barbell front squat","Legs","Barbell","Intermediate","8","20"),
    Exercise("Dumbbell step-up","Legs","Dumbbells","Intermediate","10","6"),
    Exercise("45-degree leg press","Legs","Machine","Beginner","12","40"),
    Exercise("Landmine T-bar row","Back","Barbell","Intermediate","10","20"),
)

val BudgetGymRoutines = listOf(
    Routine("Bakal Basics A","Free weights / full body",40,listOf("Goblet squat","Dumbbell bench press","One-arm dumbbell row","Seated dumbbell shoulder press","Plank")),
    Routine("Bakal Basics B","Free weights / full body",45,listOf("Dumbbell Romanian deadlift","Dumbbell shoulder press","Dumbbell reverse lunge","Hammer curl","Dumbbell calf raise")),
    Routine("Bakal Barbell A","Barbell / full body",45,listOf("Barbell squat","Barbell bench press","Barbell bent-over row","Barbell overhead press"),"Intermediate",3,8,120),
    Routine("Bakal Barbell B","Barbell / full body",45,listOf("Barbell deadlift","Barbell overhead press","Close-grip barbell bench press","Barbell curl","Crunch"),"Intermediate",3,8,120),
    Routine("Classic Chest Day","Chest / flat and incline bench",45,listOf("Barbell bench press","Incline dumbbell press","Incline dumbbell chest fly","Dumbbell chest fly","Push-up"),"Intermediate"),
    Routine("Classic Back Day","Back / cable and free weights",45,listOf("Lat pulldown","Barbell bent-over row","Seated cable row","One-arm dumbbell row","Dumbbell shrug"),"Intermediate"),
    Routine("Classic Shoulder Day","Shoulders / dumbbells",35,listOf("Seated dumbbell shoulder press","Dumbbell lateral raise","Bent-over reverse fly","Dumbbell shrug"),"Intermediate"),
    Routine("Classic Arm Day","Biceps / triceps / EZ-bar",35,listOf("EZ-bar curl","Lying EZ-bar triceps extension","Hammer curl","Rope triceps pushdown"),"Intermediate"),
    Routine("Classic Leg Day","Quads / hamstrings / calves",50,listOf("Barbell squat","Romanian deadlift","Leg extension","Lying leg curl","Dumbbell calf raise"),"Intermediate"),
    Routine("Push / Free Weights","Chest / shoulders / triceps",45,listOf("Dumbbell bench press","Incline dumbbell press","Barbell overhead press","Dumbbell lateral raise","Dumbbell overhead triceps extension"),"Intermediate"),
    Routine("Pull / Free Weights","Back / biceps / rear shoulders",45,listOf("Barbell bent-over row","One-arm dumbbell row","Bent-over reverse fly","Barbell curl","Hammer curl"),"Intermediate"),
    Routine("Legs / Free Weights","Quads / glutes / hamstrings",45,listOf("Goblet squat","Dumbbell Romanian deadlift","Dumbbell Bulgarian split squat","Dumbbell reverse lunge","Dumbbell calf raise"),"Intermediate"),
    Routine("Upper / Budget Gym","Chest / back / shoulders / arms",45,listOf("Dumbbell bench press","One-arm dumbbell row","Dumbbell shoulder press","EZ-bar curl","Lying EZ-bar triceps extension"),"Intermediate"),
    Routine("Lower / Budget Gym","Legs / core",45,listOf("Barbell front squat","Romanian deadlift","Dumbbell step-up","Dumbbell calf raise","Crunch"),"Intermediate"),
    Routine("Cable Upper Body","Chest / back / arms",40,listOf("Cable chest fly","Lat pulldown","Seated cable row","Rope triceps pushdown","Cable curl"),"Intermediate"),
    Routine("Smith & Basics","Chest / legs / back",45,listOf("Smith machine squat","Smith machine bench press","Bent-over dumbbell row","Dumbbell calf raise"),"Intermediate"),
    Routine("Glutes & Hamstrings","Posterior chain / bench and weights",40,listOf("Barbell hip thrust","Dumbbell Romanian deadlift","Lying leg curl","Dumbbell reverse lunge"),"Intermediate"),
    Routine("Basic Core","Abdominals / no equipment",15,listOf("Crunch","Reverse crunch","Plank"),setCount=2,repetitions=12,rest=45),
    Routine("Gym Core","Abdominals / cable and bar",20,listOf("Cable crunch","Hanging knee raise","Plank"),"Intermediate",3,10,60),
    Routine("Busy Gym / Dumbbells","Full body / one pair of dumbbells",35,listOf("Goblet squat","Bent-over dumbbell row","Dumbbell shoulder press","Dumbbell Romanian deadlift","Hammer curl"),"Intermediate"),
)

/** Equipment requirements are concrete, so one machine never unlocks all others. */
val GymEquipment = listOf("Dumbbells","Barbell & plates","EZ-bar","Flat bench","Adjustable bench","Decline bench","Bench rack","Squat rack","Cable station","Dual cables","Rope attachment","Ankle strap","Lat pulldown","Low row","Seated row machine","Pull-up bar","Low bar","Dip bars","Preacher bench","Hyperextension bench","Smith machine","Chest press machine","Shoulder press machine","Pec deck","Horizontal leg press","45-degree leg press","Hack squat","Leg extension","Seated leg curl","Lying leg curl","Seated calf machine","Hip abduction machine","Hip adduction machine","Step platform","Landmine anchor","Kettlebell","Ab wheel","Jump rope","Resistance bands","Treadmill","Stationary bike","Rowing machine","Elliptical trainer","Stair climber","Wall","Doorway","Sliders","Reverse pec deck") + "Secure anchor"
val BakalBasicsEquipment = setOf("Dumbbells","Barbell & plates","EZ-bar","Flat bench","Adjustable bench","Bench rack")
val CableBasicsEquipment = BakalBasicsEquipment+setOf("Cable station","Rope attachment","Lat pulldown","Low row")
val AllGymEquipment = GymEquipment.toSet()

fun Exercise.requiredGymEquipment(): Set<String> {
    val base=when(equipment){"Dumbbells"->setOf("Dumbbells");"Barbell"->setOf("Barbell & plates");"EZ-bar"->setOf("EZ-bar");"Cable"->setOf("Cable station");"Smith machine"->setOf("Smith machine");"Pull-up bar"->setOf("Pull-up bar");"Low bar"->setOf("Low bar");"Dip bars"->setOf("Dip bars");"Resistance bands"->setOf("Resistance bands");"Kettlebell"->setOf("Kettlebell");"Ab wheel"->setOf("Ab wheel");"Hyperextension bench"->setOf("Hyperextension bench");"Jump rope"->setOf("Jump rope");else->emptySet()}
    if(custom)return base
    when (name) {
        "Incline push-up", "Bench dip" -> return setOf("Stable raised surface")
        "Wall tibialis raise" -> return setOf("Wall")
    }
    expandedEntry(name)?.let{return it.required}
    if(name=="Lat pulldown")return setOf("Lat pulldown")
    if(name=="Seated cable row")return setOf("Low row")
    if(name=="Cable chest fly")return setOf("Dual cables")

    return base+when(name) {
        "Barbell bench press","Close-grip barbell bench press"->setOf("Flat bench","Bench rack")
        "Dumbbell bench press","Dumbbell chest fly","Lying EZ-bar triceps extension","One-arm dumbbell row","Concentration curl","Dumbbell Bulgarian split squat","Barbell hip thrust","Smith machine bench press"->setOf("Flat bench")
        "Incline dumbbell press","Seated dumbbell shoulder press","Incline dumbbell curl"->setOf("Adjustable bench")
        "Incline barbell bench press"->setOf("Adjustable bench","Bench rack")
        "Decline barbell bench press"->setOf("Decline bench","Bench rack")
        "Barbell squat","Barbell front squat","Barbell overhead press"->setOf("Squat rack")
        "EZ-bar preacher curl"->setOf("Preacher bench")
        "Cable chest fly"->setOf("Dual cables")
        "Cable face pull","Rope triceps pushdown","Cable overhead triceps extension","Cable crunch"->setOf("Rope attachment")
        "Lat pulldown"->setOf("Lat pulldown")
        "Seated cable row"->setOf("Low row")
        "Machine chest press"->setOf("Chest press machine")
        "Pec deck fly"->setOf("Pec deck")
        "Horizontal leg press"->setOf("Horizontal leg press")
        "45-degree leg press"->setOf("45-degree leg press")
        "Leg extension"->setOf("Leg extension")
        "Seated leg curl"->setOf("Seated leg curl")
        "Lying leg curl"->setOf("Lying leg curl")
        "Seated calf raise"->setOf("Seated calf machine")
        "Dumbbell step-up"->setOf("Step platform")
        "Landmine T-bar row"->setOf("Landmine anchor")
        else->emptySet()
    }
}
fun availableGymEquipment(selected: Set<String>): Set<String> {
    val available = if ("Adjustable bench" in selected) selected + "Flat bench" else selected
    return if ("Flat bench" in available || "Step platform" in available) available + "Stable raised surface" else available
}
fun Exercise.searchAliases():String=if(custom)"" else when(name){
    "Incline dumbbell press"->"Upper-chest dumbbell press · incline dumbbell press"
    "Dumbbell bench press"->"Flat dumbbell chest press · dumbbell chest press"
    "Band-assisted pull-up"->"Assisted pull up · band pull-up"
    "Negative pull-up"->"Eccentric pull up · slow lowering"
    "Farmer's carry"->"Farmer walk · farmers walk · loaded carry"
    "Single-arm cable lateral raise"->"Cable side raise · one arm cable raise"
    "Reverse pec deck"->"Rear delt machine · reverse butterfly"
    "Straight-arm cable pulldown"->"Cable pullover · straight arm pulldown"
    "Lying EZ-bar triceps extension"->"Skull crusher · skullcrusher · French press"
    "Dumbbell chest fly"->"Dumbbell flye · flat bench fly"
    "Cable chest fly"->"Cable crossover · cable flye"
    "Pec deck fly"->"Butterfly machine · pec-deck"
    "Barbell bent-over row"->"Barbell row · bent over row"
    "Underhand barbell row"->"Reverse-grip row"
    "Landmine T-bar row"->"T bar row · T-bar row"
    "Dumbbell lateral raise"->"Side raise · side lateral raise"
    "Barbell overhead press"->"Military press · OHP · standing shoulder press"
    "Barbell deadlift"->"Conventional deadlift"
    "Dumbbell Bulgarian split squat"->"Rear-foot-elevated split squat · Bulgarian squat"
    "Rope triceps pushdown"->"Rope pressdown · tricep pushdown"
    "45-degree leg press"->"Sled leg press · inclined leg press"
    "Dumbbell front raise"->"Anterior raise"
    "Bent-over reverse fly"->"Rear-delt fly · reverse flye"
    "Dumbbell overhead triceps extension"->"Seated or standing French press"
    "Bench dip"->"Triceps bench dip · chair dip"
    "Jumping jack"->"Star jump · cardio warm up"
    "Mountain climber"->"Plank knee drive · mountain climbers"
    "Lying leg raise"->"Floor leg raise · flat leg raise"
    "Hanging leg raise"->"Toes to bar · straight leg hang"
    "Bicycle crunch"->"Alternating oblique crunch"
    "Russian twist"->"Seated twist · oblique twist"
    "Superman hold"->"Prone back extension · superman"
    "Forward lunge"->"Front lunge · bodyweight lunge"
    "Dumbbell walking lunge"->"Walking lunges · dumbbell forward lunge"
    "Burpee"->"Squat thrust · full body burpee"
    "Arnold press"->"Dumbbell Arnold press · rotating shoulder press"
    "Dumbbell thruster"->"Squat to press · dumbbell thruster"
    "Resistance band pull-apart"->"Band pull apart · rear delt band"
    "Hack squat"->"Machine hack squat · sled hack squat"
    "Seated machine shoulder press"->"Overhead press machine · shoulder machine"
    "Chest-supported dumbbell row"->"Incline bench row · prone dumbbell row"
    "Close-grip lat pulldown"->"V-bar pulldown · narrow grip pulldown"
    "Barbell good morning"->"Good mornings · barbell hip hinge"
    "Cable hammer curl"->"Rope hammer curl · cable neutral curl"
    "Machine hip abduction"->"Outer thigh machine · seated hip abduction · glute medius"
    "Cable glute kickback"->"Ankle strap cable kickback · cable hip extension · glute kickback"
    "Machine hip adduction"->"Inner thigh machine · seated hip adduction · adductors"
    "Donkey kick"->"Quadruped glute kickback · donkey kicks · glute kickback"
    "Fire hydrant"->"Quadruped hip abduction · fire hydrants · outer glute lift"
    "Lateral band walk"->"Mini band side walk · monster walk · banded glute walk"
    "Back extension"->"Hyperextension · 45-degree back extension · Roman chair"
    "Seated machine row"->"Chest-supported machine row · plate or pin row machine"
    "Ab wheel rollout"->"Ab roller · wheel rollout · core rollout"
    "Cable Pallof press"->"Pallof press · cable anti-rotation press"
    "Resistance band Pallof press"->"Pallof press · band anti-rotation press"
    "Sit-up"->"Ab sit-up · situp · floor sit-up"
    "Flutter kicks"->"Flutter kick · scissor kicks · supine leg flutter"
    "Kettlebell swing"->"KB swing · Russian kettlebell swing · hip hinge conditioning"
    "Jump rope"->"Skipping rope · rope skipping · conditioning jumps"
    "High knees"->"Running high knees · high knee march · conditioning"
    else->""
}
fun Exercise.matchesSearch(query:String):Boolean {
    val words=query.trim().lowercase().split(Regex("\\s+")).filter{it.isNotBlank()}.map{when(it){"inclined"->"incline";"dumbel","dumbell"->"dumbbell";"prest"->"press";"situps"->"sit-up";"ketlebell"->"kettlebell";else->it}}
    val text=(name+" "+searchAliases()).lowercase().replace('-',' ')
    return words.all{text.contains(it.replace('-',' '))}
}
fun Exercise.unilateral() = !custom && name in setOf("One-arm dumbbell row","Concentration curl","Dumbbell triceps kickback","Dumbbell reverse lunge","Reverse lunge","Forward lunge","Dumbbell walking lunge","Dumbbell Bulgarian split squat","Dumbbell step-up","Bodyweight split squat","Single-leg glute bridge","Single-arm cable lateral raise","Side plank","Dead bug","Bird dog","Ankle rocks","Half-kneeling hip flexor stretch","Standing calf stretch","Doorway chest stretch","Alternating knee hug","Standing leg swing","Lateral lunge","Single-leg calf raise","Standing quadriceps stretch","Cable glute kickback","Donkey kick","Fire hydrant","Lateral band walk","Cable Pallof press","Resistance band Pallof press","Glute bridge march","Cossack squat","Single-leg Romanian deadlift","Plank reach","Side plank hip dips","Single-leg leg press","Archer push-up","Pistol squat")
fun Exercise.loadNote()=when {
    equipment=="Dumbbells"&&name !in setOf("Goblet squat","Dumbbell overhead triceps extension")->"Log the load of one dumbbell."
    equipment in setOf("Barbell","EZ-bar")->"Log total load including the bar."
    equipment=="Smith machine"->"Log using your gym's Smith-bar convention; bar resistance varies."
    equipment=="Kettlebell"->"Log the weight of the kettlebell."
    name=="Back extension"->"Optional: hold a light weight plate or dumbbell across your chest once bodyweight reps stay controlled."
    equipment in setOf("Cable","Machine")->"Log the displayed machine load; compare progress on the same machine."
    else->""
}
