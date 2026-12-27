package com.sameerasw.essentials.complication

import android.graphics.drawable.Icon
import android.text.format.DateFormat
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.TimeFormatComplicationText
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.sameerasw.essentials.R
import com.sameerasw.essentials.utils.MaterialYou
import java.util.Calendar
import java.util.Locale

class DateComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? = createComplicationData(type)

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData =
        createComplicationData(request.complicationType) ?: NoDataComplicationData()

    private fun createComplicationData(type: ComplicationType): ComplicationData? {
        val day = TimeFormatComplicationText.Builder("EEE").build()
        val datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "MMMd")
        val date = TimeFormatComplicationText.Builder(datePattern).build()
        val icon = MonochromaticImage.Builder(Icon.createWithResource(this, R.drawable.rounded_calendar_today_24)).build()

        return when (type) {
            ComplicationType.RANGED_VALUE -> {
                val calendar = Calendar.getInstance()
                val color = MaterialYou.color(this)
                RangedValueComplicationData.Builder(
                    value = calendar.get(Calendar.DAY_OF_MONTH).toFloat(),
                    min = rangedMin(color),
                    max = calendar.getActualMaximum(Calendar.DAY_OF_MONTH).toFloat(),
                    contentDescription = date
                )
                .setColor(color)
                .setTitle(day)
                .setText(date)
                .setMonochromaticImage(icon)
                .build()
            }
            ComplicationType.SHORT_TEXT -> {
                ShortTextComplicationData.Builder(text = date, contentDescription = date)
                    .setTitle(day)
                    .setMonochromaticImage(icon)
                    .build()
            }
            ComplicationType.LONG_TEXT -> {
                LongTextComplicationData.Builder(text = date, contentDescription = date)
                    .setTitle(day)
                    .setMonochromaticImage(icon)
                    .build()
            }
            else -> null
        }
    }
}
