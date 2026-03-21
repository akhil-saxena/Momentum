package com.momentum.app.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color

/**
 * Provides theme colors for RemoteViews widgets based on system dark mode.
 */
object WidgetTheme {
    fun isDark(context: Context): Boolean {
        // Use applicationContext to get fresh configuration (receiver context may be stale)
        val freshContext = context.applicationContext.createConfigurationContext(
            android.content.res.Resources.getSystem().configuration
        )
        val uiMode = freshContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return uiMode == Configuration.UI_MODE_NIGHT_YES
    }

    fun backgroundColor(context: Context): Int =
        if (isDark(context)) Color.parseColor("#1A1A1F") else Color.WHITE

    fun textPrimary(context: Context): Int =
        if (isDark(context)) Color.parseColor("#F0F0F0") else Color.parseColor("#1A1A1A")

    fun textSecondary(context: Context): Int =
        if (isDark(context)) Color.parseColor("#B0B0B0") else Color.parseColor("#6B6B6B")

    fun trackColor(context: Context): Int =
        if (isDark(context)) Color.parseColor("#2C2C35") else Color.parseColor("#E8E4E0")
}
