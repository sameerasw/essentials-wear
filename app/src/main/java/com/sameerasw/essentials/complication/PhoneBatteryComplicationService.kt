package com.sameerasw.essentials.complication

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.sameerasw.essentials.R
import com.sameerasw.essentials.presentation.MainActivity

class PhoneBatteryComplicationService : SuspendingComplicationDataSourceService() {

    companion object {
        const val PREF_PHONE_ICON = "prefs_phone_battery_phone_icon"
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return createComplicationData(85, isCharging = false, type)
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData {
        val prefs = getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)
        val phoneBattery = prefs.getInt("phone_battery_level", -1)
        val isCharging = prefs.getBoolean("phone_is_charging", false)

        return createComplicationData(phoneBattery, isCharging, request.complicationType)
    }

    private fun createComplicationData(
        phoneLevel: Int,
        isCharging: Boolean,
        type: ComplicationType
    ): ComplicationData {
        val description = "Phone Battery ${phoneLevel.coerceAtLeast(0)}%"
        val usesPhoneIcon = getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE).getBoolean(PREF_PHONE_ICON, false)
        return batteryComplicationData(
            context = this,
            type = type,
            level = phoneLevel,
            description = if (isCharging) "$description Charging" else description,
            iconRes = if (usesPhoneIcon) R.drawable.rounded_mobile_24 else getBatteryIconRes(phoneLevel, isCharging),
            tapAction = getTapAction()
        )
    }

    private fun getBatteryIconRes(level: Int, isCharging: Boolean): Int {
        if (isCharging) return R.drawable.rounded_battery_android_frame_bolt_24
        return when {
            level >= 75 -> R.drawable.rounded_battery_android_frame_full_24
            level >= 50 -> R.drawable.rounded_battery_android_frame_5_24
            level > 20 -> R.drawable.rounded_battery_android_frame_2_24
            level >= 0 -> R.drawable.rounded_battery_android_alert_24
            else -> R.drawable.rounded_mobile_24
        }
    }

    private fun getTapAction(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_NAVIGATE_TO, MainActivity.NAV_YOUR_ANDROID)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            this,
            5,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
