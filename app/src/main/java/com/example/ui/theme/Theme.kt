package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DataPulseDarkColorScheme = darkColorScheme(
  primary = WifiCyan,
  onPrimary = TelemetryCanvas,
  primaryContainer = WifiCyanContainer,
  onPrimaryContainer = WifiCyan,
  secondary = MobileAmber,
  onSecondary = TelemetryCanvas,
  secondaryContainer = MobileAmberContainer,
  onSecondaryContainer = MobileAmber,
  tertiary = StatusSafeEmerald,
  onTertiary = TelemetryCanvas,
  tertiaryContainer = StatusSafeContainer,
  onTertiaryContainer = StatusSafeEmerald,
  background = TelemetryCanvas,
  onBackground = TextPrimary,
  surface = TelemetrySurface,
  onSurface = TextPrimary,
  surfaceVariant = TelemetrySurfaceElevated,
  onSurfaceVariant = TextSecondary,
  outline = TelemetryBorder,
  outlineVariant = TelemetryBorder,
  error = StatusCriticalCoral,
  onError = TelemetryCanvas,
  errorContainer = StatusCriticalContainer,
  onErrorContainer = StatusCriticalCoral,
)

private val DataPulseShapes = Shapes(
  small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
  medium = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
  large = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
)

@Composable
fun DataPulseTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = DataPulseDarkColorScheme,
    typography = DataPulseTypography,
    shapes = DataPulseShapes,
    content = content,
  )
}
