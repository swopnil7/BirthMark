package io.github.swopnil.birthmark.core.data.contacts

import java.time.LocalDate
import java.time.MonthDay

data class ContactBirthday(
    val month: Int,
    val day: Int,
    val year: Int? = null,
) {
    val yearKnown: Boolean get() = year != null

    fun toGregorianDate(): LocalDate? = runCatching {
        if (year != null) {
            LocalDate.of(year, month, day)
        } else {
            LocalDate.of(2000, month, day)
        }
    }.getOrNull()
}

object ContactBirthdayParser {
    private val pattern = Regex("""^(?:(\d{4})-)?(\d{1,2})-(\d{1,2})$""")

    fun parse(raw: String?): ContactBirthday? {
        val normalized = raw?.trim()?.removePrefix("--") ?: return null
        val match = pattern.matchEntire(normalized) ?: return null
        val year = match.groupValues[1].toIntOrNull()?.takeIf { it in 1..9999 }
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        val valid = if (year != null) {
            runCatching { LocalDate.of(year, month, day) }.isSuccess
        } else {
            runCatching { MonthDay.of(month, day) }.isSuccess
        }
        if (!valid) return null
        return ContactBirthday(month = month, day = day, year = year)
    }
}
