package io.github.swopnil.birthmark.widget

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.data.UserSettings
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEvent
import java.time.LocalDate
import org.junit.Test

class WidgetDataTest {
    private val today = LocalDate.of(2026, 12, 11)

    @Test
    fun `sorts upcoming occurrences and applies the entry limit`() {
        val people = listOf(
            person(name = "Chandra", birthday = CalendarDate(1990, 12, 15)),
            person(name = "Asha", birthday = CalendarDate(1990, 12, 12)),
            person(name = "Bikash", birthday = CalendarDate(1990, 12, 11)),
        )

        val result = nextWidgetOccurrences(
            people = people,
            settings = UserSettings(eventScope = EventScope.BIRTHDAYS_ONLY),
            today = today,
            limit = 2,
        )

        assertThat(result.map { it.person.name })
            .containsExactly("Bikash", "Asha")
            .inOrder()
    }

    @Test
    fun `keeps one occurrence per person`() {
        val people = listOf(
            person(
                name = "Asha",
                birthday = CalendarDate(1990, 12, 12),
                events = listOf(
                    PersonEvent(
                        type = EventType.ANNIVERSARY,
                        title = "Wedding anniversary",
                        date = CalendarDate(2012, 12, 12),
                        calendarId = "gregorian",
                    ),
                ),
            ),
            person(name = "Bikash", birthday = CalendarDate(1990, 12, 13)),
        )

        val result = nextWidgetOccurrences(
            people = people,
            settings = UserSettings(eventScope = EventScope.ALL_EVENTS),
            today = today,
            limit = 5,
        )

        assertThat(result).hasSize(2)
        assertThat(result.map { it.person.id }).containsExactly(people[0].id, people[1].id)
    }

    private fun person(
        name: String,
        birthday: CalendarDate? = null,
        events: List<PersonEvent> = emptyList(),
    ) = Person(
        id = name.hashCode().toLong(),
        name = name,
        birthday = birthday,
        calendarId = "gregorian",
        events = events,
    )
}
