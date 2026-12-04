package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.system.PackageResolver
import com.example.ui.theme.MobileAmber
import com.example.ui.theme.MobileAmberContainer
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetrySurfaceElevated
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppIconBadge(
  uid: Int,
  appName: String,
  isSystemOrSpecial: Boolean,
  packageResolver: PackageResolver,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val bitmap by produceState<ImageBitmap?>(initialValue = null, uid) {
    value =
      withContext(Dispatchers.IO) {
        val drawable = packageResolver.resolveIcon(uid)
        drawable?.let {
          runCatching { it.toBitmap(width = 96, height = 96).asImageBitmap() }.getOrNull()
        }
      }
  }

  val shape = RoundedCornerShape(12.dp)
  val fallbackGradient =
    if (isSystemOrSpecial) {
      Brush.linearGradient(listOf(MobileAmberContainer, TelemetrySurfaceElevated))
    } else {
      Brush.linearGradient(listOf(WifiCyanContainer, TelemetrySurfaceElevated))
    }

  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(fallbackGradient)
      .border(1.dp, TelemetryBorder, shape),
    contentAlignment = Alignment.Center,
  ) {
    val loaded = bitmap
    if (loaded != null) {
      Image(
        bitmap = loaded,
        contentDescription = appName,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .padding(3.dp)
          .clip(RoundedCornerShape(9.dp)),
      )
    } else {
      Icon(
        imageVector = if (isSystemOrSpecial) Icons.Rounded.Memory else Icons.Rounded.Android,
        contentDescription = appName,
        tint = if (isSystemOrSpecial) MobileAmber else WifiCyan,
        modifier = Modifier.size(size * 0.52f),
      )
    }
  }
}
