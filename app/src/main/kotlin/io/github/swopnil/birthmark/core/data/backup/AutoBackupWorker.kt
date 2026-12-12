package io.github.swopnil.birthmark.core.data.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.swopnil.birthmark.core.data.SettingsRepository
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {
    private val backupManager: BackupManager by inject()
    private val settingsRepository: SettingsRepository by inject()

    override suspend fun doWork(): Result {
        val settings = settingsRepository.current()
        val folderUriText = settings.autoBackupFolderUri
        if (!settings.autoBackupEnabled || folderUriText.isNullOrBlank()) {
            return Result.success()
        }
        val folder = runCatching {
            DocumentFile.fromTreeUri(applicationContext, Uri.parse(folderUriText))
        }.getOrNull()
        if (folder == null || !folder.canWrite()) {
            return Result.retry()
        }

        val fileName = "birthmark-backup-${LocalDate.now()}.json"
        folder.findFile(fileName)?.delete()
        val file = folder.createFile("application/json", fileName) ?: return Result.retry()
        val written = withContext(Dispatchers.IO) {
            runCatching {
                val backup = backupManager.export()
                applicationContext.contentResolver.openOutputStream(file.uri)?.use { stream ->
                    stream.write(backup.toByteArray())
                } ?: error("Could not open the backup file")
            }.isSuccess
        }
        if (!written) return Result.retry()
        settingsRepository.setAutoBackupLastRun(System.currentTimeMillis())
        return Result.success()
    }
}

object AutoBackupScheduler {
    private const val PERIODIC_WORK_NAME = "birthmark-auto-backup"
    private const val IMMEDIATE_WORK_NAME = "birthmark-auto-backup-initial"

    fun sync(context: Context, enabled: Boolean, folderUri: String?) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled || folderUri.isNullOrBlank()) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
            return
        }

        val periodic = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS)
            .addTag(PERIODIC_WORK_NAME)
            .build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodic,
        )

        val immediate = OneTimeWorkRequestBuilder<AutoBackupWorker>()
            .addTag(IMMEDIATE_WORK_NAME)
            .build()
        workManager.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            immediate,
        )
    }
}
