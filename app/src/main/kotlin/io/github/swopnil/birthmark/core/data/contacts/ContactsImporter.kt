package io.github.swopnil.birthmark.core.data.contacts

import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.Relationship
import kotlinx.coroutines.flow.first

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
    suspend fun importBirthdays(): ContactImportResult {
        val entries = contacts.getBirthdayContacts()
        if (entries.isEmpty()) return ContactImportResult(0, 0, 0)

        val userSettings = settings.settings.first()
        val existing = people.observePeople().first()
        val existingContactIds = existing.mapNotNull { it.contactId }.toMutableSet()
        val existingDates = existing.map { "${it.name.lowercase()}|${it.birthday}" }.toMutableSet()
        var imported = 0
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

            people.add(
                Person(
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
                ),
            )
            existingContactIds += entry.contactId
            existingDates += key
            imported += 1
        }

        return ContactImportResult(found = entries.size, imported = imported, skipped = skipped)
    }
}
