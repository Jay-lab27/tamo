package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import kotlin.math.*

@Composable
fun ProgressEditingPage(screen:Screen,s:PrototypeState,n:Navigator){
    when(screen.route){
        Route.ExerciseProgress->{
            var currentExerciseName by remember(screen.arg) { mutableStateOf(s.exercises.find{it.name==screen.arg}?.name ?: s.exercises.first().name) }
            val e=s.exercises.find{it.name==currentExerciseName}?:s.exercises.first()
            val exMapping = remember(e.name, e.muscle) { exerciseAnatomyMapping(e.name, e.muscle) }
            val femaleProg = remember(s.gender, s.exerciseAthlete) {
                s.exerciseAthlete == ExerciseAthleteVariant.Female || s.gender.equals("Female", ignoreCase = true)
            }
            Kicker("${e.muscle.uppercase()} · ${e.equipmentLabel().uppercase()}", red = true)
            Heading(e.displayName(),"Completed working sets, progression & target muscle involvement.")
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(TileShape)
                    .background(androidx.compose.ui.graphics.Color(0xFF0E0F13))
                    .border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.13f), TileShape)
                    .clickable { n.go(Route.Exercise, e.name) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnatomicalSilhouetteStripPreview(femaleProg, exMapping)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("TARGET MUSCLES", fontFamily = LocalTamoType.current.mono, fontSize = 9.5.sp, letterSpacing = 1.sp, color = signalInk(), fontWeight = FontWeight.Bold)
                    Text(exMapping.primaryLabel, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = androidx.compose.ui.graphics.Color.White)
                    if (exMapping.supportingLabel.isNotBlank()) {
                        Text("Supporting: ${exMapping.supportingLabel}", fontSize = 11.sp, color = androidx.compose.ui.graphics.Color(0xFFA0A0AA))
                    }
                }
                Text("Guide →", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = signalInk())
            }
            val recordedNames = remember(s.savedWorkouts.size) {
                s.savedWorkouts.flatMap { it.sets.keys }.distinct().ifEmpty { s.exercises.take(10).map { it.name } }
            }
            SearchChoice("Switch exercise", e.displayName(), recordedNames) { chosen -> currentExerciseName = chosen }
            var period by remember{mutableStateOf("Lifetime")};Chips(listOf("Week","Month","Year","Lifetime"),period){period=it}
            val points=s.exercisePoints(e.name,period);val tracking=e.tracking()
            val metrics=when(tracking){SetTracking.LoadAndReps->listOf("Top load","Est. 1RM","Volume","Best reps");SetTracking.LoadAndSeconds->listOf("Top load","Longest hold");SetTracking.Seconds->listOf("Longest hold");SetTracking.Reps->listOf("Best reps")}
            var metric by remember(e.name){mutableStateOf(metrics.first())};Chips(metrics,metric){metric=it}
            val wUnit = normalizeWeightUnit(s.weightUnit)
            fun value(p:ExercisePoint)=when(metric){
                "Top load"->convertKgToDisplayValue(p.load, wUnit)
                "Est. 1RM"->convertKgToDisplayValue(p.rows.mapNotNull{it.estimated1RmKg()}.maxOrNull()?:0.0, wUnit)
                "Volume"->convertKgToDisplayValue(p.volume, wUnit)
                "Longest hold"->p.seconds.toDouble()
                else->p.reps.toDouble()
            }
            val unit=when(metric){"Top load","Est. 1RM","Volume"->wUnit;"Longest hold"->"sec";else->"reps"}
            if(points.isEmpty())Empty("Your first point starts here","Save a completed working set for this exercise to build its progress history.")
            else {
                val recentPoints = points.takeLast(20)
                val labels = recentPoints.map { p -> if (p.workout.timestamp > 0) shortDay(localDay(p.workout.timestamp)) else "Session" }
                Panel(dark = true) {
                    Stat(number(points.maxOf(::value)),"BEST IN PERIOD",unit)
                    Text("${points.size} saved sessions · ${periodLabel(period).lowercase()}",fontSize=12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlexInteractiveLineChart(recentPoints.map(::value), labels, unit, heightDp = 148)
                }
                if(points.size>=2){val current=value(points.last());val previous=value(points[points.lastIndex-1]);val delta=current-previous
                    Text("Latest: ${number(current)} $unit · previous: ${number(previous)} $unit · change: ${if(delta>0)"+" else ""}${number(delta)} $unit",fontWeight=FontWeight.SemiBold)
                }
                Text(s.progressionNote(e.name),fontSize=13.sp)
                Text("Warm-up sets are excluded. Loads use the exercise's logged-load convention.",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Section("Session history")
                points.asReversed().forEach{p->
                    val topRow = when (metric) {
                        "Best reps", "Longest hold" -> p.rows.maxByOrNull { r -> r.reps.toIntOrNull() ?: 0 }
                        "Est. 1RM" -> p.rows.maxByOrNull { r -> r.estimated1RmKg() ?: 0.0 }
                        else -> p.rows.maxByOrNull { r -> r.kg.toDoubleOrNull() ?: r.reps.toDoubleOrNull() ?: 0.0 }
                    }
                    val topLabel = topRow?.let { r ->
                        when (tracking) {
                            SetTracking.LoadAndReps -> "${kgTextToDisplay(r.kg, wUnit).ifBlank{"0"}} $wUnit × ${r.reps}"
                            SetTracking.LoadAndSeconds -> "${kgTextToDisplay(r.kg, wUnit).ifBlank{"0"}} $wUnit · ${r.reps}s"
                            SetTracking.Seconds -> "${r.reps} sec"
                            SetTracking.Reps -> "${r.reps} reps"
                        }
                    } ?: "${number(value(p))} $unit"
                    MenuRow(p.workout.title,"${if(p.workout.timestamp>0)shortDay(localDay(p.workout.timestamp)) else "Date unavailable"} · Top: $topLabel · ${p.rows.size} working sets","calendar"){n.go(Route.HistoryDetail,p.workout.id)}
                }
            }
            Secondary("Open form guide"){n.go(Route.Exercise,e.name)}
        }
        Route.SessionEdit->{
            val workout=s.savedWorkouts.find{it.id==screen.arg};val activity=s.savedActivities.find{it.id==screen.arg};val entry=s.sessions.find{it.id==screen.arg}
            if(workout==null&&activity==null){Heading("Detailed record unavailable.","This summary does not contain editable sets or activity measurements.");Secondary("Back to history"){n.back()};return}
            val timestamp=workout?.timestamp?:activity!!.timestamp
            var title by remember{mutableStateOf(entry?.title?:workout?.title?:activity!!.type)}
            var day by remember{mutableStateOf(if(timestamp>0)localDay(timestamp) else localDay())}
            var time by remember{mutableStateOf(if(timestamp>0)localTime(timestamp) else localTime(epochMillis()))}
            var duration by remember{mutableStateOf(((workout?.duration?:activity!!.duration)/60).toString())};var remainingSeconds by remember{mutableStateOf(((workout?.duration?:activity!!.duration)%60).toString())}
            var notes by remember{mutableStateOf(workout?.notes?:activity!!.notes)}
            var type by remember{mutableStateOf(activity?.type?:"Walking")};var metric by remember{mutableStateOf(activity?.metric?.toString().orEmpty())}
            val rows=remember{mutableStateMapOf<String,List<SetRow>>().apply{workout?.sets?.filterValues{it.isNotEmpty()}?.let{putAll(it)}}}
            var recentlyAdded by remember{mutableStateOf("")}
            var error by remember{mutableStateOf("")}
            val hasChanges = remember(title, day, time, duration, remainingSeconds, notes, type, metric, rows.toMap()) {
                val origDuration = workout?.duration ?: activity!!.duration
                val origDay = if (timestamp > 0) localDay(timestamp) else localDay()
                val origTime = if (timestamp > 0) localTime(timestamp) else localTime(epochMillis())
                title != (entry?.title ?: workout?.title ?: activity!!.type) ||
                    day != origDay || time != origTime ||
                    duration != (origDuration / 60).toString() ||
                    remainingSeconds != (origDuration % 60).toString() ||
                    notes != (workout?.notes ?: activity!!.notes) ||
                    (workout != null && rows.toMap() != workout.sets.filterValues { it.isNotEmpty() }) ||
                    (activity != null && (type != activity.type || metric != activity.metric?.toString().orEmpty()))
            }
            DisposableEffect(hasChanges) {
                n.backGuard = if (hasChanges) {
                    {
                        n.confirm("Discard these edits?","Your saved session will stay unchanged.","Discard edits"){n.forceBack()}
                        true
                    }
                } else null
                onDispose { n.backGuard = null }
            }
            Heading("Make the record right.","Corrections update your statistics. The original XP and coin award stays unchanged.")
            if(timestamp<=0)Text("The original date was unavailable. Choose the actual session date before saving.",fontSize=12.sp)
            Field("Session title",title){title=it}
            DateChoice(day){day=it}
            ReminderTimeChoice(time, { time = it }, label = "Session time · $time")
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Field("Minutes",duration,Modifier.weight(1f),keyboardType=KeyboardType.Number){duration=it.filter(Char::isDigit).take(5)}
                Field("Seconds",remainingSeconds,Modifier.weight(1f),keyboardType=KeyboardType.Number){remainingSeconds=it.filter(Char::isDigit).take(2)}
            }
            Field("Session notes · optional",notes,singleLine=false){notes=it}
            if(workout!=null){
                Section("Completed sets")
                rows.keys.toList().forEachIndexed{exIdx,name->val e=s.exercises.find{it.name==name};val tracking=e?.tracking()?:SetTracking.LoadAndReps
                    val setList = rows[name].orEmpty()
                    val hasInvalidSet = setList.any { !it.validFor(e) }
                    var expanded by remember(name){mutableStateOf(rows.size<=2 || exIdx==0 || name==recentlyAdded || hasInvalidSet)}
                    LaunchedEffect(hasInvalidSet, recentlyAdded) {
                        if (hasInvalidSet || name == recentlyAdded) expanded = true
                    }
                    Panel(accent = hasInvalidSet){
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable{expanded=!expanded}.padding(vertical = 4.dp), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.SpaceBetween){
                            Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(2.dp)){
                                Text(e?.displayName()?:name,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
                                Text(
                                    if (hasInvalidSet) "${setList.size} sets · Needs valid values" else "${setList.size} ${if(setList.size==1)"set" else "sets"}",
                                    fontFamily=LocalTamoType.current.mono, fontSize=11.sp,
                                    color=if (hasInvalidSet) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(if(expanded)"Hide" else "Edit", fontFamily=LocalTamoType.current.mono, fontSize=11.sp, color=signalInk())
                        }
                        if(expanded){
                            e?.loadNote()?.takeIf{it.isNotBlank()}?.let{Text(it,fontSize=11.sp)}
                            if(e?.unilateral()==true)Text("Repetitions or seconds are per side. Both sides are included in totals.",fontSize=11.sp)
                            val editUnit = normalizeWeightUnit(s.weightUnit)
                            setList.forEachIndexed{i,row->
                                Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.SpaceBetween){
                                    Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                        Kicker("SET ${i+1}")
                                        val kindLabel = when (row.kind) { SetKind.Working -> "Working"; SetKind.WarmUp -> "Warm-up"; SetKind.DropSet -> "Drop set" }
                                        ChipPill(kindLabel, row.kind==SetKind.Working){
                                            val nextKind = when (row.kind) { SetKind.Working -> SetKind.WarmUp; SetKind.WarmUp -> SetKind.DropSet; SetKind.DropSet -> SetKind.Working }
                                            rows[name]=rows[name].orEmpty().mapIndexed{j,r->if(i==j)r.copy(kind=nextKind)else r}
                                        }
                                        if (row.kind != SetKind.WarmUp) {
                                            ChipPill(if (row.rpe.isBlank()) "RPE" else "RPE ${row.rpe}", row.rpe.isNotBlank()) {
                                                val nextRpe = when (row.rpe) { "" -> "6"; "6" -> "7"; "7" -> "8"; "8" -> "9"; "9" -> "10"; else -> "" }
                                                rows[name]=rows[name].orEmpty().mapIndexed{j,r->if(i==j)r.copy(rpe=nextRpe)else r}
                                            }
                                        }
                                    }
                                    TextButton(onClick={
                                        val remaining=rows[name].orEmpty().filterIndexed{j,_->i!=j}
                                        if(remaining.isEmpty()) n.confirm("Remove ${e?.displayName() ?: name}?","Removing the last set removes this exercise from the session.","Remove"){rows.remove(name)}
                                        else rows[name]=remaining
                                    }, modifier=Modifier.heightIn(min=48.dp), contentPadding=PaddingValues(horizontal=8.dp)){Text("Remove", fontSize=12.sp, color=MaterialTheme.colorScheme.onSurfaceVariant)}
                                }
                                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                    if(tracking.loaded())LoadField(kgText=row.kg,unit=editUnit,modifier=Modifier.weight(1f),label="Load · $editUnit"){v->rows[name]=rows[name].orEmpty().mapIndexed{j,r->if(i==j)r.copy(kg=v)else r}}
                                    Field(if(tracking.timed())"Duration · seconds" else "Repetitions",row.reps,Modifier.weight(1f),keyboardType=KeyboardType.Number){v->rows[name]=rows[name].orEmpty().mapIndexed{j,r->if(i==j)r.copy(reps=v.filter(Char::isDigit))else r}}
                                }
                                if(!row.validFor(e))Text("Enter valid positive reps/seconds and a non-negative load.",color=MaterialTheme.colorScheme.error,fontSize=12.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically){
                                TextButton(onClick={rows[name]=rows[name].orEmpty()+SetRow(e?.weight?:"0",e?.reps?:"10",true)},modifier=Modifier.heightIn(min=48.dp)){Text("+ Add set")}
                                TextButton(onClick={n.confirm("Remove ${e?.displayName() ?: name}?","Its sets will be removed from this session.","Remove"){rows.remove(name)}},modifier=Modifier.heightIn(min=48.dp)){Text("Remove exercise", color=MaterialTheme.colorScheme.error)}
                            }
                        }
                    }
                }
                SearchChoice("Add exercise","",s.exercises.map{it.name}.filter{it !in rows}){name->
                    val e=s.exercises.first{it.name==name}
                    recentlyAdded = name
                    rows[name]=listOf(SetRow(e.weight,e.reps,true,if(e.purpose()==ExercisePurpose.WarmUp)SetKind.WarmUp else SetKind.Working))
                }
            } else {
                SearchChoice("Activity type",type,ActivityTypes){if(it!=type){type=it;metric=""}}
                val def=activityDefinition(type)
                if(def.metric!=ActivityMetric.Time)Field("${def.metric.label} · ${def.metric.unit} (optional)",metric,keyboardType=KeyboardType.Decimal){metric=it}
                Text("Changing the activity type clears its old measurement. Leave it blank if you did not measure it.",fontSize=12.sp)
            }
            val minutes=duration.toIntOrNull();val remainder=remainingSeconds.toIntOrNull();val seconds=if(minutes!=null&&minutes in 0..10080&&remainder!=null&&remainder in 0..59)minutes*60+remainder else 0
            val chosenTimestamp=if(timestamp>0&&day==localDay(timestamp)&&time==localTime(timestamp))timestamp else if(validTime(time))localTimestamp(day,time) else null
            val valid=title.isNotBlank()&&title.length<=120&&notes.length<=4000&&seconds in 1..604800&&chosenTimestamp!=null&&chosenTimestamp in 1..epochMillis()&&
                (if(workout!=null)rows.isNotEmpty()&&rows.all{(name,sets)->sets.isNotEmpty()&&sets.all{it.validFor(s.exercises.find{e->e.name==name})}} else metric.isBlank()||activityDefinition(type).metric==ActivityMetric.Time||activityDefinition(type).parseMetric(metric)!=null)
            if(!valid)Text("Check the title, date/time, positive duration and all set or measurement values. Future dates are not allowed.",fontSize=12.sp,color=MaterialTheme.colorScheme.error)
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
            Primary("Save session changes",signal=true,enabled=valid){
                val saved=if(workout!=null)s.updateWorkout(workout.id,title,seconds,notes,chosenTimestamp!!,rows.toMap()) else s.updateActivity(activity!!.id,title,type,seconds,metric,notes,chosenTimestamp!!)
                if(saved){n.backGuard=null;n.forceBack();n.notify("Session corrected · rewards unchanged")}else error="The record could not be saved. Check its values and try again."
            }
            TextButton(onClick={n.confirm("Discard these edits?","Your saved session will stay unchanged.","Discard edits"){n.forceBack()}},modifier=Modifier.heightIn(min=48.dp)){Text("Cancel changes")}
        }
        else->Unit
    }
}

@Composable private fun TrendLine(values:List<Double>,labels:List<String>,unit:String){
    val accent=MaterialTheme.colorScheme.primary;val grid=MaterialTheme.colorScheme.outlineVariant
    val low=values.minOrNull()?:0.0;val high=values.maxOrNull()?:0.0
    var selectedIdx by remember(values) { mutableIntStateOf(values.lastIndex.coerceAtLeast(0)) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Kicker("${number(low)} — ${number(high)} $unit")
        if (values.isNotEmpty()) {
            val idx = selectedIdx.coerceIn(0, values.lastIndex)
            Text("${labels.getOrElse(idx) { "" }} · ${number(values[idx])} $unit", fontFamily = LocalTamoType.current.mono, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accent)
        }
    }
    Canvas(Modifier.fillMaxWidth().height(150.dp).semantics{contentDescription="Session trend: ${values.joinToString{number(it)}} $unit"}){
        val pad=12.dp.toPx();val height=size.height-2*pad;val width=size.width-2*pad
        repeat(3){i->val y=pad+height*i/2;drawLine(grid,Offset(pad,y),Offset(size.width-pad,y),1.dp.toPx())}
        val points=values.mapIndexed{i,v->Offset(if(values.size==1)size.width/2 else pad+width*i/(values.size-1),if(high==low)size.height/2 else pad+height*(1-(v-low)/(high-low)).toFloat())}
        points.zipWithNext().forEach{(a,b)->drawLine(accent,a,b,2.dp.toPx())};points.forEachIndexed{i,pt->drawCircle(accent,if(i==selectedIdx)5.dp.toPx() else 3.dp.toPx(),pt)}
    }
    if (labels.size >= 2) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(labels.first(), fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(labels.last(), fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (values.size > 1) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            values.forEachIndexed { idx, _ ->
                ChipPill(labels.getOrElse(idx) { "#${idx + 1}" }, idx == selectedIdx) { selectedIdx = idx }
            }
        }
    }
}
