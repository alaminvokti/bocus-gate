package com.bocusgate.app.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    var goalMinutes: Int
        get() = prefs.getInt(KEY_GOAL_MINUTES, DEFAULT_GOAL_MINUTES).coerceIn(MIN_GOAL_MINUTES, MAX_GOAL_MINUTES)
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

    fun todayKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun isConfigured(): Boolean {
        return studyPackages.isNotEmpty() && blockedPackages.isNotEmpty() && goalMinutes > 0
    }

    /**
     * Strict rule guard:
     * Once Strict Lock is activated, settings that could weaken blocking
     * (removing blocked apps, lowering goal, editing study apps, turning off lock)
     * are locked until today's study goal is fully completed.
     */
    fun isLockedForEditing(studyMillisToday: Long): Boolean {
        return isStrictLockActive && isConfigured() && studyMillisToday < goalMillis
    }

    companion object {
        private const val PREFS_NAME = "bocus_gate_prefs"
        private const val KEY_STUDY_PACKAGES = "study_packages"
        private const val KEY_BLOCKED_PACKAGES = "blocked_packages"
        private const val KEY_GOAL_MINUTES = "goal_minutes"
        private const val KEY_STRICT_LOCK_ACTIVE = "strict_lock_active"
        private const val KEY_LAST_CELEBRATED_DATE = "last_celebrated_date"

        const val DEFAULT_GOAL_MINUTES = 120
        const val MIN_GOAL_MINUTES = 15
        const val MAX_GOAL_MINUTES = 720
    }
}
