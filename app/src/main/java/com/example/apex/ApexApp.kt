package com.example.apex

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

/** Application class owning the Room database and notification channel. */
class ApexApp : Application() {

    val database by lazy { com.example.apex.data.TripDatabase.build(this) }

    override fun onCreate() {
        super.onCreate()
        // Restore the saved theme style before any UI binds to it.
        com.example.apex.ui.theme.ThemeController.init(this)
        // osmdroid: identify ourselves to OpenStreetMap tile servers and keep
        // the tile cache inside our private cache directory.
        org.osmdroid.config.Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = java.io.File(cacheDir, "osmdroid")
            osmdroidTileCache = java.io.File(cacheDir, "osmdroid/tiles")
        }
        val channel = NotificationChannel(
            com.example.apex.tracking.SpeedTrackingService.CHANNEL_ID,
            getString(R.string.tracking_channel_name),
            android.app.NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.tracking_channel_desc)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
