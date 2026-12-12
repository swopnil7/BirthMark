package io.github.swopnil.birthmark.core.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import kotlinx.serialization.Serializable

@Serializable
enum class PeopleSort(val label: String) {
    UPCOMING("Upcoming"),
    NAME("Name"),
    RECENT("Recently added"),
}

enum class PeopleEventFilter(val label: String) {
    BIRTHDAY("Birthday"),
    ANNIVERSARY("Anniversary"),
    NAMEDAY("Name day"),
    MEMORIAL("Memorial"),
    OTHER("Other event"),
    ;

    fun matches(person: Person): Boolean = when (this) {
        BIRTHDAY -> person.birthday != null
        ANNIVERSARY -> person.events.any { it.type == EventType.ANNIVERSARY }
        NAMEDAY -> person.events.any { it.type == EventType.NAMEDAY }
        MEMORIAL -> person.events.any { it.type == EventType.MEMORIAL }
        OTHER -> person.events.any { it.type == EventType.OTHER }
    }
}

@Serializable
data class SavedPeopleView(
    val id: String,
    val name: String,
    val query: String = "",
    val relationship: Relationship? = null,
    val tag: String? = null,
    val sort: PeopleSort = PeopleSort.UPCOMING,
)

data class PeopleViewFilters(
    val query: String = "",
    val relationship: Relationship? = null,
    val event: PeopleEventFilter? = null,
    val tag: String? = null,
    val sort: PeopleSort = PeopleSort.UPCOMING,
    val favoritesOnly: Boolean = false,
    val favoritePersonIds: Set<Long> = emptySet(),
) {
    val isActive: Boolean
        get() = query.isNotBlank() ||
            relationship != null ||
            event != null ||
            tag != null ||
            favoritesOnly ||
            sort != PeopleSort.UPCOMING
}

@Immutable
data class PersonWithNext(
    val person: Person,
    val next: PersonEventOccurrence?,
)

fun List<Person>.applyPeopleView(
    filters: PeopleViewFilters,
    today: LocalDate = LocalDate.now(),
    scope: EventScope = EventScope.ALL_EVENTS,
): List<Person> = applyPeopleViewItems(filters, today, scope).map { it.person }

fun List<Person>.applyPeopleViewItems(
    filters: PeopleViewFilters,
    today: LocalDate = LocalDate.now(),
    scope: EventScope = EventScope.ALL_EVENTS,
): List<PersonWithNext> = asSequence()
    .filter { person -> scope.includesOtherEvents || person.birthday != null }
    .map { person -> PersonWithNext(person, person.nextOccurrence(today, scope)) }
    .toList()
    .applyPeopleViewItems(filters)

fun List<PersonWithNext>.applyPeopleViewItems(
    filters: PeopleViewFilters,
): List<PersonWithNext> = asSequence()
    .filter { item ->
        val person = item.person
        (filters.relationship == null || person.relationship == filters.relationship) &&
            (!filters.favoritesOnly || person.id in filters.favoritePersonIds) &&
            (filters.event == null || filters.event.matches(person)) &&
            (filters.tag == null || person.tags.any { it.equals(filters.tag, ignoreCase = true) }) &&
            person.matchesPeopleQuery(filters.query)
    }
    .sortedWith(filters.sort.comparator())
    .toList()

fun normalizeTags(tags: Iterable<String>): List<String> = tags.asSequence()
    .map { tag -> tag.trim().trimStart('#').take(24) }
    .filter { tag -> tag.isNotEmpty() }
    .distinctBy { tag -> tag.lowercase() }
    .sortedBy { tag -> tag.lowercase() }
    .take(12)
    .toList()

fun tagsFromInput(raw: String): List<String> =
    normalizeTags(raw.split(',', ';', '\n'))

private fun Person.matchesPeopleQuery(rawQuery: String): Boolean {
    val query = rawQuery.trim()
    if (query.isEmpty()) return true
    return name.contains(query, ignoreCase = true) ||
        notes.contains(query, ignoreCase = true) ||
        relationship.label.contains(query, ignoreCase = true) ||
        tags.any { tag -> tag.contains(query, ignoreCase = true) } ||
        events.any { event ->
            event.title.contains(query, ignoreCase = true) ||
                event.partnerName.contains(query, ignoreCase = true) ||
                event.type.label.contains(query, ignoreCase = true)
        }
}

private fun PeopleSort.comparator(): Comparator<PersonWithNext> = when (this) {
    PeopleSort.UPCOMING -> compareBy<PersonWithNext> {
        it.next?.next?.date ?: LocalDate.MAX
    }.thenBy { it.person.name.lowercase() }

    PeopleSort.NAME -> compareBy { it.person.name.lowercase() }

    PeopleSort.RECENT -> compareByDescending<PersonWithNext> { it.person.createdAt }
        .thenBy { it.person.name.lowercase() }
}
