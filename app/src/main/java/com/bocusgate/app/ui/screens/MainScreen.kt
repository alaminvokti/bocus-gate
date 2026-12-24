package com.bocusgate.app.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.bocusgate.app.data.GatePreferences
import com.bocusgate.app.data.InstalledApp
import com.bocusgate.app.data.UsageTracker
import com.bocusgate.app.ui.theme.GateColors

enum class GateTab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Study("Study", Icons.Rounded.MenuBook),
    Blocked("Blocked", Icons.Rounded.Block),
    Settings("Settings", Icons.Rounded.Settings)
}

data class GateUiState(
    val installedApps: List<InstalledApp> = emptyList(),
    val appsLoading: Boolean = true,
    val studyPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = emptySet(),
    val safeToBlockPackages: Set<String> = emptySet(),
    val goalMinutes: Int = GatePreferences.DEFAULT_GOAL_MINUTES,
    val studyMillisToday: Long = 0L,
    val studyUsageByPackage: Map<String, Long> = emptyMap(),
    val isStrictLockActive: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val isBatteryUnrestricted: Boolean = false
) {
    val goalMillis: Long get() = goalMinutes * 60_000L
    val isConfigured: Boolean get() = studyPackages.isNotEmpty() && blockedPackages.isNotEmpty() && goalMinutes > 0
    val hasCorePermissions: Boolean get() = hasUsageAccess && hasOverlayPermission
    val isGoalComplete: Boolean get() = studyMillisToday >= goalMillis
    val remainingMillis: Long get() = (goalMillis - studyMillisToday).coerceAtLeast(0L)
    val progressFraction: Float
        get() = if (goalMillis > 0L) (studyMillisToday.toFloat() / goalMillis.toFloat()).coerceIn(0f, 1f) else 0f
    val isStrictlyLocked: Boolean get() = isStrictLockActive && isConfigured && !isGoalComplete
    val canActivateStrictLock: Boolean get() = isConfigured && hasCorePermissions
}

@Composable
fun MainScreen(
    state: GateUiState,
    onToggleStudyApp: (String) -> Unit,
    onToggleBlockedApp: (String) -> Unit,
    onGoalMinutesChange: (Int) -> Unit,
    onSetStrictLock: (Boolean) -> Unit,
    onOpenStudyApp: (String) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantNotifications: () -> Unit,
    onGrantBattery: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(GateTab.Home) }

    Scaffold(
        containerColor = GateColors.Background,
        bottomBar = {
            NavigationBar(
                containerColor = GateColors.Surface,
                tonalElevation = 0.dp
            ) {
                GateTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = GateColors.Emerald,
                            selectedTextColor = GateColors.Emerald,
                            indicatorColor = GateColors.EmeraldSoft,
                            unselectedIconColor = GateColors.TextMuted,
                            unselectedTextColor = GateColors.TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TopHeader(state = state)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (selectedTab) {
                    GateTab.Home -> DashboardTab(
                        state = state,
                        onOpenStudyApp = onOpenStudyApp,
                        onJumpToTab = { selectedTab = it },
                        onActivateStrictLock = { onSetStrictLock(true) }
                    )

                    GateTab.Study -> AppPickerTab(
                        title = "Study Apps",
                        subtitle = "Select one or more PDF readers or study apps. Their combined daily time unlocks your social apps.",
                        apps = state.installedApps,
                        appsLoading = state.appsLoading,
                        selectedPackages = state.studyPackages,
                        disabledPackages = state.blockedPackages,
                        disabledReason = "Blocked",
                        isStrictLocked = state.isStrictlyLocked,
                        allowAddingWhileLocked = false,
                        accentColor = GateColors.Emerald,
                        accentSoft = GateColors.EmeraldSoft,
                        lockedBannerText = "Study apps are locked until today's goal is complete to keep rules strict.",
                        onTogglePackage = onToggleStudyApp
                    )

                    GateTab.Blocked -> AppPickerTab(
                        title = "Blocked Social Apps",
                        subtitle = "Select all apps you want locked until your daily study goal is completed.",
                        apps = state.installedApps.filter { state.safeToBlockPackages.contains(it.packageName) },
                        appsLoading = state.appsLoading,
                        selectedPackages = state.blockedPackages,
                        disabledPackages = state.studyPackages,
                        disabledReason = "Study App",
                        isStrictLocked = state.isStrictlyLocked,
                        allowAddingWhileLocked = true,
                        accentColor = GateColors.Rose,
                        accentSoft = GateColors.RoseSoft,
                        lockedBannerText = "Strict lock is active. You can add more blocked apps, but you cannot remove them until your study goal is complete.",
                        onTogglePackage = onToggleBlockedApp
                    )

                    GateTab.Settings -> SettingsTab(
                        state = state,
                        onGoalMinutesChange = onGoalMinutesChange,
                        onSetStrictLock = onSetStrictLock,
                        onGrantUsageAccess = onGrantUsageAccess,
                        onGrantOverlay = onGrantOverlay,
                        onGrantNotifications = onGrantNotifications,
                        onGrantBattery = onGrantBattery
                    )
                }
            }
        }
    }
}

@Composable
private fun TopHeader(state: GateUiState) {
    val badgeText: String
    val badgeBg: Color
    val badgeColor: Color
    val badgeIcon: ImageVector

    when {
        state.isStrictlyLocked -> {
            badgeText = "LOCKED"
            badgeBg = GateColors.RoseSoft
            badgeColor = GateColors.RoseLight
            badgeIcon = Icons.Rounded.Lock
        }

        state.isStrictLockActive && state.isGoalComplete -> {
            badgeText = "UNLOCKED"
            badgeBg = GateColors.EmeraldSoft
            badgeColor = GateColors.Emerald
            badgeIcon = Icons.Rounded.LockOpen
        }

        else -> {
            badgeText = "SETUP"
            badgeBg = GateColors.AmberSoft
            badgeColor = GateColors.Amber
            badgeIcon = Icons.Rounded.Shield
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GateColors.EmeraldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Bocus Gate",
                    tint = GateColors.Emerald,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Bocus Gate",
                    color = GateColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Strict Study Lock",
                    color = GateColors.TextMuted,
                    fontSize = 12.sp
                )
            }
        }

        Surface(
            color = badgeBg,
            shape = RoundedCornerShape(999.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
            }
        }
    }
}

@Composable
private fun DashboardTab(
    state: GateUiState,
    onOpenStudyApp: (String) -> Unit,
    onJumpToTab: (GateTab) -> Unit,
    onActivateStrictLock: () -> Unit
) {
    val scrollState = rememberScrollState()
    val appByPackage = remember(state.installedApps) {
        state.installedApps.associateBy { it.packageName }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Missing permissions alert
        if (!state.hasCorePermissions || !state.hasNotificationPermission) {
            Card(
                colors = CardDefaults.cardColors(containerColor = GateColors.AmberSoft),
                border = BorderStroke(1.dp, GateColors.AmberBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onJumpToTab(GateTab.Settings) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = GateColors.Amber,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Permissions Needed",
                            color = GateColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Grant Usage Access & Overlay in Settings so strict blocking works.",
                            color = GateColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = "Fix",
                        color = GateColors.Amber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Hero progress ring card
        Card(
            colors = CardDefaults.cardColors(containerColor = GateColors.Surface),
            border = BorderStroke(1.dp, GateColors.Border),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 26.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ProgressRing(
                    progress = state.progressFraction,
                    studiedText = UsageTracker.formatDurationShort(state.studyMillisToday),
                    goalText = "of ${UsageTracker.formatMinutes(state.goalMinutes)}",
                    isComplete = state.isGoalComplete,
                    isLocked = state.isStrictlyLocked
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatMiniBox(
                        modifier = Modifier.weight(1f),
                        label = "REMAINING",
                        value = if (state.isGoalComplete) "0m" else UsageTracker.formatDuration(state.remainingMillis),
                        valueColor = if (state.isGoalComplete) GateColors.Emerald else GateColors.Amber
                    )
                    StatMiniBox(
                        modifier = Modifier.weight(1f),
                        label = "PROGRESS",
                        value = "${(state.progressFraction * 100).toInt()}%",
                        valueColor = GateColors.TextPrimary
                    )
                    StatMiniBox(
                        modifier = Modifier.weight(1f),
                        label = "BLOCKED",
                        value = "${state.blockedPackages.size}",
                        valueColor = GateColors.RoseLight
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                when {
                    !state.isConfigured -> {
                        Button(
                            onClick = {
                                if (state.studyPackages.isEmpty()) onJumpToTab(GateTab.Study)
                                else onJumpToTab(GateTab.Blocked)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GateColors.Emerald,
                                contentColor = Color(0xFF042016)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = if (state.studyPackages.isEmpty()) "Select Study Apps" else "Select Blocked Social Apps",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    !state.isStrictLockActive -> {
                        Button(
                            onClick = {
                                if (state.canActivateStrictLock) onActivateStrictLock()
                                else onJumpToTab(GateTab.Settings)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GateColors.Emerald,
                                contentColor = Color(0xFF042016)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.canActivateStrictLock) "Activate Strict Lock" else "Finish Permission Setup",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    state.isGoalComplete -> {
                        Surface(
                            color = GateColors.EmeraldSoft,
                            border = BorderStroke(1.dp, GateColors.EmeraldBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = GateColors.Emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Goal complete! Social apps unlocked until midnight.",
                                    color = GateColors.Emerald,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    else -> {
                        Surface(
                            color = GateColors.RoseSoft,
                            border = BorderStroke(1.dp, GateColors.RoseBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = GateColors.RoseLight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Strict Lock active • No bypass until goal is reached",
                                    color = GateColors.RoseLight,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick launch study apps
        if (state.studyPackages.isNotEmpty()) {
            val selectedStudyApps = state.studyPackages
                .mapNotNull { pkg -> appByPackage[pkg] }
                .sortedBy { it.label.lowercase() }

            Text(
                text = "Study Now",
                color = GateColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(selectedStudyApps, key = { it.packageName }) { app ->
                    val usageMs = state.studyUsageByPackage[app.packageName] ?: 0L
                    Card(
                        colors = CardDefaults.cardColors(containerColor = GateColors.Surface),
                        border = BorderStroke(1.dp, GateColors.Border),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .width(148.dp)
                            .clickable { onOpenStudyApp(app.packageName) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconImage(icon = app.icon, size = 38.dp)
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(GateColors.EmeraldSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Open",
                                        tint = GateColors.Emerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = app.label,
                                color = GateColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${UsageTracker.formatDurationShort(usageMs)} today",
                                color = GateColors.Emerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Per-app breakdown card
        if (state.studyPackages.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = GateColors.Surface),
                border = BorderStroke(1.dp, GateColors.Border),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Today's Study Breakdown",
                        color = GateColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val sortedStudy = state.studyPackages
                        .map { pkg ->
                            val label = appByPackage[pkg]?.label ?: pkg
                            val ms = state.studyUsageByPackage[pkg] ?: 0L
                            Triple(pkg, label, ms)
                        }
                        .sortedByDescending { it.third }

                    sortedStudy.forEachIndexed { idx, (pkg, label, ms) ->
                        val ratio = if (state.goalMillis > 0L) {
                            (ms.toFloat() / state.goalMillis.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AppIconImage(icon = appByPackage[pkg]?.icon, size = 28.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        color = GateColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = UsageTracker.formatDuration(ms),
                                        color = GateColors.TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = GateColors.Emerald,
                                    trackColor = GateColors.SurfaceVariant
                                )
                            }
                        }
                        if (idx < sortedStudy.lastIndex) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        // Blocked apps summary card
        Card(
            colors = CardDefaults.cardColors(containerColor = GateColors.Surface),
            border = BorderStroke(1.dp, GateColors.Border),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onJumpToTab(GateTab.Blocked) }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GateColors.RoseSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = GateColors.RoseLight,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${state.blockedPackages.size} Blocked Social Apps",
                        color = GateColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (state.isGoalComplete) {
                            "Unlocked for today • Resets at 12:00 AM"
                        } else {
                            "Tap to view or add more distracting apps"
                        },
                        color = GateColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ProgressRing(
    progress: Float,
    studiedText: String,
    goalText: String,
    isComplete: Boolean,
    isLocked: Boolean
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "studyProgress"
    )

    val ringColors = when {
        isComplete -> listOf(Color(0xFF10B981), Color(0xFF34D399), Color(0xFF10B981))
        isLocked -> listOf(Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFFF59E0B))
        else -> listOf(Color(0xFF38BDF8), Color(0xFF10B981), Color(0xFF38BDF8))
    }

    Box(
        modifier = Modifier.size(196.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 16.dp.toPx()
            drawArc(
                color = GateColors.SurfaceVariant,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(ringColors),
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isComplete) "GOAL MET" else "STUDIED TODAY",
                color = if (isComplete) GateColors.Emerald else GateColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = studiedText,
                color = GateColors.TextPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = goalText,
                color = GateColors.TextSecondary,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun StatMiniBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    valueColor: Color
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GateColors.SurfaceDeep)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = GateColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun AppPickerTab(
    title: String,
    subtitle: String,
    apps: List<InstalledApp>,
    appsLoading: Boolean,
    selectedPackages: Set<String>,
    disabledPackages: Set<String>,
    disabledReason: String,
    isStrictLocked: Boolean,
    allowAddingWhileLocked: Boolean,
    accentColor: Color,
    accentSoft: Color,
    lockedBannerText: String,
    onTogglePackage: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }

    val filteredApps = remember(apps, query, selectedPackages) {
        val trimmed = query.trim().lowercase()
        apps
            .filter {
                trimmed.isEmpty() ||
                    it.label.lowercase().contains(trimmed) ||
                    it.packageName.lowercase().contains(trimmed)
            }
            .sortedWith(
                compareByDescending<InstalledApp> { selectedPackages.contains(it.packageName) }
                    .thenBy { it.label.lowercase() }
            )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = GateColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Surface(
                color = accentSoft,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "${selectedPackages.size} selected",
                    color = accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            color = GateColors.TextSecondary,
            fontSize = 13.sp
        )

        if (isStrictLocked) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = GateColors.RoseSoft,
                border = BorderStroke(1.dp, GateColors.RoseBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = GateColors.RoseLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = lockedBannerText,
                        color = GateColors.RoseLight,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search apps...", color = GateColors.TextMuted) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = GateColors.TextMuted
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = GateColors.TextMuted
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GateColors.Surface,
                unfocusedContainerColor = GateColors.Surface,
                focusedBorderColor = accentColor,
                unfocusedBorderColor = GateColors.Border,
                focusedTextColor = GateColors.TextPrimary,
                unfocusedTextColor = GateColors.TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (appsLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Loading installed apps...",
                    color = GateColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isSelected = selectedPackages.contains(app.packageName)
                    val isOtherCategory = disabledPackages.contains(app.packageName)
                    val isToggleBlockedByStrictLock = isStrictLocked && (isSelected || !allowAddingWhileLocked)
                    val enabled = !isOtherCategory && !isToggleBlockedByStrictLock

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) accentSoft else GateColors.Surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) accentColor.copy(alpha = 0.45f) else GateColors.Border
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = enabled) { onTogglePackage(app.packageName) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconImage(icon = app.icon, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    color = if (isOtherCategory) GateColors.TextMuted else GateColors.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isOtherCategory) "Already marked as $disabledReason" else app.packageName,
                                    color = GateColors.TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (isToggleBlockedByStrictLock && isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Switch(
                                    checked = isSelected,
                                    onCheckedChange = { if (enabled) onTogglePackage(app.packageName) },
                                    enabled = enabled,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = accentColor,
                                        uncheckedThumbColor = GateColors.TextMuted,
                                        uncheckedTrackColor = GateColors.SurfaceVariant,
                                        uncheckedBorderColor = GateColors.Border
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    state: GateUiState,
    onGoalMinutesChange: (Int) -> Unit,
    onSetStrictLock: (Boolean) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantNotifications: () -> Unit,
    onGrantBattery: () -> Unit
) {
    val scrollState = rememberScrollState()
    val presetsRow1 = listOf(30, 60, 120)
    val presetsRow2 = listOf(180, 240, 360)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Daily study goal card
        Card(
            colors = CardDefaults.cardColors(containerColor = GateColors.Surface),
            border = BorderStroke(1.dp, GateColors.Border),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Study Goal",
                        color = GateColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (state.isStrictlyLocked) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = GateColors.RoseLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Increase only",
                                color = GateColors.RoseLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val canDecrease = !state.isStrictlyLocked && state.goalMinutes > GatePreferences.MIN_GOAL_MINUTES
                    OutlinedButton(
                        onClick = { onGoalMinutesChange((state.goalMinutes - 15).coerceAtLeast(GatePreferences.MIN_GOAL_MINUTES)) },
                        enabled = canDecrease,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (canDecrease) GateColors.Border else GateColors.SurfaceVariant),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("15m", fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = UsageTracker.formatMinutes(state.goalMinutes),
                        color = GateColors.Emerald,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )

                    val canIncrease = state.goalMinutes < GatePreferences.MAX_GOAL_MINUTES
                    OutlinedButton(
                        onClick = { onGoalMinutesChange((state.goalMinutes + 15).coerceAtMost(GatePreferences.MAX_GOAL_MINUTES)) },
                        enabled = canIncrease,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GateColors.EmeraldBorder),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase",
                            tint = GateColors.Emerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("15m", color = GateColors.Emerald, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetsRow1.forEach { mins ->
                        GoalPresetChip(
                            modifier = Modifier.weight(1f),
                            minutes = mins,
                            selected = state.goalMinutes == mins,
                            enabled = !state.isStrictlyLocked || mins >= state.goalMinutes,
                            onClick = { onGoalMinutesChange(mins) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetsRow2.forEach { mins ->
                        GoalPresetChip(
                            modifier = Modifier.weight(1f),
                            minutes = mins,
                            selected = state.goalMinutes == mins,
                            enabled = !state.isStrictlyLocked || mins >= state.goalMinutes,
                            onClick = { onGoalMinutesChange(mins) }
                        )
                    }
                }
            }
        }

        // Strict Lock Control card
        Card(
            colors = CardDefaults.cardColors(containerColor = GateColors.Surface),
            border = BorderStroke(
                1.dp,
                if (state.isStrictlyLocked) GateColors.RoseBorder else GateColors.Border
            ),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Strict Lock Mode",
                            color = GateColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                state.isStrictlyLocked -> "Locked until you complete today's study goal. Cannot be turned off."
                                state.isStrictLockActive && state.isGoalComplete -> "Goal complete! You can edit settings or turn off lock now."
                                !state.canActivateStrictLock -> "Grant Usage & Overlay permissions and pick study + blocked apps first."
                                else -> "Ready to activate strict daily protection."
                            },
                            color = GateColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = state.isStrictLockActive,
                        onCheckedChange = { wantActive ->
                            if (wantActive && state.canActivateStrictLock) {
                                onSetStrictLock(true)
                            } else if (!wantActive && !state.isStrictlyLocked) {
                                onSetStrictLock(false)
                            }
                        },
                        enabled = if (state.isStrictLockActive) !state.isStrictlyLocked else state.canActivateStrictLock,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = if (state.isStrictlyLocked) GateColors.Rose else GateColors.Emerald,
                            uncheckedThumbColor = GateColors.TextMuted,
                            uncheckedTrackColor = GateColors.SurfaceVariant
                        )
                    )
                }
            }
        }

        // Permissions checklist card
        Card(
            colors = CardDefaults.cardColors(containerColor = GateColors.Surface),
            border = BorderStroke(1.dp, GateColors.Border),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Required Permissions",
                    color = GateColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                PermissionRow(
                    icon = Icons.Rounded.QueryStats,
                    title = "Usage Access",
                    subtitle = "Tracks study time & detects open apps",
                    granted = state.hasUsageAccess,
                    onClick = onGrantUsageAccess
                )

                PermissionRow(
                    icon = Icons.Rounded.Layers,
                    title = "Display Over Other Apps",
                    subtitle = "Shows the strict blocking popup screen",
                    granted = state.hasOverlayPermission,
                    onClick = onGrantOverlay
                )

                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifications",
                    subtitle = "Shows live progress & keeps monitor running",
                    granted = state.hasNotificationPermission,
                    onClick = onGrantNotifications
                )

                PermissionRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Unrestricted Battery",
                    subtitle = "Stops OnePlus / OxygenOS from closing Bocus Gate",
                    granted = state.isBatteryUnrestricted,
                    onClick = onGrantBattery
                )
            }
        }

        // OnePlus Nord CE5 OxygenOS Tips card
        Card(
            colors = CardDefaults.cardColors(containerColor = GateColors.SurfaceDeep),
            border = BorderStroke(1.dp, GateColors.Border),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = GateColors.Emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "OnePlus Nord CE5 (Android 16) Tips",
                        color = GateColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                TipLine("1. Tap Unrestricted Battery above and choose \"Allow\".")
                TipLine("2. Open Recents → tap the 3 dots on Bocus Gate → tap \"Lock\".")
                TipLine("3. In App Info → Battery usage → enable \"Allow background activity\" & \"Auto-launch\".")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = GateColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Daily study progress resets automatically at midnight (12:00 AM).",
                        color = GateColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun GoalPresetChip(
    modifier: Modifier = Modifier,
    minutes: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val label = if (minutes >= 60) "${minutes / 60}h" else "${minutes}m"
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        label = {
            Text(
                text = label,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = GateColors.SurfaceDeep,
            labelColor = GateColors.TextSecondary,
            selectedContainerColor = GateColors.EmeraldSoft,
            selectedLabelColor = GateColors.Emerald
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = GateColors.Border,
            selectedBorderColor = GateColors.EmeraldBorder
        )
    )
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GateColors.SurfaceDeep)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (granted) GateColors.EmeraldSoft else GateColors.AmberSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) GateColors.Emerald else GateColors.Amber,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GateColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = GateColors.TextMuted,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Granted",
                tint = GateColors.Emerald,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Surface(
                color = GateColors.AmberSoft,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "Allow",
                    color = GateColors.Amber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun TipLine(text: String) {
    Text(
        text = text,
        color = GateColors.TextSecondary,
        fontSize = 12.sp
    )
}

@Composable
private fun AppIconImage(icon: Drawable?, size: Dp) {
    val bitmap: ImageBitmap? = remember(icon) {
        try {
            icon?.toBitmap(width = 96, height = 96)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(GateColors.SurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = GateColors.TextMuted,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}
