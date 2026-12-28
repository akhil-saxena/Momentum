package com.momentum.app.widget

import android.content.Context
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.IdRes
import androidx.core.content.ContextCompat
import com.momentum.app.R

/**
 * Colours and small pieces the list widgets share.
 *
 * Wherever possible a widget's colours are night-qualified resources referenced from its
 * layout, which the launcher resolves again when the system theme changes, even if the app is
 * not running. The helpers here cover the colours that depend on data.
 */
object WidgetTheme {
    /**
     * Sets a text colour from a resource. On Android 12 and later the launcher resolves the
     * resource itself, so it follows the theme; before that it is fixed until the next update.
     * List rows are recycled, so call this for both states of a row, never just one.
     */
    fun setTextColor(views: RemoteViews, context: Context, @IdRes id: Int, @ColorRes color: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) views.setColor(id, "setTextColor", color)
        else views.setTextColor(id, ContextCompat.getColor(context, color))
    }

    /**
     * Draws a row's check: an open ring, a ring with a running count in it, or a filled circle
     * with a tick.
     *
     * @param count Shown inside an open ring when not null (a counted habit in progress).
     */
    fun setCheck(views: RemoteViews, @IdRes bg: Int, @IdRes countView: Int, @IdRes tick: Int, done: Boolean, count: Int? = null) {
        views.setImageViewResource(bg, if (done) R.drawable.widget_checkbox_checked else R.drawable.widget_checkbox_unchecked)
        views.setViewVisibility(tick, if (done) View.VISIBLE else View.GONE)
        views.setTextViewText(countView, if (!done && count != null) count.toString() else "")
    }
}
