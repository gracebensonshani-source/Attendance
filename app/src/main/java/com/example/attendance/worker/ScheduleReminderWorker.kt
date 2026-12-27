package com.example.attendance.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class ScheduleReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val sessionTitle = inputData.getString(KEY_SESSION_TITLE) ?: "Scheduled Session"
        val sessionTime = inputData.getString(KEY_SESSION_TIME) ?: "Upcoming"

        NotificationHelper.showReminderNotification(
            applicationContext,
            "Upcoming Attendance Session",
            "Reminder: '$sessionTitle' is scheduled for $sessionTime. Don't forget to record attendance!"
        )

        return Result.success()
    }

    companion object {
        const val KEY_SESSION_TITLE = "KEY_SESSION_TITLE"
        const val KEY_SESSION_TIME = "KEY_SESSION_TIME"

        fun scheduleOneTimeReminder(context: Context, title: String, timeStr: String, delaySeconds: Long) {
            val inputData = workDataOf(
                KEY_SESSION_TITLE to title,
                KEY_SESSION_TIME to timeStr
            )

            val workRequest = OneTimeWorkRequestBuilder<ScheduleReminderWorker>()
                .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
                .setInputData(inputData)
                .build()

            WorkManager.getInstance(context).enqueue(workRequest)
        }
    }
}