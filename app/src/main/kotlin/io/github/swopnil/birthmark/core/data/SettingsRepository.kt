package io.github.swopnil.birthmark.core.data

import androidx.compose.runtime.Immutable
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.swopnil.birthmark.core.calendar.CalendarSystems
import io.github.swopnil.birthmark.core.model.AppearanceMode
import io.github.swopnil.birthmark.core.model.DEFAULT_COLOR_SCHEME_ID
import io.github.swopnil.birthmark.core.model.DateFormatStyle
import io.github.swopnil.birthmark.core.model.EventScope
import io.github.swopnil.birthmark.core.model.SavedPeopleView
import java.io.IOException
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.serialization.json.Json

@Immutable
data class UserSettings(
    val dynamicColor: Boolean = true,
    val colorSchemeId: String = DEFAULT_COLOR_SCHEME_ID,
    val appearanceMode: AppearanceMode = AppearanceMode.System,
    val expressiveMotion: Boolean = true,
    val highRefreshRate: Boolean = true,
    val useSystemFont: Boolean = false,
    val defaultReminderTime: LocalTime = LocalTime.of(9, 0),
    val quietHoursEnabled: Boolean = false,
    val defaultCalendarId: String = CalendarSystems.gregorian.id,
    val activeCalendarIds: Set<String> = CalendarSystems.allIds,
    val dateFormatStyle: DateFormatStyle = DateFormatStyle.DayMonthYear,
    val eventScope: EventScope = EventScope.BIRTHDAYS_ONLY,
    val ignoredUpdateVersion: String? = null,
    val savedPeopleViews: List<SavedPeopleView> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val widgetTransparent: Boolean = false,
    val favoritePersonIds: Set<Long> = emptySet(),
    val autoBackupEnabled: Boolean = false,
    val autoBackupFolderUri: String? = null,
    val autoBackupLastRunMillis: Long? = null,
)

private val Context.settingsDataStore by preferencesDataStore(name = "birthmark_settings")

private val savedViewsJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

class SettingsRepository(
    private val context: Context,
    appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val preferences = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }

    val settings: Flow<UserSettings> = preferences
        .map(::toUserSettings)
        .shareIn(appScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** One-shot read for callers that need the latest committed state. */
    suspend fun current(): UserSettings = toUserSettings(preferences.first())

    private fun toUserSettings(preferences: Preferences): UserSettings =
        UserSettings(
            dynamicColor = preferences[Keys.DYNAMIC_COLOR] ?: true,
            colorSchemeId = preferences[Keys.COLOR_SCHEME_ID]
                ?.takeIf { it.isNotBlank() }
                ?: DEFAULT_COLOR_SCHEME_ID,
            appearanceMode = AppearanceMode.fromId(preferences[Keys.APPEARANCE_MODE]),
            expressiveMotion = preferences[Keys.EXPRESSIVE_MOTION] ?: true,
            highRefreshRate = preferences[Keys.HIGH_REFRESH_RATE] ?: true,
            useSystemFont = preferences[Keys.USE_SYSTEM_FONT] ?: false,
            defaultReminderTime = preferences[Keys.DEFAULT_REMINDER_TIME]
                ?.let { value -> runCatching { LocalTime.parse(value) }.getOrNull() }
                ?: LocalTime.of(9, 0),
            quietHoursEnabled = preferences[Keys.QUIET_HOURS] ?: false,
            defaultCalendarId = preferences[Keys.DEFAULT_CALENDAR_ID]
                ?.takeIf { CalendarSystems.byId(it) != null }
                ?: CalendarSystems.default.id,
            activeCalendarIds = preferences[Keys.ACTIVE_CALENDAR_IDS]
                ?.mapNotNull { CalendarSystems.byId(it)?.id }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: CalendarSystems.allIds,
            dateFormatStyle = DateFormatStyle.fromId(preferences[Keys.DATE_FORMAT_STYLE]),
            eventScope = EventScope.fromStorage(preferences[Keys.EVENT_SCOPE]),
            ignoredUpdateVersion = preferences[Keys.IGNORED_UPDATE_VERSION]
                ?.takeIf { it.isNotBlank() },
            savedPeopleViews = decodeSavedViews(preferences[Keys.SAVED_PEOPLE_VIEWS]),
            onboardingCompleted = preferences[Keys.ONBOARDING_COMPLETED] ?: false,
            widgetTransparent = preferences[Keys.WIDGET_TRANSPARENT] ?: false,
            favoritePersonIds = preferences[Keys.FAVORITE_PERSON_IDS]
                ?.mapNotNull { it.toLongOrNull() }
                ?.toSet()
                ?: emptySet(),
            autoBackupEnabled = preferences[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupFolderUri = preferences[Keys.AUTO_BACKUP_FOLDER_URI]
                ?.takeIf { it.isNotBlank() },
            autoBackupLastRunMillis = preferences[Keys.AUTO_BACKUP_LAST_RUN],
        )

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setColorScheme(id: String) {
        if (id.isBlank()) return
        context.settingsDataStore.edit { it[Keys.COLOR_SCHEME_ID] = id }
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.settingsDataStore.edit { it[Keys.APPEARANCE_MODE] = mode.id }
    }

    suspend fun setExpressiveMotion(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.EXPRESSIVE_MOTION] = enabled }
    }

    suspend fun setHighRefreshRate(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HIGH_REFRESH_RATE] = enabled }
    }

    suspend fun setUseSystemFont(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.USE_SYSTEM_FONT] = enabled }
    }

    suspend fun setDefaultReminderTime(time: LocalTime) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_REMINDER_TIME] = time.toString() }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.QUIET_HOURS] = enabled }
    }

    suspend fun setDateFormatStyle(style: DateFormatStyle) {
        context.settingsDataStore.edit { it[Keys.DATE_FORMAT_STYLE] = style.id }
    }

    suspend fun setEventScope(scope: EventScope) {
        context.settingsDataStore.edit { it[Keys.EVENT_SCOPE] = scope.name }
    }

    suspend fun setIgnoredUpdateVersion(version: String?) {
        context.settingsDataStore.edit { preferences ->
            if (version.isNullOrBlank()) {
                preferences.remove(Keys.IGNORED_UPDATE_VERSION)
            } else {
                preferences[Keys.IGNORED_UPDATE_VERSION] = version
            }
        }
    }

    suspend fun setDefaultCalendar(calendarId: String) {
        if (CalendarSystems.byId(calendarId) == null) return
        context.settingsDataStore.edit { it[Keys.DEFAULT_CALENDAR_ID] = calendarId }
    }

    suspend fun setActiveCalendars(calendarIds: Set<String>) {
        val valid = calendarIds.mapNotNull { CalendarSystems.byId(it)?.id }.toSet()
        if (valid.isEmpty()) return
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.ACTIVE_CALENDAR_IDS] = valid
            val default = preferences[Keys.DEFAULT_CALENDAR_ID]
            if (default == null || default !in valid) {
                preferences[Keys.DEFAULT_CALENDAR_ID] =
                    CalendarSystems.all.first { it.id in valid }.id
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setWidgetTransparent(transparent: Boolean) {
        context.settingsDataStore.edit { it[Keys.WIDGET_TRANSPARENT] = transparent }
    }

    suspend fun setFavoritePerson(personId: Long, favorite: Boolean) {
        if (personId <= 0L) return
        context.settingsDataStore.edit { preferences ->
            val current = preferences[Keys.FAVORITE_PERSON_IDS]
                ?.mapNotNull { it.toLongOrNull() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (favorite) {
                current += personId
            } else {
                current -= personId
            }
            preferences[Keys.FAVORITE_PERSON_IDS] = current.map { it.toString() }.toSet()
        }
    }

    suspend fun setAutoBackup(enabled: Boolean, folderUri: String?) {
        context.settingsDataStore.edit { preferences ->
            preferences[Keys.AUTO_BACKUP_ENABLED] = enabled && !folderUri.isNullOrBlank()
            if (!folderUri.isNullOrBlank()) {
                preferences[Keys.AUTO_BACKUP_FOLDER_URI] = folderUri
            }
        }
    }

    suspend fun setAutoBackupLastRun(epochMillis: Long) {
        context.settingsDataStore.edit { it[Keys.AUTO_BACKUP_LAST_RUN] = epochMillis }
    }

    suspend fun savePeopleView(view: SavedPeopleView) {
        val name = view.name.trim().take(40)
        if (name.isBlank()) return
        context.settingsDataStore.edit { preferences ->
            val existing = decodeSavedViews(preferences[Keys.SAVED_PEOPLE_VIEWS])
            val updated = existing
                .filterNot { it.name.equals(name, ignoreCase = true) }
                .plus(view.copy(name = name))
                .sortedBy { it.name.lowercase() }
            preferences[Keys.SAVED_PEOPLE_VIEWS] = encodeSavedViews(updated)
        }
    }

    suspend fun deletePeopleView(id: String) {
        context.settingsDataStore.edit { preferences ->
            val existing = decodeSavedViews(preferences[Keys.SAVED_PEOPLE_VIEWS])
            preferences[Keys.SAVED_PEOPLE_VIEWS] = encodeSavedViews(
                existing.filterNot { it.id == id },
            )
        }
    }

    private object Keys {
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val COLOR_SCHEME_ID = stringPreferencesKey("color_scheme_id")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val EXPRESSIVE_MOTION = booleanPreferencesKey("expressive_motion")
        val HIGH_REFRESH_RATE = booleanPreferencesKey("high_refresh_rate")
        val USE_SYSTEM_FONT = booleanPreferencesKey("use_system_font")
        val DEFAULT_REMINDER_TIME = stringPreferencesKey("default_reminder_time")
        val QUIET_HOURS = booleanPreferencesKey("quiet_hours")
        val DEFAULT_CALENDAR_ID = stringPreferencesKey("default_calendar_id")
        val ACTIVE_CALENDAR_IDS = stringSetPreferencesKey("active_calendar_ids")
        val DATE_FORMAT_STYLE = stringPreferencesKey("date_format_style")
        val EVENT_SCOPE = stringPreferencesKey("event_scope")
        val IGNORED_UPDATE_VERSION = stringPreferencesKey("ignored_update_version")
        val SAVED_PEOPLE_VIEWS = stringPreferencesKey("saved_people_views")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val WIDGET_TRANSPARENT = booleanPreferencesKey("widget_transparent")
        val FAVORITE_PERSON_IDS = stringSetPreferencesKey("favorite_person_ids")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val AUTO_BACKUP_LAST_RUN = longPreferencesKey("auto_backup_last_run")
    }
}

private fun decodeSavedViews(raw: String?): List<SavedPeopleView> {
    if (raw.isNullOrBlank() || raw == "[]") return emptyList()
    return runCatching { savedViewsJson.decodeFromString<List<SavedPeopleView>>(raw) }
        .getOrDefault(emptyList())
}

private fun encodeSavedViews(views: List<SavedPeopleView>): String =
    savedViewsJson.encodeToString(views)
