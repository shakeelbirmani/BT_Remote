package com.shakeelbirmani.btremote

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class HidService : Service() {

    private var foregroundOk = false
    private var lastText: String? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        instance = this
        createNotificationChannel()
        val notif = buildNotification("BT Remote Service Active")
        foregroundOk = try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            } else {
                startForeground(NOTIF_ID, notif)
            }
            true
        } catch (_: Exception) {
            false
        }
        if (!foregroundOk) {
            // Started with startForegroundService(): if we cannot go foreground we must stop
            // right away, otherwise Android kills the app.
            stopSelf()
            return
        }
        HidManager.get(this).start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!foregroundOk) return START_NOT_STICKY
        if (intent?.action == ACTION_QUIT) {
            HidManager.get(this).quit()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val hid = HidManager.get(this)
        updateNotification(if (hid.connected) "Connected" else hid.status)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        running = false
        if (instance === this) instance = null
        super.onDestroy()
    }

    @SuppressLint("MissingPermission")
    fun updateNotification(text: String) {
        if (text == lastText) return // do not re-post an identical notification
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val mgr = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
        try {
            mgr?.notify(NOTIF_ID, buildNotification(text))
            lastText = text
        } catch (_: Exception) {
        }
    }

    private fun buildNotification(text: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val quitIntent = PendingIntent.getService(
            this, 1,
            Intent(this, HidService::class.java).setAction(ACTION_QUIT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("BT Remote")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .addAction(0, "Quit", quitIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "BT Remote Background Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Maintains persistent Bluetooth connection with your TV"
                setShowBadge(false)
            }
            val mgr = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
            mgr?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "bt_remote_fg_channel"
        const val NOTIF_ID = 1001
        const val ACTION_QUIT = "com.shakeelbirmani.btremote.ACTION_QUIT"

        @Volatile
        var running = false
            private set

        @Volatile
        var instance: HidService? = null
            private set

        fun start(context: Context) {
            try {
                val intent = Intent(context, HidService::class.java)
                if (Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
            }
        }
    }
}