package com.sameerasw.essentials.complication

import android.app.PendingIntent
import android.content.Intent
import android.os.BatteryManager
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.sameerasw.essentials.R
import com.sameerasw.essentials.presentation.MainActivity

class WatchBatteryComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return createComplicationData(80, isCharging = false, type)
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData {
        val batteryManager = getSystemService(BatteryManager::class.java)
        val level = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return createComplicationData(level, batteryManager.isCharging, request.complicationType)
    }

    private fun createComplicationData(level: Int, isCharging: Boolean, type: ComplicationType): ComplicationData {
        val description = "Watch Battery ${level.coerceAtLeast(0)}%"
        return batteryComplicationData(
            context = this,
            type = type,
            level = level,
            description = if (isCharging) "$description Charging" else description,
            iconRes = R.drawable.rounded_watch_24,
            tapAction = getTapAction()
        )
    }

    private fun getTapAction(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            this,
            6,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
