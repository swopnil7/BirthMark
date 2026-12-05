package io.github.swopnil.birthmark.core.model

import androidx.compose.runtime.Immutable
import io.github.swopnil.birthmark.core.calendar.CalendarDate
import java.time.LocalDate

@Immutable
data class NextBirthday(
    val date: LocalDate,
    val calendarDate: CalendarDate,
    val daysUntil: Long,
    val age: Int?,
)
