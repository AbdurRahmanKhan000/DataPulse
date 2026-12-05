package com.example.util

import com.example.model.AlertSettings
import com.example.model.DataBucket
import com.example.model.NetworkFilter
import com.example.model.TodayUsageTotals
import java.util.Calendar

data class WindowStats(
  val totalBytes: Long = 0L,
  val wifiTotalBytes: Long = 0L,
  val mobileTotalBytes: Long = 0L,
  val averageBytesPerBucket: Long = 0L,
  val peakBucket: DataBucket? = null,
  val peakBytes: Long = 0L,
)

data class ThresholdHeadroom(
  val usedBytes: Long = 0L,
  val limitBytes: Long = 0L,
  val remainingBytes: Long = 0L,
  val overLimitBytes: Long = 0L,
  val percentUsed: Int = 0,
  val isOverLimit: Boolean = false,
)

data class CycleOutlook(
  val elapsedDays: Int = 1,
  val totalDaysInCycle: Int = 30,
  val daysRemaining: Int = 29,
  val dailyMobileAverageBytes: Long = 0L,
  val dailyWifiAverageBytes: Long = 0L,
  val projectedMobileBytes: Long = 0L,
  val projectedWifiBytes: Long = 0L,
  val isMobileOverPace: Boolean = false,
  val isWifiOverPace: Boolean = false,
)

data class DashboardInsights(
  val windowStats: WindowStats = WindowStats(),
  val mobileHeadroom: ThresholdHeadroom = ThresholdHeadroom(),
  val wifiHeadroom: ThresholdHeadroom = ThresholdHeadroom(),
  val cycleOutlook: CycleOutlook = CycleOutlook(),
)

object TelemetryInsightsEngine {

  fun computeDashboardInsights(
    buckets: List<DataBucket>,
    filter: NetworkFilter,
    todayTotals: TodayUsageTotals,
    settings: AlertSettings,
    nowMs: Long = System.currentTimeMillis(),
  ): DashboardInsights {
    return DashboardInsights(
      windowStats = computeWindowStats(buckets, filter),
      mobileHeadroom = computeHeadroom(todayTotals.mobileTotalBytes, settings.dailyMobileLimitBytes),
      wifiHeadroom = computeHeadroom(todayTotals.wifiTotalBytes, settings.dailyWifiLimitBytes),
      cycleOutlook =
        computeCycleOutlook(
          cycleMobileBytes = todayTotals.cycleMobileBytes,
          cycleWifiBytes = todayTotals.cycleWifiBytes,
          settings = settings,
          nowMs = nowMs,
        ),
    )
  }

  fun computeWindowStats(buckets: List<DataBucket>, filter: NetworkFilter): WindowStats {
    if (buckets.isEmpty()) return WindowStats()
    val wifiSum = buckets.sumOf { it.wifiTotalBytes }
    val mobileSum = buckets.sumOf { it.mobileTotalBytes }
    val total = buckets.sumOf { it.totalFor(filter) }
    val avg = total / buckets.size.coerceAtLeast(1)
    val peak = buckets.maxByOrNull { it.totalFor(filter) }
    val peakBytes = peak?.totalFor(filter) ?: 0L
    return WindowStats(
      totalBytes = total,
      wifiTotalBytes = wifiSum,
      mobileTotalBytes = mobileSum,
      averageBytesPerBucket = avg,
      peakBucket = if (peakBytes > 0L) peak else null,
      peakBytes = peakBytes,
    )
  }

  fun computeHeadroom(usedBytes: Long, limitBytes: Long): ThresholdHeadroom {
    val safeUsed = usedBytes.coerceAtLeast(0L)
    val safeLimit = limitBytes.coerceAtLeast(0L)
    if (safeLimit == 0L) {
      return ThresholdHeadroom(usedBytes = safeUsed, limitBytes = 0L)
    }
    val remaining = (safeLimit - safeUsed).coerceAtLeast(0L)
    val over = (safeUsed - safeLimit).coerceAtLeast(0L)
    val pct = ((safeUsed * 100L) / safeLimit).toInt().coerceAtLeast(0)
    return ThresholdHeadroom(
      usedBytes = safeUsed,
      limitBytes = safeLimit,
      remainingBytes = remaining,
      overLimitBytes = over,
      percentUsed = pct,
      isOverLimit = safeUsed > safeLimit,
    )
  }

  fun computeCycleOutlook(
    cycleMobileBytes: Long,
    cycleWifiBytes: Long,
    settings: AlertSettings,
    nowMs: Long = System.currentTimeMillis(),
  ): CycleOutlook {
    val safeDay = settings.billingCycleDay.coerceIn(1, 28)

    val todayCal = Calendar.getInstance().apply {
      timeInMillis = nowMs
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val cycleStart = Calendar.getInstance().apply {
      timeInMillis = todayCal.timeInMillis
      if (get(Calendar.DAY_OF_MONTH) < safeDay) {
        add(Calendar.MONTH, -1)
      }
      set(Calendar.DAY_OF_MONTH, safeDay)
    }

    val cycleEnd = (cycleStart.clone() as Calendar).apply {
      add(Calendar.MONTH, 1)
    }

    val totalDaysInCycle = countCalendarDays(cycleStart, cycleEnd).coerceIn(28, 31)
    val elapsedDays = (countCalendarDays(cycleStart, todayCal) + 1).coerceIn(1, totalDaysInCycle)
    val daysRemaining = (totalDaysInCycle - elapsedDays).coerceAtLeast(0)

    val safeMobile = cycleMobileBytes.coerceAtLeast(0L)
    val safeWifi = cycleWifiBytes.coerceAtLeast(0L)

    val dailyMobileAvg = safeMobile / elapsedDays
    val dailyWifiAvg = safeWifi / elapsedDays

    val projectedMobile = dailyMobileAvg * totalDaysInCycle
    val projectedWifi = dailyWifiAvg * totalDaysInCycle

    return CycleOutlook(
      elapsedDays = elapsedDays,
      totalDaysInCycle = totalDaysInCycle,
      daysRemaining = daysRemaining,
      dailyMobileAverageBytes = dailyMobileAvg,
      dailyWifiAverageBytes = dailyWifiAvg,
      projectedMobileBytes = projectedMobile,
      projectedWifiBytes = projectedWifi,
      isMobileOverPace =
        settings.monthlyMobileLimitBytes > 0L && projectedMobile > settings.monthlyMobileLimitBytes,
      isWifiOverPace =
        settings.monthlyWifiLimitBytes > 0L && projectedWifi > settings.monthlyWifiLimitBytes,
    )
  }

  private fun countCalendarDays(start: Calendar, endExclusive: Calendar): Int {
    val cursor = start.clone() as Calendar
    var count = 0
    while (cursor.before(endExclusive) && count < 40) {
      cursor.add(Calendar.DAY_OF_YEAR, 1)
      count++
    }
    return count
  }
}
