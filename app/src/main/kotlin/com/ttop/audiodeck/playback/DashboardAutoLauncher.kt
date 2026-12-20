package com.ttop.audiodeck.playback

import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Process
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.screen.dashboard.DashboardActivity
import com.ttop.audiodeck.ui.screen.dashboard.DashboardMode
import com.ttop.audiodeck.util.Preferences

/**
 * Listens for power/dock events and launches (or notifies to launch) [DashboardActivity]
 * with debouncing when auto-launch preferences are enabled.
 */
internal class DashboardAutoLauncher(
    private val context: Context
) {
    private var lastTriggerTimeMs: Long = 0L
    private var isReceiverRegistered: Boolean = false

    private val powerDockTriggerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    if (Preferences.autoLaunchDeskMode) {
                        triggerLaunch(DashboardMode.Desk)
                    }
                }
                Intent.ACTION_DOCK_EVENT -> {
                    val dockState = intent.getIntExtra(
                        Intent.EXTRA_DOCK_STATE,
                        Intent.EXTRA_DOCK_STATE_UNDOCKED
                    )
                    if ((dockState == Intent.EXTRA_DOCK_STATE_DESK ||
                            dockState == Intent.EXTRA_DOCK_STATE_LE_DESK ||
                            dockState == Intent.EXTRA_DOCK_STATE_HE_DESK) &&
                        Preferences.autoLaunchDeskMode
                    ) {
                        triggerLaunch(DashboardMode.Desk)
                    } else if (dockState == Intent.EXTRA_DOCK_STATE_CAR && Preferences.autoLaunchCarMode) {
                        triggerLaunch(DashboardMode.Car)
                    }
                }
            }
        }
    }

    fun register() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_DOCK_EVENT)
        }
        ContextCompat.registerReceiver(
            context,
            powerDockTriggerReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        isReceiverRegistered = true
    }

    fun unregister() {
        if (!isReceiverRegistered) return
        runCatching { context.unregisterReceiver(powerDockTriggerReceiver) }
        isReceiverRegistered = false
    }

    fun triggerLaunch(mode: DashboardMode) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerTimeMs < DEBOUNCE_MS) return
        lastTriggerTimeMs = now

        val dashboardIntent = Intent(context, DashboardActivity::class.java).apply {
            putExtra(DashboardActivity.EXTRA_DASHBOARD_MODE, mode.prefValue)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

        if (isAppInForeground()) {
            runCatching { context.startActivity(dashboardIntent) }
        } else {
            postTriggerNotification(mode, dashboardIntent)
        }
    }

    private fun isAppInForeground(): Boolean {
        val am = context.getSystemService<ActivityManager>() ?: return false
        val myPid = Process.myPid()
        return am.runningAppProcesses?.any { proc ->
            proc.pid == myPid &&
                proc.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
        } == true
    }

    private fun postTriggerNotification(mode: DashboardMode, dashboardIntent: Intent) {
        val nm = context.getSystemService<NotificationManager>() ?: return
        if (nm.getNotificationChannel(TRIGGER_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                TRIGGER_CHANNEL_ID,
                context.getString(R.string.dashboard_trigger_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(channel)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            if (mode == DashboardMode.Car) REQUEST_CODE_CAR else REQUEST_CODE_DESK,
            dashboardIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = context.getString(
            if (mode == DashboardMode.Car) {
                R.string.dashboard_trigger_car_notification_title
            } else {
                R.string.dashboard_trigger_desk_notification_title
            }
        )
        val text = context.getString(
            if (mode == DashboardMode.Car) {
                R.string.dashboard_trigger_car_notification_text
            } else {
                R.string.dashboard_trigger_desk_notification_text
            }
        )
        val notification = NotificationCompat.Builder(context, TRIGGER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_music_note_24dp)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        runCatching {
            nm.notify(TRIGGER_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val DEBOUNCE_MS = 3_000L
        private const val TRIGGER_CHANNEL_ID = "dashboard_triggers"
        private const val TRIGGER_NOTIFICATION_ID = 4100
        private const val REQUEST_CODE_CAR = 4101
        private const val REQUEST_CODE_DESK = 4102
    }
}
