package io.github.swopnil.birthmark.qs

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.swopnil.birthmark.MainActivity
import io.github.swopnil.birthmark.R
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.model.EventType
import io.github.swopnil.birthmark.core.model.PersonEventOccurrence
import io.github.swopnil.birthmark.core.model.eventOccurrences
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class BirthMarkTileService : TileService(), KoinComponent {
    private val repository: PersonRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refreshTile() {
        scope.launch {
            val today = LocalDate.now()
            val eventScope = settingsRepository.settings.first().eventScope
            val upcoming = runCatching {
                repository.observePeople().first()
                    .filter { eventScope.includesOtherEvents || it.birthday != null }
                    .flatMap { person ->
                        runCatching {
                            person.eventOccurrences(today, eventScope)
                        }.getOrDefault(emptyList())
                    }
                    .sortedBy { it.next.daysUntil }
            }.getOrDefault(emptyList())

            val todayEvents = upcoming.filter { it.next.daysUntil == 0L }
            val nextUpcoming = upcoming.firstOrNull { it.next.daysUntil > 0L }
            val focus = todayEvents.firstOrNull() ?: nextUpcoming

            val tile = qsTile ?: return@launch
            tile.apply {
                state = if (todayEvents.isEmpty()) {
                    Tile.STATE_INACTIVE
                } else {
                    Tile.STATE_ACTIVE
                }
                icon = Icon.createWithResource(
                    this@BirthMarkTileService,
                    focus?.tileIconRes() ?: R.drawable.ic_tile_birthmark,
                )

                when {
                    todayEvents.isNotEmpty() -> {
                        label = if (todayEvents.size == 1) {
                            todayEvents.first().upcomingLabel()
                        } else {
                            getString(R.string.qs_tile_birthdays_today, todayEvents.size)
                        }
                        subtitleFor(
                            if (todayEvents.size == 1) {
                                getString(
                                    R.string.qs_tile_type_today,
                                    todayEvents.first().typeLabel(),
                                )
                            } else {
                                getString(R.string.qs_tile_subtitle_birthdays)
                            },
                        )
                    }

                    nextUpcoming != null -> {
                        label = nextUpcoming.upcomingLabel()
                        subtitleFor(nextUpcoming.typeLabel())
                    }

                    else -> {
                        label = getString(R.string.qs_tile_label)
                        subtitleFor(getString(R.string.qs_tile_no_birthdays_yet))
                    }
                }
                updateTile()
            }
        }
    }

    private fun Tile.subtitleFor(text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            subtitle = text
        }
    }

    private fun PersonEventOccurrence.tileName(): String =
        if (event?.type == EventType.ANNIVERSARY && partnerName.isNotBlank()) {
            displayName
        } else {
            person.name.trim().substringBefore(' ').ifBlank { "Someone" }
        }

    private fun PersonEventOccurrence.typeLabel(): String =
        if (isBirthday) "Birthday" else event?.displayTitle() ?: "Event"

    private fun PersonEventOccurrence.upcomingLabel(): String = when (next.daysUntil) {
        0L -> getString(R.string.qs_tile_name_today, tileName())
        1L -> getString(R.string.qs_tile_name_tomorrow, tileName())
        else -> getString(
            R.string.qs_tile_name_in_days,
            tileName(),
            next.daysUntil.toInt(),
        )
    }

    private fun PersonEventOccurrence.tileIconRes(): Int = when {
        isBirthday -> R.drawable.ic_tile_birthday
        event?.type == EventType.ANNIVERSARY -> R.drawable.ic_tile_anniversary
        event?.type == EventType.NAMEDAY -> R.drawable.ic_tile_nameday
        event?.type == EventType.MEMORIAL -> R.drawable.ic_tile_memorial
        else -> R.drawable.ic_tile_event
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
