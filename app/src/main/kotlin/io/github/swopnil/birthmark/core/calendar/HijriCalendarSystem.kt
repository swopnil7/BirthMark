package io.github.swopnil.birthmark.core.calendar

import java.time.LocalDate
import net.time4j.PlainDate
import net.time4j.calendar.HijriCalendar
import net.time4j.calendar.HijriMonth
import net.time4j.engine.EpochDays

object HijriCalendarSystem : CalendarSystem {
    override val id: String = "islamic_hijri"
    override val displayName: String = "Islamic Hijri"
    override val shortLabel: String = "AH"
    override val monthNames: List<String> = listOf(
        "Muharram",
        "Safar",
        "Rabi I",
        "Rabi II",
        "Jumada I",
        "Jumada II",
        "Rajab",
        "Shaban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qidah",
        "Dhu al-Hijjah",
    )

    val supportedYears: IntRange = 1300..1600

    private const val VARIANT = HijriCalendar.VARIANT_UMALQURA

    override fun toGregorian(date: CalendarDate): LocalDate =
        try {
            val calendar = HijriCalendar.of(
                VARIANT,
                date.year,
                HijriMonth.valueOf(date.month),
                date.day,
            )
            LocalDate.from(PlainDate.of(calendar.daysSinceEpochUTC, EpochDays.UTC))
        } catch (error: RuntimeException) {
            throw CalendarOutOfRangeException("Invalid Hijri date: $date")
        }

    override fun fromGregorian(date: LocalDate): CalendarDate {
        val calendar = PlainDate.from(date)
            .transform(HijriCalendar.family(), VARIANT)
        return CalendarDate(
            year = calendar.year,
            month = calendar.month.value,
            day = calendar.dayOfMonth,
        )
    }

    override fun daysInMonth(year: Int, month: Int): Int =
        try {
            HijriCalendar.of(VARIANT, year, HijriMonth.valueOf(month), 1).lengthOfMonth()
        } catch (error: RuntimeException) {
            throw CalendarOutOfRangeException("Invalid Hijri month: $year-$month")
        }

    override fun isValid(date: CalendarDate): Boolean =
        !date.leapMonth &&
            !date.leapDay &&
            runCatching { toGregorian(date) }.isSuccess
}
