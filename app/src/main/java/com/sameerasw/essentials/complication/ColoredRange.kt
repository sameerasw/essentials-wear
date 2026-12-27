package com.sameerasw.essentials.complication

import androidx.wear.watchface.complications.data.ColorRamp
import androidx.wear.watchface.complications.data.RangedValueComplicationData

// The Essentials watchface reads a negative min as "use the ramp color"
internal fun rangedMin(color: Int?): Float = if (color != null) -1f else 0f

internal fun RangedValueComplicationData.Builder.setColor(color: Int?): RangedValueComplicationData.Builder =
    if (color != null) setColorRamp(ColorRamp(intArrayOf(color), interpolated = false)) else this
