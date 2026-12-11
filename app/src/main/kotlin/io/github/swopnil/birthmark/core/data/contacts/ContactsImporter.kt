package io.github.swopnil.birthmark.core.data.contacts

import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.Relationship
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class ContactImportResult(
    val found: Int,
    val imported: Int,
    val skipped: Int,
)

class ContactsImporter(
    private val contacts: ContactRepository,
    private val people: PersonRepository,
    private val settings: SettingsRepository,
) {
    suspend fun importBirthdays(): ContactImportResult = withContext(Dispatchers.Default) {
        val entries = contacts.getBirthdayContacts()
        if (entries.isEmpty()) return@withContext ContactImportResult(0, 0, 0)

        val userSettings = settings.current()
        val existing = people.getAll()
        val existingContactIds = existing.mapNotNull { it.contactId }.toMutableSet()
        val existingDates = existing.map { "${it.name.lowercase()}|${it.birthday}" }.toMutableSet()
        val toInsert = mutableListOf<Person>()
        var skipped = 0

        entries.forEach { entry ->
            val gregorianDate = entry.birthday.toGregorianDate()
            if (gregorianDate == null) return@forEach
            val birthday = CalendarSystems.gregorian.fromGregorian(gregorianDate)
            val key = "${entry.displayName.lowercase()}|$birthday"
            if (entry.contactId in existingContactIds || key in existingDates) {
                skipped += 1
                return@forEach
            }

            toInsert += Person(
                name = entry.displayName,
                birthday = birthday,
                yearKnown = entry.birthday.yearKnown,
                calendarId = CalendarSystems.gregorian.id,
                relationship = Relationship.FAMILY,
                remindMe = true,
                reminders = listOf(
                    PersonReminder(
                        hour = userSettings.defaultReminderTime.hour,
                        minute = userSettings.defaultReminderTime.minute,
                    ),
                ),
                contactId = entry.contactId,
                contactLookupKey = entry.lookupKey,
            )
            existingContactIds += entry.contactId
            existingDates += key
        }

        people.addAll(toInsert)
        ContactImportResult(
            found = entries.size,
            imported = toInsert.size,
            skipped = skipped,
        )
    }
}
