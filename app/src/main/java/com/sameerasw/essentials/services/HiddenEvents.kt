package com.sameerasw.essentials.services

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.sameerasw.essentials.complication.GlanceComplicationService
import com.sameerasw.essentials.complication.MainComplicationService
import com.sameerasw.essentials.services.CalendarDataListenerService.CalendarEvent
import com.sameerasw.essentials.tile.MainTileService

object HiddenEvents {
    const val PREF_KEY = "hidden_events"

    private fun prefs(context: Context) = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)

    fun keyOf(event: CalendarEvent): String = "${event.title}_${event.begin}"

    fun load(context: Context): Set<String> = prefs(context).getStringSet(PREF_KEY, null)?.toSet().orEmpty()

    fun setHidden(context: Context, event: CalendarEvent, hidden: Boolean) {
        val current = MainTileService.getAllEvents(context).mapTo(HashSet()) { keyOf(it) }
        val kept = load(context).filterTo(HashSet()) { it in current }
        if (hidden) kept += keyOf(event) else kept -= keyOf(event)
        prefs(context).edit().putStringSet(PREF_KEY, kept).apply()

        listOf(MainComplicationService::class.java, GlanceComplicationService::class.java).forEach {
            ComplicationDataSourceUpdateRequester.create(context, ComponentName(context, it)).requestUpdateAll()
        }
        TileService.getUpdater(context).requestUpdate(MainTileService::class.java)
        context.sendBroadcast(Intent("com.sameerasw.essentials.WATCHFACE_PREFS_CHANGED").setPackage(context.packageName))
    }
}
