package com.pqencrypt.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.pqencrypt.BuildConfig
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class PQEncryptApp : Application() {

    @Inject
    lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        
        // Initialize logging in debug builds
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        
        // Create notification channels
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Messages channel
            val messagesChannel = NotificationChannel(
                CHANNEL_ID_MESSAGES,
                "Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming messages and calls"
                enableVibration(true)
            }

            // Calls channel
            val callsChannel = NotificationChannel(
                CHANNEL_ID_CALLS,
                "Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming and ongoing calls"
                setSound(null, null)
                enableVibration(true)
            }

            // Create all channels
            notificationManager.createNotificationChannels(
                listOf(messagesChannel, callsChannel)
            )
        }
    }

    companion object {
        const val CHANNEL_ID_MESSAGES = "messages_channel"
        const val CHANNEL_ID_CALLS = "calls_channel"
        const val NOTIFICATION_ID_MESSAGE = 1001
        const val NOTIFICATION_ID_CALL = 1002
    }
}
