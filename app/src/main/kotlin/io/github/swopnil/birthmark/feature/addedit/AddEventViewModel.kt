package io.github.swopnil.birthmark.feature.addedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.calendar.CalendarSystem
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.data.contacts.ContactRepository
import io.github.swopnil.birthmark.core.data.contacts.ContactSummary
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.defaultPersonReminders
import io.github.swopnil.birthmark.core.model.Relationship
import io.github.swopnil.birthmark.core.model.tagsFromInput
import io.github.swopnil.birthmark.feature.editor.EDITOR_DATE_ERROR
import io.github.swopnil.birthmark.feature.editor.EDITOR_NAME_ERROR
import io.github.swopnil.birthmark.feature.editor.EDITOR_SAVE_ERROR
import io.github.swopnil.birthmark.feature.editor.EDITOR_TITLE_ERROR
import io.github.swopnil.birthmark.feature.editor.EditorDate
import io.github.swopnil.birthmark.feature.editor.EditorEventDraft
import io.github.swopnil.birthmark.feature.editor.EditorFormState
import io.github.swopnil.birthmark.feature.editor.normalizeReminders
import java.time.LocalTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddEventUiState(
    val personId: Long? = null,
    val name: String = "",
    val notes: String = "",
    override val calendarId: String = CalendarSystems.gregorian.id,
    override val activeCalendarIds: Set<String> = CalendarSystems.all.map { it.id }.toSet(),
    val birthday: CalendarDate = CalendarSystems.gregorian.today(),
    override val yearKnown: Boolean = false,
    val primaryType: EventType? = null,
    val primaryEventId: String? = null,
    val eventScope: EventScope = EventScope.BIRTHDAYS_ONLY,
    val primaryTitle: String = "",
    val primaryPartnerName: String = "",
    val relationship: Relationship = Relationship.FAMILY,
    val tagsText: String = "",
    override val remindMe: Boolean = true,
    val reminders: List<PersonReminder> = defaultPersonReminders(),
    val defaultReminderTime: LocalTime = LocalTime.of(9, 0),
    val contactId: Long? = null,
    val contactLookupKey: String? = null,
    val contactDisplayName: String? = null,
    val contactPickerVisible: Boolean = false,
    val contactQuery: String = "",
    val contactResults: List<ContactSummary> = emptyList(),
    val isLoadingContacts: Boolean = false,
    override val isSaving: Boolean = false,
    override val error: String? = null,
) : EditorFormState {
    override val date: CalendarDate
        get() = birthday

    override val selectedCalendar: CalendarSystem
        get() = CalendarSystems.byId(calendarId) ?: CalendarSystems.default
}

class AddEventViewModel(
    private val repository: PersonRepository,
    settingsRepository: SettingsRepository,
    private val contacts: ContactRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddEventUiState())
    val uiState = _uiState.asStateFlow()

    private var calendarTouched = false
    private var editingRequested = false
    private var contactSearchJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val calendar = CalendarSystems.byId(settings.defaultCalendarId)
                ?: CalendarSystems.default
            val defaultReminders = listOf(
                PersonReminder(
                    hour = settings.defaultReminderTime.hour,
                    minute = settings.defaultReminderTime.minute,
                ),
            )
            _uiState.update { state ->
                when {
                    editingRequested || calendarTouched -> state.copy(
                        defaultReminderTime = settings.defaultReminderTime,
                        eventScope = settings.eventScope,
                    )
                    else -> state.copy(
                        calendarId = calendar.id,
                        activeCalendarIds = settings.activeCalendarIds,
                        birthday = runCatching { calendar.today() }
                            .getOrDefault(state.birthday),
                        reminders = defaultReminders,
                        defaultReminderTime = settings.defaultReminderTime,
                        eventScope = settings.eventScope,
                    )
                }
            }
        }
    }

    fun load(personId: Long?) {
        if (personId == null) return
        editingRequested = true
        calendarTouched = true
        viewModelScope.launch {
            val person = repository.getPerson(personId) ?: return@launch
            val primaryEvent = person.events.firstOrNull()
            val linkedContactName = person.contactId?.let { contactId ->
                contacts.getContactSummary(contactId)?.displayName
            }
            _uiState.update {
                if (person.birthday != null || primaryEvent == null) {
                    it.copy(
                        personId = person.id,
                        name = person.name,
                        notes = person.notes,
                        calendarId = person.calendarId,
                        birthday = person.birthday ?: it.birthday,
                        yearKnown = person.yearKnown,
                        primaryType = null,
                        primaryEventId = null,
                        primaryTitle = "",
                        primaryPartnerName = "",
                        relationship = person.relationship,
                        tagsText = person.tags.joinToString(", "),
                        remindMe = person.remindMe,
                        reminders = person.reminders,
                        contactId = person.contactId,
                        contactLookupKey = person.contactLookupKey,
                        contactDisplayName = linkedContactName,
                        error = null,
                    )
                } else {
                    it.copy(
                        personId = person.id,
                        name = person.name,
                        notes = person.notes,
                        calendarId = primaryEvent.calendarId,
                        birthday = primaryEvent.date,
                        yearKnown = primaryEvent.yearKnown,
                        primaryType = primaryEvent.type,
                        primaryEventId = primaryEvent.id,
                        primaryTitle = primaryEvent.title,
                        primaryPartnerName = primaryEvent.partnerName,
                        relationship = person.relationship,
                        tagsText = person.tags.joinToString(", "),
                        remindMe = primaryEvent.remindMe,
                        reminders = person.reminders,
                        contactId = person.contactId,
                        contactLookupKey = person.contactLookupKey,
                        contactDisplayName = linkedContactName,
                        error = null,
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, error = null) }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    fun onRelationshipChange(value: Relationship) {
        _uiState.update { it.copy(relationship = value) }
    }

    fun onTagsChange(value: String) {
        _uiState.update { it.copy(tagsText = value) }
    }

    fun onRemindMeChange(value: Boolean) {
        _uiState.update { it.copy(remindMe = value) }
    }

    fun onRemindersChange(value: List<PersonReminder>) {
        val normalized = normalizeReminders(value)
        _uiState.update {
            it.copy(
                reminders = normalized,
                remindMe = it.remindMe && normalized.isNotEmpty(),
            )
        }
    }

    fun onPrimaryTypeChange(value: EventType?) {
        _uiState.update { it.copy(primaryType = value, error = null) }
    }

    fun onPrimaryTitleChange(value: String) {
        _uiState.update { it.copy(primaryTitle = value, error = null) }
    }

    fun onPrimaryPartnerNameChange(value: String) {
        _uiState.update { it.copy(primaryPartnerName = value, error = null) }
    }

    fun openContactPicker() {
        _uiState.update {
            it.copy(
                contactPickerVisible = true,
                contactQuery = "",
                contactResults = emptyList(),
                isLoadingContacts = true,
            )
        }
        loadContacts("")
    }

    fun dismissContactPicker() {
        contactSearchJob?.cancel()
        _uiState.update { it.copy(contactPickerVisible = false, isLoadingContacts = false) }
    }

    fun onContactQueryChange(value: String) {
        _uiState.update { it.copy(contactQuery = value, isLoadingContacts = true) }
        contactSearchJob?.cancel()
        contactSearchJob = viewModelScope.launch {
            delay(180)
            val results = contacts.searchContacts(value)
            _uiState.update {
                it.copy(contactResults = results, isLoadingContacts = false)
            }
        }
    }

    fun selectContact(contact: ContactSummary) {
        viewModelScope.launch {
            val details = contacts.getContact(contact.id) ?: return@launch
            val birthday = details.birthday
            val gregorianDate = birthday?.toGregorianDate()
            val convertedDate = gregorianDate?.let { date ->
                runCatching { _uiState.value.selectedCalendar.fromGregorian(date) }.getOrNull()
            }
            _uiState.update { state ->
                state.copy(
                    name = details.summary.displayName,
                    birthday = convertedDate ?: state.birthday,
                    yearKnown = birthday?.yearKnown ?: state.yearKnown,
                    contactId = details.summary.id,
                    contactLookupKey = details.summary.lookupKey,
                    contactDisplayName = details.summary.displayName,
                    contactPickerVisible = false,
                    error = null,
                )
            }
        }
    }

    fun unlinkContact() {
        _uiState.update {
            it.copy(
                contactId = null,
                contactLookupKey = null,
                contactDisplayName = null,
            )
        }
    }

    fun onContactPermissionDenied() {
        _uiState.update {
            it.copy(error = "Allow contacts access to link someone")
        }
    }

    private fun loadContacts(query: String) {
        contactSearchJob?.cancel()
        contactSearchJob = viewModelScope.launch {
            val results = contacts.searchContacts(query)
            _uiState.update {
                it.copy(
                    contactResults = results,
                    isLoadingContacts = false,
                )
            }
        }
    }

    fun onCalendarChange(calendarId: String) {
        val current = _uiState.value
        if (current.calendarId == calendarId) return
        calendarTouched = true
        val converted = EditorDate.convert(current.birthday, current.calendarId, calendarId)
        _uiState.update {
            it.copy(
                calendarId = calendarId,
                birthday = converted,
                error = null,
            )
        }
    }

    fun onDateChange(date: CalendarDate) {
        _uiState.update { it.copy(birthday = date, error = null) }
    }

    fun onYearKnownChange(value: Boolean) {
        _uiState.update { it.copy(yearKnown = value, error = null) }
    }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return

        val name = state.name.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(error = EDITOR_NAME_ERROR) }
            return
        }
        if (!state.selectedCalendar.isValid(state.birthday)) {
            _uiState.update { it.copy(error = EDITOR_DATE_ERROR) }
            return
        }
        if (state.primaryType == EventType.OTHER && state.primaryTitle.isBlank()) {
            _uiState.update { it.copy(error = EDITOR_TITLE_ERROR) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            runCatching {
                val existing = state.personId?.let { repository.getPerson(it) }
                val primaryEvent = state.primaryType?.let { type ->
                    EditorEventDraft(
                        id = state.primaryEventId,
                        type = type,
                        title = state.primaryTitle,
                        partnerName = state.primaryPartnerName,
                        date = state.birthday,
                        calendarId = state.calendarId,
                        yearKnown = state.yearKnown,
                        remindMe = state.remindMe,
                    ).toEvent()
                }
                val events = when {
                    existing == null -> listOfNotNull(primaryEvent)
                    primaryEvent == null ->
                        existing.events.filterNot { it.id == state.primaryEventId }
                    state.primaryEventId == null -> existing.events + primaryEvent
                    else -> existing.events.map { event ->
                        if (event.id == state.primaryEventId) primaryEvent else event
                    }
                }
                val birthday = if (state.primaryType == null) state.birthday else null
                val person = (
                    existing ?: Person(
                        name = name,
                        birthday = birthday,
                        yearKnown = state.yearKnown,
                        calendarId = state.calendarId,
                    )
                ).copy(
                    name = name,
                    birthday = birthday,
                    yearKnown = state.yearKnown,
                    calendarId = state.calendarId,
                    relationship = state.relationship,
                    tags = tagsFromInput(state.tagsText),
                    notes = state.notes.trim(),
                    remindMe = if (birthday == null) false else state.remindMe,
                    reminders = state.reminders,
                    events = events,
                    contactId = state.contactId,
                    contactLookupKey = state.contactLookupKey,
                )
                if (existing == null) {
                    repository.add(person)
                } else {
                    repository.update(person)
                }
            }.onSuccess {
                onSaved()
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = EDITOR_SAVE_ERROR,
                    )
                }
            }
        }
    }
}
