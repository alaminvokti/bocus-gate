package com.bocusgate.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

class BocusGateApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val monitorChannel = NotificationChannel(
            CHANNEL_MONITOR,
            "Quest Study Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows your live daily Quest progress while strict lock is active."
            setShowBadge(false)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Quest Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Celebrates when your daily Quest is complete and alerts if monitoring needs attention."
        }

        manager.createNotificationChannel(monitorChannel)
        manager.createNotificationChannel(alertChannel)
    }

    companion object {
        const val CHANNEL_MONITOR = "bocus_gate_monitor"
        const val CHANNEL_ALERTS = "bocus_gate_alerts"
    }
}
