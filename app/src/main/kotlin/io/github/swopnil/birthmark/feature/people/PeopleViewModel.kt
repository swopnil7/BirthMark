package io.github.swopnil.birthmark.feature.people

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.PeopleEventFilter
import io.github.swopnil.birthmark.core.model.PeopleSort
import io.github.swopnil.birthmark.core.model.PeopleViewFilters
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.core.model.PersonWithNext
import io.github.swopnil.birthmark.core.model.Relationship
import io.github.swopnil.birthmark.core.model.applyPeopleViewItems
import io.github.swopnil.birthmark.core.model.nextOccurrence
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class PersonListItem(
    val person: Person,
    val next: PersonEventOccurrence?,
    val isFavorite: Boolean = false,
)

@Immutable
data class PeopleUiState(
    val query: String = "",
    val relationshipFilter: Relationship? = null,
    val eventFilter: PeopleEventFilter? = null,
    val tagFilter: String? = null,
    val favoritesOnly: Boolean = false,
    val sort: PeopleSort = PeopleSort.UPCOMING,
    val people: List<PersonListItem> = emptyList(),
    val allTags: List<String> = emptyList(),
    val totalPeople: Int = 0,
    val eventFilterAvailable: Boolean = true,
) {
    val hasActiveFilters: Boolean
        get() = query.isNotBlank() ||
            relationshipFilter != null ||
            eventFilter != null ||
            tagFilter != null ||
            favoritesOnly ||
            sort != PeopleSort.UPCOMING
}

private data class PeopleFilters(
    val query: String,
    val relationship: Relationship?,
    val event: PeopleEventFilter?,
    val tag: String?,
    val sort: PeopleSort,
    val favoritesOnly: Boolean,
)

private data class ScopedPeople(
    val people: List<PersonWithNext>,
    val allTags: List<String>,
    val scope: EventScope,
    val favoritePersonIds: Set<Long>,
)

class PeopleViewModel(
    private val repository: PersonRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val relationshipFilter = MutableStateFlow<Relationship?>(null)
    private val eventFilter = MutableStateFlow<PeopleEventFilter?>(null)
    private val tagFilter = MutableStateFlow<String?>(null)
    private val favoritesOnly = MutableStateFlow(false)
    private val sort = MutableStateFlow(PeopleSort.UPCOMING)

    init {
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.eventScope }
                .distinctUntilChanged()
                .collect { scope ->
                    if (!scope.includesOtherEvents) {
                        eventFilter.value = null
                    }
                }
        }
    }

    private val baseFilters = combine(
        query,
        relationshipFilter,
        eventFilter,
        tagFilter,
        sort,
    ) { currentQuery, relationship, event, tag, currentSort ->
        PeopleFilters(
            query = currentQuery,
            relationship = relationship,
            event = event,
            tag = tag,
            sort = currentSort,
            favoritesOnly = false,
        )
    }

    private val filters = combine(baseFilters, favoritesOnly) { base, favorites ->
        base.copy(favoritesOnly = favorites)
    }

    private val scopedPeople = combine(
        repository.observePeople(),
        settingsRepository.settings.map { it.eventScope to it.favoritePersonIds }
            .distinctUntilChanged(),
    ) { people, settingsPair ->
        val (scope, favoriteIds) = settingsPair
        val today = LocalDate.now()
        val visiblePeople = people.filter {
            scope.includesOtherEvents || it.birthday != null
        }
        ScopedPeople(
            people = visiblePeople.map { person ->
                PersonWithNext(person, person.nextOccurrence(today, scope))
            },
            allTags = visiblePeople
                .flatMap { it.tags }
                .distinctBy { it.lowercase() }
                .sortedBy { it.lowercase() },
            scope = scope,
            favoritePersonIds = favoriteIds,
        )
    }.flowOn(Dispatchers.Default)

    val uiState = combine(
        scopedPeople,
        filters,
    ) { scoped, currentFilters ->
        val eventFilter = currentFilters.event.takeIf { scoped.scope.includesOtherEvents }
        val filtered = scoped.people.applyPeopleViewItems(
            PeopleViewFilters(
                query = currentFilters.query,
                relationship = currentFilters.relationship,
                event = eventFilter,
                tag = currentFilters.tag,
                sort = currentFilters.sort,
                favoritesOnly = currentFilters.favoritesOnly,
                favoritePersonIds = scoped.favoritePersonIds,
            ),
        ).map { item ->
            PersonListItem(
                person = item.person,
                next = item.next,
                isFavorite = item.person.id in scoped.favoritePersonIds,
            )
        }

        PeopleUiState(
            query = currentFilters.query,
            relationshipFilter = currentFilters.relationship,
            eventFilter = eventFilter,
            tagFilter = currentFilters.tag,
            favoritesOnly = currentFilters.favoritesOnly,
            sort = currentFilters.sort,
            people = filtered,
            allTags = scoped.allTags,
            totalPeople = scoped.people.size,
            eventFilterAvailable = scoped.scope.includesOtherEvents,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeopleUiState(),
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onRelationshipFilterChange(value: Relationship?) {
        relationshipFilter.value = value
    }

    fun onEventFilterChange(value: PeopleEventFilter?) {
        eventFilter.value = value
    }

    fun onTagFilterChange(value: String?) {
        tagFilter.value = value
    }

    fun onFavoritesOnlyChange(value: Boolean) {
        favoritesOnly.value = value
    }

    fun onSortChange(value: PeopleSort) {
        sort.value = value
    }

    fun clearFilters() {
        query.value = ""
        relationshipFilter.value = null
        eventFilter.value = null
        tagFilter.value = null
        favoritesOnly.value = false
        sort.value = PeopleSort.UPCOMING
    }
}
