package com.ttop.audiodeck.ui.screen.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import org.koin.core.context.GlobalContext

class UpdateInstallStatusReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val confirmIntent = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)

        GlobalContext.getOrNull()
            ?.getOrNull<UpdateManager>()
            ?.onInstallStatusCallback(
                context = context,
                status = status,
                statusMessage = statusMessage,
                confirmIntent = confirmIntent
            )
    }
}
