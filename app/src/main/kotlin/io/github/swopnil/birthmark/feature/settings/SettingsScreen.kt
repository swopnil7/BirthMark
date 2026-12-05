package io.github.swopnil.birthmark.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.swopnil.birthmark.BuildConfig
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.model.AppearanceMode
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.PersonReminder
import io.github.swopnil.birthmark.feature.update.UpdateViewModel
import io.github.swopnil.birthmark.ui.components.DateFormatChoice
import io.github.swopnil.birthmark.ui.components.LocalBirthMarkSnackbarHostState
import io.github.swopnil.birthmark.ui.components.ReminderTimeDialog
import io.github.swopnil.birthmark.ui.components.SectionLabel
import io.github.swopnil.birthmark.ui.components.SettingRow
import io.github.swopnil.birthmark.ui.components.SettingTone
import io.github.swopnil.birthmark.ui.components.SettingsBottomShape
import io.github.swopnil.birthmark.ui.components.SettingsCard
import io.github.swopnil.birthmark.ui.components.SettingsMiddleShape
import io.github.swopnil.birthmark.ui.components.SettingsSingleShape
import io.github.swopnil.birthmark.ui.components.SettingsTopShape
import io.github.swopnil.birthmark.ui.theme.colorSchemePreset
import io.github.swopnil.birthmark.ui.format.reminderTimeLabel
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

private const val GitHubRepoUrl = "https://github.com/swopnil7/BirthMark"
private const val GitHubReleasesUrl = "$GitHubRepoUrl/releases"

@Composable
fun SettingsScreen(
    onOpenColorScheme: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
    updateViewModel: UpdateViewModel = koinViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val availableUpdate = updateState.update
    var showCalendarPicker by rememberSaveable { mutableStateOf(false) }
    var showActiveCalendars by rememberSaveable { mutableStateOf(false) }
    var showThemePicker by rememberSaveable { mutableStateOf(false) }
    var showDateFormatPicker by rememberSaveable { mutableStateOf(false) }
    var showDefaultReminderTimePicker by rememberSaveable { mutableStateOf(false) }
    var showReplayDialog by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val activeCalendars = CalendarSystems.active(settings.activeCalendarIds)
    val uriHandler = LocalUriHandler.current
    val defaultCalendar = activeCalendars.firstOrNull { it.id == settings.defaultCalendarId }
        ?: activeCalendars.first()
    val schemeLabel = colorSchemePreset(settings.colorSchemeId).label
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = LocalBirthMarkSnackbarHostState.current
    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }
    fun runContactImport() {
        viewModel.importContacts { result ->
            result.onSuccess { imported ->
                val message = when {
                    imported.found == 0 -> "No birthdays found in contacts"
                    imported.imported == 0 && imported.skipped > 0 ->
                        "No new birthdays found in contacts"

                    imported.skipped > 0 ->
                        "Imported ${imported.imported}, skipped ${imported.skipped}"

                    else -> "Imported ${imported.imported} contacts"
                }
                showMessage(message)
            }.onFailure {
                showMessage("Could not read contacts")
            }
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                runContactImport()
            } else {
                showMessage("Contacts permission is off")
            }
        },
    )
    fun requestContactImport() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            runContactImport()
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup { result ->
                result.onSuccess { backup ->
                    scope.launch {
                        val message = withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openOutputStream(uri)?.use { stream ->
                                    stream.write(backup.toByteArray())
                                } ?: error("Could not open the selected file")
                            }.fold(
                                onSuccess = { "Backup saved" },
                                onFailure = { "Could not save the backup" },
                            )
                        }
                        snackbarHostState.showSnackbar(
                            message = message,
                            duration = SnackbarDuration.Short,
                        )
                    }
                }.onFailure {
                    showMessage("Could not create the backup")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)
                            ?.bufferedReader()
                            ?.use { it.readText() }
                    }.getOrNull()
                }
                if (raw == null) {
                    snackbarHostState.showSnackbar(
                        message = "Could not read that file",
                        duration = SnackbarDuration.Short,
                    )
                    return@launch
                }
                viewModel.importBackup(raw) { result ->
                    result.onSuccess { imported ->
                        val message = when {
                            imported.imported == 0 && imported.skipped > 0 ->
                                "No new people found"

                            imported.skipped > 0 ->
                                "Imported ${imported.imported}, skipped ${imported.skipped}"

                            else -> "Imported ${imported.imported} people"
                        }
                        showMessage(message)
                    }.onFailure {
                        showMessage("Could not import that backup")
                    }
                }
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 12.dp,
                bottom = 160.dp,
            ),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )

        SectionLabel("Appearance")
        SettingsCard {
            SettingRow(
                icon = Icons.Rounded.Contrast,
                title = "Theme",
                shape = SettingsTopShape,
                subtitle = settings.appearanceMode.label,
                tone = SettingTone.Primary,
                onClick = { showThemePicker = true },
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
                        onCheckedChange = viewModel::setExpressiveMotion,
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
                        onCheckedChange = viewModel::setHighRefreshRate,
                    )
                },
            )
            SettingRow(
                icon = Icons.Rounded.TextFields,
                title = "System font",
                shape = SettingsBottomShape,
                subtitle = "Use your device font instead of Google Sans",
                tone = SettingTone.Secondary,
                trailing = {
                    Switch(
                        checked = settings.useSystemFont,
                        onCheckedChange = viewModel::setUseSystemFont,
                    )
                },
            )
        }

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
                onClick = { showActiveCalendars = true },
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
                onClick = { showCalendarPicker = true },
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
                subtitle = settings.dateFormatStyle.sample(locale),
                tone = SettingTone.Tertiary,
                onClick = { showDateFormatPicker = true },
                trailing = {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
        }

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
                        checked = settings.eventScope == EventScope.BIRTHDAYS_ONLY,
                        onCheckedChange = { birthdaysOnly ->
                            viewModel.setEventScope(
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

        SectionLabel("Reminders")
        SettingsCard {
            SettingRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Default reminder time",
                shape = SettingsTopShape,
                subtitle = "Starts new reminder schedules",
                tone = SettingTone.Primary,
                onClick = { showDefaultReminderTimePicker = true },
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
                        onCheckedChange = viewModel::setQuietHoursEnabled,
                    )
                },
            )
        }

        SectionLabel("Data")
        SettingsCard {
            SettingRow(
                icon = Icons.Rounded.FileDownload,
                title = "Export data",
                shape = SettingsTopShape,
                subtitle = "Save a backup as JSON",
                tone = SettingTone.Primary,
                onClick = {
                    exportLauncher.launch("birthmark-backup-${LocalDate.now()}.json")
                },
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
                onClick = {
                    importLauncher.launch(arrayOf("application/json", "text/plain"))
                },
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
                onClick = ::requestContactImport,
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
                shape = SettingsBottomShape,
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
        }

        SectionLabel("About")
        SettingsCard {
            SettingRow(
                icon = Icons.Rounded.SystemUpdate,
                title = "Check for updates",
                shape = SettingsTopShape,
                subtitle = when {
                    updateState.checking -> "Checking for updates…"
                    availableUpdate != null ->
                        "Version ${availableUpdate.versionName} is available"
                    updateState.error != null -> "Couldn't check for updates"
                    else -> "You're on version ${BuildConfig.VERSION_NAME}"
                },
                tone = SettingTone.Primary,
                onClick = { updateViewModel.checkForUpdates(manual = true) },
                trailing = {
                    if (availableUpdate != null) {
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
                subtitle = "Version ${BuildConfig.VERSION_NAME} · GPL-3.0",
                tone = SettingTone.Primary,
                onClick = { uriHandler.openUri(GitHubReleasesUrl) },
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
                onClick = { showReplayDialog = true },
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
                onClick = { uriHandler.openUri(GitHubRepoUrl) },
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

    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { showThemePicker = false },
            title = { Text("Theme") },
            text = {
                Column {
                    AppearanceMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setAppearanceMode(mode)
                                    showThemePicker = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = mode == settings.appearanceMode,
                                onClick = null,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemePicker = false }) {
                    Text("Done")
                }
            },
        )
    }

    if (showCalendarPicker) {
        AlertDialog(
            onDismissRequest = { showCalendarPicker = false },
            title = { Text("Default calendar") },
            text = {
                Column {
                    activeCalendars.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setDefaultCalendar(option.id)
                                    showCalendarPicker = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = option.id == settings.defaultCalendarId,
                                onClick = null,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = CalendarSystems.choiceLabel(option),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = CalendarSystems.description(option),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCalendarPicker = false }) {
                    Text("Done")
                }
            },
        )
    }

    if (showActiveCalendars) {
        ActiveCalendarsSheet(
            activeIds = settings.activeCalendarIds,
            onToggle = { calendarId, enabled ->
                val next = settings.activeCalendarIds.toMutableSet().apply {
                    if (enabled) add(calendarId) else remove(calendarId)
                }
                viewModel.setActiveCalendars(next)
            },
            onDismiss = { showActiveCalendars = false },
        )
    }

    if (showReplayDialog) {
        AlertDialog(
            onDismissRequest = { showReplayDialog = false },
            title = { Text("Replay setup?") },
            text = {
                Text(
                    "You'll walk through the welcome steps again. " +
                        "Your birthdays and settings stay as they are.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReplayDialog = false
                        viewModel.replayOnboarding()
                    },
                ) {
                    Text("Replay")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReplayDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showDefaultReminderTimePicker) {
        ReminderTimeDialog(
            initialHour = settings.defaultReminderTime.hour,
            initialMinute = settings.defaultReminderTime.minute,
            onDismiss = { showDefaultReminderTimePicker = false },
            onConfirm = { hour, minute ->
                viewModel.setDefaultReminderTime(LocalTime.of(hour, minute))
                showDefaultReminderTimePicker = false
            },
        )
    }

    if (showDateFormatPicker) {
        AlertDialog(
            onDismissRequest = { showDateFormatPicker = false },
            title = { Text("Date format") },
            text = {
                DateFormatChoice(
                    selected = settings.dateFormatStyle,
                    onSelect = {
                        viewModel.setDateFormatStyle(it)
                        showDateFormatPicker = false
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { showDateFormatPicker = false }) {
                    Text("Done")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveCalendarsSheet(
    activeIds: Set<String>,
    onToggle: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = "Active calendars",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose which calendars appear in BirthMark.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))

            CalendarSystems.all.forEach { calendar ->
                val checked = calendar.id in activeIds
                val canToggle = !checked || activeIds.size > 1
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .toggleable(
                            value = checked,
                            enabled = canToggle,
                            role = Role.Checkbox,
                            onValueChange = { onToggle(calendar.id, it) },
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = null,
                        enabled = canToggle,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = CalendarSystems.choiceLabel(calendar),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = CalendarSystems.description(calendar),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (activeIds.size == 1) {
                Text(
                    text = "At least one calendar stays active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 52.dp, top = 2.dp),
                )
            }

        }
    }
}
