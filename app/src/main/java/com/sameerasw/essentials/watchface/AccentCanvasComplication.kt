package com.sameerasw.essentials.watchface

import android.app.PendingIntent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.wear.watchface.CanvasComplication
import androidx.wear.watchface.DrawMode
import androidx.wear.watchface.RenderParameters
import androidx.wear.watchface.WatchState
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.EmptyComplicationData
import androidx.wear.watchface.complications.data.GoalProgressComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.SmallImage
import androidx.wear.watchface.complications.data.SmallImageComplicationData
import androidx.wear.watchface.complications.data.WeightedElementsComplicationData
import androidx.wear.watchface.complications.rendering.CanvasComplicationDrawable
import androidx.wear.watchface.complications.rendering.ComplicationDrawable
import java.time.ZonedDateTime

class AccentCanvasComplication(
    drawable: ComplicationDrawable,
    watchState: WatchState,
    invalidateCallback: CanvasComplication.InvalidateCallback,
    private val accentColor: () -> Int,
    private val trackColor: () -> Int
) : CanvasComplicationDrawable(drawable, watchState, invalidateCallback) {

    private var progress: Float? = null
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val ringRect = RectF()

    override fun loadData(complicationData: ComplicationData, loadDrawablesAsynchronous: Boolean) {
        progress = complicationData.progressFraction()
        super.loadData(complicationData.withoutSourceColors(), loadDrawablesAsynchronous)
    }

    override fun render(
        canvas: Canvas,
        bounds: Rect,
        zonedDateTime: ZonedDateTime,
        renderParameters: RenderParameters,
        slotId: Int
    ) {
        super.render(canvas, bounds, zonedDateTime, renderParameters, slotId)
        val fraction = progress ?: return
        val isAmbient = renderParameters.drawMode == DrawMode.AMBIENT
        val strokeWidth = canvas.height * 0.015f
        val radius = minOf(bounds.width(), bounds.height()) / 2f - strokeWidth
        ringRect.set(
            bounds.exactCenterX() - radius,
            bounds.exactCenterY() - radius,
            bounds.exactCenterX() + radius,
            bounds.exactCenterY() + radius
        )
        ringPaint.strokeWidth = strokeWidth
        ringPaint.color = if (isAmbient) AMBIENT_TRACK_COLOR else trackColor()
        canvas.drawArc(ringRect, -90f, 360f, false, ringPaint)
        ringPaint.color = if (isAmbient) Color.WHITE else accentColor()
        canvas.drawArc(ringRect, -90f, 360f * fraction, false, ringPaint)
    }

    private fun ComplicationData.progressFraction(): Float? = when (this) {
        is RangedValueComplicationData -> if (max > min) ((value - min) / (max - min)).coerceIn(0f, 1f) else 0f
        is GoalProgressComplicationData -> if (targetValue > 0f) (value / targetValue).coerceIn(0f, 1f) else 0f
        else -> null
    }

    private fun ComplicationData.withoutSourceColors(): ComplicationData = when (this) {
        is RangedValueComplicationData -> withoutRing(
            text, title, monochromaticImage, smallImage, contentDescription, tapAction
        )
        is GoalProgressComplicationData -> withoutRing(
            text, title, monochromaticImage, smallImage, contentDescription, tapAction
        )
        is WeightedElementsComplicationData -> withAccentElements()
        else -> this
    }

    private fun ComplicationData.withoutRing(
        text: ComplicationText?,
        title: ComplicationText?,
        monochromaticImage: MonochromaticImage?,
        smallImage: SmallImage?,
        contentDescription: ComplicationText?,
        tapAction: PendingIntent?
    ): ComplicationData {
        val label = text ?: title
        return when {
            label != null -> {
                val builder = ShortTextComplicationData.Builder(label, contentDescription.orEmpty())
                    .setTapAction(tapAction)
                    .setValidTimeRange(validTimeRange)
                monochromaticImage?.let { builder.setMonochromaticImage(it) }
                smallImage?.let { builder.setSmallImage(it) }
                if (text != null) title?.let { builder.setTitle(it) }
                builder.build()
            }
            monochromaticImage != null ->
                MonochromaticImageComplicationData.Builder(monochromaticImage, contentDescription.orEmpty())
                    .setTapAction(tapAction)
                    .setValidTimeRange(validTimeRange)
                    .build()
            smallImage != null ->
                SmallImageComplicationData.Builder(smallImage, contentDescription.orEmpty())
                    .setTapAction(tapAction)
                    .setValidTimeRange(validTimeRange)
                    .build()
            else -> EmptyComplicationData()
        }
    }

    private fun WeightedElementsComplicationData.withAccentElements(): ComplicationData {
        val accentElements = elements.mapIndexed { index, element ->
            WeightedElementsComplicationData.Element(
                element.weight,
                if (index % 2 == 0) accentColor() else trackColor()
            )
        }
        val builder = WeightedElementsComplicationData.Builder(accentElements, contentDescription.orEmpty())
            .setElementBackgroundColor(elementBackgroundColor)
            .setTapAction(tapAction)
            .setValidTimeRange(validTimeRange)
        monochromaticImage?.let { builder.setMonochromaticImage(it) }
        smallImage?.let { builder.setSmallImage(it) }
        title?.let { builder.setTitle(it) }
        text?.let { builder.setText(it) }
        return builder.build()
    }

    private fun ComplicationText?.orEmpty(): ComplicationText =
        this ?: PlainComplicationText.Builder("").build()

    private companion object {
        const val AMBIENT_TRACK_COLOR = 0x66FFFFFF
    }
}
