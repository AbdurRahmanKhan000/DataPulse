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
import androidx.compose.material.icons.rounded.AutoGraph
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DataBucket
import com.example.model.NetworkFilter
import com.example.ui.theme.MobileAmber
import com.example.ui.theme.MobileAmberSoft
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetrySurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanSoft
import com.example.util.TelemetryFormatters
import kotlin.math.max

@Composable
fun StackedTelemetryBarChart(
  buckets: List<DataBucket>,
  networkFilter: NetworkFilter,
  selectedIndex: Int?,
  onSelectBucket: (Int?) -> Unit,
  thresholdBytes: Long? = null,
  modifier: Modifier = Modifier,
) {
  val hasAnyData = buckets.any { it.totalFor(networkFilter) > 0L }

  if (buckets.isEmpty() || !hasAnyData) {
    EmptyChartPlaceholder(modifier = modifier)
    return
  }

  val peakBucket = buckets.maxByOrNull { it.totalFor(networkFilter) }
  val maxBucketBytes = peakBucket?.totalFor(networkFilter) ?: 0L
  val referenceMax = max(maxBucketBytes, thresholdBytes ?: 0L).coerceAtLeast(1024L)
  val scaleMax = referenceMax * 1.12f

  val selectedBucket = selectedIndex?.let { idx -> buckets.getOrNull(idx) }

  Column(modifier = modifier.fillMaxWidth()) {
    AnimatedVisibility(
      visible = selectedBucket != null,
      enter = fadeIn(tween(150)),
      exit = fadeOut(tween(150)),
    ) {
      selectedBucket?.let { bucket ->
        SelectedBucketInspectorPill(
          bucket = bucket,
          networkFilter = networkFilter,
          modifier = Modifier.padding(bottom = 12.dp),
        )
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(190.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      Column(
        modifier = Modifier
          .width(46.dp)
          .height(164.dp)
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

        val gridColor = TelemetryBorder
        val mobileColor = MobileAmber
        val mobileHighlight = MobileAmberSoft
        val wifiColor = WifiCyan
        val wifiHighlight = WifiCyanSoft
        val highlightSlotColor = TextPrimary.copy(alpha = 0.08f)
        val crosshairColor = TextPrimary.copy(alpha = 0.25f)

        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(164.dp)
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

          listOf(0f, 0.5f, 1f).forEach { fraction ->
            val y = canvasHeight * fraction
            drawLine(
              color = gridColor,
              start = Offset(0f, y),
              end = Offset(canvasWidth, y),
              strokeWidth = 1.dp.toPx(),
              pathEffect = if (fraction < 1f) dashEffect else null,
            )
          }

          if (thresholdBytes != null && thresholdBytes > 0L && thresholdBytes <= scaleMax) {
            val thresholdRatio = (thresholdBytes / scaleMax).coerceIn(0f, 1f)
            val thresholdY = canvasHeight * (1f - thresholdRatio)
            val lineColor = when (networkFilter) {
              NetworkFilter.WIFI -> wifiColor.copy(alpha = 0.78f)
              else -> mobileColor.copy(alpha = 0.78f)
            }
            drawLine(
              color = lineColor,
              start = Offset(0f, thresholdY),
              end = Offset(canvasWidth, thresholdY),
              strokeWidth = 1.5.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
            )
          }

          val slotWidth = canvasWidth / buckets.size.coerceAtLeast(1)
          val barWidth = (slotWidth * 0.6f).coerceIn(4.dp.toPx(), 24.dp.toPx())
          val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

          buckets.forEachIndexed { index, bucket ->
            val slotLeft = index * slotWidth
            val barLeft = slotLeft + (slotWidth - barWidth) / 2f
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

            val mobileBytes = if (networkFilter == NetworkFilter.WIFI) 0L else bucket.mobileTotalBytes
            val wifiBytes = if (networkFilter == NetworkFilter.MOBILE) 0L else bucket.wifiTotalBytes

            val mobileHeight =
              ((mobileBytes / scaleMax) * canvasHeight * animatedScale)
                .coerceIn(0f, canvasHeight)
            val wifiHeight =
              ((wifiBytes / scaleMax) * canvasHeight * animatedScale)
                .coerceIn(0f, canvasHeight - mobileHeight)

            val alpha = if (selectedIndex == null || selectedIndex == index) 1f else 0.36f

            if (mobileHeight > 0f) {
              val mobileTop = canvasHeight - mobileHeight
              drawRoundRect(
                brush = Brush.verticalGradient(
                  colors = listOf(mobileHighlight.copy(alpha = alpha), mobileColor.copy(alpha = alpha * 0.85f)),
                  startY = mobileTop,
                  endY = canvasHeight,
                ),
                topLeft = Offset(barLeft, mobileTop),
                size = Size(barWidth, mobileHeight),
                cornerRadius = if (wifiHeight <= 0f) cornerRadius else CornerRadius.Zero,
              )
            }

            if (wifiHeight > 0f) {
              val wifiTop = canvasHeight - mobileHeight - wifiHeight
              drawRoundRect(
                brush = Brush.verticalGradient(
                  colors = listOf(wifiHighlight.copy(alpha = alpha), wifiColor.copy(alpha = alpha * 0.82f)),
                  startY = wifiTop,
                  endY = canvasHeight - mobileHeight,
                ),
                topLeft = Offset(barLeft, wifiTop),
                size = Size(barWidth, wifiHeight),
                cornerRadius = cornerRadius,
              )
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
      Spacer(modifier = Modifier.weight(1f))
      if (peakBucket != null && maxBucketBytes > 0L) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoGraph,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "Peak ${peakBucket.label}: ${TelemetryFormatters.formatBytesCompact(maxBucketBytes)}",
            style = MonoMetricSmall,
            color = TextSecondary,
          )
        }
      }
    }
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
private fun SelectedBucketInspectorPill(
  bucket: DataBucket,
  networkFilter: NetworkFilter,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(TelemetrySurfaceElevated)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(12.dp))
      .padding(horizontal = 12.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = bucket.detailLabel,
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      if (networkFilter != NetworkFilter.MOBILE) {
        Text(
          text = "Wi-Fi ${TelemetryFormatters.formatBytes(bucket.wifiTotalBytes)}",
          style = MonoMetricMedium,
          color = WifiCyan,
        )
      }
      if (networkFilter != NetworkFilter.WIFI) {
        Text(
          text = "Mobile ${TelemetryFormatters.formatBytes(bucket.mobileTotalBytes)}",
          style = MonoMetricMedium,
          color = MobileAmber,
        )
      }
    }
  }
}

@Composable
private fun EmptyChartPlaceholder(modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .height(190.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(TelemetrySurfaceElevated.copy(alpha = 0.5f))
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
