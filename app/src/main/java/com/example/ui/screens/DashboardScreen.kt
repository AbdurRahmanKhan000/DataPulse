package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.system.PackageResolver
import com.example.model.AppSortOption
import com.example.model.AppUsageSummary
import com.example.model.NetworkFilter
import com.example.model.TimeRange
import com.example.ui.components.AppConsumptionRow
import com.example.ui.components.CycleOutlookCard
import com.example.ui.components.DualSeriesTelemetryChart
import com.example.ui.components.HeroNetworkCard
import com.example.ui.components.TelemetryTopHeader
import com.example.ui.theme.MobileAmber
import com.example.ui.theme.MobileAmberContainer
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryCanvas
import com.example.ui.theme.TelemetrySurface
import com.example.ui.theme.TelemetrySurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanContainer
import com.example.ui.viewmodel.DashboardUiState
import com.example.util.TelemetryFormatters

@Composable
fun DashboardScreen(
  uiState: DashboardUiState,
  packageResolver: PackageResolver,
  onSyncNow: () -> Unit,
  onTimeRangeChange: (TimeRange) -> Unit,
  onNetworkFilterChange: (NetworkFilter) -> Unit,
  onSortOptionChange: (AppSortOption) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onToggleSystemApps: () -> Unit,
  onSelectBucket: (Int?) -> Unit,
  onAppClick: (AppUsageSummary) -> Unit,
  onDismissAppDetail: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val maxAppBytes = uiState.apps.maxOfOrNull { it.totalFor(uiState.networkFilter) } ?: 0L

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TelemetryCanvas),
  ) {
    val isWideScreen = maxWidth >= 840.dp

    if (isWideScreen) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        LazyColumn(
          modifier = Modifier.weight(1.05f),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
        ) {
          item {
            TelemetryTopHeader(
              activeNetwork = uiState.todayTotals.activeNetwork,
              livePollingEnabled = uiState.alertSettings.livePollingEnabled,
              lastSyncedAtMs = uiState.todayTotals.lastSyncedAtMs,
              isSyncing = uiState.isSyncing,
              onSyncNow = onSyncNow,
            )
          }
          item { CombinedSummaryStrip(uiState = uiState) }
          item {
            HeroCardsRow(
              uiState = uiState,
              onNetworkFilterChange = onNetworkFilterChange,
            )
          }
          item {
            CycleOutlookCard(
              cycleMobileBytes = uiState.todayTotals.cycleMobileBytes,
              cycleWifiBytes = uiState.todayTotals.cycleWifiBytes,
              settings = uiState.alertSettings,
              outlook = uiState.insights.cycleOutlook,
            )
          }
          item {
            ChartTelemetryCard(
              uiState = uiState,
              onTimeRangeChange = onTimeRangeChange,
              onNetworkFilterChange = onNetworkFilterChange,
              onSelectBucket = onSelectBucket,
            )
          }
        }

        LazyColumn(
          modifier = Modifier.weight(0.95f),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
        ) {
          item {
            AppListHeaderControls(
              appCount = uiState.apps.size,
              hiddenSystemCount = uiState.hiddenSystemAppCount,
              searchQuery = uiState.searchQuery,
              sortOption = uiState.sortOption,
              includeSystemApps = uiState.includeSystemApps,
              onSearchQueryChange = onSearchQueryChange,
              onSortOptionChange = onSortOptionChange,
              onToggleSystemApps = onToggleSystemApps,
            )
          }
          if (uiState.apps.isEmpty()) {
            item { EmptyAppsPlaceholder() }
          } else {
            itemsIndexed(uiState.apps, key = { _, app -> app.uid }) { index, app ->
              AppConsumptionRow(
                rank = index + 1,
                app = app,
                maxAppBytes = maxAppBytes,
                totalAppsTrafficBytes = uiState.totalAppsTrafficBytes,
                networkFilter = uiState.networkFilter,
                packageResolver = packageResolver,
                onClick = { onAppClick(app) },
              )
            }
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
      ) {
        item {
          TelemetryTopHeader(
            activeNetwork = uiState.todayTotals.activeNetwork,
            livePollingEnabled = uiState.alertSettings.livePollingEnabled,
            lastSyncedAtMs = uiState.todayTotals.lastSyncedAtMs,
            isSyncing = uiState.isSyncing,
            onSyncNow = onSyncNow,
          )
        }

        item { CombinedSummaryStrip(uiState = uiState) }

        item {
          HeroCardsRow(
            uiState = uiState,
            onNetworkFilterChange = onNetworkFilterChange,
          )
        }

        item {
          CycleOutlookCard(
            cycleMobileBytes = uiState.todayTotals.cycleMobileBytes,
            cycleWifiBytes = uiState.todayTotals.cycleWifiBytes,
            settings = uiState.alertSettings,
            outlook = uiState.insights.cycleOutlook,
          )
        }

        item {
          ChartTelemetryCard(
            uiState = uiState,
            onTimeRangeChange = onTimeRangeChange,
            onNetworkFilterChange = onNetworkFilterChange,
            onSelectBucket = onSelectBucket,
          )
        }

        item {
          AppListHeaderControls(
            appCount = uiState.apps.size,
            hiddenSystemCount = uiState.hiddenSystemAppCount,
            searchQuery = uiState.searchQuery,
            sortOption = uiState.sortOption,
            includeSystemApps = uiState.includeSystemApps,
            onSearchQueryChange = onSearchQueryChange,
            onSortOptionChange = onSortOptionChange,
            onToggleSystemApps = onToggleSystemApps,
          )
        }

        if (uiState.apps.isEmpty()) {
          item { EmptyAppsPlaceholder() }
        } else {
          itemsIndexed(uiState.apps, key = { _, app -> app.uid }) { index, app ->
            AppConsumptionRow(
              rank = index + 1,
              app = app,
              maxAppBytes = maxAppBytes,
              totalAppsTrafficBytes = uiState.totalAppsTrafficBytes,
              networkFilter = uiState.networkFilter,
              packageResolver = packageResolver,
              onClick = { onAppClick(app) },
            )
          }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
      }
    }
  }

  uiState.selectedApp?.let { selectedApp ->
    AppDetailBottomSheet(
      app = selectedApp,
      hourlyBuckets = uiState.selectedAppHourly,
      dailyBuckets = uiState.selectedAppDaily,
      isLoading = uiState.isLoadingAppDetail,
      packageResolver = packageResolver,
      onDismiss = onDismissAppDetail,
    )
  }
}

@Composable
private fun CombinedSummaryStrip(uiState: DashboardUiState) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(TelemetrySurface)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(14.dp))
      .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.DataUsage,
        contentDescription = null,
        tint = WifiCyan,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = stringResource(R.string.today_combined_label),
        style = MaterialTheme.typography.titleSmall,
        color = TextSecondary,
      )
    }
    Text(
      text = TelemetryFormatters.formatBytes(uiState.todayTotals.combinedTotalBytes),
      style = MonoMetricMedium,
      color = TextPrimary,
    )
  }
}

@Composable
private fun HeroCardsRow(
  uiState: DashboardUiState,
  onNetworkFilterChange: (NetworkFilter) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    HeroNetworkCard(
      title = stringResource(R.string.wifi_label),
      icon = Icons.Rounded.Wifi,
      todayTotalBytes = uiState.todayTotals.wifiTotalBytes,
      todayRxBytes = uiState.todayTotals.wifiRxBytes,
      todayTxBytes = uiState.todayTotals.wifiTxBytes,
      headroom = uiState.insights.wifiHeadroom,
      warningPercent = uiState.alertSettings.warningThresholdPercent,
      accentColor = WifiCyan,
      containerColor = WifiCyanContainer,
      isSelected = uiState.networkFilter == NetworkFilter.WIFI,
      onClick = {
        onNetworkFilterChange(
          if (uiState.networkFilter == NetworkFilter.WIFI) NetworkFilter.ALL else NetworkFilter.WIFI
        )
      },
      testTag = "hero_wifi_card",
      modifier = Modifier.weight(1f),
    )

    HeroNetworkCard(
      title = stringResource(R.string.mobile_label),
      icon = Icons.Rounded.CellTower,
      todayTotalBytes = uiState.todayTotals.mobileTotalBytes,
      todayRxBytes = uiState.todayTotals.mobileRxBytes,
      todayTxBytes = uiState.todayTotals.mobileTxBytes,
      headroom = uiState.insights.mobileHeadroom,
      warningPercent = uiState.alertSettings.warningThresholdPercent,
      accentColor = MobileAmber,
      containerColor = MobileAmberContainer,
      isSelected = uiState.networkFilter == NetworkFilter.MOBILE,
      onClick = {
        onNetworkFilterChange(
          if (uiState.networkFilter == NetworkFilter.MOBILE) NetworkFilter.ALL else NetworkFilter.MOBILE
        )
      },
      testTag = "hero_mobile_card",
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun ChartTelemetryCard(
  uiState: DashboardUiState,
  onTimeRangeChange: (TimeRange) -> Unit,
  onNetworkFilterChange: (NetworkFilter) -> Unit,
  onSelectBucket: (Int?) -> Unit,
) {
  val thresholdForChart =
    if (uiState.timeRange != TimeRange.TODAY_HOURLY) {
      when (uiState.networkFilter) {
        NetworkFilter.MOBILE -> uiState.alertSettings.dailyMobileLimitBytes
        NetworkFilter.WIFI -> uiState.alertSettings.dailyWifiLimitBytes
        NetworkFilter.ALL -> null
      }
    } else null

  val unitSuffix = if (uiState.timeRange == TimeRange.TODAY_HOURLY) "/hr" else "/d"

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(TelemetrySurface)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(18.dp))
      .padding(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = stringResource(R.string.chart_title),
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        NetworkFilterChip(
          label = stringResource(R.string.filter_all),
          selected = uiState.networkFilter == NetworkFilter.ALL,
          onClick = { onNetworkFilterChange(NetworkFilter.ALL) },
          testTag = "filter_all_chip",
        )
        NetworkFilterChip(
          label = stringResource(R.string.filter_wifi),
          selected = uiState.networkFilter == NetworkFilter.WIFI,
          onClick = { onNetworkFilterChange(NetworkFilter.WIFI) },
          testTag = "filter_wifi_chip",
        )
        NetworkFilterChip(
          label = stringResource(R.string.filter_mobile),
          selected = uiState.networkFilter == NetworkFilter.MOBILE,
          onClick = { onNetworkFilterChange(NetworkFilter.MOBILE) },
          testTag = "filter_mobile_chip",
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TimeRangeChip(
        label = stringResource(R.string.range_today),
        selected = uiState.timeRange == TimeRange.TODAY_HOURLY,
        onClick = { onTimeRangeChange(TimeRange.TODAY_HOURLY) },
        testTag = "range_today_chip",
      )
      TimeRangeChip(
        label = stringResource(R.string.range_7d),
        selected = uiState.timeRange == TimeRange.DAYS_7,
        onClick = { onTimeRangeChange(TimeRange.DAYS_7) },
        testTag = "range_7d_chip",
      )
      TimeRangeChip(
        label = stringResource(R.string.range_30d),
        selected = uiState.timeRange == TimeRange.DAYS_30,
        onClick = { onTimeRangeChange(TimeRange.DAYS_30) },
        testTag = "range_30d_chip",
      )
    }

    Spacer(modifier = Modifier.height(14.dp))

    DualSeriesTelemetryChart(
      buckets = uiState.chartBuckets,
      networkFilter = uiState.networkFilter,
      selectedIndex = uiState.selectedBucketIndex,
      onSelectBucket = onSelectBucket,
      unitSuffix = unitSuffix,
      thresholdBytes = thresholdForChart,
    )
  }
}

@Composable
private fun TimeRangeChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = WifiCyanContainer,
      selectedLabelColor = WifiCyan,
      containerColor = TelemetrySurfaceElevated,
      labelColor = TextSecondary,
    ),
    border = FilterChipDefaults.filterChipBorder(
      enabled = true,
      selected = selected,
      borderColor = TelemetryBorder,
      selectedBorderColor = WifiCyan.copy(alpha = 0.6f),
    ),
    modifier = Modifier.testTag(testTag),
  )
}

@Composable
private fun NetworkFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = MobileAmberContainer,
      selectedLabelColor = MobileAmber,
      containerColor = TelemetrySurfaceElevated,
      labelColor = TextSecondary,
    ),
    border = FilterChipDefaults.filterChipBorder(
      enabled = true,
      selected = selected,
      borderColor = TelemetryBorder,
      selectedBorderColor = MobileAmber.copy(alpha = 0.6f),
    ),
    modifier = Modifier.testTag(testTag),
  )
}

@Composable
private fun AppListHeaderControls(
  appCount: Int,
  hiddenSystemCount: Int,
  searchQuery: String,
  sortOption: AppSortOption,
  includeSystemApps: Boolean,
  onSearchQueryChange: (String) -> Unit,
  onSortOptionChange: (AppSortOption) -> Unit,
  onToggleSystemApps: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "${stringResource(R.string.apps_header)} ($appCount)",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )

      FilterChip(
        selected = includeSystemApps,
        onClick = onToggleSystemApps,
        label = {
          val suffix = if (!includeSystemApps && hiddenSystemCount > 0) " (+$hiddenSystemCount)" else ""
          Text(
            text = "${stringResource(R.string.include_system_apps)}$suffix",
            style = MaterialTheme.typography.labelMedium,
          )
        },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = WifiCyanContainer,
          selectedLabelColor = WifiCyan,
          containerColor = TelemetrySurface,
          labelColor = TextSecondary,
        ),
        modifier = Modifier.testTag("toggle_system_apps_chip"),
      )
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = onSearchQueryChange,
      placeholder = {
        Text(
          text = stringResource(R.string.search_apps_hint),
          color = TextMuted,
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = null,
          tint = TextSecondary,
        )
      },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = { onSearchQueryChange("") }) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Clear search",
              tint = TextSecondary,
            )
          }
        }
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = TelemetrySurface,
        unfocusedContainerColor = TelemetrySurface,
        focusedBorderColor = WifiCyan,
        unfocusedBorderColor = TelemetryBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("app_search_input"),
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Sort,
        contentDescription = null,
        tint = TextMuted,
        modifier = Modifier.size(16.dp),
      )
      SortChip("Total", sortOption == AppSortOption.TOTAL_DESC) {
        onSortOptionChange(AppSortOption.TOTAL_DESC)
      }
      SortChip("Mobile", sortOption == AppSortOption.MOBILE_DESC) {
        onSortOptionChange(AppSortOption.MOBILE_DESC)
      }
      SortChip("Wi-Fi", sortOption == AppSortOption.WIFI_DESC) {
        onSortOptionChange(AppSortOption.WIFI_DESC)
      }
      SortChip("A–Z", sortOption == AppSortOption.NAME_ASC) {
        onSortOptionChange(AppSortOption.NAME_ASC)
      }
    }
  }
}

@Composable
private fun SortChip(label: String, selected: Boolean, onClick: () -> Unit) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = WifiCyanContainer,
      selectedLabelColor = WifiCyan,
      containerColor = TelemetrySurface,
      labelColor = TextSecondary,
    ),
  )
}

@Composable
private fun EmptyAppsPlaceholder() {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(TelemetrySurface)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(16.dp))
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = Icons.Rounded.Apps,
      contentDescription = null,
      tint = TextMuted,
      modifier = Modifier.size(34.dp),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = stringResource(R.string.empty_apps_title),
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.empty_apps_body),
      style = MaterialTheme.typography.bodySmall,
      color = TextSecondary,
      textAlign = TextAlign.Center,
    )
  }
}
