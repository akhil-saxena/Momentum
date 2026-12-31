package com.momentum.app.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * How the app is drawn, beyond its colours: shapes, type, icons and the layout of a few screens.
 */
enum class Look {
    /** The meadow: soft raised cards, rounded icons, Plus Jakarta Sans, a floating dock. */
    MEADOW,

    /** The first Momentum: flat cards, thin line icons, the phone's own font, pastel colours. */
    CLASSIC,
}

/**
 * The look in use. It is one value for the whole process, held as snapshot state, so icons,
 * shapes and colours can be looked up from plain functions and still redraw when it changes.
 * Only [MomentumTheme] sets it.
 */
object AppLook {
    var current by mutableStateOf(Look.MEADOW)
        internal set

    val classic: Boolean get() = current == Look.CLASSIC
}

/** The values the theme setting can hold. */
object ThemeMode {
    const val KEY = "theme_mode"
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"
    const val ROSE = "rose"
    const val ROSE_DARK = "rose_dark"

    /** Rose or Rose dark, as the phone is set; the counterpart of [SYSTEM]. */
    const val ROSE_SYSTEM = "rose_system"

    /**
     * The theme a stored setting stands for. Midnight, a true-black theme of earlier versions,
     * is gone; its place is taken by the ordinary dark one.
     */
    fun of(stored: String?): String = when (stored) {
        null -> SYSTEM
        "midnight" -> DARK
        else -> stored
    }

    fun lookOf(mode: String): Look = when (mode) {
        ROSE, ROSE_DARK, ROSE_SYSTEM -> Look.CLASSIC
        else -> Look.MEADOW
    }

    /** Whether [mode] is dark, given what the phone is set to. */
    fun isDark(mode: String, systemDark: Boolean): Boolean = when (mode) {
        DARK, ROSE_DARK -> true
        LIGHT, ROSE -> false
        else -> systemDark
    }

    /** The colours of [mode], given what the phone is set to. */
    fun colorsOf(mode: String, systemDark: Boolean): ColorScheme {
        val dark = isDark(mode, systemDark)
        return when {
            lookOf(mode) == Look.CLASSIC -> if (dark) RoseDarkColors else RoseColors
            else -> if (dark) DarkColors else LightColors
        }
    }

    private const val PREFS = "theme"

    /**
     * The theme as last used. A copy of the setting that can be read without waiting for the
     * database, so a window opens in the right theme instead of changing into it.
     */
    fun saved(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null).let(::of)

    fun remember(context: Context, mode: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY, null) != mode) prefs.edit().putString(KEY, mode).apply()
    }
}

/**
 * The first Momentum's pastels, and how today's colours are shown in them.
 *
 * What a goal or habit stores never changes: only how it is drawn does, so switching themes
 * back and forth loses nothing. Colours that are not in the table, such as those of goals
 * made in the first version, are already the pastels and are drawn as they are.
 */
object ClassicPalette {
    private val shownAs = mapOf(
        "#E8607A" to "#E88D9B", // berry: the original rose
        "#F08A6B" to "#F2A48D", // peach
        "#E99A2B" to "#FFB347", // amber
        "#C9A227" to "#D4A843", // gold
        "#3FA066" to "#8FCB8F", // leaf
        "#1E9A8A" to "#8FBFB3", // teal
        "#3D8FD9" to "#89CFF0", // sky
        "#5C7FE0" to "#A3B5E6", // periwinkle
        "#7E5BD6" to "#B8A9C9", // lilac
        "#B56FAF" to "#CB99C9", // orchid
        "#8A7868" to "#B09C8A", // sand
        "#6F8291" to "#AEC6CF", // mist
        "#D9644A" to "#E06B63", // coral
    )

    /** The hex to draw for a stored [hex]. */
    fun shown(hex: String): String = shownAs[hex.uppercase()] ?: hex
}

private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return if (la > lb) la / lb else lb / la
}

/**
 * [color] made dark or light enough to read as text or a thin icon on [background], keeping
 * its hue. Pastels are pretty as bars and dots and far too faint as letters.
 */
fun readableOn(color: Color, background: Color, ratio: Float = 4.6f): Color {
    if (contrast(color, background) >= ratio) return color
    val hsl = FloatArray(3)
    rgbToHsl(color, hsl)
    val darken = background.luminance() > 0.4f
    // A darkened pastel turns to mud unless it gains a little strength on the way.
    val saturation = if (hsl[1] < 0.08f) hsl[1] else (hsl[1] * 1.05f).coerceIn(0.28f, 0.72f)
    var light = hsl[2]
    var result = color
    repeat(60) {
        light = (if (darken) light - 0.015f else light + 0.015f).coerceIn(0f, 1f)
        result = Color.hsl(hsl[0], saturation, light)
        if (contrast(result, background) >= ratio) return result
    }
    return result
}

private fun rgbToHsl(color: Color, out: FloatArray) {
    val r = color.red; val g = color.green; val b = color.blue
    val max = maxOf(r, g, b); val min = minOf(r, g, b)
    val delta = max - min
    val light = (max + min) / 2f
    var hue = 0f
    var saturation = 0f
    if (delta > 0.0001f) {
        saturation = delta / (1f - kotlin.math.abs(2f * light - 1f)).coerceAtLeast(0.0001f)
        hue = when (max) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }
        if (hue < 0f) hue += 360f
    }
    out[0] = hue.coerceIn(0f, 360f); out[1] = saturation.coerceIn(0f, 1f); out[2] = light
}

private val ClassicInk = Color(0xFF1A1A1A)

/** What to write on top of [color]: dark ink on a pastel, white on anything deeper. */
fun inkOn(color: Color): Color =
    if (contrast(ClassicInk, color) >= contrast(Color.White, color)) ClassicInk else Color.White

/**
 * This colour as text or a thin icon on a card. The meadow's colours are strong enough as
 * they are; the classic look's pastels are deepened (or, on a dark card, lifted) to be read.
 */
val Color.asInk: Color
    @Composable get() = if (AppLook.classic) readableOn(this, MaterialTheme.colorScheme.surface) else this

/** What to write on a control filled with this colour. */
val Color.content: Color
    @Composable get() = if (AppLook.classic) inkOn(this) else MaterialTheme.colorScheme.onPrimary

/** As [content], for the places where the meadow writes in white whatever the theme. */
val Color.contentOrWhite: Color get() = if (AppLook.classic) inkOn(this) else Color.White

/**
 * The accent as a fill: buttons, switches, ticks. In the classic look on white that is the
 * original rose, while `primary` is the deeper rose that can be read as text.
 */
val ColorScheme.accentFill: Color
    get() = if (AppLook.classic && surface.luminance() > 0.5f) ClassicColors.Rose else primary

/** What to write on [accentFill]. */
val ColorScheme.onAccentFill: Color
    get() = if (AppLook.classic) ClassicInk else onPrimary

/** The ring of an open checkbox. */
val ColorScheme.checkRing: Color
    get() = when {
        !AppLook.classic -> primary.copy(alpha = 0.55f)
        surface.luminance() > 0.5f -> ClassicColors.Ring
        else -> ClassicColors.RingDark
    }

/** What sits behind the end of a progress bar. */
val ColorScheme.barTrack: Color
    get() = if (AppLook.classic) surfaceContainerHighest else outlineVariant
