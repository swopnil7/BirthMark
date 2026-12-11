package io.github.swopnil.birthmark.core.data

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.data.local.PersonEntity
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEvent
import io.github.swopnil.birthmark.core.model.PersonReminder
import org.junit.Test

class PersonMapperTest {
    @Test
    fun `birthday round trips as a date`() {
        val person = Person(
            name = "Asha",
            birthday = CalendarDate(1990, 5, 12),
            calendarId = "gregorian",
        )

        assertThat(person.toEntity().toDomain().birthday)
            .isEqualTo(CalendarDate(1990, 5, 12))
    }

    @Test
    fun `a person without a birthday keeps their events`() {
        val person = Person(
            name = "Asha",
            calendarId = "gregorian",
            events = listOf(
                PersonEvent(
                    type = EventType.ANNIVERSARY,
                    title = "Wedding anniversary",
                    partnerName = "Ravi",
                    date = CalendarDate(2010, 11, 20),
                    calendarId = "gregorian",
                ),
            ),
        )

        val restored = person.toEntity().toDomain()

        assertThat(restored.birthday).isNull()
        assertThat(restored.events.single().partnerName).isEqualTo("Ravi")
    }

    @Test
    fun `reminder schedules round trip`() {
        val person = Person(
            name = "Asha",
            birthday = CalendarDate(1990, 5, 12),
            calendarId = "gregorian",
            reminders = listOf(
                PersonReminder(daysBefore = 1, hour = 18, minute = 30),
                PersonReminder(daysBefore = 0, hour = 9, minute = 0),
            ),
        )

        val restored = person.toEntity().toDomain()

        assertThat(restored.reminders).containsExactly(
            PersonReminder(daysBefore = 0, hour = 9, minute = 0),
            PersonReminder(daysBefore = 1, hour = 18, minute = 30),
        ).inOrder()
    }

    @Test
    fun `an empty reminder schedule stays empty`() {
        val person = Person(
            name = "Asha",
            calendarId = "gregorian",
            reminders = emptyList(),
        )

        assertThat(person.toEntity().toDomain().reminders).isEmpty()
    }

    @Test
    fun `invalid reminder json falls back to the default schedule`() {
        val person = Person(
            name = "Asha",
            calendarId = "gregorian",
        )

        val restored = person.toEntity().copy(remindersJson = "not json").toDomain()

        assertThat(restored.reminders).containsExactly(PersonReminder())
    }

    @Test
    fun `tags round trip and are normalized`() {
        val person = Person(
            name = "Asha",
            calendarId = "gregorian",
            tags = listOf(" Work ", "#work", "School"),
        )

        val restored = person.toEntity().toDomain()

        assertThat(restored.tags).containsExactly("School", "Work").inOrder()
    }

    @Test
    fun `a linked contact round trips`() {
        val person = Person(
            name = "Asha",
            birthday = CalendarDate(1990, 5, 12),
            calendarId = "gregorian",
            contactId = 42L,
            contactLookupKey = "lookup-42",
        )

        val restored = person.toEntity().toDomain()

        assertThat(restored.contactId).isEqualTo(42L)
        assertThat(restored.contactLookupKey).isEqualTo("lookup-42")
    }

    @Test
    fun `empty and blank json columns map to empty lists`() {
        val entity = PersonEntity(
            name = "Asha",
            birthdayYear = null,
            birthdayMonth = null,
            birthdayDay = null,
            calendarId = "gregorian",
            relationship = "FAMILY",
            tagsJson = "",
            notes = "",
            remindMe = true,
            additionalEventsJson = "[]",
            remindersJson = "   ",
            createdAtEpochMillis = 0L,
        )

        val person = entity.toDomain()

        assertThat(person.tags).isEmpty()
        assertThat(person.events).isEmpty()
        assertThat(person.reminders).isEmpty()
    }
}
