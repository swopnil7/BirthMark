package io.github.swopnil.birthmark.feature.persondetail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.data.UndoDeleteItem
import io.github.swopnil.birthmark.core.data.UndoDeleteStore
import io.github.swopnil.birthmark.core.data.contacts.ContactBirthday
import io.github.swopnil.birthmark.core.data.contacts.ContactRepository
import io.github.swopnil.birthmark.core.data.contacts.LinkedContact
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.nextOccurrence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import kotlinx.coroutines.launch

@Immutable
data class PersonDetailUiState(
    val loading: Boolean = true,
    val person: Person? = null,
    val next: PersonEventOccurrence? = null,
    val linkedContact: LinkedContact? = null,
    val defaultReminderTime: LocalTime = LocalTime.of(9, 0),
    val activeCalendarIds: Set<String> = CalendarSystems.allIds,
    val eventScope: EventScope = EventScope.BIRTHDAYS_ONLY,
    val isFavorite: Boolean = false,
)

private data class DetailSettings(
    val eventScope: EventScope,
    val defaultReminderTime: LocalTime,
    val activeCalendarIds: Set<String>,
    val favoritePersonIds: Set<Long>,
)

class PersonDetailViewModel(
    private val repository: PersonRepository,
    private val settingsRepository: SettingsRepository,
    private val contacts: ContactRepository,
    private val undoDeleteStore: UndoDeleteStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PersonDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var contactJob: Job? = null

    fun load(personId: Long) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            combine(
                repository.observePerson(personId),
                settingsRepository.settings
                    .map { settings ->
                        DetailSettings(
                            eventScope = settings.eventScope,
                            defaultReminderTime = settings.defaultReminderTime,
                            activeCalendarIds = settings.activeCalendarIds,
                            favoritePersonIds = settings.favoritePersonIds,
                        )
                    }
                    .distinctUntilChanged(),
            ) { person, settings -> person to settings }.collect { (person, settings) ->
                if (person == null) {
                    contactJob?.cancel()
                    _uiState.value = PersonDetailUiState(loading = false)
                } else {
                    val linkedContact = _uiState.value.linkedContact
                        ?.takeIf { _uiState.value.person?.contactId == person.contactId }
                    _uiState.value = PersonDetailUiState(
                        loading = false,
                        person = person,
                        next = withContext(Dispatchers.Default) {
                            person.nextOccurrence(scope = settings.eventScope)
                        },
                        linkedContact = linkedContact,
                        defaultReminderTime = settings.defaultReminderTime,
                        activeCalendarIds = settings.activeCalendarIds,
                        eventScope = settings.eventScope,
                        isFavorite = person.id in settings.favoritePersonIds,
                    )
                    loadLinkedContact(person)
                }
            }
        }
    }

    private fun loadLinkedContact(person: Person) {
        contactJob?.cancel()
        val contactId = person.contactId
        if (contactId == null) {
            _uiState.value = _uiState.value.copy(linkedContact = null)
            return
        }
        if (_uiState.value.linkedContact != null) return
        contactJob = viewModelScope.launch {
            val linked = contacts.getLinkedContact(contactId)
            if (_uiState.value.person?.contactId == contactId) {
                _uiState.value = _uiState.value.copy(linkedContact = linked)
            }
        }
    }

    fun toggleFavorite() {
        val person = _uiState.value.person ?: return
        val favorite = ! _uiState.value.isFavorite
        viewModelScope.launch {
            settingsRepository.setFavoritePerson(person.id, favorite)
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        val person = _uiState.value.person ?: return
        if (person.remindMe == enabled) return
        viewModelScope.launch {
            repository.update(person.copy(remindMe = enabled))
        }
    }

    fun setReminders(reminders: List<PersonReminder>) {
        val person = _uiState.value.person ?: return
        val normalized = reminders
            .filter(PersonReminder::isValid)
            .distinctBy { reminder -> Triple(reminder.daysBefore, reminder.hour, reminder.minute) }
            .sortedWith(compareBy({ it.daysBefore }, { it.hour }, { it.minute }))
        if (normalized == person.reminders) return
        viewModelScope.launch {
            repository.update(
                person.copy(
                    reminders = normalized,
                    remindMe = person.remindMe && normalized.isNotEmpty(),
                ),
            )
        }
    }

    fun saveBirthdayToContact(onResult: (Result<Unit>) -> Unit) {
        val person = _uiState.value.person ?: return
        val birthday = person.birthday ?: return
        val contactId = person.contactId ?: return
        val gregorianBirthday = runCatching {
            val calendar = CalendarSystems.byId(person.calendarId) ?: CalendarSystems.default
            calendar.toGregorian(birthday)
        }.getOrNull()
        if (gregorianBirthday == null) {
            onResult(Result.failure(IllegalStateException("Birthday is outside the supported range")))
            return
        }
        val contactBirthday = ContactBirthday(
            month = gregorianBirthday.monthValue,
            day = gregorianBirthday.dayOfMonth,
            year = gregorianBirthday.year.takeIf { person.yearKnown },
        )
        viewModelScope.launch {
            val result = contacts.saveBirthday(contactId, contactBirthday)
            if (result.isSuccess) {
                val linked = contacts.getLinkedContact(contactId)
                if (_uiState.value.person?.contactId == contactId) {
                    _uiState.value = _uiState.value.copy(linkedContact = linked)
                }
            }
            onResult(result)
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val person = _uiState.value.person ?: return
        viewModelScope.launch {
            if (repository.moveToTrash(person)) {
                undoDeleteStore.post(UndoDeleteItem.DeletedPerson(person))
            }
            onDeleted()
        }
    }
}
