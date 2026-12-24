package com.bocusgate.app.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.bocusgate.app.data.DayRecord
import com.bocusgate.app.data.GatePreferences
import com.bocusgate.app.data.InstalledApp
import com.bocusgate.app.data.QuestStats
import com.bocusgate.app.data.UsageTracker
import com.bocusgate.app.ui.theme.GlossyProgressBar
import com.bocusgate.app.ui.theme.QuestColors
import com.bocusgate.app.ui.theme.QuestMascot
import com.bocusgate.app.ui.theme.TactileButton
import com.bocusgate.app.ui.theme.TactileCard
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class QuestTab(val label: String, val icon: ImageVector, val color: Color) {
    Quest("Quest", Icons.Rounded.Shield, QuestColors.Green),
    Progress("Progress", Icons.Rounded.CalendarMonth, QuestColors.Orange),
    Settings("Settings", Icons.Rounded.Settings, QuestColors.Blue)
}

data class GateUiState(
    val installedApps: List<InstalledApp> = emptyList(),
    val appsLoading: Boolean = true,
    val studyPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = emptySet(),
    val blockedWebsites: Set<String> = emptySet(),
    val safeToBlockPackages: Set<String> = emptySet(),
    val goalMinutes: Int = GatePreferences.DEFAULT_GOAL_MINUTES,
    val studyMillisToday: Long = 0L,
    val studyUsageByPackage: Map<String, Long> = emptyMap(),
    val dailyHistory: Map<String, DayRecord> = emptyMap(),
    val questStats: QuestStats = QuestStats(0, 0, 0, 0, 1, "Novice", 0f, 0, 1000),
    val isStrictLockActive: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasAccessibilityPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val isBatteryUnrestricted: Boolean = false
) {
    val goalMillis: Long get() = goalMinutes * 60_000L
    val isConfigured: Boolean
        get() = studyPackages.isNotEmpty() &&
            (blockedPackages.isNotEmpty() || blockedWebsites.isNotEmpty()) &&
            goalMinutes > 0
    val hasCorePermissions: Boolean get() = hasUsageAccess && hasOverlayPermission
    val isGoalComplete: Boolean get() = studyMillisToday >= goalMillis
    val remainingMillis: Long get() = (goalMillis - studyMillisToday).coerceAtLeast(0L)
    val progressFraction: Float
        get() = if (goalMillis > 0L) (studyMillisToday.toFloat() / goalMillis.toFloat()).coerceIn(0f, 1f) else 0f
    val isStrictlyLocked: Boolean get() = isStrictLockActive && isConfigured && !isGoalComplete
    val canActivateStrictLock: Boolean get() = isConfigured && hasCorePermissions
    val todayMinutes: Int get() = TimeUnit.MILLISECONDS.toMinutes(studyMillisToday).toInt()
    val todayXp: Int
        get() = (todayMinutes * GatePreferences.XP_PER_MINUTE) +
            (if (isGoalComplete) GatePreferences.XP_DAILY_BONUS else 0)
}

@Composable
fun MainScreen(
    state: GateUiState,
    onToggleStudyApp: (String) -> Unit,
    onToggleBlockedApp: (String) -> Unit,
    onAddBlockedWebsite: (String) -> Boolean,
    onRemoveBlockedWebsite: (String) -> Unit,
    onGoalMinutesChange: (Int) -> Unit,
    onSetStrictLock: (Boolean) -> Unit,
    onOpenStudyApp: (String) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantAccessibility: () -> Unit,
    onGrantNotifications: () -> Unit,
    onGrantBattery: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(QuestTab.Quest) }
    var showStudyModal by remember { mutableStateOf(false) }
    var showBlockModal by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QuestColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            GameHudBar(state = state)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (selectedTab) {
                    QuestTab.Quest -> QuestHomeTab(
                        state = state,
                        onOpenStudyPicker = { showStudyModal = true },
                        onOpenBlockPicker = { showBlockModal = true },
                        onOpenStudyApp = onOpenStudyApp,
                        onActivateStrictLock = { onSetStrictLock(true) },
                        onJumpToSettings = { selectedTab = QuestTab.Settings }
                    )

                    QuestTab.Progress -> ProgressHeatmapTab(state = state)

                    QuestTab.Settings -> SettingsTab(
                        state = state,
                        onGoalMinutesChange = onGoalMinutesChange,
                        onSetStrictLock = onSetStrictLock,
                        onGrantUsageAccess = onGrantUsageAccess,
                        onGrantOverlay = onGrantOverlay,
                        onGrantAccessibility = onGrantAccessibility,
                        onGrantNotifications = onGrantNotifications,
                        onGrantBattery = onGrantBattery
                    )
                }
            }
        }

        // Playful Floating 3-Tab Pill Navigation Bar
        FloatingBottomNavBar(
            selectedTab = selectedTab,
            onSelectTab = { selectedTab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        )
    }

    if (showStudyModal) {
        StudyAppsModal(
            state = state,
            onToggleStudyApp = onToggleStudyApp,
            onDismiss = { showStudyModal = false }
        )
    }

    if (showBlockModal) {
        BlockTargetsModal(
            state = state,
            onToggleBlockedApp = onToggleBlockedApp,
            onAddBlockedWebsite = onAddBlockedWebsite,
            onRemoveBlockedWebsite = onRemoveBlockedWebsite,
            onOpenWebGuardSettings = onGrantAccessibility,
            onDismiss = { showBlockModal = false }
        )
    }
}

@Composable
private fun GameHudBar(state: GateUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Brand + Level pill
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Quest",
                color = QuestColors.Green,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            HudPill(
                icon = Icons.Rounded.Star,
                text = "LV ${state.questStats.level}",
                iconTint = QuestColors.PurpleLip,
                textColor = QuestColors.PurpleLip,
                bgColor = QuestColors.PurpleSoft,
                borderColor = Color(0xFFDAB6FF)
            )
        }

        // Right stats: Streak + Total XP
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudPill(
                icon = Icons.Rounded.LocalFireDepartment,
                text = "${state.questStats.currentStreak}",
                iconTint = QuestColors.Orange,
                textColor = QuestColors.OrangeLip,
                bgColor = QuestColors.OrangeSoft,
                borderColor = QuestColors.OrangeBorder
            )
            HudPill(
                icon = Icons.Rounded.Bolt,
                text = "${state.questStats.totalXp}",
                iconTint = QuestColors.GoldLip,
                textColor = Color(0xFF9F7500),
                bgColor = QuestColors.GoldSoft,
                borderColor = QuestColors.GoldBorder
            )
        }
    }
}

@Composable
private fun HudPill(
    icon: ImageVector,
    text: String,
    iconTint: Color,
    textColor: Color,
    bgColor: Color,
    borderColor: Color
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(2.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun FloatingBottomNavBar(
    selectedTab: QuestTab,
    onSelectTab: (QuestTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Chunky bottom shadow lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(top = 5.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(QuestColors.LipGray)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            color = QuestColors.CardWhite,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(2.dp, QuestColors.Border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuestTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val bgColor = when {
                        !selected -> Color.Transparent
                        tab == QuestTab.Quest -> QuestColors.GreenSoft
                        tab == QuestTab.Progress -> QuestColors.OrangeSoft
                        else -> QuestColors.BlueSoft
                    }
                    val borderStroke = if (selected) {
                        BorderStroke(2.dp, tab.color.copy(alpha = 0.55f))
                    } else null

                    Surface(
                        color = bgColor,
                        border = borderStroke,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .height(48.dp)
                            .clickable { onSelectTab(tab) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) tab.color else QuestColors.InkMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            if (selected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    color = tab.color,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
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
private fun QuestHomeTab(
    state: GateUiState,
    onOpenStudyPicker: () -> Unit,
    onOpenBlockPicker: () -> Unit,
    onOpenStudyApp: (String) -> Unit,
    onActivateStrictLock: () -> Unit,
    onJumpToSettings: () -> Unit
) {
    val scrollState = rememberScrollState()
    val appByPackage = remember(state.installedApps) {
        state.installedApps.associateBy { it.packageName }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Missing permissions chunky alert banner
        if (!state.hasCorePermissions || !state.hasNotificationPermission) {
            TactileCard(
                backgroundColor = QuestColors.OrangeSoft,
                borderColor = QuestColors.OrangeBorder,
                lipColor = QuestColors.OrangeLip,
                onClick = onJumpToSettings
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = QuestColors.Orange,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TURN ON PERMISSIONS",
                            color = QuestColors.OrangeLip,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tap to allow Usage Access & Overlay in Settings.",
                            color = QuestColors.InkSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = QuestColors.OrangeLip
                    )
                }
            }
        }

        // HERO DAILY QUEST CARD
        TactileCard(
            cornerRadius = 26.dp,
            lipHeight = 5.dp,
            borderColor = when {
                state.isGoalComplete -> QuestColors.GreenBorder
                state.isStrictlyLocked -> QuestColors.BlueBorder
                else -> QuestColors.Border
            },
            lipColor = when {
                state.isGoalComplete -> QuestColors.GreenLip
                state.isStrictlyLocked -> QuestColors.BlueLip
                else -> QuestColors.LipGray
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Status pill + Mascot
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuestMascot(
                        size = 82.dp,
                        isGoalMet = state.isGoalComplete,
                        isLocked = state.isStrictlyLocked
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val pillText: String
                        val pillColor: Color
                        val pillBg: Color
                        when {
                            state.isGoalComplete -> {
                                pillText = "QUEST WON!"
                                pillColor = QuestColors.GreenLip
                                pillBg = QuestColors.GreenSoft
                            }

                            state.isStrictlyLocked -> {
                                pillText = "STRICT LOCK ON"
                                pillColor = QuestColors.RedLip
                                pillBg = QuestColors.RedSoft
                            }

                            else -> {
                                pillText = "DAILY QUEST"
                                pillColor = QuestColors.PurpleLip
                                pillBg = QuestColors.PurpleSoft
                            }
                        }

                        Surface(
                            color = pillBg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = pillText,
                                color = pillColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = UsageTracker.formatDurationShort(state.studyMillisToday),
                            color = QuestColors.Ink,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1).sp
                        )
                        Text(
                            text = "of ${UsageTracker.formatMinutes(state.goalMinutes)} goal • +${state.todayXp} XP today",
                            color = QuestColors.InkSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Chunky Duolingo Progress Bar
                GlossyProgressBar(
                    progress = state.progressFraction,
                    height = 20.dp,
                    fillColor = if (state.isGoalComplete) QuestColors.Gold else QuestColors.Green,
                    shineColor = if (state.isGoalComplete) Color(0xFFFFE566) else QuestColors.GreenShine
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (state.isGoalComplete) "All apps & sites unlocked!" else "${UsageTracker.formatDuration(state.remainingMillis)} left",
                        color = if (state.isGoalComplete) QuestColors.GreenLip else QuestColors.OrangeLip,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${(state.progressFraction * 100).toInt()}%",
                        color = QuestColors.Ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Primary Tactile CTA Button
                when {
                    !state.isConfigured -> {
                        TactileButton(
                            onClick = {
                                if (state.studyPackages.isEmpty()) onOpenStudyPicker()
                                else onOpenBlockPicker()
                            },
                            faceColor = QuestColors.Green,
                            lipColor = QuestColors.GreenLip,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (state.studyPackages.isEmpty()) "ADD STUDY APPS" else "ADD BLOCKED APPS & SITES",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }

                    !state.isStrictLockActive -> {
                        TactileButton(
                            onClick = {
                                if (state.canActivateStrictLock) onActivateStrictLock()
                                else onJumpToSettings()
                            },
                            faceColor = QuestColors.Green,
                            lipColor = QuestColors.GreenLip,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.canActivateStrictLock) "START STRICT QUEST" else "FINISH PERMISSIONS",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }

                    else -> {
                        val firstStudyPkg = state.studyPackages.firstOrNull()
                        TactileButton(
                            onClick = {
                                if (firstStudyPkg != null) onOpenStudyApp(firstStudyPkg)
                                else onOpenStudyPicker()
                            },
                            faceColor = if (state.isGoalComplete) QuestColors.Gold else QuestColors.Green,
                            lipColor = if (state.isGoalComplete) QuestColors.GoldLip else QuestColors.GreenLip,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (state.isGoalComplete) Icons.Rounded.EmojiEvents else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (state.isGoalComplete) Color(0xFF4A3300) else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.isGoalComplete) "BONUS STUDY (+10 XP/MIN)" else "JUMP INTO STUDY",
                                color = if (state.isGoalComplete) Color(0xFF4A3300) else Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }
            }
        }

        // TWO BIG CHUNKY ACTION BUTTONS (Study Apps + Block Apps & Websites)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionTileButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.MenuBook,
                title = "STUDY APPS",
                subtitle = "${state.studyPackages.size} selected",
                faceColor = QuestColors.Blue,
                lipColor = QuestColors.BlueLip,
                onClick = onOpenStudyPicker
            )
            ActionTileButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Block,
                title = "BLOCK LIST",
                subtitle = "${state.blockedPackages.size} apps • ${state.blockedWebsites.size} sites",
                faceColor = QuestColors.Red,
                lipColor = QuestColors.RedLip,
                onClick = onOpenBlockPicker
            )
        }

        // Web Guard tip pill if user added websites but hasn't enabled Accessibility yet
        if (state.blockedWebsites.isNotEmpty() && !state.hasAccessibilityPermission) {
            TactileCard(
                backgroundColor = QuestColors.BlueSoft,
                borderColor = QuestColors.BlueBorder,
                lipColor = QuestColors.BlueLip,
                onClick = onJumpToSettings
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = QuestColors.Blue,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ENABLE WEB GUARD",
                            color = QuestColors.BlueLip,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Turn on Accessibility in Settings to block ${state.blockedWebsites.size} websites in browsers.",
                            color = QuestColors.InkSoft,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Quick Launch Study Apps Row
        if (state.studyPackages.isNotEmpty()) {
            val selectedStudyApps = state.studyPackages
                .mapNotNull { pkg -> appByPackage[pkg] }
                .sortedBy { it.label.lowercase() }

            Text(
                text = "PLAY & STUDY",
                color = QuestColors.InkSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(selectedStudyApps, key = { it.packageName }) { app ->
                    val usageMs = state.studyUsageByPackage[app.packageName] ?: 0L
                    TactileCard(
                        modifier = Modifier.width(142.dp),
                        cornerRadius = 18.dp,
                        onClick = { onOpenStudyApp(app.packageName) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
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
                                        .background(QuestColors.GreenSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Launch",
                                        tint = QuestColors.Green,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = app.label,
                                color = QuestColors.Ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${UsageTracker.formatDurationShort(usageMs)} today",
                                color = QuestColors.GreenLip,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Level Progress Mini Card
        TactileCard(cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lv. ${state.questStats.level} • ${state.questStats.levelTitle}",
                        color = QuestColors.PurpleLip,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${state.questStats.xpIntoLevel} / ${state.questStats.xpForNextLevel} XP",
                        color = QuestColors.InkSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                GlossyProgressBar(
                    progress = state.questStats.levelProgress,
                    height = 12.dp,
                    fillColor = QuestColors.Purple,
                    shineColor = Color(0xFFE0B3FF)
                )
            }
        }

        Spacer(modifier = Modifier.height(106.dp))
    }
}

@Composable
private fun ActionTileButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    faceColor: Color,
    lipColor: Color,
    onClick: () -> Unit
) {
    TactileButton(
        onClick = onClick,
        faceColor = faceColor,
        lipColor = lipColor,
        cornerRadius = 20.dp,
        height = 96.dp,
        lipHeight = 5.dp,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProgressHeatmapTab(state: GateUiState) {
    val scrollState = rememberScrollState()
    var monthOffset by remember { mutableIntStateOf(0) }
    val todayKey = remember { GatePreferences.formatDateKey(Calendar.getInstance().time) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }

    val displayCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(displayCal) {
        SimpleDateFormat("MMMM yyyy", Locale.US).format(displayCal.time)
    }
    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Convert Sunday=1..Saturday=7 to Monday=0..Sunday=6
    val firstDayOfWeek = displayCal.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = (firstDayOfWeek + 5) % 7

    val selectedRecord = state.dailyHistory[selectedDateKey] ?: if (selectedDateKey == todayKey) {
        DayRecord(todayKey, state.todayMinutes, state.goalMinutes)
    } else {
        DayRecord(selectedDateKey, 0, state.goalMinutes)
    }

    val appByPackage = remember(state.installedApps) {
        state.installedApps.associateBy { it.packageName }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 2x2 Chunky Stats Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.LocalFireDepartment,
                value = "${state.questStats.currentStreak}d",
                label = "STREAK",
                accent = QuestColors.Orange,
                softBg = QuestColors.OrangeSoft,
                border = QuestColors.OrangeBorder
            )
            GameStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.EmojiEvents,
                value = "${state.questStats.bestStreak}d",
                label = "BEST STREAK",
                accent = QuestColors.GoldLip,
                softBg = QuestColors.GoldSoft,
                border = QuestColors.GoldBorder
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.CheckCircle,
                value = "${state.questStats.totalDaysWon}",
                label = "QUESTS WON",
                accent = QuestColors.Green,
                softBg = QuestColors.GreenSoft,
                border = QuestColors.GreenBorder
            )
            GameStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Bolt,
                value = "${state.questStats.totalXp}",
                label = "TOTAL XP",
                accent = QuestColors.PurpleLip,
                softBg = QuestColors.PurpleSoft,
                border = Color(0xFFDAB6FF)
            )
        }

        // MONTHLY HEATMAP CARD
        TactileCard(cornerRadius = 24.dp, lipHeight = 5.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { monthOffset -= 1 },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(QuestColors.SurfaceMuted)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = QuestColors.Ink
                        )
                    }
                    Text(
                        text = monthTitle,
                        color = QuestColors.Ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(
                        onClick = { if (monthOffset < 0) monthOffset += 1 },
                        enabled = monthOffset < 0,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(QuestColors.SurfaceMuted)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = if (monthOffset < 0) QuestColors.Ink else QuestColors.InkMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Weekday labels
                val weekDays = listOf("M", "T", "W", "T", "F", "S", "S")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekDays.forEach { d ->
                        Text(
                            text = d,
                            color = QuestColors.InkMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Heatmap calendar grid
                val totalCells = leadingBlanks + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    for (row in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val dayNum = cellIndex - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val cellCal = (displayCal.clone() as Calendar).apply {
                                        set(Calendar.DAY_OF_MONTH, dayNum)
                                    }
                                    val key = GatePreferences.formatDateKey(cellCal.time)
                                    val record = if (key == todayKey) {
                                        DayRecord(
                                            todayKey,
                                            maxOf(state.todayMinutes, state.dailyHistory[key]?.minutesStudied ?: 0),
                                            state.goalMinutes
                                        )
                                    } else {
                                        state.dailyHistory[key]
                                    }

                                    val ratio = record?.completionRatio ?: 0f
                                    val goalMet = record?.isGoalMet == true
                                    val isToday = key == todayKey
                                    val isSelected = key == selectedDateKey

                                    val cellColor = when {
                                        goalMet -> QuestColors.HeatGoalMet
                                        ratio >= 0.75f -> QuestColors.HeatTier3
                                        ratio >= 0.25f -> QuestColors.HeatTier2
                                        (record?.minutesStudied ?: 0) > 0 -> QuestColors.HeatTier1
                                        else -> QuestColors.HeatEmpty
                                    }

                                    val borderColor = when {
                                        isSelected -> QuestColors.Ink
                                        isToday -> QuestColors.Blue
                                        goalMet -> QuestColors.HeatGoalLip
                                        else -> Color.Transparent
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellColor)
                                            .then(
                                                if (borderColor != Color.Transparent) {
                                                    Modifier.border(
                                                        width = if (isSelected || isToday) 2.5.dp else 1.5.dp,
                                                        color = borderColor,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                } else Modifier
                                            )
                                            .clickable { selectedDateKey = key },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            color = when {
                                                goalMet -> Color(0xFF5A3F00)
                                                ratio >= 0.75f -> Color.White
                                                else -> QuestColors.Ink
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("0m", color = QuestColors.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(6.dp))
                    listOf(
                        QuestColors.HeatEmpty,
                        QuestColors.HeatTier1,
                        QuestColors.HeatTier2,
                        QuestColors.HeatTier3,
                        QuestColors.HeatGoalMet
                    ).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text("Goal ★", color = QuestColors.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Selected Day Detail Card
        TactileCard(
            backgroundColor = if (selectedRecord.isGoalMet) QuestColors.GoldSoft else QuestColors.CardWhite,
            borderColor = if (selectedRecord.isGoalMet) QuestColors.GoldBorder else QuestColors.Border,
            lipColor = if (selectedRecord.isGoalMet) QuestColors.GoldLip else QuestColors.LipGray
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selectedRecord.isGoalMet) QuestColors.Gold else QuestColors.GreenSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (selectedRecord.isGoalMet) Icons.Rounded.Star else Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = if (selectedRecord.isGoalMet) Color.White else QuestColors.Green,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedDateKey == todayKey) "Today ($selectedDateKey)" else selectedDateKey,
                        color = QuestColors.Ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${UsageTracker.formatMinutes(selectedRecord.minutesStudied)} studied • Goal ${UsageTracker.formatMinutes(selectedRecord.goalMinutes)}",
                        color = QuestColors.InkSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = QuestColors.OrangeSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "+${selectedRecord.xpEarned} XP",
                        color = QuestColors.OrangeLip,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Today's per-app study breakdown
        if (state.studyPackages.isNotEmpty()) {
            TactileCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Today's Study Apps",
                        color = QuestColors.Ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val sortedStudy = state.studyPackages
                        .map { pkg ->
                            Triple(pkg, appByPackage[pkg]?.label ?: pkg, state.studyUsageByPackage[pkg] ?: 0L)
                        }
                        .sortedByDescending { it.third }

                    sortedStudy.forEachIndexed { idx, (pkg, label, ms) ->
                        val ratio = if (state.goalMillis > 0L) (ms.toFloat() / state.goalMillis.toFloat()).coerceIn(0f, 1f) else 0f
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AppIconImage(icon = appByPackage[pkg]?.icon, size = 32.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        color = QuestColors.Ink,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = UsageTracker.formatDuration(ms),
                                        color = QuestColors.GreenLip,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                GlossyProgressBar(
                                    progress = ratio,
                                    height = 10.dp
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

        Spacer(modifier = Modifier.height(106.dp))
    }
}

@Composable
private fun GameStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    softBg: Color,
    border: Color
) {
    TactileCard(
        modifier = modifier,
        backgroundColor = softBg,
        borderColor = border,
        lipColor = accent.copy(alpha = 0.65f),
        cornerRadius = 18.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = value,
                    color = QuestColors.Ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = label,
                    color = QuestColors.InkSoft,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                )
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
    onGrantAccessibility: () -> Unit,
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
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Daily Goal Card
        TactileCard(cornerRadius = 24.dp) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Quest Goal",
                        color = QuestColors.Ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (state.isStrictlyLocked) {
                        Surface(
                            color = QuestColors.RedSoft,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = QuestColors.Red,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "INCREASE ONLY",
                                    color = QuestColors.RedLip,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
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
                    TactileButton(
                        onClick = { onGoalMinutesChange((state.goalMinutes - 15).coerceAtLeast(GatePreferences.MIN_GOAL_MINUTES)) },
                        enabled = canDecrease,
                        faceColor = QuestColors.CardWhite,
                        lipColor = QuestColors.LipGray,
                        borderColor = QuestColors.Border,
                        height = 44.dp,
                        modifier = Modifier.width(86.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease",
                            tint = if (canDecrease) QuestColors.Ink else QuestColors.InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "15m",
                            color = if (canDecrease) QuestColors.Ink else QuestColors.InkMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Text(
                        text = UsageTracker.formatMinutes(state.goalMinutes),
                        color = QuestColors.Green,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    val canIncrease = state.goalMinutes < GatePreferences.MAX_GOAL_MINUTES
                    TactileButton(
                        onClick = { onGoalMinutesChange((state.goalMinutes + 15).coerceAtMost(GatePreferences.MAX_GOAL_MINUTES)) },
                        enabled = canIncrease,
                        faceColor = QuestColors.Green,
                        lipColor = QuestColors.GreenLip,
                        height = 44.dp,
                        modifier = Modifier.width(86.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "15m",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetsRow1.forEach { mins ->
                        GoalChip(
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
                        GoalChip(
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

        // Strict Lock Card
        TactileCard(
            borderColor = if (state.isStrictlyLocked) QuestColors.RedBorder else QuestColors.Border,
            lipColor = if (state.isStrictlyLocked) QuestColors.RedLip else QuestColors.LipGray
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Strict Lock Mode",
                        color = QuestColors.Ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = when {
                            state.isStrictlyLocked -> "Locked until today's goal is complete. No disabling!"
                            state.isStrictLockActive && state.isGoalComplete -> "Quest complete! You can edit settings now."
                            !state.canActivateStrictLock -> "Add study + blocked items and grant core permissions first."
                            else -> "Tap to lock your distracting apps & websites."
                        },
                        color = QuestColors.InkSoft,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = state.isStrictLockActive,
                    onCheckedChange = { want ->
                        if (want && state.canActivateStrictLock) onSetStrictLock(true)
                        else if (!want && !state.isStrictlyLocked) onSetStrictLock(false)
                    },
                    enabled = if (state.isStrictLockActive) !state.isStrictlyLocked else state.canActivateStrictLock,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = if (state.isStrictlyLocked) QuestColors.Red else QuestColors.Green,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFD6D6D6),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        }

        // Permissions Card
        TactileCard {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Permissions Setup",
                    color = QuestColors.Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                PermissionItemRow(
                    icon = Icons.Rounded.QueryStats,
                    title = "Usage Access",
                    subtitle = "Counts study time & detects apps",
                    granted = state.hasUsageAccess,
                    onClick = onGrantUsageAccess
                )
                PermissionItemRow(
                    icon = Icons.Rounded.Layers,
                    title = "Display Over Other Apps",
                    subtitle = "Shows strict Quest lock screen",
                    granted = state.hasOverlayPermission,
                    onClick = onGrantOverlay
                )
                PermissionItemRow(
                    icon = Icons.Rounded.Language,
                    title = "Web Guard (Accessibility)",
                    subtitle = "Blocks websites in Chrome, Brave, Edge & more",
                    granted = state.hasAccessibilityPermission,
                    onClick = onGrantAccessibility
                )
                PermissionItemRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifications",
                    subtitle = "Shows live Quest progress & bonus alerts",
                    granted = state.hasNotificationPermission,
                    onClick = onGrantNotifications
                )
                PermissionItemRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Unrestricted Battery",
                    subtitle = "Keeps Quest alive on OnePlus / OxygenOS",
                    granted = state.isBatteryUnrestricted,
                    onClick = onGrantBattery
                )
            }
        }

        // OnePlus Nord CE5 Tips
        TactileCard(
            backgroundColor = QuestColors.BlueSoft,
            borderColor = QuestColors.BlueBorder,
            lipColor = QuestColors.BlueLip
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = QuestColors.Blue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "OnePlus Nord CE5 (Android 16)",
                        color = QuestColors.BlueLip,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "1. Lock Quest in Recents (3 dots → Lock).\n2. Enable Allow background activity & Auto-launch in App Info.\n3. Daily Quest resets automatically at 12:00 AM.",
                    color = QuestColors.Ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(106.dp))
    }
}

@Composable
private fun GoalChip(
    modifier: Modifier = Modifier,
    minutes: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val label = if (minutes >= 60) "${minutes / 60}h" else "${minutes}m"
    TactileButton(
        onClick = onClick,
        enabled = enabled,
        faceColor = if (selected) QuestColors.Blue else QuestColors.CardWhite,
        lipColor = if (selected) QuestColors.BlueLip else QuestColors.LipGray,
        borderColor = if (selected) null else QuestColors.Border,
        cornerRadius = 14.dp,
        height = 42.dp,
        lipHeight = 3.dp,
        modifier = modifier
    ) {
        Text(
            text = label,
            color = when {
                !enabled -> QuestColors.InkMuted
                selected -> Color.White
                else -> QuestColors.Ink
            },
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun PermissionItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (granted) QuestColors.GreenSoft else QuestColors.Background)
            .border(
                2.dp,
                if (granted) QuestColors.GreenBorder else QuestColors.Border,
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (granted) QuestColors.Green else QuestColors.OrangeSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) Color.White else QuestColors.Orange,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = QuestColors.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subtitle,
                color = QuestColors.InkSoft,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Allowed",
                tint = QuestColors.Green,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Surface(
                color = QuestColors.Orange,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "ALLOW",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun StudyAppsModal(
    state: GateUiState,
    onToggleStudyApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(QuestColors.Background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            ModalHeader(
                title = "Study Apps",
                subtitle = "Combined time from these apps completes your Quest",
                accent = QuestColors.Blue,
                onClose = onDismiss
            )

            Spacer(modifier = Modifier.height(10.dp))

            AppPickerList(
                apps = state.installedApps,
                appsLoading = state.appsLoading,
                selectedPackages = state.studyPackages,
                disabledPackages = state.blockedPackages,
                disabledReason = "Blocked",
                isStrictLocked = state.isStrictlyLocked,
                allowAddingWhileLocked = false,
                accentColor = QuestColors.Blue,
                accentSoft = QuestColors.BlueSoft,
                accentBorder = QuestColors.BlueBorder,
                lockedBannerText = "Study apps are locked until today's goal is complete.",
                onTogglePackage = onToggleStudyApp
            )
        }
    }
}

@Composable
private fun BlockTargetsModal(
    state: GateUiState,
    onToggleBlockedApp: (String) -> Unit,
    onAddBlockedWebsite: (String) -> Boolean,
    onRemoveBlockedWebsite: (String) -> Unit,
    onOpenWebGuardSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Apps, 1 = Websites
    var siteInput by remember { mutableStateOf("") }
    var siteError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(QuestColors.Background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            ModalHeader(
                title = "Block List",
                subtitle = "Locked until your daily study Quest is complete",
                accent = QuestColors.Red,
                onClose = onDismiss
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Chunky segmented toggle: APPS | WEBSITES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileButton(
                    onClick = { mode = 0 },
                    faceColor = if (mode == 0) QuestColors.Red else QuestColors.CardWhite,
                    lipColor = if (mode == 0) QuestColors.RedLip else QuestColors.LipGray,
                    borderColor = if (mode == 0) null else QuestColors.Border,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "APPS (${state.blockedPackages.size})",
                        color = if (mode == 0) Color.White else QuestColors.Ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                TactileButton(
                    onClick = { mode = 1 },
                    faceColor = if (mode == 1) QuestColors.Red else QuestColors.CardWhite,
                    lipColor = if (mode == 1) QuestColors.RedLip else QuestColors.LipGray,
                    borderColor = if (mode == 1) null else QuestColors.Border,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "WEBSITES (${state.blockedWebsites.size})",
                        color = if (mode == 1) Color.White else QuestColors.Ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (mode == 0) {
                AppPickerList(
                    apps = state.installedApps.filter { state.safeToBlockPackages.contains(it.packageName) },
                    appsLoading = state.appsLoading,
                    selectedPackages = state.blockedPackages,
                    disabledPackages = state.studyPackages,
                    disabledReason = "Study App",
                    isStrictLocked = state.isStrictlyLocked,
                    allowAddingWhileLocked = true,
                    accentColor = QuestColors.Red,
                    accentSoft = QuestColors.RedSoft,
                    accentBorder = QuestColors.RedBorder,
                    lockedBannerText = "Strict lock active! You can ADD more apps, but cannot remove blocked apps yet.",
                    onTogglePackage = onToggleBlockedApp
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!state.hasAccessibilityPermission) {
                        TactileCard(
                            backgroundColor = QuestColors.OrangeSoft,
                            borderColor = QuestColors.OrangeBorder,
                            lipColor = QuestColors.OrangeLip,
                            onClick = onOpenWebGuardSettings
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = QuestColors.Orange,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Tap to turn on Quest Web Guard in Accessibility so websites are blocked in browsers.",
                                    color = QuestColors.Ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (state.isStrictlyLocked) {
                        Surface(
                            color = QuestColors.RedSoft,
                            border = BorderStroke(2.dp, QuestColors.RedBorder),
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
                                    tint = QuestColors.Red,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Strict lock active! You can ADD websites, but cannot remove them until your goal is done.",
                                    color = QuestColors.RedLip,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Add custom domain input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = siteInput,
                            onValueChange = {
                                siteInput = it
                                siteError = null
                            },
                            placeholder = { Text("e.g. youtube.com", color = QuestColors.InkMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = QuestColors.CardWhite,
                                unfocusedContainerColor = QuestColors.CardWhite,
                                focusedBorderColor = QuestColors.Red,
                                unfocusedBorderColor = QuestColors.Border,
                                focusedTextColor = QuestColors.Ink,
                                unfocusedTextColor = QuestColors.Ink
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        TactileButton(
                            onClick = {
                                val ok = onAddBlockedWebsite(siteInput)
                                if (ok) {
                                    siteInput = ""
                                    siteError = null
                                } else {
                                    siteError = "Enter a valid site like facebook.com"
                                }
                            },
                            faceColor = QuestColors.Red,
                            lipColor = QuestColors.RedLip,
                            height = 50.dp,
                            modifier = Modifier.width(80.dp)
                        ) {
                            Text("ADD", color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    if (siteError != null) {
                        Text(
                            text = siteError!!,
                            color = QuestColors.Red,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Quick add popular sites
                    Text(
                        text = "QUICK ADD POPULAR SITES",
                        color = QuestColors.InkSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp
                    )
                    val popularRows = GatePreferences.POPULAR_BLOCK_SITES.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        popularRows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { domain ->
                                    val alreadyAdded = state.blockedWebsites.contains(domain)
                                    TactileButton(
                                        onClick = { if (!alreadyAdded) onAddBlockedWebsite(domain) },
                                        enabled = !alreadyAdded,
                                        faceColor = if (alreadyAdded) QuestColors.RedSoft else QuestColors.CardWhite,
                                        lipColor = if (alreadyAdded) QuestColors.RedBorder else QuestColors.LipGray,
                                        borderColor = if (alreadyAdded) QuestColors.RedBorder else QuestColors.Border,
                                        height = 42.dp,
                                        lipHeight = 3.dp,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (alreadyAdded) "✓ $domain" else "+ $domain",
                                            color = if (alreadyAdded) QuestColors.RedLip else QuestColors.Ink,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "BLOCKED WEBSITES (${state.blockedWebsites.size})",
                        color = QuestColors.InkSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp
                    )

                    if (state.blockedWebsites.isEmpty()) {
                        TactileCard {
                            Text(
                                text = "No websites blocked yet. Add one above!",
                                color = QuestColors.InkMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        state.blockedWebsites.sorted().forEach { domain ->
                            TactileCard(
                                backgroundColor = QuestColors.RedSoft,
                                borderColor = QuestColors.RedBorder,
                                lipColor = QuestColors.RedLip,
                                cornerRadius = 16.dp,
                                lipHeight = 3.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = QuestColors.Red,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = domain,
                                        color = QuestColors.Ink,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (state.isStrictlyLocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Locked",
                                            tint = QuestColors.Red,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        IconButton(
                                            onClick = { onRemoveBlockedWebsite(domain) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Remove",
                                                tint = QuestColors.RedLip,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ModalHeader(
    title: String,
    subtitle: String,
    accent: Color,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = accent,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subtitle,
                color = QuestColors.InkSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(QuestColors.CardWhite)
                .border(2.dp, QuestColors.Border, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = QuestColors.Ink
            )
        }
    }
}

@Composable
private fun AppPickerList(
    apps: List<InstalledApp>,
    appsLoading: Boolean,
    selectedPackages: Set<String>,
    disabledPackages: Set<String>,
    disabledReason: String,
    isStrictLocked: Boolean,
    allowAddingWhileLocked: Boolean,
    accentColor: Color,
    accentSoft: Color,
    accentBorder: Color,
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

    Column(modifier = Modifier.fillMaxSize()) {
        if (isStrictLocked) {
            Surface(
                color = QuestColors.RedSoft,
                border = BorderStroke(2.dp, QuestColors.RedBorder),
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
                        tint = QuestColors.Red,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = lockedBannerText,
                        color = QuestColors.RedLip,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search apps...", color = QuestColors.InkMuted) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = QuestColors.InkMuted
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = QuestColors.InkMuted
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = QuestColors.CardWhite,
                unfocusedContainerColor = QuestColors.CardWhite,
                focusedBorderColor = accentColor,
                unfocusedBorderColor = QuestColors.Border,
                focusedTextColor = QuestColors.Ink,
                unfocusedTextColor = QuestColors.Ink
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (appsLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading apps...", color = QuestColors.InkSoft, fontWeight = FontWeight.Bold)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isSelected = selectedPackages.contains(app.packageName)
                    val isOther = disabledPackages.contains(app.packageName)
                    val blockedByLock = isStrictLocked && (isSelected || !allowAddingWhileLocked)
                    val enabled = !isOther && !blockedByLock

                    TactileCard(
                        backgroundColor = if (isSelected) accentSoft else QuestColors.CardWhite,
                        borderColor = if (isSelected) accentBorder else QuestColors.Border,
                        lipColor = if (isSelected) accentColor.copy(alpha = 0.7f) else QuestColors.LipGray,
                        cornerRadius = 16.dp,
                        lipHeight = 3.dp,
                        onClick = if (enabled) { { onTogglePackage(app.packageName) } } else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconImage(icon = app.icon, size = 38.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    color = if (isOther) QuestColors.InkMuted else QuestColors.Ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isOther) "Already in $disabledReason" else app.packageName,
                                    color = QuestColors.InkMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (blockedByLock && isSelected) {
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
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = Color(0xFFD6D6D6),
                                        uncheckedBorderColor = Color.Transparent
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
                .background(QuestColors.SurfaceMuted),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = QuestColors.InkMuted,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}
