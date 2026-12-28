package com.example.tamo.ui

import androidx.compose.runtime.*

@Composable internal actual fun rememberReminderController():ReminderController = remember{object:ReminderController {
    override val supported=false
    override val allowed=false
    override val status="Your reminder schedules save locally. Notification delivery on iOS is not connected yet."
    override fun requestPermission(){}
    override fun openSettings(){}
    override fun schedule(rules:List<ReminderRule>){}
    override fun preview()=false
    override fun notifyEvent(title:String,body:String)=false
}}
