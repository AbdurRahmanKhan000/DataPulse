package com.example

import com.example.data.preferences.SettingsDataStore
import com.example.model.AlertSettings
import com.example.model.DataBucket
import com.example.model.NetworkFilter
import com.example.model.ThresholdSeverity
import com.example.model.TodayUsageTotals
import com.example.notifications.ThresholdEvaluator
import com.example.ui.viewmodel.DashboardViewModel
import com.example.util.TelemetryFormatters
import com.example.util.TelemetryInsightsEngine
import com.example.util.TelemetryTimeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TelemetryUnitTest {

  @Test
  fun `formatBytes and formatBytesCompact render B KB MB GB and clamp negative inputs`() {
    assertEquals("0 B", TelemetryFormatters.formatBytes(-1024L))
    assertEquals("512 B", TelemetryFormatters.formatBytes(512L))
    assertEquals("2.0 KB", TelemetryFormatters.formatBytes(2048L))
    assertEquals("1.5 MB", TelemetryFormatters.formatBytes(1_572_864L))
    assertEquals("2.50 GB", TelemetryFormatters.formatBytes(2_684_354_560L))

    assertEquals("0B", TelemetryFormatters.formatBytesCompact(-50L))
    assertEquals("500B", TelemetryFormatters.formatBytesCompact(500L))
    assertEquals("2K", TelemetryFormatters.formatBytesCompact(2048L))
    assertEquals("1.5M", TelemetryFormatters.formatBytesCompact(1_572_864L))
    assertEquals("2.5G", TelemetryFormatters.formatBytesCompact(2_684_354_560L))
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
  fun `billing cycle start handles rollover across months and year boundary`() {
    val marchCal = Calendar.getInstance().apply {
      set(2026, Calendar.MARCH, 5, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    assertEquals("2026-02-15", TelemetryTimeHelper.startOfBillingCycleKey(15, marchCal.timeInMillis))

    val janCal = Calendar.getInstance().apply {
      set(2026, Calendar.JANUARY, 3, 8, 30, 0)
      set(Calendar.MILLISECOND, 0)
    }
    assertEquals("2025-12-20", TelemetryTimeHelper.startOfBillingCycleKey(20, janCal.timeInMillis))

    val exactDayCal = Calendar.getInstance().apply {
      set(2026, Calendar.APRIL, 15, 0, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    assertEquals("2026-04-15", TelemetryTimeHelper.startOfBillingCycleKey(15, exactDayCal.timeInMillis))
  }

  @Test
  fun `computeWindowStats computes totals averages and peak per network filter`() {
    val emptyStats = TelemetryInsightsEngine.computeWindowStats(emptyList(), NetworkFilter.ALL)
    assertEquals(0L, emptyStats.totalBytes)
    assertEquals(0L, emptyStats.averageBytesPerBucket)
    assertNull(emptyStats.peakBucket)

    val buckets = listOf(
      DataBucket(
        id = "d1",
        label = "Mon",
        detailLabel = "Apr 6",
        timestampMs = 1L,
        mobileRxBytes = 100L,
        mobileTxBytes = 50L,
        wifiRxBytes = 400L,
        wifiTxBytes = 100L,
      ),
      DataBucket(
        id = "d2",
        label = "Tue",
        detailLabel = "Apr 7",
        timestampMs = 2L,
        mobileRxBytes = 700L,
        mobileTxBytes = 100L,
        wifiRxBytes = 200L,
        wifiTxBytes = 50L,
      ),
      DataBucket(
        id = "d3",
        label = "Wed",
        detailLabel = "Apr 8",
        timestampMs = 3L,
        mobileRxBytes = 50L,
        mobileTxBytes = 0L,
        wifiRxBytes = 900L,
        wifiTxBytes = 100L,
      ),
    )

    val allStats = TelemetryInsightsEngine.computeWindowStats(buckets, NetworkFilter.ALL)
    assertEquals(2_750L, allStats.totalBytes)
    assertEquals(1_750L, allStats.wifiTotalBytes)
    assertEquals(1_000L, allStats.mobileTotalBytes)
    assertEquals(916L, allStats.averageBytesPerBucket)
    assertEquals("d2", allStats.peakBucket?.id)
    assertEquals(1_050L, allStats.peakBytes)

    val mobileStats = TelemetryInsightsEngine.computeWindowStats(buckets, NetworkFilter.MOBILE)
    assertEquals(1_000L, mobileStats.totalBytes)
    assertEquals(333L, mobileStats.averageBytesPerBucket)
    assertEquals("d2", mobileStats.peakBucket?.id)
    assertEquals(800L, mobileStats.peakBytes)

    val wifiStats = TelemetryInsightsEngine.computeWindowStats(buckets, NetworkFilter.WIFI)
    assertEquals(1_750L, wifiStats.totalBytes)
    assertEquals("d3", wifiStats.peakBucket?.id)
    assertEquals(1_000L, wifiStats.peakBytes)
  }

  @Test
  fun `computeHeadroom reports remaining bytes under limit and overage past limit`() {
    val under = TelemetryInsightsEngine.computeHeadroom(usedBytes = 400L, limitBytes = 1000L)
    assertFalse(under.isOverLimit)
    assertEquals(600L, under.remainingBytes)
    assertEquals(0L, under.overLimitBytes)
    assertEquals(40, under.percentUsed)

    val exact = TelemetryInsightsEngine.computeHeadroom(usedBytes = 1000L, limitBytes = 1000L)
    assertFalse(exact.isOverLimit)
    assertEquals(0L, exact.remainingBytes)
    assertEquals(0L, exact.overLimitBytes)
    assertEquals(100, exact.percentUsed)

    val over = TelemetryInsightsEngine.computeHeadroom(usedBytes = 1350L, limitBytes = 1000L)
    assertTrue(over.isOverLimit)
    assertEquals(0L, over.remainingBytes)
    assertEquals(350L, over.overLimitBytes)
    assertEquals(135, over.percentUsed)

    val zeroLimit = TelemetryInsightsEngine.computeHeadroom(usedBytes = 500L, limitBytes = 0L)
    assertFalse(zeroLimit.isOverLimit)
    assertEquals(0L, zeroLimit.limitBytes)
    assertEquals(0, zeroLimit.percentUsed)
  }

  @Test
  fun `computeCycleOutlook projects pace across 28-day February and flags over-pace correctly`() {
    val febMidCal = Calendar.getInstance().apply {
      set(2026, Calendar.FEBRUARY, 10, 14, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val settings = AlertSettings(
      monthlyMobileLimitGb = 20f,
      monthlyWifiLimitGb = 100f,
      billingCycleDay = 1,
    )
    // 2026 is non-leap year: Feb has 28 days. Day 10 => elapsed = 10, remaining = 18.
    // Mobile used: 10 GB => avg = 1 GB/day => projected = 28 GB (> 20 GB limit => over pace)
    // Wi-Fi used: 20 GB => avg = 2 GB/day => projected = 56 GB (< 100 GB limit => on track)
    val gb = 1024L * 1024L * 1024L
    val outlook = TelemetryInsightsEngine.computeCycleOutlook(
      cycleMobileBytes = 10L * gb,
      cycleWifiBytes = 20L * gb,
      settings = settings,
      nowMs = febMidCal.timeInMillis,
    )

    assertEquals(28, outlook.totalDaysInCycle)
    assertEquals(10, outlook.elapsedDays)
    assertEquals(18, outlook.daysRemaining)
    assertEquals(1L * gb, outlook.dailyMobileAverageBytes)
    assertEquals(28L * gb, outlook.projectedMobileBytes)
    assertTrue(outlook.isMobileOverPace)
    assertEquals(2L * gb, outlook.dailyWifiAverageBytes)
    assertEquals(56L * gb, outlook.projectedWifiBytes)
    assertFalse(outlook.isWifiOverPace)
  }

  @Test
  fun `computeDashboardInsights integrates headroom window stats and cycle outlook`() {
    val cal = Calendar.getInstance().apply {
      set(2026, Calendar.MAY, 15, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val mb = 1024L * 1024L
    val totals = TodayUsageTotals(
      mobileRxBytes = 300L * mb,
      mobileTxBytes = 100L * mb,
      wifiRxBytes = 800L * mb,
      wifiTxBytes = 200L * mb,
      cycleMobileBytes = 2000L * mb,
      cycleWifiBytes = 5000L * mb,
    )
    val settings = AlertSettings(
      dailyMobileLimitMb = 1000L,
      monthlyMobileLimitGb = 20f,
      dailyWifiLimitGb = 5f,
      monthlyWifiLimitGb = 100f,
      billingCycleDay = 15,
    )
    val buckets = listOf(
      DataBucket(
        id = "h0",
        label = "09",
        detailLabel = "09:00 – 09:59",
        timestampMs = cal.timeInMillis - 3_600_000L,
        mobileRxBytes = 300L * mb,
        mobileTxBytes = 100L * mb,
        wifiRxBytes = 800L * mb,
        wifiTxBytes = 200L * mb,
      ),
    )

    val insights = TelemetryInsightsEngine.computeDashboardInsights(
      buckets = buckets,
      filter = NetworkFilter.ALL,
      todayTotals = totals,
      settings = settings,
      nowMs = cal.timeInMillis,
    )

    assertEquals(1400L * mb, insights.windowStats.totalBytes)
    assertEquals(40, insights.mobileHeadroom.percentUsed)
    assertEquals(600L * mb, insights.mobileHeadroom.remainingBytes)
    assertEquals(1, insights.cycleOutlook.elapsedDays)
    assertEquals(31, insights.cycleOutlook.totalDaysInCycle)
  }
}
