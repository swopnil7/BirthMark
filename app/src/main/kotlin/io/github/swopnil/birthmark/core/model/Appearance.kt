package io.github.swopnil.birthmark.core.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

const val DEFAULT_COLOR_SCHEME_ID = "birthmark"

enum class AppearanceMode(
    val id: String,
    val label: String,
) {
    System(id = "system", label = "System"),
    Light(id = "light", label = "Light"),
    Dark(id = "dark", label = "Dark");

    companion object {
        fun fromId(id: String?): AppearanceMode =
            entries.firstOrNull { it.id == id } ?: System
    }
}

enum class DateFormatStyle(
    val id: String,
    val label: String,
    val fullPattern: String,
    val shortPattern: String,
    val weekdayPattern: String,
    val fullWithWeekdayPattern: String,
) {
    DayMonthYear(
        id = "day_month_year",
        label = "Day month year",
        fullPattern = "d MMMM yyyy",
        shortPattern = "d MMM",
        weekdayPattern = "EEEE, d MMMM",
        fullWithWeekdayPattern = "EEEE, d MMMM yyyy",
    ),
    MonthDayYear(
        id = "month_day_year",
        label = "Month day, year",
        fullPattern = "MMMM d, yyyy",
        shortPattern = "MMM d",
        weekdayPattern = "EEEE, MMMM d",
        fullWithWeekdayPattern = "EEEE, MMMM d, yyyy",
    ),
    Iso(
        id = "iso",
        label = "ISO 8601",
        fullPattern = "yyyy-MM-dd",
        shortPattern = "MM-dd",
        weekdayPattern = "EEEE, yyyy-MM-dd",
        fullWithWeekdayPattern = "EEEE, yyyy-MM-dd",
    ),
    Numeric(
        id = "numeric",
        label = "Numbers only",
        fullPattern = "dd/MM/yyyy",
        shortPattern = "dd/MM",
        weekdayPattern = "EEEE, dd/MM/yyyy",
        fullWithWeekdayPattern = "EEEE, dd/MM/yyyy",
    );

    fun fullFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(fullPattern, locale)

    fun shortFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(shortPattern, locale)

    fun weekdayFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(weekdayPattern, locale)

    fun fullWithWeekdayFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(fullWithWeekdayPattern, locale)

    fun sample(locale: Locale): String =
        SAMPLE_DATE.format(fullFormatter(locale))

    companion object {
        private val SAMPLE_DATE: LocalDate = LocalDate.of(2026, 11, 18)

        fun fromId(id: String?): DateFormatStyle =
            entries.firstOrNull { it.id == id } ?: DayMonthYear
    }
}
