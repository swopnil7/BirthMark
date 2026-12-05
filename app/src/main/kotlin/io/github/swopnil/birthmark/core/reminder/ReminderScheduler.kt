package io.github.swopnil.birthmark.core.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class ReminderScheduler(
    private val context: Context,
) {
    fun schedule() {
        val request = PeriodicWorkRequestBuilder<BirthdayReminderWorker>(
            CHECK_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        )
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun snooze(delayMinutes: Long = SNOOZE_MINUTES) {
        val request = OneTimeWorkRequestBuilder<BirthdayReminderWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(workDataOf(INPUT_SNOOZE to true))
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context).enqueue(request)
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        const val INPUT_SNOOZE = "snoozed_reminder"
        const val SNOOZE_MINUTES = 60L
        private const val CHECK_INTERVAL_MINUTES = 15L
        private const val UNIQUE_WORK_NAME = "birthday-reminders"
        private const val WORK_TAG = "birthday-reminders"
    }
}
