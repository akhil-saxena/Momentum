package com.momentum.app.ui.screens.notes

import androidx.compose.ui.graphics.Color
import com.momentum.app.ui.theme.Hue

/** The colours a note can be given, to tell notes apart at a glance and to filter by. */
enum class NoteColor(val label: String, private val hue: () -> Color) {
    YELLOW("Yellow", { Hue.Sun }),
    GREEN("Green", { Hue.Leaf }),
    BLUE("Blue", { Hue.Sky }),
    PURPLE("Purple", { Hue.Grape }),
    PINK("Pink", { Hue.Berry });

    val color: Color get() = hue()

    companion object {
        /** The colour stored under [name], or null for a plain note or a name from a newer version. */
        fun of(name: String?): NoteColor? = entries.firstOrNull { it.name == name }
    }
}
