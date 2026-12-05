package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.MobileAmber
import com.example.ui.theme.MobileAmberContainer
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.StatusCriticalCoral
import com.example.ui.theme.StatusSafeContainer
import com.example.ui.theme.StatusSafeEmerald
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryCanvas
import com.example.ui.theme.TelemetrySurface
import com.example.ui.theme.TelemetrySurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanContainer
import com.example.ui.viewmodel.SettingsUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  uiState: SettingsUiState,
  onAlertsEnabledChange: (Boolean) -> Unit,
  onLivePollingChange: (Boolean) -> Unit,
  onDailyMobileLimitChange: (Long) -> Unit,
  onMonthlyMobileLimitChange: (Float) -> Unit,
  onDailyWifiLimitChange: (Float) -> Unit,
  onMonthlyWifiLimitChange: (Float) -> Unit,
  onWarningPercentChange: (Int) -> Unit,
  onBillingCycleDayChange: (Int) -> Unit,
  onRefreshNotificationPerm: () -> Unit,
  onRunSnapshotSync: () -> Unit,
  onRequestClearHistory: () -> Unit,
  onDismissClearHistory: () -> Unit,
  onConfirmClearHistory: () -> Unit,
  onClearStatusMessage: () -> Unit,
  onOpenGuideSheet: () -> Unit,
  onDismissGuideSheet: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val notificationPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefreshNotificationPerm()
    }

  LaunchedEffect(Unit) {
    onRefreshNotificationPerm()
  }

  val settings = uiState.settings

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(TelemetryCanvas),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Row(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.settings_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }

        Surface(
          onClick = onOpenGuideSheet,
          shape = RoundedCornerShape(12.dp),
          color = WifiCyanContainer,
          border = BorderStroke(1.dp, WifiCyan.copy(alpha = 0.45f)),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("open_threshold_guide_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MenuBook,
              contentDescription = null,
              tint = WifiCyan,
              modifier = Modifier.size(17.dp),
            )
            Text(
              text = stringResource(R.string.guide_button_label),
              style = MaterialTheme.typography.labelLarge,
              color = WifiCyan,
            )
          }
        }
      }
    }

    if (uiState.statusMessage != null) {
      item {
        Row(
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(WifiCyanContainer)
            .border(1.dp, WifiCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = uiState.statusMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onClearStatusMessage) {
            Text("OK", color = WifiCyan)
          }
        }
      }
    }

    item {
      SettingsCard(modifier = Modifier.widthIn(max = 640.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.NotificationsActive,
              contentDescription = null,
              tint = MobileAmber,
              modifier = Modifier.padding(top = 2.dp).size(18.dp),
            )
            Column {
              Text(
                text = stringResource(R.string.settings_notifications_title),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
              )
              Text(
                text = stringResource(R.string.settings_notifications_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
          }
          Switch(
            checked = settings.alertsEnabled,
            onCheckedChange = { enabled ->
              onAlertsEnabledChange(enabled)
              if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            colors = SwitchDefaults.colors(
              checkedThumbColor = TelemetryCanvas,
              checkedTrackColor = WifiCyan,
            ),
            modifier = Modifier.testTag("alerts_enabled_switch"),
          )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          Spacer(modifier = Modifier.height(10.dp))
          if (uiState.hasNotificationPermission) {
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(StatusSafeContainer)
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = StatusSafeEmerald,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = stringResource(R.string.settings_notifications_perm_granted),
                style = MonoMetricSmall,
                color = StatusSafeEmerald,
              )
            }
          } else {
            OutlinedButton(
              onClick = {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("enable_notification_permission_button"),
            ) {
              Text(
                text = stringResource(R.string.settings_enable_notifications_perm),
                color = MobileAmber,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Speed,
              contentDescription = null,
              tint = WifiCyan,
              modifier = Modifier.padding(top = 2.dp).size(18.dp),
            )
            Column {
              Text(
                text = stringResource(R.string.settings_live_polling_title),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
              )
              Text(
                text = stringResource(R.string.settings_live_polling_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
          }
          Switch(
            checked = settings.livePollingEnabled,
            onCheckedChange = onLivePollingChange,
            colors = SwitchDefaults.colors(
              checkedThumbColor = TelemetryCanvas,
              checkedTrackColor = WifiCyan,
            ),
            modifier = Modifier.testTag("live_polling_switch"),
          )
        }
      }
    }

    item {
      SettingsCard(modifier = Modifier.widthIn(max = 640.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.settings_thresholds_section),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onOpenGuideSheet)
              .minimumInteractiveComponentSize()
              .padding(vertical = 4.dp)
              .testTag("inline_threshold_guide_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
              contentDescription = null,
              tint = WifiCyan,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = stringResource(R.string.guide_inline_link),
              style = MaterialTheme.typography.labelMedium,
              color = WifiCyan,
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        ThresholdSliderItem(
          title = stringResource(R.string.settings_daily_mobile),
          valueLabel = if (settings.dailyMobileLimitMb >= 1024L) {
            String.format(Locale.US, "%.1f GB", settings.dailyMobileLimitMb / 1024f)
          } else {
            "${settings.dailyMobileLimitMb} MB"
          },
          value = settings.dailyMobileLimitMb.toFloat(),
          valueRange = 100f..10240f,
          steps = 19,
          accentColor = MobileAmber,
          containerColor = MobileAmberContainer,
          presets = listOf("500M" to 500f, "1G" to 1024f, "2G" to 2048f, "5G" to 5120f),
          onValueChange = { onDailyMobileLimitChange((it / 50f).roundToInt() * 50L) },
          testTag = "daily_mobile_slider",
        )

        Spacer(modifier = Modifier.height(14.dp))

        ThresholdSliderItem(
          title = stringResource(R.string.settings_monthly_mobile),
          valueLabel = "${settings.monthlyMobileLimitGb.roundToInt()} GB",
          value = settings.monthlyMobileLimitGb,
          valueRange = 1f..200f,
          steps = 0,
          accentColor = MobileAmber,
          containerColor = MobileAmberContainer,
          presets = listOf("10G" to 10f, "20G" to 20f, "50G" to 50f, "100G" to 100f),
          onValueChange = { onMonthlyMobileLimitChange(it.roundToInt().toFloat()) },
          testTag = "monthly_mobile_slider",
        )

        Spacer(modifier = Modifier.height(14.dp))

        ThresholdSliderItem(
          title = stringResource(R.string.settings_daily_wifi),
          valueLabel = "${settings.dailyWifiLimitGb.roundToInt()} GB",
          value = settings.dailyWifiLimitGb,
          valueRange = 1f..100f,
          steps = 0,
          accentColor = WifiCyan,
          containerColor = WifiCyanContainer,
          presets = listOf("5G" to 5f, "10G" to 10f, "25G" to 25f, "50G" to 50f),
          onValueChange = { onDailyWifiLimitChange(it.roundToInt().toFloat()) },
          testTag = "daily_wifi_slider",
        )

        Spacer(modifier = Modifier.height(14.dp))

        ThresholdSliderItem(
          title = stringResource(R.string.settings_monthly_wifi),
          valueLabel = "${settings.monthlyWifiLimitGb.roundToInt()} GB",
          value = settings.monthlyWifiLimitGb,
          valueRange = 10f..1000f,
          steps = 0,
          accentColor = WifiCyan,
          containerColor = WifiCyanContainer,
          presets = listOf("100G" to 100f, "200G" to 200f, "500G" to 500f),
          onValueChange = { onMonthlyWifiLimitChange((it / 10f).roundToInt() * 10f) },
          testTag = "monthly_wifi_slider",
        )

        Spacer(modifier = Modifier.height(14.dp))

        ThresholdSliderItem(
          title = stringResource(R.string.settings_warning_pct),
          valueLabel = "${settings.warningThresholdPercent}%",
          value = settings.warningThresholdPercent.toFloat(),
          valueRange = 50f..95f,
          steps = 8,
          accentColor = StatusSafeEmerald,
          containerColor = StatusSafeContainer,
          presets = emptyList(),
          onValueChange = { onWarningPercentChange(((it / 5f).roundToInt() * 5).coerceIn(50, 95)) },
          testTag = "warning_percent_slider",
        )

        Spacer(modifier = Modifier.height(14.dp))

        ThresholdSliderItem(
          title = stringResource(R.string.settings_cycle_day),
          valueLabel = "Day ${settings.billingCycleDay}",
          value = settings.billingCycleDay.toFloat(),
          valueRange = 1f..28f,
          steps = 26,
          accentColor = WifiCyan,
          containerColor = WifiCyanContainer,
          presets = emptyList(),
          onValueChange = { onBillingCycleDayChange(it.roundToInt().coerceIn(1, 28)) },
          testTag = "billing_cycle_day_slider",
        )
      }
    }

    item {
      SettingsCard(modifier = Modifier.widthIn(max = 640.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = WifiCyan,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.settings_bg_sync_title),
              style = MaterialTheme.typography.titleSmall,
              color = TextPrimary,
            )
          }

          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(TelemetrySurfaceElevated)
              .border(1.dp, TelemetryBorder, RoundedCornerShape(8.dp))
              .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Storage,
              contentDescription = null,
              tint = WifiCyan,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "${uiState.storedDaysCount}d stored",
              style = MonoMetricSmall,
              color = TextSecondary,
            )
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.settings_bg_sync_desc),
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onRunSnapshotSync,
            enabled = !uiState.isManualSyncing,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("run_snapshot_sync_button"),
            colors = ButtonDefaults.buttonColors(
              containerColor = WifiCyan,
              contentColor = TelemetryCanvas,
            ),
            shape = RoundedCornerShape(12.dp),
          ) {
            if (uiState.isManualSyncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = TelemetryCanvas,
              )
            } else {
              Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_run_sync), maxLines = 1)
          }

          OutlinedButton(
            onClick = onRequestClearHistory,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("clear_history_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = null,
              tint = StatusCriticalCoral,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.settings_clear_history),
              color = StatusCriticalCoral,
              maxLines = 1,
            )
          }
        }
      }
    }
  }

  if (uiState.showClearConfirmDialog) {
    AlertDialog(
      onDismissRequest = onDismissClearHistory,
      containerColor = TelemetrySurfaceElevated,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text(stringResource(R.string.settings_clear_confirm_title)) },
      text = { Text(stringResource(R.string.settings_clear_confirm_body)) },
      confirmButton = {
        TextButton(
          onClick = onConfirmClearHistory,
          modifier = Modifier.testTag("confirm_clear_history_button"),
        ) {
          Text(stringResource(R.string.confirm_clear), color = StatusCriticalCoral)
        }
      },
      dismissButton = {
        TextButton(onClick = onDismissClearHistory) {
          Text(stringResource(R.string.cancel), color = TextPrimary)
        }
      },
    )
  }

  if (uiState.showGuideSheet) {
    ThresholdGuideBottomSheet(onDismiss = onDismissGuideSheet)
  }
}

@Composable
private fun SettingsCard(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(TelemetrySurface)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(18.dp))
      .padding(16.dp),
  ) {
    content()
  }
}

@Composable
private fun ThresholdSliderItem(
  title: String,
  valueLabel: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  steps: Int,
  accentColor: Color,
  containerColor: Color,
  presets: List<Pair<String, Float>>,
  onValueChange: (Float) -> Unit,
  testTag: String,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
      )
      Text(
        text = valueLabel,
        style = MonoMetricMedium,
        color = accentColor,
      )
    }
    Slider(
      value = value.coerceIn(valueRange.start, valueRange.endInclusive),
      onValueChange = onValueChange,
      valueRange = valueRange,
      steps = steps,
      colors = SliderDefaults.colors(
        thumbColor = accentColor,
        activeTrackColor = accentColor,
        inactiveTrackColor = TelemetrySurfaceElevated,
      ),
      modifier = Modifier.testTag(testTag),
    )
    if (presets.isNotEmpty()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        presets.forEach { (label, presetValue) ->
          val isSelected = kotlin.math.abs(value - presetValue) < 1f
          FilterChip(
            selected = isSelected,
            onClick = { onValueChange(presetValue) },
            label = { Text(label, style = MonoMetricSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = containerColor,
              selectedLabelColor = accentColor,
              containerColor = TelemetrySurfaceElevated,
              labelColor = TextSecondary,
            ),
          )
        }
      }
    }
  }
}
