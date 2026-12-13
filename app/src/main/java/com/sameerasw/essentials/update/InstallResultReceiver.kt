package com.sameerasw.essentials.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller

class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (UpdateStore.isCancelled) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) ?: return
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                UpdateStore.notifyPhone(context, "confirm")
                if (UpdateStore.isScreenVisible) {
                    context.startActivity(confirm)
                } else {
                    UpdateNotification.show(context, confirm)
                }
            }

            PackageInstaller.STATUS_SUCCESS -> Unit

            PackageInstaller.STATUS_FAILURE_ABORTED -> UpdateStore.set(context, UpdateState.Ready)

            else -> {
                val reason = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                UpdateStore.set(context, UpdateState.Failed(reason.ifEmpty { "install" }))
            }
        }
    }
}
