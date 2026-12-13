package com.sameerasw.essentials.update

import android.content.Context
import android.content.Intent
import com.sameerasw.essentials.R

object UpdatePrompt {
    fun open(context: Context) {
        if (UpdateStore.isScreenVisible) return
        val textRes =
            if (context.packageManager.canRequestPackageInstalls()) {
                R.string.update_receiving
            } else {
                R.string.update_needs_permission
            }
        // The full screen intent covers the case where a background activity start is blocked
        UpdateNotification.show(context, textRes = textRes, fullScreen = true)
        runCatching {
            context.startActivity(Intent(context, UpdateActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
