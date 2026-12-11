package io.github.swopnil.birthmark.core.calendar

import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import org.junit.Test

class NewCalendarSystemsTest {
    @Test
    fun `chinese known date converts both ways`() {
        val calendar = ChineseCalendarSystem
        val date = CalendarDate(4724, 10, 16)
        val gregorian = LocalDate.of(2026, 11, 24)
        assertThat(calendar.toGregorian(date)).isEqualTo(gregorian)
        assertThat(calendar.fromGregorian(gregorian)).isEqualTo(date)
    }

    @Test
    fun `chinese leap month round trips`() {
        val calendar = ChineseCalendarSystem
        val leap = calendar.monthOptions(4723).firstOrNull { it.leap }
        assertThat(leap).isNotNull()
        val date = CalendarDate(4723, leap!!.month, 1, leapMonth = true)
        assertThat(calendar.fromGregorian(calendar.toGregorian(date))).isEqualTo(date)
    }

    @Test
    fun `hijri known date converts both ways`() {
        val calendar = HijriCalendarSystem
        val date = CalendarDate(1448, 6, 14)
        val gregorian = LocalDate.of(2026, 11, 24)
        assertThat(calendar.toGregorian(date)).isEqualTo(gregorian)
        assertThat(calendar.fromGregorian(gregorian)).isEqualTo(date)
    }

    @Test
    fun `hindu known date converts both ways`() {
        val calendar = HinduCalendarSystem
        val date = CalendarDate(2083, 8, 15)
        val gregorian = LocalDate.of(2026, 11, 24)
        assertThat(calendar.toGregorian(date)).isEqualTo(gregorian)
        assertThat(calendar.fromGregorian(gregorian)).isEqualTo(date)
    }

    @Test
    fun `hindu leap month round trips`() {
        val calendar = HinduCalendarSystem
        val leap = calendar.monthOptions(2083).firstOrNull { it.leap }
        assertThat(leap).isNotNull()
        val date = CalendarDate(2083, leap!!.month, 1, leapMonth = true)
        assertThat(calendar.fromGregorian(calendar.toGregorian(date))).isEqualTo(date)
    }

    @Test
    fun `bengali known dates convert both ways`() {
        val calendar = BengaliCalendarSystem
        assertThat(calendar.toGregorian(CalendarDate(1431, 1, 1)))
            .isEqualTo(LocalDate.of(2024, 4, 14))
        assertThat(calendar.fromGregorian(LocalDate.of(2026, 11, 24)))
            .isEqualTo(CalendarDate(1433, 8, 9))
    }

    @Test
    fun `persian known date converts both ways`() {
        val calendar = PersianCalendarSystem
        val date = CalendarDate(1405, 9, 3)
        val gregorian = LocalDate.of(2026, 11, 24)
        assertThat(calendar.toGregorian(date)).isEqualTo(gregorian)
        assertThat(calendar.fromGregorian(gregorian)).isEqualTo(date)
    }

    @Test
    fun `bengali month lengths follow leap years`() {
        val calendar = BengaliCalendarSystem

        assertThat(calendar.daysInMonth(1430, 11)).isEqualTo(30)
        assertThat(calendar.daysInMonth(1431, 11)).isEqualTo(29)
        repeat(3) {
            assertThat(calendar.daysInMonth(1430, 11)).isEqualTo(30)
        }
    }

    @Test
    fun `calendar registry exposes the new calendars`() {
        assertThat(CalendarSystems.byId("chinese_lunisolar")).isEqualTo(ChineseCalendarSystem)
        assertThat(CalendarSystems.byId("islamic_hijri")).isEqualTo(HijriCalendarSystem)
        assertThat(CalendarSystems.byId("hindu_lunisolar")).isEqualTo(HinduCalendarSystem)
        assertThat(CalendarSystems.byId("bengali")).isEqualTo(BengaliCalendarSystem)
        assertThat(CalendarSystems.byId("persian_solar")).isEqualTo(PersianCalendarSystem)
    }
    @Test
    fun `new calendars round trip a full sample year`() {
        val samples = listOf(
            ChineseCalendarSystem to 4724,
            HinduCalendarSystem to 2083,
            HijriCalendarSystem to 1448,
            BengaliCalendarSystem to 1433,
            PersianCalendarSystem to 1405,
        )
        samples.forEach { (calendar, year) ->
            calendar.monthOptions(year).forEach { month ->
                val days = calendar.validDaysInMonth(year, month.month, month.leap)
                for (day in days) {
                    val date = CalendarDate(year, month.month, day, month.leap)
                    val gregorian = calendar.toGregorian(date)
                    assertThat(calendar.fromGregorian(gregorian))
                        .isEqualTo(date)
                }
            }
        }
    }

}
