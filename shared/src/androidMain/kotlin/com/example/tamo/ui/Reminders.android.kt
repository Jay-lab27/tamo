package com.example.tamo.ui

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.ZonedDateTime

private const val CHANNEL="tamo_training_reminders"
private const val REMINDER_ACTION="com.example.tamo.TRAINING_REMINDER"
private const val WORKOUT_ALARM_ACTION = "com.example.tamo.WORKOUT_REMINDER"
private const val OPEN_WORKOUT_ACTION = "com.example.tamo.OPEN_WORKOUT_REMINDER"
private const val PLAN_ID = "workout_plan_id"
private const val REQUEST=8201

fun consumeWorkoutReminderPlanId(intent: Intent): String? =
    intent.takeIf { it.action == OPEN_WORKOUT_ACTION }?.getStringExtra(PLAN_ID)?.also { intent.removeExtra(PLAN_ID) }

/** Each rule has its own pending alarm so delayed/overlapping rules cannot skip each other. */
internal object AndroidReminders {
    private fun manager(c:Context)=c.getSystemService(NotificationManager::class.java)
    fun channel(c:Context){manager(c).createNotificationChannel(NotificationChannel(CHANNEL,"Training reminders",NotificationManager.IMPORTANCE_DEFAULT).apply{description="Your chosen training days and times"})}
    fun allowed(c:Context):Boolean {
        val permission=Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
        return permission&&manager(c).areNotificationsEnabled()&&manager(c).getNotificationChannel(CHANNEL)?.importance!=NotificationManager.IMPORTANCE_NONE
    }
    private fun intent(c:Context,id:String)=Intent(c,TrainingReminderReceiver::class.java).setAction(REMINDER_ACTION).setData(android.net.Uri.parse("tamo://reminder/${android.net.Uri.encode(id)}"))
    private fun preferences(c:Context)=c.getSharedPreferences("tamo_reminder_rules",Context.MODE_PRIVATE)
    fun rules(c:Context):List<ReminderRule> = runCatching{decodeRecords(preferences(c).getString("rules","TAMO1:0:")!!).map{r->ReminderRule(r[0],r[1],r[2].split(',').map{it.toInt()}.toSet(),r[3].toInt(),r[4].toInt(),r[5].toBooleanStrict())}.filter{it.valid()}}.getOrDefault(emptyList())
    fun save(c:Context,rules:List<ReminderRule>){
        require(rules.size<=20&&rules.all{it.valid()})
        this.rules(c).forEach{cancel(c,it.id)}
        val encoded=encodeRecords(rules.map{listOf(it.id,it.title,it.days.sorted().joinToString(","),it.hour.toString(),it.minute.toString(),it.enabled.toString())})
        preferences(c).edit().putString("rules",encoded).apply();arm(c)
    }
    fun arm(c:Context){
        channel(c)
        // Cancel the single alarm used by early development builds.
        PendingIntent.getBroadcast(c,REQUEST,Intent(c,TrainingReminderReceiver::class.java).setAction(REMINDER_ACTION),PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let{c.getSystemService(AlarmManager::class.java).cancel(it);it.cancel()}
        rules(c).forEach{armRule(c,it)}
    }
    private fun cancel(c:Context,id:String){
        PendingIntent.getBroadcast(c,REQUEST,intent(c,id),PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let{c.getSystemService(AlarmManager::class.java).cancel(it);it.cancel()}
    }
    fun armRule(c:Context,r:ReminderRule){
        cancel(c,r.id)
        val alarm=c.getSystemService(AlarmManager::class.java)
        if(!allowed(c))return
        if(!r.enabled)return
        val now=ZonedDateTime.now();val next=(0..7).mapNotNull{offset->
            val candidate=now.plusDays(offset.toLong()).withHour(r.hour).withMinute(r.minute).withSecond(0).withNano(0)
            if(candidate.dayOfWeek.value in r.days&&candidate.isAfter(now))candidate else null
        }.minByOrNull{it.toInstant().toEpochMilli()}?:return
        val operation=PendingIntent.getBroadcast(c,REQUEST,intent(c,r.id).putExtra("rule",r.id).putExtra("at",next.toInstant().toEpochMilli()),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarm.setWindow(AlarmManager.RTC_WAKEUP,next.toInstant().toEpochMilli(),10*60*1000L,operation)
    }
    private fun workoutIntent(c: Context, id: String) = Intent(c, TrainingReminderReceiver::class.java)
        .setAction(WORKOUT_ALARM_ACTION).setData(workoutUri(id)).putExtra(PLAN_ID, id)

    private fun workoutUri(id: String) = android.net.Uri.Builder().scheme("tamo").authority("workout").appendPath(id).build()
    private fun workoutTag(id: String) = "workout-$id"

    fun workouts(c: Context): List<WorkoutReminder> = runCatching {
        decodeRecords(preferences(c).getString("workouts", "TAMO1:0:")!!).map { (id, day, time, title) -> WorkoutReminder(id, day, time, title) }
    }.getOrDefault(emptyList())

    fun saveWorkouts(c: Context, reminders: List<WorkoutReminder>) {
        channel(c)
        val prefs = preferences(c)
        val old = workouts(c)
        val allowed = allowed(c)
        val permissionChanged = prefs.getBoolean("workouts_allowed", false) != allowed
        if (reminders == old && !permissionChanged) return

        prefs.edit().putString("workouts", encodeRecords(reminders.map { listOf(it.planId, it.day, it.time, it.title) }))
            .putBoolean("workouts_allowed", allowed).apply()
        (old - reminders.toSet()).forEach {
            cancelWorkoutAlarm(c, it.planId)
            manager(c).cancel(workoutTag(it.planId), REQUEST)
        }
        (if (permissionChanged) reminders else reminders - old.toSet()).forEach { armWorkout(c, it) }
    }

    private fun cancelWorkoutAlarm(c: Context, id: String) {
        PendingIntent.getBroadcast(c, REQUEST, workoutIntent(c, id), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
            c.getSystemService(AlarmManager::class.java).cancel(it)
            it.cancel()
        }
    }

    private fun armWorkout(c: Context, reminder: WorkoutReminder) {
        cancelWorkoutAlarm(c, reminder.planId)
        if (!allowed(c)) return
        val whenMillis = localTimestamp(reminder.day, reminder.time)?.takeIf { it > epochMillis() } ?: return
        val operation = PendingIntent.getBroadcast(c, REQUEST, workoutIntent(c, reminder.planId).putExtra("at", whenMillis),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMillis, operation)
    }

    fun rearmWorkouts(c: Context) {
        workouts(c).forEach { armWorkout(c, it) }
    }

    fun deliverWorkout(c: Context, intent: Intent) {
        val scheduled = intent.getLongExtra("at", 0)
        val reminder = workouts(c).firstOrNull { it.planId == intent.getStringExtra(PLAN_ID) } ?: return
        if (scheduled > 0 && scheduled <= epochMillis() && reminder.day == localDay() && scheduled == localTimestamp(reminder.day, reminder.time)) {
            notify(c, reminder.title, workoutTag(reminder.planId), "Your planned workout is ready. Tap to open it.", reminder.planId)
        }
    }

    fun notify(c:Context,title:String,tag:String="preview",body:String="A little time for you. Open TAMO when you're ready to move.",planId:String?=null):Boolean {
        channel(c);if(!allowed(c))return false
        val launch=c.packageManager.getLaunchIntentForPackage(c.packageName)?:return false
        if (planId != null) launch.setAction(OPEN_WORKOUT_ACTION).setData(workoutUri(planId)).putExtra(PLAN_ID, planId)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val content=PendingIntent.getActivity(c,REQUEST,launch,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val smallIcon = com.example.tamo.shared.R.drawable.ic_stat_tamo
        return runCatching{manager(c).notify(tag,REQUEST,Notification.Builder(c,CHANNEL).setSmallIcon(smallIcon).setColor(0xFFD71921.toInt()).setCategory(Notification.CATEGORY_REMINDER).setContentTitle(title).setContentText(body).setContentIntent(content).setAutoCancel(true).build());true}.getOrDefault(false)
    }
}

class TrainingReminderReceiver:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent){
        if (intent.action == WORKOUT_ALARM_ACTION) {
            AndroidReminders.deliverWorkout(context, intent)
        } else if(intent.action==REMINDER_ACTION){
            val r=AndroidReminders.rules(context).find{it.id==intent.getStringExtra("rule")&&it.enabled}
            // Ignore an alarm delayed into another day, or a rule changed since scheduling.
            val scheduled=intent.getLongExtra("at",0)
            if(r!=null&&scheduled>0){val time=java.time.Instant.ofEpochMilli(scheduled).atZone(java.time.ZoneId.systemDefault());if(time.dayOfWeek.value in r.days&&time.hour==r.hour&&time.minute==r.minute&&localDay(scheduled)==localDay())AndroidReminders.notify(context,r.title,r.id)}
            if(r!=null)AndroidReminders.armRule(context,r)
        } else {
            AndroidReminders.arm(context)
            AndroidReminders.rearmWorkouts(context)
        }
    }
}

@Composable internal actual fun rememberReminderController():ReminderController {
    val context=LocalContext.current.applicationContext;val owner=LocalLifecycleOwner.current
    var canNotify by remember{mutableStateOf(AndroidReminders.allowed(context))}
    var failure by remember{mutableStateOf("")}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){canNotify=AndroidReminders.allowed(context)}
    DisposableEffect(owner){val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_RESUME){canNotify=AndroidReminders.allowed(context)}};owner.lifecycle.addObserver(observer);onDispose{owner.lifecycle.removeObserver(observer)}}
    return remember(canNotify,failure){object:ReminderController {
        override val supported=true
        override val allowed=canNotify
        override val status get()=failure.ifBlank{if(allowed)"Notifications are allowed. Enabled schedules can alert you on this device." else "Notifications are blocked or not yet allowed. Schedules are saved, but cannot alert you until permission is enabled."}
        override fun requestPermission(){
            if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else openSettings()
        }
        override fun openSettings(){context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
        override fun schedule(rules:List<ReminderRule>){runCatching{AndroidReminders.save(context,rules)}.onFailure{failure="Scheduling failed on this device. Check notification and battery settings."}.onSuccess{failure=""}}
        override fun scheduleWorkouts(reminders: List<WorkoutReminder>) = AndroidReminders.saveWorkouts(context, reminders)
        override fun preview()=AndroidReminders.notify(context,"TAMO · Your reminder is ready")
        override fun notifyEvent(title:String,body:String)=AndroidReminders.notify(context,title,"event-${System.currentTimeMillis()}",body)
    }}
}
