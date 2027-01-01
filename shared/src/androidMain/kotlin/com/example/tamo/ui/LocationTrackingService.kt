package com.example.tamo.ui

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

internal class LocationTrackingService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Live activity tracking", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Keeps GPS distance and route tracking active while your screen is off."
            }
        )
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val pending = launch?.let {
            PendingIntent.getActivity(this, NOTIF_ID, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val smallIcon = com.example.tamo.shared.R.drawable.ic_stat_tamo
        val notifTitle = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "TAMO · Activity active"
        val notifText = intent.getStringExtra(EXTRA_TEXT)?.takeIf { it.isNotBlank() } ?: "Recording outdoor GPS route and pace."
        val notif = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(smallIcon)
            .setColor(0xFFD71921.toInt())
            .setCategory(Notification.CATEGORY_WORKOUT)
            .setContentTitle(notifTitle)
            .setContentText(notifText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .apply { if (pending != null) setContentIntent(pending) }
            .build()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        } catch (_: SecurityException) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    companion object {
        private const val CHANNEL_ID = "tamo_live_gps"
        private const val NOTIF_ID = 8402
        private const val ACTION_STOP = "com.example.tamo.STOP_GPS_SERVICE"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_TEXT = "extra_text"

        fun start(context: Context, title: String? = null, text: String? = null) {
            runCatching {
                val intent = Intent(context, LocationTrackingService::class.java).apply {
                    if (!title.isNullOrBlank()) putExtra(EXTRA_TITLE, title)
                    if (!text.isNullOrBlank()) putExtra(EXTRA_TEXT, text)
                }
                context.startForegroundService(intent)
            }
        }

        fun update(context: Context, title: String, text: String) {
            runCatching {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                val pending = launch?.let {
                    PendingIntent.getActivity(context, NOTIF_ID, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
                val notif = Notification.Builder(context, CHANNEL_ID)
                    .setSmallIcon(com.example.tamo.shared.R.drawable.ic_stat_tamo)
                    .setColor(0xFFD71921.toInt())
                    .setCategory(Notification.CATEGORY_WORKOUT)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .apply { if (pending != null) setContentIntent(pending) }
                    .build()
                manager.notify(NOTIF_ID, notif)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, LocationTrackingService::class.java))
            }
        }
    }
}
