package com.momentum.app.widget

import com.momentum.app.R

/**
 * Drawable resources for goal icons in home-screen widgets.
 *
 * Widgets are drawn by the launcher from layout resources, so they cannot use the app's
 * Compose icons ([com.momentum.app.ui.theme.AppIcons]). These are the same Material
 * Rounded icons as vector drawables, keyed by the icon name stored on the goal.
 */
object WidgetIcons {
    private val icons = mapOf(
        "target" to R.drawable.ic_goal_flag,
        "book" to R.drawable.ic_goal_menu_book,
        "book-open" to R.drawable.ic_goal_auto_stories,
        "code" to R.drawable.ic_goal_code,
        "briefcase" to R.drawable.ic_goal_work,
        "activity" to R.drawable.ic_goal_directions_run,
        "award" to R.drawable.ic_goal_emoji_events,
        "star" to R.drawable.ic_goal_star,
        "zap" to R.drawable.ic_goal_bolt,
        "heart" to R.drawable.ic_goal_favorite,
        "globe" to R.drawable.ic_goal_public,
        "music" to R.drawable.ic_goal_music_note,
        "pen-tool" to R.drawable.ic_goal_brush,
        "edit-3" to R.drawable.ic_goal_edit,
        "sun" to R.drawable.ic_goal_wb_sunny,
    )

    /** Returns the drawable for a goal icon name, or the target icon if the name is unknown. */
    fun resFor(name: String?): Int = icons[name] ?: R.drawable.ic_goal_flag
}
