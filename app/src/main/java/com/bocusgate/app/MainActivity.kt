package com.bocusgate.app

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.bocusgate.app.data.AppInfoProvider
import com.bocusgate.app.data.GatePreferences
import com.bocusgate.app.data.PermissionHelper
import com.bocusgate.app.data.UsageTracker
import com.bocusgate.app.service.MonitorService
import com.bocusgate.app.ui.screens.GateUiState
import com.bocusgate.app.ui.screens.MainScreen
import com.bocusgate.app.ui.theme.BocusGateTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private lateinit var prefs: GatePreferences
    private var uiState by mutableStateOf(GateUiState())

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0A0F1A")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#131B2E"))
        )

        prefs = GatePreferences(this)
        loadInstalledApps()

        setContent {
            BocusGateTheme {
                LaunchedEffect(Unit) {
                    while (true) {
                        refreshState()
                        delay(2000L)
                    }
                }

                MainScreen(
                    state = uiState,
                    onToggleStudyApp = ::handleToggleStudyApp,
                    onToggleBlockedApp = ::handleToggleBlockedApp,
                    onGoalMinutesChange = ::handleGoalMinutesChange,
                    onSetStrictLock = ::handleSetStrictLock,
                    onOpenStudyApp = { pkg -> AppInfoProvider.launchApp(this, pkg) },
                    onGrantUsageAccess = { PermissionHelper.openUsageAccessSettings(this) },
                    onGrantOverlay = { PermissionHelper.openOverlaySettings(this) },
                    onGrantNotifications = ::handleNotificationPermission,
                    onGrantBattery = { PermissionHelper.openBatteryOptimizationSettings(this) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
        ensureServiceState()
    }

    private fun loadInstalledApps() {
        lifecycleScope.launch {
            val (apps, safePackages) = withContext(Dispatchers.IO) {
                val list = AppInfoProvider.loadLaunchableApps(this@MainActivity)
                val safe = list
                    .map { it.packageName }
                    .filter { AppInfoProvider.isSafeToBlock(this@MainActivity, it) }
                    .toSet()
                list to safe
            }
            uiState = uiState.copy(
                installedApps = apps,
                safeToBlockPackages = safePackages,
                appsLoading = false
            )
            refreshState()
        }
    }

    private fun refreshState() {
        val studyPkgs = prefs.studyPackages
        val blockedPkgs = prefs.blockedPackages
        val goalMins = prefs.goalMinutes
        val strictActive = prefs.isStrictLockActive
        val hasUsage = PermissionHelper.hasUsageAccess(this)
        val hasOverlay = PermissionHelper.hasOverlayPermission(this)
        val hasNotif = PermissionHelper.hasNotificationPermission(this)
        val batteryOk = PermissionHelper.isIgnoringBatteryOptimizations(this)

        val breakdown = if (hasUsage && studyPkgs.isNotEmpty()) {
            UsageTracker.getTodayUsageByPackage(this, studyPkgs)
        } else {
            emptyMap()
        }
        val totalStudy = breakdown.values.sum()

        uiState = uiState.copy(
            studyPackages = studyPkgs,
            blockedPackages = blockedPkgs,
            goalMinutes = goalMins,
            studyMillisToday = totalStudy,
            studyUsageByPackage = breakdown,
            isStrictLockActive = strictActive,
            hasUsageAccess = hasUsage,
            hasOverlayPermission = hasOverlay,
            hasNotificationPermission = hasNotif,
            isBatteryUnrestricted = batteryOk
        )
    }

    private fun handleToggleStudyApp(packageName: String) {
        if (prefs.isLockedForEditing(uiState.studyMillisToday)) return
        if (prefs.blockedPackages.contains(packageName)) return

        val updated = prefs.studyPackages.toMutableSet()
        if (!updated.add(packageName)) {
            updated.remove(packageName)
        }
        prefs.studyPackages = updated
        refreshState()
    }

    private fun handleToggleBlockedApp(packageName: String) {
        if (prefs.studyPackages.contains(packageName)) return

        val current = prefs.blockedPackages.toMutableSet()
        val removing = current.contains(packageName)
        if (removing && prefs.isLockedForEditing(uiState.studyMillisToday)) {
            return
        }

        if (removing) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        prefs.blockedPackages = current
        refreshState()
        ensureServiceState()
    }

    private fun handleGoalMinutesChange(minutes: Int) {
        val clamped = minutes.coerceIn(GatePreferences.MIN_GOAL_MINUTES, GatePreferences.MAX_GOAL_MINUTES)
        if (prefs.isLockedForEditing(uiState.studyMillisToday) && clamped < prefs.goalMinutes) {
            return
        }
        prefs.goalMinutes = clamped
        refreshState()
    }

    private fun handleSetStrictLock(active: Boolean) {
        if (active) {
            if (!prefs.isConfigured() || !PermissionHelper.hasCorePermissions(this)) return
            prefs.isStrictLockActive = true
            MonitorService.startIfReady(this)
        } else {
            if (prefs.isLockedForEditing(uiState.studyMillisToday)) return
            prefs.isStrictLockActive = false
            MonitorService.stop(this)
        }
        refreshState()
    }

    private fun handleNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PermissionHelper.hasNotificationPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            PermissionHelper.openNotificationSettings(this)
        }
    }

    private fun ensureServiceState() {
        if (prefs.isStrictLockActive && prefs.isConfigured() && PermissionHelper.hasCorePermissions(this)) {
            MonitorService.startIfReady(this)
        }
    }
}
