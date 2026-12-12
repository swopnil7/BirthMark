package io.github.swopnil.birthmark.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.swopnil.birthmark.core.calendar.CalendarSystem
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.UserSettings
import io.github.swopnil.birthmark.ui.components.SectionLabel
import io.github.swopnil.birthmark.ui.components.SettingRow
import io.github.swopnil.birthmark.ui.components.SettingTone
import io.github.swopnil.birthmark.ui.components.SettingsBottomShape
import io.github.swopnil.birthmark.ui.components.SettingsCard
import io.github.swopnil.birthmark.ui.components.SettingsMiddleShape
import io.github.swopnil.birthmark.ui.components.SettingsSingleShape
import io.github.swopnil.birthmark.ui.components.SettingsTopShape

@Composable
internal fun AppearanceSettingsSection(
    settings: UserSettings,
    schemeLabel: String,
    onOpenTheme: () -> Unit,
    onOpenColorScheme: () -> Unit,
    onExpressiveMotionChange: (Boolean) -> Unit,
    onHighRefreshRateChange: (Boolean) -> Unit,
    onUseSystemFontChange: (Boolean) -> Unit,
    onWidgetTransparentChange: (Boolean) -> Unit,
) {
    SectionLabel("Appearance")
    SettingsCard {
        SettingRow(
            icon = Icons.Rounded.Contrast,
            title = "Theme",
            shape = SettingsTopShape,
            subtitle = settings.appearanceMode.label,
            tone = SettingTone.Primary,
            onClick = onOpenTheme,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.Palette,
            title = "Colour scheme",
            shape = SettingsMiddleShape,
            subtitle = if (
                settings.dynamicColor &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ) {
                "Following your wallpaper"
            } else {
                schemeLabel
            },
            tone = SettingTone.Secondary,
            onClick = onOpenColorScheme,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.Animation,
            title = "Expressive motion",
            shape = SettingsMiddleShape,
            subtitle = "Springier transitions and shapes",
            tone = SettingTone.Tertiary,
            trailing = {
                Switch(
                    checked = settings.expressiveMotion,
                    onCheckedChange = onExpressiveMotionChange,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.Speed,
            title = "High refresh rate",
            shape = SettingsMiddleShape,
            subtitle = "Keep the display at 120 Hz",
            tone = SettingTone.Primary,
            trailing = {
                Switch(
                    checked = settings.highRefreshRate,
                    onCheckedChange = onHighRefreshRateChange,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.TextFields,
            title = "System font",
            shape = SettingsMiddleShape,
            subtitle = "Use your device font instead of Google Sans",
            tone = SettingTone.Secondary,
            trailing = {
                Switch(
                    checked = settings.useSystemFont,
                    onCheckedChange = onUseSystemFontChange,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.Opacity,
            title = "Transparent widgets",
            shape = SettingsBottomShape,
            subtitle = "Remove the home-screen widget background",
            tone = SettingTone.Tertiary,
            trailing = {
                Switch(
                    checked = settings.widgetTransparent,
                    onCheckedChange = onWidgetTransparentChange,
                )
            },
        )
    }
}

@Composable
internal fun CalendarSettingsSection(
    activeCalendars: List<CalendarSystem>,
    defaultCalendar: CalendarSystem,
    dateFormatSample: String,
    onOpenActiveCalendars: () -> Unit,
    onOpenDefaultCalendar: () -> Unit,
    onOpenDateFormat: () -> Unit,
) {
    SectionLabel("Calendars")
    SettingsCard {
        SettingRow(
            icon = Icons.Rounded.CheckCircle,
            title = "Active calendars",
            shape = SettingsTopShape,
            subtitle = activeCalendars.joinToString(" and ") {
                CalendarSystems.shortLabel(it)
            },
            tone = SettingTone.Primary,
            onClick = onOpenActiveCalendars,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.CalendarMonth,
            title = "Default calendar",
            shape = SettingsMiddleShape,
            subtitle = "Used for new dates",
            tone = SettingTone.Secondary,
            onClick = onOpenDefaultCalendar,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = CalendarSystems.shortLabel(defaultCalendar),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
        SettingRow(
            icon = Icons.Rounded.TextFields,
            title = "Date format",
            shape = SettingsBottomShape,
            subtitle = dateFormatSample,
            tone = SettingTone.Tertiary,
            onClick = onOpenDateFormat,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
    }
}

@Composable
internal fun EventSettingsSection(
    birthdaysOnly: Boolean,
    onBirthdaysOnlyChange: (Boolean) -> Unit,
) {
    SectionLabel("Events")
    SettingsCard {
        SettingRow(
            icon = Icons.Rounded.Cake,
            title = "Birthdays only",
            shape = SettingsSingleShape,
            subtitle = "Hide anniversaries and other dates",
            tone = SettingTone.Primary,
            trailing = {
                Switch(
                    checked = birthdaysOnly,
                    onCheckedChange = onBirthdaysOnlyChange,
                )
            },
        )
    }
}

@Composable
internal fun ReminderSettingsSection(
    defaultReminderLabel: String,
    quietHoursEnabled: Boolean,
    onOpenDefaultReminder: () -> Unit,
    onQuietHoursChange: (Boolean) -> Unit,
) {
    SectionLabel("Reminders")
    SettingsCard {
        SettingRow(
            icon = Icons.Rounded.NotificationsActive,
            title = "Default reminder time",
            shape = SettingsTopShape,
            subtitle = "Starts new reminder schedules",
            tone = SettingTone.Primary,
            onClick = onOpenDefaultReminder,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = defaultReminderLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
        SettingRow(
            icon = Icons.Rounded.Bedtime,
            title = "Quiet hours",
            shape = SettingsBottomShape,
            subtitle = "Mute reminders overnight",
            tone = SettingTone.Secondary,
            trailing = {
                Switch(
                    checked = quietHoursEnabled,
                    onCheckedChange = onQuietHoursChange,
                )
            },
        )
    }
}

@Composable
internal fun DataSettingsSection(
    onExport: () -> Unit,
    onImport: () -> Unit,
    onImportContacts: () -> Unit,
    onOpenTrash: () -> Unit,
    onExportIcs: () -> Unit,
    onImportCalendar: () -> Unit,
    autoBackupFolderName: String?,
    autoBackupEnabled: Boolean,
    autoBackupLastRunLabel: String?,
    onChooseAutoBackupFolder: () -> Unit,
    onAutoBackupEnabledChange: (Boolean) -> Unit,
) {
    SectionLabel("Data")
    SettingsCard {
        SettingRow(
            icon = Icons.Rounded.FileDownload,
            title = "Export data",
            shape = SettingsTopShape,
            subtitle = "Save a backup as JSON",
            tone = SettingTone.Primary,
            onClick = onExport,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.CalendarMonth,
            title = "Export calendar (.ics)",
            shape = SettingsMiddleShape,
            subtitle = "Save all events for Google or Apple Calendar",
            tone = SettingTone.Secondary,
            onClick = onExportIcs,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.FileUpload,
            title = "Import data",
            shape = SettingsMiddleShape,
            subtitle = "Restore from a backup",
            tone = SettingTone.Secondary,
            onClick = onImport,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.CalendarMonth,
            title = "Import calendar or CSV",
            shape = SettingsMiddleShape,
            subtitle = "Add birthdays from an .ics or .csv file",
            tone = SettingTone.Primary,
            onClick = onImportCalendar,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.Contacts,
            title = "Import from contacts",
            shape = SettingsMiddleShape,
            subtitle = "Add people with birthdays from your address book",
            tone = SettingTone.Tertiary,
            onClick = onImportContacts,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.DeleteOutline,
            title = "Recently deleted",
            shape = SettingsMiddleShape,
            subtitle = "Restore people you removed",
            tone = SettingTone.Secondary,
            onClick = onOpenTrash,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.FolderOpen,
            title = "Auto-backup folder",
            shape = SettingsMiddleShape,
            subtitle = autoBackupFolderName ?: "Choose a folder",
            tone = SettingTone.Primary,
            onClick = onChooseAutoBackupFolder,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.Backup,
            title = "Auto-backup",
            shape = SettingsBottomShape,
            subtitle = when {
                autoBackupFolderName == null -> "Pick a folder first"
                autoBackupEnabled && autoBackupLastRunLabel != null ->
                    "Daily · last backup $autoBackupLastRunLabel"

                autoBackupEnabled -> "Backing up daily as JSON"
                else -> "Back up as JSON every day"
            },
            tone = SettingTone.Secondary,
            trailing = {
                Switch(
                    checked = autoBackupEnabled,
                    onCheckedChange = onAutoBackupEnabledChange,
                )
            },
        )
    }
}

@Composable
internal fun AboutSettingsSection(
    versionName: String,
    checking: Boolean,
    availableVersionName: String?,
    hasError: Boolean,
    onCheckForUpdates: () -> Unit,
    onOpenReleases: () -> Unit,
    onReplaySetup: () -> Unit,
    onOpenSource: () -> Unit,
) {
    SectionLabel("About")
    SettingsCard {
        SettingRow(
            icon = Icons.Rounded.SystemUpdate,
            title = "Check for updates",
            shape = SettingsTopShape,
            subtitle = when {
                checking -> "Checking for updates…"
                availableVersionName != null ->
                    "Version $availableVersionName is available"
                hasError -> "Couldn't check for updates"
                else -> "You're on version $versionName"
            },
            tone = SettingTone.Primary,
            onClick = onCheckForUpdates,
            trailing = {
                if (availableVersionName != null) {
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.Info,
            title = "BirthMark",
            shape = SettingsMiddleShape,
            subtitle = "Version $versionName · GPL-3.0",
            tone = SettingTone.Primary,
            onClick = onOpenReleases,
            trailing = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open releases",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.RestartAlt,
            title = "Replay setup",
            shape = SettingsMiddleShape,
            subtitle = "Walk through the welcome steps again",
            tone = SettingTone.Tertiary,
            onClick = onReplaySetup,
            trailing = {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
        SettingRow(
            icon = Icons.Rounded.Code,
            title = "Source code",
            shape = SettingsBottomShape,
            subtitle = "github.com/swopnil7/BirthMark",
            tone = SettingTone.Secondary,
            onClick = onOpenSource,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "GPL-3.0",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open source code",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
    Spacer(Modifier.height(16.dp))
    Text(
        text = "Made for the people you never want to forget.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}
