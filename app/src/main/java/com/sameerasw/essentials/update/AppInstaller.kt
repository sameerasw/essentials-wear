package com.sameerasw.essentials.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log

object AppInstaller {
    fun install(context: Context) {
        val apk = UpdateStore.readyApk(context)
        if (!apk.exists()) {
            UpdateStore.set(context, UpdateState.Failed("missing"))
            return
        }
        UpdateStore.set(context, UpdateState.Installing)
        try {
            val installer = context.packageManager.packageInstaller
            val params =
                PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(context.packageName)
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, apk.length()).use { output ->
                    apk.inputStream().use { it.copyTo(output) }
                    session.fsync(output)
                }
                val result =
                    PendingIntent.getBroadcast(
                        context,
                        sessionId,
                        Intent(context, InstallResultReceiver::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                    )
                session.commit(result.intentSender)
            }
        } catch (e: Exception) {
            Log.e("AppInstaller", "Failed to install update", e)
            UpdateStore.set(context, UpdateState.Failed("install"))
        }
    }
}
