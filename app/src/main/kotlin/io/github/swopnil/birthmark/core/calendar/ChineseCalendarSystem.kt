package io.github.swopnil.birthmark.core.calendar

import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import net.time4j.PlainDate
import net.time4j.calendar.ChineseCalendar
import net.time4j.calendar.EastAsianMonth
import net.time4j.calendar.EastAsianYear
import net.time4j.engine.EpochDays

object ChineseCalendarSystem : CalendarSystem {
    override val id: String = "chinese_lunisolar"
    override val displayName: String = "Chinese lunisolar"
    override val shortLabel: String = "CN"
    override val supportsLeapMonths: Boolean = true
    override val monthNames: List<String> = listOf(
        "First month",
        "Second month",
        "Third month",
        "Fourth month",
        "Fifth month",
        "Sixth month",
        "Seventh month",
        "Eighth month",
        "Ninth month",
        "Tenth month",
        "Eleventh month",
        "Twelfth month",
    )

    val supportedYears: IntRange = 2698..9999

    private const val GREGORIAN_YEAR_OFFSET = 2698

    private fun monthFor(month: Int, leap: Boolean): EastAsianMonth =
        EastAsianMonth.valueOf(month).let { if (leap) it.withLeap() else it }

    private fun calendarFor(year: Int, month: Int, leap: Boolean, day: Int): ChineseCalendar =
        ChineseCalendar.of(
            EastAsianYear.forGregorian(year - GREGORIAN_YEAR_OFFSET),
            monthFor(month, leap),
            day,
        )

    override fun toGregorian(date: CalendarDate): LocalDate =
        try {
            val calendar = calendarFor(date.year, date.month, date.leapMonth, date.day)
            LocalDate.from(PlainDate.of(calendar.daysSinceEpochUTC, EpochDays.UTC))
        } catch (error: RuntimeException) {
            throw CalendarOutOfRangeException("Invalid Chinese date: $date")
        }

    override fun fromGregorian(date: LocalDate): CalendarDate {
        val calendar = PlainDate.from(date).transform(ChineseCalendar.axis())
        return CalendarDate(
            year = calendar.get(ChineseCalendar.YEAR_OF_ERA),
            month = calendar.month.number,
            day = calendar.dayOfMonth,
            leapMonth = calendar.month.isLeap,
        )
    }

    override fun daysInMonth(year: Int, month: Int): Int =
        daysInMonth(year, month, leapMonth = false, leapDay = false)

    override fun daysInMonth(
        year: Int,
        month: Int,
        leapMonth: Boolean,
        leapDay: Boolean,
    ): Int {
        val key = year.toLong() * 100 + month * 2 + (if (leapMonth) 1 else 0)
        monthLengthCache[key]?.let { return it }
        val length = try {
            calendarFor(year, month, leapMonth, 1).lengthOfMonth()
        } catch (error: RuntimeException) {
            throw CalendarOutOfRangeException(
                "Invalid Chinese month: $year-${if (leapMonth) "leap " else ""}$month",
            )
        }
        monthLengthCache[key] = length
        return length
    }

    private val monthLengthCache = ConcurrentHashMap<Long, Int>()
    private val monthOptionsCache = ConcurrentHashMap<Int, List<CalendarMonth>>()

    override fun monthOptions(year: Int): List<CalendarMonth> =
        monthOptionsCache[year] ?: computeMonthOptions(year).also { monthOptionsCache[year] = it }

    private fun computeMonthOptions(year: Int): List<CalendarMonth> {
        val options = mutableListOf<Pair<Long, CalendarMonth>>()
        for (month in 1..12) {
            for (leap in booleanArrayOf(false, true)) {
                val calendar = runCatching {
                    calendarFor(year, month, leap, 1)
                }.getOrNull() ?: continue
                val name = if (leap) {
                    "Leap ${monthNames[month - 1].lowercase()}"
                } else {
                    monthNames[month - 1]
                }
                options += calendar.daysSinceEpochUTC to CalendarMonth(month, leap, name)
            }
        }
        return options.sortedBy { it.first }.map { it.second }
    }

    override fun isValid(date: CalendarDate): Boolean =
        runCatching { toGregorian(date) }.isSuccess
}
