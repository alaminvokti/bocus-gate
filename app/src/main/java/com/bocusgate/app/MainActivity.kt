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
import java.util.concurrent.TimeUnit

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
            statusBarStyle = SystemBarStyle.light(
                Color.parseColor("#F7F7F7"),
                Color.parseColor("#F7F7F7")
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.parseColor("#F7F7F7"),
                Color.parseColor("#F7F7F7")
            )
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
                    onAddBlockedWebsite = ::handleAddBlockedWebsite,
                    onRemoveBlockedWebsite = ::handleRemoveBlockedWebsite,
                    onGoalMinutesChange = ::handleGoalMinutesChange,
                    onSetStrictLock = ::handleSetStrictLock,
                    onOpenStudyApp = { pkg -> AppInfoProvider.launchApp(this, pkg) },
                    onGrantUsageAccess = { PermissionHelper.openUsageAccessSettings(this) },
                    onGrantOverlay = { PermissionHelper.openOverlaySettings(this) },
                    onGrantAccessibility = { PermissionHelper.openAccessibilitySettings(this) },
                    onGrantNotifications = ::handleNotificationPermission,
                    onGrantBattery = { PermissionHelper.openBatteryOptimizationSettings(this) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
        maybeBackfillHistory()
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

    private fun maybeBackfillHistory() {
        if (prefs.hasBackfilledHistory) return
        if (prefs.studyPackages.isEmpty() || !PermissionHelper.hasUsageAccess(this)) return

        lifecycleScope.launch {
            val backfilled = withContext(Dispatchers.IO) {
                UsageTracker.getPastMonthMinutesByDay(this@MainActivity, prefs.studyPackages, daysBack = 30)
            }
            prefs.mergeBackfilledHistory(backfilled, prefs.goalMinutes)
            refreshState()
        }
    }

    private fun refreshState() {
        val studyPkgs = prefs.studyPackages
        val blockedPkgs = prefs.blockedPackages
        val blockedSites = prefs.blockedWebsites
        val goalMins = prefs.goalMinutes
        val strictActive = prefs.isStrictLockActive
        val hasUsage = PermissionHelper.hasUsageAccess(this)
        val hasOverlay = PermissionHelper.hasOverlayPermission(this)
        val hasAccess = PermissionHelper.hasAccessibilityPermission(this)
        val hasNotif = PermissionHelper.hasNotificationPermission(this)
        val batteryOk = PermissionHelper.isIgnoringBatteryOptimizations(this)

        val breakdown = if (hasUsage && studyPkgs.isNotEmpty()) {
            UsageTracker.getTodayUsageByPackage(this, studyPkgs)
        } else {
            emptyMap()
        }
        val totalStudy = breakdown.values.sum()

        if (hasUsage && studyPkgs.isNotEmpty()) {
            val minsToday = TimeUnit.MILLISECONDS.toMinutes(totalStudy).toInt()
            prefs.recordDailyProgress(prefs.todayKey(), minsToday, goalMins)
        }

        val history = prefs.getDailyHistory()
        val stats = prefs.computeQuestStats(history)

        uiState = uiState.copy(
            studyPackages = studyPkgs,
            blockedPackages = blockedPkgs,
            blockedWebsites = blockedSites,
            goalMinutes = goalMins,
            studyMillisToday = totalStudy,
            studyUsageByPackage = breakdown,
            dailyHistory = history,
            questStats = stats,
            isStrictLockActive = strictActive,
            hasUsageAccess = hasUsage,
            hasOverlayPermission = hasOverlay,
            hasAccessibilityPermission = hasAccess,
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
        if (updated.isNotEmpty()) {
            prefs.hasBackfilledHistory = false
            maybeBackfillHistory()
        }
        refreshState()
    }

    private fun handleToggleBlockedApp(packageName: String) {
        if (prefs.studyPackages.contains(packageName)) return

        val current = prefs.blockedPackages.toMutableSet()
        val removing = current.contains(packageName)
        if (removing && prefs.isLockedForEditing(uiState.studyMillisToday)) {
            return
        }

        if (removing) current.remove(packageName) else current.add(packageName)
        prefs.blockedPackages = current
        refreshState()
        ensureServiceState()
    }

    private fun handleAddBlockedWebsite(rawInput: String): Boolean {
        val domain = GatePreferences.normalizeDomain(rawInput) ?: return false
        val updated = prefs.blockedWebsites.toMutableSet()
        updated.add(domain)
        prefs.blockedWebsites = updated
        refreshState()
        ensureServiceState()
        return true
    }

    private fun handleRemoveBlockedWebsite(domain: String) {
        if (prefs.isLockedForEditing(uiState.studyMillisToday)) return
        val updated = prefs.blockedWebsites.toMutableSet()
        updated.remove(domain)
        prefs.blockedWebsites = updated
        refreshState()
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
