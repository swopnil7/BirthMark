package io.github.swopnil.birthmark.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.model.AppearanceMode
import io.github.swopnil.birthmark.core.model.DateFormatStyle
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.reminder.ReminderScheduler
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StartupViewModel(
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {
    val settings = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            reminderScheduler.schedule()
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun setColorScheme(id: String) {
        viewModelScope.launch { settingsRepository.setColorScheme(id) }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch { settingsRepository.setAppearanceMode(mode) }
    }

    fun setHighRefreshRate(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHighRefreshRate(enabled) }
    }

    fun setUseSystemFont(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setUseSystemFont(enabled) }
    }

    fun setDefaultCalendar(calendarId: String) {
        viewModelScope.launch { settingsRepository.setDefaultCalendar(calendarId) }
    }

    fun setActiveCalendars(calendarIds: Set<String>) {
        viewModelScope.launch { settingsRepository.setActiveCalendars(calendarIds) }
    }

    fun setDateFormatStyle(style: DateFormatStyle) {
        viewModelScope.launch { settingsRepository.setDateFormatStyle(style) }
    }

    fun setEventScope(scope: EventScope) {
        viewModelScope.launch { settingsRepository.setEventScope(scope) }
    }

    fun setDefaultReminderTime(time: LocalTime) {
        viewModelScope.launch { settingsRepository.setDefaultReminderTime(time) }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setQuietHoursEnabled(enabled) }
    }
}
