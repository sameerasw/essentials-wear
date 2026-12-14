package com.sameerasw.essentials.services

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.sameerasw.essentials.complication.GlanceComplicationService
import com.sameerasw.essentials.complication.MainComplicationService

class NextAlarmChangedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED) return
        listOf(GlanceComplicationService::class.java, MainComplicationService::class.java).forEach {
            ComplicationDataSourceUpdateRequester
                .create(context, ComponentName(context, it))
                .requestUpdateAll()
        }
    }
}
