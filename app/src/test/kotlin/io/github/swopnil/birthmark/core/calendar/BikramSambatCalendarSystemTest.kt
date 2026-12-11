package io.github.swopnil.birthmark.core.calendar

import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import org.junit.Assert.assertThrows
import org.junit.Test

class BikramSambatCalendarSystemTest {
    private val calendar = BikramSambatCalendarSystem

    @Test
    fun `known new year dates convert correctly`() {
        assertThat(calendar.toGregorian(CalendarDate(1970, 1, 1)))
            .isEqualTo(LocalDate.of(1913, 4, 13))
        assertThat(calendar.toGregorian(CalendarDate(2000, 1, 1)))
            .isEqualTo(LocalDate.of(1943, 4, 14))
        assertThat(calendar.toGregorian(CalendarDate(2080, 1, 1)))
            .isEqualTo(LocalDate.of(2023, 4, 14))
        assertThat(calendar.toGregorian(CalendarDate(2081, 1, 1)))
            .isEqualTo(LocalDate.of(2024, 4, 13))
    }

    @Test
    fun `known dates convert correctly`() {
        assertThat(calendar.toGregorian(CalendarDate(2080, 10, 1)))
            .isEqualTo(LocalDate.of(2024, 1, 15))
        assertThat(calendar.toGregorian(CalendarDate(2081, 1, 15)))
            .isEqualTo(LocalDate.of(2024, 4, 27))
        assertThat(calendar.toGregorian(CalendarDate(2083, 5, 4)))
            .isEqualTo(LocalDate.of(2026, 8, 20))
    }

    @Test
    fun `converts gregorian dates back to bikram sambat`() {
        assertThat(calendar.fromGregorian(LocalDate.of(2023, 4, 14)))
            .isEqualTo(CalendarDate(2080, 1, 1))
        assertThat(calendar.fromGregorian(LocalDate.of(2024, 1, 15)))
            .isEqualTo(CalendarDate(2080, 10, 1))
        assertThat(calendar.fromGregorian(LocalDate.of(2026, 11, 14)))
            .isEqualTo(CalendarDate(2083, 7, 28))
    }

    @Test
    fun `days in month matches the table`() {
        assertThat(calendar.daysInMonth(2080, 1)).isEqualTo(31)
        assertThat(calendar.daysInMonth(2080, 2)).isEqualTo(32)
        assertThat(calendar.daysInMonth(2080, 9)).isEqualTo(29)
        assertThat(calendar.daysInMonth(2083, 6)).isEqualTo(31)
    }

    @Test
    fun `array backed lookup handles year boundaries`() {
        val newYear = calendar.toGregorian(CalendarDate(2080, 1, 1))

        assertThat(calendar.fromGregorian(newYear.minusDays(1)))
            .isEqualTo(CalendarDate(2079, 12, calendar.daysInMonth(2079, 12)))
        assertThat(calendar.fromGregorian(calendar.toGregorian(CalendarDate(2100, 12, 1))))
            .isEqualTo(CalendarDate(2100, 12, 1))
    }

    @Test
    fun `does not support leap months`() {
        assertThat(calendar.supportsLeapMonths).isFalse()
    }

    @Test
    fun `rejects dates outside the supported range`() {
        assertThrows(CalendarOutOfRangeException::class.java) {
            calendar.toGregorian(CalendarDate(1969, 12, 30))
        }
        assertThrows(CalendarOutOfRangeException::class.java) {
            calendar.fromGregorian(LocalDate.of(1913, 4, 12))
        }
        assertThrows(CalendarOutOfRangeException::class.java) {
            calendar.fromGregorian(LocalDate.of(2044, 4, 13))
        }
    }

    @Test
    fun `rejects a day past the end of a month`() {
        val daysInFirstMonth = calendar.daysInMonth(2080, 1)
        assertThrows(CalendarOutOfRangeException::class.java) {
            calendar.toGregorian(CalendarDate(2080, 1, daysInFirstMonth + 1))
        }
    }

    @Test
    fun `every supported day round trips`() {
        var previous: LocalDate? = null

        for (year in 1970..2100) {
            for (month in 1..12) {
                val days = calendar.daysInMonth(year, month)
                for (day in 1..days) {
                    val bsDate = CalendarDate(year, month, day)
                    val adDate = calendar.toGregorian(bsDate)
                    assertThat(calendar.fromGregorian(adDate)).isEqualTo(bsDate)

                    if (day == 1 && month == 1) {
                        val expected = previous?.plusDays(1)
                        if (expected != null) {
                            assertThat(adDate).isEqualTo(expected)
                        }
                    }
                    previous = adDate
                }
            }
        }
    }
}
