package com.metromini.wear.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.metromini.wear.MainActivity
import com.metromini.wear.MetroMiniApp
import com.metromini.wear.R

/**
 * Foreground service keeping the monotonic metronome clock & haptic pulses alive
 * when the user lowers their wrist or turns off the display.
 * Also supports a zero-WakeLock STANDBY state when paused so Wear OS does not
 * time out back to the watch face during rehearsal pauses.
 */
class MetronomeService : Service() {
    companion object {
        const val ACTION_START = "com.metromini.wear.action.START"
        const val ACTION_STANDBY = "com.metromini.wear.action.STANDBY"
        const val ACTION_STOP = "com.metromini.wear.action.STOP"
        private const val CHANNEL_ID = "metromini_playback"
        private const val NOTIFICATION_ID = 1001
    }

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_STANDBY -> {
                // Zero-CPU-cost standby: release WakeLock, keep Ongoing Activity alive so app stays active
                releaseWakeLock()
                startForegroundWithOngoingActivity(isPlaying = false)
            }
            else -> {
                acquireWakeLock()
                startForegroundWithOngoingActivity(isPlaying = true)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    private fun startForegroundWithOngoingActivity(isPlaying: Boolean) {
        createChannelIfNeeded()

        val controller = (application as MetroMiniApp).controller
        val cfg = controller.config.value

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val closeIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MetronomeService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = if (isPlaying) {
            "${cfg.bpm} BPM · ${cfg.signature.display} · ${cfg.outputMode.label}"
        } else {
            "${cfg.bpm} BPM · Paused (Tap to resume)"
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_metromini_tile)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openAppIntent)
            .addAction(0, if (isPlaying) "Stop" else "Close", closeIntent)

        runCatching {
            val ongoingStatus = Status.Builder()
                .addTemplate(if (isPlaying) "${cfg.bpm} BPM" else "${cfg.bpm} · Paused")
                .build()
            val ongoingActivity = OngoingActivity.Builder(applicationContext, NOTIFICATION_ID, builder)
                .setStaticIcon(R.drawable.ic_metromini_tile)
                .setTouchIntent(openAppIntent)
                .setStatus(ongoingStatus)
                .build()
            ongoingActivity.apply(applicationContext)
        }

        val notification = builder.build()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )
    }

    private fun createChannelIfNeeded() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MetroMini::ClockWakeLock").apply {
            setReferenceCounted(false)
            acquire(2 * 60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { wl ->
            if (wl.isHeld) runCatching { wl.release() }
        }
        wakeLock = null
    }
}
