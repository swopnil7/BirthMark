package io.github.swopnil.birthmark.core.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class PersonReminder(
    val daysBefore: Int = 0,
    val hour: Int = 9,
    val minute: Int = 0,
) {
    val isValid: Boolean
        get() = daysBefore in 0..365 && hour in 0..23 && minute in 0..59

    fun sanitized(): PersonReminder = copy(
        daysBefore = daysBefore.coerceIn(0, 365),
        hour = hour.coerceIn(0, 23),
        minute = minute.coerceIn(0, 59),
    )
}

fun defaultPersonReminders(): List<PersonReminder> = listOf(PersonReminder())
