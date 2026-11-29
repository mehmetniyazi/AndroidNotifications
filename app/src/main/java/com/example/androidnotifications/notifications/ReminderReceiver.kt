package com.example.androidnotifications.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Shows the reminder when its alarm fires, and re-arms it after the device reboots. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val scheduler = ReminderScheduler(context)
        when (intent.action) {
            ACTION_FIRE -> {
                scheduler.clearSaved()
                NotificationHelper(context).showReminder()
            }
            Intent.ACTION_BOOT_COMPLETED -> scheduler.rescheduleSaved()
        }
    }

    companion object {
        const val ACTION_FIRE = "com.example.androidnotifications.ACTION_REMINDER_FIRE"
    }
}
