package com.sameerasw.essentials.services

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.sameerasw.essentials.complication.DateComplicationService
import com.sameerasw.essentials.complication.GlanceComplicationService
import com.sameerasw.essentials.complication.MainComplicationService
import com.sameerasw.essentials.complication.WatchBatteryComplicationService
import com.sameerasw.essentials.complication.WatchfaceGlowComplicationService

object GlanceUpdater {
    private const val MINUTE_MS = 60_000L
    private val services = listOf(
        GlanceComplicationService::class.java,
        WatchfaceGlowComplicationService::class.java,
        MainComplicationService::class.java,
        WatchBatteryComplicationService::class.java,
        DateComplicationService::class.java,
    )
    private var lastMinute = -1L

    fun update(context: Context) {
        services.forEach {
            ComplicationDataSourceUpdateRequester.create(context, ComponentName(context, it)).requestUpdateAll()
        }
    }

    fun start(context: Context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = updateOncePerMinute(context)
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_TIME_TICK) }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun updateOncePerMinute(context: Context) {
        val minute = System.currentTimeMillis() / MINUTE_MS
        if (minute == lastMinute || context.getSystemService(PowerManager::class.java)?.isInteractive != true) return
        lastMinute = minute
        update(context)
    }
}
