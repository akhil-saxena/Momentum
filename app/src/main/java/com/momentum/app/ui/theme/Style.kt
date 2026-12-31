package com.momentum.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.momentum.app.util.TimeOfDay

/**
 * The app's corner shapes by role. Use these instead of building corner shapes inline, so
 * every card, control and field agrees.
 */
object Ui {
    val card: Shape get() = if (AppLook.classic) Classic.card else Meadow.card
    /** Buttons, pills, the bottom bar. */
    val control: Shape = RoundedCornerShape(100.dp)
    val chip: Shape = RoundedCornerShape(100.dp)
    /** Text fields, picker fields, day chips, tiles inside cards. */
    val field: Shape get() = if (AppLook.classic) Classic.field else Meadow.field
    /** Icon badges: a soft square, the app's signature shape for "what kind of thing is this". */
    val badge: Shape get() = if (AppLook.classic) CircleShape else Meadow.badge
    val small: Shape get() = if (AppLook.classic) Classic.small else Meadow.small
    /** Icon buttons and avatars. */
    val round: Shape = CircleShape
    /** Task and habit checkboxes. */
    val check: Shape = CircleShape

    private object Meadow {
        val card = RoundedCornerShape(24.dp)
        val field = RoundedCornerShape(16.dp)
        val badge = RoundedCornerShape(13.dp)
        val small = RoundedCornerShape(10.dp)
    }

    private object Classic {
        val card = RoundedCornerShape(16.dp)
        val field = RoundedCornerShape(12.dp)
        val small = RoundedCornerShape(8.dp)
    }

    /**
     * Space under the last item of a home tab's list. The classic look's add button floats over
     * the list's corner, so its lists scroll on until the last item is clear of it.
     */
    val listBottom: Dp get() = if (AppLook.classic) 88.dp else Spacing.lg
}

/**
 * Debug-only switch for checking the home landscape at each time of day. Set from the
 * `scene_time` launch extra in debug builds; release builds never change it.
 */
object DesignPreview {
    var sceneTime by mutableStateOf<TimeOfDay?>(null)

    /** Debug only: set off the header's celebration shortly after the home screen opens. */
    var celebrateOnOpen by mutableStateOf(false)

    /** Debug only: play the full-screen celebration the next time a goal's page opens. */
    var celebrateOnGoal by mutableStateOf(false)
}

/**
 * Parses a stored hex color such as "#3FA066"; null when it is missing or malformed. In the
 * classic look it comes back as the pastel that stands for it.
 */
fun parseHexColor(hex: String?): androidx.compose.ui.graphics.Color? = try {
    hex?.let { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(if (AppLook.classic) ClassicPalette.shown(it) else it)) }
} catch (_: IllegalArgumentException) {
    null
}
