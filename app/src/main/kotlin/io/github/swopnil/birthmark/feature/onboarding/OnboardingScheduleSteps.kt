package io.github.swopnil.birthmark.feature.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.data.UserSettings
import io.github.swopnil.birthmark.core.model.AppearanceMode
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.core.model.DateFormatStyle
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.ui.components.ConnectedChoiceRow
import io.github.swopnil.birthmark.ui.components.DateFormatChoice
import io.github.swopnil.birthmark.ui.components.ReminderTimeDialog
import io.github.swopnil.birthmark.ui.components.SectionLabel
import io.github.swopnil.birthmark.ui.components.SettingRow
import io.github.swopnil.birthmark.ui.components.SettingTone
import io.github.swopnil.birthmark.ui.components.SettingsBottomShape
import io.github.swopnil.birthmark.ui.components.SettingsCard
import io.github.swopnil.birthmark.ui.components.SettingsMiddleShape
import io.github.swopnil.birthmark.ui.components.SettingsSingleShape
import io.github.swopnil.birthmark.ui.components.SettingsTopShape
import io.github.swopnil.birthmark.ui.format.reminderTimeLabel
import io.github.swopnil.birthmark.ui.theme.LocalBirthMarkCardColor
import java.time.LocalTime
import kotlinx.coroutines.launch

@Composable
internal fun DateStep(
    settings: UserSettings,
    onSetActiveCalendars: (Set<String>) -> Unit,
    onSetDefaultCalendar: (String) -> Unit,
    onSetDateFormat: (DateFormatStyle) -> Unit,
) {
    val calendars = CalendarSystems.active(settings.activeCalendarIds)
    val selectedCalendar = calendars.firstOrNull { it.id == settings.defaultCalendarId }
        ?: calendars.first()
    StepColumn(
        title = "Dates your way",
        subtitle = "BirthMark converts between calendars automatically.",
    ) {
        SectionLabel("Calendars")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SettingsSingleShape,
            color = LocalBirthMarkCardColor.current,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                CalendarSystems.all.forEach { calendar ->
                    val checked = calendar.id in settings.activeCalendarIds
                    val canToggle = !checked || settings.activeCalendarIds.size > 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = canToggle) {
                                val next = settings.activeCalendarIds.toMutableSet().apply {
                                    if (checked) remove(calendar.id) else add(calendar.id)
                                }
                                onSetActiveCalendars(next)
                            }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            enabled = canToggle,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = CalendarSystems.choiceLabel(calendar),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = CalendarSystems.description(calendar),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = "At least one calendar stays active.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )

        SectionLabel("Default calendar")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SettingsSingleShape,
            color = LocalBirthMarkCardColor.current,
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ConnectedChoiceRow(
                    options = calendars,
                    selected = selectedCalendar,
                    onSelected = { onSetDefaultCalendar(it.id) },
                    label = { CalendarSystems.shortLabel(it) },
                )
                Text(
                    text = "New birthdays start in ${selectedCalendar.displayName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionLabel("Date format")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SettingsSingleShape,
            color = LocalBirthMarkCardColor.current,
        ) {
            DateFormatChoice(
                selected = settings.dateFormatStyle,
                onSelect = onSetDateFormat,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
        Text(
            text = "This applies wherever BirthMark shows a Gregorian date.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
internal fun ReminderStep(
    settings: UserSettings,
    onSetDefaultReminderTime: (LocalTime) -> Unit,
    onSetQuietHours: (Boolean) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    StepColumn(
        title = "Never miss the day",
        subtitle = "Set reminder times on each person. This default starts new schedules.",
    ) {
        SettingsCard {
            SettingRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Default reminder time",
                shape = SettingsTopShape,
                subtitle = "Used when adding someone new",
                tone = SettingTone.Primary,
                onClick = { showTimePicker = true },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = reminderTimeLabel(
                                PersonReminder(
                                    hour = settings.defaultReminderTime.hour,
                                    minute = settings.defaultReminderTime.minute,
                                ),
                                locale,
                            ),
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
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = onSetQuietHours,
                    )
                },
            )
        }

        Spacer(Modifier.height(6.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SettingsSingleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "You're all set.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Android may ask for notification permission next.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        if (showTimePicker) {
            ReminderTimeDialog(
                initialHour = settings.defaultReminderTime.hour,
                initialMinute = settings.defaultReminderTime.minute,
                onDismiss = { showTimePicker = false },
                onConfirm = { hour, minute ->
                    onSetDefaultReminderTime(LocalTime.of(hour, minute))
                    showTimePicker = false
                },
            )
        }
    }
}
