package io.github.swopnil.birthmark.core.calendar

import java.time.DateTimeException
import java.time.LocalDate
import java.time.Year
import java.time.temporal.ChronoUnit

object BengaliCalendarSystem : CalendarSystem {
    override val id: String = "bengali"
    override val displayName: String = "Bengali"
    override val shortLabel: String = "BN"
    override val monthNames: List<String> = listOf(
        "Boishakh",
        "Joishtho",
        "Ashar",
        "Srabon",
        "Bhadro",
        "Ashwin",
        "Kartik",
        "Ogrohayon",
        "Poush",
        "Magh",
        "Falgun",
        "Choitro",
    )

    private const val GREGORIAN_OFFSET = 593

    private fun startOfYear(year: Int): LocalDate =
        LocalDate.of(year + GREGORIAN_OFFSET, 4, 14)

    private val commonMonthDays = intArrayOf(
        31,
        31,
        31,
        31,
        31,
        31,
        30,
        30,
        30,
        30,
        29,
        30,
    )
    private val leapMonthDays = intArrayOf(
        31,
        31,
        31,
        31,
        31,
        31,
        30,
        30,
        30,
        30,
        30,
        30,
    )

    private fun monthDays(year: Int): IntArray =
        if (Year.isLeap(year + GREGORIAN_OFFSET + 1L)) leapMonthDays else commonMonthDays

    override fun toGregorian(date: CalendarDate): LocalDate {
        if (!isValid(date)) {
            throw CalendarOutOfRangeException("Invalid Bengali date: $date")
        }
        val days = monthDays(date.year)
        var daysBefore = 0
        for (index in 0 until date.month - 1) {
            daysBefore += days[index]
        }
        return try {
            startOfYear(date.year).plusDays((daysBefore + date.day - 1).toLong())
        } catch (_: DateTimeException) {
            throw CalendarOutOfRangeException("Invalid Bengali date: $date")
        }
    }

    override fun fromGregorian(date: LocalDate): CalendarDate {
        if (date.isBefore(startOfYear(1))) {
            throw CalendarOutOfRangeException("Date is before the Bengali epoch: $date")
        }
        val startThisYear = LocalDate.of(date.year, 4, 14)
        val year = if (date.isBefore(startThisYear)) {
            date.year - GREGORIAN_OFFSET - 1
        } else {
            date.year - GREGORIAN_OFFSET
        }
        val days = monthDays(year)
        var remaining = ChronoUnit.DAYS.between(startOfYear(year), date).toInt()
        for (month in 1..12) {
            val length = days[month - 1]
            if (remaining < length) {
                return CalendarDate(year, month, remaining + 1)
            }
            remaining -= length
        }
        error("Unreachable: $date did not resolve inside Bengali year $year")
    }

    override fun daysInMonth(year: Int, month: Int): Int {
        require(month in 1..12) { "Month must be in 1..12, was $month" }
        return monthDays(year)[month - 1]
    }

    override fun isValid(date: CalendarDate): Boolean =
        !date.leapMonth &&
            !date.leapDay &&
            date.year >= 1 &&
            date.month in 1..12 &&
            date.day in 1..monthDays(date.year)[date.month - 1]
}
