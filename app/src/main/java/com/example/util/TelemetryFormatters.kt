package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TelemetryFormatters {

  private const val KB = 1024.0
  private const val MB = KB * 1024.0
  private const val GB = MB * 1024.0

  fun formatBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L).toDouble()
    return when {
      safe < KB -> "${bytes.coerceAtLeast(0L)} B"
      safe < MB -> String.format(Locale.US, "%.1f KB", safe / KB)
      safe < GB -> String.format(Locale.US, "%.1f MB", safe / MB)
      else -> String.format(Locale.US, "%.2f GB", safe / GB)
    }
  }

  fun formatBytesCompact(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L).toDouble()
    return when {
      safe < KB -> "${bytes.coerceAtLeast(0L)}B"
      safe < MB -> String.format(Locale.US, "%.0fK", safe / KB)
      safe < GB -> String.format(Locale.US, "%.1fM", safe / MB)
      else -> String.format(Locale.US, "%.1fG", safe / GB)
    }
  }

  fun formatTimeAgo(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "Never synced"
    val diffSec = ((nowMs - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
      diffSec < 5L -> "Just now"
      diffSec < 60L -> "${diffSec}s ago"
      diffSec < 3600L -> "${diffSec / 60L}m ago"
      diffSec < 86_400L -> "${diffSec / 3600L}h ago"
      else -> "${diffSec / 86_400L}d ago"
    }
  }

  fun formatClockTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "--:--"
    val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    return fmt.format(Date(timestampMs))
  }
}

object TelemetryTimeHelper {

  fun dateKeyFor(calendar: Calendar): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(calendar.time)
  }

  fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
    return dateKeyFor(cal)
  }

  fun dateKeyDaysAgo(daysAgo: Int, nowMs: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMs
      add(Calendar.DAY_OF_YEAR, -daysAgo)
    }
    return dateKeyFor(cal)
  }

  fun startOfDayMs(daysAgo: Int = 0, nowMs: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMs
      add(Calendar.DAY_OF_YEAR, -daysAgo)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
  }

  fun startOfBillingCycleKey(billingCycleDay: Int, nowMs: Long = System.currentTimeMillis()): String {
    val safeDay = billingCycleDay.coerceIn(1, 28)
    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
    val currentDay = cal.get(Calendar.DAY_OF_MONTH)
    if (currentDay < safeDay) {
      cal.add(Calendar.MONTH, -1)
    }
    cal.set(Calendar.DAY_OF_MONTH, safeDay)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return dateKeyFor(cal)
  }

  fun shortDayLabel(dayStartMs: Long): String {
    val fmt = SimpleDateFormat("EEE", Locale.US)
    return fmt.format(Date(dayStartMs))
  }

  fun mediumDateLabel(dayStartMs: Long): String {
    val fmt = SimpleDateFormat("MMM d", Locale.US)
    return fmt.format(Date(dayStartMs))
  }

  fun hourLabel(hour: Int): String = String.format(Locale.US, "%02d", hour)

  fun hourDetailLabel(hour: Int): String = String.format(Locale.US, "%02d:00 – %02d:59", hour, hour)
}
