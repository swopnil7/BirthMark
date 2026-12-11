package io.github.swopnil.birthmark.core.calendar

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CalendarSystemsTest {
    @Test
    fun `registry exposes built-in calendars`() {
        assertThat(CalendarSystems.all.map { it.id })
            .containsExactly(
                "gregorian",
                "bikram_sambat",
                "chinese_lunisolar",
                "islamic_hijri",
                "hindu_lunisolar",
                "bengali",
                "persian_solar",
            )
        assertThat(CalendarSystems.byId("bikram_sambat"))
            .isEqualTo(BikramSambatCalendarSystem)
        assertThat(CalendarSystems.byId("missing")).isNull()
        assertThat(CalendarSystems.default).isEqualTo(GregorianCalendarSystem)
    }

    @Test
    fun `month names are complete`() {
        CalendarSystems.all.forEach { calendar ->
            assertThat(calendar.monthNames).hasSize(12)
        }
    }

    @Test
    fun `all ids cache matches the registry`() {
        assertThat(CalendarSystems.allIds)
            .containsExactlyElementsIn(CalendarSystems.all.map { it.id })
            .inOrder()
    }

    @Test
    fun `only lunisolar calendars support leap months`() {
        assertThat(
            CalendarSystems.all.filter { it.supportsLeapMonths }.map { it.id },
        ).containsExactly("chinese_lunisolar", "hindu_lunisolar")
    }

    @Test
    fun `recurrence fast path clamps the day to the target month`() {
        assertThat(
            GregorianCalendarSystem.recurrenceDate(CalendarDate(2024, 2, 29), 2025),
        ).isEqualTo(CalendarDate(2025, 2, 28))
        assertThat(
            BengaliCalendarSystem.recurrenceDate(CalendarDate(1430, 11, 30), 1431),
        ).isEqualTo(CalendarDate(1431, 11, 29))
    }

    @Test
    fun `leap month recurrence keeps the slow path`() {
        val leap = ChineseCalendarSystem.monthOptions(4723).first { it.leap }
        val date = CalendarDate(4723, leap.month, 1, leapMonth = true)

        val recurrence = ChineseCalendarSystem.recurrenceDate(date, 4724)

        assertThat(recurrence.year).isEqualTo(4724)
        assertThat(recurrence.month).isEqualTo(leap.month)
    }
}
