package com.bocusgate.app.data

import android.app.KeyguardManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object UsageTracker {

    fun getStartOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun isScreenUnlockedAndInteractive(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return powerManager.isInteractive && !keyguardManager.isKeyguardLocked
    }

    /**
     * Accurately computes today's foreground usage time (in milliseconds) per package
     * using UsageEvents from local midnight to now. Screen-off and keyguard events
     * immediately close the active session so sleeping with a study app open never counts.
     */
    fun getTodayUsageByPackage(
        context: Context,
        targetPackages: Set<String>
    ): Map<String, Long> {
        if (targetPackages.isEmpty() || !PermissionHelper.hasUsageAccess(context)) {
            return emptyMap()
        }

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val startOfDay = getStartOfTodayMillis()
        val now = System.currentTimeMillis()
        if (now <= startOfDay) return emptyMap()

        val totals = HashMap<String, Long>()
        targetPackages.forEach { totals[it] = 0L }

        val events = try {
            usageStatsManager.queryEvents(startOfDay, now)
        } catch (_: SecurityException) {
            return emptyMap()
        } ?: return emptyMap()

        val event = UsageEvents.Event()
        var activePackage: String? = null
        var activeStartMs = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            val ts = event.timeStamp
            val type = event.eventType

            val isResume = type == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    type == UsageEvents.Event.ACTIVITY_RESUMED)

            val isPauseOrStop = type == UsageEvents.Event.MOVE_TO_BACKGROUND ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    (type == UsageEvents.Event.ACTIVITY_PAUSED ||
                        type == UsageEvents.Event.ACTIVITY_STOPPED))

            val isScreenOffOrLocked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                (type == UsageEvents.Event.SCREEN_NON_INTERACTIVE ||
                    type == UsageEvents.Event.KEYGUARD_SHOWN)

            when {
                isScreenOffOrLocked -> {
                    val current = activePackage
                    if (current != null && activeStartMs > 0L && targetPackages.contains(current)) {
                        val delta = ts - activeStartMs
                        if (delta > 0L) {
                            totals[current] = (totals[current] ?: 0L) + delta
                        }
                    }
                    activePackage = null
                    activeStartMs = 0L
                }

                isResume -> {
                    if (activePackage != pkg) {
                        val current = activePackage
                        if (current != null && activeStartMs > 0L && targetPackages.contains(current)) {
                            val delta = ts - activeStartMs
                            if (delta > 0L) {
                                totals[current] = (totals[current] ?: 0L) + delta
                            }
                        }
                        activePackage = pkg
                        activeStartMs = ts
                    }
                }

                isPauseOrStop -> {
                    if (activePackage == pkg && activeStartMs > 0L) {
                        if (targetPackages.contains(pkg)) {
                            val delta = ts - activeStartMs
                            if (delta > 0L) {
                                totals[pkg] = (totals[pkg] ?: 0L) + delta
                            }
                        }
                        activePackage = null
                        activeStartMs = 0L
                    }
                }
            }
        }

        // Count live ongoing study session only while screen is on and unlocked
        val current = activePackage
        if (current != null &&
            activeStartMs > 0L &&
            targetPackages.contains(current) &&
            isScreenUnlockedAndInteractive(context)
        ) {
            val delta = now - activeStartMs
            if (delta > 0L) {
                totals[current] = (totals[current] ?: 0L) + delta
            }
        }

        return totals
    }

    fun getTotalStudyMillisToday(
        context: Context,
        studyPackages: Set<String>
    ): Long {
        if (studyPackages.isEmpty()) return 0L
        return getTodayUsageByPackage(context, studyPackages).values.sum()
    }

    /**
     * Reads up to the last 30 days of daily usage buckets from Android UsageStats
     * to populate the monthly heatmap immediately on first setup.
     */
    fun getPastMonthMinutesByDay(
        context: Context,
        studyPackages: Set<String>,
        daysBack: Int = 30
    ): Map<String, Int> {
        if (studyPackages.isEmpty() || !PermissionHelper.hasUsageAccess(context)) {
            return emptyMap()
        }

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val result = HashMap<String, Int>()
        val cal = Calendar.getInstance()
        val today = GatePreferences.formatDateKey(cal.time)

        for (i in 1..daysBack) {
            cal.time = Date()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val start = cal.timeInMillis
            val end = start + 24L * 60L * 60L * 1000L - 1L
            val dateKey = GatePreferences.formatDateKey(cal.time)
            if (dateKey == today) continue

            val stats = try {
                usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            } catch (_: SecurityException) {
                null
            } ?: continue

            val totalMs = stats
                .filter { studyPackages.contains(it.packageName) && it.firstTimeStamp >= start - 3_600_000L }
                .sumOf { it.totalTimeInForeground }

            val minutes = TimeUnit.MILLISECONDS.toMinutes(totalMs).toInt()
            if (minutes > 0) {
                result[dateKey] = minutes
            }
        }
        return result
    }

    /**
     * Detects the package name of the app currently in the foreground.
     */
    fun getForegroundPackage(context: Context): String? {
        if (!PermissionHelper.hasUsageAccess(context)) return null

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val lookbackStart = now - 10 * 60_000L

        var latestPackage: String? = null
        var latestTimestamp = 0L

        try {
            val events = usageStatsManager.queryEvents(lookbackStart, now)
            if (events != null) {
                val event = UsageEvents.Event()
                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    val isResume = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
                    if (isResume && event.timeStamp >= latestTimestamp) {
                        latestTimestamp = event.timeStamp
                        latestPackage = event.packageName
                    }
                }
            }
        } catch (_: SecurityException) {
            return null
        }

        if (latestPackage != null) return latestPackage

        return try {
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                now - 60_000L,
                now
            )
            stats?.maxByOrNull { it.lastTimeUsed }?.packageName
        } catch (_: SecurityException) {
            null
        }
    }

    fun formatDuration(millis: Long): String {
        val safeMillis = millis.coerceAtLeast(0L)
        val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(safeMillis)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return when {
            hours > 0 -> String.format(Locale.US, "%dh %02dm", hours, minutes)
            minutes > 0 -> String.format(Locale.US, "%dm %02ds", minutes, seconds)
            else -> String.format(Locale.US, "%ds", seconds)
        }
    }

    fun formatDurationShort(millis: Long): String {
        val safeMillis = millis.coerceAtLeast(0L)
        val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(safeMillis)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatMinutes(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h 00m"
            else -> "${mins}m"
        }
    }
}
