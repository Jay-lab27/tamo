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
        val smallIcon = android.R.drawable.ic_menu_mylocation
        val notif = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(smallIcon)
            .setContentTitle("TAMO · Activity active")
            .setContentText("Recording outdoor GPS route and pace.")
            .setOngoing(true)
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

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, LocationTrackingService::class.java)
                context.startForegroundService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, LocationTrackingService::class.java))
            }
        }
    }
}
