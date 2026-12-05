/*
 * Yumeiro — Copyright (C) 2026 siamform
 * Licensed under the GNU General Public License v3.0 or later. See LICENSE and TRADEMARKS.md.
 */
package dev.asfakul.yumeiro.stream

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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dev.asfakul.yumeiro.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps Ahead-of-Time (AOT) prefetch downloading when the video
 * or app is closed, exposing a live progress notification with Pause/Resume and Cancel actions.
 */
class AotDownloadService : Service() {
    companion object {
        private const val CHANNEL_ID = "yumeiro_aot_download"
        private const val NOTIF_ID = 49021
        private const val DONE_NOTIF_ID = 49022
        const val ACTION_START = "dev.asfakul.yumeiro.action.AOT_START"
        const val ACTION_TOGGLE_PAUSE = "dev.asfakul.yumeiro.action.AOT_TOGGLE_PAUSE"
        const val ACTION_CANCEL = "dev.asfakul.yumeiro.action.AOT_CANCEL"

        @Volatile private var running = false

        fun ensureRunning(context: Context) {
            if (!AotStreamEngine.state.value.active || running) return
            running = true
            val i = Intent(context.applicationContext, AotDownloadService::class.java).setAction(ACTION_START)
            runCatching { ContextCompat.startForegroundService(context.applicationContext, i) }
                .onFailure { running = false }
        }

        fun stopService(context: Context) {
            running = false
            runCatching {
                context.applicationContext.stopService(Intent(context.applicationContext, AotDownloadService::class.java))
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watchJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PAUSE -> {
                AotStreamEngine.togglePause()
                val s = AotStreamEngine.state.value
                if (s.active) updateNotification(s) else finishSelf()
                return START_NOT_STICKY
            }
            ACTION_CANCEL -> {
                AotStreamEngine.stop()
                finishSelf()
                return START_NOT_STICKY
            }
        }

        val initial = AotStreamEngine.state.value
        if (!initial.active) {
            finishSelf()
            return START_NOT_STICKY
        }

        val notif = buildNotification(initial)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notif)
        }

        if (watchJob == null) {
            watchJob = scope.launch {
                var lastPct = -1
                var lastPaused: Boolean? = null
                var lastMb = -1
                while (true) {
                    val s = AotStreamEngine.state.value
                    if (!s.active) {
                        finishSelf()
                        break
                    }
                    if (s.percent >= 100 && s.totalBytes > 0L) {
                        postCompleted(s)
                        finishSelf()
                        break
                    }
                    if (s.percent != lastPct || s.paused != lastPaused || s.cachedMb != lastMb) {
                        lastPct = s.percent
                        lastPaused = s.paused
                        lastMb = s.cachedMb
                        updateNotification(s)
                    }
                    delay(650L)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun finishSelf() {
        watchJob?.cancel()
        watchJob = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        watchJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "AOT Stream Prefetch", NotificationManager.IMPORTANCE_LOW).apply {
                        description = "Shows progress while Yumeiro pre-downloads streams ahead of playback"
                        setShowBadge(false)
                    },
                )
            }
        }
    }

    private fun servicePendingIntent(action: String, reqCode: Int): PendingIntent {
        val i = Intent(this, AotDownloadService::class.java).setAction(action)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getService(this, reqCode, i, flags)
    }

    private fun buildNotification(s: AotStreamEngine.State): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentPi = PendingIntent.getActivity(
            this,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val totalMb = if (s.totalBytes > 0L) (s.totalBytes / (1024L * 1024L)).toInt() else 0
        val statusPrefix = if (s.paused) "AOT Paused" else "AOT Downloading"
        val title = "$statusPrefix · ${s.title.ifBlank { "Video" }}"
        val detail = if (totalMb > 0) {
            "${s.cachedMb} / $totalMb MB (${s.percent}%)"
        } else {
            "${s.cachedMb} MB cached"
        }
        val pauseLabel = if (s.paused) "Resume" else "Pause"
        val pauseIcon = if (s.paused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(detail)
            .setContentIntent(contentPi)
            .setOnlyAlertOnce(true)
            .setOngoing(!s.paused)
            .setProgress(100, s.percent.coerceIn(0, 100), s.totalBytes <= 0L)
            .addAction(pauseIcon, pauseLabel, servicePendingIntent(ACTION_TOGGLE_PAUSE, 21))
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", servicePendingIntent(ACTION_CANCEL, 22))
            .build()
    }

    private fun updateNotification(s: AotStreamEngine.State) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        runCatching { nm.notify(NOTIF_ID, buildNotification(s)) }
    }

    private fun postCompleted(s: AotStreamEngine.State) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val n = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("AOT Ready · ${s.title.ifBlank { "Video" }}")
            .setContentText("${s.cachedMb} MB cached for instant offline-grade playback")
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(DONE_NOTIF_ID, n) }
    }
}
