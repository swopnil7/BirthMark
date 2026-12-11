package io.github.swopnil.birthmark.core.calendar

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class CalendarDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val leapMonth: Boolean = false,
    val leapDay: Boolean = false,
) : Comparable<CalendarDate> {
    init {
        require(month in 1..12) { "Month must be in 1..12, was $month" }
        require(day >= 1) { "Day must be positive, was $day" }
    }

    override fun compareTo(other: CalendarDate): Int =
        compareValuesBy(
            this,
            other,
            { it.year },
            { it.month },
            { it.leapMonth },
            { it.day },
            { it.leapDay },
        )

    override fun toString(): String =
        "%04d-%02d-%02d".format(year, month, day)
}

data class CalendarMonth(
    val month: Int,
    val leap: Boolean = false,
    val name: String,
)

class CalendarOutOfRangeException(message: String) : IllegalArgumentException(message)

interface CalendarSystem {
    val id: String
    val displayName: String
    val shortLabel: String
    val monthNames: List<String>
    val supportsLeapMonths: Boolean get() = false

    fun toGregorian(date: CalendarDate): LocalDate

    fun fromGregorian(date: LocalDate): CalendarDate

    fun daysInMonth(year: Int, month: Int): Int =
        daysInMonth(year, month, leapMonth = false, leapDay = false)

    fun daysInMonth(
        year: Int,
        month: Int,
        leapMonth: Boolean,
        leapDay: Boolean = false,
    ): Int = daysInMonth(year, month)

    fun daysInMonth(year: Int, month: Int, leapMonth: Boolean): Int =
        daysInMonth(year, month, leapMonth, leapDay = false)

    fun validDaysInMonth(year: Int, month: Int, leapMonth: Boolean = false): List<Int> =
        (1..daysInMonth(year, month, leapMonth)).toList()

    fun monthOptions(year: Int): List<CalendarMonth> =
        monthNames.mapIndexed { index, name ->
            CalendarMonth(month = index + 1, name = name)
        }

    fun monthLabel(date: CalendarDate): String {
        // Fast path: regular months never need the (potentially expensive) monthOptions().
        if (!date.leapMonth) {
            monthNames.getOrNull(date.month - 1)?.let { return it }
        }
        return monthOptions(date.year)
            .firstOrNull { it.month == date.month && it.leap == date.leapMonth }
            ?.name
            ?: monthNames.getOrElse(date.month - 1) { "" }
    }

    fun isValid(date: CalendarDate): Boolean

    fun recurrenceDate(date: CalendarDate, year: Int): CalendarDate {
        if (!supportsLeapMonths && !date.leapMonth && !date.leapDay) {
            val day = date.day.coerceAtMost(
                runCatching { daysInMonth(year, date.month) }.getOrDefault(date.day),
            )
            return CalendarDate(year, date.month, day)
        }
        val options = monthOptions(year)
        val month = options.firstOrNull {
            it.month == date.month && it.leap == date.leapMonth
        } ?: options.firstOrNull {
            it.month == date.month && !it.leap
        } ?: return date.copy(year = year)
        val leapDay = date.leapDay && runCatching {
            toGregorian(
                CalendarDate(
                    year = year,
                    month = month.month,
                    day = date.day,
                    leapMonth = month.leap,
                    leapDay = true,
                ),
            )
        }.isSuccess
        val day = date.day.coerceAtMost(
            runCatching {
                daysInMonth(year, month.month, month.leap, leapDay)
            }.getOrDefault(date.day),
        )
        return CalendarDate(
            year = year,
            month = month.month,
            day = day,
            leapMonth = month.leap,
            leapDay = leapDay,
        )
    }

    fun today(): CalendarDate = fromGregorian(LocalDate.now())
}
