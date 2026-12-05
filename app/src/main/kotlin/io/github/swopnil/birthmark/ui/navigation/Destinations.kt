package io.github.swopnil.birthmark.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data class AddEventRoute(val personId: Long? = null)

@Serializable
data class PersonDetailRoute(val personId: Long)

@Serializable
data class PersonEventRoute(
    val personId: Long,
    val eventId: String? = null,
)

@Serializable
data object ColorSchemeRoute

@Serializable
data object TrashRoute

enum class TopLevelDestination(
    val label: String,
    val icon: ImageVector,
) {
    Today(
        label = "Today",
        icon = Icons.Rounded.WbSunny,
    ),
    Calendar(
        label = "Calendar",
        icon = Icons.Rounded.CalendarMonth,
    ),
    People(
        label = "People",
        icon = Icons.Rounded.People,
    ),
    Settings(
        label = "Settings",
        icon = Icons.Rounded.Settings,
    ),
}
