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

private const val STEP_COUNT = 4

@Composable
fun OnboardingScreen(
    settings: UserSettings,
    onDone: () -> Unit,
    viewModel: StartupViewModel,
) {
    val pagerState = rememberPagerState(pageCount = { STEP_COUNT })
    val page = pagerState.currentPage
    val scope = rememberCoroutineScope()
    val motionScheme = MaterialTheme.motionScheme
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {},
    )

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun goToStep(step: Int) {
        scope.launch {
            pagerState.animateScrollToPage(
                page = step.coerceIn(0, STEP_COUNT - 1),
                animationSpec = motionScheme.defaultSpatialSpec(),
            )
        }
    }

    BackHandler(enabled = page > 0) {
        goToStep(page - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Cake,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "BirthMark",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onDone,
            ) {
                Text("Skip")
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(STEP_COUNT) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(
                                color = if (index <= page) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
            Text(
                text = "Step ${page + 1} of $STEP_COUNT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            userScrollEnabled = false,
        ) { step ->
            when (step) {
                0 -> WelcomeStep(
                    settings = settings,
                    onSetEventScope = viewModel::setEventScope,
                )
                1 -> AppearanceStep(
                    settings = settings,
                    onSetDynamicColor = viewModel::setDynamicColor,
                    onSetAppearanceMode = viewModel::setAppearanceMode,
                    onSetUseSystemFont = viewModel::setUseSystemFont,
                    onSetHighRefreshRate = viewModel::setHighRefreshRate,
                )

                2 -> DateStep(
                    settings = settings,
                    onSetActiveCalendars = viewModel::setActiveCalendars,
                    onSetDefaultCalendar = viewModel::setDefaultCalendar,
                    onSetDateFormat = viewModel::setDateFormatStyle,
                )

                else -> ReminderStep(
                    settings = settings,
                    onSetDefaultReminderTime = viewModel::setDefaultReminderTime,
                    onSetQuietHours = viewModel::setQuietHoursEnabled,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (page > 0) {
                TextButton(onClick = { goToStep(page - 1) }) {
                    Text("Back")
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    if (page == STEP_COUNT - 1) {
                        requestNotificationPermission()
                        onDone()
                    } else {
                        goToStep(page + 1)
                    }
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .widthIn(min = 168.dp)
                    .height(52.dp),
            ) {
                Text(
                    text = if (page == STEP_COUNT - 1) "Get started" else "Continue",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    settings: UserSettings,
    onSetEventScope: (EventScope) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(36.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Cake,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Birthdays,\nkept close.",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "A calm, private home for the dates you never want to forget.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FeatureRow(
                icon = Icons.Rounded.CalendarMonth,
                title = "Seven calendars, one place",
                subtitle = "Add dates in the calendar you know",
                shape = SettingsTopShape,
                tone = SettingTone.Primary,
            )
            FeatureRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "A gentle nudge",
                subtitle = "One quiet reminder on the day",
                shape = SettingsMiddleShape,
                tone = SettingTone.Secondary,
            )
            FeatureRow(
                icon = Icons.Rounded.Lock,
                title = "Private by default",
                subtitle = "Everything stays on your device",
                shape = SettingsBottomShape,
                tone = SettingTone.Tertiary,
            )
        }

        SectionLabel("What to track")
        SettingsCard {
            SettingRow(
                icon = Icons.Rounded.Cake,
                title = "Birthdays only",
                shape = SettingsSingleShape,
                subtitle = "You can add anniversaries and other dates later",
                tone = SettingTone.Primary,
                trailing = {
                    Switch(
                        checked = settings.eventScope == EventScope.BIRTHDAYS_ONLY,
                        onCheckedChange = { birthdaysOnly ->
                            onSetEventScope(
                                if (birthdaysOnly) {
                                    EventScope.BIRTHDAYS_ONLY
                                } else {
                                    EventScope.ALL_EVENTS
                                },
                            )
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun AppearanceStep(
    settings: UserSettings,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAppearanceMode: (AppearanceMode) -> Unit,
    onSetUseSystemFont: (Boolean) -> Unit,
    onSetHighRefreshRate: (Boolean) -> Unit,
) {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    StepColumn(
        title = "Make it yours",
        subtitle = "Choose how BirthMark looks and moves.",
    ) {
        SettingsCard {
            SettingRow(
                icon = Icons.Rounded.Palette,
                title = "Dynamic colour",
                shape = SettingsTopShape,
                subtitle = if (dynamicSupported) {
                    "Follow your wallpaper"
                } else {
                    "Requires Android 12 or newer"
                },
                tone = SettingTone.Primary,
                trailing = {
                    Switch(
                        checked = settings.dynamicColor && dynamicSupported,
                        onCheckedChange = onSetDynamicColor,
                        enabled = dynamicSupported,
                    )
                },
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = SettingsMiddleShape,
                color = LocalBirthMarkCardColor.current,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    ConnectedChoiceRow(
                        options = AppearanceMode.entries,
                        selected = settings.appearanceMode,
                        onSelected = onSetAppearanceMode,
                        label = { it.label },
                    )
                }
            }
            SettingRow(
                icon = Icons.Rounded.TextFields,
                title = "System font",
                shape = SettingsMiddleShape,
                subtitle = "Use your device font instead of Google Sans",
                tone = SettingTone.Secondary,
                trailing = {
                    Switch(
                        checked = settings.useSystemFont,
                        onCheckedChange = onSetUseSystemFont,
                    )
                },
            )
            SettingRow(
                icon = Icons.Rounded.Speed,
                title = "High refresh rate",
                shape = SettingsBottomShape,
                subtitle = "Keep the display at 120 Hz",
                tone = SettingTone.Tertiary,
                trailing = {
                    Switch(
                        checked = settings.highRefreshRate,
                        onCheckedChange = onSetHighRefreshRate,
                    )
                },
            )
        }
    }
}

@Composable
private fun DateStep(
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
private fun ReminderStep(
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

@Composable
private fun StepColumn(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        content()
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    shape: Shape,
    tone: SettingTone,
) {
    val (container, contentColor) = when (tone) {
        SettingTone.Primary ->
            MaterialTheme.colorScheme.primaryContainer to
                MaterialTheme.colorScheme.onPrimaryContainer

        SettingTone.Secondary ->
            MaterialTheme.colorScheme.secondaryContainer to
                MaterialTheme.colorScheme.onSecondaryContainer

        SettingTone.Tertiary ->
            MaterialTheme.colorScheme.tertiaryContainer to
                MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = LocalBirthMarkCardColor.current,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = container,
                contentColor = contentColor,
            ) {
                Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
