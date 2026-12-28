package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import android.util.AtomicFile
import java.io.File
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

internal actual fun trainingTimestamp():String=ZonedDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm"))
internal actual fun epochMillis():Long=System.currentTimeMillis()
internal actual fun monotonicMillis():Long=runCatching{android.os.SystemClock.elapsedRealtime()}.getOrElse{System.nanoTime()/1_000_000L}

@Composable internal actual fun rememberTrainingStorage():TrainingStorage {
    val context=LocalContext.current.applicationContext
    return remember(context){object:TrainingStorage {
        private val file=AtomicFile(File(context.filesDir,"training-state-v1.txt"))
        @Synchronized override fun read()=runCatching{file.openRead().bufferedReader(Charsets.UTF_8).use{it.readText()}}.getOrNull()
        @Synchronized override fun write(value:String) {
            require(value.length<=16_000_000)
            val stream=file.startWrite()
            try {stream.write(value.toByteArray(Charsets.UTF_8));file.finishWrite(stream)}
            catch(error:Throwable){file.failWrite(stream);throw error}
        }
    }}
}

internal actual fun localDay(timestamp:Long):String=java.time.Instant.ofEpochMilli(timestamp).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
internal actual fun localTime(timestamp:Long):String=java.time.Instant.ofEpochMilli(timestamp).atZone(java.time.ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
internal actual fun localTimestamp(day:String,time:String):Long?=runCatching {java.time.LocalDateTime.parse(day+"T"+time).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()}.getOrNull()
