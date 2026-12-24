package com.bocusgate.app.service

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.bocusgate.app.BocusGateApp
import com.bocusgate.app.MainActivity
import com.bocusgate.app.R
import com.bocusgate.app.data.AppInfoProvider
import com.bocusgate.app.data.GatePreferences
import com.bocusgate.app.data.PermissionHelper
import com.bocusgate.app.data.UsageTracker
import java.util.concurrent.TimeUnit

class MonitorService : Service() {

    private lateinit var prefs: GatePreferences
    private lateinit var overlayManager: BlockOverlayManager
    private lateinit var notificationManager: NotificationManager

    private val handler = Handler(Looper.getMainLooper())
    private var isScreenActive = true
    private var suppressOverlayUntilMs = 0L
    private var lastNotificationUpdateMs = 0L
    private var lastHistoryWriteMs = 0L
    private var lastKnownUnlockedState: Boolean? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenActive = false
                    overlayManager.hide()
                    handler.removeCallbacks(pollRunnable)
                }

                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenActive = true
                    scheduleNextPoll(150L)
                }
            }
        }
    }

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!isScreenActive) return
            evaluateGateState()
            scheduleNextPoll(POLL_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = GatePreferences(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        overlayManager = BlockOverlayManager(this) {
            suppressOverlayUntilMs = System.currentTimeMillis() + OVERLAY_ACTION_COOLDOWN_MS
        }

        isScreenActive = UsageTracker.isScreenUnlockedAndInteractive(this)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val studyMillis = safeStudyMillis()
        val goalMillis = prefs.goalMillis
        val unlocked = studyMillis >= goalMillis

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildMonitorNotification(studyMillis, goalMillis, unlocked),
            serviceType
        )

        if (!prefs.isStrictLockActive || !prefs.isConfigured()) {
            overlayManager.hide()
            stopSelf()
            return START_NOT_STICKY
        }

        scheduleNextPoll(150L)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        overlayManager.hide()
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
            // Receiver was not registered
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun scheduleNextPoll(delayMs: Long) {
        handler.removeCallbacks(pollRunnable)
        handler.postDelayed(pollRunnable, delayMs)
    }

    private fun evaluateGateState() {
        if (!prefs.isStrictLockActive || !prefs.isConfigured()) {
            overlayManager.hide()
            stopSelf()
            return
        }

        if (!PermissionHelper.hasUsageAccess(this)) {
            overlayManager.hide()
            return
        }

        if (!UsageTracker.isScreenUnlockedAndInteractive(this)) {
            overlayManager.hide()
            return
        }

        val studyPackages = prefs.studyPackages
        val blockedPackages = prefs.blockedPackages
        val goalMillis = prefs.goalMillis
        val studyMillis = UsageTracker.getTotalStudyMillisToday(this, studyPackages)
        val unlocked = studyMillis >= goalMillis

        val now = System.currentTimeMillis()
        val today = prefs.todayKey()

        // Keep monthly heatmap history fresh even while user never opens Quest
        if (now - lastHistoryWriteMs >= HISTORY_UPDATE_MS || lastKnownUnlockedState != unlocked) {
            val mins = TimeUnit.MILLISECONDS.toMinutes(studyMillis).toInt()
            prefs.recordDailyProgress(today, mins, prefs.goalMinutes)
            lastHistoryWriteMs = now
        }

        val statusChanged = lastKnownUnlockedState != null && lastKnownUnlockedState != unlocked

        if (unlocked) {
            overlayManager.hide()
            if (prefs.lastCelebratedDate != today) {
                prefs.lastCelebratedDate = today
                sendGoalCompletedAlert()
            }
        } else {
            val foregroundPkg = UsageTracker.getForegroundPackage(this)
            if (foregroundPkg != null &&
                blockedPackages.contains(foregroundPkg) &&
                !studyPackages.contains(foregroundPkg) &&
                foregroundPkg != packageName &&
                now >= suppressOverlayUntilMs
            ) {
                val label = AppInfoProvider.getAppLabel(this, foregroundPkg)
                overlayManager.showOrUpdate(
                    targetLabel = label,
                    isWebsite = false,
                    studyMillis = studyMillis,
                    goalMillis = goalMillis,
                    studyPackages = studyPackages
                )
            } else {
                overlayManager.hide()
            }
        }

        if (statusChanged || lastKnownUnlockedState == null || now - lastNotificationUpdateMs >= NOTIFICATION_UPDATE_MS) {
            notificationManager.notify(
                NOTIFICATION_ID,
                buildMonitorNotification(studyMillis, goalMillis, unlocked)
            )
            lastNotificationUpdateMs = now
        }
        lastKnownUnlockedState = unlocked
    }

    private fun safeStudyMillis(): Long {
        return if (PermissionHelper.hasUsageAccess(this)) {
            UsageTracker.getTotalStudyMillisToday(this, prefs.studyPackages)
        } else {
            0L
        }
    }

    private fun buildMonitorNotification(
        studyMillis: Long,
        goalMillis: Long,
        unlocked: Boolean
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (unlocked) {
            "Quest complete! Apps unlocked"
        } else {
            val remaining = (goalMillis - studyMillis).coerceAtLeast(0L)
            "Quest locked • ${UsageTracker.formatDurationShort(remaining)} left"
        }

        val text = if (unlocked) {
            "Studied ${UsageTracker.formatDurationShort(studyMillis)} today (+${GatePreferences.XP_DAILY_BONUS} XP bonus!)"
        } else {
            "Progress: ${UsageTracker.formatDurationShort(studyMillis)} / ${UsageTracker.formatDurationShort(goalMillis)}"
        }

        return NotificationCompat.Builder(this, BocusGateApp.CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_stat_gate)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .build()
    }

    private fun sendGoalCompletedAlert() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alert = NotificationCompat.Builder(this, BocusGateApp.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_gate)
            .setContentTitle("Daily Quest Complete!")
            .setContentText("You earned +${GatePreferences.XP_DAILY_BONUS} bonus XP! All apps & sites are unlocked.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(ALERT_NOTIFICATION_ID, alert)
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val ALERT_NOTIFICATION_ID = 1002
        private const val POLL_INTERVAL_MS = 800L
        private const val NOTIFICATION_UPDATE_MS = 5000L
        private const val HISTORY_UPDATE_MS = 30_000L
        private const val OVERLAY_ACTION_COOLDOWN_MS = 1600L

        fun startIfReady(context: Context): Boolean {
            val prefs = GatePreferences(context)
            if (!prefs.isStrictLockActive || !prefs.isConfigured()) return false
            if (!PermissionHelper.hasCorePermissions(context)) return false

            val intent = Intent(context, MonitorService::class.java)
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    e is ForegroundServiceStartNotAllowedException
                ) {
                    false
                } else {
                    false
                }
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, MonitorService::class.java))
            } catch (_: Exception) {
                // Service not running
            }
        }
    }
}
