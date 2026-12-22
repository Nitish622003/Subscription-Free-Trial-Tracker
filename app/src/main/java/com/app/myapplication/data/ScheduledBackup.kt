package com.app.myapplication.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** WorkManager periodic worker that writes an encrypted local backup on schedule. */
class ScheduledBackupWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val settings = SettingsRepository(ctx)
        if (!settings.scheduledBackupEnabled.first()) return Result.success()
        return runCatching {
            BackupManager.createLocalBackup(ctx)
            settings.setBackupLastEpochMs(System.currentTimeMillis())
            Result.success()
        }.getOrElse { Result.retry() }
    }
}

object ScheduledBackupScheduler {
    const val UNIQUE_NAME = "renewals_scheduled_backup"

    fun apply(context: Context, enabled: Boolean, intervalDays: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(UNIQUE_NAME)
            return
        }
        val safeDays = intervalDays.coerceIn(1, 30).toLong()
        val request = PeriodicWorkRequestBuilder<ScheduledBackupWorker>(safeDays, TimeUnit.DAYS)
            .setInitialDelay(safeDays, TimeUnit.DAYS)
            .build()
        wm.enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    suspend fun syncFromSettings(context: Context) {
        val settings = SettingsRepository(context)
        apply(context, settings.scheduledBackupEnabled.first(), settings.backupIntervalDays.first())
    }
}
