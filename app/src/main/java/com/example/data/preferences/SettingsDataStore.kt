package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlertSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataPulsePrefs: DataStore<Preferences> by preferencesDataStore(name = "datapulse_settings")

class SettingsDataStore(private val context: Context) {

  private object Keys {
    val DAILY_MOBILE_LIMIT_MB = longPreferencesKey("daily_mobile_limit_mb")
    val MONTHLY_MOBILE_LIMIT_GB = floatPreferencesKey("monthly_mobile_limit_gb")
    val DAILY_WIFI_LIMIT_GB = floatPreferencesKey("daily_wifi_limit_gb")
    val MONTHLY_WIFI_LIMIT_GB = floatPreferencesKey("monthly_wifi_limit_gb")
    val WARNING_PERCENT = intPreferencesKey("warning_percent")
    val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
    val LIVE_POLLING_ENABLED = booleanPreferencesKey("live_polling_enabled")
    val BILLING_CYCLE_DAY = intPreferencesKey("billing_cycle_day")
    val SENT_ALERT_KEYS = stringSetPreferencesKey("sent_alert_keys")
  }

  val alertSettings: Flow<AlertSettings> =
    context.dataPulsePrefs.data.map { prefs ->
      sanitize(
        AlertSettings(
          dailyMobileLimitMb = prefs[Keys.DAILY_MOBILE_LIMIT_MB] ?: 1024L,
          monthlyMobileLimitGb = prefs[Keys.MONTHLY_MOBILE_LIMIT_GB] ?: 20f,
          dailyWifiLimitGb = prefs[Keys.DAILY_WIFI_LIMIT_GB] ?: 10f,
          monthlyWifiLimitGb = prefs[Keys.MONTHLY_WIFI_LIMIT_GB] ?: 200f,
          warningThresholdPercent = prefs[Keys.WARNING_PERCENT] ?: 80,
          alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
          livePollingEnabled = prefs[Keys.LIVE_POLLING_ENABLED] ?: true,
          billingCycleDay = prefs[Keys.BILLING_CYCLE_DAY] ?: 1,
        )
      )
    }

  suspend fun getCurrentSettings(): AlertSettings = alertSettings.first()

  suspend fun updateSettings(transform: (AlertSettings) -> AlertSettings) {
    context.dataPulsePrefs.edit { prefs ->
      val current =
        sanitize(
          AlertSettings(
            dailyMobileLimitMb = prefs[Keys.DAILY_MOBILE_LIMIT_MB] ?: 1024L,
            monthlyMobileLimitGb = prefs[Keys.MONTHLY_MOBILE_LIMIT_GB] ?: 20f,
            dailyWifiLimitGb = prefs[Keys.DAILY_WIFI_LIMIT_GB] ?: 10f,
            monthlyWifiLimitGb = prefs[Keys.MONTHLY_WIFI_LIMIT_GB] ?: 200f,
            warningThresholdPercent = prefs[Keys.WARNING_PERCENT] ?: 80,
            alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
            livePollingEnabled = prefs[Keys.LIVE_POLLING_ENABLED] ?: true,
            billingCycleDay = prefs[Keys.BILLING_CYCLE_DAY] ?: 1,
          )
        )
      val updated = sanitize(transform(current))
      prefs[Keys.DAILY_MOBILE_LIMIT_MB] = updated.dailyMobileLimitMb
      prefs[Keys.MONTHLY_MOBILE_LIMIT_GB] = updated.monthlyMobileLimitGb
      prefs[Keys.DAILY_WIFI_LIMIT_GB] = updated.dailyWifiLimitGb
      prefs[Keys.MONTHLY_WIFI_LIMIT_GB] = updated.monthlyWifiLimitGb
      prefs[Keys.WARNING_PERCENT] = updated.warningThresholdPercent
      prefs[Keys.ALERTS_ENABLED] = updated.alertsEnabled
      prefs[Keys.LIVE_POLLING_ENABLED] = updated.livePollingEnabled
      prefs[Keys.BILLING_CYCLE_DAY] = updated.billingCycleDay
    }
  }

  suspend fun hasAlertBeenSent(alertKey: String): Boolean {
    val keys = context.dataPulsePrefs.data.first()[Keys.SENT_ALERT_KEYS] ?: emptySet()
    return alertKey in keys
  }

  suspend fun markAlertSent(alertKey: String) {
    val safeKey = alertKey.trim().take(80)
    if (safeKey.isEmpty()) return
    context.dataPulsePrefs.edit { prefs ->
      val current = prefs[Keys.SENT_ALERT_KEYS] ?: emptySet()
      val merged = current + safeKey
      // Keep deterministic latest entries sorted lexicographically (keys embed YYYY-MM-DD)
      val trimmed =
        if (merged.size > 60) merged.sortedDescending().take(40).toSet() else merged
      prefs[Keys.SENT_ALERT_KEYS] = trimmed
    }
  }

  suspend fun clearSentAlerts() {
    context.dataPulsePrefs.edit { prefs ->
      prefs.remove(Keys.SENT_ALERT_KEYS)
    }
  }

  companion object {
    fun sanitize(settings: AlertSettings): AlertSettings =
      AlertSettings(
        dailyMobileLimitMb = settings.dailyMobileLimitMb.coerceIn(50L, 102_400L),
        monthlyMobileLimitGb =
          settings.monthlyMobileLimitGb.takeIf { it.isFinite() }?.coerceIn(1f, 1000f) ?: 20f,
        dailyWifiLimitGb =
          settings.dailyWifiLimitGb.takeIf { it.isFinite() }?.coerceIn(1f, 500f) ?: 10f,
        monthlyWifiLimitGb =
          settings.monthlyWifiLimitGb.takeIf { it.isFinite() }?.coerceIn(5f, 5000f) ?: 200f,
        warningThresholdPercent = settings.warningThresholdPercent.coerceIn(50, 95),
        alertsEnabled = settings.alertsEnabled,
        livePollingEnabled = settings.livePollingEnabled,
        billingCycleDay = settings.billingCycleDay.coerceIn(1, 28),
      )
  }
}
