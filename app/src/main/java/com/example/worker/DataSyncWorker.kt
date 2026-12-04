package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.DataPulseApplication
import java.util.concurrent.TimeUnit

class DataSyncWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val container = (applicationContext as DataPulseApplication).container
    return try {
      container.usageRepository.syncAndPersistSnapshot(forceBackfill = false)
      Result.success()
    } catch (_: Exception) {
      Result.retry()
    }
  }

  companion object {
    private const val PERIODIC_WORK_NAME = "datapulse_periodic_telemetry_sync"
    private const val IMMEDIATE_WORK_NAME = "datapulse_immediate_telemetry_sync"

    fun schedulePeriodicSync(context: Context) {
      val constraints = Constraints.Builder().setRequiresBatteryNotLow(false).build()
      val request =
        PeriodicWorkRequestBuilder<DataSyncWorker>(15, TimeUnit.MINUTES)
          .setConstraints(constraints)
          .build()

      WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork(
          PERIODIC_WORK_NAME,
          ExistingPeriodicWorkPolicy.KEEP,
          request,
        )
    }

    fun triggerImmediateSync(context: Context) {
      val request = OneTimeWorkRequestBuilder<DataSyncWorker>().build()
      WorkManager.getInstance(context)
        .enqueueUniqueWork(
          IMMEDIATE_WORK_NAME,
          ExistingWorkPolicy.REPLACE,
          request,
        )
    }
  }
}
