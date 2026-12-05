package io.github.swopnil.birthmark.core.calendar

import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import org.junit.Assert.assertThrows
import org.junit.Test

class GregorianCalendarSystemTest {
    private val calendar = GregorianCalendarSystem

    @Test
    fun `days in month handles leap years`() {
        assertThat(calendar.daysInMonth(2024, 2)).isEqualTo(29)
        assertThat(calendar.daysInMonth(2023, 2)).isEqualTo(28)
        assertThat(calendar.daysInMonth(2000, 2)).isEqualTo(29)
        assertThat(calendar.daysInMonth(1900, 2)).isEqualTo(28)
        assertThat(calendar.daysInMonth(2024, 4)).isEqualTo(30)
        assertThat(calendar.daysInMonth(2024, 1)).isEqualTo(31)
    }

    @Test
    fun `round trips a date`() {
        val date = LocalDate.of(2026, 11, 14)
        val calendarDate = calendar.fromGregorian(date)

        assertThat(calendarDate).isEqualTo(CalendarDate(2026, 11, 14))
        assertThat(calendar.toGregorian(calendarDate)).isEqualTo(date)
    }

    @Test
    fun `rejects an impossible date`() {
        assertThrows(CalendarOutOfRangeException::class.java) {
            calendar.toGregorian(CalendarDate(2024, 2, 30))
        }
    }

    @Test
    fun `validates dates without throwing`() {
        assertThat(calendar.isValid(CalendarDate(2024, 2, 29))).isTrue()
        assertThat(calendar.isValid(CalendarDate(2023, 2, 29))).isFalse()
        assertThat(calendar.isValid(CalendarDate(2026, 2, 30))).isFalse()
    }
}
