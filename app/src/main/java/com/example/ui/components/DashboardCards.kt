package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.system.PackageResolver
import com.example.model.ActiveNetworkType
import com.example.model.AppUsageSummary
import com.example.model.NetworkFilter
import com.example.model.ThresholdSeverity
import com.example.notifications.ThresholdEvaluator
import com.example.ui.theme.MobileAmber
import com.example.ui.theme.MobileAmberContainer
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.StatusCriticalCoral
import com.example.ui.theme.StatusCriticalContainer
import com.example.ui.theme.StatusSafeEmerald
import com.example.ui.theme.StatusSafeContainer
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetrySurface
import com.example.ui.theme.TelemetrySurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanContainer
import com.example.util.TelemetryFormatters

@Composable
fun TelemetryTopHeader(
  activeNetwork: ActiveNetworkType,
  livePollingEnabled: Boolean,
  lastSyncedAtMs: Long,
  isSyncing: Boolean,
  onSyncNow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "liveDot")
  val dotAlpha by infiniteTransition.animateFloat(
    initialValue = 0.28f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(850),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "liveDotAlpha",
  )

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            Brush.linearGradient(listOf(WifiCyanContainer, TelemetrySurfaceElevated))
          )
          .border(1.dp, WifiCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.GraphicEq,
          contentDescription = null,
          tint = WifiCyan,
          modifier = Modifier.size(22.dp),
        )
      }

      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )

          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(if (livePollingEnabled) StatusSafeContainer else TelemetrySurfaceElevated)
              .border(
                1.dp,
                if (livePollingEnabled) StatusSafeEmerald.copy(alpha = 0.4f) else TelemetryBorder,
                RoundedCornerShape(999.dp),
              )
              .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .alpha(if (livePollingEnabled) dotAlpha else 1f)
                .background(if (livePollingEnabled) StatusSafeEmerald else TextMuted),
            )
            Text(
              text = if (livePollingEnabled) {
                stringResource(R.string.live_polling_badge)
              } else {
                stringResource(R.string.paused_polling_badge)
              },
              style = MonoMetricSmall,
              color = if (livePollingEnabled) StatusSafeEmerald else TextSecondary,
            )
          }
        }

        Text(
          text = "Synced ${TelemetryFormatters.formatTimeAgo(lastSyncedAtMs)} • ${TelemetryFormatters.formatClockTime(lastSyncedAtMs)}",
          style = MonoMetricSmall,
          color = TextMuted,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      ActiveNetworkBadge(activeNetwork = activeNetwork)

      Surface(
        onClick = onSyncNow,
        enabled = !isSyncing,
        shape = RoundedCornerShape(12.dp),
        color = TelemetrySurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, TelemetryBorder),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("sync_now_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          if (isSyncing) {
            CircularProgressIndicator(
              modifier = Modifier.size(15.dp),
              strokeWidth = 2.dp,
              color = WifiCyan,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Sync,
              contentDescription = stringResource(R.string.sync_now),
              tint = WifiCyan,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = stringResource(R.string.sync_now),
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
          )
        }
      }
    }
  }
}

@Composable
private fun ActiveNetworkBadge(activeNetwork: ActiveNetworkType) {
  val (label, color, bg, icon) =
    when (activeNetwork) {
      ActiveNetworkType.WIFI -> Quad("WI-FI", WifiCyan, WifiCyanContainer, Icons.Rounded.Wifi)
      ActiveNetworkType.MOBILE -> Quad("CELL", MobileAmber, MobileAmberContainer, Icons.Rounded.CellTower)
      ActiveNetworkType.OFFLINE -> Quad("OFF", TextSecondary, TelemetrySurfaceElevated, Icons.Rounded.SignalWifiOff)
    }

  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .background(bg.copy(alpha = 0.65f))
      .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
      .padding(horizontal = 9.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = color,
      modifier = Modifier.size(15.dp),
    )
    Text(
      text = label,
      style = MonoMetricSmall,
      color = color,
    )
  }
}

@Composable
fun HeroNetworkCard(
  title: String,
  icon: ImageVector,
  todayTotalBytes: Long,
  todayRxBytes: Long,
  todayTxBytes: Long,
  dailyLimitBytes: Long,
  cycleTotalBytes: Long,
  cycleLimitBytes: Long,
  warningPercent: Int,
  accentColor: Color,
  containerColor: Color,
  isSelected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val dailyRatio =
    if (dailyLimitBytes > 0L) (todayTotalBytes.toFloat() / dailyLimitBytes.toFloat()).coerceIn(0f, 1f)
    else 0f
  val animatedRatio by animateFloatAsState(
    targetValue = dailyRatio,
    animationSpec = tween(durationMillis = 360),
    label = "dailyProgress",
  )

  val pctUsed =
    if (dailyLimitBytes > 0L) ((todayTotalBytes * 100L) / dailyLimitBytes).toInt().coerceAtLeast(0)
    else 0

  val severity = ThresholdEvaluator.computeSeverity(todayTotalBytes, dailyLimitBytes, warningPercent)
  val (barColor, pillBg, pillText) =
    when (severity) {
      ThresholdSeverity.EXCEEDED -> Triple(StatusCriticalCoral, StatusCriticalContainer, StatusCriticalCoral)
      ThresholdSeverity.WARNING -> Triple(MobileAmber, MobileAmberContainer, MobileAmber)
      ThresholdSeverity.NONE -> Triple(accentColor, containerColor.copy(alpha = 0.65f), accentColor)
    }

  val borderColor = if (isSelected) accentColor else TelemetryBorder

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(
        Brush.verticalGradient(
          colors = listOf(containerColor.copy(alpha = 0.24f), TelemetrySurface),
        )
      )
      .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .padding(14.dp)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(containerColor),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(16.dp),
          )
        }
        Text(
          text = title.uppercase(),
          style = MaterialTheme.typography.labelMedium,
          color = accentColor,
        )
      }

      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .background(pillBg)
          .padding(horizontal = 7.dp, vertical = 3.dp),
      ) {
        Text(
          text = "$pctUsed%",
          style = MonoMetricSmall,
          color = pillText,
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = TelemetryFormatters.formatBytes(todayTotalBytes),
      style = MonoMetricLarge,
      color = TextPrimary,
      maxLines = 1,
    )

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.ArrowDownward,
          contentDescription = stringResource(R.string.download_label),
          tint = accentColor.copy(alpha = 0.85f),
          modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
          text = TelemetryFormatters.formatBytesCompact(todayRxBytes),
          style = MonoMetricSmall,
          color = TextSecondary,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.ArrowUpward,
          contentDescription = stringResource(R.string.upload_label),
          tint = TextMuted,
          modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
          text = TelemetryFormatters.formatBytesCompact(todayTxBytes),
          style = MonoMetricSmall,
          color = TextSecondary,
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(TelemetrySurfaceElevated),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(animatedRatio)
          .height(6.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(barColor),
      )
    }

    Spacer(modifier = Modifier.height(7.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Cap ${TelemetryFormatters.formatBytesCompact(dailyLimitBytes)}",
        style = MonoMetricSmall,
        color = if (severity == ThresholdSeverity.EXCEEDED) StatusCriticalCoral else TextMuted,
      )
      Text(
        text = "${stringResource(R.string.cycle_label)} ${TelemetryFormatters.formatBytesCompact(cycleTotalBytes)}/${TelemetryFormatters.formatBytesCompact(cycleLimitBytes)}",
        style = MonoMetricSmall,
        color = TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun AppConsumptionRow(
  rank: Int,
  app: AppUsageSummary,
  maxAppBytes: Long,
  networkFilter: NetworkFilter,
  packageResolver: PackageResolver,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val shownTotal = app.totalFor(networkFilter)
  val barRatio =
    if (maxAppBytes > 0L) (shownTotal.toFloat() / maxAppBytes.toFloat()).coerceIn(0.03f, 1f)
    else 0f

  Row(
    modifier = modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(15.dp))
      .background(TelemetrySurface)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(15.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 11.dp)
      .testTag("app_row_${app.uid}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    AppIconBadge(
      uid = app.uid,
      appName = app.appName,
      isSystemOrSpecial = app.isSystemOrSpecial,
      packageResolver = packageResolver,
      size = 44.dp,
    )

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (rank in 1..3) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (rank == 1) MobileAmberContainer else TelemetrySurfaceElevated)
                .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
              Text(
                text = "#$rank",
                style = MonoMetricSmall,
                color = if (rank == 1) MobileAmber else TextSecondary,
              )
            }
          }
          Text(
            text = app.appName,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = TelemetryFormatters.formatBytes(shownTotal),
          style = MonoMetricMedium,
          color = TextPrimary,
        )
      }

      Spacer(modifier = Modifier.height(7.dp))

      val wifiPortion =
        if (shownTotal > 0L && networkFilter != NetworkFilter.MOBILE) {
          (app.wifiTotalBytes.toFloat() / shownTotal.toFloat()).coerceIn(0f, 1f)
        } else 0f

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(5.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(TelemetrySurfaceElevated),
      ) {
        Row(modifier = Modifier.fillMaxWidth(barRatio).height(5.dp)) {
          if (networkFilter != NetworkFilter.WIFI && app.mobileTotalBytes > 0L) {
            val mobileWeight = (1f - wifiPortion).coerceAtLeast(0.01f)
            Box(
              modifier = Modifier
                .weight(mobileWeight)
                .height(5.dp)
                .background(MobileAmber),
            )
          }
          if (networkFilter != NetworkFilter.MOBILE && app.wifiTotalBytes > 0L) {
            Box(
              modifier = Modifier
                .weight(wifiPortion.coerceAtLeast(0.01f))
                .height(5.dp)
                .background(WifiCyan),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (networkFilter != NetworkFilter.MOBILE) {
            Text(
              text = "Wi-Fi ${TelemetryFormatters.formatBytesCompact(app.wifiTotalBytes)}",
              style = MonoMetricSmall,
              color = WifiCyan.copy(alpha = 0.9f),
            )
          }
          if (networkFilter != NetworkFilter.WIFI) {
            Text(
              text = "Cell ${TelemetryFormatters.formatBytesCompact(app.mobileTotalBytes)}",
              style = MonoMetricSmall,
              color = MobileAmber.copy(alpha = 0.9f),
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.ArrowDownward,
              contentDescription = null,
              tint = TextMuted,
              modifier = Modifier.size(11.dp),
            )
            Text(
              text = TelemetryFormatters.formatBytesCompact(app.totalRxBytes),
              style = MonoMetricSmall,
              color = TextMuted,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.ArrowUpward,
              contentDescription = null,
              tint = TextMuted,
              modifier = Modifier.size(11.dp),
            )
            Text(
              text = TelemetryFormatters.formatBytesCompact(app.totalTxBytes),
              style = MonoMetricSmall,
              color = TextMuted,
            )
          }
        }
      }
    }
  }
}

private data class Quad<A, B, C, D>(
  val first: A,
  val second: B,
  val third: C,
  val fourth: D,
)
