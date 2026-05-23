package com.moodtracker.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.moodtracker.app.MainActivity
import com.moodtracker.app.R
import com.moodtracker.app.util.PreferencesManager
import kotlinx.coroutines.flow.first
import java.util.Calendar

class MoodReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val CHANNEL_ID = "mood_checkin"
        const val NOTIFICATION_ID = 1001
        const val WORK_NAME = "mood_reminder"
    }

    override suspend fun doWork(): Result {
        val context = applicationContext
        val prefs = PreferencesManager(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Check notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return Result.success() // Can't post without permission
            }
        }

        // Respect DND / silent mode
        val interruptionFilter = nm.currentInterruptionFilter
        if (interruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) {
            return Result.success() // Skip silently
        }

        // Respect user-configured quiet hours
        val quietStart = prefs.quietStartHour.first()
        val quietEnd = prefs.quietEndHour.first()
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        if (isInQuietHours(currentHour, quietStart, quietEnd)) {
            return Result.success() // Skip during quiet hours
        }

        // Create notification channel with vibration (safe to call repeatedly)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH // HIGH for heads-up on watch
        ).apply {
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 200, 100, 200) // double-tap feel
        }
        nm.createNotificationChannel(channel)

        // Build intent to open mood entry screen
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(context.getString(R.string.notification_text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVibrate(longArrayOf(0, 200, 100, 200))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
        return Result.success()
    }

    /**
     * Handles wrap-around quiet hours (e.g. 22:00 - 07:00).
     */
    private fun isInQuietHours(currentHour: Int, start: Int, end: Int): Boolean {
        return if (start <= end) {
            // Simple range: e.g., 8-17
            currentHour in start until end
        } else {
            // Wraps midnight: e.g., 22-7
            currentHour >= start || currentHour < end
        }
    }
}
