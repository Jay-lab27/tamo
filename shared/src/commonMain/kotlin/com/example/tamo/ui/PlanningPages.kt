package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateChoice(day:String,onChange:(String)->Unit) {
    var open by remember{mutableStateOf(false)}
    Secondary("Date · ${shortDay(day)}"){open=true}
    if(!open) return
    val picker=rememberDatePickerState(initialSelectedDateMillis=dayNumber(day)*86400000L,yearRange=1900..2199)
    DatePickerDialog(
        onDismissRequest={open=false},
        confirmButton={TextButton(onClick={picker.selectedDateMillis?.let{onChange(dayFromNumber((it/86400000).toInt()))};open=false},enabled=picker.selectedDateMillis!=null){Text("Use date")}},
        dismissButton={TextButton(onClick={open=false}){Text("Cancel")}}
    ){DatePicker(picker)}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimeChoice(time: String, onChange: (String) -> Unit, label: String = "Reminder time · $time") {
    var open by remember { mutableStateOf(false) }
    Secondary(label) { open = true }
    if (open) {
        val h = time.substringBefore(":").toIntOrNull()?.coerceIn(0, 23) ?: 18
        val m = time.substringAfter(":", "0").toIntOrNull()?.coerceIn(0, 59) ?: 0
        var is24Hour by remember { mutableStateOf(false) }
        key(is24Hour) {
            val picker = rememberTimePickerState(h, m, is24Hour = is24Hour)
            AlertDialog(
                onDismissRequest = { open = false },
                title = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Choose time")
                        TextButton(onClick = { is24Hour = !is24Hour }) {
                            Text(if (is24Hour) "Use AM/PM" else "Use 24h")
                        }
                    }
                },
                text = { TimeInput(picker) },
                confirmButton = {
                    TextButton(onClick = {
                        onChange("${picker.hour.toString().padStart(2, '0')}:${picker.minute.toString().padStart(2, '0')}")
                        open = false
                    }) { Text("Use time") }
                },
                dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchChoice(label:String,selected:String,options:List<String>,onChange:(String)->Unit) {
    var open by remember{mutableStateOf(false)};var query by remember{mutableStateOf("")}
    Secondary("$label · ${selected.ifBlank{"Choose"}}",Modifier.semantics { stateDescription=if(open) "Open" else "Closed" }){open=true}
    if(open){
        ModalBottomSheet(onDismissRequest = { open = false; query = "" }, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Heading(label)
                Field("Search ${label.lowercase()}",query){query=it}
                val found=options.filter{it.contains(query,true)}
                Kicker(if (found.size > 40) "Showing 40 of ${found.size} — refine search" else "${found.size} ${if(found.size==1)"choice" else "choices"}")
                found.take(40).forEach{name->SelectOption(name,name==selected){onChange(name);open=false;query=""}}
                if(found.isEmpty()) {
                    Text("No matching ${label.lowercase()} choices.")
                    if(query.isNotBlank()) TextButton(onClick={query=""},modifier=Modifier.heightIn(min=48.dp)){Text("Clear search")}
                }
            }
        }
    }
}

@Composable
fun PlanningPage(screen:Screen,s:PrototypeState,n:Navigator) {
    when(screen.route){
        Route.Planner->{
            Heading("Make room for movement.","Plan workouts, activities and rest days. Completed logs stay separate from plans.")
            var week by remember{mutableStateOf(weekStart(localDay()))}
            val thisWeek = weekStart(localDay())
            val suppressedWeeks = remember { mutableStateListOf<String>() }
            LaunchedEffect(week, s.setupCompleted, s.weeklyTargets.workouts, s.trainingMode, s.restDays.toList()) {
                if (week > thisWeek && s.setupCompleted && s.weeklyTargets.workouts > 0 && week !in suppressedWeeks) {
                    val hasAnyInWeek = s.plans.any { it.day >= week && it.day < plusDays(week, 7) }
                    if (!hasAnyInWeek) {
                        s.ensurePersonalizedWeekPlan(week)
                    }
                }
            }
            Panel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick={week=plusDays(week,-7)}, modifier=Modifier.heightIn(min=48.dp), contentPadding=PaddingValues(horizontal=8.dp)){Text("← Prev", fontSize=12.5.sp, softWrap=false)}
                    Column(Modifier.weight(1f).heightIn(min=48.dp).clickable{week=thisWeek}, horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
                        val rangeLabel = "${shortDay(week).substringAfter(" · ")} — ${shortDay(plusDays(week,6)).substringAfter(" · ")}"
                        Text(
                            rangeLabel.uppercase(),
                            fontFamily = LocalTamoType.current.mono,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (week == thisWeek) signalInk() else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                        if(week != thisWeek) Text("Tap for this week", fontSize=10.5.sp, color=signalInk(), maxLines=1, softWrap=false)
                    }
                    TextButton(onClick={week=plusDays(week,7)}, modifier=Modifier.heightIn(min=48.dp), contentPadding=PaddingValues(horizontal=8.dp)){Text("Next →", fontSize=12.5.sp, softWrap=false)}
                }
            }
            val entries=s.plans.filter{it.day>=week&&it.day<plusDays(week,7)}
            StatPair(entries.count{it.kind!=PlanKind.Rest&&!it.skipped}.toString(),"PLANNED SESSIONS",entries.count{it.logId.isNotBlank()}.toString(),"COMPLETED")
            GroupedPanel {
                (0..6).forEach{offset->val day=plusDays(week,offset);val plans=entries.filter{it.day==day}
                    val logged=s.savedWorkouts.count{it.timestamp>0&&localDay(it.timestamp)==day}+s.savedActivities.count{it.timestamp>0&&localDay(it.timestamp)==day}
                    val isToday = day == localDay()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (isToday) Signal.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable{n.go(Route.PlanDay,day)}
                            .padding(start=14.dp, end=6.dp, top=10.dp, bottom=10.dp),
                        verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(10.dp)
                    ){
                        if (isToday) {
                            Box(Modifier.width(3.dp).height(34.dp).clip(CircleShape).background(Signal))
                        }
                        Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(3.dp)){
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Kicker(if(isToday)"TODAY · ${shortDay(day)}" else shortDay(day), modifier = Modifier.weight(1f), red=isToday)
                                Text("${plans.size} planned · $logged logged",fontFamily=LocalTamoType.current.mono,fontSize=9.5.sp,maxLines=1,softWrap=false,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val summary = if (plans.isEmpty()) "Keep it open" else plans.joinToString(" + ") { p ->
                                val tag = when {
                                    p.logId.isNotBlank() -> " · DONE"
                                    p.skipped -> " · SKIPPED"
                                    else -> ""
                                }
                                (if (p.kind == PlanKind.Rest) "Rest day" else p.title) + tag
                            }
                            Text(summary,fontWeight=FontWeight.SemiBold,fontSize=15.sp, color=if(plans.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        }
                        if (plans.none { it.kind == PlanKind.Rest }) {
                            IconAction("plus", "Add plan for ${shortDay(day)}") { n.go(Route.PlanEdit, "date:$day") }
                        } else {
                            IconAction("calendar", "View rest day ${shortDay(day)}") { n.go(Route.PlanDay, day) }
                        }
                    }
                    if(offset < 6) HorizontalDivider(Modifier.padding(horizontal=14.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }
            val defaultAddDay = if (week == thisWeek) localDay() else week
            Primary("Add to plan", signal = true){n.go(Route.PlanEdit,"date:$defaultAddDay")}
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Secondary("Auto-fill from setup", Modifier.weight(1f)){
                    val unlogged = s.plans.count { it.day >= week && it.day < plusDays(week, 7) && it.logId.isBlank() }
                    fun applyAutoFill() {
                        suppressedWeeks.remove(week)
                        val targetDays = (0..6).map { plusDays(week, it) }.toSet()
                        s.plans.removeAll { it.day in targetDays && it.logId.isBlank() }
                        s.ensurePersonalizedWeekPlan(week)
                        n.notify("Week updated from your ${s.trainingMode.label.lowercase()} setup")
                    }
                    if (unlogged > 0) {
                        n.confirm("Auto-fill this week?", "Replaces unstarted plans in this week with your ${s.weeklyTargets.workouts}-day ${s.trainingMode.label.lowercase()} split.", "Auto-fill") { applyAutoFill() }
                    } else applyAutoFill()
                }
                val clearable = entries.count { it.logId.isBlank() }
                if (clearable > 0) {
                    Secondary("Clear week", Modifier.weight(1f)) {
                        n.confirm("Clear this week's plans?", "Removes $clearable unlogged plan${if (clearable == 1) "" else "s"} for this week.", "Clear") {
                            suppressedWeeks.add(week)
                            val targetDays = (0..6).map { plusDays(week, it) }.toSet()
                            s.plans.removeAll { it.day in targetDays && it.logId.isBlank() }
                        }
                    }
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Secondary("Weekly goals", Modifier.weight(1f)){n.go(Route.FitnessGoals)}
                Secondary("Reminders", Modifier.weight(1f)){n.go(Route.Reminders)}
            }
        }
        Route.PlanDay->{
            val day=screen.arg.takeIf(::validDay)?:localDay();Heading(shortDay(day),day)
            val plans=s.plans.filter{it.day==day}
            val hasRestDay = plans.any { it.kind == PlanKind.Rest }
            if(plans.isEmpty())Empty("Your day, your choice","Add a workout, an activity or a rest day.")
            plans.forEach{p->Panel{
                Kicker(when{p.logId.isNotBlank()->"COMPLETED";p.skipped->"SKIPPED";p.kind==PlanKind.Rest->"REST DAY";else->"PLANNED"},red=p.logId.isNotBlank())
                Text(p.title,fontSize=20.sp,fontWeight=FontWeight.SemiBold)
                if(p.notes.isNotBlank())Text(p.notes)
                if (!p.skipped && p.logId.isBlank()) p.reminderTime?.let { Text("Reminder · $it", fontSize = 13.sp) }
                when{
                    p.logId.isNotBlank()->Secondary("View completed session"){n.go(Route.HistoryDetail,p.logId)}
                    p.kind!=PlanKind.Rest&&!p.skipped->Primary("Start planned session", signal = true){n.go(if(p.kind==PlanKind.Workout)Route.WorkoutPrep else Route.ActivityPrep,"plan:${p.id}")}
                }
                if(p.logId.isBlank()){
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick={n.go(Route.PlanEdit,p.id)},modifier=Modifier.heightIn(min=48.dp)){Text(if(p.kind==PlanKind.Rest) "Swap to workout" else "Edit")}
                        if(p.kind!=PlanKind.Rest)TextButton(onClick={val i=s.plans.indexOf(p);s.plans[i]=p.copy(skipped=!p.skipped)},modifier=Modifier.heightIn(min=48.dp)){Text(if(p.skipped)"Restore" else "Skip")}
                        TextButton(onClick={n.confirm("Remove this plan?","Saved workout and activity logs will be kept.","Remove"){s.plans.removeAll{it.id==p.id}}},modifier=Modifier.heightIn(min=48.dp)){Text("Remove", color = MaterialTheme.colorScheme.error)}
                    }
                } else {
                    TextButton(onClick={n.confirm("Remove this plan?","Saved workout and activity logs will be kept.","Remove"){s.plans.removeAll{it.id==p.id}}},modifier=Modifier.heightIn(min=48.dp)){Text("Remove plan")}
                }
            }}
            if (hasRestDay) {
                Text("A rest day is active on this date. Remove it to schedule training.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Primary("Plan this day", signal = plans.isEmpty()){n.go(Route.PlanEdit,"date:$day")}
            }
            val logs=s.sessions.filter{entry->s.savedWorkouts.any{it.id==entry.id&&it.timestamp>0&&localDay(it.timestamp)==day}||s.savedActivities.any{it.id==entry.id&&it.timestamp>0&&localDay(it.timestamp)==day}}
            Section("Saved sessions");if(logs.isEmpty())Text("No completed sessions for this date.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            logs.forEach{SessionRow(it){n.go(Route.HistoryDetail,it.id)}}
        }
        Route.PlanEdit->{
            val original=s.plans.find{it.id==screen.arg}
            val finishedWorkout = screen.arg.takeIf { it.startsWith("after-workout:") }
                ?.removePrefix("after-workout:")?.let { id -> s.savedWorkouts.firstOrNull { it.id == id } }
            var day by remember(screen){mutableStateOf(original?.day ?: when {
                finishedWorkout != null -> s.nextWorkoutPlanDay()
                else -> screen.arg.removePrefix("date:").takeIf(::validDay) ?: localDay()
            })}
            var kind by remember(screen){mutableStateOf(original?.kind?:PlanKind.Workout)}
            val catalog=(s.routines+DemoRoutines).distinctBy{it.name}
            val compatible=s.starterRoutineCandidates()
            val remaining=catalog.filter{it !in compatible && (s.experience != "Beginner" || it.minutes <= 60)}
            val routines=compatible+remaining
            val workoutRoutines = if (finishedWorkout == null) routines else routines.filter { s.routineForWorkout(it.name) != null }
            var routine by remember(screen){mutableStateOf(original?.title?.takeIf{original.kind==PlanKind.Workout} ?: when {
                finishedWorkout != null -> s.routineForWorkout(finishedWorkout.title)?.name.orEmpty()
                screen.arg.startsWith("routine:") -> screen.arg.removePrefix("routine:").takeIf { target -> routines.any { it.name == target } }.orEmpty().ifBlank { routines.firstOrNull()?.name.orEmpty() }
                else -> routines.firstOrNull()?.name.orEmpty()
            })}
            var activity by remember{mutableStateOf(original?.title?.takeIf{original.kind==PlanKind.Activity}?:"Walking")}
            var notes by remember{mutableStateOf(original?.notes.orEmpty())};var error by remember{mutableStateOf("")}
            val reminders = LocalReminders.current
            var remind by remember(screen) { mutableStateOf(original?.reminderTime != null) }
            var reminderTime by remember(screen) { mutableStateOf(original?.reminderTime ?: "18:00") }
            if (finishedWorkout != null) Heading("Plan your next workout", "Choose a date. Your workout will appear on Home.")
            else Heading(if(original==null)"A plan for your day." else "Adjust your plan.","Plans do not earn XP. Completed and saved sessions do.")
            if(original?.logId?.isNotBlank()==true){Text("This plan is completed. Edit its saved session from history.");Secondary("View saved session"){n.go(Route.HistoryDetail,original.logId)}}
            else {
                DateChoice(day){day=it}
                if (finishedWorkout == null) {
                    val kindLabel = { k: PlanKind -> when (k) { PlanKind.Workout -> "Strength workout"; PlanKind.Activity -> "Cardio & walk"; PlanKind.Rest -> "Rest day" } }
                    Chips(PlanKind.entries.map(kindLabel), kindLabel(kind)) { picked ->
                        kind = PlanKind.entries.first { kindLabel(it) == picked }
                    }
                }
                when(kind){PlanKind.Workout->SearchChoice("Routine",routine,workoutRoutines.map{it.name}){routine=it};PlanKind.Activity->SearchChoice("Activity",activity,ActivityTypes){activity=it};PlanKind.Rest->Panel{Text("Rest is part of the plan.");Text("A rest day cannot also contain planned training. Saved logs remain visible.",fontSize=12.sp)}}
                val supportsReminder = (kind == PlanKind.Workout || kind == PlanKind.Activity) && reminders.supported
                val activeReminder = supportsReminder && remind
                if (supportsReminder) {
                    ToggleRow("Remind me", remind) { remind = it }
                    if (remind) {
                        ReminderTimeChoice(reminderTime, { reminderTime = it })
                        if (!reminders.allowed) {
                            Text("Allow notifications to receive this reminder.", fontSize = 13.sp)
                            TextButton(onClick = reminders::requestPermission, modifier = Modifier.heightIn(min = 48.dp)) { Text("Allow notifications") }
                        }
                    }
                }
                val notesErr = if (notes.length > 4000) "Keep plan notes under 4,000 characters." else ""
                if (finishedWorkout == null) Field("Plan notes · optional",notes,singleLine=false,isError=notesErr.isNotBlank(),supportingText=notesErr){notes=it}
                if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
                val pastDate = finishedWorkout != null && day < localDay()
                if (pastDate) Text("Choose today or a future date.", color = MaterialTheme.colorScheme.error)
                val canSave = notes.length <= 4000 && !pastDate && (finishedWorkout == null || routine.isNotBlank())
                Primary("Save plan", signal = true, enabled = canSave) {
                    if (n.current != screen) return@Primary
                    if (activeReminder && (localTimestamp(day, reminderTime) ?: 0) <= epochMillis()) {
                        error = "Choose a reminder time in the future."
                        return@Primary
                    }
                    val plan=PlannedSession(original?.id?:kotlin.random.Random.nextLong().toString(16),day,kind,when(kind){PlanKind.Workout->routine;PlanKind.Activity->activity;PlanKind.Rest->"Rest day"},notes,
                        reminderTime = reminderTime.takeIf { activeReminder || (kind != PlanKind.Rest && !reminders.supported && remind) })
                    if (s.putPlan(plan)) {
                        n.back()
                        if (activeReminder && !reminders.allowed) n.notify("Plan saved. Enable notifications to receive the reminder.")
                        else if (finishedWorkout == null) n.notify("Plan saved for ${shortDay(day)}")
                    } else {
                        error = if (finishedWorkout != null) "Choose a date without a planned rest day."
                        else "Choose an available routine or activity. Remove a conflicting rest-day plan before adding training, or remove training plans before adding rest."
                    }
                }
            }
        }
        Route.FitnessGoals->{
            val p=s.weekProgress();val t=s.weeklyTargets
            val imperial = s.units == "Imperial"
            val distUnit = if (imperial) "mi" else "km"
            val pDist = if (imperial) p.kilometres * 0.621371 else p.kilometres
            val tDist = if (imperial) t.kilometres * 0.621371 else t.kilometres
            Heading("A little consistency.","Your targets for ${shortDay(weekStart(localDay()))} — ${shortDay(plusDays(weekStart(localDay()),6))}.")
            if(t.workouts>0)GoalProgress("Saved workouts",p.workouts.toDouble(),t.workouts.toDouble(),"workouts")
            if(t.minutes>0)GoalProgress("Active time",p.minutes.toDouble(),t.minutes.toDouble(),"minutes")
            if(t.kilometres>0)GoalProgress("Entered distance",pDist,tDist,distUnit)
            val stepsToday = s.effectiveStepsToday(LocalStepCounter.current.sensorStepsToday)
            Panel(Modifier.clickable { n.go(Route.Steps) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Daily step goal", fontWeight = FontWeight.SemiBold)
                    Text("EDIT →", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = Signal)
                }
                Stat("${number(stepsToday.toDouble())} / ${number(s.dailyStepGoal.toDouble())}", "STEPS TODAY")
                Progress((stepsToday.toFloat() / s.dailyStepGoal.coerceAtLeast(1)).coerceIn(0f, 1f))
            }
            Text("Only saved records count. Planning and sample entries do not add progress.",fontSize=12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Primary("Edit weekly targets", signal = true){n.go(Route.GoalEdit)}
            Secondary("Open weekly planner"){n.go(Route.Planner)}
        }
        Route.GoalEdit->{
            val imperial = s.units == "Imperial"
            val distUnit = if (imperial) "mi" else "km"
            val initialDist = if (imperial) s.weeklyTargets.kilometres * 0.621371 else s.weeklyTargets.kilometres
            Heading("Your pace. Your targets.","Choose what you want to track each week. Set any target to 0 to disable it.")
            var workouts by remember{mutableStateOf(s.weeklyTargets.workouts.toString())}
            var minutes by remember{mutableStateOf(s.weeklyTargets.minutes.toString())}
            var distance by remember{mutableStateOf(number(initialDist).replace(",", ""))}
            val wInt = workouts.toIntOrNull()
            val mInt = minutes.toIntOrNull()
            val dVal = distance.toDoubleOrNull()
            val maxDist = if (imperial) 620.0 else 1000.0
            val wErr = if (wInt == null || wInt !in 0..14) "Enter 0–14 workouts." else ""
            val mErr = if (mInt == null || mInt !in 0..10080) "Enter 0–10,080 minutes." else ""
            val dErr = if (dVal == null || dVal !in 0.0..maxDist) "Enter 0–${maxDist.toInt()} $distUnit." else ""
            Field("Workouts per week (0–14)",workouts, keyboardType = KeyboardType.Number, isError = wErr.isNotBlank(), supportingText = wErr){workouts=it.filter(Char::isDigit).take(2)}
            Field("Active minutes per week (0–10080)",minutes, keyboardType = KeyboardType.Number, isError = mErr.isNotBlank(), supportingText = mErr){minutes=it.filter(Char::isDigit).take(5)}
            Field("Distance per week · $distUnit",distance, keyboardType = KeyboardType.Decimal, isError = dErr.isNotBlank(), supportingText = dErr){distance=it.filter{c->c.isDigit()||c=='.'}}
            val kmConverted = if (imperial && dVal != null) dVal / 0.621371 else (dVal ?: -1.0)
            val target=WeeklyTargets(wInt ?: -1, mInt ?: -1, kmConverted)
            if(wErr.isBlank() && mErr.isBlank() && dErr.isBlank() && !target.valid())Text("Enable at least one target above 0.",color=MaterialTheme.colorScheme.error, fontSize = 12.sp)
            Primary("Save weekly targets",signal=true,enabled=wErr.isBlank()&&mErr.isBlank()&&dErr.isBlank()&&target.valid()){s.weeklyTargets=target;n.back();n.notify("Weekly targets saved")}
        }
        Route.Reminders->{
            val controller=LocalReminders.current
            Heading("Make a little time.","Choose the days and local time for a training reminder.")
            ReminderStatus()
            val plannedReminders = s.workoutReminders()
            if (plannedReminders.isNotEmpty()) {
                Section("Scheduled workout reminders")
                GroupedPanel {
                    plannedReminders.forEachIndexed { idx, wr ->
                        CompactRow(wr.title, "${shortDay(wr.day)} · ${wr.time}", "calendar", divider = idx < plannedReminders.lastIndex) {
                            n.go(Route.PlanEdit, wr.planId)
                        }
                    }
                }
            }
            Section("Weekly recurring reminders")
            if(s.reminders.isEmpty())Empty("No reminders yet","Add a recurring schedule that fits your week.")
            s.reminders.forEach{r->Panel(Modifier.clickable{n.go(Route.ReminderEdit,r.id)}){
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(r.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(r.description(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(r.enabled, onCheckedChange = { checked -> val i = s.reminders.indexOf(r); s.reminders[i] = r.copy(enabled = checked) })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically){
                    Text("Tap card to edit schedule", fontFamily=LocalTamoType.current.mono, fontSize=10.5.sp, color=MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick={n.confirm("Delete this reminder?","This cancels its future alerts.","Delete"){s.reminders.removeAll{it.id==r.id}}}, modifier=Modifier.heightIn(min=48.dp), contentPadding=PaddingValues(horizontal=8.dp)){Text("Delete", color=MaterialTheme.colorScheme.error)}
                }
            }}
            Primary("Add reminder",signal=true,enabled=s.reminders.size<20){n.go(Route.ReminderEdit)}
            if (s.reminders.size >= 20) Text("Maximum of 20 recurring reminders reached. Delete one to add more.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if(controller.supported&&controller.allowed)Secondary("Send test notification"){n.notify(if(controller.preview())"Test notification sent" else "Notifications are blocked. Check device settings.")}
            Text("Alerts use your device's local timezone.",fontSize=12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Route.ReminderEdit->{
            val original=s.reminders.find{it.id==screen.arg};var title by remember{mutableStateOf(original?.title?:"Time to move")};var time by remember{mutableStateOf(original?.time()?:"18:00")};var enabled by remember{mutableStateOf(original?.enabled?:true)}
            val days=remember{mutableStateListOf(*(original?.days?:setOf(1,3,5)).toTypedArray())}
            Heading("A reminder that fits.","Select weekdays and a local time.")
            val titleErr = if (title.isBlank()) "Enter a reminder title." else if (title.length > 80) "Keep title under 80 characters." else ""
            Field("Reminder title",title, isError = titleErr.isNotBlank(), supportingText = titleErr){title=it}
            ReminderTimeChoice(time, { time = it }, label = "Local time · $time")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kicker("REPEAT DAYS")
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    WeekdayNames.forEachIndexed{i,day->
                        val dayNum=i+1; val selected=dayNum in days
                        ChipPill(day.take(3), selected) { if(selected)days.remove(dayNum) else days.add(dayNum) }
                    }
                }
            }
            if (days.isEmpty()) Text("Select at least one weekday.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
            ToggleRow("Reminder enabled",enabled){enabled=it}
            val valid=titleErr.isBlank()&&days.isNotEmpty()&&validTime(time)
            Primary("Save reminder",signal=true,enabled=valid){val r=ReminderRule(original?.id?:kotlin.random.Random.nextLong().toString(16),title.trim(),days.toSet(),time.take(2).toInt(),time.takeLast(2).toInt(),enabled);val i=s.reminders.indexOfFirst{it.id==r.id};if(i>=0)s.reminders[i]=r else s.reminders.add(r);n.back();n.notify("Reminder schedule saved")}
            if (original != null) {
                TextButton(onClick = {
                    n.confirm("Delete this reminder?", "This cancels its future alerts.", "Delete") {
                        s.reminders.removeAll { it.id == original.id }
                        n.back()
                    }
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete reminder", color = MaterialTheme.colorScheme.error) }
            }
        }
        else->Unit
    }
}

@Composable private fun GoalProgress(title:String,current:Double,target:Double,unit:String){Panel{Text(title,fontWeight=FontWeight.SemiBold);Stat("${number(current)} / ${number(target)}",unit);Progress((current/target).toFloat());if(current>=target)Kicker("TARGET REACHED",red=true)}}
@Composable internal fun ReminderStatus(){val c=LocalReminders.current;Panel{Kicker(if(c.allowed)"NOTIFICATIONS READY" else "NOTIFICATION STATUS",red=c.allowed);Text(c.status);if(c.supported&&!c.allowed){Primary("Allow notifications"){c.requestPermission()};Secondary("Open notification settings"){c.openSettings()}}}}
