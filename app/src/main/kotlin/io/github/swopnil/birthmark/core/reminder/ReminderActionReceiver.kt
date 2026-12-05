package io.github.swopnil.birthmark.core.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.contacts.ContactRepository
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class ReminderActionReceiver : BroadcastReceiver(), KoinComponent {
    private val personRepository: PersonRepository by inject()
    private val contactRepository: ContactRepository by inject()
    private val reminderScheduler: ReminderScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handle(appContext, intent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handle(context: Context, intent: Intent) {
        val deliveryStore = ReminderDeliveryStore(context)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)

        when (intent.action) {
            ACTION_SEND_WISH -> {
                val personId = intent.getLongExtra(EXTRA_PERSON_ID, -1L)
                if (personId > 0L) sendWish(context, personId)
            }

            ACTION_SNOOZE -> {
                val fromDismiss = intent.getBooleanExtra(EXTRA_FROM_DISMISS, false)
                if (fromDismiss && deliveryStore.consumeIgnoreDismiss(notificationId)) {
                    return
                }
                if (!fromDismiss) {
                    deliveryStore.markIgnoreDismiss(notificationId)
                }

                val deliveryKeys = intent.getStringArrayListExtra(EXTRA_DELIVERY_KEYS).orEmpty()
                if (deliveryKeys.isNotEmpty()) {
                    val until = System.currentTimeMillis() +
                        TimeUnit.MINUTES.toMillis(ReminderScheduler.SNOOZE_MINUTES)
                    deliveryStore.snooze(deliveryKeys, until)
                    reminderScheduler.snooze()
                }
                cancel(context, notificationId)
                toast(context, "Snoozed for 1 hour")
            }

            ACTION_MARK_CELEBRATED -> {
                deliveryStore.markIgnoreDismiss(notificationId)
                val occurrenceKeys = intent.getStringArrayListExtra(EXTRA_OCCURRENCE_KEYS).orEmpty()
                if (occurrenceKeys.isNotEmpty()) {
                    deliveryStore.markCelebrated(occurrenceKeys)
                }
                cancel(context, notificationId)
                toast(context, "Marked done")
            }
        }
    }

    private suspend fun sendWish(context: Context, personId: Long) {
        val person = personRepository.getPerson(personId) ?: return
        val linkedContact = person.contactId?.let { contactRepository.getLinkedContact(it) }
        val phone = linkedContact?.phones?.firstOrNull()
        val message = "Happy birthday, ${person.name.trim().ifBlank { "friend" }}!"

        if (phone != null) {
            val digits = (phone.normalizedNumber ?: phone.number).filter(Char::isDigit)
            if (digits.length >= 5) {
                val whatsapp = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("whatsapp://send?phone=$digits&text=${Uri.encode(message)}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (startActivitySafely(context, whatsapp)) return
            }

            val sms = Intent(
                Intent.ACTION_SENDTO,
                Uri.fromParts("smsto", phone.number, null),
            ).apply {
                putExtra("sms_body", message)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (startActivitySafely(context, sms)) return
        }

        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(share, "Send wishes")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!startActivitySafely(context, chooser)) {
            toast(context, "No app found to send a wish")
        }
    }

    private fun startActivitySafely(context: Context, intent: Intent): Boolean =
        runCatching { context.startActivity(intent) }.isSuccess

    private fun cancel(context: Context, notificationId: Int) {
        if (notificationId >= 0) {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }

    private fun toast(context: Context, message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val ACTION_SEND_WISH = "io.github.swopnil.birthmark.action.SEND_WISH"
        const val ACTION_SNOOZE = "io.github.swopnil.birthmark.action.SNOOZE"
        const val ACTION_MARK_CELEBRATED = "io.github.swopnil.birthmark.action.MARK_CELEBRATED"

        const val EXTRA_NOTIFICATION_ID = "io.github.swopnil.birthmark.extra.NOTIFICATION_ID"
        const val EXTRA_DELIVERY_KEYS = "io.github.swopnil.birthmark.extra.DELIVERY_KEYS"
        const val EXTRA_OCCURRENCE_KEYS = "io.github.swopnil.birthmark.extra.OCCURRENCE_KEYS"
        const val EXTRA_PERSON_ID = "io.github.swopnil.birthmark.extra.PERSON_ID"
        const val EXTRA_FROM_DISMISS = "io.github.swopnil.birthmark.extra.FROM_DISMISS"
    }
}
