package io.github.swopnil.birthmark.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

internal const val DEFAULT_REMINDERS_JSON = """[{"daysBefore":0,"hour":9,"minute":0}]"""

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val birthdayYear: Int?,
    val birthdayMonth: Int?,
    val birthdayDay: Int?,
    val birthdayLeapMonth: Boolean = false,
    val birthdayLeapDay: Boolean = false,
    val birthYearKnown: Boolean = true,
    val calendarId: String,
    val relationship: String,
    val tagsJson: String = "[]",
    val notes: String,
    val remindMe: Boolean,
    val additionalEventsJson: String = "[]",
    val remindersJson: String = DEFAULT_REMINDERS_JSON,
    val contactId: Long? = null,
    val contactLookupKey: String? = null,
    val createdAtEpochMillis: Long,
    val deletedAtEpochMillis: Long? = null,
)
