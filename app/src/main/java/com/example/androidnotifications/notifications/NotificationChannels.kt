package com.example.androidnotifications.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

/**
 * Notification channels (Android 8.0+). Sound, vibration and importance are
 * fixed on the channel once it is created, so each "feel" gets its own channel.
 */
object NotificationChannels {
    const val DEFAULT = "default"
    const val BUZZ = "buzz"
    const val SILENT = "silent"
    const val URGENT = "urgent"
    const val MESSAGES = "messages"
    const val PROGRESS = "progress"

    /** Long-short-short-long pattern: wait, buzz, pause, buzz... (ms). */
    val BUZZ_PATTERN = longArrayOf(0, 600, 150, 200, 150, 200, 150, 600)

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)

        val alarmAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channels = listOf(
            NotificationChannel(DEFAULT, "General", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Standard notifications"
            },
            NotificationChannel(BUZZ, "Buzzing", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Notifications that vibrate with a strong pattern"
                enableVibration(true)
                vibrationPattern = BUZZ_PATTERN
                enableLights(true)
                lightColor = 0xFFFF5722.toInt()
            },
            NotificationChannel(SILENT, "Silent", NotificationManager.IMPORTANCE_LOW).apply {
                description = "No sound, no vibration"
                setSound(null, null)
                enableVibration(false)
            },
            NotificationChannel(URGENT, "Urgent alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Heads-up alerts with an alarm sound"
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarmAudio)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 1000, 500, 1000)
                setBypassDnd(true)
            },
            NotificationChannel(MESSAGES, "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Chat messages with inline reply"
            },
            NotificationChannel(PROGRESS, "Progress", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Downloads and long running tasks"
                setSound(null, null)
            },
        )
        manager.createNotificationChannels(channels)
    }
}
