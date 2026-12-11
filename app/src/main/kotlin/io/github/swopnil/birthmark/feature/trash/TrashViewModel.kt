package io.github.swopnil.birthmark.feature.trash

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.model.Person
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class TrashUiState(
    val loading: Boolean = true,
    val people: List<Person> = emptyList(),
)

class TrashViewModel(
    private val repository: PersonRepository,
) : ViewModel() {
    val uiState = repository.observeTrash()
        .map { TrashUiState(loading = false, people = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TrashUiState(),
        )

    fun restore(person: Person) {
        viewModelScope.launch { repository.restore(person.id) }
    }

    fun deleteForever(person: Person) {
        viewModelScope.launch { repository.delete(person.id) }
    }
}
