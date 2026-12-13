package com.sameerasw.essentials.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.sameerasw.essentials.R

object UpdateNotification {
    private const val CHANNEL_ID = "app_update"
    private const val NOTIFICATION_ID = 7001

    fun show(
        context: Context,
        target: Intent = Intent(context, UpdateActivity::class.java),
    ) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.update_title), NotificationManager.IMPORTANCE_HIGH),
        )
        val pendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                target,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            Notification
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.rounded_mobile_24)
                .setContentTitle(context.getString(R.string.update_title))
                .setContentText(context.getString(R.string.update_ready))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    fun dismiss(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }
}
