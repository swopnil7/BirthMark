package io.github.swopnil.birthmark.core.data.backup

import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEvent
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.defaultPersonReminders
import io.github.swopnil.birthmark.core.model.normalizeTags
import io.github.swopnil.birthmark.core.model.Relationship
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupDocument(
    val app: String = "BirthMark",
    val version: Int = 1,
    val exportedAt: String = "",
    val people: List<BackupPerson> = emptyList(),
)

@Serializable
data class BackupPerson(
    val name: String,
    val birthday: String? = null,
    val birthdayLeapMonth: Boolean = false,
    val birthdayLeapDay: Boolean = false,
    val yearKnown: Boolean = true,
    val calendarId: String,
    val relationship: String = "OTHER",
    val tags: List<String> = emptyList(),
    val notes: String = "",
    val remindMe: Boolean = true,
    val reminders: List<BackupReminder>? = null,
    val events: List<BackupEvent> = emptyList(),
    val contactId: Long? = null,
    val contactLookupKey: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class BackupReminder(
    val daysBefore: Int = 0,
    val hour: Int = 9,
    val minute: Int = 0,
)

@Serializable
data class BackupEvent(
    val id: String = "",
    val type: String = "OTHER",
    val title: String = "",
    val partnerName: String = "",
    val date: String,
    val dateLeapMonth: Boolean = false,
    val dateLeapDay: Boolean = false,
    val calendarId: String,
    val yearKnown: Boolean = true,
    val remindMe: Boolean = true,
)

data class ImportResult(
    val imported: Int,
    val skipped: Int,
)

class BackupManager(
    private val repository: PersonRepository,
) {
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    suspend fun export(): String = withContext(Dispatchers.Default) {
        val people = repository.getAll()
        val document = BackupDocument(
            exportedAt = Instant.now().toString(),
            people = people.map { person ->
                BackupPerson(
                    name = person.name,
                    birthday = person.birthday?.toString(),
                    birthdayLeapMonth = person.birthday?.leapMonth ?: false,
                    birthdayLeapDay = person.birthday?.leapDay ?: false,
                    yearKnown = person.yearKnown,
                    calendarId = person.calendarId,
                    relationship = person.relationship.name,
                    tags = person.tags,
                    notes = person.notes,
                    remindMe = person.remindMe,
                    reminders = person.reminders.map { reminder ->
                        BackupReminder(
                            daysBefore = reminder.daysBefore,
                            hour = reminder.hour,
                            minute = reminder.minute,
                        )
                    },
                    events = person.events.map { event ->
                        BackupEvent(
                            id = event.id,
                            type = event.type.name,
                            title = event.title,
                            partnerName = event.partnerName,
                            date = event.date.toString(),
                            dateLeapMonth = event.date.leapMonth,
                            dateLeapDay = event.date.leapDay,
                            calendarId = event.calendarId,
                            yearKnown = event.yearKnown,
                            remindMe = event.remindMe,
                        )
                    },
                    contactId = person.contactId,
                    contactLookupKey = person.contactLookupKey,
                    createdAt = person.createdAt.toString(),
                )
            },
        )
        json.encodeToString(BackupDocument.serializer(), document)
    }

    suspend fun import(raw: String): ImportResult = withContext(Dispatchers.Default) {
        val document = json.decodeFromString(BackupDocument.serializer(), raw)
        val existingKeys = repository.getAll()
            .map { person -> person.identityKey() }
            .toMutableSet()

        val toInsert = mutableListOf<Person>()
        var skipped = 0

        document.people.forEach { entry ->
            val name = entry.name.trim()
            val calendar = CalendarSystems.byId(entry.calendarId)
            val birthday = entry.birthday?.let {
                parseCalendarDate(it, entry.birthdayLeapMonth, entry.birthdayLeapDay)
            }
            val events = entry.events.mapNotNull(::parseEvent)

            if (name.isEmpty() || calendar == null || (birthday == null && events.isEmpty())) {
                skipped += 1
                return@forEach
            }
            if (birthday != null && !runCatching { calendar.isValid(birthday) }.getOrDefault(false)) {
                skipped += 1
                return@forEach
            }

            val person = Person(
                name = name,
                birthday = birthday,
                yearKnown = entry.yearKnown,
                calendarId = calendar.id,
                relationship = Relationship.fromStorage(entry.relationship),
                tags = normalizeTags(entry.tags),
                notes = entry.notes.trim(),
                remindMe = entry.remindMe,
                reminders = entry.reminders
                    ?.mapNotNull(::parseReminder)
                    ?: defaultPersonReminders(),
                events = events,
                contactId = entry.contactId,
                contactLookupKey = entry.contactLookupKey,
                createdAt = entry.createdAt
                    ?.let { runCatching { Instant.parse(it) }.getOrNull() }
                    ?: Instant.now(),
            )

            if (!existingKeys.add(person.identityKey())) {
                skipped += 1
                return@forEach
            }

            toInsert += person
        }

        repository.addAll(toInsert)
        ImportResult(imported = toInsert.size, skipped = skipped)
    }

    private fun parseReminder(entry: BackupReminder): PersonReminder? {
        val reminder = PersonReminder(
            daysBefore = entry.daysBefore,
            hour = entry.hour,
            minute = entry.minute,
        )
        return reminder.takeIf(PersonReminder::isValid)
    }

    private fun parseEvent(entry: BackupEvent): PersonEvent? {
        val calendar = CalendarSystems.byId(entry.calendarId) ?: return null
        val date = parseCalendarDate(
            entry.date,
            entry.dateLeapMonth,
            entry.dateLeapDay,
        ) ?: return null
        if (!runCatching { calendar.isValid(date) }.getOrDefault(false)) return null
        return PersonEvent(
            id = entry.id.ifBlank { java.util.UUID.randomUUID().toString() },
            type = EventType.fromStorage(entry.type),
            title = entry.title.trim(),
            partnerName = entry.partnerName.trim(),
            date = date,
            calendarId = calendar.id,
            yearKnown = entry.yearKnown,
            remindMe = entry.remindMe,
        )
    }

    private fun parseCalendarDate(
        value: String,
        leapMonth: Boolean,
        leapDay: Boolean,
    ): CalendarDate? {
        val parts = value.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return runCatching {
            CalendarDate(year, month, day, leapMonth, leapDay)
        }.getOrNull()
    }

    private fun Person.identityKey(): String {
        val date = birthday?.let {
            "${it.year}-${it.month}-${it.day}-${it.leapMonth}-${it.leapDay}"
        }
        return "${name.lowercase()}|$calendarId|$date"
    }
}
