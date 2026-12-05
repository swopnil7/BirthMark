package io.github.swopnil.birthmark.core.model

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import java.time.LocalDate
import org.junit.Test

class BirthdayRecurrenceTest {
    private fun gregorianPerson(
        name: String = "Aarav",
        birthday: CalendarDate,
    ) = Person(
        name = name,
        birthday = birthday,
        calendarId = "gregorian",
    )

    private fun next(person: Person, today: LocalDate): NextBirthday =
        requireNotNull(BirthdayRecurrence.next(person, today))

    @Test
    fun `a person without a birthday has no next birthday`() {
        val person = Person(name = "Asha", calendarId = "gregorian")

        assertThat(BirthdayRecurrence.next(person, LocalDate.of(2026, 11, 14))).isNull()
    }

    @Test
    fun `finds an upcoming birthday later this year`() {
        val person = gregorianPerson(birthday = CalendarDate(1999, 11, 20))
        val next = next(person, LocalDate.of(2026, 11, 14))

        assertThat(next.date).isEqualTo(LocalDate.of(2026, 11, 20))
        assertThat(next.daysUntil).isEqualTo(6)
        assertThat(next.age).isEqualTo(27)
    }

    @Test
    fun `rolls over to next year once the birthday has passed`() {
        val person = gregorianPerson(birthday = CalendarDate(1999, 11, 10))
        val next = next(person, LocalDate.of(2026, 11, 14))

        assertThat(next.date).isEqualTo(LocalDate.of(2027, 11, 10))
        assertThat(next.daysUntil).isEqualTo(361)
        assertThat(next.age).isEqualTo(28)
    }

    @Test
    fun `recognises a birthday today`() {
        val person = gregorianPerson(birthday = CalendarDate(1999, 11, 14))
        val next = next(person, LocalDate.of(2026, 11, 14))

        assertThat(next.date).isEqualTo(LocalDate.of(2026, 11, 14))
        assertThat(next.daysUntil).isEqualTo(0)
        assertThat(next.age).isEqualTo(27)
    }

    @Test
    fun `unknown birth year still recurs without an age`() {
        val person = gregorianPerson(birthday = CalendarDate(1999, 11, 20))
            .copy(yearKnown = false)
        val next = next(person, LocalDate.of(2026, 11, 14))

        assertThat(next.date).isEqualTo(LocalDate.of(2026, 11, 20))
        assertThat(next.daysUntil).isEqualTo(6)
        assertThat(next.age).isNull()
    }

    @Test
    fun `handles february 29 in a non-leap year`() {
        val person = gregorianPerson(birthday = CalendarDate(2000, 2, 29))
        val next = next(person, LocalDate.of(2027, 1, 1))

        assertThat(next.date).isEqualTo(LocalDate.of(2027, 2, 28))
        assertThat(next.age).isEqualTo(27)
    }

    @Test
    fun `keeps a bikram sambat birthday on the same bs month and day`() {
        val person = Person(
            name = "Sita",
            birthday = CalendarDate(2080, 1, 1),
            calendarId = "bikram_sambat",
        )
        val next = next(person, LocalDate.of(2024, 4, 14))

        assertThat(next.date).isEqualTo(LocalDate.of(2025, 4, 14))
        assertThat(next.calendarDate).isEqualTo(CalendarDate(2082, 1, 1))
        assertThat(next.age).isEqualTo(2)
    }

    @Test
    fun `matches a bikram sambat birthday on the new year day`() {
        val person = Person(
            name = "Sita",
            birthday = CalendarDate(2080, 1, 1),
            calendarId = "bikram_sambat",
        )
        val next = next(person, LocalDate.of(2024, 4, 13))

        assertThat(next.date).isEqualTo(LocalDate.of(2024, 4, 13))
        assertThat(next.calendarDate).isEqualTo(CalendarDate(2081, 1, 1))
        assertThat(next.daysUntil).isEqualTo(0)
        assertThat(next.age).isEqualTo(1)
    }
}
