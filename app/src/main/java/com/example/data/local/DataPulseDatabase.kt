package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    HourlyDeviceUsageEntity::class,
    DailyDeviceUsageEntity::class,
    AppUsageRecordEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class DataPulseDatabase : RoomDatabase() {
  abstract fun usageDao(): UsageDao

  companion object {
    @Volatile
    private var INSTANCE: DataPulseDatabase? = null

    fun getInstance(context: Context): DataPulseDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          DataPulseDatabase::class.java,
          "datapulse.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
