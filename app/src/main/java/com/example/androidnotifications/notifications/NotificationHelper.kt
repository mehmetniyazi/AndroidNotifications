package com.example.androidnotifications.notifications

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.androidnotifications.IncomingCallActivity
import androidx.core.graphics.createBitmap
import com.example.androidnotifications.MainActivity
import com.example.androidnotifications.R

/** Builds and posts every kind of notification the demo screen offers. */
class NotificationHelper(context: Context) {

    private val context = context.applicationContext
    private val manager = NotificationManagerCompat.from(this.context)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val channelSettings = ChannelSettings(this.context)

    // ---------------------------------------------------------------- basics

    fun showSimple() = post(
        ID_SIMPLE,
        base(NotificationChannels.DEFAULT)
            .setContentTitle("Hello there 👋")
            .setContentText("This is a simple notification.")
    )

    /** Strong, repeating vibration. Channel carries the pattern on O+, builder on older. */
    fun showBuzzing() = post(
        ID_BUZZ,
        base(NotificationChannels.BUZZ)
            .setContentTitle("Bzzzt! Bzzzt!")
            .setContentText("Feel that? This one buzzes with a custom pattern.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVibrate(NotificationChannels.BUZZ_PATTERN)
            .setLights(0xFFFF5722.toInt(), 300, 300)
            .setColor(0xFFFF5722.toInt())
    )

    fun showSilent() = post(
        ID_SILENT,
        base(NotificationChannels.SILENT)
            .setContentTitle("Quiet update")
            .setContentText("No sound, no vibration, sits in the shade.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
    )

    /** Heads-up with alarm sound; drops down over whatever is on screen. */
    fun showUrgent() = post(
        ID_URGENT,
        base(NotificationChannels.URGENT)
            .setContentTitle("⚠️ Urgent alert")
            .setContentText("Something needs your attention right now!")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(Color.RED)
            .setColorized(true)
            .setVibrate(longArrayOf(0, 1000, 500, 1000))
    )

    // ---------------------------------------------------------------- rich styles

    fun showBigText() = post(
        ID_BIG_TEXT,
        base(NotificationChannels.DEFAULT)
            .setContentTitle("Long article")
            .setContentText("Expand me to read the whole thing…")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("The full story")
                    .setSummaryText("Big text style")
                    .bigText(
                        "This is a BigTextStyle notification. When collapsed, it shows a single " +
                            "line. When the user expands it, the whole text becomes visible, which " +
                            "is perfect for emails, articles, or any message that needs more than " +
                            "one line to make sense. Android shows up to about ten lines here."
                    )
            )
    )

    /** Rich notification: large thumbnail when collapsed, full-width image when expanded. */
    fun showBigPicture() {
        val picture = makePicture(800, 400)
        val thumb = makeAvatar(Color.parseColor("#3F51B5"), "AN")
        post(
            ID_BIG_PICTURE,
            base(NotificationChannels.DEFAULT)
                .setContentTitle("New photo shared")
                .setContentText("Expand to see the picture 🌄")
                .setLargeIcon(thumb)
                .setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(picture)
                        .bigLargeIcon(null as Bitmap?)
                        .setSummaryText("A sunset, drawn in code")
                )
        )
    }

    fun showInbox() = post(
        ID_INBOX,
        base(NotificationChannels.DEFAULT)
            .setContentTitle("5 new emails")
            .setContentText("ayse@example.com, mert@example.com and 3 more")
            .setNumber(5)
            .setStyle(
                NotificationCompat.InboxStyle()
                    .setBigContentTitle("5 new emails")
                    .addLine("Ayşe  Lunch tomorrow?")
                    .addLine("Mert  The build is green ✅")
                    .addLine("Zeynep  Slides for Monday")
                    .addLine("Can  Re: Notification demo")
                    .addLine("Elif  Weekend plans")
                    .setSummaryText("inbox@example.com")
            )
    )

    /** Chat-style conversation with an inline reply box. */
    fun showMessaging() {
        val me = Person.Builder().setName("You").build()
        val ayse = Person.Builder().setName("Ayşe").setKey("ayse").build()
        val now = System.currentTimeMillis()

        val style = NotificationCompat.MessagingStyle(me)
            .setConversationTitle("Weekend trip")
            .setGroupConversation(true)
            .addMessage("Are we still going on Saturday?", now - 120_000, ayse)
            .addMessage("Yes! Leaving at 9 🚗", now - 60_000, me)
            .addMessage("Great, I'll bring snacks 🍪", now, ayse)

        post(
            ID_MESSAGING,
            base(NotificationChannels.MESSAGES)
                .setStyle(style)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .addAction(replyAction(ID_MESSAGING))
                .addAction(
                    R.drawable.ic_check, "Mark read",
                    actionIntent(NotificationActionReceiver.ACTION_MARK_READ, ID_MESSAGING)
                )
        )
    }

    /** Called by the receiver after the user replies inline. */
    fun showReplySent(reply: String) = post(
        ID_MESSAGING,
        base(NotificationChannels.MESSAGES)
            .setContentTitle("Reply sent ✔")
            .setContentText(reply.ifBlank { "(empty reply)" })
            .setSilent(true)
            .setTimeoutAfter(4_000)
    )

    /** Custom layout built with RemoteViews, wrapped in the system decoration. */
    fun showCustomLayout() {
        val collapsed = RemoteViews(context.packageName, R.layout.notification_custom_small)
        val expanded = RemoteViews(context.packageName, R.layout.notification_custom_large)
        expanded.setImageViewBitmap(R.id.custom_image, makePicture(600, 240))
        post(
            ID_CUSTOM,
            base(NotificationChannels.DEFAULT)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(collapsed)
                .setCustomBigContentView(expanded)
        )
    }

    // ---------------------------------------------------------------- interactive

    fun showWithActions() = post(
        ID_ACTIONS,
        base(NotificationChannels.DEFAULT)
            .setContentTitle("Meeting in 15 minutes")
            .setContentText("Design review · Room 4")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(
                R.drawable.ic_check, "Mark done",
                actionIntent(NotificationActionReceiver.ACTION_MARK_READ, ID_ACTIONS)
            )
            .addAction(
                R.drawable.ic_notification, "Snooze 10s",
                actionIntent(NotificationActionReceiver.ACTION_SNOOZE, ID_ACTIONS)
            )
    )

    /** Simulated download that updates its progress bar, then completes. */
    fun showProgress() {
        val builder = base(NotificationChannels.PROGRESS)
            .setContentTitle("Downloading file.zip")
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(
                R.drawable.ic_notification, "Cancel",
                actionIntent(NotificationActionReceiver.ACTION_STOP, ID_PROGRESS)
            )

        // Brief indeterminate phase ("connecting"), then determinate steps.
        if (!post(ID_PROGRESS, builder.setContentText("Connecting…").setProgress(0, 0, true))) return

        var percent = 0
        val tick = object : Runnable {
            override fun run() {
                percent += 5
                if (percent < 100) {
                    post(ID_PROGRESS, builder.setContentText("$percent%").setProgress(100, percent, false))
                    mainHandler.postDelayed(this, 250)
                } else {
                    builder.clearActions()
                    post(
                        ID_PROGRESS,
                        builder.setContentTitle("Download complete")
                            .setContentText("file.zip saved")
                            .setProgress(0, 0, false)
                            .setOngoing(false)
                            .setAutoCancel(true)
                    )
                }
            }
        }
        mainHandler.postDelayed(tick, 1_000)
    }

    /** Visible countdown timer in the notification itself. */
    fun showCountdown() {
        val seconds = 30
        if (!post(
            ID_COUNTDOWN,
            base(NotificationChannels.SILENT)
                .setContentTitle("Tea timer 🍵")
                .setContentText("Your tea will be ready soon")
                .setWhen(System.currentTimeMillis() + seconds * 1000L)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setTimeoutAfter(seconds * 1000L)
        )) return
        mainHandler.postDelayed(
            { post(ID_COUNTDOWN + 1, base(NotificationChannels.BUZZ)
                .setContentTitle("Tea is ready! 🍵")
                .setContentText("Time's up.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVibrate(NotificationChannels.BUZZ_PATTERN)) },
            seconds * 1000L,
        )
    }

    // ---------------------------------------------------------------- behaviour

    /** Several notifications bundled under one summary. */
    fun showGrouped() {
        val names = listOf("Ayşe" to "Did you see the game?", "Mert" to "Pushed the fix 🚀", "Zeynep" to "Coffee at 3?")
        names.forEachIndexed { i, (who, text) ->
            val posted = post(
                ID_GROUP_BASE + i + 1,
                base(NotificationChannels.DEFAULT)
                    .setContentTitle(who)
                    .setContentText(text)
                    .setGroup(GROUP_KEY)
            )
            if (!posted) return
        }
        post(
            ID_GROUP_BASE,
            base(NotificationChannels.DEFAULT)
                .setContentTitle("${names.size} new messages")
                .setContentText(names.joinToString { it.first })
                .setStyle(
                    NotificationCompat.InboxStyle().also { s ->
                        names.forEach { (who, text) -> s.addLine("$who  $text") }
                    }.setSummaryText("Group chat")
                )
                .setGroup(GROUP_KEY)
                .setGroupSummary(true)
        )
    }

    /** Sticky notification that can't be swiped away; only its button removes it. */
    fun showOngoing() = post(
        ID_ONGOING,
        base(NotificationChannels.SILENT)
            .setContentTitle("Recording in progress 🔴")
            .setContentText("Swiping won't remove me. Tap Stop.")
            .setOngoing(true)
            .setAutoCancel(false)
            .setUsesChronometer(true)
            .setWhen(System.currentTimeMillis())
            .addAction(
                R.drawable.ic_notification, "Stop",
                actionIntent(NotificationActionReceiver.ACTION_STOP, ID_ONGOING)
            )
    )

    fun showDelayed(
        delayMs: Long = 5_000L,
        title: String = "⏰ Delayed notification",
        text: String = "Posted ${delayMs / 1000} seconds after you tapped.",
    ) {
        mainHandler.postDelayed({
            post(
                ID_DELAYED,
                base(NotificationChannels.DEFAULT)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
            )
        }, delayMs)
    }

    /** Posted by [ReminderReceiver] when the scheduled alarm goes off. */
    fun showReminder() = post(
        ID_REMINDER,
        base(NotificationChannels.REMINDERS)
            .setContentTitle("⏱️ Reminder")
            .setContentText("This is the reminder you scheduled.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(
                R.drawable.ic_notification, "Snooze 10s",
                actionIntent(NotificationActionReceiver.ACTION_SNOOZE, ID_REMINDER)
            )
    )

    /** Posted by [NotifyWorker] when the one-off background job finishes. */
    fun showBackgroundJobDone() = post(
        ID_BACKGROUND_JOB,
        base(NotificationChannels.BACKGROUND)
            .setContentTitle("🛠️ Background job finished")
            .setContentText("WorkManager ran this even if you closed the app.")
    )

    /** Posted by [NotifyWorker] every 15 minutes until stopped. */
    fun showCheckIn() = post(
        ID_CHECK_IN,
        base(NotificationChannels.BACKGROUND)
            .setContentTitle("🔁 Check-in")
            .setContentText("Your 15-minute check-in. Tap Stop to end them.")
            .setOnlyAlertOnce(true)
            .addAction(
                R.drawable.ic_notification, "Stop check-ins",
                actionIntent(NotificationActionReceiver.ACTION_STOP_CHECK_INS, ID_CHECK_IN)
            )
    )

    // ---------------------------------------------------------------- foreground service

    /** The notification [SyncService] runs under: progress plus pause/resume and stop. */
    fun syncNotification(done: Int, total: Int, paused: Boolean): Notification {
        val builder = base(NotificationChannels.SYNC)
            .setContentTitle(if (paused) "Sync paused ⏸️" else "Syncing photos ☁️")
            .setContentText("$done of $total photos")
            .setProgress(total, done, false)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            // Show right away instead of the up-to-10s delay Android 12+ may add.
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (paused) {
            builder.addAction(R.drawable.ic_notification, "Resume", serviceIntent(SyncService.ACTION_RESUME))
        } else {
            builder.addAction(R.drawable.ic_notification, "Pause", serviceIntent(SyncService.ACTION_PAUSE))
        }
        builder.addAction(R.drawable.ic_notification, "Stop", serviceIntent(SyncService.ACTION_STOP))
        return builder.build()
    }

    fun updateSync(done: Int, total: Int, paused: Boolean) {
        if (!hasPermission()) return
        manager.notify(ID_SYNC, syncNotification(done, total, paused))
    }

    fun showSyncComplete(total: Int) = post(
        ID_SYNC_DONE,
        base(NotificationChannels.SYNC)
            .setContentTitle("Sync complete ✅")
            .setContentText("$total photos backed up")
    )

    // ---------------------------------------------------------------- full-screen intent

    /** True if Android lets this app open a full-screen intent (users can revoke it on 14+). */
    fun canUseFullScreenIntent(): Boolean = manager.canUseFullScreenIntent()

    /**
     * A ringing call: on a locked or idle screen the system opens [IncomingCallActivity]
     * straight away; while the phone is in use it shows as a heads-up with Answer/Decline.
     */
    fun showIncomingCall(delayMs: Long = 5_000L) {
        mainHandler.postDelayed({
            val caller = "Ayşe"
            val person = Person.Builder()
                .setName(caller)
                .setIcon(IconCompat.createWithBitmap(makeAvatar(Color.parseColor("#43A047"), "A")))
                .setImportant(true)
                .build()
            val decline = actionIntent(NotificationActionReceiver.ACTION_DECLINE_CALL, ID_CALL)
            post(
                ID_CALL,
                base(NotificationChannels.CALLS)
                    .setContentText("Incoming call")
                    .setStyle(NotificationCompat.CallStyle.forIncomingCall(person, decline, callIntent(caller, answered = true)))
                    .setFullScreenIntent(callIntent(caller, answered = false), true)
                    .setContentIntent(callIntent(caller, answered = false))
                    .setCategory(NotificationCompat.CATEGORY_CALL)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setTimeoutAfter(30_000)
            )
        }, delayMs)
    }

    fun cancelAll() = manager.cancelAll()

    // ---------------------------------------------------------------- building blocks

    private fun base(channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentIntent(openAppIntent())
        .setAutoCancel(true)

    private fun hasPermission() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    /** Posts the notification unless permission is missing or its channel is switched off. */
    private fun post(id: Int, builder: NotificationCompat.Builder): Boolean {
        if (!hasPermission()) return false
        val notification = builder.build()
        val channelId = NotificationCompat.getChannelId(notification)
        if (channelId != null && !channelSettings.isEnabled(channelId)) {
            Toast.makeText(
                context,
                "\"${NotificationChannels.nameOf(channelId)}\" channel is switched off",
                Toast.LENGTH_SHORT,
            ).show()
            return false
        }
        manager.notify(id, notification)
        return true
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun actionIntent(action: String, notificationId: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, action.hashCode() + notificationId,
            Intent(context, NotificationActionReceiver::class.java)
                .setAction(action)
                .putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun callIntent(caller: String, answered: Boolean): PendingIntent = PendingIntent.getActivity(
        context, if (answered) 1 else 0,
        Intent(context, IncomingCallActivity::class.java)
            .putExtra(IncomingCallActivity.EXTRA_CALLER, caller)
            .putExtra(IncomingCallActivity.EXTRA_ANSWERED, answered)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun serviceIntent(action: String): PendingIntent = PendingIntent.getService(
        context, action.hashCode(),
        Intent(context, SyncService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun replyAction(notificationId: Int): NotificationCompat.Action {
        val remoteInput = RemoteInput.Builder(NotificationActionReceiver.KEY_TEXT_REPLY)
            .setLabel("Type a reply…")
            .build()
        // RemoteInput needs a MUTABLE PendingIntent so the system can attach the typed text.
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val intent = PendingIntent.getBroadcast(
            context, notificationId,
            Intent(context, NotificationActionReceiver::class.java)
                .setAction(NotificationActionReceiver.ACTION_REPLY)
                .putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId),
            flags,
        )
        return NotificationCompat.Action.Builder(R.drawable.ic_reply, "Reply", intent)
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()
    }

    /** A sunset scene drawn on a Canvas, so the demo needs no image assets. */
    private fun makePicture(width: Int, height: Int): Bitmap {
        val bmp = createBitmap(width, height)
        val canvas = Canvas(bmp)
        val sky = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.parseColor("#1A237E"), Color.parseColor("#E91E63"), Color.parseColor("#FFB74D")),
                null, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), sky)
        canvas.drawCircle(width * 0.5f, height * 0.78f, height * 0.22f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFEB3B")
        })
        canvas.drawRect(0f, height * 0.78f, width.toFloat(), height.toFloat(), Paint().apply {
            color = Color.parseColor("#263238")
        })
        return bmp
    }

    private fun makeAvatar(color: Int, initials: String): Bitmap {
        val size = 128
        val bmp = createBitmap(size, size)
        val canvas = Canvas(bmp)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textSize = size * 0.4f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText(initials, size / 2f, size / 2f - (text.descent() + text.ascent()) / 2, text)
        return bmp
    }

    companion object {
        private const val ID_SIMPLE = 1
        private const val ID_BUZZ = 2
        private const val ID_SILENT = 3
        private const val ID_URGENT = 4
        private const val ID_BIG_TEXT = 10
        private const val ID_BIG_PICTURE = 11
        private const val ID_INBOX = 12
        private const val ID_MESSAGING = 13
        private const val ID_CUSTOM = 14
        private const val ID_ACTIONS = 20
        private const val ID_PROGRESS = 21
        private const val ID_COUNTDOWN = 22
        private const val ID_ONGOING = 30
        private const val ID_DELAYED = 31
        private const val ID_REMINDER = 40
        private const val ID_BACKGROUND_JOB = 41
        private const val ID_CHECK_IN = 42
        const val ID_SYNC = 50
        private const val ID_SYNC_DONE = 51
        const val ID_CALL = 60
        private const val ID_GROUP_BASE = 100
        private const val GROUP_KEY = "com.example.androidnotifications.CHAT_GROUP"
    }
}
