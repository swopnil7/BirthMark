package io.github.swopnil.birthmark.core.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.swopnil.birthmark.MainActivity
import io.github.swopnil.birthmark.R
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class BirthdayReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val personRepository: PersonRepository by inject()
    private val settingsRepository: SettingsRepository by inject()

    override suspend fun doWork(): Result {
        val now = LocalDateTime.now()
        val deliveryStore = ReminderDeliveryStore(applicationContext)
        deliveryStore.clearExpiredSnoozes()

        val settings = settingsRepository.current()
        if (settings.quietHoursEnabled && isQuietHours()) return Result.success()

        val people = personRepository.getRemindablePeople()
        val lookback = if (inputData.getBoolean(ReminderScheduler.INPUT_SNOOZE, false)) {
            Duration.ofHours(24)
        } else {
            Duration.ofHours(2)
        }
        val due = dueReminders(people, now, lookback, settings.eventScope)
            .filterNot { deliveryStore.isCelebrated(it.occurrenceKey) }
            .filterNot { deliveryStore.isSnoozed(it.deliveryKey) }
        if (due.isEmpty()) return Result.success()
        if (!canPostNotifications(applicationContext)) return Result.success()

        val unsent = due.filterNot { deliveryStore.isSent(it.deliveryKey) }
        if (unsent.isEmpty()) return Result.success()
        ensureNotificationChannel()

        unsent
            .groupBy { candidate ->
                ReminderGroupKey(
                    trigger = candidate.trigger,
                    daysUntil = candidate.occurrence.next.daysUntil,
                )
            }
            .forEach { (key, candidates) ->
                showNotification(key, candidates, deliveryStore)
                deliveryStore.markSent(candidates.map { it.deliveryKey })
            }
        return Result.success()
    }

    private fun isQuietHours(): Boolean {
        val hour = LocalTime.now().hour
        return hour >= 22 || hour < 7
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureNotificationChannel() {
        if (channelCreated) return
        NotificationManagerCompat.from(applicationContext).createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Birthday and event reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "A gentle nudge for the dates you care about"
            },
        )
        channelCreated = true
    }

    @SuppressLint("MissingPermission")
    private fun showNotification(
        key: ReminderGroupKey,
        candidates: List<ReminderCandidate>,
        deliveryStore: ReminderDeliveryStore,
    ) {
        val manager = NotificationManagerCompat.from(applicationContext)
        val notificationId = notificationId(key)
        val single = candidates.singleOrNull()?.occurrence
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                single?.let {
                    putExtra(MainActivity.EXTRA_OPEN_PERSON_ID, it.person.id)
                }
                putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val first = candidates.first()
        val whenText = reminderWhenText(key.daysUntil)
        val allBirthdays = candidates.all { it.occurrence.isBirthday }
        val title = if (candidates.size == 1) {
            val occurrence = first.occurrence
            if (occurrence.isBirthday) {
                "${occurrence.displayName}'s birthday $whenText"
            } else {
                val summary = occurrence.eventLabel.replaceFirstChar { it.lowercase() }
                "${occurrence.displayName}'s $summary $whenText"
            }
        } else {
            val label = if (allBirthdays) "birthdays" else "reminders"
            "${candidates.size} $label $whenText"
        }
        val text = if (candidates.size == 1) {
            if (first.occurrence.isBirthday) {
                "Take a moment to send a wish."
            } else {
                "Take a moment to mark the day."
            }
        } else {
            candidates
                .map { it.occurrence.person.name }
                .distinct()
                .joinToString(", ")
        }

        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_birthday)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent)
            .setDeleteIntent(
                actionPendingIntent(
                    ReminderActionReceiver.ACTION_SNOOZE,
                    key,
                    candidates,
                    notificationId,
                    fromDismiss = true,
                ),
            )
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        if (single != null) {
            if (single.isBirthday && !single.isMemorial && key.daysUntil == 0L) {
                builder.addAction(
                    R.drawable.ic_notification_wish,
                    "🎉 Wish",
                    actionPendingIntent(
                        ReminderActionReceiver.ACTION_SEND_WISH,
                        key,
                        candidates,
                        notificationId,
                    ),
                )
            }
            builder.addAction(
                R.drawable.ic_notification_snooze,
                "💤 Snooze",
                actionPendingIntent(
                    ReminderActionReceiver.ACTION_SNOOZE,
                    key,
                    candidates,
                    notificationId,
                ),
            )
            builder.addAction(
                R.drawable.ic_notification_done,
                single.doneActionLabel(),
                actionPendingIntent(
                    ReminderActionReceiver.ACTION_MARK_CELEBRATED,
                    key,
                    candidates,
                    notificationId,
                ),
            )
        } else {
            builder.addAction(
                R.drawable.ic_notification_snooze,
                "💤 Snooze all",
                actionPendingIntent(
                    ReminderActionReceiver.ACTION_SNOOZE,
                    key,
                    candidates,
                    notificationId,
                ),
            )
            builder.addAction(
                R.drawable.ic_notification_done,
                "✅ All done",
                actionPendingIntent(
                    ReminderActionReceiver.ACTION_MARK_CELEBRATED,
                    key,
                    candidates,
                    notificationId,
                ),
            )
        }

        deliveryStore.clearIgnoreDismiss(notificationId)
        manager.notify(notificationId, builder.build())
    }

    private fun actionPendingIntent(
        action: String,
        key: ReminderGroupKey,
        candidates: List<ReminderCandidate>,
        notificationId: Int,
        fromDismiss: Boolean = false,
    ): PendingIntent {
        val intent = Intent(applicationContext, ReminderActionReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putStringArrayListExtra(
                ReminderActionReceiver.EXTRA_DELIVERY_KEYS,
                ArrayList(candidates.map { it.deliveryKey }),
            )
            putStringArrayListExtra(
                ReminderActionReceiver.EXTRA_OCCURRENCE_KEYS,
                ArrayList(candidates.map { it.occurrenceKey }),
            )
            putExtra(ReminderActionReceiver.EXTRA_FROM_DISMISS, fromDismiss)
            candidates.singleOrNull()?.let { candidate ->
                putExtra(ReminderActionReceiver.EXTRA_PERSON_ID, candidate.occurrence.person.id)
            }
        }

        return PendingIntent.getBroadcast(
            applicationContext,
            notificationId xor action.hashCode() xor fromDismiss.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun PersonEventOccurrence.doneActionLabel(): String =
        when {
            isMemorial -> "✅ Remembered"
            else -> "✅ Done"
        }

    private fun reminderWhenText(daysUntil: Long): String = when (daysUntil) {
        0L -> "today"
        1L -> "tomorrow"
        else -> "in $daysUntil days"
    }

    private fun notificationId(key: ReminderGroupKey): Int =
        ("${key.trigger}|${key.daysUntil}").hashCode() and 0x7fffffff

    private data class ReminderGroupKey(
        val trigger: LocalDateTime,
        val daysUntil: Long,
    )

    private companion object {
        const val CHANNEL_ID = "birthday_reminders"
        @Volatile
        var channelCreated = false
    }
}
