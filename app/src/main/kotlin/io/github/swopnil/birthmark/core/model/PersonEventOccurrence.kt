package io.github.swopnil.birthmark.core.model

import androidx.compose.runtime.Immutable
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import java.time.LocalDate

@Immutable
data class PersonEventOccurrence(
    val person: Person,
    val event: PersonEvent?,
    val next: NextBirthday,
) {
    val isBirthday: Boolean
        get() = event == null

    val isMemorial: Boolean
        get() = event?.type == EventType.MEMORIAL

    val title: String
        get() = event?.displayTitle() ?: "Birthday"

    val calendarId: String
        get() = event?.calendarId ?: person.calendarId

    val calendarDate: CalendarDate
        get() = event?.date ?: person.birthday ?: next.calendarDate

    val yearKnown: Boolean
        get() = event?.yearKnown ?: person.yearKnown

    val partnerName: String
        get() = event?.partnerName.orEmpty()

    val displayName: String
        get() = if (event?.type == EventType.ANNIVERSARY && partnerName.isNotBlank()) {
            "${person.name.trim()} & ${partnerName.trim()}"
        } else {
            person.name
        }

    val eventLabel: String
        get() = if (isBirthday) "Birthday" else title

    fun ageLabel(): String? {
        val years = next.age ?: return null
        return when {
            isBirthday -> "turns $years"
            event?.type == EventType.ANNIVERSARY -> "$years years"
            else -> "$years years"
        }
    }
}

fun Person.eventOccurrences(
    today: LocalDate = LocalDate.now(),
    scope: EventScope = EventScope.ALL_EVENTS,
): List<PersonEventOccurrence> =
    buildList {
        birthday?.let { birthday ->
            runCatching {
                EventRecurrence.next(
                    date = birthday,
                    calendarId = calendarId,
                    yearKnown = yearKnown,
                    today = today,
                )
            }.getOrNull()?.let { next ->
                add(
                    PersonEventOccurrence(
                        person = this@eventOccurrences,
                        event = null,
                        next = next,
                    ),
                )
            }
        }
        events.filter { scope.includes(it) }.forEach { event ->
            runCatching { EventRecurrence.next(this@eventOccurrences, event, today) }
                .getOrNull()
                ?.let { next ->
                    add(
                        PersonEventOccurrence(
                            person = this@eventOccurrences,
                            event = event,
                            next = next,
                        ),
                    )
                }
        }
    }

fun Person.nextOccurrence(
    today: LocalDate = LocalDate.now(),
    scope: EventScope = EventScope.ALL_EVENTS,
): PersonEventOccurrence? =
    eventOccurrences(today, scope).minByOrNull { it.next.daysUntil }
