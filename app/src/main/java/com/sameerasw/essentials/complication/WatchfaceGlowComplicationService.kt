package com.sameerasw.essentials.complication

import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.PhotoImageComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import com.sameerasw.essentials.R
import com.sameerasw.essentials.utils.EdgeGlow

class WatchfaceGlowComplicationService : GlanceComplicationService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        if (type == ComplicationType.PHOTO_IMAGE) glowImage(null, 1f) else null

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData {
        if (request.complicationType != ComplicationType.PHOTO_IMAGE) return NoDataComplicationData()
        val (color, strength) = currentGlow()
        return glowImage(color, strength)
    }

    private fun glowImage(color: Int?, strength: Float): ComplicationData {
        val glow = EdgeGlow.render(EdgeGlow.color(this, color), strength, EdgeGlow.shape(this))
        val description = PlainComplicationText.Builder(getString(R.string.watchface_glow_complication_label)).build()
        return PhotoImageComplicationData.Builder(Icon.createWithBitmap(glow), description).build()
    }
}
