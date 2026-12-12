package io.github.swopnil.birthmark.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.data.UserSettings
import io.github.swopnil.birthmark.core.data.backup.AutoBackupScheduler
import io.github.swopnil.birthmark.core.data.backup.BackupManager
import io.github.swopnil.birthmark.core.data.backup.ImportResult
import io.github.swopnil.birthmark.core.data.contacts.ContactImportResult
import io.github.swopnil.birthmark.core.data.contacts.ContactsImporter
import io.github.swopnil.birthmark.core.data.interop.CalendarImportResult
import io.github.swopnil.birthmark.core.data.interop.CalendarImporter
import io.github.swopnil.birthmark.core.model.AppearanceMode
import io.github.swopnil.birthmark.core.model.DateFormatStyle
import io.github.swopnil.birthmark.core.model.EventScope
import java.time.LocalTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val context: Context,
    private val repository: SettingsRepository,
    private val backupManager: BackupManager,
    private val contactsImporter: ContactsImporter,
    private val calendarImporter: CalendarImporter,
) : ViewModel() {
    val settings = repository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettings(),
        )

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun setColorScheme(id: String) {
        viewModelScope.launch { repository.setColorScheme(id) }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch { repository.setAppearanceMode(mode) }
    }

    fun setExpressiveMotion(enabled: Boolean) {
        viewModelScope.launch { repository.setExpressiveMotion(enabled) }
    }

    fun setHighRefreshRate(enabled: Boolean) {
        viewModelScope.launch { repository.setHighRefreshRate(enabled) }
    }

    fun setUseSystemFont(enabled: Boolean) {
        viewModelScope.launch { repository.setUseSystemFont(enabled) }
    }

    fun setWidgetTransparent(enabled: Boolean) {
        viewModelScope.launch { repository.setWidgetTransparent(enabled) }
    }

    fun setDefaultReminderTime(time: LocalTime) {
        viewModelScope.launch { repository.setDefaultReminderTime(time) }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setQuietHoursEnabled(enabled) }
    }

    fun setDefaultCalendar(calendarId: String) {
        viewModelScope.launch { repository.setDefaultCalendar(calendarId) }
    }

    fun setActiveCalendars(calendarIds: Set<String>) {
        viewModelScope.launch { repository.setActiveCalendars(calendarIds) }
    }

    fun setDateFormatStyle(style: DateFormatStyle) {
        viewModelScope.launch { repository.setDateFormatStyle(style) }
    }

    fun setEventScope(scope: EventScope) {
        viewModelScope.launch { repository.setEventScope(scope) }
    }

    fun replayOnboarding() {
        viewModelScope.launch { repository.setOnboardingCompleted(false) }
    }

    fun exportBackup(onReady: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onReady(runCatching { backupManager.export() })
        }
    }

    fun importBackup(raw: String, onResult: (Result<ImportResult>) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching { backupManager.import(raw) })
        }
    }

    fun importContacts(onResult: (Result<ContactImportResult>) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching { contactsImporter.importBirthdays() })
        }
    }

    fun setAutoBackupFolder(folderUri: String) {
        viewModelScope.launch {
            repository.setAutoBackup(enabled = true, folderUri = folderUri)
            AutoBackupScheduler.sync(context, enabled = true, folderUri = folderUri)
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val uri = repository.current().autoBackupFolderUri
            repository.setAutoBackup(enabled = enabled, folderUri = uri)
            AutoBackupScheduler.sync(context, enabled = enabled, folderUri = uri)
        }
    }

    fun exportIcs(onReady: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onReady(runCatching { calendarImporter.exportIcs() })
        }
    }

    fun importCalendar(raw: String, onResult: (Result<CalendarImportResult>) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching { calendarImporter.importCalendar(raw) })
        }
    }
}
