package io.github.swopnil.birthmark.ui.format

import io.github.swopnil.birthmark.core.model.PersonReminder
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

fun reminderTimeLabel(
    reminder: PersonReminder,
    locale: Locale = Locale.getDefault(),
): String = LocalTime.of(reminder.hour, reminder.minute)
    .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))

fun reminderLeadLabel(daysBefore: Int): String = when (daysBefore) {
    0 -> "On the day"
    1 -> "1 day before"
    else -> "$daysBefore days before"
}

fun birthdayReminderSummary(
    reminders: List<PersonReminder>,
    locale: Locale = Locale.getDefault(),
): String {
    if (reminders.isEmpty()) return "No reminder times set"
    if (reminders.size == 1 && reminders.first().daysBefore == 0) {
        return "${reminderTimeLabel(reminders.first(), locale)} on their birthday"
    }
    val labels = reminders
        .sortedWith(compareBy({ it.daysBefore }, { it.hour }, { it.minute }))
        .map { reminder ->
            "${reminderTimeLabel(reminder, locale)} ${reminderLeadLabel(reminder.daysBefore).lowercase(locale)}"
        }
    return if (labels.size <= 2) {
        labels.joinToString(" · ")
    } else {
        "${labels.take(2).joinToString(" · ")} · +${labels.size - 2} more"
    }
}
