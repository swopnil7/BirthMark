package io.github.swopnil.birthmark.core.reminder

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEvent
import io.github.swopnil.birthmark.core.model.PersonReminder
import java.time.Duration
import java.time.LocalDateTime
import org.junit.Test

class ReminderScheduleTest {
    @Test
    fun `uses the custom lead time and time of day`() {
        val person = Person(
            id = 1L,
            name = "Asha",
            birthday = CalendarDate(1990, 11, 24),
            calendarId = "gregorian",
            reminders = listOf(PersonReminder(daysBefore = 7, hour = 8, minute = 30)),
        )

        val due = dueReminders(
            people = listOf(person),
            now = LocalDateTime.of(2026, 11, 17, 8, 30),
        )

        assertThat(due).hasSize(1)
        assertThat(due.single().trigger)
            .isEqualTo(LocalDateTime.of(2026, 11, 17, 8, 30))
        assertThat(due.single().reminder.daysBefore).isEqualTo(7)
    }

    @Test
    fun `returns each reminder independently`() {
        val person = Person(
            id = 1L,
            name = "Asha",
            birthday = CalendarDate(1990, 11, 24),
            calendarId = "gregorian",
            reminders = listOf(
                PersonReminder(daysBefore = 1, hour = 18, minute = 0),
                PersonReminder(daysBefore = 0, hour = 9, minute = 0),
            ),
        )

        val due = dueReminders(
            people = listOf(person),
            now = LocalDateTime.of(2026, 11, 24, 18, 0),
            lookback = Duration.ofHours(36),
        )

        assertThat(due).hasSize(2)
        assertThat(due.map { it.reminder.daysBefore }).containsExactly(1, 0)
    }

    @Test
    fun `event reminders keep the default event-day time`() {
        val person = Person(
            id = 1L,
            name = "Asha",
            birthday = null,
            calendarId = "gregorian",
            events = listOf(
                PersonEvent(
                    id = "anniversary",
                    type = EventType.ANNIVERSARY,
                    title = "Wedding anniversary",
                    date = CalendarDate(2010, 11, 20),
                    calendarId = "gregorian",
                ),
            ),
        )

        val due = dueReminders(
            people = listOf(person),
            now = LocalDateTime.of(2026, 11, 20, 9, 0),
        )

        assertThat(due).hasSize(1)
        assertThat(due.single().reminder).isEqualTo(PersonReminder())
    }

    @Test
    fun `birthdays only ignores event reminders`() {
        val person = Person(
            id = 1L,
            name = "Asha",
            birthday = null,
            calendarId = "gregorian",
            events = listOf(
                PersonEvent(
                    id = "anniversary",
                    type = EventType.ANNIVERSARY,
                    title = "Wedding anniversary",
                    date = CalendarDate(2010, 11, 20),
                    calendarId = "gregorian",
                ),
            ),
        )

        assertThat(
            dueReminders(
                people = listOf(person),
                now = LocalDateTime.of(2026, 11, 20, 9, 0),
                scope = EventScope.BIRTHDAYS_ONLY,
            ),
        ).isEmpty()
        assertThat(
            dueReminders(
                people = listOf(person),
                now = LocalDateTime.of(2026, 11, 20, 9, 0),
                scope = EventScope.ALL_EVENTS,
            ),
        ).hasSize(1)
    }

    @Test
    fun `ignores people and events with reminders disabled`() {
        val person = Person(
            id = 1L,
            name = "Asha",
            birthday = CalendarDate(1990, 11, 24),
            calendarId = "gregorian",
            remindMe = false,
            events = listOf(
                PersonEvent(
                    id = "anniversary",
                    type = EventType.ANNIVERSARY,
                    date = CalendarDate(2010, 11, 24),
                    calendarId = "gregorian",
                    remindMe = false,
                ),
            ),
        )

        val due = dueReminders(
            people = listOf(person),
            now = LocalDateTime.of(2026, 11, 24, 9, 0),
        )

        assertThat(due).isEmpty()
    }

    @Test
    fun `ignores reminders older than the lookback window`() {
        val person = Person(
            id = 1L,
            name = "Asha",
            birthday = CalendarDate(1990, 11, 24),
            calendarId = "gregorian",
            reminders = listOf(PersonReminder(daysBefore = 0, hour = 8, minute = 30)),
        )

        val due = dueReminders(
            people = listOf(person),
            now = LocalDateTime.of(2026, 11, 24, 12, 0),
        )

        assertThat(due).isEmpty()
    }

    @Test
    fun `skips invalid reminder times`() {
        val person = Person(
            id = 1L,
            name = "Asha",
            birthday = CalendarDate(1990, 11, 24),
            calendarId = "gregorian",
            reminders = listOf(PersonReminder(daysBefore = 0, hour = 24, minute = 0)),
        )

        val due = dueReminders(
            people = listOf(person),
            now = LocalDateTime.of(2026, 11, 24, 9, 0),
        )

        assertThat(due).isEmpty()
    }

    @Test
    fun `occurrence key stays stable across reminder lead times`() {
        val person = Person(
            id = 1L,
            name = "Asha",
            birthday = CalendarDate(1990, 11, 24),
            calendarId = "gregorian",
            reminders = listOf(
                PersonReminder(daysBefore = 1, hour = 18, minute = 0),
                PersonReminder(daysBefore = 0, hour = 9, minute = 0),
            ),
        )

        val due = dueReminders(
            people = listOf(person),
            now = LocalDateTime.of(2026, 11, 24, 18, 0),
            lookback = Duration.ofHours(36),
        )

        assertThat(due.map { it.occurrenceKey }.distinct()).hasSize(1)
        assertThat(due.map { it.deliveryKey }.distinct()).hasSize(2)
    }
}
