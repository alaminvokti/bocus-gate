package com.bocusgate.app.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DayRecord(
    val dateKey: String,
    val minutesStudied: Int,
    val goalMinutes: Int
) {
    val isGoalMet: Boolean
        get() = goalMinutes > 0 && minutesStudied >= goalMinutes

    val xpEarned: Int
        get() = (minutesStudied * GatePreferences.XP_PER_MINUTE) +
            (if (isGoalMet) GatePreferences.XP_DAILY_BONUS else 0)

    val completionRatio: Float
        get() = if (goalMinutes > 0) (minutesStudied.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class QuestStats(
    val currentStreak: Int,
    val bestStreak: Int,
    val totalDaysWon: Int,
    val totalXp: Int,
    val level: Int,
    val levelTitle: String,
    val levelProgress: Float,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int
)

class GatePreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    var studyPackages: Set<String>
        get() = prefs.getStringSet(KEY_STUDY_PACKAGES, emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit().putStringSet(KEY_STUDY_PACKAGES, value.toHashSet()).apply()
        }

    var blockedPackages: Set<String>
        get() = prefs.getStringSet(KEY_BLOCKED_PACKAGES, emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit().putStringSet(KEY_BLOCKED_PACKAGES, value.toHashSet()).apply()
        }

    var blockedWebsites: Set<String>
        get() = prefs.getStringSet(KEY_BLOCKED_WEBSITES, emptySet())?.toSet() ?: emptySet()
        set(value) {
            val cleaned = value.mapNotNull { normalizeDomain(it) }.toHashSet()
            prefs.edit().putStringSet(KEY_BLOCKED_WEBSITES, cleaned).apply()
        }

    var goalMinutes: Int
        get() = prefs.getInt(KEY_GOAL_MINUTES, DEFAULT_GOAL_MINUTES)
            .coerceIn(MIN_GOAL_MINUTES, MAX_GOAL_MINUTES)
        set(value) {
            prefs.edit().putInt(KEY_GOAL_MINUTES, value.coerceIn(MIN_GOAL_MINUTES, MAX_GOAL_MINUTES)).apply()
        }

    val goalMillis: Long
        get() = goalMinutes * 60_000L

    var isStrictLockActive: Boolean
        get() = prefs.getBoolean(KEY_STRICT_LOCK_ACTIVE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_STRICT_LOCK_ACTIVE, value).apply()
        }

    var lastCelebratedDate: String
        get() = prefs.getString(KEY_LAST_CELEBRATED_DATE, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LAST_CELEBRATED_DATE, value).apply()
        }

    var hasBackfilledHistory: Boolean
        get() = prefs.getBoolean(KEY_BACKFILLED_HISTORY, false)
        set(value) {
            prefs.edit().putBoolean(KEY_BACKFILLED_HISTORY, value).apply()
        }

    fun todayKey(): String = formatDateKey(Date())

    fun isConfigured(): Boolean {
        return studyPackages.isNotEmpty() &&
            (blockedPackages.isNotEmpty() || blockedWebsites.isNotEmpty()) &&
            goalMinutes > 0
    }

    /**
     * Strict rule guard:
     * Once Strict Lock is activated, settings that could weaken blocking
     * (removing blocked apps/websites, lowering goal, editing study apps, turning off lock)
     * are locked until today's study quest is completed.
     */
    fun isLockedForEditing(studyMillisToday: Long): Boolean {
        return isStrictLockActive && isConfigured() && studyMillisToday < goalMillis
    }

    fun getDailyHistory(): Map<String, DayRecord> {
        val raw = prefs.getString(KEY_DAILY_HISTORY, "") ?: ""
        if (raw.isBlank()) return emptyMap()
        val map = LinkedHashMap<String, DayRecord>()
        raw.split("|").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val dateKey = parts[0]
                val nums = parts[1].split(":")
                if (nums.size == 2) {
                    val studied = nums[0].toIntOrNull() ?: return@forEach
                    val goal = nums[1].toIntOrNull() ?: return@forEach
                    map[dateKey] = DayRecord(dateKey, studied, goal)
                }
            }
        }
        return map
    }

    fun recordDailyProgress(dateKey: String, minutesStudied: Int, goalMins: Int) {
        val history = getDailyHistory().toMutableMap()
        val existing = history[dateKey]
        val finalMinutes = if (dateKey == todayKey()) {
            maxOf(minutesStudied, existing?.minutesStudied ?: 0)
        } else {
            maxOf(minutesStudied, existing?.minutesStudied ?: 0)
        }
        val finalGoal = if (dateKey == todayKey()) goalMins else (existing?.goalMinutes ?: goalMins)

        if (existing != null && existing.minutesStudied == finalMinutes && existing.goalMinutes == finalGoal) {
            return
        }

        history[dateKey] = DayRecord(dateKey, finalMinutes, finalGoal)
        saveHistory(history)
    }

    fun mergeBackfilledHistory(records: Map<String, Int>, defaultGoalMins: Int) {
        val history = getDailyHistory().toMutableMap()
        var changed = false
        records.forEach { (dateKey, mins) ->
            if (mins > 0) {
                val existing = history[dateKey]
                if (existing == null || mins > existing.minutesStudied) {
                    history[dateKey] = DayRecord(
                        dateKey = dateKey,
                        minutesStudied = mins,
                        goalMinutes = existing?.goalMinutes ?: defaultGoalMins
                    )
                    changed = true
                }
            }
        }
        if (changed) {
            saveHistory(history)
        }
        hasBackfilledHistory = true
    }

    private fun saveHistory(history: Map<String, DayRecord>) {
        // Keep last 400 days so preferences stay compact forever
        val serialized = history.entries
            .sortedBy { it.key }
            .takeLast(400)
            .joinToString("|") { "${it.key}=${it.value.minutesStudied}:${it.value.goalMinutes}" }
        prefs.edit().putString(KEY_DAILY_HISTORY, serialized).apply()
    }

    fun computeQuestStats(history: Map<String, DayRecord>): QuestStats {
        val totalDaysWon = history.values.count { it.isGoalMet }
        val totalXp = history.values.sumOf { it.xpEarned }

        // Current streak (count backwards from today; if today not done yet, allow streak ending yesterday)
        val cal = Calendar.getInstance()
        val today = formatDateKey(cal.time)
        var currentStreak = 0
        if (history[today]?.isGoalMet == true) {
            currentStreak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        } else {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (true) {
            val key = formatDateKey(cal.time)
            if (history[key]?.isGoalMet == true) {
                currentStreak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        // Best streak
        val wonDates = history.values
            .filter { it.isGoalMet }
            .mapNotNull { parseDateKey(it.dateKey) }
            .sorted()
        var bestStreak = 0
        var run = 0
        var prevMillis: Long? = null
        val oneDayMs = 24L * 60L * 60L * 1000L
        for (date in wonDates) {
            val curr = date.time
            if (prevMillis != null && (curr - prevMillis) in (oneDayMs - 7_200_000L)..(oneDayMs + 7_200_000L)) {
                run++
            } else {
                run = 1
            }
            if (run > bestStreak) bestStreak = run
            prevMillis = curr
        }

        // Level progression (1000 XP per level for simple, rewarding game feel)
        val level = (totalXp / XP_PER_LEVEL) + 1
        val xpIntoLevel = totalXp % XP_PER_LEVEL
        val levelProgress = (xpIntoLevel.toFloat() / XP_PER_LEVEL.toFloat()).coerceIn(0f, 1f)
        val levelTitle = when {
            level >= 25 -> "Grandmaster"
            level >= 15 -> "Legend"
            level >= 10 -> "Champion"
            level >= 6 -> "Scholar"
            level >= 3 -> "Explorer"
            else -> "Novice"
        }

        return QuestStats(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            totalDaysWon = totalDaysWon,
            totalXp = totalXp,
            level = level,
            levelTitle = levelTitle,
            levelProgress = levelProgress,
            xpIntoLevel = xpIntoLevel,
            xpForNextLevel = XP_PER_LEVEL
        )
    }

    companion object {
        private const val PREFS_NAME = "bocus_gate_prefs"
        private const val KEY_STUDY_PACKAGES = "study_packages"
        private const val KEY_BLOCKED_PACKAGES = "blocked_packages"
        private const val KEY_BLOCKED_WEBSITES = "blocked_websites"
        private const val KEY_GOAL_MINUTES = "goal_minutes"
        private const val KEY_STRICT_LOCK_ACTIVE = "strict_lock_active"
        private const val KEY_LAST_CELEBRATED_DATE = "last_celebrated_date"
        private const val KEY_DAILY_HISTORY = "daily_history"
        private const val KEY_BACKFILLED_HISTORY = "backfilled_history"

        const val DEFAULT_GOAL_MINUTES = 120
        const val MIN_GOAL_MINUTES = 15
        const val MAX_GOAL_MINUTES = 720

        const val XP_PER_MINUTE = 10
        const val XP_DAILY_BONUS = 150
        const val XP_PER_LEVEL = 1000

        val POPULAR_BLOCK_SITES = listOf(
            "youtube.com",
            "facebook.com",
            "instagram.com",
            "tiktok.com",
            "reddit.com",
            "x.com"
        )

        fun formatDateKey(date: Date): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
        }

        fun parseDateKey(dateKey: String): Date? {
            return try {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey)
            } catch (_: Exception) {
                null
            }
        }

        fun normalizeDomain(input: String): String? {
            var cleaned = input.trim().lowercase(Locale.US)
            if (cleaned.isEmpty()) return null
            cleaned = cleaned.removePrefix("https://").removePrefix("http://")
            cleaned = cleaned.substringBefore("/").substringBefore("?").substringBefore("#")
            cleaned = cleaned.substringBefore(":")
            if (cleaned.startsWith("www.")) cleaned = cleaned.removePrefix("www.")
            if (cleaned.startsWith("m.")) cleaned = cleaned.removePrefix("m.")
            if (!cleaned.contains(".") || cleaned.contains(" ") || cleaned.length < 4) return null
            return cleaned
        }

        fun matchesBlockedDomain(urlText: String, blockedDomains: Set<String>): String? {
            if (blockedDomains.isEmpty() || urlText.isBlank()) return null
            val normalizedUrl = urlText.trim().lowercase(Locale.US)
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore("/")
                .substringBefore("?")
                .substringBefore("#")
                .substringBefore(":")

            val host = normalizedUrl
                .removePrefix("www.")
                .removePrefix("m.")

            if (!host.contains(".")) return null

            for (domain in blockedDomains) {
                if (host == domain || host.endsWith(".$domain")) {
                    return domain
                }
            }
            return null
        }
    }
}
