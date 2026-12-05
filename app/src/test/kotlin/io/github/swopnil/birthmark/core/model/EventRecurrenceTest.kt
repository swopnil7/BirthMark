package io.github.swopnil.birthmark.core.model

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import java.time.LocalDate
import org.junit.Test

class EventRecurrenceTest {
    private fun person(
        birthday: CalendarDate = CalendarDate(1990, 11, 10),
        events: List<PersonEvent> = emptyList(),
    ) = Person(
        name = "Asha",
        birthday = birthday,
        calendarId = "gregorian",
        events = events,
    )

    private fun anniversary(
        date: CalendarDate = CalendarDate(2010, 11, 20),
        yearKnown: Boolean = true,
    ) = PersonEvent(
        type = EventType.ANNIVERSARY,
        title = "Wedding anniversary",
        date = date,
        calendarId = "gregorian",
        yearKnown = yearKnown,
    )

    @Test
    fun `finds the next anniversary and its year count`() {
        val occurrence = EventRecurrence.next(
            person = person(),
            event = anniversary(),
            today = LocalDate.of(2026, 11, 14),
        )

        assertThat(occurrence.date).isEqualTo(LocalDate.of(2026, 11, 20))
        assertThat(occurrence.daysUntil).isEqualTo(6)
        assertThat(occurrence.age).isEqualTo(16)
    }

    @Test
    fun `event occurrences include birthday and additional events`() {
        val occurrences = person(events = listOf(anniversary()))
            .eventOccurrences(LocalDate.of(2026, 11, 14))

        assertThat(occurrences).hasSize(2)
        assertThat(occurrences.map { it.title })
            .containsExactly("Birthday", "Wedding anniversary")
    }

    @Test
    fun `next occurrence picks the nearest date across event types`() {
        val next = person(events = listOf(anniversary()))
            .nextOccurrence(LocalDate.of(2026, 11, 14))

        assertThat(next?.event?.type).isEqualTo(EventType.ANNIVERSARY)
        assertThat(next?.next?.date).isEqualTo(LocalDate.of(2026, 11, 20))
    }

    @Test
    fun `a person can have events without a birthday`() {
        val person = Person(
            name = "Asha",
            calendarId = "gregorian",
            events = listOf(anniversary()),
        )

        val occurrences = person.eventOccurrences(LocalDate.of(2026, 11, 14))

        assertThat(occurrences).hasSize(1)
        assertThat(occurrences.single().isBirthday).isFalse()
        assertThat(person.nextOccurrence(LocalDate.of(2026, 11, 14))?.title)
            .isEqualTo("Wedding anniversary")
    }

    @Test
    fun `out of range calendar dates are skipped instead of crashing`() {
        val person = Person(
            name = "Asha",
            birthday = CalendarDate(2000, 1, 1),
            calendarId = "bikram_sambat",
        )

        val occurrences = person.eventOccurrences(LocalDate.of(2083, 7, 31))

        assertThat(occurrences).isEmpty()
    }

    @Test
    fun `unknown event year still recurs without a year count`() {
        val occurrence = EventRecurrence.next(
            person = person(),
            event = anniversary(yearKnown = false),
            today = LocalDate.of(2026, 11, 14),
        )

        assertThat(occurrence.date).isEqualTo(LocalDate.of(2026, 11, 20))
        assertThat(occurrence.age).isNull()
    }

    @Test
    fun `anniversary display combines names and keeps the event title separate`() {
        val person = Person(
            name = "Baba",
            calendarId = "gregorian",
            events = listOf(
                anniversary().copy(
                    title = "Marriage anniversary",
                    partnerName = "Mommy",
                ),
            ),
        )

        val occurrence = person.eventOccurrences(LocalDate.of(2026, 11, 14)).single()

        assertThat(occurrence.displayName).isEqualTo("Baba & Mommy")
        assertThat(occurrence.eventLabel).isEqualTo("Marriage anniversary")
    }
}
