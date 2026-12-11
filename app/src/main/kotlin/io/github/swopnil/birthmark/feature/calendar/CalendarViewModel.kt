package io.github.swopnil.birthmark.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.Person
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class CalendarViewModel(
    repository: PersonRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {
    val people = combine(
        repository.observePeople(),
        settingsRepository.settings.map { it.eventScope }.distinctUntilChanged(),
    ) { people, scope ->
        people.filter {
            scope.includesOtherEvents || it.birthday != null
        }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList<Person>(),
        )

    val eventScope = settingsRepository.settings
        .map { it.eventScope }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EventScope.BIRTHDAYS_ONLY,
        )

    val activeCalendarIds = settingsRepository.settings
        .map { it.activeCalendarIds }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarSystems.allIds,
        )
}
