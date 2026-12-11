package io.github.swopnil.birthmark.feature.editor

import io.github.swopnil.birthmark.core.calendar.CalendarDate
import io.github.swopnil.birthmark.core.calendar.CalendarSystem
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.PersonEvent
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.ui.format.DateFormatters
import java.util.UUID

const val EDITOR_NAME_ERROR = "Add a name first"
const val EDITOR_DATE_ERROR = "That date does not exist in this calendar"
const val EDITOR_TITLE_ERROR = "Add a name for this event"
const val EDITOR_SAVE_ERROR = "Could not save. Please try again."

interface EditorFormState {
    val activeCalendarIds: Set<String>
    val calendarId: String
    val date: CalendarDate
    val yearKnown: Boolean
    val remindMe: Boolean
    val isSaving: Boolean
    val error: String?
    val selectedCalendar: CalendarSystem
        get() = CalendarSystems.byId(calendarId) ?: CalendarSystems.default
}

object EditorDate {
    fun convert(date: CalendarDate, fromCalendarId: String, toCalendarId: String): CalendarDate {
        if (fromCalendarId == toCalendarId) return date
        val previous = CalendarSystems.byId(fromCalendarId) ?: return date
        val next = CalendarSystems.byId(toCalendarId) ?: return date
        return runCatching {
            next.fromGregorian(previous.toGregorian(date))
        }.getOrElse {
            runCatching { next.today() }.getOrDefault(date)
        }
    }

    fun label(
        date: CalendarDate,
        calendar: CalendarSystem,
        yearKnown: Boolean,
        formatters: DateFormatters,
        gregorianWithoutYearUsesShortDate: Boolean,
    ): String {
        val isGregorian = calendar.id == CalendarSystems.gregorian.id
        return when {
            !yearKnown && isGregorian && gregorianWithoutYearUsesShortDate ->
                calendar.toGregorian(date).format(formatters.short)

            !yearKnown ->
                "${date.day} ${calendar.monthLabel(date)}"

            isGregorian ->
                calendar.toGregorian(date).format(formatters.full)

            else ->
                "${date.day} ${calendar.monthLabel(date)} ${date.year} ${calendar.shortLabel}"
        }
    }
}

data class EditorEventDraft(
    val id: String? = null,
    val type: EventType,
    val title: String,
    val partnerName: String,
    val date: CalendarDate,
    val calendarId: String,
    val yearKnown: Boolean,
    val remindMe: Boolean,
) {
    fun toEvent(): PersonEvent = PersonEvent(
        id = id ?: UUID.randomUUID().toString(),
        type = type,
        title = title.trim(),
        partnerName = if (type == EventType.ANNIVERSARY) partnerName.trim() else "",
        date = date,
        calendarId = calendarId,
        yearKnown = yearKnown,
        remindMe = remindMe,
    )
}

/**
 * Shared validation for both editor flows. Returns the first human-readable
 * error, or null when the form can be saved.
 */
fun validateEditorForm(
    calendar: CalendarSystem,
    date: CalendarDate,
    type: EventType?,
    title: String,
    name: String? = null,
): String? = when {
    name != null && name.isBlank() -> EDITOR_NAME_ERROR
    !calendar.isValid(date) -> EDITOR_DATE_ERROR
    type == EventType.OTHER && title.isBlank() -> EDITOR_TITLE_ERROR
    else -> null
}

fun normalizeReminders(reminders: List<PersonReminder>): List<PersonReminder> =
    reminders
        .filter(PersonReminder::isValid)
        .distinctBy { Triple(it.daysBefore, it.hour, it.minute) }
        .sortedWith(compareBy({ it.daysBefore }, { it.hour }, { it.minute }))
