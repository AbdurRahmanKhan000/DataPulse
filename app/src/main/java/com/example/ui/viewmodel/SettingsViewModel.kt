package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.UsageRepository
import com.example.model.AlertSettings
import com.example.notifications.NotificationHelper
import com.example.worker.DataSyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
  val settings: AlertSettings = AlertSettings(),
  val hasNotificationPermission: Boolean = true,
  val storedDaysCount: Int = 0,
  val isManualSyncing: Boolean = false,
  val showClearConfirmDialog: Boolean = false,
  val statusMessage: String? = null,
)

class SettingsViewModel(
  private val repository: UsageRepository,
  private val notificationHelper: NotificationHelper,
) : ViewModel() {

  private val hasNotificationPermFlow = MutableStateFlow(notificationHelper.hasNotificationPermission())
  private val isManualSyncingFlow = MutableStateFlow(false)
  private val showClearDialogFlow = MutableStateFlow(false)
  private val statusMessageFlow = MutableStateFlow<String?>(null)

  private val baseFlow =
    combine(
      repository.settingsFlow,
      hasNotificationPermFlow,
      repository.storedDaysCountFlow,
    ) { settings, hasNotifPerm, storedDays ->
      Triple(settings, hasNotifPerm, storedDays)
    }

  val uiState: StateFlow<SettingsUiState> =
    combine(
      baseFlow,
      isManualSyncingFlow,
      showClearDialogFlow,
      statusMessageFlow,
    ) { (settings, hasNotifPerm, storedDays), syncing, showClear, msg ->
      SettingsUiState(
        settings = settings,
        hasNotificationPermission = hasNotifPerm,
        storedDaysCount = storedDays,
        isManualSyncing = syncing,
        showClearConfirmDialog = showClear,
        statusMessage = msg,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = SettingsUiState(
        hasNotificationPermission = notificationHelper.hasNotificationPermission(),
      ),
    )

  fun refreshNotificationPermission() {
    hasNotificationPermFlow.value = notificationHelper.hasNotificationPermission()
  }

  fun setAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.updateSettings { it.copy(alertsEnabled = enabled) }
    }
  }

  fun setLivePollingEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.updateSettings { it.copy(livePollingEnabled = enabled) }
    }
  }

  fun setDailyMobileLimitMb(limitMb: Long) {
    viewModelScope.launch {
      repository.updateSettings { it.copy(dailyMobileLimitMb = limitMb) }
    }
  }

  fun setMonthlyMobileLimitGb(limitGb: Float) {
    viewModelScope.launch {
      repository.updateSettings { it.copy(monthlyMobileLimitGb = limitGb) }
    }
  }

  fun setDailyWifiLimitGb(limitGb: Float) {
    viewModelScope.launch {
      repository.updateSettings { it.copy(dailyWifiLimitGb = limitGb) }
    }
  }

  fun setMonthlyWifiLimitGb(limitGb: Float) {
    viewModelScope.launch {
      repository.updateSettings { it.copy(monthlyWifiLimitGb = limitGb) }
    }
  }

  fun setWarningThresholdPercent(percent: Int) {
    viewModelScope.launch {
      repository.updateSettings { it.copy(warningThresholdPercent = percent) }
    }
  }

  fun setBillingCycleDay(day: Int) {
    viewModelScope.launch {
      repository.updateSettings { it.copy(billingCycleDay = day) }
    }
  }

  fun runSnapshotSync(context: Context) {
    viewModelScope.launch {
      isManualSyncingFlow.value = true
      try {
        DataSyncWorker.triggerImmediateSync(context)
        val ok = repository.syncAndPersistSnapshot(forceBackfill = false)
        statusMessageFlow.value =
          if (ok) "Snapshot synced to Room storage." else "Grant Usage Access to sync telemetry."
      } finally {
        isManualSyncingFlow.value = false
      }
    }
  }

  fun requestClearHistory() {
    showClearDialogFlow.value = true
  }

  fun dismissClearHistory() {
    showClearDialogFlow.value = false
  }

  fun confirmClearHistory() {
    viewModelScope.launch {
      showClearDialogFlow.value = false
      repository.clearHistory()
      statusMessageFlow.value = "Local telemetry history cleared."
    }
  }

  fun clearStatusMessage() {
    statusMessageFlow.value = null
  }

  class Factory(
    private val repository: UsageRepository,
    private val notificationHelper: NotificationHelper,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return SettingsViewModel(repository, notificationHelper) as T
    }
  }
}
