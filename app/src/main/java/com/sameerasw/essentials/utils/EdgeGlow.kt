package com.sameerasw.essentials.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.pow
import kotlin.random.Random

object EdgeGlow {
    const val PREF_SHAPE = "watchface_glow_shape"
    const val PREF_STYLE = "watchface_glow_style"
    const val STYLE_IMAGE = "IMAGE"
    private const val STYLE_TINT = "TINT"
    const val PREF_DYNAMIC_COLOR = "watchface_glow_dynamic_color"
    const val SHAPE_CIRCLE = "CIRCLE"
    private const val SHAPE_SQUIRCLE = "SQUIRCLE"
    private const val SIZE = 225
    private const val DEFAULT_COLOR = 0xFFB39DDB.toInt()

    fun shape(context: Context): String {
        val prefs = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)
        if (prefs.getString(PREF_STYLE, STYLE_IMAGE) == STYLE_TINT) return STYLE_TINT
        return prefs.getString(PREF_SHAPE, null) ?: SHAPE_CIRCLE
    }

    fun color(context: Context, eventColor: Int?): Int {
        val color = eventColor?.takeIf { isDynamic(context) }
            ?: MaterialYou.color(context)
            ?: ThemeUtil.getThemeColor(context)
            ?: DEFAULT_COLOR
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[2] = hsl[2].coerceIn(0.5f, 0.7f)
        return ColorUtils.HSLToColor(hsl)
    }

    fun textColor(context: Context, eventColor: Int?): Int? {
        if (eventColor == null || !isDynamic(context)) return null
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(eventColor, hsl)
        hsl[2] = hsl[2].coerceAtLeast(0.75f)
        return ColorUtils.HSLToColor(hsl)
    }

    private fun isDynamic(context: Context): Boolean =
        context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE).getBoolean(PREF_DYNAMIC_COLOR, true)

    fun render(color: Int, strength: Float, shape: String): Bitmap {
        if (shape == STYLE_TINT) return renderTint(color, strength)
        val pixels = IntArray(SIZE * SIZE) { Color.BLACK }
        if (strength > 0f) {
            val exponent = if (shape == SHAPE_SQUIRCLE) 4f else 2f
            val innerEdge = 0.8f - 0.52f * strength
            val peak = 0.26f + 0.22f * strength
            val red = Color.red(color)
            val green = Color.green(color)
            val blue = Color.blue(color)
            // Dithering keeps the dark end of the glow from banding
            val random = Random(0)
            for (row in 0 until SIZE) {
                val y = (row + 0.5f) / SIZE * 2f - 1f
                val fade = smoothStep(-0.6f, 1f, -y) * peak
                if (fade <= 0f) break
                for (column in 0 until SIZE) {
                    val x = (column + 0.5f) / SIZE * 2f - 1f
                    val distance = (abs(x).pow(exponent) + abs(y).pow(exponent)).pow(1f / exponent)
                    val alpha = smoothStep(innerEdge, 1.1f, distance) * fade
                    if (alpha <= 0f) continue
                    val noise = random.nextFloat()
                    pixels[row * SIZE + column] = Color.rgb(
                        (red * alpha + noise).toInt().coerceAtMost(255),
                        (green * alpha + noise).toInt().coerceAtMost(255),
                        (blue * alpha + noise).toInt().coerceAtMost(255),
                    )
                }
            }
        }
        return Bitmap.createBitmap(pixels, SIZE, SIZE, Bitmap.Config.ARGB_8888)
    }

    private fun renderTint(color: Int, strength: Float): Bitmap {
        val pixels = IntArray(SIZE * SIZE) { Color.BLACK }
        if (strength > 0f) {
            val top = 0.1f + 0.44f * strength
            val middle = 0.05f + 0.23f * strength
            val height = SIZE * (0.35f + 0.5f * strength)
            val random = Random(0)
            for (row in 0 until height.toInt()) {
                val position = row / height
                val alpha = if (position < 0.4f) {
                    top + (middle - top) * position / 0.4f
                } else {
                    middle * (1f - position) / 0.6f
                }
                for (column in 0 until SIZE) {
                    val noise = random.nextFloat()
                    pixels[row * SIZE + column] = Color.rgb(
                        (Color.red(color) * alpha + noise).toInt(),
                        (Color.green(color) * alpha + noise).toInt(),
                        (Color.blue(color) * alpha + noise).toInt(),
                    )
                }
            }
        }
        return Bitmap.createBitmap(pixels, SIZE, SIZE, Bitmap.Config.ARGB_8888)
    }

    private fun smoothStep(start: Float, end: Float, value: Float): Float {
        val t = ((value - start) / (end - start)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
