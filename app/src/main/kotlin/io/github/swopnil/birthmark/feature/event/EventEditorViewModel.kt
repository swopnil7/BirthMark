package io.github.swopnil.birthmark.feature.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.calendar.CalendarSystem
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.data.UndoDeleteItem
import io.github.swopnil.birthmark.core.data.UndoDeleteStore
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.feature.editor.EDITOR_DATE_ERROR
import io.github.swopnil.birthmark.feature.editor.EDITOR_SAVE_ERROR
import io.github.swopnil.birthmark.feature.editor.EDITOR_TITLE_ERROR
import io.github.swopnil.birthmark.feature.editor.EditorDate
import io.github.swopnil.birthmark.feature.editor.EditorEventDraft
import io.github.swopnil.birthmark.feature.editor.EditorFormState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EventEditorUiState(
    val loading: Boolean = true,
    val personId: Long = 0L,
    val personName: String = "",
    val eventId: String? = null,
    val eventScope: EventScope = EventScope.BIRTHDAYS_ONLY,
    val type: EventType = EventType.ANNIVERSARY,
    val title: String = "",
    val partnerName: String = "",
    override val date: CalendarDate = CalendarSystems.gregorian.today(),
    override val calendarId: String = CalendarSystems.gregorian.id,
    override val activeCalendarIds: Set<String> = CalendarSystems.all.map { it.id }.toSet(),
    override val yearKnown: Boolean = true,
    override val remindMe: Boolean = true,
    override val isSaving: Boolean = false,
    override val error: String? = null,
) : EditorFormState {
    override val selectedCalendar: CalendarSystem
        get() = CalendarSystems.byId(calendarId) ?: CalendarSystems.default
    val isEditing: Boolean get() = eventId != null
}

class EventEditorViewModel(
    private val repository: PersonRepository,
    private val settingsRepository: SettingsRepository,
    private val undoDeleteStore: UndoDeleteStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EventEditorUiState())
    val uiState = _uiState.asStateFlow()

    private var loaded = false

    fun load(personId: Long, eventId: String?) {
        if (loaded) return
        loaded = true
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val person = repository.getPerson(personId)
            if (person == null) {
                _uiState.update {
                    it.copy(loading = false, error = "Person not found")
                }
                return@launch
            }
            val event = eventId?.let { id -> person.events.firstOrNull { it.id == id } }
            val calendar = CalendarSystems.byId(event?.calendarId ?: person.calendarId)
                ?: CalendarSystems.default
            val date = event?.date
                ?: runCatching { calendar.today() }.getOrDefault(CalendarSystems.gregorian.today())
            _uiState.value = EventEditorUiState(
                loading = false,
                personId = person.id,
                personName = person.name,
                eventId = event?.id,
                eventScope = settings.eventScope,
                type = event?.type ?: EventType.ANNIVERSARY,
                title = event?.title.orEmpty(),
                partnerName = event?.partnerName.orEmpty(),
                date = date,
                calendarId = calendar.id,
                activeCalendarIds = settings.activeCalendarIds,
                yearKnown = event?.yearKnown ?: true,
                remindMe = event?.remindMe ?: true,
            )
        }
    }

    fun onTypeChange(value: EventType) {
        _uiState.update { it.copy(type = value, error = null) }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, error = null) }
    }

    fun onPartnerNameChange(value: String) {
        _uiState.update { it.copy(partnerName = value, error = null) }
    }

    fun onCalendarChange(calendarId: String) {
        val current = _uiState.value
        if (current.calendarId == calendarId) return
        _uiState.update {
            it.copy(
                calendarId = calendarId,
                date = EditorDate.convert(current.date, current.calendarId, calendarId),
                error = null,
            )
        }
    }

    fun onDateChange(date: CalendarDate) {
        _uiState.update { it.copy(date = date, error = null) }
    }

    fun onYearKnownChange(value: Boolean) {
        _uiState.update { it.copy(yearKnown = value, error = null) }
    }

    fun onRemindMeChange(value: Boolean) {
        _uiState.update { it.copy(remindMe = value) }
    }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.personId == 0L) return
        if (!state.selectedCalendar.isValid(state.date)) {
            _uiState.update { it.copy(error = EDITOR_DATE_ERROR) }
            return
        }
        if (state.type == EventType.OTHER && state.title.isBlank()) {
            _uiState.update { it.copy(error = EDITOR_TITLE_ERROR) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            runCatching {
                val person = repository.getPerson(state.personId)
                    ?: error("Person not found")
                val event = EditorEventDraft(
                    id = state.eventId,
                    type = state.type,
                    title = state.title,
                    partnerName = state.partnerName,
                    date = state.date,
                    calendarId = state.calendarId,
                    yearKnown = state.yearKnown,
                    remindMe = state.remindMe,
                ).toEvent()
                val events = if (state.eventId == null) {
                    person.events + event
                } else {
                    person.events.map { if (it.id == state.eventId) event else it }
                }
                repository.update(person.copy(events = events))
            }.onSuccess {
                onSaved()
            }.onFailure {
                _uiState.update {
                    it.copy(isSaving = false, error = EDITOR_SAVE_ERROR)
                }
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val state = _uiState.value
        val eventId = state.eventId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            runCatching {
                val person = repository.getPerson(state.personId)
                    ?: error("Person not found")
                val event = person.events.firstOrNull { it.id == eventId }
                if (event != null) {
                    repository.update(
                        person.copy(events = person.events.filterNot { it.id == eventId }),
                    )
                }
                event
            }.onSuccess { deleted ->
                if (deleted != null) {
                    undoDeleteStore.post(
                        UndoDeleteItem.DeletedEvent(state.personId, deleted),
                    )
                }
                onDeleted()
            }.onFailure {
                _uiState.update {
                    it.copy(isSaving = false, error = "Could not delete. Please try again.")
                }
            }
        }
    }
}
