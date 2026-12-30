package com.momentum.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.momentum.app.util.TimeOfDay

/**
 * The app's corner shapes by role. Use these instead of building corner shapes inline, so
 * every card, control and field agrees.
 */
object Ui {
    val card: Shape = RoundedCornerShape(24.dp)
    /** Buttons, pills, the bottom bar. */
    val control: Shape = RoundedCornerShape(100.dp)
    val chip: Shape = RoundedCornerShape(100.dp)
    /** Text fields, picker fields, day chips, tiles inside cards. */
    val field: Shape = RoundedCornerShape(16.dp)
    /** Icon badges: a soft square, the app's signature shape for "what kind of thing is this". */
    val badge: Shape = RoundedCornerShape(13.dp)
    val small: Shape = RoundedCornerShape(10.dp)
    /** Icon buttons and avatars. */
    val round: Shape = CircleShape
    /** Task and habit checkboxes. */
    val check: Shape = CircleShape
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

/** Parses a stored hex color such as "#3FA066"; null when it is missing or malformed. */
fun parseHexColor(hex: String?): androidx.compose.ui.graphics.Color? = try {
    hex?.let { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(it)) }
} catch (_: IllegalArgumentException) {
    null
}
