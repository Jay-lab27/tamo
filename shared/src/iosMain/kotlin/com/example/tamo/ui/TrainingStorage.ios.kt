@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile

internal actual fun trainingTimestamp():String=NSDateFormatter().apply{locale=NSLocale("en_US_POSIX");dateFormat="dd MMM yyyy · HH:mm"}.stringFromDate(NSDate())
internal actual fun epochMillis():Long=(NSDate().timeIntervalSince1970*1000).toLong()
internal actual fun monotonicMillis():Long=(NSProcessInfo.processInfo.systemUptime*1000).toLong()

@Composable internal actual fun rememberTrainingStorage():TrainingStorage = remember {object:TrainingStorage {
    private val legacyKey = "tamo_training_state_v1"
    private val prefs = NSUserDefaults.standardUserDefaults
    private val filePath: String? by lazy {
        val docs = NSFileManager.defaultManager
            .URLsForDirectory(NSDocumentDirectory, NSUserDomainMask)
            .firstOrNull() as? NSURL
        docs?.path?.let { "$it/training-state-v1.txt" }
    }

    override fun read(): String? {
        val path = filePath
        if (path != null && NSFileManager.defaultManager.fileExistsAtPath(path)) {
            @Suppress("CAST_NEVER_SUCCEEDS")
            val content = runCatching { NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null) as? String }.getOrNull()
            if (content != null) return content
        }
        return prefs.stringForKey(legacyKey)
    }

    override fun write(value: String) {
        require(value.length <= 16_000_000)
        val path = filePath
        if (path != null) {
            @Suppress("CAST_NEVER_SUCCEEDS")
            val ok = (value as NSString).writeToFile(path, true, NSUTF8StringEncoding, null)
            if (ok) {
                prefs.removeObjectForKey(legacyKey)
                return
            }
        }
        prefs.setObject(value, forKey = legacyKey)
    }
}}

internal actual fun localDay(timestamp:Long):String=NSDateFormatter().apply{locale=NSLocale("en_US_POSIX");dateFormat="yyyy-MM-dd"}.stringFromDate(NSDate.dateWithTimeIntervalSince1970(timestamp/1000.0))
internal actual fun localTime(timestamp:Long):String=NSDateFormatter().apply{locale=NSLocale("en_US_POSIX");dateFormat="HH:mm"}.stringFromDate(NSDate.dateWithTimeIntervalSince1970(timestamp/1000.0))
internal actual fun localTimestamp(day:String,time:String):Long?=NSDateFormatter().apply{locale=NSLocale("en_US_POSIX");dateFormat="yyyy-MM-dd HH:mm";lenient=false}.dateFromString("$day $time")?.let{(it.timeIntervalSince1970*1000).toLong()}
