package com.momentum.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat

/** Pictures shown in notifications. */
object NotificationArt {
    /**
     * A round badge in [color] with a white icon in the middle, used as a notification's large
     * icon so a reminder shows the habit's or task's own icon and colour.
     */
    fun badge(context: Context, @DrawableRes icon: Int, @ColorInt color: Int): Bitmap {
        val size = (48 * context.resources.displayMetrics.density).toInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        ContextCompat.getDrawable(context, icon)?.mutate()?.apply {
            val inset = (size * 0.24f).toInt()
            setBounds(inset, inset, size - inset, size - inset)
            colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN)
            draw(canvas)
        }
        return bitmap
    }

    /** Parses a stored "#RRGGBB" colour, falling back to [fallback] if it is malformed. */
    @ColorInt
    fun parseColor(hex: String?, @ColorInt fallback: Int): Int =
        runCatching { android.graphics.Color.parseColor(hex) }.getOrDefault(fallback)
}
