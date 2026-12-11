package io.github.swopnil.birthmark.core.model

import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.calendar.CalendarSystem
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object EventRecurrence {
    fun next(
        person: Person,
        event: PersonEvent,
        today: LocalDate = LocalDate.now(),
    ): NextBirthday = next(event.date, event.calendarId, event.yearKnown, today)

    fun next(
        date: CalendarDate,
        calendarId: String,
        yearKnown: Boolean,
        today: LocalDate = LocalDate.now(),
    ): NextBirthday {
        val calendar = CalendarSystems.byId(calendarId) ?: CalendarSystems.default
        val todayInCalendar = calendar.fromGregorian(today)

        var year = todayInCalendar.year
        var calendarDate = anniversaryInYear(calendar, date, year)
        var adDate = calendar.toGregorian(calendarDate)

        if (adDate.isBefore(today)) {
            year += 1
            calendarDate = anniversaryInYear(calendar, date, year)
            adDate = calendar.toGregorian(calendarDate)
        }

        return NextBirthday(
            date = adDate,
            calendarDate = calendarDate,
            daysUntil = ChronoUnit.DAYS.between(today, adDate),
            age = if (yearKnown) {
                adDate.year - calendar.toGregorian(date).year
            } else {
                null
            },
        )
    }

    private fun anniversaryInYear(
        calendar: CalendarSystem,
        date: CalendarDate,
        year: Int,
    ): CalendarDate = calendar.recurrenceDate(date, year)
}
