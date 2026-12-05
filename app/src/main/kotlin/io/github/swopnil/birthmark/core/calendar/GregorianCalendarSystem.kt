package io.github.swopnil.birthmark.core.calendar

import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth

object GregorianCalendarSystem : CalendarSystem {
    override val id: String = "gregorian"
    override val displayName: String = "Gregorian"
    override val shortLabel: String = "AD"
    override val monthNames: List<String> = listOf(
        "January",
        "February",
        "March",
        "April",
        "May",
        "June",
        "July",
        "August",
        "September",
        "October",
        "November",
        "December",
    )

    override fun toGregorian(date: CalendarDate): LocalDate =
        try {
            LocalDate.of(date.year, date.month, date.day)
        } catch (error: DateTimeException) {
            throw CalendarOutOfRangeException("Invalid Gregorian date: $date")
        }

    override fun fromGregorian(date: LocalDate): CalendarDate =
        CalendarDate(date.year, date.monthValue, date.dayOfMonth)

    override fun daysInMonth(year: Int, month: Int): Int {
        require(month in 1..12) { "Month must be in 1..12, was $month" }
        return YearMonth.of(year, month).lengthOfMonth()
    }

    override fun isValid(date: CalendarDate): Boolean =
        !date.leapMonth &&
            !date.leapDay &&
            try {
                LocalDate.of(date.year, date.month, date.day)
                true
            } catch (_: DateTimeException) {
                false
            }
}
