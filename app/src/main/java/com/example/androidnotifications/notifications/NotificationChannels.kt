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
    const val REMINDERS = "reminders"
    const val BACKGROUND = "background"
    const val SYNC = "sync"
    const val CALLS = "calls"

    /** Display info for the channel switches on the main screen. */
    data class Info(val id: String, val name: String, val description: String)

    val ALL = listOf(
        Info(DEFAULT, "General", "Standard notifications"),
        Info(BUZZ, "Buzzing", "Notifications that vibrate with a strong pattern"),
        Info(SILENT, "Silent", "No sound, no vibration"),
        Info(URGENT, "Urgent alerts", "Heads-up alerts with an alarm sound"),
        Info(MESSAGES, "Messages", "Chat messages with inline reply"),
        Info(PROGRESS, "Progress", "Downloads and long running tasks"),
        Info(REMINDERS, "Reminders", "Reminders you scheduled for a set time"),
        Info(BACKGROUND, "Background work", "Results of jobs that ran in the background"),
        Info(SYNC, "Sync service", "Shown while the foreground sync service runs"),
        Info(CALLS, "Incoming calls", "Full-screen ringing call alerts"),
    )

    fun nameOf(id: String) = ALL.firstOrNull { it.id == id }?.name ?: id
    private fun descriptionOf(id: String) = ALL.first { it.id == id }.description

    /** Long-short-short-long pattern: wait, buzz, pause, buzz... (ms). */
    val BUZZ_PATTERN = longArrayOf(0, 600, 150, 200, 150, 200, 150, 600)

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)

        val alarmAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val ringtoneAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channels = listOf(
            NotificationChannel(DEFAULT, nameOf(DEFAULT), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = descriptionOf(DEFAULT)
            },
            NotificationChannel(BUZZ, nameOf(BUZZ), NotificationManager.IMPORTANCE_HIGH).apply {
                description = descriptionOf(BUZZ)
                enableVibration(true)
                vibrationPattern = BUZZ_PATTERN
                enableLights(true)
                lightColor = 0xFFFF5722.toInt()
            },
            NotificationChannel(SILENT, nameOf(SILENT), NotificationManager.IMPORTANCE_LOW).apply {
                description = descriptionOf(SILENT)
                setSound(null, null)
                enableVibration(false)
            },
            NotificationChannel(URGENT, nameOf(URGENT), NotificationManager.IMPORTANCE_HIGH).apply {
                description = descriptionOf(URGENT)
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarmAudio)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 1000, 500, 1000)
                setBypassDnd(true)
            },
            NotificationChannel(MESSAGES, nameOf(MESSAGES), NotificationManager.IMPORTANCE_HIGH).apply {
                description = descriptionOf(MESSAGES)
            },
            NotificationChannel(PROGRESS, nameOf(PROGRESS), NotificationManager.IMPORTANCE_LOW).apply {
                description = descriptionOf(PROGRESS)
                setSound(null, null)
            },
            NotificationChannel(REMINDERS, nameOf(REMINDERS), NotificationManager.IMPORTANCE_HIGH).apply {
                description = descriptionOf(REMINDERS)
            },
            NotificationChannel(BACKGROUND, nameOf(BACKGROUND), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = descriptionOf(BACKGROUND)
            },
            NotificationChannel(SYNC, nameOf(SYNC), NotificationManager.IMPORTANCE_LOW).apply {
                description = descriptionOf(SYNC)
                setSound(null, null)
            },
            NotificationChannel(CALLS, nameOf(CALLS), NotificationManager.IMPORTANCE_HIGH).apply {
                description = descriptionOf(CALLS)
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE), ringtoneAudio)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 800, 800, 800)
            },
        )
        // Safe to call on every launch: existing channels are left as they are, and only
        // their name and description get updated. Changing sound, vibration or importance
        // here has no effect on an installed app until the channel is deleted or renamed.
        manager.createNotificationChannels(channels)
    }
}
