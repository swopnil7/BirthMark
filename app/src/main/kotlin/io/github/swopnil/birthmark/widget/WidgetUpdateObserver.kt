package io.github.swopnil.birthmark.widget

import android.content.Context
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch

/**
 * Refreshes home-screen widgets whenever people or display settings change.
 *
 * The widget reads the database itself in [NextUpWidget.provideGlance], so the
 * flows only act as a change signal.
 */
class WidgetUpdateObserver(
    private val context: Context,
    private val personRepository: PersonRepository,
    private val settingsRepository: SettingsRepository,
    private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            combine(
                personRepository.observePeople(),
                settingsRepository.settings,
            ) { _, _ -> Unit }
                .conflate()
                .collect { WidgetUpdater.updateAll(context) }
        }
        WidgetUpdater.scheduleMidnightRefresh(context)
    }
}
