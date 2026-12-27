package com.sameerasw.essentials.complication

import android.app.PendingIntent
import android.content.Context
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.GoalProgressComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.SmallImage
import androidx.wear.watchface.complications.data.SmallImageComplicationData
import androidx.wear.watchface.complications.data.SmallImageType
import com.sameerasw.essentials.utils.MaterialYou

internal fun batteryComplicationData(
    context: Context,
    type: ComplicationType,
    level: Int,
    description: String,
    iconRes: Int,
    tapAction: PendingIntent
): ComplicationData {
    val levelSafe = level.coerceIn(0, 100)
    val textValue = if (level < 0) "--" else "$levelSafe%"
    val contentDescription = PlainComplicationText.Builder(description).build()
    val icon = Icon.createWithResource(context, iconRes)
    val monochromaticImage = MonochromaticImage.Builder(icon).build()

    return when (type) {
        ComplicationType.RANGED_VALUE -> {
            val color = MaterialYou.color(context)
            RangedValueComplicationData.Builder(
                value = levelSafe.toFloat(),
                min = rangedMin(color),
                max = 100f,
                contentDescription = contentDescription
            )
            .setColor(color)
            .setText(PlainComplicationText.Builder(textValue).build())
            .setMonochromaticImage(monochromaticImage)
            .setTapAction(tapAction)
            .build()
        }
        ComplicationType.GOAL_PROGRESS -> {
            GoalProgressComplicationData.Builder(
                value = levelSafe.toFloat(),
                targetValue = 100f,
                contentDescription = contentDescription
            )
            .setText(PlainComplicationText.Builder(textValue).build())
            .setMonochromaticImage(monochromaticImage)
            .setTapAction(tapAction)
            .build()
        }
        ComplicationType.SHORT_TEXT -> {
            ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(textValue).build(),
                contentDescription = contentDescription
            )
            .setMonochromaticImage(monochromaticImage)
            .setTapAction(tapAction)
            .build()
        }
        ComplicationType.SMALL_IMAGE -> {
            SmallImageComplicationData.Builder(
                smallImage = SmallImage.Builder(
                    image = icon,
                    type = SmallImageType.ICON
                ).build(),
                contentDescription = contentDescription
            )
            .setTapAction(tapAction)
            .build()
        }
        ComplicationType.MONOCHROMATIC_IMAGE -> {
            MonochromaticImageComplicationData.Builder(
                monochromaticImage = monochromaticImage,
                contentDescription = contentDescription
            )
            .setTapAction(tapAction)
            .build()
        }
        else -> {
            ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(textValue).build(),
                contentDescription = contentDescription
            )
            .setMonochromaticImage(monochromaticImage)
            .setTapAction(tapAction)
            .build()
        }
    }
}
