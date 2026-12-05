package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageDao {

  @Query("SELECT * FROM hourly_device_usage WHERE dateKey = :dateKey ORDER BY hour ASC")
  fun observeHourlyForDate(dateKey: String): Flow<List<HourlyDeviceUsageEntity>>

  @Query("SELECT * FROM daily_device_usage WHERE dateKey >= :startDateKey ORDER BY dateKey ASC")
  fun observeDailySince(startDateKey: String): Flow<List<DailyDeviceUsageEntity>>

  @Query("SELECT * FROM daily_device_usage WHERE dateKey >= :startDateKey ORDER BY dateKey ASC")
  suspend fun getDailySince(startDateKey: String): List<DailyDeviceUsageEntity>

  @Query("SELECT * FROM app_usage_records WHERE dateKey = :dateKey")
  fun observeAppsForDate(dateKey: String): Flow<List<AppUsageRecordEntity>>

  @Query(
    """
    SELECT * FROM app_usage_records
    WHERE dateKey >= :startDateKey
    ORDER BY dateKey ASC
    """
  )
  fun observeAppsSince(startDateKey: String): Flow<List<AppUsageRecordEntity>>

  @Query(
    """
    SELECT * FROM app_usage_records
    WHERE uid = :uid AND dateKey >= :startDateKey
    ORDER BY dateKey ASC
    """
  )
  fun observeHistoryForUid(uid: Int, startDateKey: String): Flow<List<AppUsageRecordEntity>>

  @Query("SELECT COUNT(*) FROM daily_device_usage")
  suspend fun getDailyRecordCount(): Int

  @Query("SELECT COUNT(*) FROM daily_device_usage")
  fun observeDailyRecordCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHourly(records: List<HourlyDeviceUsageEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDaily(records: List<DailyDeviceUsageEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertApps(records: List<AppUsageRecordEntity>)

  @Transaction
  suspend fun saveSnapshot(
    hourly: List<HourlyDeviceUsageEntity>,
    daily: List<DailyDeviceUsageEntity>,
    apps: List<AppUsageRecordEntity>,
  ) {
    if (hourly.isNotEmpty()) upsertHourly(hourly)
    if (daily.isNotEmpty()) upsertDaily(daily)
    if (apps.isNotEmpty()) upsertApps(apps)
  }

  @Query("DELETE FROM hourly_device_usage")
  suspend fun clearHourly()

  @Query("DELETE FROM daily_device_usage")
  suspend fun clearDaily()

  @Query("DELETE FROM app_usage_records")
  suspend fun clearApps()

  @Transaction
  suspend fun clearAllHistory() {
    clearHourly()
    clearDaily()
    clearApps()
  }
}
