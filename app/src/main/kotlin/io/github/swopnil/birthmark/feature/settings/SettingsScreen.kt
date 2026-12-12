package io.github.swopnil.birthmark.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.documentfile.provider.DocumentFile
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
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

    val exportIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportIcs { result ->
                result.onSuccess { content ->
                    scope.launch {
                        val message = withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openOutputStream(uri)?.use { stream ->
                                    stream.write(content.toByteArray())
                                } ?: error("Could not open the selected file")
                            }.fold(
                                onSuccess = { "Calendar saved" },
                                onFailure = { "Could not save the calendar" },
                            )
                        }
                        snackbarHostState.showSnackbar(
                            message = message,
                            duration = SnackbarDuration.Short,
                        )
                    }
                }.onFailure {
                    showMessage("Could not create the calendar")
                }
            }
        }
    }

    val importCalendarLauncher = rememberLauncherForActivityResult(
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
                viewModel.importCalendar(raw) { result ->
                    result.onSuccess { imported ->
                        val message = when {
                            imported.found == 0 -> "No birthdays found in that file"
                            imported.imported == 0 && imported.skipped > 0 ->
                                "No new people found"

                            imported.skipped > 0 ->
                                "Imported ${imported.imported}, skipped ${imported.skipped}"

                            else -> "Imported ${imported.imported} people"
                        }
                        showMessage(message)
                    }.onFailure {
                        showMessage("Could not import that file")
                    }
                }
            }
        }
    }

    val autoBackupTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            viewModel.setAutoBackupFolder(uri.toString())
            showMessage("Auto-backup on")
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

        AppearanceSettingsSection(
            settings = settings,
            schemeLabel = schemeLabel,
            onOpenTheme = { showThemePicker = true },
            onOpenColorScheme = onOpenColorScheme,
            onExpressiveMotionChange = viewModel::setExpressiveMotion,
            onHighRefreshRateChange = viewModel::setHighRefreshRate,
            onUseSystemFontChange = viewModel::setUseSystemFont,
            onWidgetTransparentChange = viewModel::setWidgetTransparent,
        )

        CalendarSettingsSection(
            activeCalendars = activeCalendars,
            defaultCalendar = defaultCalendar,
            dateFormatSample = settings.dateFormatStyle.sample(locale),
            onOpenActiveCalendars = { showActiveCalendars = true },
            onOpenDefaultCalendar = { showCalendarPicker = true },
            onOpenDateFormat = { showDateFormatPicker = true },
        )

        EventSettingsSection(
            birthdaysOnly = settings.eventScope == EventScope.BIRTHDAYS_ONLY,
            onBirthdaysOnlyChange = { birthdaysOnly ->
                viewModel.setEventScope(
                    if (birthdaysOnly) {
                        EventScope.BIRTHDAYS_ONLY
                    } else {
                        EventScope.ALL_EVENTS
                    },
                )
            },
        )

        ReminderSettingsSection(
            defaultReminderLabel = reminderTimeLabel(
                PersonReminder(
                    hour = settings.defaultReminderTime.hour,
                    minute = settings.defaultReminderTime.minute,
                ),
                locale,
            ),
            quietHoursEnabled = settings.quietHoursEnabled,
            onOpenDefaultReminder = { showDefaultReminderTimePicker = true },
            onQuietHoursChange = viewModel::setQuietHoursEnabled,
        )

        DataSettingsSection(
            onExport = {
                exportLauncher.launch("birthmark-backup-${LocalDate.now()}.json")
            },
            onImport = {
                importLauncher.launch(arrayOf("application/json", "text/plain"))
            },
            onImportContacts = ::requestContactImport,
            onOpenTrash = onOpenTrash,
            onExportIcs = {
                exportIcsLauncher.launch("birthmark-calendar-${LocalDate.now()}.ics")
            },
            onImportCalendar = {
                importCalendarLauncher.launch(
                    arrayOf("text/calendar", "text/csv", "text/plain", "*/*"),
                )
            },
            autoBackupFolderName = settings.autoBackupFolderUri?.let { text ->
                runCatching {
                    DocumentFile.fromTreeUri(context, Uri.parse(text))?.name
                }.getOrNull()
            },
            autoBackupEnabled = settings.autoBackupEnabled,
            autoBackupLastRunLabel = settings.autoBackupLastRunMillis?.let { millis ->
                DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
                    .withLocale(locale)
                    .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
            },
            onChooseAutoBackupFolder = { autoBackupTreeLauncher.launch(null) },
            onAutoBackupEnabledChange = { enabled ->
                if (enabled && settings.autoBackupFolderUri.isNullOrBlank()) {
                    autoBackupTreeLauncher.launch(null)
                } else {
                    viewModel.setAutoBackupEnabled(enabled)
                }
            },
        )

        AboutSettingsSection(
            versionName = BuildConfig.VERSION_NAME,
            checking = updateState.checking,
            availableVersionName = availableUpdate?.versionName,
            hasError = updateState.error != null,
            onCheckForUpdates = { updateViewModel.checkForUpdates(manual = true) },
            onOpenReleases = { uriHandler.openUri(GitHubReleasesUrl) },
            onReplaySetup = { showReplayDialog = true },
            onOpenSource = { uriHandler.openUri(GitHubRepoUrl) },
        )
    }

    if (showThemePicker) {
        ThemePickerDialog(
            selected = settings.appearanceMode,
            onSelect = { mode ->
                viewModel.setAppearanceMode(mode)
                showThemePicker = false
            },
            onDismiss = { showThemePicker = false },
        )
    }

    if (showCalendarPicker) {
        DefaultCalendarDialog(
            calendars = activeCalendars,
            selectedId = settings.defaultCalendarId,
            onSelect = { calendarId ->
                viewModel.setDefaultCalendar(calendarId)
                showCalendarPicker = false
            },
            onDismiss = { showCalendarPicker = false },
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
        ReplaySetupDialog(
            onReplay = {
                showReplayDialog = false
                viewModel.replayOnboarding()
            },
            onDismiss = { showReplayDialog = false },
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
        DateFormatDialog(
            selected = settings.dateFormatStyle,
            onSelect = {
                viewModel.setDateFormatStyle(it)
                showDateFormatPicker = false
            },
            onDismiss = { showDateFormatPicker = false },
        )
    }
}
