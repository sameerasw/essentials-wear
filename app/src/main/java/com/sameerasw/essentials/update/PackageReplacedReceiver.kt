package com.sameerasw.essentials.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sameerasw.essentials.services.CalendarDataListenerService

class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        UpdateStore.clear(context)
        UpdateNotification.dismiss(context)
        CalendarDataListenerService.sendStatusUpdateToPhone(context)
        UpdateStore.notifyPhone(context, "installed")
    }
}
