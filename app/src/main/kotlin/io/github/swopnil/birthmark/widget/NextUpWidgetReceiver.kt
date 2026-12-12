package io.github.swopnil.birthmark.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Receiver for the 2-row widget (existing placed widgets keep this component). */
class NextUpWidgetReceiver : BaseNextUpWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextUpWidget()
}

/** Receiver for the compact 1-row widget. */
class NextUpCompactWidgetReceiver : BaseNextUpWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextUpCompactWidget()
}

abstract class BaseNextUpWidgetReceiver : GlanceAppWidgetReceiver() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdater.scheduleMidnightRefresh(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdater.scheduleMidnightRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action in timeChangeActions) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
                try {
                    WidgetUpdater.updateAll(context)
                    WidgetUpdater.scheduleMidnightRefresh(context, replace = true)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private companion object {
        val timeChangeActions = setOf(
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
