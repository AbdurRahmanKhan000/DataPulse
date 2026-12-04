package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.MobileAmber
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.StatusSafeEmerald
import com.example.ui.theme.StatusSafeContainer
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryCanvas
import com.example.ui.theme.TelemetrySurface
import com.example.ui.theme.TelemetrySurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanContainer

@Composable
fun PermissionOnboardingScreen(
  onGrantPermissionClick: () -> Unit,
  onRecheckClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulseAlpha",
  )
  val ringScale by infiniteTransition.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.08f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1400),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "ringScale",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.radialGradient(
          colors = listOf(WifiCyanContainer.copy(alpha = 0.42f), TelemetryCanvas),
        )
      )
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 540.dp)
        .verticalScroll(rememberScrollState())
        .clip(RoundedCornerShape(24.dp))
        .background(TelemetrySurface)
        .border(1.dp, TelemetryBorder, RoundedCornerShape(24.dp))
        .padding(24.dp),
    ) {
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(999.dp))
          .background(StatusSafeContainer)
          .border(1.dp, StatusSafeEmerald.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
          .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Shield,
          contentDescription = null,
          tint = StatusSafeEmerald,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = stringResource(R.string.permission_privacy_pill),
          style = MonoMetricSmall,
          color = StatusSafeEmerald,
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier.size(58.dp),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .size(58.dp)
              .scale(ringScale)
              .clip(CircleShape)
              .border(1.dp, WifiCyan.copy(alpha = 0.25f), CircleShape),
          )
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(WifiCyanContainer)
              .border(1.dp, WifiCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Sensors,
              contentDescription = null,
              tint = WifiCyan,
              modifier = Modifier
                .size(26.dp)
                .alpha(pulseAlpha),
            )
          }
        }

        Column {
          Text(
            text = stringResource(R.string.permission_badge),
            style = MonoMetricSmall,
            color = MobileAmber,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = stringResource(R.string.permission_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = stringResource(R.string.permission_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = TextSecondary,
      )

      Spacer(modifier = Modifier.height(20.dp))

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(TelemetrySurfaceElevated)
          .border(1.dp, TelemetryBorder, RoundedCornerShape(16.dp))
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        OnboardingStepRow(
          stepNumber = "1",
          icon = Icons.Rounded.Settings,
          text = stringResource(R.string.permission_step_1),
        )
        OnboardingStepRow(
          stepNumber = "2",
          icon = Icons.Rounded.ToggleOn,
          text = stringResource(R.string.permission_step_2),
        )
        OnboardingStepRow(
          stepNumber = "3",
          icon = Icons.Rounded.Speed,
          text = stringResource(R.string.permission_step_3),
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      Button(
        onClick = onGrantPermissionClick,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("grant_usage_access_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = WifiCyan,
          contentColor = TelemetryCanvas,
        ),
      ) {
        Icon(
          imageVector = Icons.Rounded.LockOpen,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.permission_cta),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedButton(
        onClick = onRecheckClick,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("recheck_usage_access_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = null,
          tint = TextSecondary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.permission_recheck),
          color = TextPrimary,
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun OnboardingStepRow(stepNumber: String, icon: ImageVector, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(28.dp)
        .clip(CircleShape)
        .background(WifiCyanContainer)
        .border(1.dp, WifiCyan.copy(alpha = 0.5f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = "Step $stepNumber",
        tint = WifiCyan,
        modifier = Modifier.size(15.dp),
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = TextPrimary,
    )
  }
}
