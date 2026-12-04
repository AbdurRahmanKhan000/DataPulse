package com.example.notifications

import com.example.data.preferences.SettingsDataStore
import com.example.model.AlertSettings
import com.example.model.ThresholdSeverity
import com.example.model.TodayUsageTotals
import com.example.util.TelemetryFormatters
import com.example.util.TelemetryTimeHelper

class ThresholdEvaluator(
  private val settingsDataStore: SettingsDataStore,
  private val notificationHelper: NotificationHelper,
) {

  suspend fun evaluateAndNotify(
    totals: TodayUsageTotals,
    settings: AlertSettings,
    nowMs: Long = System.currentTimeMillis(),
  ) {
    if (!settings.alertsEnabled) return

    val todayKey = TelemetryTimeHelper.todayDateKey(nowMs)
    val cycleKey = TelemetryTimeHelper.startOfBillingCycleKey(settings.billingCycleDay, nowMs)

    checkThreshold(
      notificationId = 1001,
      periodKey = todayKey,
      metricId = "daily_mobile",
      label = "Daily Mobile Data",
      usedBytes = totals.mobileTotalBytes,
      limitBytes = settings.dailyMobileLimitBytes,
      warningPercent = settings.warningThresholdPercent,
    )

    checkThreshold(
      notificationId = 1002,
      periodKey = cycleKey,
      metricId = "cycle_mobile",
      label = "Cycle Mobile Data",
      usedBytes = totals.cycleMobileBytes,
      limitBytes = settings.monthlyMobileLimitBytes,
      warningPercent = settings.warningThresholdPercent,
    )

    checkThreshold(
      notificationId = 1003,
      periodKey = todayKey,
      metricId = "daily_wifi",
      label = "Daily Wi-Fi Data",
      usedBytes = totals.wifiTotalBytes,
      limitBytes = settings.dailyWifiLimitBytes,
      warningPercent = settings.warningThresholdPercent,
    )

    checkThreshold(
      notificationId = 1004,
      periodKey = cycleKey,
      metricId = "cycle_wifi",
      label = "Cycle Wi-Fi Data",
      usedBytes = totals.cycleWifiBytes,
      limitBytes = settings.monthlyWifiLimitBytes,
      warningPercent = settings.warningThresholdPercent,
    )
  }

  private suspend fun checkThreshold(
    notificationId: Int,
    periodKey: String,
    metricId: String,
    label: String,
    usedBytes: Long,
    limitBytes: Long,
    warningPercent: Int,
  ) {
    val severity = computeSeverity(usedBytes, limitBytes, warningPercent)
    if (severity == ThresholdSeverity.NONE) return

    val levelTag = if (severity == ThresholdSeverity.EXCEEDED) "exceeded" else "warn_$warningPercent"
    val alertKey = "${metricId}_${periodKey}_$levelTag"
    if (settingsDataStore.hasAlertBeenSent(alertKey)) return

    val usedText = TelemetryFormatters.formatBytes(usedBytes)
    val limitText = TelemetryFormatters.formatBytes(limitBytes)
    val percent = if (limitBytes > 0L) ((usedBytes * 100L) / limitBytes).toInt() else 0

    val title =
      if (severity == ThresholdSeverity.EXCEEDED) {
        "$label Limit Reached"
      } else {
        "$label at $percent% of Limit"
      }

    val body =
      if (severity == ThresholdSeverity.EXCEEDED) {
        "Used $usedText of your $limitText threshold."
      } else {
        "Used $usedText out of $limitText ($warningPercent% alert threshold)."
      }

    notificationHelper.postThresholdAlert(
      notificationId = notificationId,
      title = title,
      body = body,
      isExceeded = severity == ThresholdSeverity.EXCEEDED,
    )
    settingsDataStore.markAlertSent(alertKey)
  }

  companion object {
    fun computeSeverity(
      usedBytes: Long,
      limitBytes: Long,
      warningPercent: Int,
    ): ThresholdSeverity {
      if (limitBytes <= 0L) return ThresholdSeverity.NONE
      val ratio = usedBytes.toDouble() / limitBytes.toDouble()
      return when {
        ratio >= 1.0 -> ThresholdSeverity.EXCEEDED
        ratio >= (warningPercent / 100.0) -> ThresholdSeverity.WARNING
        else -> ThresholdSeverity.NONE
      }
    }
  }
}
