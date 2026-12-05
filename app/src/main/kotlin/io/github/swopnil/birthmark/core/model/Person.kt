package io.github.swopnil.birthmark.core.model

import androidx.compose.runtime.Immutable
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import java.time.Instant

@Immutable
data class Person(
    val id: Long = 0L,
    val name: String,
    val birthday: CalendarDate? = null,
    val yearKnown: Boolean = true,
    val calendarId: String,
    val relationship: Relationship = Relationship.OTHER,
    val tags: List<String> = emptyList(),
    val notes: String = "",
    val remindMe: Boolean = true,
    val reminders: List<PersonReminder> = defaultPersonReminders(),
    val events: List<PersonEvent> = emptyList(),
    val contactId: Long? = null,
    val contactLookupKey: String? = null,
    val createdAt: Instant = Instant.now(),
    val deletedAt: Instant? = null,
)
