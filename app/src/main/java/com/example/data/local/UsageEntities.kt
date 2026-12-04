package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hourly_device_usage", primaryKeys = ["dateKey", "hour"])
data class HourlyDeviceUsageEntity(
  val dateKey: String,
  val hour: Int,
  val hourStartMs: Long,
  val mobileRxBytes: Long,
  val mobileTxBytes: Long,
  val wifiRxBytes: Long,
  val wifiTxBytes: Long,
  val updatedAtMs: Long,
)

@Entity(tableName = "daily_device_usage")
data class DailyDeviceUsageEntity(
  @PrimaryKey val dateKey: String,
  val dayStartMs: Long,
  val mobileRxBytes: Long,
  val mobileTxBytes: Long,
  val wifiRxBytes: Long,
  val wifiTxBytes: Long,
  val updatedAtMs: Long,
)

@Entity(tableName = "app_usage_records", primaryKeys = ["dateKey", "uid"])
data class AppUsageRecordEntity(
  val dateKey: String,
  val uid: Int,
  val packageName: String,
  val appName: String,
  val isSystemOrSpecial: Boolean,
  val mobileRxBytes: Long,
  val mobileTxBytes: Long,
  val wifiRxBytes: Long,
  val wifiTxBytes: Long,
  val updatedAtMs: Long,
)
