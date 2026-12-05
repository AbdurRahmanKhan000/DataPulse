package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.MobileAmber
import com.example.ui.theme.MobileAmberContainer
import com.example.ui.theme.StatusSafeContainer
import com.example.ui.theme.StatusSafeEmerald
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetrySurface
import com.example.ui.theme.TelemetrySurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThresholdGuideBottomSheet(
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
        .padding(bottom = 28.dp)
        .testTag("threshold_guide_sheet"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(WifiCyanContainer)
              .border(1.dp, WifiCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.MenuBook,
              contentDescription = null,
              tint = WifiCyan,
              modifier = Modifier.size(21.dp),
            )
          }
          Column {
            Text(
              text = stringResource(R.string.guide_sheet_title),
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            Text(
              text = stringResource(R.string.guide_sheet_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("close_threshold_guide_button"),
        ) {
          Text(stringResource(R.string.action_done), color = WifiCyan)
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GuideTermCard(
          icon = Icons.Rounded.CellTower,
          accentColor = MobileAmber,
          containerColor = MobileAmberContainer,
          title = stringResource(R.string.guide_daily_mobile_title),
          description = stringResource(R.string.guide_daily_mobile_desc),
        )
        GuideTermCard(
          icon = Icons.Rounded.CalendarMonth,
          accentColor = MobileAmber,
          containerColor = MobileAmberContainer,
          title = stringResource(R.string.guide_cycle_mobile_title),
          description = stringResource(R.string.guide_cycle_mobile_desc),
        )
        GuideTermCard(
          icon = Icons.Rounded.Wifi,
          accentColor = WifiCyan,
          containerColor = WifiCyanContainer,
          title = stringResource(R.string.guide_daily_wifi_title),
          description = stringResource(R.string.guide_daily_wifi_desc),
        )
        GuideTermCard(
          icon = Icons.Rounded.Router,
          accentColor = WifiCyan,
          containerColor = WifiCyanContainer,
          title = stringResource(R.string.guide_cycle_wifi_title),
          description = stringResource(R.string.guide_cycle_wifi_desc),
        )
        GuideTermCard(
          icon = Icons.Rounded.NotificationsActive,
          accentColor = StatusSafeEmerald,
          containerColor = StatusSafeContainer,
          title = stringResource(R.string.guide_warning_trigger_title),
          description = stringResource(R.string.guide_warning_trigger_desc),
        )
        GuideTermCard(
          icon = Icons.Rounded.EventRepeat,
          accentColor = WifiCyan,
          containerColor = WifiCyanContainer,
          title = stringResource(R.string.guide_cycle_day_title),
          description = stringResource(R.string.guide_cycle_day_desc),
        )
        GuideTermCard(
          icon = Icons.Rounded.SwapVert,
          accentColor = TextPrimary,
          containerColor = TelemetrySurface,
          title = stringResource(R.string.guide_rx_tx_title),
          description = stringResource(R.string.guide_rx_tx_desc),
        )
      }
    }
  }
}

@Composable
private fun GuideTermCard(
  icon: ImageVector,
  accentColor: Color,
  containerColor: Color,
  title: String,
  description: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(TelemetrySurfaceElevated)
      .border(1.dp, TelemetryBorder, RoundedCornerShape(14.dp))
      .padding(14.dp),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(containerColor)
        .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accentColor,
        modifier = Modifier.size(18.dp),
      )
    }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )
    }
  }
}
