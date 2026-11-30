package com.example.androidnotifications.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

/**
 * Background work with WorkManager. Unlike a Handler delay, this work survives the app
 * being closed and runs even after a reboot; the worker posts a notification when it ends.
 */
object BackgroundJobs {

    private const val PERIODIC_NAME = "check_in"

    /** A one-off job that starts 10 seconds from now and "works" for a few seconds. */
    fun runOnce(context: Context) {
        val request = OneTimeWorkRequestBuilder<NotifyWorker>()
            .setInitialDelay(10, TimeUnit.SECONDS)
            .setInputData(workDataOf(NotifyWorker.KEY_MODE to NotifyWorker.MODE_ONCE))
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    /** A check-in every 15 minutes (the shortest period WorkManager allows). */
    fun startPeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<NotifyWorker>(15, TimeUnit.MINUTES)
            .setInputData(workDataOf(NotifyWorker.KEY_MODE to NotifyWorker.MODE_PERIODIC))
            .build()
        // KEEP: if check-ins are already scheduled, starting again leaves the existing
        // schedule alone instead of resetting its 15-minute timer.
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun stopPeriodic(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_NAME)
    }
}

class NotifyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val helper = NotificationHelper(applicationContext)
        when (inputData.getString(KEY_MODE)) {
            MODE_ONCE -> {
                delay(3_000) // pretend to do something useful
                helper.showBackgroundJobDone()
            }
            MODE_PERIODIC -> helper.showCheckIn()
        }
        return Result.success()
    }

    companion object {
        const val KEY_MODE = "mode"
        const val MODE_ONCE = "once"
        const val MODE_PERIODIC = "periodic"
    }
}
