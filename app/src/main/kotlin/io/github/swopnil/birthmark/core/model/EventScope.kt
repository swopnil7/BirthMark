package io.github.swopnil.birthmark.core.model

enum class EventScope(
    val label: String,
    val description: String,
) {
    BIRTHDAYS_ONLY(
        label = "Birthdays only",
        description = "Anniversaries and other dates stay hidden",
    ),
    ALL_EVENTS(
        label = "All events",
        description = "Show birthdays, anniversaries, name days, and more",
    ),
    ;

    val includesOtherEvents: Boolean
        get() = this == ALL_EVENTS

    companion object {
        fun fromStorage(value: String?): EventScope =
            entries.firstOrNull { it.name == value } ?: BIRTHDAYS_ONLY
    }
}

fun EventScope.includes(event: PersonEvent?): Boolean =
    includesOtherEvents || event == null
