package io.github.swopnil.birthmark.core.model

enum class EventType(
    val label: String,
    val shortLabel: String,
) {
    ANNIVERSARY("Anniversary", "Anniv."),
    NAMEDAY("Name day", "Name day"),
    MEMORIAL("Memorial", "Memorial"),
    OTHER("Other event", "Other"),
    ;

    companion object {
        fun fromStorage(value: String): EventType =
            entries.firstOrNull { it.name == value } ?: OTHER
    }
}
