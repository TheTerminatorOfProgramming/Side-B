package com.ttop.audiodeck.ui.screen.update

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.os.SystemClock
import android.text.format.Formatter
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.ttop.audiodeck.R
import com.ttop.audiodeck.ui.screen.MainActivity

interface UpdateNotifier {
    fun onStateChanged(state: UpdateInstallState)
    fun clear()
}

object NoOpUpdateNotifier : UpdateNotifier {
    override fun onStateChanged(state: UpdateInstallState) = Unit
    override fun clear() = Unit
}

class AndroidUpdateNotifier(
    private val context: Context
) : UpdateNotifier {

    private var lastProgressPercent = -1
    private var lastProgressNotifyTimeMs = 0L

    override fun onStateChanged(state: UpdateInstallState) {
        when (state) {
            is UpdateInstallState.Idle,
            is UpdateInstallState.Installed -> clear()

            is UpdateInstallState.Downloading -> {
                val percent = state.progressPercent ?: -1
                val now = SystemClock.elapsedRealtime()
                val shouldNotify = percent != lastProgressPercent &&
                    (now - lastProgressNotifyTimeMs >= PROGRESS_THROTTLE_MS || percent == 0 || percent == 100)
                if (!shouldNotify && lastProgressNotifyTimeMs > 0L) return
                lastProgressPercent = percent
                lastProgressNotifyTimeMs = now

                val title = if (percent >= 0) {
                    context.getString(R.string.update_downloading_progress, percent)
                } else {
                    context.getString(R.string.downloading_update)
                }
                val contentText = when {
                    state.totalBytes > 0L -> context.getString(
                        R.string.update_downloading_bytes,
                        Formatter.formatShortFileSize(context, state.downloadedBytes),
                        Formatter.formatShortFileSize(context, state.totalBytes)
                    )
                    state.downloadedBytes > 0L -> Formatter.formatShortFileSize(context, state.downloadedBytes)
                    else -> state.release.name
                }
                postNotification(
                    title = title,
                    text = contentText,
                    ongoing = true,
                    silent = true,
                    progress = if (percent >= 0) percent else null,
                    indeterminate = percent < 0
                )
            }

            is UpdateInstallState.Installing -> {
                resetProgressThrottle()
                postNotification(
                    title = context.getString(R.string.update_notification_installing_text, state.release.tag),
                    text = context.getString(
                        if (state.awaitingUserConfirmation) {
                            R.string.update_confirm_install_status
                        } else {
                            R.string.update_installing_status
                        }
                    ),
                    ongoing = !state.awaitingUserConfirmation,
                    silent = true,
                    progress = null,
                    indeterminate = !state.awaitingUserConfirmation
                )
            }

            is UpdateInstallState.ReadyToInstall -> {
                resetProgressThrottle()
                if (state.installerLaunched || (isAppInForeground() && !state.wasCancelledByUser)) {
                    clear()
                } else {
                    postNotification(
                        title = context.getString(R.string.update_notification_ready_title, state.release.tag),
                        text = context.getString(R.string.update_notification_ready_text),
                        ongoing = false,
                        silent = false,
                        progress = null,
                        indeterminate = false
                    )
                }
            }

            is UpdateInstallState.PermissionRequired -> {
                resetProgressThrottle()
                if (isAppInForeground()) {
                    clear()
                } else {
                    postNotification(
                        title = context.getString(R.string.update_notification_ready_title, state.release.tag),
                        text = context.getString(R.string.update_notification_permission_text),
                        ongoing = false,
                        silent = false,
                        progress = null,
                        indeterminate = false
                    )
                }
            }

            is UpdateInstallState.Failed -> {
                resetProgressThrottle()
                clear()
            }
        }
    }

    override fun clear() {
        resetProgressThrottle()
        val nm = context.getSystemService<NotificationManager>() ?: return
        runCatching { nm.cancel(UPDATE_NOTIFICATION_ID) }
    }

    private fun resetProgressThrottle() {
        lastProgressPercent = -1
        lastProgressNotifyTimeMs = 0L
    }

    private fun postNotification(
        title: String,
        text: String,
        ongoing: Boolean,
        silent: Boolean,
        progress: Int?,
        indeterminate: Boolean
    ) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = context.getSystemService<NotificationManager>() ?: return
        ensureChannel(nm)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_UPDATE_DIALOG, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_update_24dp)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentPendingIntent)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setSilent(silent)
            .setOnlyAlertOnce(silent)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(
                if (silent) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_DEFAULT
            )

        if (progress != null) {
            builder.setProgress(100, progress.coerceIn(0, 100), false)
        } else if (indeterminate) {
            builder.setProgress(0, 0, true)
        }

        runCatching {
            nm.notify(UPDATE_NOTIFICATION_ID, builder.build())
        }
    }

    private fun ensureChannel(nm: NotificationManager) {
        if (nm.getNotificationChannel(UPDATE_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                UPDATE_CHANNEL_ID,
                context.getString(R.string.update_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(channel)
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

    companion object {
        private const val UPDATE_CHANNEL_ID = "audiodeck_updates"
        private const val UPDATE_NOTIFICATION_ID = 4200
        private const val UPDATE_NOTIFICATION_REQUEST_CODE = 4201
        private const val PROGRESS_THROTTLE_MS = 500L
    }
}
