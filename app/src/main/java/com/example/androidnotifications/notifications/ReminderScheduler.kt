package com.example.androidnotifications.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit

/**
 * Schedules a one-shot reminder with AlarmManager. The alarm fires even if the app is
 * closed; the time is also saved so [ReminderReceiver] can reschedule it after a reboot
 * (alarms are cleared when the device restarts).
 */
class ReminderScheduler(context: Context) {

    private val context = context.applicationContext
    private val alarmManager = this.context.getSystemService(AlarmManager::class.java)
    private val prefs = this.context.getSharedPreferences("reminder", Context.MODE_PRIVATE)

    /** Returns true if the alarm is exact, false if Android may deliver it a little late. */
    fun schedule(triggerAtMillis: Long): Boolean {
        prefs.edit { putLong(KEY_TIME, triggerAtMillis) }
        val exact = canScheduleExact()
        if (exact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent())
        } else {
            // Without the exact-alarm permission, fall back to an inexact alarm.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent())
        }
        return exact
    }

    fun cancel() {
        alarmManager.cancel(pendingIntent())
        prefs.edit { remove(KEY_TIME) }
    }

    /** Called after the alarm fired, so a reboot doesn't bring it back. */
    fun clearSaved() = prefs.edit { remove(KEY_TIME) }

    /** Re-arms a saved reminder after reboot; a time already passed fires right away. */
    fun rescheduleSaved() {
        val time = prefs.getLong(KEY_TIME, -1L)
        if (time > 0) schedule(maxOf(time, System.currentTimeMillis() + 1_000))
    }

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    // Same request code and intent every time, so there is only ever one reminder:
    // scheduling again replaces the previous alarm, and cancel() matches it.
    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_FIRE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val KEY_TIME = "trigger_at"
    }
}
