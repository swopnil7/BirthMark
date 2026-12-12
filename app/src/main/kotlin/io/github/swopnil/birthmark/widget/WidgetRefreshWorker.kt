package io.github.swopnil.birthmark.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class WidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        WidgetUpdater.updateAll(applicationContext)
        WidgetUpdater.scheduleMidnightRefresh(applicationContext, replace = true)
        return Result.success()
    }
}
