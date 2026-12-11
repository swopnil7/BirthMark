package io.github.swopnil.birthmark.core.model

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import java.time.Instant
import java.time.LocalDate
import org.junit.Test

class PeopleViewTest {
    private val today = LocalDate.of(2026, 11, 25)

    @Test
    fun `searches names notes tags and event details`() {
        val people = listOf(
            person("Asha", tags = listOf("school")),
            person("Bikash", notes = "Loves chocolate"),
            person(
                name = "Clyde",
                events = listOf(
                    PersonEvent(
                        type = EventType.ANNIVERSARY,
                        title = "Wedding anniversary",
                        partnerName = "Bonnie",
                        date = CalendarDate(2010, 11, 20),
                        calendarId = "gregorian",
                    ),
                ),
            ),
        )

        assertThat(people.applyPeopleView(PeopleViewFilters(query = "school"), today))
            .containsExactly(people[0])
        assertThat(people.applyPeopleView(PeopleViewFilters(query = "chocolate"), today))
            .containsExactly(people[1])
        assertThat(people.applyPeopleView(PeopleViewFilters(query = "bonnie"), today))
            .containsExactly(people[2])
    }

    @Test
    fun `filters by relationship and tag`() {
        val family = person("Asha", relationship = Relationship.FAMILY, tags = listOf("school"))
        val work = person("Bikash", relationship = Relationship.WORK, tags = listOf("office"))
        val people = listOf(family, work)

        assertThat(
            people.applyPeopleView(
                PeopleViewFilters(relationship = Relationship.WORK),
                today,
            ),
        ).containsExactly(work)
        assertThat(
            people.applyPeopleView(PeopleViewFilters(tag = "SCHOOL"), today),
        ).containsExactly(family)
    }

    @Test
    fun `filters by event type`() {
        val birthday = person("Asha", birthday = CalendarDate(1990, 11, 26))
        val anniversary = person(
            name = "Bikash",
            events = listOf(
                PersonEvent(
                    type = EventType.ANNIVERSARY,
                    date = CalendarDate(2010, 11, 20),
                    calendarId = "gregorian",
                ),
            ),
        )
        val people = listOf(birthday, anniversary)

        assertThat(
            people.applyPeopleView(PeopleViewFilters(event = PeopleEventFilter.BIRTHDAY), today),
        ).containsExactly(birthday)
        assertThat(
            people.applyPeopleView(PeopleViewFilters(event = PeopleEventFilter.ANNIVERSARY), today),
        ).containsExactly(anniversary)
        assertThat(
            people.applyPeopleView(PeopleViewFilters(event = PeopleEventFilter.MEMORIAL), today),
        ).isEmpty()
    }

    @Test
    fun `birthdays only hides people without birthdays and their events`() {
        val birthday = person("Asha", birthday = CalendarDate(1990, 11, 26))
        val anniversary = person(
            name = "Bikash",
            events = listOf(
                PersonEvent(
                    type = EventType.ANNIVERSARY,
                    date = CalendarDate(2010, 11, 20),
                    calendarId = "gregorian",
                ),
            ),
        )
        val people = listOf(birthday, anniversary)

        assertThat(
            people.applyPeopleView(
                PeopleViewFilters(),
                today,
                EventScope.BIRTHDAYS_ONLY,
            ),
        ).containsExactly(birthday)
        assertThat(
            people.applyPeopleView(
                PeopleViewFilters(),
                today,
                EventScope.ALL_EVENTS,
            ),
        ).containsExactly(birthday, anniversary)
    }

    @Test
    fun `sorts by upcoming name and recently added`() {
        val later = person(
            name = "Zara",
            birthday = CalendarDate(1990, 12, 1),
            createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        )
        val sooner = person(
            name = "Asha",
            birthday = CalendarDate(1990, 11, 26),
            createdAt = Instant.parse("2026-03-01T00:00:00Z"),
        )
        val noDates = person(
            name = "Maya",
            createdAt = Instant.parse("2026-02-01T00:00:00Z"),
        )
        val people = listOf(later, sooner, noDates)

        assertThat(
            people.applyPeopleView(PeopleViewFilters(sort = PeopleSort.UPCOMING), today),
        ).containsExactly(sooner, later, noDates).inOrder()
        assertThat(
            people.applyPeopleView(PeopleViewFilters(sort = PeopleSort.NAME), today),
        ).containsExactly(sooner, noDates, later).inOrder()
        assertThat(
            people.applyPeopleView(PeopleViewFilters(sort = PeopleSort.RECENT), today),
        ).containsExactly(sooner, noDates, later).inOrder()
    }

    @Test
    fun `two stage filtering matches the single pass pipeline`() {
        val people = listOf(
            person("Asha", birthday = CalendarDate(1990, 11, 26), tags = listOf("school")),
            person("Bikash", tags = listOf("office")),
            person(
                name = "Clyde",
                events = listOf(
                    PersonEvent(
                        type = EventType.ANNIVERSARY,
                        title = "Wedding anniversary",
                        date = CalendarDate(2010, 11, 20),
                        calendarId = "gregorian",
                    ),
                ),
            ),
        )
        val filters = PeopleViewFilters(
            query = "a",
            tag = "school",
            sort = PeopleSort.NAME,
        )
        val scope = EventScope.ALL_EVENTS

        val expected = people.applyPeopleViewItems(filters, today, scope)
        val staged = people
            .map { PersonWithNext(it, it.nextOccurrence(today, scope)) }
            .applyPeopleViewItems(filters)

        assertThat(staged).isEqualTo(expected)
    }

    @Test
    fun `two stage filtering keeps the precomputed occurrences`() {
        val asha = person("Asha", birthday = CalendarDate(1990, 11, 26))
        val items = listOf(PersonWithNext(asha, asha.nextOccurrence(today)))

        val filtered = items.applyPeopleViewItems(PeopleViewFilters(query = "asha"))

        assertThat(filtered).containsExactly(items.single())
    }

    private fun person(
        name: String,
        birthday: CalendarDate? = null,
        relationship: Relationship = Relationship.OTHER,
        tags: List<String> = emptyList(),
        notes: String = "",
        events: List<PersonEvent> = emptyList(),
        createdAt: Instant = Instant.parse("2026-01-01T00:00:00Z"),
    ) = Person(
        name = name,
        birthday = birthday,
        calendarId = "gregorian",
        relationship = relationship,
        tags = tags,
        notes = notes,
        events = events,
        createdAt = createdAt,
    )
}
