package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.system.PackageResolver
import com.example.model.AppUsageSummary
import com.example.model.DataBucket
import com.example.model.NetworkFilter
import com.example.ui.components.AppIconBadge
import com.example.ui.components.DualSeriesTelemetryChart
import com.example.ui.theme.MobileAmber
import com.example.ui.theme.MobileAmberContainer
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetrySurface
import com.example.ui.theme.TelemetrySurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanContainer
import com.example.util.TelemetryFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailBottomSheet(
  app: AppUsageSummary,
  hourlyBuckets: List<DataBucket>,
  dailyBuckets: List<DataBucket>,
  isLoading: Boolean,
  packageResolver: PackageResolver,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showDailyTab by remember(app.uid) { mutableStateOf(false) }
  var selectedBarIndex by remember(app.uid, showDailyTab) { mutableStateOf<Int?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = TelemetrySurface,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AppIconBadge(
          uid = app.uid,
          appName = app.appName,
          isSystemOrSpecial = app.isSystemOrSpecial,
          packageResolver = packageResolver,
          size = 52.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = app.appName,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${app.packageName} • UID ${app.uid}",
            style = MonoMetricSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("close_app_detail_button"),
        ) {
          Text(stringResource(R.string.action_done), color = WifiCyan)
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        NetworkBreakdownCard(
          title = stringResource(R.string.wifi_label),
          icon = Icons.Rounded.Wifi,
          rxBytes = app.wifiRxBytes,
          txBytes = app.wifiTxBytes,
          accentColor = WifiCyan,
          containerColor = WifiCyanContainer,
          modifier = Modifier.weight(1f),
        )
        NetworkBreakdownCard(
          title = stringResource(R.string.mobile_label),
          icon = Icons.Rounded.CellTower,
          rxBytes = app.mobileRxBytes,
          txBytes = app.mobileTxBytes,
          accentColor = MobileAmber,
          containerColor = MobileAmberContainer,
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = !showDailyTab,
          onClick = { showDailyTab = false },
          label = { Text(stringResource(R.string.app_detail_today_hourly)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = WifiCyanContainer,
            selectedLabelColor = WifiCyan,
          ),
          modifier = Modifier.testTag("app_detail_hourly_tab"),
        )
        FilterChip(
          selected = showDailyTab,
          onClick = { showDailyTab = true },
          label = { Text(stringResource(R.string.app_detail_14d_history)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = WifiCyanContainer,
            selectedLabelColor = WifiCyan,
          ),
          modifier = Modifier.testTag("app_detail_14d_tab"),
        )
      }

      if (isLoading && !showDailyTab) {
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
          modifier = Modifier.fillMaxWidth(),
          color = WifiCyan,
          trackColor = TelemetrySurfaceElevated,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      DualSeriesTelemetryChart(
        buckets = if (showDailyTab) dailyBuckets else hourlyBuckets,
        networkFilter = NetworkFilter.ALL,
        selectedIndex = selectedBarIndex,
        onSelectBucket = { idx ->
          selectedBarIndex = if (selectedBarIndex == idx) null else idx
        },
        unitSuffix = if (showDailyTab) "/d" else "/hr",
      )
    }
  }
}

@Composable
private fun NetworkBreakdownCard(
  title: String,
  icon: ImageVector,
  rxBytes: Long,
  txBytes: Long,
  accentColor: Color,
  containerColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(TelemetrySurfaceElevated)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(14.dp))
      .padding(14.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = accentColor,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = title.uppercase(),
        style = MonoMetricSmall,
        color = accentColor,
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = TelemetryFormatters.formatBytes(rxBytes + txBytes),
      style = MonoMetricLarge,
      color = TextPrimary,
    )
    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(9.dp))
        .background(containerColor.copy(alpha = 0.45f))
        .padding(horizontal = 9.dp, vertical = 7.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
          Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = accentColor, modifier = Modifier.size(11.dp))
          Text(stringResource(R.string.app_detail_rx), style = MonoMetricSmall, color = TextMuted)
        }
        Text(TelemetryFormatters.formatBytes(rxBytes), style = MonoMetricMedium, color = TextPrimary)
      }
      Column(horizontalAlignment = Alignment.End) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
          Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = TextMuted, modifier = Modifier.size(11.dp))
          Text(stringResource(R.string.app_detail_tx), style = MonoMetricSmall, color = TextMuted)
        }
        Text(TelemetryFormatters.formatBytes(txBytes), style = MonoMetricMedium, color = TextPrimary)
      }
    }
  }
}
