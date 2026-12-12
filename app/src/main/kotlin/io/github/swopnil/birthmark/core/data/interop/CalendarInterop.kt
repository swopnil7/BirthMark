package io.github.swopnil.birthmark.core.data.interop

import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.Person
import io.github.swopnil.birthmark.core.model.PersonEvent
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.eventOccurrences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CalendarImportResult(
    val found: Int,
    val imported: Int,
    val skipped: Int,
)

/** One parsed calendar entry from an ICS or CSV file, in Gregorian terms. */
internal data class ParsedCalendarEntry(
    val name: String,
    val date: LocalDate,
    val yearKnown: Boolean,
    val isBirthday: Boolean,
    val eventType: EventType = EventType.OTHER,
    val eventTitle: String = "",
)

/**
 * Builds an iCalendar document with one yearly-recurring event per upcoming
 * occurrence. Non-Gregorian birthdays are exported at their next Gregorian
 * date (the original calendar date is kept in the description); the yearly
 * rule therefore tracks the Gregorian anniversary for those.
 */
internal fun buildIcs(
    people: List<Person>,
    today: LocalDate = LocalDate.now(),
    now: Instant = Instant.now(),
): String {
    val dateFormat = DateTimeFormatter.BASIC_ISO_DATE
    val stampFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.US)
        .withZone(ZoneOffset.UTC)
    val occurrences = people
        .flatMap { person -> person.eventOccurrences(today, EventScope.ALL_EVENTS) }
        .sortedWith(compareBy({ it.next.date }, { it.displayName.lowercase() }))

    return buildString {
        appendLine("BEGIN:VCALENDAR")
        appendLine("VERSION:2.0")
        appendLine("PRODID:-//BirthMark//EN")
        appendLine("CALSCALE:GREGORIAN")
        appendLine("METHOD:PUBLISH")
        appendLine("X-WR-CALNAME:BirthMark")
        occurrences.forEach { occurrence ->
            val summary = if (occurrence.isBirthday) {
                "${occurrence.person.name}'s birthday"
            } else {
                "${occurrence.displayName} — ${occurrence.title}"
            }
            val uid = if (occurrence.isBirthday) {
                "birthday-${occurrence.person.id}@birthmark"
            } else {
                "event-${occurrence.person.id}-${occurrence.event?.id}@birthmark"
            }
            val description = buildString {
                append("BirthMark · ${occurrence.calendarId} ${occurrence.calendarDate}")
                occurrence.ageLabel()?.let { append(" · $it") }
            }
            appendLine("BEGIN:VEVENT")
            appendLine("UID:$uid")
            appendLine("DTSTAMP:${stampFormat.format(now)}")
            appendLine("DTSTART;VALUE=DATE:${occurrence.next.date.format(dateFormat)}")
            appendLine("RRULE:FREQ=YEARLY")
            appendLine("SUMMARY:${escapeIcsText(summary)}")
            appendLine("DESCRIPTION:${escapeIcsText(description)}")
            appendLine("END:VEVENT")
        }
        appendLine("END:VCALENDAR")
    }.let { raw -> raw.replace("\r\n", "\n").split("\n").joinToString("\r\n") { foldIcsLine(it) } } +
        "\r\n"
}

private fun escapeIcsText(value: String): String = value
    .replace("\\", "\\\\")
    .replace("\n", "\\n")
    .replace(",", "\\,")
    .replace(";", "\\;")

private fun unescapeIcsText(value: String): String = value
    .replace("\\n", "\n")
    .replace("\\,", ",")
    .replace("\\;", ";")
    .replace("\\\\", "\\")

/** Splits long content lines at 75 chars with a leading-space continuation. */
private fun foldIcsLine(line: String): String {
    if (line.length <= 75) return line
    val folded = StringBuilder()
    var rest = line
    while (rest.length > 75) {
        folded.append(rest.substring(0, 75)).append("\r\n ")
        rest = rest.substring(75)
    }
    folded.append(rest)
    return folded.toString()
}

internal fun parseIcs(text: String): List<ParsedCalendarEntry> {
    val lines = unfoldIcsLines(text)
    val entries = mutableListOf<ParsedCalendarEntry>()
    var current: MutableMap<String, String>? = null

    fun flush(props: Map<String, String>) {
        val date = props["DTSTART"]?.let(::parseIcsDate) ?: return
        val summary = props["SUMMARY"].orEmpty().trim()
        val attendeeName = props["ATTENDEE_CN"].orEmpty().trim()
        val nameAndEvent = inferNameAndEvent(summary, attendeeName)
        val name = nameAndEvent.first
        if (name.isBlank()) return
        entries += ParsedCalendarEntry(
            name = name,
            date = date.first,
            yearKnown = date.second,
            isBirthday = nameAndEvent.second.isBirthday,
            eventType = nameAndEvent.second.eventType,
            eventTitle = nameAndEvent.second.eventTitle,
        )
    }

    for (line in lines) {
        when {
            line == "BEGIN:VEVENT" -> current = mutableMapOf()
            line == "END:VEVENT" -> {
                current?.let(::flush)
                current = null
            }

            current != null -> {
                val props = current
                val separator = line.indexOf(':')
                if (separator <= 0) continue
                val rawName = line.substring(0, separator)
                val name = rawName.substringBefore(';').uppercase()
                val param = rawName.substringAfter(';', "")
                val value = line.substring(separator + 1).trim()
                val key = if (name == "ATTENDEE" && param.contains("CN=", ignoreCase = true)) {
                    "ATTENDEE_CN"
                } else {
                    name
                }
                props[key] = if (key == "SUMMARY") unescapeIcsText(value) else value
            }
        }
    }
    return entries
}

private fun unfoldIcsLines(text: String): List<String> {
    val unfolded = mutableListOf<String>()
    text.split("\r\n", "\n", "\r").forEach { line ->
        if ((line.startsWith(" ") || line.startsWith("\t")) && unfolded.isNotEmpty()) {
            unfolded[unfolded.lastIndex] += line.drop(1)
        } else {
            unfolded += line
        }
    }
    return unfolded.filter { it.isNotBlank() }
}

private fun parseIcsDate(value: String): Pair<LocalDate, Boolean>? {
    val datePart = value.trim().substringBefore('T')
    val parsed = when {
        datePart.length == 8 && datePart.all { it.isDigit() } ->
            runCatching { LocalDate.parse(datePart, DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull()

        else -> runCatching { LocalDate.parse(datePart) }.getOrNull()
    } ?: return null
    return normalizeYear(parsed)
}

internal fun parseCsv(text: String): List<ParsedCalendarEntry> {
    val rows = splitCsvRows(text)
    if (rows.isEmpty()) return emptyList()

    val header = rows.first()
    val headerIndex = header.indices.firstOrNull { index ->
        header[index].trim().lowercase() in NAME_HEADERS
    }
    val dateHeaderIndex = header.indices.firstOrNull { index ->
        header[index].trim().lowercase() in DATE_HEADERS
    }
    val hasHeader = headerIndex != null && dateHeaderIndex != null
    val nameColumn = headerIndex ?: 0
    val dateColumn = dateHeaderIndex ?: 1
    val eventColumn = header.indices.firstOrNull { index ->
        header[index].trim().lowercase() in EVENT_HEADERS && index != indexOfDateColumn(header)
    } ?: 2

    return rows.drop(if (hasHeader) 1 else 0).mapNotNull { row ->
        val name = row.getOrNull(nameColumn)?.trim().orEmpty()
        val rawDate = row.getOrNull(dateColumn)?.trim().orEmpty()
        if (name.isBlank() || rawDate.isBlank()) return@mapNotNull null
        val (date, yearKnown) = parseImportDate(rawDate) ?: return@mapNotNull null
        val eventText = row.getOrNull(eventColumn)?.trim().orEmpty()
        val inferred = if (eventText.isBlank()) {
            InferredEvent(isBirthday = true, eventType = EventType.OTHER, eventTitle = "")
        } else {
            inferEventText(eventText)
        }
        ParsedCalendarEntry(
            name = name,
            date = date,
            yearKnown = yearKnown,
            isBirthday = inferred.isBirthday,
            eventType = inferred.eventType,
            eventTitle = inferred.eventTitle,
        )
    }
}

private fun indexOfDateColumn(header: List<String>): Int =
    header.indices.firstOrNull { header[it].trim().lowercase() in DATE_HEADERS } ?: 1

private val NAME_HEADERS = setOf("name", "person", "full name", "contact", "contact name")
private val DATE_HEADERS = setOf("date", "birthday", "birth date", "date of birth", "dob", "born")
private val EVENT_HEADERS = setOf("event", "event type", "type", "title", "occasion", "kind")

internal fun splitCsvRows(text: String): List<List<String>> {
    val delimiter = detectCsvDelimiter(text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty())
    val rows = mutableListOf<MutableList<String>>()
    var row = mutableListOf<String>()
    var field = StringBuilder()
    var quoted = false
    var index = 0

    fun endField() {
        row += field.toString()
        field = StringBuilder()
    }

    fun endRow() {
        endField()
        rows += row
        row = mutableListOf()
    }

    while (index < text.length) {
        val char = text[index]
        when {
            quoted && char == '"' && text.getOrNull(index + 1) == '"' -> {
                field.append('"')
                index++
            }

            char == '"' -> quoted = !quoted
            !quoted && char == delimiter -> endField()
            !quoted && char == '\n' -> endRow()
            !quoted && char == '\r' -> Unit
            else -> field.append(char)
        }
        index++
    }
    if (field.isNotEmpty() || row.isNotEmpty()) endRow()
    return rows.filter { fields -> fields.any { it.isNotBlank() } }
}

private fun detectCsvDelimiter(line: String): Char {
    val candidates = listOf(',', ';', '\t')
    return candidates.maxByOrNull { candidate -> line.count { it == candidate } } ?: ','
}

/** Day/month disambiguation: explicit overflow wins, otherwise day-first. */
internal fun parseImportDate(raw: String): Pair<LocalDate, Boolean>? {
    val value = raw.trim().trim('"')
    if (value.isBlank()) return null

    val iso = runCatching { LocalDate.parse(value) }.getOrNull()
    if (iso != null) return normalizeYear(iso)

    if (value.length == 8 && value.all { it.isDigit() }) {
        runCatching { LocalDate.parse(value, DateTimeFormatter.BASIC_ISO_DATE) }
            .getOrNull()?.let { return normalizeYear(it) }
    }

    val numeric = value.split('/', '-', '.', ' ')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (numeric.size == 3 && numeric.all { part -> part.all { it.isDigit() } }) {
        val (a, b, yearPart) = numeric
        val yearFirst = a.length == 4
        val year = (if (yearFirst) a else yearPart).toInt()
        val first = (if (yearFirst) b else a).toInt()
        val second = (if (yearFirst) numeric[2] else b).toInt()
        val (month, day) = when {
            first > 12 && second <= 12 -> second to first
            second > 12 && first <= 12 -> first to second
            else -> second to first
        }
        val fullYear = if (year < 100) 2000 + year else year
        runCatching { LocalDate.of(fullYear, month, day) }.getOrNull()?.let { return normalizeYear(it) }
    }

    val namedFormats = listOf(
        "d MMM yyyy",
        "d MMMM yyyy",
        "MMM d yyyy",
        "MMMM d yyyy",
        "d MMM, yyyy",
        "MMM d, yyyy",
    )
    val cleaned = value.replace(",", " ")
    namedFormats.forEach { pattern ->
        runCatching {
            LocalDate.parse(
                cleaned,
                DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH),
            )
        }.getOrNull()?.let { return normalizeYear(it) }
    }
    return null
}

private fun normalizeYear(date: LocalDate): Pair<LocalDate, Boolean> =
    if (date.year == 1900 || date.year == 0) {
        date.withYear(2000) to false
    } else {
        date to true
    }

private data class InferredEvent(
    val isBirthday: Boolean,
    val eventType: EventType,
    val eventTitle: String,
)

private fun inferEventText(text: String): InferredEvent {
    val value = text.trim()
    val lower = value.lowercase()
    return when {
        lower.contains("birthday") -> InferredEvent(true, EventType.OTHER, "")
        lower.contains("anniversary") -> InferredEvent(
            isBirthday = false,
            eventType = EventType.ANNIVERSARY,
            eventTitle = value,
        )

        lower.contains("memorial") -> InferredEvent(
            isBirthday = false,
            eventType = EventType.MEMORIAL,
            eventTitle = value,
        )

        lower.contains("name day") || lower.contains("nameday") -> InferredEvent(
            isBirthday = false,
            eventType = EventType.NAMEDAY,
            eventTitle = value,
        )

        else -> InferredEvent(
            isBirthday = false,
            eventType = EventType.OTHER,
            eventTitle = value,
        )
    }
}

private fun inferNameAndEvent(
    summary: String,
    attendeeName: String,
): Pair<String, InferredEvent> {
    val clean = summary.trim()
    if (clean.isBlank()) {
        return attendeeName to InferredEvent(true, EventType.OTHER, "")
    }

    val lower = clean.lowercase()
    val birthdaySuffixes = listOf("'s birthday", "’s birthday", " birthday")
    birthdaySuffixes.firstOrNull { lower.endsWith(it) }?.let { suffix ->
        val name = clean.dropLast(suffix.length).trim().trimEnd('—', '–', '-').trim()
        return name to InferredEvent(true, EventType.OTHER, "")
    }
    listOf("birthday:", "birthday -", "birthday —", "birthday –").forEach { prefix ->
        if (lower.startsWith(prefix)) {
            return clean.drop(prefix.length).trim() to
                InferredEvent(true, EventType.OTHER, "")
        }
    }

    val separator = listOf(" — ", " – ", " - ").firstOrNull { clean.contains(it) }
    if (separator != null) {
        val name = clean.substringBefore(separator).trim()
        val eventText = clean.substringAfter(separator).trim()
        val inferred = inferEventText(eventText)
        if (name.isNotBlank()) {
            return name to inferred.copy(
                eventTitle = inferred.eventTitle.ifBlank { eventText },
            )
        }
    }

    if (lower == "birthday") {
        return attendeeName to InferredEvent(true, EventType.OTHER, "")
    }
    return clean to inferEventText(clean).let { inferred ->
        if (inferred.isBirthday) inferred else inferred.copy(eventTitle = clean)
    }
}

/**
 * Imports ICS/CSV calendar entries, grouping rows for the same person and
 * skipping entries that already exist.
 */
class CalendarImporter(
    private val people: PersonRepository,
    private val settings: SettingsRepository,
) {
    suspend fun importCalendar(raw: String): CalendarImportResult =
        withContext(Dispatchers.Default) {
            val entries = if (raw.contains("BEGIN:VCALENDAR", ignoreCase = true) ||
                raw.contains("BEGIN:VEVENT", ignoreCase = true)
            ) {
                parseIcs(raw)
            } else {
                parseCsv(raw)
            }
            if (entries.isEmpty()) return@withContext CalendarImportResult(0, 0, 0)

            val defaultTime = settings.current().defaultReminderTime
            val existing = people.getAll()
            val existingBirthdayKeys = existing.mapNotNull { person ->
                val birthday = person.birthday ?: return@mapNotNull null
                val gregorian = runCatching {
                    (CalendarSystems.byId(person.calendarId) ?: CalendarSystems.default)
                        .toGregorian(birthday)
                }.getOrNull() ?: return@mapNotNull null
                "${person.name.trim().lowercase()}|$gregorian"
            }.toMutableSet()
            val existingEventKeys = existing.flatMap { person ->
                person.events.map { event ->
                    val gregorian = runCatching {
                        (CalendarSystems.byId(event.calendarId) ?: CalendarSystems.default)
                            .toGregorian(event.date)
                    }.getOrNull()
                    "${person.name.trim().lowercase()}|$gregorian|${event.title.trim().lowercase()}"
                }
            }.toMutableSet()

            val grouped = LinkedHashMap<String, MutableList<ParsedCalendarEntry>>()
            entries.forEach { entry ->
                grouped.getOrPut(entry.name.trim().lowercase()) { mutableListOf() } += entry
            }

            val gregorian = CalendarSystems.gregorian
            val toInsert = mutableListOf<Person>()
            var skipped = 0

            grouped.values.forEach { group ->
                val first = group.first()
                val birthdayEntry = group.firstOrNull { it.isBirthday }
                val eventEntries = group.filterNot { it.isBirthday }
                    .distinctBy { entry ->
                        "${entry.date}|${entry.eventType}|${entry.eventTitle.trim().lowercase()}"
                    }

                var birthday: io.github.swopnil.birthmark.core.calendar.CalendarDate? = null
                var yearKnown = true
                if (birthdayEntry != null) {
                    val birthdayKey = "${first.name.trim().lowercase()}|${birthdayEntry.date}"
                    if (birthdayKey in existingBirthdayKeys) {
                        skipped++
                        return@forEach
                    }
                    existingBirthdayKeys += birthdayKey
                    birthday = gregorian.fromGregorian(birthdayEntry.date)
                    yearKnown = birthdayEntry.yearKnown
                }

                val newEvents = eventEntries.mapNotNull { entry ->
                    val key = "${first.name.trim().lowercase()}|${entry.date}|" +
                        entry.eventTitle.trim().lowercase()
                    if (key in existingEventKeys) {
                        skipped++
                        null
                    } else {
                        existingEventKeys += key
                        PersonEvent(
                            type = entry.eventType,
                            title = entry.eventTitle.trim(),
                            date = gregorian.fromGregorian(entry.date),
                            calendarId = gregorian.id,
                            yearKnown = entry.yearKnown,
                        )
                    }
                }

                if (birthday == null && newEvents.isEmpty()) {
                    skipped++
                    return@forEach
                }

                toInsert += Person(
                    name = first.name.trim(),
                    birthday = birthday,
                    yearKnown = yearKnown,
                    calendarId = gregorian.id,
                    remindMe = true,
                    reminders = listOf(
                        PersonReminder(hour = defaultTime.hour, minute = defaultTime.minute),
                    ),
                    events = newEvents,
                )
            }

            people.addAll(toInsert)
            CalendarImportResult(
                found = entries.size,
                imported = toInsert.size,
                skipped = skipped,
            )
        }

    suspend fun exportIcs(): String = withContext(Dispatchers.Default) {
        buildIcs(people.getAll())
    }
}
