package io.github.swopnil.birthmark.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal object WidgetUpdater {
    private val twoRowWidget by lazy { NextUpWidget() }
    private val oneRowWidget by lazy { NextUpCompactWidget() }
    private val mutex = Mutex()

    suspend fun updateAll(context: Context) {
        mutex.withLock {
            val appContext = context.applicationContext
            runCatching { twoRowWidget.updateAll(appContext) }
            runCatching { oneRowWidget.updateAll(appContext) }
        }
    }

    fun scheduleMidnightRefresh(
        context: Context,
        replace: Boolean = false,
    ) {
        val now = ZonedDateTime.now()
        val nextMidnight = now.toLocalDate()
            .plusDays(1)
            .atStartOfDay(now.zone)
        val delay = Duration.between(now, nextMidnight)
            .toMillis()
            .coerceAtLeast(60_000L)

        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request,
        )
    }

    private const val UNIQUE_WORK_NAME = "birthmark-widget-refresh"
    private const val WORK_TAG = "birthmark-widget-refresh"
}
