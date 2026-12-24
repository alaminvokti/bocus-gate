package com.bocusgate.app.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.bocusgate.app.BocusGateApp
import com.bocusgate.app.MainActivity
import com.bocusgate.app.R
import com.bocusgate.app.data.GatePreferences

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val prefs = GatePreferences(context)
        if (!prefs.isStrictLockActive || !prefs.isConfigured()) return

        val started = MonitorService.startIfReady(context)
        if (!started) {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                2,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, BocusGateApp.CHANNEL_ALERTS)
                .setSmallIcon(R.drawable.ic_stat_gate)
                .setContentTitle("Tap to resume Bocus Gate")
                .setContentText("Restart protection after reboot so your strict lock stays active.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(2001, notification)
        }
    }
}
