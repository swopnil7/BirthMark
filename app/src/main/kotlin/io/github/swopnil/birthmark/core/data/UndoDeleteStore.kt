package io.github.swopnil.birthmark.core.data

import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface UndoDeleteItem {
    val message: String

    data class DeletedPerson(val person: Person) : UndoDeleteItem {
        override val message: String = "Deleted ${person.name}"
    }

    data class DeletedEvent(
        val personId: Long,
        val event: PersonEvent,
    ) : UndoDeleteItem {
        override val message: String = "Deleted ${event.displayTitle()}"
    }
}

class UndoDeleteStore {
    private val _items = MutableSharedFlow<UndoDeleteItem>(extraBufferCapacity = 1)
    val items = _items.asSharedFlow()

    fun post(item: UndoDeleteItem) {
        _items.tryEmit(item)
    }
}
