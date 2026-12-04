package com.example

import android.app.Application
import android.content.Context
import com.example.data.local.DataPulseDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.UsageRepository
import com.example.data.system.NetworkStatsDataSource
import com.example.data.system.PackageResolver
import com.example.data.system.UsagePermissionChecker
import com.example.notifications.NotificationHelper
import com.example.notifications.ThresholdEvaluator
import com.example.worker.DataSyncWorker

class AppContainer(context: Context) {
  private val database = DataPulseDatabase.getInstance(context)
  val permissionChecker = UsagePermissionChecker(context)
  val packageResolver = PackageResolver(context)
  val networkStatsDataSource = NetworkStatsDataSource(context)
  val settingsDataStore = SettingsDataStore(context)
  val notificationHelper = NotificationHelper(context)
  private val thresholdEvaluator = ThresholdEvaluator(settingsDataStore, notificationHelper)

  val usageRepository =
    UsageRepository(
      usageDao = database.usageDao(),
      networkStatsDataSource = networkStatsDataSource,
      packageResolver = packageResolver,
      permissionChecker = permissionChecker,
      settingsDataStore = settingsDataStore,
      thresholdEvaluator = thresholdEvaluator,
    )
}

class DataPulseApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    container.notificationHelper.ensureChannelExists()
    DataSyncWorker.schedulePeriodicSync(this)
  }
}
