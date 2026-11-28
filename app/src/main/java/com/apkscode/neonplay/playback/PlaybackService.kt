package com.apkscode.neonplay.playback

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.apkscode.neonplay.MainActivity
import com.apkscode.neonplay.R
import com.apkscode.neonplay.data.MediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlaybackService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var foreground = false
    private lateinit var session: MediaSession
    private var artworkKey: String? = null
    private var artwork: Bitmap? = null
    private var metadataSignature = ""

    override fun onCreate() {
        super.onCreate()
        PlayerEngine.init(this)
        session = MediaSession(this, "NEONPLAY").apply {
            setSessionActivity(openIntent())
            setFlags(
                MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS or
                    MediaSession.FLAG_HANDLES_MEDIA_BUTTONS,
            )
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    PlayerEngine.playIfPaused()
                }

                override fun onPause() {
                    PlayerEngine.pause()
                }

                override fun onSkipToNext() {
                    PlayerEngine.next()
                }

                override fun onSkipToPrevious() {
                    PlayerEngine.previous()
                }

                override fun onSeekTo(positionMs: Long) {
                    PlayerEngine.seekTo(positionMs)
                }

                override fun onStop() {
                    stopPlayback()
                }
            })
            isActive = true
        }
        scope.launch {
            PlayerEngine.state.collect { state ->
                publishPlaybackState(state)
                updateArtwork(state)
                publishMetadata(state)
                syncNotification(state)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> PlayerEngine.toggle()
            ACTION_NEXT -> PlayerEngine.next()
            ACTION_PREVIOUS -> PlayerEngine.previous()
            ACTION_STOP -> stopPlayback()
            else -> syncNotification(PlayerEngine.state.value, stopWhenIdle = true)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        session.isActive = false
        session.release()
        super.onDestroy()
    }

    private fun publishPlaybackState(state: PlayerUiState) {
        val playbackState = when {
            state.error != null -> PlaybackState.STATE_ERROR
            state.isBuffering -> PlaybackState.STATE_BUFFERING
            state.mediaKey == null -> PlaybackState.STATE_NONE
            state.isPlaying -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackState.ACTION_SEEK_TO or
                        PlaybackState.ACTION_STOP,
                )
                .setState(playbackState, state.positionMs, state.speed)
                .build(),
        )
    }

    private fun updateArtwork(state: PlayerUiState) {
        val key = state.mediaKey ?: return
        if (artworkKey == key) return
        artworkKey = key
        artwork = null
        val entry = PlayerEngine.queue.firstOrNull { it.key == key } ?: return
        scope.launch(Dispatchers.IO) {
            val bitmap = MediaRepository.loadThumbnail(applicationContext, entry, 512)
            withContext(Dispatchers.Main) {
                if (PlayerEngine.state.value.mediaKey == key) {
                    artwork = bitmap
                    metadataSignature = ""
                    publishMetadata(PlayerEngine.state.value)
                    if (foreground) {
                        notificationManager().notify(
                            NOTIFICATION_ID,
                            buildNotification(PlayerEngine.state.value),
                        )
                    }
                }
            }
        }
    }

    private fun publishMetadata(state: PlayerUiState) {
        val signature = "${state.mediaKey}|${state.title}|${state.artist}|${state.album}|" +
            "${state.durationMs}|$artworkKey|${artwork != null}"
        if (signature == metadataSignature) return
        metadataSignature = signature
        val builder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, state.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, state.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, state.album)
        if (state.durationMs > 0L) {
            builder.putLong(MediaMetadata.METADATA_KEY_DURATION, state.durationMs)
        }
        val bitmap = artwork
        if (state.mediaKey != null && artworkKey == state.mediaKey && bitmap != null) {
            builder.putBitmap(MediaMetadata.METADATA_KEY_ART, bitmap)
            builder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bitmap)
        }
        session.setMetadata(builder.build())
    }

    private fun syncNotification(state: PlayerUiState, stopWhenIdle: Boolean = false) {
        if (state.mediaKey != null && !state.isVideo) {
            session.isActive = true
            val notification = buildNotification(state)
            if (foreground) {
                notificationManager().notify(NOTIFICATION_ID, notification)
            } else {
                startForeground(NOTIFICATION_ID, notification)
                foreground = true
            }
        } else if (foreground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            foreground = false
            stopSelf()
        } else if (stopWhenIdle) {
            stopSelf()
        }
    }

    private fun stopPlayback() {
        PlayerEngine.pause()
        if (foreground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            foreground = false
        }
        session.isActive = false
        stopSelf()
    }

    private fun notificationManager(): NotificationManager =
        getSystemService(NotificationManager::class.java)

    private fun buildNotification(state: PlayerUiState): Notification {
        val previous = actionPendingIntent(ACTION_PREVIOUS, 1)
        val toggle = actionPendingIntent(ACTION_PLAY_PAUSE, 2)
        val next = actionPendingIntent(ACTION_NEXT, 3)
        val stop = actionPendingIntent(ACTION_STOP, 4)
        val max = state.durationMs.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        val largeIcon = artwork.takeIf { artworkKey == state.mediaKey }
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_neon)
            .setContentTitle(state.title.ifBlank { "NEONPLAY" })
            .setContentText(state.artist.ifBlank { state.album.ifBlank { "Reproduciendo" } })
            .setLargeIcon(largeIcon)
            .setContentIntent(openIntent())
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(state.isPlaying)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setPriority(Notification.PRIORITY_LOW)
            .setProgress(max, state.positionMs.coerceIn(0L, max.toLong()).toInt(), false)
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
                Notification.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2),
            )
            .build()
    }

    private fun openIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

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
