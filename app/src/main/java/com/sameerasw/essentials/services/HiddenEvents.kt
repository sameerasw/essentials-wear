package com.sameerasw.essentials.services

import android.content.Context
import android.content.Intent
import androidx.wear.tiles.TileService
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

        GlanceUpdater.update(context)
        TileService.getUpdater(context).requestUpdate(MainTileService::class.java)
        context.sendBroadcast(Intent("com.sameerasw.essentials.WATCHFACE_PREFS_CHANGED").setPackage(context.packageName))
    }
}
