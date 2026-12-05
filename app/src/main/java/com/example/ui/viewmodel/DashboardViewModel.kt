package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.UsageRepository
import com.example.data.system.PackageResolver
import com.example.model.AlertSettings
import com.example.model.AppSortOption
import com.example.model.AppUsageSummary
import com.example.model.DataBucket
import com.example.model.NetworkFilter
import com.example.model.TimeRange
import com.example.model.TodayUsageTotals
import com.example.util.DashboardInsights
import com.example.util.TelemetryInsightsEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class DashboardUiState(
  val hasUsagePermission: Boolean = false,
  val todayTotals: TodayUsageTotals = TodayUsageTotals(),
  val alertSettings: AlertSettings = AlertSettings(),
  val insights: DashboardInsights = DashboardInsights(),
  val timeRange: TimeRange = TimeRange.TODAY_HOURLY,
  val networkFilter: NetworkFilter = NetworkFilter.ALL,
  val sortOption: AppSortOption = AppSortOption.TOTAL_DESC,
  val searchQuery: String = "",
  val includeSystemApps: Boolean = false,
  val hiddenSystemAppCount: Int = 0,
  val totalAppsTrafficBytes: Long = 0L,
  val chartBuckets: List<DataBucket> = emptyList(),
  val apps: List<AppUsageSummary> = emptyList(),
  val selectedBucketIndex: Int? = null,
  val isSyncing: Boolean = false,
  val selectedApp: AppUsageSummary? = null,
  val selectedAppHourly: List<DataBucket> = emptyList(),
  val selectedAppDaily: List<DataBucket> = emptyList(),
  val isLoadingAppDetail: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
  private val repository: UsageRepository,
  val packageResolver: PackageResolver,
) : ViewModel() {

  private val hasPermissionFlow = MutableStateFlow(repository.hasUsagePermission())
  private val timeRangeFlow = MutableStateFlow(TimeRange.TODAY_HOURLY)
  private val networkFilterFlow = MutableStateFlow(NetworkFilter.ALL)
  private val sortOptionFlow = MutableStateFlow(AppSortOption.TOTAL_DESC)
  private val searchQueryFlow = MutableStateFlow("")
  private val includeSystemFlow = MutableStateFlow(false)
  private val selectedBucketIndexFlow = MutableStateFlow<Int?>(null)
  private val isSyncingFlow = MutableStateFlow(false)

  private val selectedAppFlow = MutableStateFlow<AppUsageSummary?>(null)
  private val selectedAppHourlyFlow = MutableStateFlow<List<DataBucket>>(emptyList())
  private val isLoadingAppDetailFlow = MutableStateFlow(false)

  private var pollingJob: Job? = null
  private var appDetailJob: Job? = null

  private val chartBucketsFlow =
    timeRangeFlow.flatMapLatest { range ->
      when (range) {
        TimeRange.TODAY_HOURLY -> repository.observeTodayHourlyBuckets()
        TimeRange.DAYS_7 -> repository.observeDailyBuckets(7)
        TimeRange.DAYS_30 -> repository.observeDailyBuckets(30)
      }
    }

  private val rawAppsFlow =
    timeRangeFlow.flatMapLatest { range ->
      when (range) {
        TimeRange.TODAY_HOURLY -> repository.observeAppsForRange(1)
        TimeRange.DAYS_7 -> repository.observeAppsForRange(7)
        TimeRange.DAYS_30 -> repository.observeAppsForRange(30)
      }
    }

  private val selectedAppDailyFlow =
    selectedAppFlow.flatMapLatest { app ->
      if (app == null) MutableStateFlow(emptyList())
      else repository.observeAppDailyHistory(app.uid, days = 14)
    }

  private val filterControlsFlow =
    combine(
      timeRangeFlow,
      networkFilterFlow,
      sortOptionFlow,
      searchQueryFlow,
      includeSystemFlow,
    ) { range, netFilter, sort, query, includeSys ->
      FilterControls(range, netFilter, sort, query, includeSys)
    }

  private val appDetailFlow =
    combine(
      selectedAppFlow,
      selectedAppHourlyFlow,
      selectedAppDailyFlow,
      isLoadingAppDetailFlow,
    ) { app, hourly, daily, loading ->
      AppDetailState(app, hourly, daily, loading)
    }

  private val baseDataFlow =
    combine(
      hasPermissionFlow,
      repository.observeTodayTotals(),
      repository.settingsFlow,
      chartBucketsFlow,
      rawAppsFlow,
    ) { hasPerm, totals, settings, buckets, apps ->
      BaseData(hasPerm, totals, settings, buckets, apps)
    }

  val uiState: StateFlow<DashboardUiState> =
    combine(
      baseDataFlow,
      filterControlsFlow,
      selectedBucketIndexFlow,
      isSyncingFlow,
      appDetailFlow,
    ) { base, controls, selectedBucketIdx, isSyncing, appDetail ->
      val appsWithTraffic = base.apps.filter { it.totalFor(controls.networkFilter) > 0L }
      val hiddenSystemCount = appsWithTraffic.count { it.isSystemOrSpecial }

      val filteredApps =
        appsWithTraffic
          .asSequence()
          .filter { controls.includeSystemApps || !it.isSystemOrSpecial }
          .filter { app ->
            val q = controls.searchQuery.trim()
            if (q.isEmpty()) true
            else app.appName.contains(q, ignoreCase = true) ||
              app.packageName.contains(q, ignoreCase = true)
          }
          .sortedWith(comparatorFor(controls.sortOption))
          .toList()

      val totalAppsBytes =
        appsWithTraffic
          .filter { controls.includeSystemApps || !it.isSystemOrSpecial }
          .sumOf { it.totalFor(controls.networkFilter) }

      val insights =
        TelemetryInsightsEngine.computeDashboardInsights(
          buckets = base.buckets,
          filter = controls.networkFilter,
          todayTotals = base.todayTotals,
          settings = base.settings,
        )

      val clampedBucketIdx =
        selectedBucketIdx?.takeIf { it in base.buckets.indices }

      DashboardUiState(
        hasUsagePermission = base.hasPermission,
        todayTotals = base.todayTotals,
        alertSettings = base.settings,
        insights = insights,
        timeRange = controls.timeRange,
        networkFilter = controls.networkFilter,
        sortOption = controls.sortOption,
        searchQuery = controls.searchQuery,
        includeSystemApps = controls.includeSystemApps,
        hiddenSystemAppCount = hiddenSystemCount,
        totalAppsTrafficBytes = totalAppsBytes,
        chartBuckets = base.buckets,
        apps = filteredApps,
        selectedBucketIndex = clampedBucketIdx,
        isSyncing = isSyncing,
        selectedApp = appDetail.app,
        selectedAppHourly = appDetail.hourly,
        selectedAppDaily = appDetail.daily,
        isLoadingAppDetail = appDetail.isLoading,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = DashboardUiState(hasUsagePermission = repository.hasUsagePermission()),
    )

  fun onAppResumed() {
    val granted = repository.hasUsagePermission()
    hasPermissionFlow.value = granted
    if (granted) {
      startForegroundPolling()
    } else {
      stopForegroundPolling()
    }
  }

  fun onAppPaused() {
    stopForegroundPolling()
  }

  private fun startForegroundPolling() {
    if (pollingJob?.isActive == true) return
    pollingJob =
      viewModelScope.launch {
        isSyncingFlow.value = true
        try {
          repository.syncAndPersistSnapshot(forceBackfill = false)
        } finally {
          isSyncingFlow.value = false
        }

        while (isActive) {
          delay(3_000L)
          val currentSettings = uiState.value.alertSettings
          val stillGranted = repository.hasUsagePermission()
          hasPermissionFlow.value = stillGranted
          if (!stillGranted) break
          if (currentSettings.livePollingEnabled) {
            repository.refreshLiveTelemetry(persistIfDue = true)
          }
        }
      }
  }

  private fun stopForegroundPolling() {
    pollingJob?.cancel()
    pollingJob = null
  }

  fun syncNow() {
    if (!repository.hasUsagePermission()) {
      hasPermissionFlow.value = false
      return
    }
    viewModelScope.launch {
      isSyncingFlow.value = true
      try {
        repository.syncAndPersistSnapshot(forceBackfill = false)
      } finally {
        isSyncingFlow.value = false
      }
    }
  }

  fun setTimeRange(range: TimeRange) {
    timeRangeFlow.value = range
    selectedBucketIndexFlow.value = null
  }

  fun setNetworkFilter(filter: NetworkFilter) {
    networkFilterFlow.value = filter
  }

  fun setSortOption(option: AppSortOption) {
    sortOptionFlow.value = option
  }

  fun setSearchQuery(query: String) {
    searchQueryFlow.value = sanitizeSearchInput(query)
  }

  fun toggleIncludeSystemApps() {
    includeSystemFlow.value = !includeSystemFlow.value
  }

  fun selectChartBucket(index: Int?) {
    selectedBucketIndexFlow.value =
      if (selectedBucketIndexFlow.value == index) null else index
  }

  fun openAppDetail(app: AppUsageSummary) {
    selectedAppFlow.value = app
    selectedAppHourlyFlow.value = emptyList()
    isLoadingAppDetailFlow.value = true
    appDetailJob?.cancel()
    appDetailJob =
      viewModelScope.launch {
        try {
          val hourly = repository.fetchAppTodayHourly(app.uid)
          if (selectedAppFlow.value?.uid == app.uid) {
            selectedAppHourlyFlow.value = hourly
          }
        } finally {
          if (selectedAppFlow.value?.uid == app.uid) {
            isLoadingAppDetailFlow.value = false
          }
        }
      }
  }

  fun closeAppDetail() {
    appDetailJob?.cancel()
    appDetailJob = null
    selectedAppFlow.value = null
    selectedAppHourlyFlow.value = emptyList()
    isLoadingAppDetailFlow.value = false
  }

  private fun comparatorFor(option: AppSortOption): Comparator<AppUsageSummary> =
    when (option) {
      AppSortOption.TOTAL_DESC -> compareByDescending<AppUsageSummary> { it.combinedTotalBytes }
        .thenBy { it.appName.lowercase() }
      AppSortOption.MOBILE_DESC -> compareByDescending<AppUsageSummary> { it.mobileTotalBytes }
        .thenByDescending { it.combinedTotalBytes }
      AppSortOption.WIFI_DESC -> compareByDescending<AppUsageSummary> { it.wifiTotalBytes }
        .thenByDescending { it.combinedTotalBytes }
      AppSortOption.NAME_ASC -> compareBy<AppUsageSummary> { it.appName.lowercase() }
    }

  private data class FilterControls(
    val timeRange: TimeRange,
    val networkFilter: NetworkFilter,
    val sortOption: AppSortOption,
    val searchQuery: String,
    val includeSystemApps: Boolean,
  )

  private data class AppDetailState(
    val app: AppUsageSummary?,
    val hourly: List<DataBucket>,
    val daily: List<DataBucket>,
    val isLoading: Boolean,
  )

  private data class BaseData(
    val hasPermission: Boolean,
    val todayTotals: TodayUsageTotals,
    val settings: AlertSettings,
    val buckets: List<DataBucket>,
    val apps: List<AppUsageSummary>,
  )

  companion object {
    fun sanitizeSearchInput(raw: String): String {
      return raw.filter { !it.isISOControl() }.take(80)
    }
  }

  class Factory(
    private val repository: UsageRepository,
    private val packageResolver: PackageResolver,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return DashboardViewModel(repository, packageResolver) as T
    }
  }
}
