package com.sameerasw.essentials.services

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class CustomControl(
    val id: String,
    val label: String,
    val tinted: Boolean,
    val iconPath: String
)

object CustomControls {
    const val PREF_KEY = "phone_watch_custom_controls"
    const val STATES_PREF_KEY = "phone_watch_control_states"
    const val KEY_PREFIX = "custom:"
    const val DATA_PATH = "/watch_controls"
    const val RUN_PATH = "/run_watch_control"
    private const val TAG = "CustomControls"
    private const val TIMEOUT_SECONDS = 10L

    private fun prefs(context: Context) = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)

    fun load(context: Context): Map<String, CustomControl> = try {
        val array = JSONArray(prefs(context).getString(PREF_KEY, "[]"))
        (0 until array.length()).associate { index ->
            val item = array.getJSONObject(index)
            val id = item.getString("id")
            KEY_PREFIX + id to CustomControl(id, item.optString("label"), item.optBoolean("tinted", true), item.optString("icon"))
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to read custom controls", e)
        emptyMap()
    }

    fun loadStates(context: Context): Map<String, Boolean> = try {
        val states = JSONObject(prefs(context).getString(STATES_PREF_KEY, "{}") ?: "{}")
        states.keys().asSequence().associateWith { states.getBoolean(it) }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to read control states", e)
        emptyMap()
    }

    fun saveStates(context: Context, states: String) {
        prefs(context).edit().putString(STATES_PREF_KEY, states).apply()
    }

    @Synchronized
    fun save(context: Context, dataMap: DataMap) {
        val directory = File(context.filesDir, "watch_controls").apply { mkdirs() }
        val previous = load(context)
        val stamp = System.currentTimeMillis()
        val array = JSONArray()
        val usedFiles = HashSet<String>()
        dataMap.getDataMapArrayList("controls").orEmpty().forEach { control ->
            val id = control.getString("id") ?: return@forEach
            val icon = control.getAsset("icon")?.let { asset ->
                try {
                    val response = Tasks.await(Wearable.getDataClient(context).getFdForAsset(asset), TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    val file = File(directory, "${id}_$stamp.png")
                    response.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
                    file.absolutePath
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to load a control icon", e)
                    previous[KEY_PREFIX + id]?.iconPath
                }
            }.orEmpty()
            usedFiles += icon
            array.put(
                JSONObject()
                    .put("id", id)
                    .put("label", control.getString("label", ""))
                    .put("tinted", control.getBoolean("tinted", true))
                    .put("icon", icon)
            )
        }
        prefs(context).edit().putString(PREF_KEY, array.toString()).commit()
        directory.listFiles()?.filter { it.absolutePath !in usedFiles }?.forEach { it.delete() }
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(PREF_KEY).remove(STATES_PREF_KEY).apply()
        File(context.filesDir, "watch_controls").deleteRecursively()
    }

    fun fetchMissing(context: Context, layout: String) {
        val known = load(context)
        if (layout.split(",").none { it.startsWith(KEY_PREFIX) && it !in known }) return
        try {
            val uri = Uri.Builder().scheme(PutDataRequest.WEAR_URI_SCHEME).path(DATA_PATH).build()
            val items = Tasks.await(Wearable.getDataClient(context).getDataItems(uri), TIMEOUT_SECONDS, TimeUnit.SECONDS)
            try {
                items.firstOrNull()?.let { save(context, DataMapItem.fromDataItem(it).dataMap) }
            } finally {
                items.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch custom controls", e)
        }
    }
}
