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
}
