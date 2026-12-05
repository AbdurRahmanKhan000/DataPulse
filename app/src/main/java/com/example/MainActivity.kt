package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PermissionOnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DataPulseTheme
import com.example.ui.theme.TelemetryCanvas
import com.example.ui.theme.TelemetrySurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WifiCyan
import com.example.ui.theme.WifiCyanContainer
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.serialization.Serializable

@Serializable
object DashboardRoute

@Serializable
object SettingsRoute

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val container = (application as DataPulseApplication).container

    setContent {
      DataPulseTheme {
        DataPulseAppRoot(container = container)
      }
    }
  }
}

@Composable
fun DataPulseAppRoot(container: AppContainer) {
  val dashboardViewModel: DashboardViewModel =
    viewModel(
      factory = DashboardViewModel.Factory(
        repository = container.usageRepository,
        packageResolver = container.packageResolver,
      )
    )
  val settingsViewModel: SettingsViewModel =
    viewModel(
      factory = SettingsViewModel.Factory(
        repository = container.usageRepository,
        notificationHelper = container.notificationHelper,
      )
    )

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          dashboardViewModel.onAppResumed()
          settingsViewModel.refreshNotificationPermission()
        }
        Lifecycle.Event.ON_PAUSE -> dashboardViewModel.onAppPaused()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
  val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val isDashboardSelected = currentDestination?.hasRoute<DashboardRoute>() ?: true
  val isSettingsSelected = currentDestination?.hasRoute<SettingsRoute>() ?: false

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 680.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = TelemetryCanvas,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (!useRail) {
          NavigationBar(containerColor = TelemetrySurface) {
            NavigationBarItem(
              selected = isDashboardSelected,
              onClick = {
                navController.navigate(DashboardRoute) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = if (isDashboardSelected) Icons.Rounded.Analytics else Icons.Outlined.Analytics,
                  contentDescription = stringResource(R.string.nav_dashboard),
                )
              },
              label = { Text(stringResource(R.string.nav_dashboard)) },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = WifiCyan,
                selectedTextColor = WifiCyan,
                indicatorColor = WifiCyanContainer,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
              ),
              modifier = Modifier.testTag("nav_dashboard_tab"),
            )
            NavigationBarItem(
              selected = isSettingsSelected,
              onClick = {
                navController.navigate(SettingsRoute) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = if (isSettingsSelected) Icons.Rounded.Tune else Icons.Outlined.Tune,
                  contentDescription = stringResource(R.string.nav_settings),
                )
              },
              label = { Text(stringResource(R.string.nav_settings)) },
              colors = NavigationBarItemDefaults.colors(
                selectedIconColor = WifiCyan,
                selectedTextColor = WifiCyan,
                indicatorColor = WifiCyanContainer,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
              ),
              modifier = Modifier.testTag("nav_settings_tab"),
            )
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(containerColor = TelemetrySurface) {
            NavigationRailItem(
              selected = isDashboardSelected,
              onClick = {
                navController.navigate(DashboardRoute) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = if (isDashboardSelected) Icons.Rounded.Analytics else Icons.Outlined.Analytics,
                  contentDescription = stringResource(R.string.nav_dashboard),
                )
              },
              label = { Text(stringResource(R.string.nav_dashboard)) },
              colors = NavigationRailItemDefaults.colors(
                selectedIconColor = WifiCyan,
                selectedTextColor = WifiCyan,
                indicatorColor = WifiCyanContainer,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
              ),
              modifier = Modifier.testTag("nav_dashboard_rail"),
            )
            NavigationRailItem(
              selected = isSettingsSelected,
              onClick = {
                navController.navigate(SettingsRoute) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {
                Icon(
                  imageVector = if (isSettingsSelected) Icons.Rounded.Tune else Icons.Outlined.Tune,
                  contentDescription = stringResource(R.string.nav_settings),
                )
              },
              label = { Text(stringResource(R.string.nav_settings)) },
              colors = NavigationRailItemDefaults.colors(
                selectedIconColor = WifiCyan,
                selectedTextColor = WifiCyan,
                indicatorColor = WifiCyanContainer,
                unselectedIconColor = TextSecondary,
                unselectedTextColor = TextSecondary,
              ),
              modifier = Modifier.testTag("nav_settings_rail"),
            )
          }
        }

        NavHost(
          navController = navController,
          startDestination = DashboardRoute,
          modifier = Modifier.weight(1f),
        ) {
          composable<DashboardRoute> {
            if (!dashboardState.hasUsagePermission) {
              PermissionOnboardingScreen(
                onGrantPermissionClick = {
                  context.startActivity(container.permissionChecker.createUsageAccessSettingsIntent())
                },
                onRecheckClick = {
                  dashboardViewModel.onAppResumed()
                },
              )
            } else {
              DashboardScreen(
                uiState = dashboardState,
                packageResolver = container.packageResolver,
                onSyncNow = dashboardViewModel::syncNow,
                onTimeRangeChange = dashboardViewModel::setTimeRange,
                onNetworkFilterChange = dashboardViewModel::setNetworkFilter,
                onSortOptionChange = dashboardViewModel::setSortOption,
                onSearchQueryChange = dashboardViewModel::setSearchQuery,
                onToggleSystemApps = dashboardViewModel::toggleIncludeSystemApps,
                onSelectBucket = dashboardViewModel::selectChartBucket,
                onAppClick = dashboardViewModel::openAppDetail,
                onDismissAppDetail = dashboardViewModel::closeAppDetail,
              )
            }
          }

          composable<SettingsRoute> {
            SettingsScreen(
              uiState = settingsState,
              onAlertsEnabledChange = settingsViewModel::setAlertsEnabled,
              onLivePollingChange = settingsViewModel::setLivePollingEnabled,
              onDailyMobileLimitChange = settingsViewModel::setDailyMobileLimitMb,
              onMonthlyMobileLimitChange = settingsViewModel::setMonthlyMobileLimitGb,
              onDailyWifiLimitChange = settingsViewModel::setDailyWifiLimitGb,
              onMonthlyWifiLimitChange = settingsViewModel::setMonthlyWifiLimitGb,
              onWarningPercentChange = settingsViewModel::setWarningThresholdPercent,
              onBillingCycleDayChange = settingsViewModel::setBillingCycleDay,
              onRefreshNotificationPerm = settingsViewModel::refreshNotificationPermission,
              onRunSnapshotSync = { settingsViewModel.runSnapshotSync(context) },
              onRequestClearHistory = settingsViewModel::requestClearHistory,
              onDismissClearHistory = settingsViewModel::dismissClearHistory,
              onConfirmClearHistory = settingsViewModel::confirmClearHistory,
              onClearStatusMessage = settingsViewModel::clearStatusMessage,
              onOpenGuideSheet = settingsViewModel::openGuideSheet,
              onDismissGuideSheet = settingsViewModel::closeGuideSheet,
            )
          }
        }
      }
    }
  }
}
