package com.apkscode.neonplay

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.apkscode.neonplay.playback.PlayerEngine
import com.apkscode.neonplay.playback.PlaybackService

class NeonApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                PlaybackService.CHANNEL_ID,
                "Reproducción NEONPLAY",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Controles del reproductor"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
        PlayerEngine.init(this)
    }
}
