package io.github.swopnil.birthmark.feature.today

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.core.model.eventOccurrences
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@Immutable
data class TodayUiState(
    val today: LocalDate = LocalDate.now(),
    val todayPeople: List<PersonEventOccurrence> = emptyList(),
    val favorites: List<PersonEventOccurrence> = emptyList(),
    val upcoming: List<PersonEventOccurrence> = emptyList(),
    val totalPeople: Int = 0,
    val thisMonth: Int = 0,
    val eventScope: EventScope = EventScope.BIRTHDAYS_ONLY,
)

class TodayViewModel(
    repository: PersonRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {
    val uiState = combine(
        repository.observePeople(),
        settingsRepository.settings
            .map { it.eventScope to it.favoritePersonIds }
            .distinctUntilChanged(),
    ) { people, settingsPair ->
        val (scope, favoriteIds) = settingsPair
        val today = LocalDate.now()
        val visiblePeople = people.filter {
            scope.includesOtherEvents || it.birthday != null
        }
        val occurrences = visiblePeople
            .flatMap { person -> person.eventOccurrences(today, scope) }
            .sortedBy { it.next.date }

        TodayUiState(
            today = today,
            todayPeople = occurrences.filter { it.next.daysUntil == 0L },
            favorites = occurrences.filter { it.person.id in favoriteIds }.take(3),
            upcoming = occurrences.filter { it.next.daysUntil > 0L }.take(3),
            totalPeople = visiblePeople.size,
            thisMonth = occurrences.count {
                it.next.date.year == today.year && it.next.date.month == today.month
            },
            eventScope = scope,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TodayUiState(),
        )
}
