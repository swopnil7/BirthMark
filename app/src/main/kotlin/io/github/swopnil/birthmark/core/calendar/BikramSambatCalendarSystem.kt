package io.github.swopnil.birthmark.core.calendar

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object BikramSambatCalendarSystem : CalendarSystem {
    override val id: String = "bikram_sambat"
    override val displayName: String = "Bikram Sambat"
    override val shortLabel: String = "BS"
    override val monthNames: List<String> = listOf(
        "Baisakh",
        "Jestha",
        "Ashar",
        "Shrawan",
        "Bhadra",
        "Ashwin",
        "Kartik",
        "Mangsir",
        "Poush",
        "Magh",
        "Falgun",
        "Chaitra",
    )

    val supportedYears: IntRange = BsData.MIN_YEAR..BsData.MAX_YEAR

    private data class YearData(
        val start: LocalDate,
        val monthDays: IntArray,
    )

    private val yearData: Map<Int, YearData> by lazy {
        BsData.raw
            .lineSequence()
            .filter { it.isNotBlank() }
            .associate { line ->
                val parts = line.split(',')
                val year = parts[0].toInt()
                val start = LocalDate.parse(parts[1])
                val monthDays = IntArray(12) { index -> parts[2 + index].toInt() }
                year to YearData(start, monthDays)
            }
    }

    private val sortedYears: List<Int> by lazy { yearData.keys.sorted() }

    private val firstSupportedDate: LocalDate by lazy {
        yearData.getValue(BsData.MIN_YEAR).start
    }

    private val lastSupportedDate: LocalDate by lazy {
        val lastYear = yearData.getValue(BsData.MAX_YEAR)
        lastYear.start.plusDays(lastYear.monthDays.sum().toLong() - 1)
    }

    private fun dataFor(year: Int): YearData =
        yearData[year] ?: throw CalendarOutOfRangeException(
            "BS year $year is outside the supported range ${BsData.MIN_YEAR}..${BsData.MAX_YEAR}",
        )

    private fun yearFor(date: LocalDate): Int {
        var low = 0
        var high = sortedYears.lastIndex
        while (low <= high) {
            val mid = (low + high) ushr 1
            val candidate = sortedYears[mid]
            if (yearData.getValue(candidate).start <= date) {
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return sortedYears[high]
    }

    override fun toGregorian(date: CalendarDate): LocalDate {
        val data = dataFor(date.year)
        val daysInMonth = data.monthDays[date.month - 1]
        if (date.day > daysInMonth) {
            throw CalendarOutOfRangeException(
                "BS ${date.year}-${date.month} has $daysInMonth days, was ${date.day}",
            )
        }
        var daysBeforeMonth = 0
        for (index in 0 until date.month - 1) {
            daysBeforeMonth += data.monthDays[index]
        }
        return data.start.plusDays((daysBeforeMonth + date.day - 1).toLong())
    }

    override fun fromGregorian(date: LocalDate): CalendarDate {
        if (date.isBefore(firstSupportedDate) || date.isAfter(lastSupportedDate)) {
            throw CalendarOutOfRangeException(
                "Date $date is outside the supported BS range " +
                    "$firstSupportedDate..$lastSupportedDate",
            )
        }
        val year = yearFor(date)
        val data = yearData.getValue(year)
        var remaining = ChronoUnit.DAYS.between(data.start, date).toInt()
        for (month in 1..12) {
            val daysInMonth = data.monthDays[month - 1]
            if (remaining < daysInMonth) {
                return CalendarDate(year, month, remaining + 1)
            }
            remaining -= daysInMonth
        }
        error("Unreachable: $date did not resolve inside BS year $year")
    }

    override fun daysInMonth(year: Int, month: Int): Int {
        require(month in 1..12) { "Month must be in 1..12, was $month" }
        return dataFor(year).monthDays[month - 1]
    }

    override fun isValid(date: CalendarDate): Boolean =
        !date.leapMonth &&
            !date.leapDay &&
            date.year in BsData.MIN_YEAR..BsData.MAX_YEAR &&
            date.day <= yearData.getValue(date.year).monthDays[date.month - 1]
}
