package io.github.swopnil.birthmark.core.model

import java.time.LocalDate

object BirthdayRecurrence {
    fun next(person: Person, today: LocalDate = LocalDate.now()): NextBirthday? =
        person.birthday?.let { birthday ->
            EventRecurrence.next(
                date = birthday,
                calendarId = person.calendarId,
                yearKnown = person.yearKnown,
                today = today,
            )
        }
}
