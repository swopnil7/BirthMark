package io.github.swopnil.birthmark.core.model

import androidx.compose.runtime.Immutable
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class PersonEvent(
    val id: String = UUID.randomUUID().toString(),
    val type: EventType,
    val title: String = "",
    val partnerName: String = "",
    val date: CalendarDate,
    val calendarId: String,
    val yearKnown: Boolean = true,
    val remindMe: Boolean = true,
) {
    fun displayTitle(): String = title.trim().ifBlank { type.label }
}
