package io.github.swopnil.birthmark.widget

import android.content.Context
import io.github.swopnil.birthmark.R
import io.github.swopnil.birthmark.core.data.UserSettings
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.core.model.eventOccurrences
import io.github.swopnil.birthmark.ui.components.initials
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal data class WidgetEntry(
    val personId: Long,
    val name: String,
    val initials: String,
    val subtitle: String,
    val countdown: String,
    val date: String,
)

internal data class WidgetStrings(
    val title: String,
    val seeAll: String,
    val emptyTitle: String,
    val emptyBody: String,
)

internal fun widgetStrings(context: Context): WidgetStrings = WidgetStrings(
    title = context.getString(R.string.widget_next_up_title),
    seeAll = context.getString(R.string.widget_next_up_see_all),
    emptyTitle = context.getString(R.string.widget_next_up_empty_title),
    emptyBody = context.getString(R.string.widget_next_up_empty_body),
)

internal fun buildWidgetEntries(
    context: Context,
    people: List<Person>,
    settings: UserSettings,
    today: LocalDate,
    limit: Int,
): List<WidgetEntry> {
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d", context.resources.configuration.locales[0])
    return nextWidgetOccurrences(people, settings, today, limit)
        .map { occurrence ->
            val name = occurrence.person.name.trim()
            WidgetEntry(
                personId = occurrence.person.id,
                name = name,
                initials = name.initials(),
                subtitle = when {
                    occurrence.isBirthday && occurrence.next.age != null ->
                        context.getString(R.string.widget_birthday_turns, occurrence.next.age)

                    occurrence.isBirthday -> context.getString(R.string.widget_birthday)
                    else -> occurrence.title
                },
                countdown = when (occurrence.next.daysUntil) {
                    0L -> context.getString(R.string.widget_today)
                    1L -> context.getString(R.string.widget_tomorrow)
                    else -> context.getString(R.string.widget_in_days, occurrence.next.daysUntil)
                },
                date = occurrence.next.date.format(dateFormatter),
            )
        }
}

internal fun nextWidgetOccurrences(
    people: List<Person>,
    settings: UserSettings,
    today: LocalDate,
    limit: Int,
): List<PersonEventOccurrence> = people.asSequence()
    .flatMap { person -> person.eventOccurrences(today, settings.eventScope).asSequence() }
    .filter { occurrence -> occurrence.next.daysUntil >= 0L }
    .sortedWith(
        compareBy(
            { occurrence -> occurrence.next.daysUntil },
            { occurrence -> occurrence.displayName },
        ),
    )
    .distinctBy { occurrence -> occurrence.person.id }
    .take(limit)
    .toList()
