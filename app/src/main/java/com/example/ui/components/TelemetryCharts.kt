package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DataBucket
import com.example.model.NetworkFilter
import com.example.ui.theme.MobileAmber
import com.example.ui.theme.MobileAmberSoft
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.StatusSafeEmerald
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryBorderSubtle
import com.example.ui.theme.TelemetrySurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanSoft
import com.example.util.TelemetryFormatters
import com.example.util.TelemetryInsightsEngine
import kotlin.math.max

@Composable
fun DualSeriesTelemetryChart(
  buckets: List<DataBucket>,
  networkFilter: NetworkFilter,
  selectedIndex: Int?,
  onSelectBucket: (Int?) -> Unit,
  unitSuffix: String,
  thresholdBytes: Long? = null,
  modifier: Modifier = Modifier,
) {
  val hasAnyData = buckets.any { it.totalFor(networkFilter) > 0L }

  if (buckets.isEmpty() || !hasAnyData) {
    EmptyChartPlaceholder(modifier = modifier)
    return
  }

  val stats = TelemetryInsightsEngine.computeWindowStats(buckets, networkFilter)

  val maxSeriesBarBytes =
    when (networkFilter) {
      NetworkFilter.ALL ->
        buckets.maxOfOrNull { max(it.wifiTotalBytes, it.mobileTotalBytes) } ?: 0L
      NetworkFilter.MOBILE -> buckets.maxOfOrNull { it.mobileTotalBytes } ?: 0L
      NetworkFilter.WIFI -> buckets.maxOfOrNull { it.wifiTotalBytes } ?: 0L
    }

  val referenceMax =
    maxOf(
      maxSeriesBarBytes,
      stats.averageBytesPerBucket,
      thresholdBytes ?: 0L,
    ).coerceAtLeast(1024L)
  val scaleMax = referenceMax * 1.14f

  val selectedBucket = selectedIndex?.let { idx -> buckets.getOrNull(idx) }

  Column(modifier = modifier.fillMaxWidth()) {
    // Window KPI Strip: Total | Average | Peak
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ChartKpiPill(
        label = stringResource(R.string.chart_total_kpi),
        value = TelemetryFormatters.formatBytes(stats.totalBytes),
        accent = TextPrimary,
        modifier = Modifier.weight(1f),
      )
      ChartKpiPill(
        label = stringResource(R.string.chart_avg_kpi),
        value = "${TelemetryFormatters.formatBytesCompact(stats.averageBytesPerBucket)}$unitSuffix",
        accent = StatusSafeEmerald,
        modifier = Modifier.weight(1f),
      )
      ChartKpiPill(
        label = stringResource(R.string.chart_peak_kpi),
        value = stats.peakBucket?.let { "${it.label} • ${TelemetryFormatters.formatBytesCompact(stats.peakBytes)}" }
          ?: "—",
        accent = if (networkFilter == NetworkFilter.MOBILE) MobileAmber else WifiCyan,
        modifier = Modifier.weight(1.15f),
      )
    }

    AnimatedVisibility(
      visible = selectedBucket != null,
      enter = fadeIn(tween(150)),
      exit = fadeOut(tween(150)),
    ) {
      selectedBucket?.let { bucket ->
        SelectedBucketInspectorCard(
          bucket = bucket,
          networkFilter = networkFilter,
          modifier = Modifier.padding(bottom = 12.dp),
        )
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(196.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      Column(
        modifier = Modifier
          .width(46.dp)
          .height(170.dp)
          .padding(bottom = 2.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
      ) {
        Text(
          text = TelemetryFormatters.formatBytesCompact(scaleMax.toLong()),
          style = MonoMetricSmall,
          color = TextMuted,
        )
        Text(
          text = TelemetryFormatters.formatBytesCompact((scaleMax * 0.5f).toLong()),
          style = MonoMetricSmall,
          color = TextMuted,
        )
        Text(
          text = "0B",
          style = MonoMetricSmall,
          color = TextMuted,
        )
      }

      Spacer(modifier = Modifier.width(8.dp))

      Column(modifier = Modifier.weight(1f)) {
        val animatedScale by animateFloatAsState(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 320),
          label = "chartScale",
        )

        val gridColor = TelemetryBorderSubtle
        val baselineColor = TelemetryBorder
        val mobileColor = MobileAmber
        val mobileHighlight = MobileAmberSoft
        val wifiColor = WifiCyan
        val wifiHighlight = WifiCyanSoft
        val avgLineColor = StatusSafeEmerald.copy(alpha = 0.72f)
        val highlightSlotColor = TextPrimary.copy(alpha = 0.08f)
        val crosshairColor = TextPrimary.copy(alpha = 0.28f)

        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .testTag("telemetry_bar_chart_canvas")
            .pointerInput(buckets) {
              detectTapGestures { offset ->
                if (buckets.isEmpty()) return@detectTapGestures
                val slotWidth = size.width.toFloat() / buckets.size
                val tappedIndex = (offset.x / slotWidth).toInt().coerceIn(0, buckets.lastIndex)
                onSelectBucket(tappedIndex)
              }
            }
        ) {
          val canvasWidth = size.width
          val canvasHeight = size.height
          val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

          // Grid lines
          listOf(0f, 0.5f, 1f).forEach { fraction ->
            val y = canvasHeight * fraction
            drawLine(
              color = if (fraction == 1f) baselineColor else gridColor,
              start = Offset(0f, y),
              end = Offset(canvasWidth, y),
              strokeWidth = 1.dp.toPx(),
              pathEffect = if (fraction < 1f) dashEffect else null,
            )
          }

          // Average reference line
          if (stats.averageBytesPerBucket > 0L) {
            val avgRatio = (stats.averageBytesPerBucket / scaleMax).coerceIn(0f, 1f)
            val avgY = canvasHeight * (1f - avgRatio)
            drawLine(
              color = avgLineColor,
              start = Offset(0f, avgY),
              end = Offset(canvasWidth, avgY),
              strokeWidth = 1.25.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f),
            )
          }

          // Daily threshold line (when filtered on 7D / 30D)
          if (thresholdBytes != null && thresholdBytes > 0L && thresholdBytes <= scaleMax) {
            val thresholdRatio = (thresholdBytes / scaleMax).coerceIn(0f, 1f)
            val thresholdY = canvasHeight * (1f - thresholdRatio)
            val lineColor = when (networkFilter) {
              NetworkFilter.WIFI -> wifiColor.copy(alpha = 0.8f)
              else -> mobileColor.copy(alpha = 0.8f)
            }
            drawLine(
              color = lineColor,
              start = Offset(0f, thresholdY),
              end = Offset(canvasWidth, thresholdY),
              strokeWidth = 1.5.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f),
            )
          }

          val slotWidth = canvasWidth / buckets.size.coerceAtLeast(1)
          val cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())

          buckets.forEachIndexed { index, bucket ->
            val slotLeft = index * slotWidth
            val centerX = slotLeft + slotWidth / 2f

            if (selectedIndex == index) {
              drawRoundRect(
                color = highlightSlotColor,
                topLeft = Offset(slotLeft, 0f),
                size = Size(slotWidth, canvasHeight),
                cornerRadius = cornerRadius,
              )
              drawLine(
                color = crosshairColor,
                start = Offset(centerX, 0f),
                end = Offset(centerX, canvasHeight),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect,
              )
            }

            val alpha = if (selectedIndex == null || selectedIndex == index) 1f else 0.34f

            if (networkFilter == NetworkFilter.ALL) {
              val gap = (slotWidth * 0.10f).coerceIn(1.dp.toPx(), 3.dp.toPx())
              val singleBarW = ((slotWidth * 0.72f - gap) / 2f).coerceIn(2.5.dp.toPx(), 13.dp.toPx())
              val pairWidth = singleBarW * 2f + gap
              val pairLeft = slotLeft + (slotWidth - pairWidth) / 2f

              val wifiH =
                ((bucket.wifiTotalBytes / scaleMax) * canvasHeight * animatedScale)
                  .coerceIn(0f, canvasHeight)
              val mobileH =
                ((bucket.mobileTotalBytes / scaleMax) * canvasHeight * animatedScale)
                  .coerceIn(0f, canvasHeight)

              if (wifiH > 0f) {
                val top = canvasHeight - wifiH
                drawRoundRect(
                  brush = Brush.verticalGradient(
                    colors = listOf(wifiHighlight.copy(alpha = alpha), wifiColor.copy(alpha = alpha * 0.82f)),
                    startY = top,
                    endY = canvasHeight,
                  ),
                  topLeft = Offset(pairLeft, top),
                  size = Size(singleBarW, wifiH),
                  cornerRadius = cornerRadius,
                )
              }

              if (mobileH > 0f) {
                val top = canvasHeight - mobileH
                drawRoundRect(
                  brush = Brush.verticalGradient(
                    colors = listOf(mobileHighlight.copy(alpha = alpha), mobileColor.copy(alpha = alpha * 0.85f)),
                    startY = top,
                    endY = canvasHeight,
                  ),
                  topLeft = Offset(pairLeft + singleBarW + gap, top),
                  size = Size(singleBarW, mobileH),
                  cornerRadius = cornerRadius,
                )
              }
            } else {
              val barWidth = (slotWidth * 0.58f).coerceIn(4.dp.toPx(), 24.dp.toPx())
              val barLeft = slotLeft + (slotWidth - barWidth) / 2f
              val bytes = bucket.totalFor(networkFilter)
              val barH = ((bytes / scaleMax) * canvasHeight * animatedScale).coerceIn(0f, canvasHeight)
              if (barH > 0f) {
                val top = canvasHeight - barH
                val topColor = if (networkFilter == NetworkFilter.WIFI) wifiHighlight else mobileHighlight
                val bottomColor = if (networkFilter == NetworkFilter.WIFI) wifiColor else mobileColor
                drawRoundRect(
                  brush = Brush.verticalGradient(
                    colors = listOf(topColor.copy(alpha = alpha), bottomColor.copy(alpha = alpha * 0.84f)),
                    startY = top,
                    endY = canvasHeight,
                  ),
                  topLeft = Offset(barLeft, top),
                  size = Size(barWidth, barH),
                  cornerRadius = cornerRadius,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val labelStep =
          when {
            buckets.size <= 7 -> 1
            buckets.size <= 16 -> 3
            else -> 5
          }

        Row(modifier = Modifier.fillMaxWidth()) {
          buckets.forEachIndexed { index, bucket ->
            val showLabel = index == 0 || index == buckets.lastIndex || index % labelStep == 0
            Box(
              modifier = Modifier.weight(1f),
              contentAlignment = Alignment.Center,
            ) {
              if (showLabel) {
                Text(
                  text = bucket.label,
                  style = MonoMetricSmall,
                  color = if (selectedIndex == index) TextPrimary else TextMuted,
                  maxLines = 1,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (networkFilter != NetworkFilter.MOBILE) {
        LegendDot(color = WifiCyan, label = stringResource(R.string.wifi_label))
      }
      if (networkFilter != NetworkFilter.WIFI) {
        LegendDot(color = MobileAmber, label = stringResource(R.string.mobile_label))
      }
      LegendDashedDot(color = StatusSafeEmerald, label = stringResource(R.string.chart_avg_kpi))
      Spacer(modifier = Modifier.weight(1f))
      Text(
        text = "Tap any bar",
        style = MaterialTheme.typography.bodySmall,
        color = TextMuted,
      )
    }
  }
}

@Composable
private fun ChartKpiPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(11.dp))
      .background(TelemetrySurfaceElevated)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(11.dp))
      .padding(horizontal = 10.dp, vertical = 8.dp),
  ) {
    Text(
      text = label.uppercase(),
      style = MaterialTheme.typography.labelSmall,
      color = TextMuted,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      style = MonoMetricMedium,
      color = accent,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = TextSecondary,
    )
  }
}

@Composable
private fun LegendDashedDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .width(12.dp)
        .height(2.dp)
        .background(color),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = TextSecondary,
    )
  }
}

@Composable
private fun SelectedBucketInspectorCard(
  bucket: DataBucket,
  networkFilter: NetworkFilter,
  modifier: Modifier = Modifier,
) {
  val shownTotal = bucket.totalFor(networkFilter)
  val shownRx = when (networkFilter) {
    NetworkFilter.ALL -> bucket.wifiRxBytes + bucket.mobileRxBytes
    NetworkFilter.WIFI -> bucket.wifiRxBytes
    NetworkFilter.MOBILE -> bucket.mobileRxBytes
  }
  val shownTx = when (networkFilter) {
    NetworkFilter.ALL -> bucket.wifiTxBytes + bucket.mobileTxBytes
    NetworkFilter.WIFI -> bucket.wifiTxBytes
    NetworkFilter.MOBILE -> bucket.mobileTxBytes
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(TelemetrySurfaceElevated)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(12.dp))
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = bucket.detailLabel,
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
      )
      Text(
        text = TelemetryFormatters.formatBytes(shownTotal),
        style = MonoMetricMedium,
        color = TextPrimary,
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (networkFilter != NetworkFilter.MOBILE) {
          Text(
            text = "Wi-Fi ${TelemetryFormatters.formatBytes(bucket.wifiTotalBytes)}",
            style = MonoMetricSmall,
            color = WifiCyan,
          )
        }
        if (networkFilter != NetworkFilter.WIFI) {
          Text(
            text = "Mobile ${TelemetryFormatters.formatBytes(bucket.mobileTotalBytes)}",
            style = MonoMetricSmall,
            color = MobileAmber,
          )
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(11.dp))
          Text(TelemetryFormatters.formatBytesCompact(shownRx), style = MonoMetricSmall, color = TextSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = TextMuted, modifier = Modifier.size(11.dp))
          Text(TelemetryFormatters.formatBytesCompact(shownTx), style = MonoMetricSmall, color = TextMuted)
        }
      }
    }
  }
}

@Composable
private fun EmptyChartPlaceholder(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .height(196.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(TelemetrySurfaceElevated.copy(alpha = 0.45f))
      .border(1.dp, TelemetryBorder, RoundedCornerShape(14.dp))
      .padding(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = Icons.Rounded.Analytics,
      contentDescription = null,
      tint = WifiCyan.copy(alpha = 0.7f),
      modifier = Modifier.size(34.dp),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = stringResource(R.string.empty_chart_title),
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.empty_chart_body),
      style = MaterialTheme.typography.bodySmall,
      color = TextSecondary,
      textAlign = TextAlign.Center,
    )
  }
}
