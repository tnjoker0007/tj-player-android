package com.tj.player

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class TJApplication : Application() {
    companion object {
        const val CHANNEL_ID = "tj_player_playback"
        lateinit var instance: TJApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "TJ Playback Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media playback notification for TJ Player"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }
}
