package com.apkscode.neonplay.playback

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.apkscode.neonplay.MainActivity
import com.apkscode.neonplay.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PlaybackService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var foreground = false

    override fun onCreate() {
        super.onCreate()
        PlayerEngine.init(this)
        scope.launch {
            PlayerEngine.state.collect { state ->
                if (state.mediaKey != null && !state.isVideo) {
                    startForeground(NOTIFICATION_ID, buildNotification(state))
                    foreground = true
                } else if (foreground) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    foreground = false
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> PlayerEngine.toggle()
            ACTION_NEXT -> PlayerEngine.next()
            ACTION_PREVIOUS -> PlayerEngine.previous()
            ACTION_STOP -> {
                PlayerEngine.pause()
                stopForeground(STOP_FOREGROUND_REMOVE)
                foreground = false
                stopSelf()
            }
            else -> {
                val state = PlayerEngine.state.value
                if (state.mediaKey != null && !state.isVideo) {
                    startForeground(NOTIFICATION_ID, buildNotification(state))
                    foreground = true
                } else if (!foreground) {
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(state: PlayerUiState): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val previous = actionPendingIntent(ACTION_PREVIOUS, 1)
        val toggle = actionPendingIntent(ACTION_PLAY_PAUSE, 2)
        val next = actionPendingIntent(ACTION_NEXT, 3)
        val stop = actionPendingIntent(ACTION_STOP, 4)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_neon)
            .setContentTitle(state.title.ifBlank { "NEONPLAY" })
            .setContentText(state.artist.ifBlank { state.album.ifBlank { "Reproduciendo" } })
            .setContentIntent(openIntent)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(state.isPlaying)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                android.R.drawable.ic_media_previous,
                "Anterior",
                previous,
            )
            .addAction(
                if (state.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (state.isPlaying) "Pausa" else "Play",
                toggle,
            )
            .addAction(
                android.R.drawable.ic_media_next,
                "Siguiente",
                next,
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Detener", stop)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "${state.title}\n${state.artist}",
                ),
            )
            .build()
    }

    private fun actionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, PlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_ID = "neonplay_playback"
        private const val NOTIFICATION_ID = 7070
        const val ACTION_PLAY_PAUSE = "com.apkscode.neonplay.PLAY_PAUSE"
        const val ACTION_NEXT = "com.apkscode.neonplay.NEXT"
        const val ACTION_PREVIOUS = "com.apkscode.neonplay.PREVIOUS"
        const val ACTION_STOP = "com.apkscode.neonplay.STOP"

        fun ensureRunning(context: Context) {
            try {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, PlaybackService::class.java),
                )
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, PlaybackService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
