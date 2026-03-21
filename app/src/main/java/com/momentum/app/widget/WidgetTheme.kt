package com.momentum.app.widget

import android.content.Context
import androidx.core.content.ContextCompat
import com.momentum.app.R

/**
 * Provides theme colors for RemoteViews widgets.
 * Uses night-qualified color resources so Android automatically switches
 * based on system dark mode — even when the app is not running.
 */
object WidgetTheme {
    fun backgroundColor(context: Context): Int = ContextCompat.getColor(context, R.color.widget_bg)
    fun textPrimary(context: Context): Int = ContextCompat.getColor(context, R.color.widget_text_primary)
    fun textSecondary(context: Context): Int = ContextCompat.getColor(context, R.color.widget_text_secondary)
    fun trackColor(context: Context): Int = ContextCompat.getColor(context, R.color.widget_track)
}
