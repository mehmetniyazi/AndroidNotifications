package com.example.androidnotifications.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * A foreground service that "syncs" photos. Its notification can't be dismissed while
 * the service runs, and the service keeps going after the app is closed. Pause, resume
 * and stop come back here as intents from the notification's buttons.
 */
class SyncService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var helper: NotificationHelper
    private var done = 0
    private var paused = false
    private var running = false

    private val tick = object : Runnable {
        override fun run() {
            // While paused the loop simply stops re-posting itself; setPaused(false)
            // posts it again, so there is never more than one tick in flight.
            if (paused) return
            done++
            if (done >= TOTAL) {
                finish()
            } else {
                helper.updateSync(done, TOTAL, paused = false)
                handler.postDelayed(this, STEP_MS)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        helper = NotificationHelper(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> if (!running) start()
            ACTION_PAUSE -> setPaused(true)
            ACTION_RESUME -> setPaused(false)
            ACTION_STOP -> {
                Toast.makeText(this, "Sync stopped", Toast.LENGTH_SHORT).show()
                stopEverything()
            }
        }
        return START_NOT_STICKY
    }

    private fun start() {
        running = true
        done = 0
        paused = false
        // Must be called within a few seconds of startForegroundService().
        ServiceCompat.startForeground(
            this, NotificationHelper.ID_SYNC,
            helper.syncNotification(done, TOTAL, paused),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        handler.postDelayed(tick, STEP_MS)
    }

    private fun setPaused(value: Boolean) {
        if (!running || paused == value) return
        paused = value
        helper.updateSync(done, TOTAL, paused)
        if (!paused) handler.postDelayed(tick, STEP_MS)
    }

    private fun finish() {
        stopEverything()
        helper.showSyncComplete(TOTAL)
    }

    private fun stopEverything() {
        handler.removeCallbacks(tick)
        running = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Android 15+ limits dataSync services to 6 hours a day; stop cleanly if we hit it. */
    override fun onTimeout(startId: Int, fgsType: Int) = stopEverything()

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.androidnotifications.SYNC_START"
        const val ACTION_PAUSE = "com.example.androidnotifications.SYNC_PAUSE"
        const val ACTION_RESUME = "com.example.androidnotifications.SYNC_RESUME"
        const val ACTION_STOP = "com.example.androidnotifications.SYNC_STOP"
        private const val TOTAL = 40
        private const val STEP_MS = 750L

        /** Starts the sync, unless the user switched its channel off. */
        fun start(context: Context): Boolean {
            if (!ChannelSettings(context).isEnabled(NotificationChannels.SYNC)) return false
            ContextCompat.startForegroundService(
                context, Intent(context, SyncService::class.java).setAction(ACTION_START)
            )
            return true
        }
    }
}
