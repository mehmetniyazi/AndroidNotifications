package com.example.androidnotifications.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput

/** Handles taps on notification action buttons (reply, mark read, snooze, stop). */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        val helper = NotificationHelper(context)

        when (intent.action) {
            ACTION_REPLY -> {
                val reply = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(KEY_TEXT_REPLY)
                    ?.toString()
                    .orEmpty()
                helper.showReplySent(reply)
            }

            ACTION_MARK_READ -> {
                NotificationManagerCompat.from(context).cancel(id)
                Toast.makeText(context, "Marked as read", Toast.LENGTH_SHORT).show()
            }

            ACTION_SNOOZE -> {
                NotificationManagerCompat.from(context).cancel(id)
                Toast.makeText(context, "Snoozed for 10 seconds", Toast.LENGTH_SHORT).show()
                helper.showDelayed(10_000L, "Snooze is over", "You asked to be reminded again.")
            }

            ACTION_DECLINE_CALL -> {
                NotificationManagerCompat.from(context).cancel(id)
                Toast.makeText(context, "Call declined", Toast.LENGTH_SHORT).show()
            }

            ACTION_STOP_CHECK_INS -> {
                BackgroundJobs.stopPeriodic(context)
                NotificationManagerCompat.from(context).cancel(id)
                Toast.makeText(context, "Check-ins stopped", Toast.LENGTH_SHORT).show()
            }

            ACTION_STOP -> {
                NotificationManagerCompat.from(context).cancel(id)
                Toast.makeText(context, "Stopped", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        const val ACTION_REPLY = "com.example.androidnotifications.ACTION_REPLY"
        const val ACTION_MARK_READ = "com.example.androidnotifications.ACTION_MARK_READ"
        const val ACTION_SNOOZE = "com.example.androidnotifications.ACTION_SNOOZE"
        const val ACTION_STOP = "com.example.androidnotifications.ACTION_STOP"
        const val ACTION_DECLINE_CALL = "com.example.androidnotifications.ACTION_DECLINE_CALL"
        const val ACTION_STOP_CHECK_INS = "com.example.androidnotifications.ACTION_STOP_CHECK_INS"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val KEY_TEXT_REPLY = "key_text_reply"
    }
}
