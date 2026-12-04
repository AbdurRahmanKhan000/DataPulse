package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DailyDeviceUsageEntity
import com.example.data.local.DataPulseDatabase
import com.example.data.system.UsagePermissionChecker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches DataPulse`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("DataPulse", appName)
  }

  @Test
  fun `usage permission defaults to false in fresh Robolectric sandbox`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val checker = UsagePermissionChecker(context)
    assertFalse(checker.hasUsageStatsPermission())
  }

  @Test
  fun `room database persists and retrieves daily telemetry`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, DataPulseDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    try {
      val dao = db.usageDao()
      dao.upsertDaily(
        listOf(
          DailyDeviceUsageEntity(
            dateKey = "2026-12-04",
            dayStartMs = 1_764_806_400_000L,
            mobileRxBytes = 150_000_000L,
            mobileTxBytes = 25_000_000L,
            wifiRxBytes = 1_200_000_000L,
            wifiTxBytes = 120_000_000L,
            updatedAtMs = 1_764_830_000_000L,
          )
        )
      )

      val rows = dao.observeDailySince("2026-12-01").first()
      assertEquals(1, rows.size)
      assertEquals(150_000_000L, rows.first().mobileRxBytes)
      assertEquals(1_200_000_000L, rows.first().wifiRxBytes)
    } finally {
      db.close()
    }
  }
}
