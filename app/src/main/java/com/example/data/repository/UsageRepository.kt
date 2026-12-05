package com.example.data.repository

import com.example.data.local.AppUsageRecordEntity
import com.example.data.local.DailyDeviceUsageEntity
import com.example.data.local.HourlyDeviceUsageEntity
import com.example.data.local.UsageDao
import com.example.data.preferences.SettingsDataStore
import com.example.data.system.NetworkStatsDataSource
import com.example.data.system.PackageResolver
import com.example.data.system.UsagePermissionChecker
import com.example.model.AlertSettings
import com.example.model.AppUsageSummary
import com.example.model.DataBucket
import com.example.model.TodayUsageTotals
import com.example.notifications.ThresholdEvaluator
import com.example.util.TelemetryTimeHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class UsageRepository(
  private val usageDao: UsageDao,
  private val networkStatsDataSource: NetworkStatsDataSource,
  private val packageResolver: PackageResolver,
  private val permissionChecker: UsagePermissionChecker,
  private val settingsDataStore: SettingsDataStore,
  private val thresholdEvaluator: ThresholdEvaluator,
) {

  private val syncMutex = Mutex()
  @Volatile private var lastPersistTimestampMs = 0L

  private val activeDateKeyFlow = MutableStateFlow(TelemetryTimeHelper.todayDateKey())

  private val _liveTodayTotals = MutableStateFlow(TodayUsageTotals())
  val liveTodayTotals: StateFlow<TodayUsageTotals> = _liveTodayTotals.asStateFlow()

  private val _liveTodayApps = MutableStateFlow<List<AppUsageSummary>>(emptyList())

  private val _liveTodayHourly = MutableStateFlow<List<DataBucket>>(emptyList())

  val settingsFlow: Flow<AlertSettings> = settingsDataStore.alertSettings

  val storedDaysCountFlow: Flow<Int> = usageDao.observeDailyRecordCount()

  fun hasUsagePermission(): Boolean = permissionChecker.hasUsageStatsPermission()

  private fun checkAndRolloverDay(nowMs: Long = System.currentTimeMillis()) {
    val currentKey = TelemetryTimeHelper.todayDateKey(nowMs)
    if (activeDateKeyFlow.value != currentKey) {
      activeDateKeyFlow.value = currentKey
      lastPersistTimestampMs = 0L
      _liveTodayHourly.value = emptyList()
      _liveTodayApps.value = emptyList()
    }
  }

  fun observeTodayHourlyBuckets(): Flow<List<DataBucket>> {
    return activeDateKeyFlow.flatMapLatest { todayKey ->
      combine(usageDao.observeHourlyForDate(todayKey), _liveTodayHourly) { dbRows, liveRows ->
        if (liveRows.isNotEmpty()) {
          liveRows
        } else {
          dbRows.map { entity ->
            DataBucket(
              id = "${entity.dateKey}_${entity.hour}",
              label = TelemetryTimeHelper.hourLabel(entity.hour),
              detailLabel = TelemetryTimeHelper.hourDetailLabel(entity.hour),
              timestampMs = entity.hourStartMs,
              mobileRxBytes = entity.mobileRxBytes,
              mobileTxBytes = entity.mobileTxBytes,
              wifiRxBytes = entity.wifiRxBytes,
              wifiTxBytes = entity.wifiTxBytes,
            )
          }
        }
      }
    }
  }

  fun observeDailyBuckets(days: Int): Flow<List<DataBucket>> {
    return activeDateKeyFlow.flatMapLatest { todayKey ->
      val startKey = TelemetryTimeHelper.dateKeyDaysAgo(days - 1)
      combine(usageDao.observeDailySince(startKey), _liveTodayTotals) { dbRows, liveToday ->
        val rowMap = dbRows.associateBy { it.dateKey }
        (days - 1 downTo 0).map { offset ->
          val dayStart = TelemetryTimeHelper.startOfDayMs(offset)
          val cal = Calendar.getInstance().apply { timeInMillis = dayStart }
          val key = TelemetryTimeHelper.dateKeyFor(cal)
          val row = rowMap[key]

          val mobileRx: Long
          val mobileTx: Long
          val wifiRx: Long
          val wifiTx: Long
          if (key == todayKey && liveToday.lastSyncedAtMs > 0L) {
            mobileRx = liveToday.mobileRxBytes
            mobileTx = liveToday.mobileTxBytes
            wifiRx = liveToday.wifiRxBytes
            wifiTx = liveToday.wifiTxBytes
          } else {
            mobileRx = row?.mobileRxBytes ?: 0L
            mobileTx = row?.mobileTxBytes ?: 0L
            wifiRx = row?.wifiRxBytes ?: 0L
            wifiTx = row?.wifiTxBytes ?: 0L
          }

          DataBucket(
            id = key,
            label =
              if (days <= 7) TelemetryTimeHelper.shortDayLabel(dayStart)
              else TelemetryTimeHelper.mediumDateLabel(dayStart),
            detailLabel = TelemetryTimeHelper.mediumDateLabel(dayStart),
            timestampMs = dayStart,
            mobileRxBytes = mobileRx,
            mobileTxBytes = mobileTx,
            wifiRxBytes = wifiRx,
            wifiTxBytes = wifiTx,
          )
        }
      }
    }
  }

  fun observeAppsForRange(days: Int): Flow<List<AppUsageSummary>> {
    return activeDateKeyFlow.flatMapLatest { todayKey ->
      val startKey = TelemetryTimeHelper.dateKeyDaysAgo((days - 1).coerceAtLeast(0))
      combine(usageDao.observeAppsSince(startKey), _liveTodayApps) { dbRecords, liveApps ->
        if (days <= 1 && liveApps.isNotEmpty()) {
          liveApps
        } else {
          val grouped = HashMap<Int, AppAccumulator>()
          dbRecords.filter { it.dateKey != todayKey }.forEach { rec ->
            val acc =
              grouped.getOrPut(rec.uid) {
                AppAccumulator(
                  uid = rec.uid,
                  packageName = rec.packageName,
                  appName = rec.appName,
                  isSystemOrSpecial = rec.isSystemOrSpecial,
                )
              }
            acc.mobileRx += rec.mobileRxBytes
            acc.mobileTx += rec.mobileTxBytes
            acc.wifiRx += rec.wifiRxBytes
            acc.wifiTx += rec.wifiTxBytes
            if (rec.updatedAtMs > acc.updatedAtMs) acc.updatedAtMs = rec.updatedAtMs
          }

          if (liveApps.isNotEmpty()) {
            liveApps.forEach { app ->
              val acc =
                grouped.getOrPut(app.uid) {
                  AppAccumulator(
                    uid = app.uid,
                    packageName = app.packageName,
                    appName = app.appName,
                    isSystemOrSpecial = app.isSystemOrSpecial,
                  )
                }
              acc.mobileRx += app.mobileRxBytes
              acc.mobileTx += app.mobileTxBytes
              acc.wifiRx += app.wifiRxBytes
              acc.wifiTx += app.wifiTxBytes
              if (app.lastSyncedAtMs > acc.updatedAtMs) acc.updatedAtMs = app.lastSyncedAtMs
            }
          } else {
            dbRecords.filter { it.dateKey == todayKey }.forEach { rec ->
              val acc =
                grouped.getOrPut(rec.uid) {
                  AppAccumulator(
                    uid = rec.uid,
                    packageName = rec.packageName,
                    appName = rec.appName,
                    isSystemOrSpecial = rec.isSystemOrSpecial,
                  )
                }
              acc.mobileRx += rec.mobileRxBytes
              acc.mobileTx += rec.mobileTxBytes
              acc.wifiRx += rec.wifiRxBytes
              acc.wifiTx += rec.wifiTxBytes
              if (rec.updatedAtMs > acc.updatedAtMs) acc.updatedAtMs = rec.updatedAtMs
            }
          }

          grouped.values.map {
            AppUsageSummary(
              uid = it.uid,
              packageName = it.packageName,
              appName = it.appName,
              isSystemOrSpecial = it.isSystemOrSpecial,
              mobileRxBytes = it.mobileRx,
              mobileTxBytes = it.mobileTx,
              wifiRxBytes = it.wifiRx,
              wifiTxBytes = it.wifiTx,
              lastSyncedAtMs = it.updatedAtMs,
            )
          }
        }
      }
    }
  }

  fun observeTodayTotals(): Flow<TodayUsageTotals> {
    return activeDateKeyFlow.flatMapLatest { todayKey ->
      val startKey = TelemetryTimeHelper.dateKeyDaysAgo(31)
      combine(
        usageDao.observeDailySince(startKey),
        settingsFlow,
        _liveTodayTotals,
      ) { dbDays, settings, liveToday ->
        val nowMs = System.currentTimeMillis()
        val cycleStartKey = TelemetryTimeHelper.startOfBillingCycleKey(settings.billingCycleDay, nowMs)

        val pastCycleRows = dbDays.filter { it.dateKey >= cycleStartKey && it.dateKey < todayKey }
        val pastMobile = pastCycleRows.sumOf { it.mobileRxBytes + it.mobileTxBytes }
        val pastWifi = pastCycleRows.sumOf { it.wifiRxBytes + it.wifiTxBytes }

        val todayDb = dbDays.find { it.dateKey == todayKey }
        val mRx = if (liveToday.lastSyncedAtMs > 0L) liveToday.mobileRxBytes else (todayDb?.mobileRxBytes ?: 0L)
        val mTx = if (liveToday.lastSyncedAtMs > 0L) liveToday.mobileTxBytes else (todayDb?.mobileTxBytes ?: 0L)
        val wRx = if (liveToday.lastSyncedAtMs > 0L) liveToday.wifiRxBytes else (todayDb?.wifiRxBytes ?: 0L)
        val wTx = if (liveToday.lastSyncedAtMs > 0L) liveToday.wifiTxBytes else (todayDb?.wifiTxBytes ?: 0L)

        val activeNet =
          if (liveToday.lastSyncedAtMs > 0L) liveToday.activeNetwork
          else networkStatsDataSource.getActiveNetworkType()

        TodayUsageTotals(
          mobileRxBytes = mRx,
          mobileTxBytes = mTx,
          wifiRxBytes = wRx,
          wifiTxBytes = wTx,
          cycleMobileBytes = pastMobile + mRx + mTx,
          cycleWifiBytes = pastWifi + wRx + wTx,
          activeNetwork = activeNet,
          lastSyncedAtMs = liveToday.lastSyncedAtMs.takeIf { it > 0L } ?: (todayDb?.updatedAtMs ?: 0L),
        )
      }
    }
  }

  fun observeAppDailyHistory(uid: Int, days: Int = 14): Flow<List<DataBucket>> {
    return activeDateKeyFlow.flatMapLatest {
      val startKey = TelemetryTimeHelper.dateKeyDaysAgo(days - 1)
      usageDao.observeHistoryForUid(uid, startKey).map { rows ->
        val rowMap = rows.associateBy { it.dateKey }
        (days - 1 downTo 0).map { offset ->
          val dayStart = TelemetryTimeHelper.startOfDayMs(offset)
          val cal = Calendar.getInstance().apply { timeInMillis = dayStart }
          val key = TelemetryTimeHelper.dateKeyFor(cal)
          val row = rowMap[key]
          DataBucket(
            id = key,
            label = TelemetryTimeHelper.shortDayLabel(dayStart),
            detailLabel = TelemetryTimeHelper.mediumDateLabel(dayStart),
            timestampMs = dayStart,
            mobileRxBytes = row?.mobileRxBytes ?: 0L,
            mobileTxBytes = row?.mobileTxBytes ?: 0L,
            wifiRxBytes = row?.wifiRxBytes ?: 0L,
            wifiTxBytes = row?.wifiTxBytes ?: 0L,
          )
        }
      }
    }
  }

  suspend fun fetchAppTodayHourly(uid: Int): List<DataBucket> =
    withContext(Dispatchers.IO) {
      if (!hasUsagePermission()) return@withContext emptyList()
      val nowMs = System.currentTimeMillis()
      val todayStart = TelemetryTimeHelper.startOfDayMs(0, nowMs)
      val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
      val currentHour = cal.get(Calendar.HOUR_OF_DAY)
      (0..currentHour).map { hour ->
        val hStart = todayStart + hour * 3_600_000L
        val hEnd = minOf(hStart + 3_600_000L, nowMs)
        val raw = networkStatsDataSource.querySingleUidDeviceTraffic(uid, hStart, hEnd)
        DataBucket(
          id = "${uid}_$hour",
          label = TelemetryTimeHelper.hourLabel(hour),
          detailLabel = TelemetryTimeHelper.hourDetailLabel(hour),
          timestampMs = hStart,
          mobileRxBytes = raw.mobileRxBytes,
          mobileTxBytes = raw.mobileTxBytes,
          wifiRxBytes = raw.wifiRxBytes,
          wifiTxBytes = raw.wifiTxBytes,
        )
      }
    }

  suspend fun refreshLiveTelemetry(persistIfDue: Boolean = false) {
    val nowMs = System.currentTimeMillis()
    checkAndRolloverDay(nowMs)

    if (!hasUsagePermission()) {
      _liveTodayTotals.value =
        TodayUsageTotals(activeNetwork = networkStatsDataSource.getActiveNetworkType())
      return
    }

    val shouldPersist = persistIfDue && (nowMs - lastPersistTimestampMs >= 30_000L)
    if (shouldPersist) {
      syncAndPersistSnapshot(forceBackfill = false)
      return
    }

    withContext(Dispatchers.IO) {
      val todayStart = TelemetryTimeHelper.startOfDayMs(0, nowMs)
      val todayKey = TelemetryTimeHelper.todayDateKey(nowMs)
      val activeNet = networkStatsDataSource.getActiveNetworkType()
      val todayTraffic = networkStatsDataSource.queryDeviceTraffic(todayStart, nowMs)
      val hourlyBuckets = queryHourlyBucketsForToday(todayKey, todayStart, nowMs)
      val rawApps = networkStatsDataSource.queryPerUidTraffic(todayStart, nowMs)
      val resolvedApps = mapRawApps(rawApps, nowMs)

      _liveTodayHourly.value = hourlyBuckets
      _liveTodayApps.value = resolvedApps
      _liveTodayTotals.value =
        _liveTodayTotals.value.copy(
          mobileRxBytes = todayTraffic.mobileRxBytes,
          mobileTxBytes = todayTraffic.mobileTxBytes,
          wifiRxBytes = todayTraffic.wifiRxBytes,
          wifiTxBytes = todayTraffic.wifiTxBytes,
          activeNetwork = activeNet,
          lastSyncedAtMs = nowMs,
        )
    }
  }

  suspend fun syncAndPersistSnapshot(forceBackfill: Boolean = false): Boolean =
    syncMutex.withLock {
      val nowMs = System.currentTimeMillis()
      checkAndRolloverDay(nowMs)
      if (!hasUsagePermission()) return@withLock false

      withContext(Dispatchers.IO) {
        val todayStart = TelemetryTimeHelper.startOfDayMs(0, nowMs)
        val todayKey = TelemetryTimeHelper.todayDateKey(nowMs)
        val activeNet = networkStatsDataSource.getActiveNetworkType()

        val existingDays = usageDao.getDailyRecordCount()
        val daysToSync = if (forceBackfill || existingDays < 7) 30 else 2

        val hourlyEntities = ArrayList<HourlyDeviceUsageEntity>(24)
        val hourlyBuckets = queryHourlyBucketsForToday(todayKey, todayStart, nowMs)
        hourlyBuckets.forEachIndexed { hourIndex, bucket ->
          hourlyEntities.add(
            HourlyDeviceUsageEntity(
              dateKey = todayKey,
              hour = hourIndex,
              hourStartMs = bucket.timestampMs,
              mobileRxBytes = bucket.mobileRxBytes,
              mobileTxBytes = bucket.mobileTxBytes,
              wifiRxBytes = bucket.wifiRxBytes,
              wifiTxBytes = bucket.wifiTxBytes,
              updatedAtMs = nowMs,
            )
          )
        }

        val dailyEntities = ArrayList<DailyDeviceUsageEntity>(daysToSync)
        val appEntities = ArrayList<AppUsageRecordEntity>()

        var todayDeviceMobileRx = 0L
        var todayDeviceMobileTx = 0L
        var todayDeviceWifiRx = 0L
        var todayDeviceWifiTx = 0L
        var todayResolvedApps: List<AppUsageSummary> = emptyList()

        for (offset in 0 until daysToSync) {
          val dayStart = TelemetryTimeHelper.startOfDayMs(offset, nowMs)
          val dayEnd = if (offset == 0) nowMs else (dayStart + 86_400_000L)
          val cal = Calendar.getInstance().apply { timeInMillis = dayStart }
          val key = TelemetryTimeHelper.dateKeyFor(cal)

          val deviceTraffic = networkStatsDataSource.queryDeviceTraffic(dayStart, dayEnd)
          dailyEntities.add(
            DailyDeviceUsageEntity(
              dateKey = key,
              dayStartMs = dayStart,
              mobileRxBytes = deviceTraffic.mobileRxBytes,
              mobileTxBytes = deviceTraffic.mobileTxBytes,
              wifiRxBytes = deviceTraffic.wifiRxBytes,
              wifiTxBytes = deviceTraffic.wifiTxBytes,
              updatedAtMs = nowMs,
            )
          )

          if (offset == 0) {
            todayDeviceMobileRx = deviceTraffic.mobileRxBytes
            todayDeviceMobileTx = deviceTraffic.mobileTxBytes
            todayDeviceWifiRx = deviceTraffic.wifiRxBytes
            todayDeviceWifiTx = deviceTraffic.wifiTxBytes
          }

          if (offset < 14 || forceBackfill || existingDays < 7) {
            val rawApps = networkStatsDataSource.queryPerUidTraffic(dayStart, dayEnd)
            val summaries = mapRawApps(rawApps, nowMs)
            if (offset == 0) {
              todayResolvedApps = summaries
            }
            summaries.forEach { app ->
              appEntities.add(
                AppUsageRecordEntity(
                  dateKey = key,
                  uid = app.uid,
                  packageName = app.packageName,
                  appName = app.appName,
                  isSystemOrSpecial = app.isSystemOrSpecial,
                  mobileRxBytes = app.mobileRxBytes,
                  mobileTxBytes = app.mobileTxBytes,
                  wifiRxBytes = app.wifiRxBytes,
                  wifiTxBytes = app.wifiTxBytes,
                  updatedAtMs = nowMs,
                )
              )
            }
          }
        }

        usageDao.saveSnapshot(
          hourly = hourlyEntities,
          daily = dailyEntities,
          apps = appEntities,
        )

        lastPersistTimestampMs = nowMs
        _liveTodayHourly.value = hourlyBuckets
        _liveTodayApps.value = todayResolvedApps

        val settings = settingsDataStore.getCurrentSettings()
        val cycleStartKey = TelemetryTimeHelper.startOfBillingCycleKey(settings.billingCycleDay, nowMs)
        val cycleRows = usageDao.getDailySince(cycleStartKey)
        val cycleMobile = cycleRows.sumOf { it.mobileRxBytes + it.mobileTxBytes }
        val cycleWifi = cycleRows.sumOf { it.wifiRxBytes + it.wifiTxBytes }

        val updatedTotals =
          TodayUsageTotals(
            mobileRxBytes = todayDeviceMobileRx,
            mobileTxBytes = todayDeviceMobileTx,
            wifiRxBytes = todayDeviceWifiRx,
            wifiTxBytes = todayDeviceWifiTx,
            cycleMobileBytes = cycleMobile,
            cycleWifiBytes = cycleWifi,
            activeNetwork = activeNet,
            lastSyncedAtMs = nowMs,
          )
        _liveTodayTotals.value = updatedTotals

        thresholdEvaluator.evaluateAndNotify(
          totals = updatedTotals,
          settings = settings,
          nowMs = nowMs,
        )

        true
      }
    }

  private suspend fun queryHourlyBucketsForToday(
    todayKey: String,
    todayStartMs: Long,
    nowMs: Long,
  ): List<DataBucket> {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
    val currentHour = cal.get(Calendar.HOUR_OF_DAY)
    return (0..currentHour).map { hour ->
      val hStart = todayStartMs + hour * 3_600_000L
      val hEnd = minOf(hStart + 3_600_000L, nowMs)
      val raw = networkStatsDataSource.queryDeviceTraffic(hStart, hEnd)
      DataBucket(
        id = "${todayKey}_$hour",
        label = TelemetryTimeHelper.hourLabel(hour),
        detailLabel = TelemetryTimeHelper.hourDetailLabel(hour),
        timestampMs = hStart,
        mobileRxBytes = raw.mobileRxBytes,
        mobileTxBytes = raw.mobileTxBytes,
        wifiRxBytes = raw.wifiRxBytes,
        wifiTxBytes = raw.wifiTxBytes,
      )
    }
  }

  private fun mapRawApps(rawApps: List<com.example.data.system.RawUidTraffic>, nowMs: Long): List<AppUsageSummary> {
    return rawApps.map { raw ->
      val resolved = packageResolver.resolve(raw.uid)
      AppUsageSummary(
        uid = raw.uid,
        packageName = resolved.packageName,
        appName = resolved.appName,
        isSystemOrSpecial = resolved.isSystemOrSpecial,
        mobileRxBytes = raw.mobileRxBytes,
        mobileTxBytes = raw.mobileTxBytes,
        wifiRxBytes = raw.wifiRxBytes,
        wifiTxBytes = raw.wifiTxBytes,
        lastSyncedAtMs = nowMs,
      )
    }
  }

  suspend fun updateSettings(transform: (AlertSettings) -> AlertSettings) {
    settingsDataStore.updateSettings(transform)
    val latestSettings = settingsDataStore.getCurrentSettings()
    val currentTotals = _liveTodayTotals.value
    if (currentTotals.lastSyncedAtMs > 0L) {
      val nowMs = System.currentTimeMillis()
      val todayKey = TelemetryTimeHelper.todayDateKey(nowMs)
      val cycleStartKey = TelemetryTimeHelper.startOfBillingCycleKey(latestSettings.billingCycleDay, nowMs)
      val cycleRows = withContext(Dispatchers.IO) { usageDao.getDailySince(cycleStartKey) }
      val pastCycleRows = cycleRows.filter { it.dateKey < todayKey }
      val evaluatedTotals =
        currentTotals.copy(
          cycleMobileBytes =
            pastCycleRows.sumOf { it.mobileRxBytes + it.mobileTxBytes } + currentTotals.mobileTotalBytes,
          cycleWifiBytes =
            pastCycleRows.sumOf { it.wifiRxBytes + it.wifiTxBytes } + currentTotals.wifiTotalBytes,
        )
      _liveTodayTotals.value = evaluatedTotals
      thresholdEvaluator.evaluateAndNotify(evaluatedTotals, latestSettings, nowMs)
    }
  }

  suspend fun clearHistory() {
    usageDao.clearAllHistory()
    settingsDataStore.clearSentAlerts()
    lastPersistTimestampMs = 0L
    _liveTodayHourly.value = emptyList()
    _liveTodayApps.value = emptyList()
    _liveTodayTotals.value = TodayUsageTotals(activeNetwork = networkStatsDataSource.getActiveNetworkType())
  }
}

private class AppAccumulator(
  val uid: Int,
  val packageName: String,
  val appName: String,
  val isSystemOrSpecial: Boolean,
  var mobileRx: Long = 0L,
  var mobileTx: Long = 0L,
  var wifiRx: Long = 0L,
  var wifiTx: Long = 0L,
  var updatedAtMs: Long = 0L,
)
