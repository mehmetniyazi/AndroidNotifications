package com.example.androidnotifications.notifications

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit

/**
 * Per-channel on/off switches.
 *
 * An app can't change a channel's importance after creating it (only the user can, in
 * system settings), so the switch is an in-app gate: [NotificationHelper] skips posting
 * to a channel that is switched off. The user's own system-level block is read
 * separately so the UI can show it and link to the right settings page.
 */
class ChannelSettings(context: Context) {

    private val context = context.applicationContext
    private val prefs = this.context.getSharedPreferences("channel_switches", Context.MODE_PRIVATE)
    private val manager = NotificationManagerCompat.from(this.context)

    /** The in-app switch. Defaults to on. */
    fun isEnabled(channelId: String): Boolean = prefs.getBoolean(channelId, true)

    fun setEnabled(channelId: String, enabled: Boolean) = prefs.edit { putBoolean(channelId, enabled) }

    /** True if the user turned this channel off in system settings. */
    fun isBlockedBySystem(channelId: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val channel = manager.getNotificationChannelCompat(channelId) ?: return false
        return channel.importance == NotificationManagerCompat.IMPORTANCE_NONE
    }

    /** Opens the system settings page for one channel (or the app's page before O). */
    fun systemSettingsIntent(channelId: String): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(android.net.Uri.fromParts("package", context.packageName, null))
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
