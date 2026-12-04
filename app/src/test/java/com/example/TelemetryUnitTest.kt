package com.example

import com.example.data.preferences.SettingsDataStore
import com.example.model.AlertSettings
import com.example.model.ThresholdSeverity
import com.example.notifications.ThresholdEvaluator
import com.example.ui.viewmodel.DashboardViewModel
import com.example.util.TelemetryFormatters
import com.example.util.TelemetryTimeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TelemetryUnitTest {

  @Test
  fun `formatBytes renders B KB MB GB and clamps negative inputs`() {
    assertEquals("0 B", TelemetryFormatters.formatBytes(-1024L))
    assertEquals("512 B", TelemetryFormatters.formatBytes(512L))
    assertEquals("2.0 KB", TelemetryFormatters.formatBytes(2048L))
    assertEquals("1.5 MB", TelemetryFormatters.formatBytes(1_572_864L))
    assertEquals("2.50 GB", TelemetryFormatters.formatBytes(2_684_354_560L))
  }

  @Test
  fun `computeSeverity classifies NONE WARNING EXCEEDED and guards zero limits`() {
    val limit = 1_000_000_000L
    assertEquals(
      ThresholdSeverity.NONE,
      ThresholdEvaluator.computeSeverity(usedBytes = 500_000_000L, limitBytes = 0L, warningPercent = 80),
    )
    assertEquals(
      ThresholdSeverity.NONE,
      ThresholdEvaluator.computeSeverity(usedBytes = 500_000_000L, limitBytes = -100L, warningPercent = 80),
    )
    assertEquals(
      ThresholdSeverity.NONE,
      ThresholdEvaluator.computeSeverity(usedBytes = 799_999_999L, limitBytes = limit, warningPercent = 80),
    )
    assertEquals(
      ThresholdSeverity.WARNING,
      ThresholdEvaluator.computeSeverity(usedBytes = 800_000_000L, limitBytes = limit, warningPercent = 80),
    )
    assertEquals(
      ThresholdSeverity.EXCEEDED,
      ThresholdEvaluator.computeSeverity(usedBytes = 1_000_000_000L, limitBytes = limit, warningPercent = 80),
    )
  }

  @Test
  fun `settings sanitization blocks non-finite floats and out-of-range thresholds`() {
    val malicious = AlertSettings(
      dailyMobileLimitMb = -500L,
      monthlyMobileLimitGb = Float.NaN,
      dailyWifiLimitGb = Float.POSITIVE_INFINITY,
      monthlyWifiLimitGb = -10f,
      warningThresholdPercent = 5,
      billingCycleDay = 99,
    )

    val safe = SettingsDataStore.sanitize(malicious)
    assertEquals(50L, safe.dailyMobileLimitMb)
    assertEquals(20f, safe.monthlyMobileLimitGb)
    assertEquals(10f, safe.dailyWifiLimitGb)
    assertEquals(5f, safe.monthlyWifiLimitGb)
    assertEquals(50, safe.warningThresholdPercent)
    assertEquals(28, safe.billingCycleDay)
    assertTrue(safe.dailyMobileLimitBytes > 0L)
    assertTrue(safe.monthlyMobileLimitBytes > 0L)

    val overMax = SettingsDataStore.sanitize(AlertSettings(dailyWifiLimitGb = 999f))
    assertEquals(500f, overMax.dailyWifiLimitGb)
  }

  @Test
  fun `search input sanitization strips control characters and caps length`() {
    val payload = "com.app\u0000\n\t" + "a".repeat(200)
    val sanitized = DashboardViewModel.sanitizeSearchInput(payload)
    assertEquals(80, sanitized.length)
    assertFalse(sanitized.contains('\u0000'))
    assertFalse(sanitized.contains('\n'))
    assertFalse(sanitized.contains('\t'))
  }

  @Test
  fun `billing cycle start rolls back one month when current day precedes cycle day`() {
    val cal = Calendar.getInstance().apply {
      set(2026, Calendar.MARCH, 5, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val key = TelemetryTimeHelper.startOfBillingCycleKey(billingCycleDay = 15, nowMs = cal.timeInMillis)
    assertEquals("2026-02-15", key)
  }
}
