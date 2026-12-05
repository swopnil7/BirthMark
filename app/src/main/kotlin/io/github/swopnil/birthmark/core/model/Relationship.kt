package io.github.swopnil.birthmark.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class Relationship(val label: String) {
    FAMILY("Family"),
    FRIEND("Friend"),
    WORK("Work"),
    OTHER("Other"),
    ;

    companion object {
        fun fromStorage(value: String): Relationship =
            entries.firstOrNull { it.name == value } ?: OTHER
    }
}
