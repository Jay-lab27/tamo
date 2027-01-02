package com.example.tamo.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.relocation.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingPage(screen: Screen,s: PrototypeState,n: Navigator,scroll:ScrollState) {
    when(screen.route) {
        Route.Progressions -> {
            Heading("Build the movement.","Practice at a level you can control. Progress by quality and comfort, not a fixed deadline.")
            ProgressionPaths.forEach{path->
                val availableCount = path.movements.count { mName ->
                    s.exercises.find { it.name == mName }?.matches(s.trainingMode, s.homeGear, s.trainingEquipment()) == true
                }
                Disclosure("${path.name} · $availableCount/${path.movements.size} ready", path.detail) {
                    path.movements.forEachIndexed{idx, name->
                        val e=s.exercises.find{it.name==name}
                        val ready = e?.matches(s.trainingMode, s.homeGear, s.trainingEquipment()) == true
                        val sub = if (e == null) "Unavailable" else if (ready) "Ready · ${e.equipmentLabel()}" else "Needs ${e.equipmentLabel()}"
                        CompactRow("0${idx + 1} · ${e?.displayName() ?: name}", sub, "play", divider = idx < path.movements.lastIndex){n.go(Route.Exercise,name)}
                    }
                }
            }
        }
        Route.Templates -> {
            Heading("Find a workout","Compare time, difficulty, and equipment.")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Secondary("+ Create workout", Modifier.weight(1f)) { s.editRoutine(null); n.go(Route.RoutineEdit) }
                Secondary("Workout planner", Modifier.weight(1f)) { n.go(Route.Planner) }
            }
            TrainingModeSelector(s, compact = true)
            var search by remember {mutableStateOf("")};var muscle by remember {mutableStateOf("All")};var equipment by remember {mutableStateOf("All equipment")};var difficulty by remember {mutableStateOf("All levels")}
            var durationBucket by remember {mutableStateOf("All")};var maxMinutesText by remember {mutableStateOf("")}
            var purpose by remember{mutableStateOf(screen.arg.ifBlank{"All"})}
            var onlyHomeGear by remember(s.trainingMode, s.homeGear){mutableStateOf(false)}
            var showFilterSheet by remember{mutableStateOf(false)}
            Field("Search workouts",search){search=it}
            ChipStrip(listOf("All","Popular","PPL","Push","Pull","Legs","Upper","Lower","Full Body","Core","Conditioning","Glutes","Arms","Warm-up","Cooldown"),muscle){muscle=it}
            val eligibleEquip=remember(s.trainingMode, s.homeGear, s.trainingEquipment().toList()){listOf("All equipment")+s.exercises.filter{it.matches(s.trainingMode,s.homeGear,s.trainingEquipment())}.map{it.equipment}.distinct()}
            val activeEquipment=if(equipment in eligibleEquip)equipment else "All equipment"
            val maxMinutes=maxMinutesText.toIntOrNull()?.coerceIn(1,180)
            val durationRange=when(durationBucket){"1–15 min"->1..15;"16–45 min"->16..45;"46–90 min"->46..90;"91–180 min"->91..180;else->null}
            val activeFilters=listOf(purpose!="All",activeEquipment!="All equipment",difficulty!="All levels",durationBucket!="All",maxMinutes!=null).count{it}
            val filterLabel=when{activeFilters==1&&purpose!="All"->"Filters · $purpose";activeFilters==1&&durationBucket!="All"->"Filters · $durationBucket";activeFilters==1&&maxMinutes!=null->"Filters · ≤${maxMinutes}m";activeFilters>0->"Filters · $activeFilters";else->"Filters"}
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                ChipPill(filterLabel, activeFilters>0){showFilterSheet=true}
                if(s.trainingMode==TrainingMode.Home && s.homeGear!="No equipment") {
                    ChipPill("Only ${s.homeGear}", onlyHomeGear){onlyHomeGear=!onlyHomeGear}
                }
                if(search.isNotBlank()||muscle!="All"||activeFilters>0||onlyHomeGear) {
                    TextButton(onClick={search="";muscle="All";purpose="All";equipment="All equipment";difficulty="All levels";durationBucket="All";maxMinutesText="";onlyHomeGear=false},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=10.dp)){Text("Reset",fontSize=12.sp)}
                }
            }
            val allRoutines=remember(s.routines.toList()){(s.routines+DemoRoutines).distinctBy{it.name}}
            val found=filterRoutines(allRoutines,s.exercises,s.trainingMode,s.homeGear,s.trainingEquipment(),search,purpose,muscle,activeEquipment,difficulty,onlyHomeGear,durationRange,maxMinutes)
            if (showFilterSheet) {
                ModalBottomSheet(onDismissRequest = { showFilterSheet = false }, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Heading("Filter workouts")
                        Kicker("DURATION · 1–180 MIN")
                        ChipStrip(listOf("All","1–15 min","16–45 min","46–90 min","91–180 min"),durationBucket){durationBucket=it}
                        Field("Up to max minutes (1–180)",maxMinutesText, keyboardType = KeyboardType.Number){maxMinutesText=it.filter(Char::isDigit).take(3)}
                        Kicker("ROLE")
                        Chips(listOf("All","Strength","Warm-up","Cooldown"),purpose){purpose=it}
                        Kicker("EQUIPMENT")
                        ChipStrip(eligibleEquip,activeEquipment){equipment=it}
                        Kicker("DIFFICULTY")
                        Chips(listOf("All levels","Beginner","Intermediate","Advanced"),difficulty){difficulty=it}
                        Primary("Show ${found.size} ${if(found.size==1)"workout" else "workouts"}", signal = true) { showFilterSheet = false }
                    }
                }
            }
            val allWithMissing=if(s.trainingMode==TrainingMode.Calisthenics || activeEquipment!="All equipment") emptyList() else filterRoutines(allRoutines,s.exercises,s.trainingMode,s.homeGear,s.trainingEquipment(),search,purpose,muscle,activeEquipment,difficulty,onlyHomeGear,durationRange,maxMinutes,includeMissingEquipment=true)
            val exactNames=found.mapTo(mutableSetOf()){it.name}
            val adaptable=allWithMissing.filter{it.name !in exactNames}
            Kicker("${found.size} ${if(found.size==1)"WORKOUT" else "WORKOUTS"}")
            if(found.isEmpty() && adaptable.isEmpty())Empty("No matching workouts","Try another duration, equipment, or category.","Clear filters"){search="";muscle="All";purpose="All";equipment="All equipment";difficulty="All levels";durationBucket="All";maxMinutesText="";onlyHomeGear=false}
            else if(found.isEmpty())Text("No exact match for your current equipment. Open any workout below and swap missing exercises.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            found.forEach{r->RoutineRow(r,if(r.isPopular()&&muscle!="Popular")"POPULAR" else ""){n.go(Route.Routine,r.name)}}
            if(adaptable.isNotEmpty()) {
                Section("Can adapt for your setup (${adaptable.size})")
                Text("Missing a machine or gear at your gym? Open any workout and swap those exercises.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                adaptable.forEach{r->
                    val missingCount=r.exercises.count{name->s.exercises.find{it.name==name}?.matches(s.trainingMode,s.homeGear,s.trainingEquipment())==false}
                    val note="SWAP $missingCount TO FIT" + if(r.isPopular())" · POPULAR" else ""
                    RoutineRow(r,note){n.go(Route.Routine,r.name)}
                }
            }
        }
        Route.Routine -> {
            val allRoutines=(s.routines+DemoRoutines).distinctBy{it.name}
            val r=allRoutines.find{it.name==screen.arg}?:routine(screen.arg)
            val missingExercises=r.exercises.mapNotNull{name->s.exercises.find{it.name==name}}.filter{!it.matches(s.trainingMode,s.homeGear,s.trainingEquipment())}
            val missingGear=if(s.trainingMode!=TrainingMode.Calisthenics)r.exercises.flatMap{name->s.exercises.find{it.name==name}?.requiredGymEquipment().orEmpty()}.toSet()-(if(s.trainingMode==TrainingMode.Gym)availableGymEquipment(s.trainingEquipment()) else homeEquipment(s.homeGear)) else emptySet()
            var swapIndex by remember(r.name){mutableIntStateOf(-1)}
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Kicker(r.effectiveDifficulty() + if(r.isPopular())" · POPULAR" else "",red=true);Heading(r.name,r.focus)
            }
            StatPair("${r.minutes} min","DURATION","${r.exercises.size}","EXERCISES")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Kicker("EQUIPMENT");Text(r.exercises.mapNotNull{name->s.exercises.find{it.name==name}?.equipmentLabel()}.distinct().joinToString(" / "))
            }
            if(missingExercises.isNotEmpty()) {
                Panel {
                    Kicker("MISSING FROM YOUR SETUP",red=true)
                    Text("${missingExercises.joinToString{it.displayName()}}${if(missingGear.isNotEmpty())" (needs ${missingGear.joinToString()})" else ""}. Swap individual movements below or auto-swap missing ones.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Primary("Auto-swap missing exercises",signal=true) {
                        val (updated,swaps)=s.autoSwapMissingExercises(r)
                        swapIndex=-1
                        if(swaps.isNotEmpty())n.notify("Swapped ${swaps.size}: ${swaps.joinToString{ "${it.first} → ${it.second}" }}")
                        else n.notify("No automatic match found; tap Swap on an exercise.")
                    }
                }
            }
            Primary("Start workout now",signal=true,enabled=missingExercises.isEmpty()){
                val begin={s.startWorkout(r);n.go(Route.Workout)}
                if(s.workoutActive&&!s.workoutSaved)n.confirm("Replace unfinished workout?","Your current unsaved session will be removed.","Replace",begin) else begin()
            }
            Secondary("Prepare & warm up",enabled=missingExercises.isEmpty()){n.go(Route.WorkoutPrep,r.name)}
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Secondary("Edit",Modifier.weight(1f)){s.editRoutine(r);n.go(Route.RoutineEdit,r.name)}
                Secondary("Duplicate",Modifier.weight(1f)){
                    val base = "${r.name} copy"
                    var candidate = base
                    var suffix = 2
                    val taken = (s.routines + DemoRoutines).map { it.name.lowercase() }.toSet()
                    while (candidate.lowercase() in taken) { candidate = "$base $suffix"; suffix++ }
                    val copy = r.copy(name = candidate, template = false)
                    s.routines.add(0, copy)
                    s.editRoutine(copy)
                    n.notify("Duplicated as $candidate")
                    n.go(Route.RoutineEdit, copy.name)
                }
            }
            if(s.routines.any{it.name==r.name} && DemoRoutines.any{it.name==r.name}) {
                TextButton(onClick={s.resetRoutineToDefault(r.name);swapIndex=-1;n.notify("Restored default exercises")},modifier=Modifier.heightIn(min=48.dp)) {
                    Text("Reset to original template",fontSize=12.sp)
                }
            }
            val routineExercises = r.exercises.mapNotNull { name -> s.exercises.find { it.name == name } }
            val routineMapping = remember(r.exercises, s.exercises.size) { routineAnatomyMapping(routineExercises) }
            val routineFemale = remember(s.gender, s.exerciseAthlete) {
                s.exerciseAthlete == ExerciseAthleteVariant.Female || s.gender.equals("Female", ignoreCase = true)
            }
            var showRoutineMap by remember(r.name) { mutableStateOf(false) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(TileShape)
                    .background(Color(0xFF0E0F13))
                    .border(1.dp, Color.White.copy(alpha = 0.13f), TileShape)
                    .clickable { showRoutineMap = !showRoutineMap }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    AnatomicalSilhouetteStripPreview(routineFemale, routineMapping)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("MUSCLE COVERAGE", fontFamily = LocalTamoType.current.mono, fontSize = 9.5.sp, letterSpacing = 1.sp, color = signalInk(), fontWeight = FontWeight.Bold)
                    Text(
                        routineMapping.primaryLabel.ifBlank { r.focus },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    if (showRoutineMap) "Hide ▲" else "Inspect ▼",
                    fontFamily = LocalTamoType.current.mono,
                    fontSize = 10.sp,
                    color = Color(0xFFA0A0AA)
                )
            }
            AnimatedVisibility(visible = showRoutineMap) {
                ExerciseTargetAnatomyCard(
                    title = "ROUTINE MUSCLE COVERAGE",
                    mapping = routineMapping,
                    female = routineFemale,
                    onSelectBuild = { picked -> s.flexAnatomyBuild = picked.id },
                    onInspectRegion = { reg ->
                        val arg = when (reg) {
                            FlexMuscleRegion.Abs -> "Core"
                            FlexMuscleRegion.Quadriceps -> "Quads"
                            FlexMuscleRegion.Arms -> "Biceps"
                            else -> reg.title
                        }
                        n.go(Route.MuscleDetail, arg)
                    }
                )
            }
            Section("The session")
            r.exercises.forEachIndexed{i,name->
                val e=s.exercises.find{it.name==name}
                val p=e?.let{r.prescription(it)}
                val available=e?.matches(s.trainingMode,s.homeGear,s.trainingEquipment())!=false
                Panel {
                    Row(Modifier.fillMaxWidth().clickable{n.go(Route.Exercise,name)},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        if(e!=null) ExerciseThumbnail(e,Modifier.size(48.dp))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                            Text("${i+1}. ${e?.displayName()?:name}",fontWeight=FontWeight.SemiBold,fontSize=15.sp)
                            Text("${p?.sets?:r.setCount} sets × ${p?.reps?:r.repetitions} ${if(p?.timed==true)"seconds" else "reps"} · ${p?.rest?:r.rest} sec rest",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            if(!available)Text("Not in current equipment setup — tap Swap",fontSize=11.sp,color=MaterialTheme.colorScheme.error)
                        }
                        TextButton(onClick={swapIndex=if(swapIndex==i)-1 else i},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=10.dp)){Text(if(swapIndex==i)"Close" else "Swap",fontSize=12.sp)}
                    }
                    if(swapIndex==i && e!=null) {
                        ExerciseSwapSheet(
                            currentExercise=e,
                            s=s,
                            excludeNames=r.exercises.toSet(),
                            onSwap={alt->s.replaceRoutineExercise(r,i,alt.name);swapIndex=-1;n.notify("Swapped ${e.displayName()} → ${alt.displayName()}")},
                            onBrowseAll={swapIndex=-1;n.go(Route.Library,"swap-routine:$i|${r.name}")},
                            onClose={swapIndex=-1}
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Secondary("+ Add exercise", Modifier.weight(1f)) { n.go(Route.Library, "add-routine:${r.name}") }
                Secondary("Schedule plan", Modifier.weight(1f)) { n.go(Route.PlanEdit, "routine:${r.name}") }
            }
        }
        Route.RoutineEdit -> {
            val originalRoutine = remember(screen.arg) { (s.routines + DemoRoutines).find { it.name == screen.arg } }
            val draft = s.routineDraft
            val targetMapSnapshot = draft.exerciseTargets.toMap()
            val setCountsSnapshot = draft.exerciseSetCounts.toMap()
            val restSnapshot = draft.exerciseRest.toMap()
            val hasChanges = remember(s.routineName, s.routineExercises.toList(), draft.sets, draft.reps, draft.rest, draft.duration, targetMapSnapshot, setCountsSnapshot, restSnapshot) {
                if (originalRoutine == null) s.routineExercises.isNotEmpty() || s.routineName != "My routine" ||
                    draft.sets != "3" || draft.reps != "10" || draft.rest != "90" || draft.duration != "35" ||
                    targetMapSnapshot.isNotEmpty() || setCountsSnapshot.isNotEmpty() || restSnapshot.isNotEmpty()
                else s.routineName != originalRoutine.name || s.routineExercises.toList() != originalRoutine.exercises ||
                    draft.sets != originalRoutine.setCount.toString() || draft.reps != originalRoutine.repetitions.toString() ||
                    draft.rest != originalRoutine.rest.toString() || draft.duration != originalRoutine.minutes.toString() ||
                    targetMapSnapshot != originalRoutine.exerciseTargets.mapValues { it.value.toString() } ||
                    setCountsSnapshot != originalRoutine.exerciseSetCounts.mapValues { it.value.toString() } ||
                    restSnapshot != originalRoutine.exerciseRest.mapValues { it.value.toString() }
            }
            DisposableEffect(hasChanges) {
                n.backGuard = if (hasChanges) {
                    {
                        n.confirm("Discard routine edits?", "Your unsaved changes to this routine will be lost.", "Discard") { n.forceBack() }
                        true
                    }
                } else null
                onDispose { n.backGuard = null }
            }
            Heading(if(screen.arg.isBlank())"Build your routine." else "Make it your own.")
            Field("Routine name",s.routineName){s.routineName=it}
            val duplicate=s.routines.any{it.name.equals(s.routineName.trim(),true)&&it.name!=screen.arg}
            if(duplicate)Text("Choose a different routine name.",color=MaterialTheme.colorScheme.error)
            val durationMinutes=draft.duration.toIntOrNull()?.takeIf{it in 1..180}
            val sets = draft.sets.toIntOrNull()?.takeIf { it in 1..20 }
            val reps = draft.reps.toIntOrNull()?.takeIf { it in 1..100 }
            val rest = draft.rest.toIntOrNull()?.takeIf { it in 0..600 }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Field("Sets (1–20)",draft.sets,Modifier.weight(1f), keyboardType = KeyboardType.Number, isError = sets == null){draft.sets=it.filter(Char::isDigit).take(2)}
                Field("Reps (1–100)",draft.reps,Modifier.weight(1f), keyboardType = KeyboardType.Number, isError = reps == null){draft.reps=it.filter(Char::isDigit).take(3)}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Field("Rest · sec",draft.rest,Modifier.weight(1f), keyboardType = KeyboardType.Number, isError = rest == null){draft.rest=it.filter(Char::isDigit).take(3)}
                Field("Duration · min",draft.duration,Modifier.weight(1f), keyboardType = KeyboardType.Number, isError = durationMinutes == null){draft.duration=it.filter(Char::isDigit).take(3)}
            }
            if (sets == null || reps == null || rest == null) {
                Text("Use 1–20 sets, 1–100 reps and 0–600 seconds of rest.",fontSize=12.sp,color=MaterialTheme.colorScheme.error)
            }
            if(durationMinutes==null)Text("Enter a workout duration between 1 and 180 minutes.",fontSize=12.sp,color=MaterialTheme.colorScheme.error)
            Section("Exercises (${s.routineExercises.size})","Add"){n.go(Route.Library,"routine")}
            if(s.routineExercises.isEmpty())Empty("Build your sequence","Add an exercise to get started.","Add exercise"){n.go(Route.Library,"routine")}
            var swapEditIndex by remember(screen.arg){mutableIntStateOf(-1)}
            s.routineExercises.toList().forEachIndexed{i,name->
                val e=s.exercises.find{it.name==name}
                Panel {
                    Text("${i+1}. ${e?.displayName()?:name}",fontWeight=FontWeight.SemiBold)
                    val timed = e?.tracking()?.timed() == true
                    val target = draft.exerciseTargets[name].orEmpty()
                    val customSets = draft.exerciseSetCounts[name].orEmpty()
                    val customRest = draft.exerciseRest[name].orEmpty()
                    val defaultTarget = if (timed) e?.reps.orEmpty() else draft.reps
                    val effectiveSets = customSets.ifBlank { draft.sets }
                    val effectiveRest = customRest.ifBlank { draft.rest }
                    Text("$effectiveSets sets · ${target.ifBlank { defaultTarget }} ${if(timed) "sec" else "reps"} · $effectiveRest sec rest",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field("Sets", customSets, Modifier.weight(1f), keyboardType = KeyboardType.Number) { value ->
                            val digits = value.filter(Char::isDigit).take(2)
                            if (digits.isEmpty()) draft.exerciseSetCounts.remove(name) else draft.exerciseSetCounts[name] = digits
                        }
                        Field(if (timed) "Sec" else "Reps", target, Modifier.weight(1f), keyboardType = KeyboardType.Number) { value ->
                            val digits = value.filter(Char::isDigit).take(if(timed) 4 else 3)
                            if (digits.isEmpty()) draft.exerciseTargets.remove(name) else draft.exerciseTargets[name] = digits
                        }
                        Field("Rest (s)", customRest, Modifier.weight(1f), keyboardType = KeyboardType.Number) { value ->
                            val digits = value.filter(Char::isDigit).take(3)
                            if (digits.isEmpty()) draft.exerciseRest.remove(name) else draft.exerciseRest[name] = digits
                        }
                    }
                    if (target.isBlank() && customSets.isBlank() && customRest.isBlank()) {
                        Text("Blank fields inherit routine defaults (${draft.sets} × $defaultTarget · ${draft.rest}s rest)",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (i > 0) TextButton(onClick={s.routineExercises.removeAt(i);s.routineExercises.add(i-1,name);swapEditIndex=-1},modifier=Modifier.heightIn(min=48.dp)){Text("Move up")}
                        if (i < s.routineExercises.lastIndex) TextButton(onClick={s.routineExercises.removeAt(i);s.routineExercises.add(i+1,name);swapEditIndex=-1},modifier=Modifier.heightIn(min=48.dp)){Text("Move down")}
                        TextButton(onClick={swapEditIndex=if(swapEditIndex==i)-1 else i},modifier=Modifier.heightIn(min=48.dp)){Text(if(swapEditIndex==i)"Close" else "Swap")}
                        TextButton(onClick={
                            n.confirm("Remove ${e?.displayName() ?: name}?","This removes it from this routine.","Remove"){
                                s.routineExercises.removeAt(i)
                                draft.exerciseTargets.remove(name)
                                draft.exerciseSetCounts.remove(name)
                                draft.exerciseRest.remove(name)
                                swapEditIndex=-1
                            }
                        },modifier=Modifier.heightIn(min=48.dp)){Text("Remove", color = MaterialTheme.colorScheme.error)}
                    }
                    if(swapEditIndex==i && e!=null) {
                        ExerciseSwapSheet(
                            currentExercise=e,
                            s=s,
                            excludeNames=s.routineExercises.toSet(),
                            onSwap={alt->s.routineExercises[i]=alt.name;swapEditIndex=-1;n.notify("Swapped to ${alt.displayName()}")},
                            onBrowseAll={swapEditIndex=-1;n.go(Route.Library,"swap-edit:$i")},
                            onClose={swapEditIndex=-1}
                        )
                    }
                }
            }
            Secondary("Add exercise"){n.go(Route.Library,"routine")}
            val targets = draft.exerciseTargets.filterKeys { it in s.routineExercises }
            val setCounts = draft.exerciseSetCounts.filterKeys { it in s.routineExercises }
            val rests = draft.exerciseRest.filterKeys { it in s.routineExercises }
            val targetsValid = targets.all { (name, value) ->
                val timed = s.exercises.find { it.name == name }?.tracking()?.timed() == true
                value.toIntOrNull()?.let { it in 1..(if(timed) 3600 else 100) } == true
            }
            val overridesValid = setCounts.values.all { it.toIntOrNull()?.let { v -> v in 1..20 } == true } &&
                rests.values.all { it.toIntOrNull()?.let { v -> v in 0..600 } == true }
            if (!targetsValid || !overridesValid) Text("Use 1–20 sets, 1–100 reps (or 1–3600s), and 0–600s rest for exercise overrides.",color=MaterialTheme.colorScheme.error,fontSize=12.sp)
            Primary("Save routine",signal=true,enabled=!duplicate&&s.routineName.isNotBlank()&&s.routineExercises.isNotEmpty()&&durationMinutes!=null&&sets!=null&&reps!=null&&rest!=null&&targetsValid&&overridesValid) {
                if (durationMinutes != null && sets != null && reps != null && rest != null && targetsValid && overridesValid) {
                    val routine = Routine(s.routineName.trim(),"Your custom session",durationMinutes,s.routineExercises.distinct(),s.experience,
                        sets,reps,rest,
                        exerciseTargets=targets.mapValues { it.value.toInt() },
                        exerciseSetCounts=setCounts.mapValues { it.value.toInt() },
                        exerciseRest=rests.mapValues { it.value.toInt() })
                    val index = s.routines.indexOfFirst { it.name == screen.arg }
                    if (index < 0) s.routines.add(routine) else s.routines[index] = routine
                    s.evaluateAchievements(routine.name)
                    n.backGuard = null
                    n.forceBack()
                    n.notify("Routine saved")
                }
            }
        }
        Route.Library -> {
            val swapEditIdx=screen.arg.removePrefix("swap-edit:").takeIf{screen.arg.startsWith("swap-edit:")}?.toIntOrNull()
            val swapWorkoutIdx=screen.arg.removePrefix("swap-workout:").takeIf{screen.arg.startsWith("swap-workout:")}?.toIntOrNull()
            val swapPrepIdx=screen.arg.removePrefix("swap-prep:").takeIf{screen.arg.startsWith("swap-prep:")}?.toIntOrNull()
            val swapRoutineParts=if(screen.arg.startsWith("swap-routine:")) screen.arg.removePrefix("swap-routine:").split("|",limit=2) else emptyList()
            val swapRoutineIdx=swapRoutineParts.getOrNull(0)?.toIntOrNull()
            val swapRoutineObj=swapRoutineParts.getOrNull(1)?.let{rName->(s.routines+DemoRoutines).find{it.name==rName}}
            val addRoutineObj=if(screen.arg.startsWith("add-routine:")) {
                val rName = screen.arg.removePrefix("add-routine:")
                (s.routines+DemoRoutines).find{it.name==rName}
            } else null
            val isPrepAdd = screen.arg == "prep"
            val isSwapMode=swapEditIdx!=null || swapWorkoutIdx!=null || swapPrepIdx!=null || (swapRoutineIdx!=null && swapRoutineObj!=null)
            val swapTargetName=when {
                swapEditIdx!=null -> s.routineExercises.getOrNull(swapEditIdx)
                swapWorkoutIdx!=null -> s.workoutExercises.getOrNull(swapWorkoutIdx)
                swapPrepIdx!=null -> n.prepExerciseOrder?.getOrNull(swapPrepIdx)
                swapRoutineIdx!=null && swapRoutineObj!=null -> swapRoutineObj.exercises.getOrNull(swapRoutineIdx)
                else -> null
            }
            val swapTarget=swapTargetName?.let{tName->s.exercises.find{it.name==tName}}
            val libCats=listOf("All","Chest","Back","Legs","Shoulders","Arms","Core","Full Body / Conditioning","Mobility & Yoga","Pilates")
            Heading(if(isSwapMode)"Swap an exercise" else if(screen.arg.isBlank())"Exercise library" else "Add an exercise")
            if(swapTarget!=null)Text("Replacing ${swapTarget.displayName()} (${swapTarget.equipmentLabel()}).",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            TrainingModeSelector(s, compact = true)
            var search by remember {mutableStateOf("")};var muscle by remember(screen.arg){mutableStateOf(swapTarget?.muscle?.takeIf{it in libCats} ?: "All")};var equipment by remember {mutableStateOf("All equipment")};var difficulty by remember {mutableStateOf("All levels")};var fav by remember {mutableStateOf(false)}
            var purpose by remember{mutableStateOf("All")}
            var onlyHomeGear by remember(s.trainingMode, s.homeGear){mutableStateOf(false)}
            Field("Search exercises",search){search=it}
            when {
                screen.arg == "routine" -> Primary("Done adding (${s.routineExercises.size})", signal = true) { n.back() }
                screen.arg == "workout" -> Primary("Return to workout", signal = true) { n.back() }
                isPrepAdd -> Primary("Done adding (${n.prepExerciseOrder?.size ?: 0})", signal = true) { n.back() }
                addRoutineObj != null -> Primary("Done adding (${addRoutineObj.exercises.size})", signal = true) { n.back() }
            }
            ChipStrip(libCats,muscle){muscle=it}
            val eligibleEquip=remember(s.trainingMode, s.homeGear, s.trainingEquipment().toList()){listOf("All equipment")+s.exercises.filter{it.matches(s.trainingMode,s.homeGear,s.trainingEquipment())}.map{it.equipment}.distinct()}
            val activeEquipment=if(equipment in eligibleEquip)equipment else "All equipment"
            var showFilterSheet by remember{mutableStateOf(false)}
            val activeFilters=listOf(purpose!="All",activeEquipment!="All equipment",difficulty!="All levels",fav).count{it}
            val filterLabel=if(activeFilters>0)"Filters · $activeFilters" else "Filters"
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                ChipPill(filterLabel, activeFilters>0){showFilterSheet=true}
                if(s.trainingMode==TrainingMode.Home && s.homeGear!="No equipment") {
                    ChipPill("Only ${s.homeGear}", onlyHomeGear){onlyHomeGear=!onlyHomeGear}
                }
                if(search.isNotBlank()||muscle!="All"||activeFilters>0||onlyHomeGear) {
                    TextButton(onClick={search="";muscle="All";purpose="All";equipment="All equipment";difficulty="All levels";fav=false;onlyHomeGear=false},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=10.dp)){Text("Reset",fontSize=12.sp)}
                }
            }
            val found=filterExercises(s.exercises,s.trainingMode,s.homeGear,s.trainingEquipment(),search,purpose,muscle,activeEquipment,difficulty,s.favorites.toSet(),fav,onlyHomeGear)
                .let{list->if(swapTarget==null) list else list.filter{it.name!=swapTarget.name}}
            if (showFilterSheet) {
                ModalBottomSheet(onDismissRequest = { showFilterSheet = false }, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Heading("Filter movements")
                        Kicker("ROLE")
                        Chips(listOf("All","Strength","Warm-up","Cooldown"),purpose){purpose=it}
                        Kicker("EQUIPMENT")
                        ChipStrip(eligibleEquip,activeEquipment){equipment=it}
                        Kicker("DIFFICULTY")
                        Chips(listOf("All levels","Beginner","Intermediate"),difficulty){difficulty=it}
                        ToggleRow("Favorites only",fav){fav=it}
                        Primary("Show ${found.size} ${if(found.size==1)"movement" else "movements"}", signal = true) { showFilterSheet = false }
                    }
                }
            }
            var page by remember(search,muscle,activeEquipment,difficulty,fav,purpose,onlyHomeGear,s.trainingMode,s.homeGear,s.trainingEquipment().toList()){mutableIntStateOf(0)}
            val pageCount=((found.size+19)/20).coerceAtLeast(1)
            val shownPage=page.coerceIn(0,pageCount-1)
            val resultsStart=remember{BringIntoViewRequester()};val pagingScope=rememberCoroutineScope()
            Kicker("${found.size} ${if(found.size==1)"MOVEMENT" else "MOVEMENTS"}",Modifier.bringIntoViewRequester(resultsStart))
            if(found.isEmpty()) {
                Empty("No matching movements","Try another name or create your own movement.","Clear filters"){search="";muscle="All";purpose="All";equipment="All equipment";difficulty="All levels";fav=false;onlyHomeGear=false}
            }
            found.drop(shownPage*20).take(20).forEach{e->
                val actionLabel = when {
                    isSwapMode -> "Swap"
                    screen.arg.isBlank() -> "How to"
                    screen.arg == "routine" && e.name in s.routineExercises -> "Added ✓"
                    screen.arg == "workout" && e.name in s.workoutExercises -> "Added ✓"
                    isPrepAdd && e.name in n.prepExerciseOrder.orEmpty() -> "Added ✓"
                    addRoutineObj != null && e.name in addRoutineObj.exercises -> "Added ✓"
                    else -> "Add"
                }
                ExerciseLibraryRow(e, actionLabel, onPreview={n.go(Route.Exercise,e.name)}){
                when {
                    swapEditIdx!=null && swapEditIdx in s.routineExercises.indices -> {s.routineExercises[swapEditIdx]=e.name;n.notify("Swapped to ${e.displayName()}");n.back()}
                    swapWorkoutIdx!=null -> {
                        if(s.swapWorkoutExercise(swapWorkoutIdx,e.name)){n.notify("Swapped to ${e.displayName()}");n.back()}
                        else n.notify("${e.displayName()} is already in this session")
                    }
                    swapPrepIdx!=null -> n.prepExerciseOrder?.let { order ->
                        if(e.name in order)n.notify("${e.displayName()} is already in this session")
                        else if(swapPrepIdx in order.indices) {
                            n.prepExerciseOrder=order.toMutableList().apply{this[swapPrepIdx]=e.name}
                            n.notify("Swapped to ${e.displayName()}")
                            n.back()
                        }
                    }
                    swapRoutineIdx!=null && swapRoutineObj!=null -> {s.replaceRoutineExercise(swapRoutineObj,swapRoutineIdx,e.name);n.notify("Swapped to ${e.displayName()}");n.back()}
                    screen.arg=="routine" -> {
                        if(e.name in s.routineExercises){s.routineExercises.remove(e.name);n.notify("Removed ${e.displayName()}")}
                        else {s.routineExercises.add(e.name);n.notify("Added ${e.displayName()}")}
                    }
                    isPrepAdd -> {
                        val current = n.prepExerciseOrder.orEmpty()
                        if (e.name in current) {
                            if (current.size <= 1) n.notify("Keep at least 1 exercise in the workout")
                            else {
                                n.prepExerciseOrder = current - e.name
                                n.notify("Removed ${e.displayName()}")
                            }
                        } else {
                            n.prepExerciseOrder = current + e.name
                            n.notify("Added ${e.displayName()}")
                        }
                    }
                    addRoutineObj != null -> {
                        val toggled = s.toggleRoutineExercise(addRoutineObj, e.name)
                        if (toggled == null) n.notify("Keep at least 1 exercise in this template")
                        else n.notify("${if (toggled.second) "Added" else "Removed"} ${e.displayName()}")
                    }
                    screen.arg=="workout" -> {
                        if (s.addWorkoutExercise(e.name)) {
                            n.pendingWorkoutExercise = e.name
                            n.notify("Added ${e.displayName()} · add more or return to workout")
                        } else n.notify("${e.displayName()} is already in this session or the session has ended")
                    }
                    else -> n.go(Route.Exercise,e.name)
                }
            }}
            if(pageCount>1) {
                Kicker("PAGE ${shownPage+1} OF $pageCount")
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Secondary("Previous page",Modifier.weight(1f),enabled=shownPage>0){page=shownPage-1;pagingScope.launch{resultsStart.bringIntoView()}}
                    Secondary("Next page",Modifier.weight(1f),enabled=shownPage<pageCount-1){page=shownPage+1;pagingScope.launch{resultsStart.bringIntoView()}}
                }
            }
            when {
                screen.arg == "routine" -> Primary("Done adding (${s.routineExercises.size})", signal = true) { n.back() }
                isPrepAdd -> Primary("Done adding (${n.prepExerciseOrder?.size ?: 0})", signal = true) { n.back() }
                addRoutineObj != null -> Primary("Done adding (${addRoutineObj.exercises.size})", signal = true) { n.back() }
            }
            if (screen.arg == "workout") {
                Primary("Return to workout", signal = true) { n.back() }
            }
            Secondary("Create custom exercise"){n.go(Route.CustomExercise, screen.arg)}
        }
        Route.Exercise -> {
            val e=s.exercises.find{it.name==screen.arg} ?: ExerciseAnimationRegistry.exercise(screen.arg)
            if(e==null){Empty("Exercise unavailable","This reference is no longer in the exercise library.");return}
            Kicker("${e.muscle} / ${e.difficulty}",red=true);Heading(e.displayName())
            if(e.purpose()!=ExercisePurpose.Strength)Kicker(e.purpose().label.uppercase(),red=true)
            if(e.name=="Negative pull-up")Text("Demo: slow lowering, then a faster assisted reset. Use the step for the reset; do not treat it as an unassisted pull-up.",fontSize=12.sp)
            if(e.searchAliases().isNotBlank())Text(e.searchAliases(),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            if (e.name in setOf("Push-up","Incline push-up","Knee push-up","Wall push-up")) {
                Disclosure("Push-up variations & support") {
                    listOf("Wall push-up","Incline push-up","Knee push-up","Push-up")
                        .filter { it != e.name }.forEach { variation ->
                            val support = when (variation) {
                                "Wall push-up" -> "Easiest starting point · solid wall"
                                "Incline push-up" -> "Stable raised surface · higher is easier"
                                "Knee push-up" -> "Floor · knees supported"
                                else -> "Floor · hands and forefeet"
                            }
                            MenuRow(variation,support,"play"){n.go(Route.Exercise,variation)}
                        }
                }
            }
            ExerciseDemonstration(e,s.workoutExercises.indexOf(e.name).takeIf{it>=0}?.let{s.workoutExercises.getOrNull(it+1)}?.let{next->s.exercises.find{it.name==next}})
            val exerciseMapping = remember(e.name, e.muscle) { exerciseAnatomyMapping(e.name, e.muscle) }
            val femaleProfile = remember(s.gender, s.exerciseAthlete) {
                s.exerciseAthlete == ExerciseAthleteVariant.Female || s.gender.equals("Female", ignoreCase = true)
            }
            ExerciseTargetAnatomyCard(
                title = if (e.purpose() == ExercisePurpose.Cooldown) "STRETCH FOCUS MAP" else "TARGET MUSCLES",
                mapping = exerciseMapping,
                female = femaleProfile,
                cooldownFocus = e.purpose() == ExercisePurpose.Cooldown,
                onSelectBuild = { picked -> s.flexAnatomyBuild = picked.id },
                onInspectRegion = { reg ->
                    val arg = when (reg) {
                        FlexMuscleRegion.Abs -> "Core"
                        FlexMuscleRegion.Quadriceps -> "Quads"
                        FlexMuscleRegion.Arms -> "Biceps"
                        else -> reg.title
                    }
                    n.go(Route.MuscleDetail, arg)
                }
            )
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Secondary(if(e.name in s.favorites)"Favorited ✓" else "Favorite",Modifier.weight(1f)){if(e.name in s.favorites)s.favorites.remove(e.name) else s.favorites.add(e.name)}
                Secondary(if(e.name in s.routineExercises)"In draft routine" else "Add to routine",Modifier.weight(1f)){
                    if (e.name !in s.routineExercises) { s.routineExercises.add(e.name); n.notify("Added to routine draft") }
                    else n.notify("Already in your routine draft")
                }
            }
            if (s.workoutActive && !s.workoutSaved && e.name !in s.workoutExercises) {
                Primary("Add to current workout", signal = true) {
                    if (s.addWorkoutExercise(e.name)) {
                        n.pendingWorkoutExercise = e.name
                        n.notify("Added ${e.displayName()} to active workout")
                    }
                }
            }
            val guide=if(e.custom)null else guideFor(e.name)
            Kicker("YOUR SETUP");Text(e.equipmentLabel() + if(e.equipment=="Bodyweight") " · no weights required" else "")
            if(e.unilateral())Text(if(e.tracking().timed())"Duration is per side. Repeat on both sides." else "Repetitions are per side. Repeat the set on both sides.",fontSize=12.sp)
            if(e.loadNote().isNotBlank())Text(e.loadNote(),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            if(guide!=null) {
                Section("How to do it")
                Text(guide.setup,lineHeight=24.sp)
                guide.steps.forEachIndexed{i,t->Text("0${i+1}   $t",lineHeight=24.sp)}
                val coaching = e.coaching()
                Text(coaching.breathing, lineHeight = 22.sp)
                Text(coaching.prescription, style = MaterialTheme.typography.bodyMedium)
                Text("Easier option · ${coaching.easier}", style = MaterialTheme.typography.bodySmall)
                Text("Progression · ${coaching.harder}", style = MaterialTheme.typography.bodySmall)
                Panel {
                    Kicker("KEEP AN EYE ON", red = true)
                    Text(guide.mistakes,color=MaterialTheme.colorScheme.onSurfaceVariant,lineHeight=22.sp)
                }
                val vars = listOfNotNull(guide.easier?.takeIf{it!=e.name}?.let{"Easier variation" to it},guide.harder?.takeIf{it!=e.name}?.let{"Next variation" to it})
                if (vars.isNotEmpty()) Disclosure("Variations") {
                    vars.forEach{(label,name)->MenuRow(name,label,"play"){n.go(Route.Exercise,name)}}
                }
            } else if (e.custom) {
                Panel {
                    Kicker("CUSTOM EXERCISE")
                    Text("Created by you · tracks ${when(e.tracking()){SetTracking.LoadAndReps->"Load + reps";SetTracking.LoadAndSeconds->"Load + seconds";SetTracking.Seconds->"Seconds";SetTracking.Reps->"Reps"}}.", fontSize = 13.sp)
                }
            }
            Section("Previous performance")
            Text(s.progressionNote(e.name),fontSize=12.sp,lineHeight=20.sp)
            val previous=s.savedWorkouts.firstNotNullOfOrNull{it.sets[e.name]?.lastOrNull{row->row.done}}
            val wUnit=normalizeWeightUnit(s.weightUnit)
            if(previous!=null)Stat(when(e.tracking()) {
                SetTracking.LoadAndSeconds->"${kgTextToDisplay(previous.kg, wUnit).ifBlank{"0"}} $wUnit · ${previous.reps} sec"
                SetTracking.Seconds->"${previous.reps} sec"
                SetTracking.Reps->"${previous.reps} reps"
                SetTracking.LoadAndReps->"${kgTextToDisplay(previous.kg, wUnit).ifBlank{"0"}} $wUnit × ${previous.reps}"
            },"LAST LOGGED SET")
            else Text("No logged sets yet. The session starts with editable example values.",color=MaterialTheme.colorScheme.onSurfaceVariant)
            Secondary("View exercise progress"){n.go(Route.ExerciseProgress,e.name)}
            val alts = suggestedAlternativesFor(e,s.exercises,s.trainingMode,s.homeGear,s.trainingEquipment(),limit=4)
            if(alts.isNotEmpty()) Disclosure("Alternatives (${alts.size})") {
                GroupedPanel {
                    alts.forEachIndexed{idx, alt->CompactRow(alt.displayName(),alt.equipmentLabel(),"train", divider = idx < alts.lastIndex){n.go(Route.Exercise,alt.name)}}
                }
            }
        }
        Route.CustomExercise -> {
            Heading("Create an exercise","Add a custom movement to your library for logging.")
            var name by remember {mutableStateOf("")};var muscle by remember {mutableStateOf("Chest")};var equip by remember {mutableStateOf("Bodyweight")}
            var trackingMode by remember {mutableStateOf(SetTracking.Reps)}
            val duplicate = name.isNotBlank() && s.exercises.any { it.name.equals(name.trim(), true) }
            Field("Exercise name",name, isError = duplicate, supportingText = if (duplicate) "An exercise with this name already exists." else ""){name=it}
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("PRIMARY MUSCLE");Chips(listOf("Chest","Back","Legs","Shoulders","Arms","Core","Full Body / Conditioning","Mobility & Yoga","Pilates"),muscle){muscle=it}
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("HOW TO TRACK IT")
                val trackingOptions = listOf(SetTracking.Reps to "Reps", SetTracking.LoadAndReps to "Load + reps", SetTracking.Seconds to "Seconds", SetTracking.LoadAndSeconds to "Load + sec")
                Chips(trackingOptions.map { it.second }, trackingOptions.first { it.first == trackingMode }.second) { chosen ->
                    trackingMode = trackingOptions.first { it.second == chosen }.first
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("EQUIPMENT");ChipStrip(listOf("Bodyweight","Dumbbells","Barbell","EZ-bar","Kettlebell","Cable","Machine","Smith machine","Resistance bands","Pull-up bar","Low bar","Dip bars","Hyperextension bench","Ab wheel","Jump rope","Other"),equip){equip=it}
            }
            val canSave = name.isNotBlank() && !duplicate
            Primary("Save exercise",signal=true,enabled=canSave){
                val created = Exercise(name.trim(), muscle, equip, custom=true, customTracking=trackingMode)
                s.exercises.add(created)
                when {
                    screen.arg == "routine" -> { s.routineExercises.add(created.name); n.notify("${created.displayName()} added to routine") }
                    screen.arg == "prep" -> { n.prepExerciseOrder = (n.prepExerciseOrder.orEmpty() + created.name).distinct(); n.notify("${created.displayName()} added to workout") }
                    screen.arg.startsWith("swap-edit:") -> {
                        val sIdx = screen.arg.removePrefix("swap-edit:").toIntOrNull()
                        if (sIdx != null && sIdx in s.routineExercises.indices) {
                            s.routineExercises[sIdx] = created.name
                            n.notify("Swapped to ${created.displayName()}")
                        }
                    }
                    screen.arg.startsWith("swap-workout:") -> {
                        val sIdx = screen.arg.removePrefix("swap-workout:").toIntOrNull()
                        if (sIdx != null && s.swapWorkoutExercise(sIdx, created.name)) {
                            n.notify("Swapped to ${created.displayName()}")
                        } else {
                            n.notify("Custom exercise added to your library")
                        }
                    }
                    screen.arg.startsWith("swap-prep:") -> {
                        val sIdx = screen.arg.removePrefix("swap-prep:").toIntOrNull()
                        val order = n.prepExerciseOrder
                        if (sIdx != null && order != null && sIdx in order.indices && created.name !in order) {
                            n.prepExerciseOrder = order.toMutableList().apply { this[sIdx] = created.name }
                            n.notify("Swapped to ${created.displayName()}")
                        }
                    }
                    screen.arg.startsWith("swap-routine:") -> {
                        val parts = screen.arg.removePrefix("swap-routine:").split("|", limit = 2)
                        val sIdx = parts.getOrNull(0)?.toIntOrNull()
                        val rObj = parts.getOrNull(1)?.let { rName -> (s.routines + DemoRoutines).find { it.name == rName } }
                        if (sIdx != null && rObj != null) {
                            s.replaceRoutineExercise(rObj, sIdx, created.name)
                            n.notify("Swapped to ${created.displayName()}")
                        }
                    }
                    screen.arg.startsWith("add-routine:") -> {
                        val rObj = (s.routines + DemoRoutines).find { it.name == screen.arg.removePrefix("add-routine:") }
                        if (rObj != null) s.toggleRoutineExercise(rObj, created.name)
                        n.notify("${created.displayName()} added to template")
                    }
                    screen.arg == "workout" -> {
                        if (s.addWorkoutExercise(created.name)) {
                            n.pendingWorkoutExercise = created.name
                            n.notify("${created.displayName()} added to workout")
                        }
                    }
                    else -> n.notify("Custom exercise added to your library")
                }
                n.back()
            }
        }
        Route.Workout -> {
            if(s.workoutExercises.isEmpty()){
                Empty("No exercises in this session","Add a movement to continue this session.","Add an exercise"){n.go(Route.Library,"workout")}
                Secondary("Choose a workout"){n.go(Route.Templates)}
                return
            }
            if(s.guidedView){GuidedWorkout(s,n,scroll);return}
            val feedback=rememberWorkoutFeedback()

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Kicker("SESSION IN PROGRESS",red=true)
                Heading(s.workoutName)
            }
            Primary("+ Add exercise", signal = true) { n.go(Route.Library, "workout") }
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                TextButton(onClick={s.weightUnit=if(s.weightUnit=="lb")"kg" else "lb";n.notify("Workout weights set to ${s.weightUnit.uppercase()}")},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=10.dp)){Text("Unit: ${s.weightUnit.uppercase()}",fontSize=12.sp)}
                TextButton(onClick={n.go(Route.Rest)},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=10.dp)){Text("Rest timer",fontSize=12.sp)}
            }
            val wUnit=normalizeWeightUnit(s.weightUnit)
            val totalSetsPlanned = s.workoutExercises.sumOf { s.rows(it).size }.coerceAtLeast(1)
            val sessionFrac = (s.completedSets.toFloat() / totalSetsPlanned).coerceIn(0f, 1f)
            Panel(dark = true) {
                StatPair(clock(s.sessionSeconds),"SESSION TIME",if(s.weightedSession)"${formatVolume(s.volumeExact, wUnit)} $wUnit" else if(s.timedSession)clock(s.completedHoldSeconds) else "${s.completedRepetitions}",if(s.weightedSession)"VOLUME" else if(s.timedSession)"HOLD TIME" else "REPS")
                Progress(sessionFrac)
                Text("${s.completedSets} / $totalSetsPlanned ${if(totalSetsPlanned==1)"set" else "sets"} completed",fontFamily=LocalTamoType.current.mono,fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (s.restStarted && s.restRemaining > 0) {
                Panel(compact = true) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Kicker("REST COUNTDOWN", red = true)
                            Text(clock(s.restRemaining), fontFamily = LocalTamoType.current.mono, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { s.adjustRest(-15) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("−15s") }
                            TextButton(onClick = { s.adjustRest(15) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("+15s") }
                            TextButton(onClick = { s.stopRest() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Skip", color = signalInk()) }
                        }
                    }
                }
            }
            var swapWorkoutName by remember(s.workoutName){mutableStateOf<String?>(null)}
            var demoWorkoutName by remember(s.workoutName){mutableStateOf<String?>(null)}
            val collapsedExercises = remember(s.workoutName){mutableStateMapOf<String, Boolean>()}
            s.workoutExercises.toList().forEachIndexed { idx, name ->
                if (n.pendingWorkoutExercise == name) {
                    val requester = remember(name) { BringIntoViewRequester() }
                    Spacer(Modifier.height(1.dp).bringIntoViewRequester(requester))
                    LaunchedEffect(name) {
                        withFrameNanos { }
                        requester.bringIntoView()
                        n.pendingWorkoutExercise = null
                    }
                }
                val exercise=s.exercises.find{it.name==name} ?: Exercise(name,"Custom","Bodyweight")
                val tracking=exercise.tracking()
                val setRows = s.rows(name)
                val doneCount = setRows.count { it.done }
                val collapsed = collapsedExercises[name] == true
                Panel {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).clickable{demoWorkoutName=if(demoWorkoutName==name)null else name}) {
                            ExerciseThumbnail(exercise,Modifier.size(48.dp))
                        }
                        Column(Modifier.weight(1f).clickable{collapsedExercises[name]=!collapsed},verticalArrangement=Arrangement.spacedBy(2.dp)){
                            Text(exercise.displayName(),fontFamily=LocalTamoType.current.heading,fontWeight=FontWeight.SemiBold,fontSize=16.sp)
                            val primaryTarget = remember(name, exercise.muscle) {
                                muscleTargetsFor(name)?.primary?.firstOrNull()?.label ?: exercise.muscle
                            }
                            val kindLabel = when(tracking){SetTracking.Seconds->if(exercise.staticHold())"HOLD" else "TIMED";SetTracking.Reps->if(exercise.equipment=="Resistance bands")"BAND" else "BW";else->"WEIGHTED"}
                            Kicker("$kindLabel · ${primaryTarget.uppercase()} · $doneCount/${setRows.size} SETS", red = doneCount == setRows.size && setRows.isNotEmpty())
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.SpaceBetween) {
                        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick={s.startRest(s.restFor(name));n.go(Route.Rest)},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=8.dp)){Text("Rest ${s.restFor(name)}s",fontSize=12.sp)}
                            TextButton(onClick={demoWorkoutName=if(demoWorkoutName==name)null else name},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=8.dp)){Text(if(demoWorkoutName==name)"Hide" else "Demo",fontSize=12.sp)}
                            TextButton(onClick={swapWorkoutName=if(swapWorkoutName==name)null else name},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=8.dp)){Text(if(swapWorkoutName==name)"Close" else "Swap",fontSize=12.sp)}
                        }
                        TextButton(onClick={collapsedExercises[name]=!collapsed},modifier=Modifier.heightIn(min=48.dp),contentPadding=PaddingValues(horizontal=8.dp)){Text(if(collapsed)"Expand" else "Collapse",fontSize=12.sp)}
                    }
                    val animDur = TamoMotion.duration(TamoMotion.MediumMs, LocalReducedMotion.current)
                    AnimatedVisibility(
                        visible = demoWorkoutName == name,
                        enter = fadeIn(tween(animDur)) + expandVertically(tween(animDur, easing = TamoMotion.Easing)),
                        exit = fadeOut(tween(animDur / 2)) + shrinkVertically(tween(animDur, easing = TamoMotion.Easing))
                    ) {
                        ExerciseDemonstration(exercise, compact = true, onFullGuide = { n.go(Route.Exercise, name) })
                    }
                    AnimatedVisibility(
                        visible = swapWorkoutName == name,
                        enter = fadeIn(tween(animDur)) + expandVertically(tween(animDur, easing = TamoMotion.Easing)),
                        exit = fadeOut(tween(animDur / 2)) + shrinkVertically(tween(animDur, easing = TamoMotion.Easing))
                    ) {
                        ExerciseSwapSheet(
                            currentExercise=exercise,
                            s=s,
                            excludeNames=s.workoutExercises.toSet(),
                            onSwap={alt->
                                val doSwap = {
                                    if(s.swapWorkoutExercise(idx,alt.name)){swapWorkoutName=null;demoWorkoutName=null;n.notify("Swapped ${exercise.displayName()} → ${alt.displayName()}")}
                                    else n.notify("${alt.displayName()} is already in this session")
                                }
                                if (setRows.any { it.done }) {
                                    n.confirm("Swap ${exercise.displayName()}?", "Replacing this exercise discards its completed sets in this session.", "Swap") { doSwap() }
                                } else doSwap()
                            },
                            onBrowseAll={swapWorkoutName=null;n.go(Route.Library,"swap-workout:$idx")},
                            onClose={swapWorkoutName=null}
                        )
                    }
                    AnimatedVisibility(
                        visible = !collapsed,
                        enter = fadeIn(tween(animDur)) + expandVertically(tween(animDur, easing = TamoMotion.Easing)),
                        exit = fadeOut(tween(animDur / 2)) + shrinkVertically(tween(animDur, easing = TamoMotion.Easing))
                    ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if(exercise.unilateral())Text(if(tracking.timed())"Seconds per side · complete both sides" else "Reps per side · complete both sides",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        if(exercise.loadNote().isNotBlank())Text(exercise.loadNote(),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        val previous = workoutSetHistory(s, exercise, setRows)
                        setRows.forEachIndexed{i,row->
                            key(name, i) {
                            WorkoutSetEditor(s,n,exercise,i,row,previous.getOrNull(i),wUnit,{
                                Box {
                                    var options by remember(name,i){mutableStateOf(false)}
                                    val isTagged = row.kind != SetKind.Working
                                    Box(
                                        Modifier.size(48.dp).clip(TileShape)
                                            .background(if(isTagged) Signal.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer)
                                            .border(1.dp, if(isTagged) Signal.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant, TileShape)
                                            .clickable { options = true }
                                            .semantics{contentDescription="Set ${i+1} options"},
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val badge = when (row.kind) { SetKind.WarmUp -> "WU"; SetKind.DropSet -> "DS"; SetKind.Working -> "${i+1}" }
                                        Text(badge,fontSize=12.sp,fontWeight=FontWeight.Bold,fontFamily=LocalTamoType.current.mono, color = if(isTagged) signalInk() else MaterialTheme.colorScheme.onSurface)
                                    }
                                    DropdownMenu(expanded=options,onDismissRequest={options=false}) {
                                        DropdownMenuItem(text={Text("Working set")},onClick={
                                            options=false
                                            s.changeSet(name,i){it.copy(kind=SetKind.Working)}
                                        })
                                        DropdownMenuItem(text={Text("Warm-up set (WU)")},onClick={
                                            options=false
                                            s.changeSet(name,i){it.copy(kind=SetKind.WarmUp)}
                                        })
                                        DropdownMenuItem(text={Text("Drop set (DS)")},onClick={
                                            options=false
                                            s.changeSet(name,i){it.copy(kind=SetKind.DropSet)}
                                        })
                                        DropdownMenuItem(text={Text("Remove set")},onClick={
                                            options=false
                                            if (!row.done) {
                                                s.removeWorkoutSet(name,i)
                                            } else {
                                                n.confirm("Remove set ${i+1}?","Its logged values will be removed from this workout.","Remove"){
                                                    s.removeWorkoutSet(name,i)
                                                }
                                            }
                                        })
                                    }
                                }
                            }) { feedback.setCompleted(s.haptics) }
                            if (MovementAnalysis.pattern(exercise) != null) {
                                var captureOpen by remember(name, i) { mutableStateOf(false) }
                                val report = s.pendingFormReports.find { it.exercise == name && it.setIndex == i }
                                TextButton(onClick = { captureOpen = true }) {
                                    Text(if (report != null) "Review / retry form analysis" else "Record set for AI form analysis")
                                }
                                if (captureOpen) FormCaptureDialog(exercise, i, {
                                    s.addFormReport(it); captureOpen = false
                                }) { captureOpen = false }
                                if (report != null) FormReportDetails(report)
                            }
                            }
                        }
                        QuickSetAdjustBar(exercise, s, n)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                            TextButton(onClick={
                                val prevRow=s.rows(name).lastOrNull()
                                s.sets[name]=s.rows(name)+SetRow(prevRow?.kg?:exercise.weight,prevRow?.reps?:exercise.reps)
                            },modifier=Modifier.heightIn(min=48.dp)){Text("+ Add set")}
                            TextButton(onClick={
                                if (s.workoutExercises.size <= 1) n.notify("Keep at least 1 exercise or discard workout")
                                else n.confirm("Remove ${exercise.displayName()}?","Its sets will be removed from this session.","Remove"){s.workoutExercises.remove(name);s.sets.remove(name);collapsedExercises.remove(name)}
                            },modifier=Modifier.heightIn(min=48.dp)){Text("Remove exercise",color=MaterialTheme.colorScheme.onSurfaceVariant)}
                        }
                    }
                    }
                }
            }
            Text("Tap a set badge (1, 2, WU, DS) for warm-up, drop set, or remove options.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Secondary("+ Add another exercise"){n.go(Route.Library,"workout")}
            Field("Workout notes",s.workoutNotes,singleLine=false){s.workoutNotes=it}
            Primary("Finish workout", signal = true, enabled = s.completedSets > 0) {
                s.pauseWorkout(true)
                n.go(Route.WorkoutDone)
            }
            TextButton(onClick={n.confirm("Discard workout?","This removes the unfinished session and its checked and unchecked sets.","Discard"){s.discardWorkout();n.root(Route.Train)}},modifier=Modifier.heightIn(min=48.dp)){Text("Discard workout",color=MaterialTheme.colorScheme.error)}
        }
        Route.Rest -> {
            LaunchedEffect(Unit){if(!s.restStarted)s.startRest()}
            Heading("Rest timer")
            val restProgress = s.restRemaining.toFloat() / s.restDuration.coerceAtLeast(1)
            Panel(dark=true,accent=true){
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Kicker(if(s.restRemaining==0)"REST COMPLETE" else if(s.restPaused)"PAUSED" else "RESTING",red=true)
                    Text("${s.restDuration}s TARGET", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(Modifier.fillMaxWidth().padding(vertical=14.dp),contentAlignment=Alignment.Center){
                    DotRingGauge(progress = restProgress, dotCount = 32, modifier = Modifier.size(196.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                clock(s.restRemaining),
                                fontSize = 44.sp,
                                fontFamily = LocalTamoType.current.heading,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.5).sp,
                                style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                            )
                            Text(
                                if (s.restRemaining == 0) "READY" else "REMAINING",
                                fontFamily = LocalTamoType.current.mono,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.4.sp,
                                color = if (s.restRemaining == 0) signalInk() else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            val nextExercise = s.workoutExercises.firstOrNull { exName -> s.rows(exName).any { !it.done } }
            if (s.workoutActive && nextExercise != null) {
                val exObj = s.exercises.find { it.name == nextExercise }
                val nextIdx = s.rows(nextExercise).indexOfFirst { !it.done }
                val nextRow = s.rows(nextExercise).getOrNull(nextIdx)
                val unit = normalizeWeightUnit(s.weightUnit)
                val targetText = if (nextRow != null && exObj != null) {
                    when (exObj.tracking()) {
                        SetTracking.LoadAndReps -> "${kgTextToDisplay(nextRow.kg, unit).ifBlank{"0"}} $unit × ${nextRow.reps} reps"
                        SetTracking.LoadAndSeconds -> "${kgTextToDisplay(nextRow.kg, unit).ifBlank{"0"}} $unit · ${nextRow.reps} sec"
                        SetTracking.Seconds -> "${nextRow.reps} sec"
                        SetTracking.Reps -> "${nextRow.reps} reps"
                    }
                } else ""
                Panel {
                    Kicker("NEXT SET", red = true)
                    Text("${exObj?.displayName() ?: nextExercise} · Set ${nextIdx + 1}", fontWeight = FontWeight.SemiBold)
                    if (targetText.isNotBlank()) Text(targetText, fontFamily = LocalTamoType.current.mono, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Secondary("− 15 sec",Modifier.weight(1f)){s.adjustRest(-15)};Secondary("+ 15 sec",Modifier.weight(1f)){s.adjustRest(15)}}
            Kicker("QUICK PRESETS")
            val activeRestPreset = when (s.restDuration) { 60 -> "60 sec"; 90 -> "90 sec"; 120 -> "2 min"; 180 -> "3 min"; else -> "" }
            ChipStrip(listOf("60 sec", "90 sec", "2 min", "3 min"), activeRestPreset) { picked ->
                val secs = when (picked) { "60 sec" -> 60; "90 sec" -> 90; "2 min" -> 120; else -> 180 }
                s.startRest(secs)
            }
            Primary(if(s.restRemaining==0)"Back to workout" else "Keep resting in background",signal=true){n.back()}
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                if(s.restRemaining>0) TextButton(onClick={s.pauseRest(!s.restPaused)},modifier=Modifier.heightIn(min=48.dp)){Text(if(s.restPaused)"Resume timer" else "Pause timer")}
                TextButton(onClick={s.startRest()},modifier=Modifier.heightIn(min=48.dp)){Text("Restart")}
                if(s.restRemaining>0)TextButton(onClick={s.stopRest();n.back()},modifier=Modifier.heightIn(min=48.dp)){Text("Skip rest")}
            }
        }
        Route.WorkoutDone -> {
            if (!s.workoutSaved && !s.guidedView) WorkoutFormReview(s)
            DisposableEffect(s.workoutActive, s.workoutSaved) {
                n.backGuard = if (s.workoutActive && !s.workoutSaved) {
                    { s.pauseWorkout(false); false }
                } else null
                onDispose { n.backGuard = null }
            }
            if(s.guidedView){GuidedSummary(s,n);return}
            if (s.workoutSaved) SavedWorkoutActions(s, n)
            else { Kicker("SESSION COMPLETE", red = true); Heading("Review workout", s.workoutName) }
            val reward = if (s.workoutSaved) s.savedWorkouts.firstOrNull()?.rewardXp ?: 0 else s.workoutReward
            Panel(dark=true){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Kicker("XP EARNED",red=true)
                        Stat("+$reward",if(s.workoutSaved)"ADDED" else "ON SAVE","XP",large=true)
                        val displayXp = if (s.workoutSaved) s.xp else s.xp + s.workoutReward
                        Progress((displayXp / s.xpTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f))
                    }
                    Box(Modifier.width(104.dp)){Avatar(s.appearance,132.dp,motion=com.example.tamo.character.CharacterMotion.Celebrate,interactive=!s.reducedMotion)}
                }
            }
            val estKcal = SavedWorkout(s.workoutName, s.sessionSeconds, "", emptyMap(), "", 0L, s.volumeExact, 0).estimatedKcal(s.bodyWeightKg())
            val doneUnit = normalizeWeightUnit(s.weightUnit)
            val journalPhotos = remember(s.progressPhotos.size, s.pendingWorkoutPhotoLabels.size, s.savedWorkouts.firstOrNull()?.id) {
                val activeId = if (s.workoutSaved) s.savedWorkouts.firstOrNull()?.id.orEmpty() else ""
                val labels = if (activeId.isNotBlank()) s.workoutPhotoMap[activeId].orEmpty() else s.pendingWorkoutPhotoLabels.toList()
                labels.firstOrNull()?.let { s.progressPhotos[it] }
            }
            val previewWorkout = if (s.workoutSaved) s.savedWorkouts.firstOrNull() else SavedWorkout(
                title = s.workoutName,
                duration = s.sessionSeconds,
                notes = s.workoutNotes,
                sets = s.workoutExercises.associateWith { exName ->
                    val ex = s.exercises.find { it.name == exName }
                    s.sets[exName].orEmpty().filter { it.done && it.validFor(ex) }
                }.filterValues { it.isNotEmpty() },
                timestamp = epochMillis(),
                volumeKg = s.volumeExact
            )
            if (previewWorkout != null && previewWorkout.sets.isNotEmpty()) {
                val journalSummary = remember(previewWorkout, s.savedWorkouts.size, s.weightUnit) {
                    s.computeWorkoutJournalSummary(previewWorkout)
                }
                val female = s.exerciseAthlete == ExerciseAthleteVariant.Female || s.gender.equals("Female", ignoreCase = true)
                EditorialWorkoutRecapCard(
                    workoutTitle = previewWorkout.title,
                    timestampMs = previewWorkout.timestamp,
                    durationSec = previewWorkout.duration,
                    journal = journalSummary,
                    athleteName = s.name,
                    weightUnit = s.weightUnit,
                    attachedPhoto = journalPhotos,
                    darkCard = true,
                    compactBodyPreview = true,
                    female = female,
                    estKcal = estKcal,
                    holdSeconds = s.completedHoldSeconds
                )
                WorkoutSummaryExtras(s, n)
                val targetPhotoArg = if (s.workoutSaved) "workout:${previewWorkout.id}" else "workout:pending"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Secondary(if (journalPhotos != null) "Retake gym photo" else "Add gym photo", Modifier.weight(1f)) {
                        n.go(Route.Camera, targetPhotoArg)
                    }
                    if (journalSummary.prsCount > 0) {
                        StatusPill("${journalSummary.prsCount} NEW PR", active = true)
                    }
                }
            } else {
                Panel {StatPair(clock(s.sessionSeconds),"DURATION",if(s.weightedSession)"${formatVolume(s.volumeExact, doneUnit)} $doneUnit" else if(s.timedSession)clock(s.completedHoldSeconds) else "${s.completedRepetitions} reps",if(s.weightedSession)"VOLUME" else if(s.timedSession)"HOLD TIME" else "COMPLETED REPS");StatPair(s.completedSets.toString(),"COMPLETED SETS",s.workoutExercises.size.toString(),"EXERCISES");HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=0.55f));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Kicker("EST. CALORIE BURN");Text("~${estKcal} kcal",fontFamily=LocalTamoType.current.mono,fontSize=12.sp,fontWeight=FontWeight.SemiBold)}}
                if(s.completedHoldSeconds>0)Text("Timed work · ${s.completedHoldSeconds} seconds. Carry duration is excluded from repetition-based volume.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                WorkoutSummaryExtras(s, n)
            }
            if (!s.workoutSaved) SaveWorkoutActions(s, n)
            if (s.workoutSaved) ShareSavedWorkout(s, n)
        }
        else->Unit
    }
}

internal fun filterExercises(
    exercises: List<Exercise>,
    mode: TrainingMode,
    homeGear: String,
    gymGear: Set<String>,
    search: String = "",
    purpose: String = "All",
    category: String = "All",
    equipment: String = "All equipment",
    difficulty: String = "All levels",
    favorites: Set<String> = emptySet(),
    favoritesOnly: Boolean = false,
    onlySelectedHomeGear: Boolean = false,
): List<Exercise> {
    val eligible = exercises.filter { it.matches(mode, homeGear, gymGear) }
    val specificHome = if (mode == TrainingMode.Home && homeGear != "No equipment") {
        eligible.filter { !it.matches(TrainingMode.Home, "No equipment") }.mapTo(mutableSetOf()) { it.name }
    } else emptySet()
    val filtered = eligible.filter { e ->
        (purpose == "All" || e.purpose().label == purpose) &&
            e.matchesSearch(search) &&
            e.matchesCategory(category) &&
            (equipment == "All equipment" || e.equipment == equipment) &&
            (difficulty == "All levels" || e.difficulty == difficulty) &&
            (!favoritesOnly || e.name in favorites) &&
            (!onlySelectedHomeGear || e.name in specificHome)
    }
    return if (specificHome.isNotEmpty() && equipment == "All equipment" && search.isBlank() && !onlySelectedHomeGear) {
        filtered.sortedBy { if (it.name in specificHome) 0 else 1 }
    } else filtered
}

internal fun filterRoutines(
    routines: List<Routine>,
    exercises: List<Exercise>,
    mode: TrainingMode,
    homeGear: String,
    gymGear: Set<String>,
    search: String = "",
    purpose: String = "All",
    category: String = "All",
    equipment: String = "All equipment",
    difficulty: String = "All levels",
    onlySelectedHomeGear: Boolean = false,
    durationRange: IntRange? = null,
    maxMinutes: Int? = null,
    includeMissingEquipment: Boolean = false,
): List<Routine> {
    val byName = exercises.associateBy { it.name }
    val eligible = routines.filter { r ->
        val routineExercises = r.exercises.mapNotNull { byName[it] }
        routineExercises.size == r.exercises.size &&
            (includeMissingEquipment || routineExercises.all { it.matches(mode, homeGear, gymGear) })
    }
    val specificHome = if (mode == TrainingMode.Home && homeGear != "No equipment") {
        eligible.filter { r ->
            r.exercises.any { name -> byName[name]?.matches(TrainingMode.Home, "No equipment") == false }
        }.mapTo(mutableSetOf()) { it.name }
    } else emptySet()
    val q = search.trim()
    val filtered = eligible.filter { r ->
        val routineExercises = r.exercises.mapNotNull { byName[it] }
        val normalizedQ = q.replace("fullbody", "full body", ignoreCase = true)
        val matchesQuery = q.isBlank() ||
            r.name.contains(q, true) ||
            r.focus.contains(q, true) ||
            (normalizedQ.equals("popular", true) && r.isPopular()) ||
            (normalizedQ.equals("ppl", true) && matchesWorkoutSplit(r, routineExercises, "PPL")) ||
            (normalizedQ.equals("full body", true) && matchesWorkoutSplit(r, routineExercises, "Full Body")) ||
            r.exercises.any { it.contains(q, true) } ||
            routineExercises.any { it.matchesSearch(q) }
        val matchesPurpose = purpose == "All" || routineExercises.all { it.purpose().label == purpose }
        val matchesCategory = matchesWorkoutSplit(r, routineExercises, category)
        val matchesEquip = equipment == "All equipment" || routineExercises.any { it.equipment == equipment }
        val matchesDiff = difficulty == "All levels" || r.effectiveDifficulty() == difficulty
        val matchesHomeOnly = !onlySelectedHomeGear || r.name in specificHome
        val matchesDuration = (durationRange == null || r.minutes in durationRange) &&
            (maxMinutes == null || r.minutes <= maxMinutes)
        matchesQuery && matchesPurpose && matchesCategory && matchesEquip && matchesDiff && matchesHomeOnly && matchesDuration
    }
    return when {
        specificHome.isNotEmpty() && equipment == "All equipment" && search.isBlank() && !onlySelectedHomeGear ->
            filtered.sortedWith(compareBy<Routine> { if (it.name in specificHome) 0 else 1 }.thenBy { if (it.isPopular()) 0 else 1 })
        category in listOf("All", "Popular") && search.isBlank() ->
            filtered.sortedBy { if (it.isPopular()) 0 else 1 }
        else -> filtered
    }
}

private fun matchesWorkoutSplit(r: Routine, routineExercises: List<Exercise>, split: String): Boolean {
    if (split == "All") return true
    if (split == "Popular") return r.isPopular()
    val text = "${r.name} ${r.focus}".lowercase()
    val isPrep = routineExercises.isNotEmpty() && routineExercises.all { it.purpose() == ExercisePurpose.WarmUp || it.purpose() == ExercisePurpose.Cooldown }
    val muscles = routineExercises.map { it.muscle }.toSet()
    val isFullBodyFocus = "full body" in text || "whole body" in text || "total-body" in text || "full gym" in text ||
        r.name in setOf("Home Workout", "Beginner Workout", "Bodyweight Workout", "Home Foundations", "Home Dumbbells", "Calisthenics Foundations", "Gym Machines", "Floor Dumbbells", "Gym Accessories", "Quick workout")
    val isUpperFocus = "upper" in text || ("upper" !in text && "lower" !in text && !isFullBodyFocus && muscles.any { it in setOf("Chest", "Back", "Shoulders", "Arms") } && "Legs" !in muscles)
    val isPushSplit = !isPrep && !isFullBodyFocus && ("push" in text || ("chest" in text && "back" !in text && "pull" !in text) || "shoulder" in text) && "pull" !in text && "upper" !in text
    val isPullSplit = !isPrep && !isFullBodyFocus && ("pull" in text || ("back" in text && "chest" !in text && "push" !in text)) && "push" !in text && "upper" !in text
    val isLegSplit = !isPrep && !isFullBodyFocus && ("leg" in text || "quad" in text || "posterior" in text || "glute" in text || "hamstring" in text || "lower body" in text || "lower &" in text)
    return when (split) {
        "PPL" -> "ppl" in text || isPushSplit || isPullSplit || isLegSplit
        "Push" -> isPushSplit
        "Pull" -> isPullSplit
        "Legs" -> isLegSplit
        "Upper" -> !isPrep && !isFullBodyFocus && isUpperFocus
        "Lower" -> !isPrep && !isFullBodyFocus && isLegSplit
        "Full Body" -> !isPrep && (isFullBodyFocus || ("Legs" in muscles && muscles.any { it in setOf("Chest", "Back", "Shoulders") }))
        "Conditioning" -> "conditioning" in text || "cardio" in text || "jump rope" in text || "kettlebell" in text || "marathon" in text || "sprint" in text || routineExercises.any { it.matchesCategory("Full Body / Conditioning") }
        "Glutes" -> "glute" in text || "posterior" in text || routineExercises.any { muscleTargetsFor(it.name)?.primary?.contains(Muscle.Glutes) == true }
        "Warm-up" -> routineExercises.isNotEmpty() && routineExercises.all { it.purpose() == ExercisePurpose.WarmUp }
        "Cooldown" -> routineExercises.isNotEmpty() && routineExercises.all { it.purpose() == ExercisePurpose.Cooldown }
        else -> routineExercises.any { it.matchesCategory(split) }
    }
}

@Composable
fun TrainingModeSelector(
    s: PrototypeState,
    compact: Boolean = false,
    selectedMode: TrainingMode = s.trainingMode,
    onModeChange: (TrainingMode) -> Unit = { s.trainingMode = it },
    homeGear: String = s.homeGear,
    onHomeGearChange: (String) -> Unit = { s.homeGear = it },
    gymGear: Set<String> = s.gymGear.toSet(),
    onToggleGymGear: (String) -> Unit = { gear -> if (gear in s.gymGear) s.gymGear.remove(gear) else s.gymGear.add(gear) },
    onApplyGymPreset: (Set<String>) -> Unit = { preset -> s.gymGear.clear(); s.gymGear.addAll(preset) }
) {
    var setupExpanded by remember {mutableStateOf(!compact)}
    if(compact) {
        val summary=when(selectedMode){
            TrainingMode.Home->"Home · $homeGear"
            TrainingMode.Gym->"Gym · ${gymGear.size} gear"
            TrainingMode.Calisthenics->"Calisthenics · ${s.calisthenicsGear.size} gear"
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(TileShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, TileShape)
                .clickable { setupExpanded = !setupExpanded }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Kicker("SETUP")
                Text(summary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(if(setupExpanded) "Done" else "Change", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = signalInk())
        }
        if(!setupExpanded) return
    }
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Kicker("WHERE & HOW YOU TRAIN")
        Chips(TrainingMode.entries.map{it.label},selectedMode.label){label->onModeChange(TrainingMode.entries.first{it.label==label})}
        if(selectedMode==TrainingMode.Home) {
            Kicker("AVAILABLE AT HOME")
            ChipStrip(HomeEquipmentChoices,homeGear){onHomeGearChange(it)}
        }
        if(selectedMode==TrainingMode.Calisthenics) {
            Kicker("CALISTHENICS EQUIPMENT")
            Text("Select only the equipment you can use safely. Bodyweight exercises are always available.",fontSize=12.sp)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("Pull-up bar","Low bar","Dip bars","Sliders").forEach { gear ->
                    FilterChip(gear in s.calisthenicsGear, {
                        if (gear in s.calisthenicsGear) s.calisthenicsGear.remove(gear) else s.calisthenicsGear.add(gear)
                    }, label = { Text(gear) })
                }
            }
        }
        if(selectedMode==TrainingMode.Gym) {
            var expanded by remember{mutableStateOf(false)}
            TextButton(onClick={expanded=!expanded}, modifier=Modifier.heightIn(min=48.dp)){Text(if(expanded)"Hide gym equipment" else "Your gym equipment · ${gymGear.size} selected")}
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(TamoMotion.duration(TamoMotion.MediumMs, LocalReducedMotion.current))) + expandVertically(),
                exit = fadeOut(tween(TamoMotion.duration(TamoMotion.FastMs, LocalReducedMotion.current))) + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Kicker("START WITH A SETUP, THEN ADJUST")
                    val preset=when(gymGear){BakalBasicsEquipment->"Bakal basics";CableBasicsEquipment->"Basics + cables";AllGymEquipment->"All equipment";else->"Custom"}
                    Chips(listOf("Bakal basics","Basics + cables","All equipment"),preset){choice->onApplyGymPreset(when(choice){"Bakal basics"->BakalBasicsEquipment;"Basics + cables"->CableBasicsEquipment;else->AllGymEquipment})}
                    Text("Equipment varies by gym. Select only what is available; matching movements and routines update below.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        GymEquipment.forEach{gear->FilterChip(gear in gymGear,{onToggleGymGear(gear)},modifier=Modifier.heightIn(min=48.dp),label={Text(gear,fontSize=12.sp)})}
                    }
                    Secondary("Done with equipment"){expanded=false}
                }
            }
        }
        Text(when(selectedMode){TrainingMode.Home->"Only movements for your home setup.";TrainingMode.Gym->"Weights, machines and bodyweight movements.";TrainingMode.Calisthenics->"Bodyweight skills, progressions and bar work. Check the equipment on each movement."},fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
internal fun workoutSetHistory(s: PrototypeState, exercise: Exercise, rows: List<SetRow>): List<SetRow?> {
    if (!s.showPrevious && s.repeatWorkoutId.isEmpty()) return emptyList()
    return remember(s.savedWorkouts.toList(), s.repeatWorkoutId, exercise, rows) { s.previousSetsForRows(exercise, rows) }
}

@Composable
internal fun WorkoutSetEditor(
    s: PrototypeState, n: Navigator, exercise: Exercise, index: Int, row: SetRow, previous: SetRow?, unit: String,
    setLabel: @Composable () -> Unit = { Text("Set ${index + 1}") }, completed: () -> Unit,
) {
    val tracking = exercise.tracking()
    val fields: @Composable RowScope.() -> Unit = {
        if (tracking.loaded()) LoadField(
            kgText = row.kg,
            unit = unit,
            label = unit.uppercase(),
            compact = true,
            modifier = Modifier.weight(1f).keepSetFieldVisible().semantics {
                contentDescription = "Set ${index + 1} weight in $unit"
            },
        ) { kg ->
            s.changeSet(exercise.name, index) { cur ->
                val updated = cur.copy(kg = kg)
                if (updated.done && !updated.validFor(exercise)) updated.copy(done = false) else updated
            }
        }
        val amount = if (tracking.timed()) "Seconds" else "Reps"
        SetNumberField(
            value = row.reps,
            onValueChange = { value ->
                s.changeSet(exercise.name, index) { cur ->
                    val updated = cur.copy(reps = value.filter(Char::isDigit))
                    if (updated.done && !updated.validFor(exercise)) updated.copy(done = false) else updated
                }
            },
            modifier = Modifier.weight(1f).keepSetFieldVisible().semantics {
                contentDescription = "Set ${index + 1} ${if (tracking.timed()) "seconds" else "repetitions"}"
            },
            label = amount,
            type = KeyboardType.Number,
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < ((if(tracking.loaded()) 224 else 178) * LocalDensity.current.fontScale).dp
        Column(Modifier.fillMaxWidth().clip(TileShape)
            .background(androidx.compose.animation.animateColorAsState(if(row.done)MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow, tween(TamoMotion.duration(TamoMotion.FastMs, LocalReducedMotion.current))).value)
            .padding(horizontal=6.dp,vertical=4.dp),verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                setLabel()
                if (stacked) Spacer(Modifier.weight(1f)) else fields()
                SetLogButton(s, n, exercise, index, row, completed)
            }
            if (stacked) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = fields)
            if (row.kind != SetKind.WarmUp && (!s.guidedView || row.rpe.isNotBlank() || row.done)) {
                val isPr = row.isLivePrFor(exercise, s.savedWorkouts)
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    if (!s.guidedView || row.rpe.isNotBlank()) {
                        val rpeLabel = if (row.rpe.isBlank()) "Effort (RPE): tap to set" else "Effort: RPE ${row.rpe}"
                        Box(
                            Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(6.dp)).clickable {
                                val next = when (row.rpe) { "" -> "6"; "6" -> "7"; "7" -> "7.5"; "7.5" -> "8"; "8" -> "8.5"; "8.5" -> "9"; "9" -> "9.5"; "9.5" -> "10"; else -> "" }
                                s.changeSet(exercise.name, index) { it.copy(rpe = next) }
                            }.padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                rpeLabel,
                                fontFamily = LocalTamoType.current.mono,
                                fontSize = 10.5.sp,
                                color = if (row.rpe.isNotBlank()) signalInk() else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isPr) {
                            Text("NEW PR", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = signalInk())
                        }
                        if (row.kind == SetKind.DropSet) {
                            Text("DROP SET", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = signalInk())
                        }
                    }
                }
            }
            val source = when {
                previous != null && s.showPrevious -> previous.previousSetLabel(tracking, unit)
                previous == null && s.repeatWorkoutId.isNotEmpty() -> "Starting values · workout defaults"
                else -> null
            }
            if (source != null) Text(source, Modifier.padding(horizontal=4.dp),fontSize = 12.sp,color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Modifier.keepSetFieldVisible(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val keyboardInset = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(focused, keyboardInset) {
        if (focused && keyboardInset > 0) requester.bringIntoView()
    }
    return bringIntoViewRequester(requester).onFocusChanged { focused = it.isFocused }
}

@Composable
internal fun SetLogButton(s: PrototypeState, n: Navigator, exercise: Exercise, index: Int, row: SetRow, completed: () -> Unit) {
    val name = exercise.name
    val label = if (row.done) "✓ Done" else "Log"
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    Button(
        onClick = {
            focus.clearFocus()
            keyboard?.hide()
            if (row.done) {
                s.changeSet(name, index) { it.copy(done = false) }
            } else if (s.rows(name).getOrNull(index)?.let { !it.done && it.validFor(exercise) } == true) {
                s.changeSet(name,index) { it.copy(done = true) }
                completed()
                if (s.autoStartRest) s.startRest(s.restFor(name))
            }
        },
        enabled = row.done || row.validFor(exercise),
        colors=ButtonDefaults.buttonColors(
            containerColor=if(row.done)MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primary,
            contentColor=if(row.done)MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary),
        modifier = Modifier.widthIn(min = 76.dp).heightIn(min = 48.dp).semantics {
            contentDescription = if (row.done) "Set ${index + 1} logged. Tap to unlog." else "Log set ${index + 1}"
        },
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) { Text(label,fontSize=12.sp,fontWeight=FontWeight.SemiBold,softWrap=false) }
}

@Composable
private fun SetNumberField(value:String,onValueChange:(String)->Unit,modifier:Modifier,label:String,type:KeyboardType) {
    val interaction=remember{MutableInteractionSource()}
    val focused by interaction.collectIsFocusedAsState()
    val colors=MaterialTheme.colorScheme
    BasicTextField(value,onValueChange,modifier,
        singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=type),
        textStyle=MaterialTheme.typography.bodyLarge.copy(color=colors.onSurface),
        cursorBrush=SolidColor(colors.primary),interactionSource=interaction,
        decorationBox={field->
            Column(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(TileShape).background(colors.surface)
                .border(if(focused)2.dp else 1.dp,if(focused)colors.primary else colors.outline,TileShape)
                .padding(horizontal=8.dp,vertical=5.dp),verticalArrangement=Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Text(label,fontSize=10.sp,color=colors.onSurfaceVariant)
                field()
            }
        })
}

@Composable
fun LoadField(
    kgText: String,
    unit: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = unit,
    compact: Boolean = false,
    onKgChange: (String) -> Unit,
) {
    val u = normalizeWeightUnit(unit)
    var text by remember(u) { mutableStateOf(kgTextToDisplay(kgText, u)) }
    LaunchedEffect(kgText, u) {
        val externalDisplay = kgTextToDisplay(kgText, u)
        val currentAsKg = displayInputToKgText(text, u)
        if (currentAsKg != kgText && externalDisplay != text) {
            text = externalDisplay
        }
    }
    val update: (String) -> Unit = { raw ->
        val decimal = raw.replace(',', '.')
        val firstPoint = decimal.indexOf('.')
        val filtered = decimal.filterIndexed { index, char -> char.isDigit() || (char == '.' && index == firstPoint) }
        text = filtered
        onKgChange(displayInputToKgText(filtered, u))
    }
    if(compact) SetNumberField(text,update,modifier,label?:u,KeyboardType.Decimal)
    else OutlinedTextField(
        value = text,
        onValueChange = update,
        modifier = modifier,
        label = label?.let { { Text(it) } },
        placeholder = { Text(placeholder) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
    )
}

@Composable
fun QuickSetAdjustBar(exercise: Exercise, s: PrototypeState, n: Navigator) {
    val rows = s.rows(exercise.name)
    if (rows.isEmpty()) return
    val nextUndoneIdx = rows.indexOfFirst { !it.done }
    if (nextUndoneIdx < 0) {
        Text(
            "All sets completed · tap + Add set or uncheck a set to adjust.",
            fontFamily = LocalTamoType.current.mono,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        return
    }
    val targetIdx = nextUndoneIdx
    val tracking = exercise.tracking()
    val wUnit = normalizeWeightUnit(s.weightUnit)
    val prev = remember(exercise.name, s.savedWorkouts.size) {
        s.savedWorkouts.firstNotNullOfOrNull { w ->
            w.sets[exercise.name]?.lastOrNull { it.done && it.kind == SetKind.Working && it.validFor(exercise) }
        }
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "SET ${targetIdx + 1}",
            fontFamily = LocalTamoType.current.mono,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = signalInk(),
            modifier = Modifier.padding(end = 2.dp)
        )
        if (tracking.loaded()) {
            val starterKg = s.beginnerStarterKg(exercise)
            val starterDisplay = kgTextToDisplay(starterKg, wUnit)
            if (rows.getOrNull(targetIdx)?.kg.isNullOrBlank() && starterDisplay.isNotBlank()) {
                ChipPill("Starter ($starterDisplay $wUnit)", false) {
                    s.sets[exercise.name] = rows.map { row ->
                        if (row.done || row.kg.isNotBlank()) row else row.copy(kg = starterKg)
                    }
                }
            }
            val step = if (wUnit == "lb") 5.0 else 2.5
            val stepLabel = if (wUnit == "lb") "5 lb" else "2.5 kg"
            ChipPill("−$stepLabel", false) {
                s.changeSet(exercise.name, targetIdx) { row ->
                    val curDisplay = convertKgToDisplayValue(row.kg.toDoubleOrNull() ?: 0.0, wUnit)
                    val nextDisplay = (curDisplay - step).coerceAtLeast(0.0)
                    row.copy(kg = displayInputToKgText(number(nextDisplay), wUnit))
                }
            }
            ChipPill("+$stepLabel", false) {
                s.changeSet(exercise.name, targetIdx) { row ->
                    val curDisplay = convertKgToDisplayValue(row.kg.toDoubleOrNull() ?: 0.0, wUnit)
                    val maxDisplay = if (wUnit == "lb") 1100.0 else 500.0
                    val nextDisplay = (curDisplay + step).coerceAtMost(maxDisplay)
                    row.copy(kg = displayInputToKgText(number(nextDisplay), wUnit))
                }
            }
        }
        val unit = if (tracking.timed()) "s" else " rep"
        ChipPill("−1$unit", false) {
            s.changeSet(exercise.name, targetIdx) { row ->
                val cur = row.reps.toIntOrNull() ?: 1
                row.copy(reps = (cur - 1).coerceAtLeast(1).toString())
            }
        }
        ChipPill("+1$unit", false) {
            s.changeSet(exercise.name, targetIdx) { row ->
                val cur = row.reps.toIntOrNull() ?: 0
                row.copy(reps = (cur + 1).coerceAtMost(999).toString())
            }
        }
        if (prev != null) {
            val prevDisplay = kgTextToDisplay(prev.kg, wUnit).ifBlank { "0" }
            val prevLabel = if (tracking.loaded()) "Use last ($prevDisplay $wUnit)" else "Use last (${prev.reps}$unit)"
            ChipPill(prevLabel, false) {
                s.sets[exercise.name] = rows.map { row ->
                    if (row.done) row else row.copy(
                        kg = if (tracking.loaded()) prev.kg else row.kg,
                        reps = prev.reps
                    )
                }
            }
        }
        if (tracking.loaded()) {
            ChipPill("Unit: ${wUnit.uppercase()}", false) {
                s.weightUnit = if (wUnit == "lb") "kg" else "lb"
                n.notify("Workout weights set to ${s.weightUnit.uppercase()}")
            }
        }
        if (exercise.equipment in setOf("Barbell", "EZ-bar", "Smith machine")) {
            ChipPill("Plates", false) {
                n.plateCalculatorWeight = rows.getOrNull(targetIdx)?.kg.orEmpty()
                n.sheet = "Plate calculator"
            }
        }
        if (!s.guidedView || rows.getOrNull(targetIdx)?.rpe?.isNotBlank() == true) {
            val curRpe = rows.getOrNull(targetIdx)?.rpe.orEmpty()
            ChipPill(if (curRpe.isBlank()) "RPE" else "RPE $curRpe", curRpe.isNotBlank()) {
                val nextRpe = when (curRpe) { "" -> "6"; "6" -> "7"; "7" -> "7.5"; "7.5" -> "8"; "8" -> "8.5"; "8.5" -> "9"; "9" -> "9.5"; "9.5" -> "10"; else -> "" }
                s.changeSet(exercise.name, targetIdx) { it.copy(rpe = nextRpe) }
            }
        }
    }
}

@Composable
internal fun SaveWorkoutActions(s: PrototypeState, n: Navigator) {
    Primary("Save workout", enabled = s.completedSets > 0, signal = true) {
        if (s.saveWorkout()) {
            n.root(Route.Home)
            n.go(Route.WorkoutDone, s.savedWorkouts.first().id)
        }
    }
    Secondary("Back to session") { s.pauseWorkout(false); n.back() }
}

@Composable
internal fun SavedWorkoutActions(s: PrototypeState, n: Navigator) {
    Heading("Workout saved", s.workoutName)
    val next = s.nextPlannedWorkout()?.plan
    val saved = s.savedWorkouts.firstOrNull()
    val completed = s.weekProgress().workouts
    val goal = s.weeklyTargets.workouts
    val bests = remember(saved, s.savedWorkouts.toList(), s.weightUnit) {
        saved?.let { s.detectPersonalRecords(it) }.orEmpty()
    }
    if(saved!=null)Primary("View saved sets",signal=true){n.go(Route.HistoryDetail,saved.id)}
    Panel {
        Text(
            if (goal > 0) "$completed of $goal workouts this week"
            else "$completed ${if (completed == 1) "workout" else "workouts"} this week",
            fontWeight = FontWeight.SemiBold,
        )
        if (goal > 0) Progress(completed.toFloat() / goal)
        if (bests.isNotEmpty()) {
            HorizontalDivider()
            PersonalBestRows(bests)
        }
    }
    Panel {
        if (next != null) {
            Kicker("NEXT WORKOUT", red = true)
            Text("${next.title} · ${shortDay(next.day)}", fontWeight = FontWeight.SemiBold)
            Secondary("View plan") { n.go(Route.PlanDay, next.day) }
        } else if (saved != null) {
            Secondary("Plan next workout") { n.go(Route.PlanEdit, "after-workout:${saved.id}") }
        }
        TextButton(onClick = { n.root(Route.Home) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back to Home") }
    }
}

@Composable
internal fun ShareSavedWorkout(s: PrototypeState, n: Navigator) {
    val saved = s.savedWorkouts.firstOrNull() ?: return
    Secondary("Share workout") {
        s.prepareFlexShare("Workout", saved.id)
        n.go(Route.Share)
    }
}

@Composable
private fun PersonalBestRows(bests: List<Pair<String, String>>) {
    Kicker(if (bests.size == 1) "Personal best" else "Personal bests", red = true)
    bests.forEach { (move, label) ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(move, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(label.removeSuffix(" PR"), fontFamily = LocalTamoType.current.mono, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = signalInk())
        }
    }
}

@Composable
fun WorkoutSummaryExtras(s: PrototypeState, n: Navigator) {
    if (s.workoutSaved) return
    val bests = remember(s.sets.toMap(), s.savedWorkouts.toList(), s.weightUnit) { s.detectPersonalRecords() }
    if (bests.isNotEmpty()) Panel(accent = true) { PersonalBestRows(bests) }
    if (s.hasRoutineChanges()) {
        val routineName = s.workoutName.ifBlank { "routine" }
        Panel {
            Kicker("ADAPTED SESSION")
            Text("You swapped or changed exercises during this workout. Save the updated order to $routineName?", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Secondary("Save changes to $routineName") {
                if (s.saveWorkoutOrderToRoutine()) n.notify("Saved updated exercises to $routineName")
            }
        }
    }
}

@Composable
fun ExerciseSwapSheet(
    currentExercise: Exercise,
    s: PrototypeState,
    excludeNames: Set<String>,
    standalone: Boolean = false,
    onSwap: (Exercise) -> Unit,
    onBrowseAll: () -> Unit,
    onClose: () -> Unit,
) {
    val path = ProgressionPaths.firstOrNull { currentExercise.name in it.movements }
    val earlier = path?.movements?.takeWhile { it != currentExercise.name }?.asReversed().orEmpty()
    val alternatives = remember(currentExercise, s.trainingMode, s.homeGear, s.trainingEquipment().toList(), s.exercises.toList(), excludeNames) {
        suggestedAlternativesFor(
            target = currentExercise,
            allExercises = s.exercises,
            mode = s.trainingMode,
            homeGear = s.homeGear,
            gymGear = s.trainingEquipment(),
            excludeNames = excludeNames,
            limit = s.exercises.size,
            requireEquivalent = true,
        ).sortedBy { alternative -> earlier.indexOf(alternative.name).takeIf { it >= 0 } ?: Int.MAX_VALUE }
    }
    val equipmentChoices = alternatives.map(Exercise::equipmentLabel).distinctBy{it.lowercase()}.sorted()
    var equipment by remember(currentExercise.name) { mutableStateOf("All equipment") }
    var filterOpen by remember(currentExercise.name) { mutableStateOf(false) }
    val shown = alternatives.filter { equipment !in equipmentChoices || it.equipmentLabel().equals(equipment,ignoreCase=true) }.take(5)
    val content: @Composable ColumnScope.() -> Unit = {
        Kicker("SWAP · ${currentExercise.displayName()}", red = true)
        if (standalone) {
            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) { Text("Close", fontSize = 12.sp) }
        }
        if (alternatives.isEmpty()) {
            Text("No automatic match for your current setup. Browse the full library below.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Box {
                Secondary("Equipment · ${equipment.takeIf { it in equipmentChoices } ?: "All"}", Modifier.fillMaxWidth()) {
                    filterOpen = true
                }
                DropdownMenu(expanded = filterOpen, onDismissRequest = { filterOpen = false }) {
                    (listOf("All equipment") + equipmentChoices).forEach { item ->
                        DropdownMenuItem(text = { Text(item) }, onClick = { equipment = item; filterOpen = false })
                    }
                }
            }
            shown.forEach { alt ->
                val targetLabel = muscleTargetsFor(alt.name)?.primaryLabel() ?: alt.muscle
                val level = if (alt.name in earlier) "${alt.difficulty} · Easier variation" else alt.difficulty
                Row(
                    Modifier.fillMaxWidth().clip(TileShape).background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, TileShape)
                        .clickable { onSwap(alt) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExerciseThumbnail(alt,Modifier.size(44.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(alt.displayName(), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(level, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${alt.equipmentLabel()} · $targetLabel", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Use", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = signalInk())
                }
            }
        }
        Secondary("Browse all exercises...") { onBrowseAll() }
    }
    if (standalone) {
        Panel(accent = true, content = content)
    } else {
        Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            content()
        }
    }
}

@Composable
fun ExerciseLibraryRow(e:Exercise,action:String,onPreview:()->Unit,onClick:()->Unit) {
    val targetLine = remember(e.name, e.muscle) {
        muscleTargetsFor(e.name)?.primaryLabel()?.takeIf { it.isNotBlank() } ?: e.muscle
    }
    Row(
        Modifier.fillMaxWidth().clip(TileShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp,MaterialTheme.colorScheme.outlineVariant,TileShape)
            .clickable(onClick=onPreview).padding(12.dp),
        verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(12.dp)
    ) {
        ExerciseThumbnail(e,Modifier.size(42.dp))
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(e.displayName(),fontWeight=FontWeight.SemiBold,fontSize=15.sp)
            Text(
                "$targetLine · ${e.equipmentLabel()}",
                fontSize=12.sp,
                color=MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines=1,
                overflow=TextOverflow.Ellipsis
            )
            Kicker(if(e.animationSpec()!=null)"3D GUIDE · ${e.muscle.uppercase()}" else "CUSTOM · ${e.muscle.uppercase()}", red = e.animationSpec()!=null)
        }
        if(action=="How to")Glyph("chevron",Modifier.size(14.dp))
        else TextButton(onClick=onClick,modifier=Modifier.heightIn(min=48.dp)){Text(action,fontSize=12.sp,fontWeight=FontWeight.SemiBold)}
    }
}
