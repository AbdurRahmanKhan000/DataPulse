package com.example.model

enum class NetworkFilter {
  ALL,
  MOBILE,
  WIFI,
}

enum class TimeRange {
  TODAY_HOURLY,
  DAYS_7,
  DAYS_30,
}

enum class AppSortOption {
  TOTAL_DESC,
  MOBILE_DESC,
  WIFI_DESC,
  NAME_ASC,
}

enum class ActiveNetworkType {
  WIFI,
  MOBILE,
  OFFLINE,
}

data class DataBucket(
  val id: String,
  val label: String,
  val detailLabel: String,
  val timestampMs: Long,
  val mobileRxBytes: Long,
  val mobileTxBytes: Long,
  val wifiRxBytes: Long,
  val wifiTxBytes: Long,
) {
  val mobileTotalBytes: Long get() = mobileRxBytes + mobileTxBytes
  val wifiTotalBytes: Long get() = wifiRxBytes + wifiTxBytes
  val combinedTotalBytes: Long get() = mobileTotalBytes + wifiTotalBytes

  fun totalFor(filter: NetworkFilter): Long =
    when (filter) {
      NetworkFilter.ALL -> combinedTotalBytes
      NetworkFilter.MOBILE -> mobileTotalBytes
      NetworkFilter.WIFI -> wifiTotalBytes
    }
}

data class AppUsageSummary(
  val uid: Int,
  val packageName: String,
  val appName: String,
  val isSystemOrSpecial: Boolean,
  val mobileRxBytes: Long,
  val mobileTxBytes: Long,
  val wifiRxBytes: Long,
  val wifiTxBytes: Long,
  val lastSyncedAtMs: Long,
) {
  val mobileTotalBytes: Long get() = mobileRxBytes + mobileTxBytes
  val wifiTotalBytes: Long get() = wifiRxBytes + wifiTxBytes
  val combinedTotalBytes: Long get() = mobileTotalBytes + wifiTotalBytes
  val totalRxBytes: Long get() = mobileRxBytes + wifiRxBytes
  val totalTxBytes: Long get() = mobileTxBytes + wifiTxBytes

  fun totalFor(filter: NetworkFilter): Long =
    when (filter) {
      NetworkFilter.ALL -> combinedTotalBytes
      NetworkFilter.MOBILE -> mobileTotalBytes
      NetworkFilter.WIFI -> wifiTotalBytes
    }
}

data class TodayUsageTotals(
  val mobileRxBytes: Long = 0L,
  val mobileTxBytes: Long = 0L,
  val wifiRxBytes: Long = 0L,
  val wifiTxBytes: Long = 0L,
  val cycleMobileBytes: Long = 0L,
  val cycleWifiBytes: Long = 0L,
  val activeNetwork: ActiveNetworkType = ActiveNetworkType.OFFLINE,
  val lastSyncedAtMs: Long = 0L,
) {
  val mobileTotalBytes: Long get() = mobileRxBytes + mobileTxBytes
  val wifiTotalBytes: Long get() = wifiRxBytes + wifiTxBytes
  val combinedTotalBytes: Long get() = mobileTotalBytes + wifiTotalBytes
}

data class AlertSettings(
  val dailyMobileLimitMb: Long = 1024L,
  val monthlyMobileLimitGb: Float = 20f,
  val dailyWifiLimitGb: Float = 10f,
  val monthlyWifiLimitGb: Float = 200f,
  val warningThresholdPercent: Int = 80,
  val alertsEnabled: Boolean = true,
  val livePollingEnabled: Boolean = true,
  val billingCycleDay: Int = 1,
) {
  val dailyMobileLimitBytes: Long get() = dailyMobileLimitMb * 1024L * 1024L
  val monthlyMobileLimitBytes: Long get() = (monthlyMobileLimitGb * 1024f * 1024f * 1024f).toLong()
  val dailyWifiLimitBytes: Long get() = (dailyWifiLimitGb * 1024f * 1024f * 1024f).toLong()
  val monthlyWifiLimitBytes: Long get() = (monthlyWifiLimitGb * 1024f * 1024f * 1024f).toLong()
}

enum class ThresholdSeverity {
  NONE,
  WARNING,
  EXCEEDED,
}
