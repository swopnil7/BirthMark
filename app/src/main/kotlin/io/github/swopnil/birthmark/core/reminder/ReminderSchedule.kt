package io.github.swopnil.birthmark.core.reminder

import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.eventOccurrences
import java.time.Duration
import java.time.LocalDateTime

data class ReminderCandidate(
    val occurrence: PersonEventOccurrence,
    val reminder: PersonReminder,
    val trigger: LocalDateTime,
) {
    val deliveryKey: String
        get() = buildString {
            append(trigger.toLocalDate())
            append('|')
            append(trigger.toLocalTime())
            append('|')
            append(occurrence.person.id)
            append('|')
            append(occurrence.event?.id ?: "birthday")
            append('|')
            append(reminder.daysBefore)
        }

    val occurrenceKey: String
        get() = buildString {
            append(occurrence.person.id)
            append('|')
            append(occurrence.event?.id ?: "birthday")
            append('|')
            append(occurrence.next.date)
        }
}

fun dueReminders(
    people: List<Person>,
    now: LocalDateTime,
    lookback: Duration = Duration.ofHours(2),
    scope: EventScope = EventScope.ALL_EVENTS,
): List<ReminderCandidate> {
    val windowStart = now.minus(lookback)
    val today = now.toLocalDate()

    return buildList {
        people
            .filter { scope.includesOtherEvents || it.birthday != null }
            .forEach { person ->
            person.eventOccurrences(today, scope).forEach { occurrence ->
                val schedules = when {
                    occurrence.isBirthday && person.remindMe ->
                        person.reminders.filter(PersonReminder::isValid)
                    !occurrence.isBirthday && occurrence.event?.remindMe == true ->
                        listOf(PersonReminder())
                    else -> emptyList()
                }

                schedules.forEach { reminder ->
                    val trigger = occurrence.next.date
                        .minusDays(reminder.daysBefore.toLong())
                        .atTime(reminder.hour, reminder.minute)
                    if (!trigger.isBefore(windowStart) && !trigger.isAfter(now)) {
                        add(
                            ReminderCandidate(
                                occurrence = occurrence,
                                reminder = reminder,
                                trigger = trigger,
                            ),
                        )
                    }
                }
            }
        }
    }.distinctBy(ReminderCandidate::deliveryKey)
}
