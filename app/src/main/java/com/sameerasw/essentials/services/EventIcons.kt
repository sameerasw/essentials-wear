package com.sameerasw.essentials.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.Wearable
import com.sameerasw.essentials.R
import java.io.File
import java.util.concurrent.TimeUnit

object EventIcons {
    private const val TAG = "EventIcons"
    private const val TIMEOUT_SECONDS = 10L
    private val namePattern = Regex("[a-z0-9_]+")

    private fun directory(context: Context) = File(context.filesDir, "calendar_icons")

    fun file(context: Context, name: String?): File? =
        name?.takeIf(namePattern::matches)?.let { File(directory(context), "$it.png") }?.takeIf { it.exists() }

    fun bitmap(context: Context, name: String?): Bitmap? = file(context, name)?.let { BitmapFactory.decodeFile(it.path) }

    fun icon(context: Context, name: String?): Icon =
        bitmap(context, name)?.let(Icon::createWithBitmap) ?: Icon.createWithResource(context, R.drawable.rounded_calendar_today_24)

    @Synchronized
    fun save(context: Context, dataMap: DataMap) {
        val directory = directory(context).apply { mkdirs() }
        val names = HashSet<String>()
        dataMap.getDataMapArrayList("icons").orEmpty().forEach { item ->
            val name = item.getString("name")?.takeIf(namePattern::matches) ?: return@forEach
            names += "$name.png"
            val target = File(directory, "$name.png")
            if (target.exists()) return@forEach
            val asset = item.getAsset("icon") ?: return@forEach
            val temp = File(directory, "$name.tmp")
            try {
                val response = Tasks.await(Wearable.getDataClient(context).getFdForAsset(asset), TIMEOUT_SECONDS, TimeUnit.SECONDS)
                response.inputStream.use { input -> temp.outputStream().use { input.copyTo(it) } }
                temp.renameTo(target)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load a calendar icon", e)
                temp.delete()
            }
        }
        directory.listFiles()?.filter { it.name !in names }?.forEach { it.delete() }
    }
}
