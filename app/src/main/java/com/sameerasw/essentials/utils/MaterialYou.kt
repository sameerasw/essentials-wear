package com.sameerasw.essentials.utils

import android.content.Context
import com.google.android.gms.wearable.DataMap

object MaterialYou {
    private const val PREF_ENABLED = "watchface_material_you"
    private const val PREF_COLOR = "watchface_material_you_color"

    private fun prefs(context: Context) = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)

    fun save(context: Context, dataMap: DataMap) {
        prefs(context).edit().apply {
            putBoolean(PREF_ENABLED, dataMap.getBoolean(PREF_ENABLED, false))
            if (dataMap.containsKey(PREF_COLOR)) putInt(PREF_COLOR, dataMap.getInt(PREF_COLOR)) else remove(PREF_COLOR)
        }.apply()
    }

    fun color(context: Context): Int? {
        val prefs = prefs(context)
        return when {
            !prefs.getBoolean(PREF_ENABLED, false) -> null
            prefs.contains(PREF_COLOR) -> prefs.getInt(PREF_COLOR, 0)
            else -> ThemeUtil.getThemeColor(context)?.let(ThemeUtil::getLightAccentColor)
        }
    }
}
