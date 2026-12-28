package com.momentum.app.widget

import android.content.Context
import androidx.core.content.ContextCompat
import com.momentum.app.R

/**
 * Colours a widget has to set in code. Everything else is a night-qualified colour resource
 * referenced from the widget layouts, which the launcher resolves again whenever the system
 * theme changes, even when the app is not running. Prefer that; a colour set from here is
 * fixed until the widget is next updated.
 */
object WidgetTheme {
    fun textSecondary(context: Context): Int = ContextCompat.getColor(context, R.color.widget_text_secondary)
}
