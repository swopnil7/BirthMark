package io.github.swopnil.birthmark.core.calendar

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import net.time4j.PlainDate
import net.time4j.calendar.hindu.HinduCalendar
import net.time4j.calendar.hindu.HinduMonth
import net.time4j.calendar.hindu.HinduRule
import net.time4j.calendar.hindu.HinduVariant

object HinduCalendarSystem : CalendarSystem {
    override val id: String = "hindu_lunisolar"
    override val displayName: String = "Hindu lunisolar"
    override val shortLabel: String = "HL"
    override val supportsLeapMonths: Boolean = true
    override val monthNames: List<String> = listOf(
        "Chaitra",
        "Vaisakha",
        "Jyaistha",
        "Asadha",
        "Sravana",
        "Bhadra",
        "Asvina",
        "Kartika",
        "Agrahayana",
        "Pausa",
        "Magha",
        "Phalguna",
    )

    val supportedYears: IntRange = 58..9999

    private val variant: HinduVariant = HinduRule.PURNIMANTA.variant()

    private data class MonthKey(val month: Int, val leap: Boolean)
    private data class DateKey(
        val month: Int,
        val leapMonth: Boolean,
        val day: Int,
        val leapDay: Boolean,
    )

    private data class YearData(
        val months: List<CalendarMonth>,
        val dates: Map<DateKey, LocalDate>,
        val daysByMonth: Map<MonthKey, List<Int>>,
    )

    private val cache = ConcurrentHashMap<Int, YearData>()

    private fun dataFor(year: Int): YearData = cache.computeIfAbsent(year) {
        val gregorianYear = (year - 57).coerceAtLeast(1)
        val start = LocalDate.of((gregorianYear - 1).coerceAtLeast(1), 1, 1)
        val end = LocalDate.of(gregorianYear + 2, 12, 31)
        val dates = LinkedHashMap<DateKey, LocalDate>()
        val months = LinkedHashMap<MonthKey, CalendarMonth>()
        // The Hindu year number never decreases with the date, so binary-search the
        // first day of the target year instead of converting every day in the range.
        var low = 0L
        var high = ChronoUnit.DAYS.between(start, end)
        var first = high + 1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (fromGregorian(start.plusDays(mid)).year >= year) {
                first = mid
                high = mid - 1
            } else {
                low = mid + 1
            }
        }
        var date = start.plusDays(first)
        while (!date.isAfter(end)) {
            val hindu = fromGregorian(date)
            if (hindu.year != year) break
            run {
                val key = MonthKey(hindu.month, hindu.leapMonth)
                val name = if (hindu.leapMonth) {
                    "Leap ${monthNames[hindu.month - 1].lowercase()}"
                } else {
                    monthNames[hindu.month - 1]
                }
                months.putIfAbsent(key, CalendarMonth(hindu.month, hindu.leapMonth, name))
                dates.putIfAbsent(
                    DateKey(hindu.month, hindu.leapMonth, hindu.day, hindu.leapDay),
                    date,
                )
            }
            date = date.plusDays(1)
        }
        val daysByMonth = dates.keys
            .groupBy { MonthKey(it.month, it.leapMonth) }
            .mapValues { (_, keys) -> keys.map { it.day }.distinct().sorted() }
        YearData(
            months = months.values.toList(),
            dates = dates,
            daysByMonth = daysByMonth,
        )
    }

    override fun toGregorian(date: CalendarDate): LocalDate =
        dataFor(date.year).dates[
            DateKey(date.month, date.leapMonth, date.day, date.leapDay),
        ] ?: throw CalendarOutOfRangeException("Invalid Hindu date: $date")

    override fun fromGregorian(date: LocalDate): CalendarDate {
        val calendar = PlainDate.from(date)
            .transform(HinduCalendar.family(), variant)
        return CalendarDate(
            year = calendar.year,
            month = calendar.month.value.value,
            day = calendar.dayOfMonth.value,
            leapMonth = calendar.month.isLeap,
            leapDay = calendar.dayOfMonth.isLeap,
        )
    }

    override fun daysInMonth(year: Int, month: Int): Int =
        daysInMonth(year, month, leapMonth = false, leapDay = false)

    override fun daysInMonth(
        year: Int,
        month: Int,
        leapMonth: Boolean,
        leapDay: Boolean,
    ): Int = dataFor(year).daysByMonth[MonthKey(month, leapMonth)]
        ?.maxOrNull()
        ?: throw CalendarOutOfRangeException(
            "Invalid Hindu month: $year-${if (leapMonth) "leap " else ""}$month",
        )

    override fun validDaysInMonth(
        year: Int,
        month: Int,
        leapMonth: Boolean,
    ): List<Int> = dataFor(year).daysByMonth[MonthKey(month, leapMonth)]
        ?: throw CalendarOutOfRangeException(
            "Invalid Hindu month: $year-${if (leapMonth) "leap " else ""}$month",
        )

    override fun monthOptions(year: Int): List<CalendarMonth> =
        dataFor(year).months

    override fun monthLabel(date: CalendarDate): String =
        dataFor(date.year).months.firstOrNull {
            it.month == date.month && it.leap == date.leapMonth
        }?.name ?: super.monthLabel(date)

    override fun isValid(date: CalendarDate): Boolean =
        dataFor(date.year).dates.containsKey(
            DateKey(date.month, date.leapMonth, date.day, date.leapDay),
        )
}
