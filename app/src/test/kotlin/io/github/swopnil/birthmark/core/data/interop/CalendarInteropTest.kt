package io.github.swopnil.birthmark.core.data.interop

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEvent
import io.github.swopnil.birthmark.core.model.PeopleViewFilters
import io.github.swopnil.birthmark.core.model.PersonWithNext
import io.github.swopnil.birthmark.core.model.applyPeopleViewItems
import java.time.Instant
import java.time.LocalDate
import org.junit.Test

class CalendarInteropTest {

    private val today = LocalDate.of(2026, 12, 12)

    private fun person(
        id: Long = 1L,
        name: String = "Asha Sharma",
        birthday: CalendarDate? = CalendarDate(1995, 12, 26),
        events: List<PersonEvent> = emptyList(),
    ) = Person(
        id = id,
        name = name,
        birthday = birthday,
        calendarId = "gregorian",
        events = events,
    )

    private fun anniversary() = PersonEvent(
        type = EventType.ANNIVERSARY,
        title = "Wedding anniversary",
        partnerName = "Ram",
        date = CalendarDate(2015, 1, 5),
        calendarId = "gregorian",
    )

    @Test
    fun `ics export contains yearly birthday and anniversary events`() {
        val ics = buildIcs(
            people = listOf(person(events = listOf(anniversary()))),
            today = today,
            now = Instant.parse("2026-12-12T00:00:00Z"),
        )

        assertThat(ics).contains("BEGIN:VCALENDAR")
        assertThat(ics).contains("RRULE:FREQ=YEARLY")
        assertThat(ics).contains("DTSTART;VALUE=DATE:20261226")
        assertThat(ics).contains("DTSTART;VALUE=DATE:20270105")
        assertThat(ics).contains("SUMMARY:Asha Sharma's birthday")
        assertThat(ics).contains("Wedding anniversary")
        assertThat(ics).contains("END:VCALENDAR")
    }

    @Test
    fun `ics export escapes text and folds long lines`() {
        val longName = "Doe, Jane; " + "x".repeat(90)
        val ics = buildIcs(
            people = listOf(person(name = longName)),
            today = today,
            now = Instant.parse("2026-12-12T00:00:00Z"),
        )

        assertThat(ics).contains("Doe\\, Jane\\;")
        assertThat(ics.split("\r\n").all { it.length <= 76 }).isTrue()
        assertThat(ics).contains("\r\n ")
    }

    @Test
    fun `ics import parses birthday with apostrophe summary`() {
        val entries = parseIcs(
            """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            UID:1@example.com
            DTSTART;VALUE=DATE:19951226
            SUMMARY:Asha Sharma's birthday
            END:VEVENT
            END:VCALENDAR
            """.trimIndent(),
        )

        assertThat(entries).hasSize(1)
        assertThat(entries[0].name).isEqualTo("Asha Sharma")
        assertThat(entries[0].date).isEqualTo(LocalDate.of(1995, 12, 26))
        assertThat(entries[0].yearKnown).isTrue()
        assertThat(entries[0].isBirthday).isTrue()
    }

    @Test
    fun `ics import treats year 1900 as unknown year`() {
        val entries = parseIcs(
            """
            BEGIN:VEVENT
            DTSTART;VALUE=DATE:19000105
            SUMMARY:Bikash Karki — Birthday
            END:VEVENT
            """.trimIndent(),
        )

        assertThat(entries).hasSize(1)
        assertThat(entries[0].name).isEqualTo("Bikash Karki")
        assertThat(entries[0].date).isEqualTo(LocalDate.of(2000, 1, 5))
        assertThat(entries[0].yearKnown).isFalse()
        assertThat(entries[0].isBirthday).isTrue()
    }

    @Test
    fun `ics import parses anniversary with partner in name`() {
        val entries = parseIcs(
            """
            BEGIN:VEVENT
            DTSTART:20150105T090000
            SUMMARY:Ram & Asha — Wedding anniversary
            END:VEVENT
            """.trimIndent(),
        )

        assertThat(entries).hasSize(1)
        assertThat(entries[0].name).isEqualTo("Ram & Asha")
        assertThat(entries[0].eventType).isEqualTo(EventType.ANNIVERSARY)
        assertThat(entries[0].isBirthday).isFalse()
    }

    @Test
    fun `ics import unfolds continuation lines`() {
        val entries = parseIcs(
            "BEGIN:VEVENT\r\nDTSTART:19951226\r\nSUMMARY:Asha Sharma's birt\r\n hday\r\nEND:VEVENT\r\n",
        )

        assertThat(entries).hasSize(1)
        assertThat(entries[0].name).isEqualTo("Asha Sharma")
        assertThat(entries[0].isBirthday).isTrue()
    }

    @Test
    fun `csv import parses header quoted fields and day-first dates`() {
        val entries = parseCsv(
            """
            name,date,event
            "Doe, Jane",26/12/1995,Birthday
            Bikash Karki,1990-01-05,Anniversary
            """.trimIndent(),
        )

        assertThat(entries).hasSize(2)
        assertThat(entries[0].name).isEqualTo("Doe, Jane")
        assertThat(entries[0].date).isEqualTo(LocalDate.of(1995, 12, 26))
        assertThat(entries[0].isBirthday).isTrue()
        assertThat(entries[1].eventType).isEqualTo(EventType.ANNIVERSARY)
    }

    @Test
    fun `csv import without header defaults to birthday`() {
        val entries = parseCsv("Chandra Thapa,1992-03-04")

        assertThat(entries).hasSize(1)
        assertThat(entries[0].isBirthday).isTrue()
        assertThat(entries[0].date).isEqualTo(LocalDate.of(1992, 3, 4))
    }

    @Test
    fun `csv import disambiguates month-first when day overflows`() {
        val entries = parseCsv("Asha,12/26/1995")

        assertThat(entries).hasSize(1)
        assertThat(entries[0].date).isEqualTo(LocalDate.of(1995, 12, 26))
    }

    @Test
    fun `favorites only filter keeps starred people`() {
        val items = listOf(
            PersonWithNext(person(id = 1L, name = "Asha"), null),
            PersonWithNext(person(id = 2L, name = "Bikash"), null),
        )

        val filtered = items.applyPeopleViewItems(
            PeopleViewFilters(favoritesOnly = true, favoritePersonIds = setOf(2L)),
        )

        assertThat(filtered.map { it.person.id }).containsExactly(2L)
    }

    @Test
    fun `exports round-trip through the ics parser`() {
        val exported = buildIcs(
            people = listOf(person(events = listOf(anniversary()))),
            today = today,
            now = Instant.parse("2026-12-12T00:00:00Z"),
        )
        val entries = parseIcs(exported)

        assertThat(entries.map { it.name }).contains("Asha Sharma")
        assertThat(entries.any { it.isBirthday && it.date == LocalDate.of(2026, 12, 26) }).isTrue()
        assertThat(
            entries.any { it.eventType == EventType.ANNIVERSARY && it.date == LocalDate.of(2027, 1, 5) },
        ).isTrue()
    }
}
