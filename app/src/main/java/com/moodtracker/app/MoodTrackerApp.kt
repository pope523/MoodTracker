package com.moodtracker.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.moodtracker.app.util.PreferencesManager
import com.moodtracker.app.worker.MoodReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MoodTrackerApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        scheduleReminderWorker()
    }

    private fun scheduleReminderWorker() {
        appScope.launch {
            val prefs = PreferencesManager(this@MoodTrackerApp)
            val intervalMinutes = prefs.promptIntervalMinutes.first()
            enqueueReminder(intervalMinutes.toLong())
        }
    }

    private fun enqueueReminder(intervalMinutes: Long) {
        // WorkManager minimum periodic interval is 15 minutes
        val safeInterval = intervalMinutes.coerceAtLeast(15)

        val workRequest = PeriodicWorkRequestBuilder<MoodReminderWorker>(
            safeInterval, TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            MoodReminderWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    /**
     * Called from SettingsScreen when user changes the interval.
     * Cancels old worker and enqueues with the new interval.
     */
    fun rescheduleReminder(newIntervalMinutes: Int) {
        enqueueReminder(newIntervalMinutes.toLong())
    }
}
