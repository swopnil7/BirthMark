package io.github.swopnil.birthmark.core.data

import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.data.local.PersonEntity
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEvent
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.defaultPersonReminders
import io.github.swopnil.birthmark.core.model.normalizeTags
import io.github.swopnil.birthmark.core.model.Relationship
import java.time.Instant
import kotlinx.serialization.json.Json

private val eventsJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

internal fun PersonEntity.toDomain(): Person = Person(
    id = id,
    name = name,
    birthday = birthdayOrNull(
        birthdayYear,
        birthdayMonth,
        birthdayDay,
        birthdayLeapMonth,
        birthdayLeapDay,
    ),
    yearKnown = birthYearKnown,
    calendarId = calendarId,
    relationship = Relationship.fromStorage(relationship),
    tags = decodeTags(tagsJson),
    notes = notes,
    remindMe = remindMe,
    reminders = decodeReminders(remindersJson),
    events = decodeEvents(additionalEventsJson),
    contactId = contactId,
    contactLookupKey = contactLookupKey,
    createdAt = Instant.ofEpochMilli(createdAtEpochMillis),
    deletedAt = deletedAtEpochMillis?.let(Instant::ofEpochMilli),
)

internal fun Person.toEntity(): PersonEntity = PersonEntity(
    id = id,
    name = name,
    birthdayYear = birthday?.year,
    birthdayMonth = birthday?.month,
    birthdayDay = birthday?.day,
    birthdayLeapMonth = birthday?.leapMonth ?: false,
    birthdayLeapDay = birthday?.leapDay ?: false,
    birthYearKnown = yearKnown,
    calendarId = calendarId,
    relationship = relationship.name,
    tagsJson = eventsJson.encodeToString(tags),
    notes = notes,
    remindMe = remindMe,
    additionalEventsJson = eventsJson.encodeToString(events),
    remindersJson = eventsJson.encodeToString(reminders),
    contactId = contactId,
    contactLookupKey = contactLookupKey,
    createdAtEpochMillis = createdAt.toEpochMilli(),
    deletedAtEpochMillis = deletedAt?.toEpochMilli(),
)

private fun birthdayOrNull(
    year: Int?,
    month: Int?,
    day: Int?,
    leapMonth: Boolean,
    leapDay: Boolean,
): CalendarDate? {
    if (year == null || month == null || day == null) return null
    if (year <= 0 || month !in 1..12 || day <= 0) return null
    return runCatching {
        CalendarDate(year, month, day, leapMonth, leapDay)
    }.getOrNull()
}

private fun decodeEvents(raw: String): List<PersonEvent> {
    if (raw.isBlank() || raw == "[]") return emptyList()
    return runCatching { eventsJson.decodeFromString<List<PersonEvent>>(raw) }
        .getOrDefault(emptyList())
}

private fun decodeTags(raw: String): List<String> {
    if (raw.isBlank() || raw == "[]") return emptyList()
    return runCatching { eventsJson.decodeFromString<List<String>>(raw) }
        .map(::normalizeTags)
        .getOrDefault(emptyList())
}

private fun decodeReminders(raw: String): List<PersonReminder> {
    if (raw.isBlank() || raw == "[]") return emptyList()
    return runCatching { eventsJson.decodeFromString<List<PersonReminder>>(raw) }
        .map { reminders ->
            reminders
                .filter(PersonReminder::isValid)
                .distinctBy { reminder ->
                    Triple(reminder.daysBefore, reminder.hour, reminder.minute)
                }
                .sortedWith(compareBy({ it.daysBefore }, { it.hour }, { it.minute }))
        }
        .getOrDefault(defaultPersonReminders())
}
