package com.momentum.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * Brand and semantic color palette: a meadow in daylight. Leaf green leads, with sky blue,
 * sun yellow and berry pink as accents, navy ink for text, and cream paper for cards.
 */
object MomentumColors {
    val Leaf = Color(0xFF3F9160)
    val LeafBright = Color(0xFF8FD881)
    val LeafLight = Color(0xFFDFF2D2)
    val LeafDark = Color(0xFF1F5A37)
    val LeafContainerDark = Color(0xFF1F4A33)
    val Ink = Color(0xFF172E42)
    val Paper = Color(0xFFFFFEF8)
    /** Berry pink, the app's original accent; still the default color of a new goal. */
    val Rose = Color(0xFFFF7F93)

    val LightBackground = Color(0xFFEEF2E4)
    val LightSurface = Paper
    val LightOnSurface = Ink
    val LightOutline = Color(0xFFC2CDBB)
    val LightOutlineVariant = Color(0xFFDBE3D0)
    val LightSurfaceVariant = Color(0xFFE8EFDD)
    val DarkBackground = Color(0xFF0E1B24)
    val DarkSurface = Color(0xFF172A36)
    val DarkOnSurface = Color(0xFFEAF2EC)
    val DarkOutline = Color(0xFF3A5263)
    val DarkOutlineVariant = Color(0xFF26404F)
    val DarkSurfaceVariant = Color(0xFF213746)
    val Error = Color(0xFFDC403C)
    val Success = Color(0xFF3F9160)
}

/**
 * Soft color family, one per kind of thing, so a screen is not all one color.
 * Each is used as an icon tint with a faint tinted circle or tile behind it.
 */
object Hue {
    val Sun = Color(0xFFE99A2B)
    val Leaf = Color(0xFF3FA066)
    val Sky = Color(0xFF3D8FD9)
    val Grape = Color(0xFF7E5BD6)
    val Berry = Color(0xFFE8607A)
    val Teal = Color(0xFF1E9A8A)

    val Tasks = Sun
    val Habits = Leaf
    val Calendar = Sky
    val Journal = Grape
    val Notes = Teal
    val Goals = Berry

    /** Hex strings offered when the user picks a color for a habit. */
    val HABIT_COLORS = listOf("#3FA066", "#E99A2B", "#3D8FD9", "#7E5BD6", "#E8607A", "#1E9A8A", "#D9644A", "#B56FAF")
}

/** Material 3 light color scheme derived from [MomentumColors]. */
val LightColors = lightColorScheme(
    primary = MomentumColors.Leaf,
    onPrimary = Color.White,
    primaryContainer = MomentumColors.LeafLight,
    onPrimaryContainer = MomentumColors.LeafDark,
    secondary = Color(0xFF1E527C),
    // Neutral on purpose: selected segments and stock chips should not add another color.
    secondaryContainer = Color(0xFFE1E9D4),
    onSecondaryContainer = MomentumColors.Ink,
    tertiary = Hue.Sun,
    // Used by stock pickers (the AM/PM switch); kept in the sun family.
    tertiaryContainer = Color(0xFFFBE7C2),
    onTertiaryContainer = MomentumColors.Ink,
    background = MomentumColors.LightBackground,
    surface = MomentumColors.LightSurface,
    onBackground = MomentumColors.LightOnSurface,
    onSurface = MomentumColors.LightOnSurface,
    outline = MomentumColors.LightOutline,
    outlineVariant = MomentumColors.LightOutlineVariant,
    error = MomentumColors.Error,
    onError = Color.White,
    surfaceVariant = MomentumColors.LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF5B6B74),
    // The darker edge drawn under raised cards and buttons (see Modifier.raised).
    surfaceDim = Color(0xFFB9C7AA),
    surfaceContainerHighest = Color(0xFFE1E9D4),
    surfaceContainerHigh = MomentumColors.LightSurface,
    surfaceContainer = MomentumColors.LightSurface,
    surfaceContainerLow = MomentumColors.LightSurface,
)

/** Pure AMOLED black color scheme — secret unlock. */
val MidnightColors = darkColorScheme(
    primary = Color(0xFF9B8AFF),       // Soft purple accent
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF2D2250),
    onPrimaryContainer = Color(0xFFD4CCFF),
    secondary = Color(0xFF9B8AFF),
    background = Color.Black,
    surface = Color(0xFF141414),        // Visible lift from pure black
    onBackground = Color(0xFFEAEAEA),
    onSurface = Color(0xFFEAEAEA),
    outline = Color(0xFF2A2A2A),        // Visible card borders
    outlineVariant = Color(0xFF1E1E1E),
    error = Color(0xFFFF6B6B),
    onError = Color.Black,
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFAAAAAA),
    surfaceDim = Color.Black,
    surfaceContainerHighest = Color(0xFF222222),
)

/** Material 3 dark color scheme: the same meadow at night. */
val DarkColors = darkColorScheme(
    primary = MomentumColors.LeafBright,
    onPrimary = Color(0xFF0E2A18),
    primaryContainer = MomentumColors.LeafContainerDark,
    onPrimaryContainer = Color(0xFFCFF0C4),
    secondary = Color(0xFF89CFFF),
    secondaryContainer = Color(0xFF2A4352),
    onSecondaryContainer = MomentumColors.DarkOnSurface,
    tertiary = Color(0xFFFFD16B),
    tertiaryContainer = Color(0xFF4D3D17),
    onTertiaryContainer = Color(0xFFFFE9B8),
    background = MomentumColors.DarkBackground,
    surface = MomentumColors.DarkSurface,
    onBackground = MomentumColors.DarkOnSurface,
    onSurface = MomentumColors.DarkOnSurface,
    outline = MomentumColors.DarkOutline,
    outlineVariant = MomentumColors.DarkOutlineVariant,
    error = Color(0xFFFF8283),
    onError = Color(0xFF3A0C0C),
    surfaceVariant = MomentumColors.DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFA9B8BC),
    surfaceDim = Color(0xFF071118),
    surfaceContainerHighest = Color(0xFF2A4352),
    surfaceContainerHigh = MomentumColors.DarkSurface,
    surfaceContainer = MomentumColors.DarkSurface,
    surfaceContainerLow = MomentumColors.DarkSurface,
)

/**
 * Top-level app theme that applies the Momentum color scheme, typography, and status bar styling.
 *
 * @param themeMode One of "light", "dark", or "system" (follows device setting).
 */
@Composable
fun MomentumTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "dark", "midnight" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = when (themeMode) {
        "midnight" -> MidnightColors
        "dark" -> DarkColors
        "light" -> LightColors
        else -> if (isSystemInDarkTheme()) DarkColors else LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            // With three-button navigation the system otherwise lays a pale scrim behind
            // the buttons; the app draws its own background there instead.
            insetsController.isAppearanceLightNavigationBars = !darkTheme
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MomentumTypography,
        shapes = MomentumShapes,
        content = content,
    )
}

/** Shape scale so stock Material components (cards, dialogs, menus) match the app's corners. */
val MomentumShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.sm),
    small = RoundedCornerShape(Radius.md),
    medium = RoundedCornerShape(Radius.lg),
    large = RoundedCornerShape(Radius.lg),
    extraLarge = RoundedCornerShape(Radius.xxl),
)

/** Returns [SwitchColors] styled to the Momentum color palette. */
@Composable
fun momentumSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
)

/** Standardized spacing values (4dp increments) used for padding and gaps. */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp

    // Layout roles. Use these, not raw steps, so every screen lines up the same way.
    /** Left and right margin of every screen; titles, cards and fields all start here. */
    val screen = 20.dp
    /** Gap between cards or rows in a list. */
    val cardGap = 12.dp
    /** Gap between fields in a form or bottom sheet. */
    val field = 16.dp
    /** Left and right padding inside a bottom sheet. */
    val sheet = 24.dp
}

/** Default color and icon options presented when creating a new goal/project. */
object ProjectDefaults {
    val COLORS = listOf(
        "#E8607A", "#F08A6B", "#E99A2B", "#C9A227",
        "#3FA066", "#1E9A8A", "#3D8FD9", "#5C7FE0",
        "#7E5BD6", "#B56FAF", "#8A7868", "#6F8291",
    )
    val ICONS = listOf(
        "target", "book", "code", "briefcase",
        "activity", "award", "star", "zap",
        "heart", "globe", "music", "pen-tool",
    )
}
