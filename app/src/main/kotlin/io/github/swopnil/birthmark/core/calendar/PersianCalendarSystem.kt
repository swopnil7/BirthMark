package io.github.swopnil.birthmark.core.calendar

import java.time.LocalDate
import net.time4j.PlainDate
import net.time4j.calendar.PersianCalendar
import net.time4j.calendar.PersianMonth
import net.time4j.engine.EpochDays

object PersianCalendarSystem : CalendarSystem {
    override val id: String = "persian_solar"
    override val displayName: String = "Persian solar"
    override val shortLabel: String = "AP"
    override val monthNames: List<String> = listOf(
        "Farvardin",
        "Ordibehesht",
        "Khordad",
        "Tir",
        "Mordad",
        "Shahrivar",
        "Mehr",
        "Aban",
        "Azar",
        "Dey",
        "Bahman",
        "Esfand",
    )

    override fun toGregorian(date: CalendarDate): LocalDate =
        try {
            val calendar = PersianCalendar.of(
                date.year,
                PersianMonth.valueOf(date.month),
                date.day,
            )
            LocalDate.from(PlainDate.of(calendar.daysSinceEpochUTC, EpochDays.UTC))
        } catch (error: RuntimeException) {
            throw CalendarOutOfRangeException("Invalid Persian date: $date")
        }

    override fun fromGregorian(date: LocalDate): CalendarDate {
        val calendar = PlainDate.from(date).transform(PersianCalendar.axis())
        return CalendarDate(
            year = calendar.year,
            month = calendar.month.value,
            day = calendar.dayOfMonth,
        )
    }

    override fun daysInMonth(year: Int, month: Int): Int =
        try {
            PersianCalendar.of(year, PersianMonth.valueOf(month), 1).lengthOfMonth()
        } catch (error: RuntimeException) {
            throw CalendarOutOfRangeException("Invalid Persian month: $year-$month")
        }

    override fun isValid(date: CalendarDate): Boolean =
        !date.leapMonth &&
            !date.leapDay &&
            runCatching { toGregorian(date) }.isSuccess
}
