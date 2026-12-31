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
import androidx.compose.ui.platform.LocalContext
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
    // Looked up each time, not held: the classic look draws each in its own pastel.
    val Sun get() = pick(0xFFE99A2B, 0xFFFFB347)
    val Leaf get() = pick(0xFF3FA066, 0xFF8FCB8F)
    val Sky get() = pick(0xFF3D8FD9, 0xFF89CFF0)
    val Grape get() = pick(0xFF7E5BD6, 0xFFB8A9C9)
    val Berry get() = pick(0xFFE8607A, 0xFFE88D9B)
    val Teal get() = pick(0xFF1E9A8A, 0xFF8FBFB3)
    val Coral get() = pick(0xFFD9644A, 0xFFE06B63)
    val Slate get() = pick(0xFF8A9AA6, 0xFFB4BCC4)

    val Tasks get() = Sun
    val Habits get() = Leaf
    val Calendar get() = Sky
    val Journal get() = Grape
    val Notes get() = Teal
    val Goals get() = Berry

    private fun pick(meadow: Long, classic: Long) = Color(if (AppLook.classic) classic else meadow)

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

/** The colours Momentum first shipped with. */
object ClassicColors {
    /** The original rose: fills, bars and dots. Too light to be text on white. */
    val Rose = Color(0xFFE88D9B)
    /** The same rose, deep enough to read on white and on its own tint. */
    val RoseInk = Color(0xFFB3345A)
    val RoseLight = Color(0xFFF2A0AD)
    val Ring = Color(0xFFCFC9C4)
    val RingDark = Color(0xFF55555F)
}

/** White and pink: the app's first theme. */
val RoseColors = lightColorScheme(
    primary = ClassicColors.RoseInk,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFDE8EC),
    onPrimaryContainer = Color(0xFFA82D52),
    secondary = Color(0xFF705C93),
    secondaryContainer = Color(0xFFFDE8EC),
    onSecondaryContainer = Color(0xFF1A1A1A),
    tertiary = Color(0xFF705C93),
    tertiaryContainer = Color(0xFFFDE8EC),
    onTertiaryContainer = Color(0xFFA82D52),
    background = Color(0xFFFAFAF8),
    surface = Color.White,
    surfaceTint = Color.White,
    onBackground = Color(0xFF1A1A1A),
    onSurface = Color(0xFF1A1A1A),
    outline = Color(0xFFE0DBD6),
    outlineVariant = Color(0xFFEFEBE8),
    error = Color(0xFFC23A34),
    onError = Color.White,
    surfaceVariant = Color(0xFFF5F2F0),
    onSurfaceVariant = Color(0xFF686868),
    surfaceDim = Color(0xFFE8E4E0),
    surfaceContainerHighest = Color(0xFFF2EFEC),
    surfaceContainerHigh = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    inverseSurface = Color(0xFF2A2A2C),
    inverseOnSurface = Color(0xFFF5F5F5),
    inversePrimary = ClassicColors.RoseLight,
)

/** Black and pink: the first theme's dark side. */
val RoseDarkColors = darkColorScheme(
    primary = ClassicColors.RoseLight,
    onPrimary = Color(0xFF1A1A1A),
    primaryContainer = Color(0xFF3B1E28),
    onPrimaryContainer = ClassicColors.RoseLight,
    secondary = Color(0xFFCBBFDA),
    secondaryContainer = Color(0xFF3B1E28),
    onSecondaryContainer = Color(0xFFF0F0F0),
    tertiary = Color(0xFFCBBFDA),
    tertiaryContainer = Color(0xFF3B1E28),
    onTertiaryContainer = ClassicColors.RoseLight,
    background = Color(0xFF0D0D0F),
    surface = Color(0xFF1A1A1F),
    surfaceTint = Color(0xFF1A1A1F),
    onBackground = Color(0xFFF0F0F0),
    onSurface = Color(0xFFF0F0F0),
    outline = Color(0xFF34343E),
    outlineVariant = Color(0xFF25252C),
    error = Color(0xFFFF8A85),
    onError = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFF24242B),
    onSurfaceVariant = Color(0xFFB0B0B0),
    surfaceDim = Color(0xFF0D0D0F),
    surfaceContainerHighest = Color(0xFF2A2A32),
    surfaceContainerHigh = Color(0xFF1A1A1F),
    surfaceContainer = Color(0xFF1A1A1F),
    surfaceContainerLow = Color(0xFF1A1A1F),
    inverseSurface = Color(0xFFF0F0F0),
    inverseOnSurface = Color(0xFF1A1A1A),
    inversePrimary = ClassicColors.RoseInk,
)

/**
 * Top-level app theme that applies the Momentum color scheme, typography, and status bar styling.
 *
 * @param themeMode One of the values in [ThemeMode]; by default the one the app last used, for
 *   the small windows that widgets open.
 */
@Composable
fun MomentumTheme(
    themeMode: String = ThemeMode.saved(LocalContext.current),
    content: @Composable () -> Unit,
) {
    val darkTheme = ThemeMode.isDark(themeMode, isSystemInDarkTheme())
    val look = ThemeMode.lookOf(themeMode)
    // Set before anything below reads it, so the first frame is already drawn in it.
    if (AppLook.current != look) AppLook.current = look
    val colorScheme = ThemeMode.colorsOf(themeMode, isSystemInDarkTheme())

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
        typography = if (look == Look.CLASSIC) ClassicTypography else MomentumTypography,
        shapes = if (look == Look.CLASSIC) ClassicShapes else MomentumShapes,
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

/** The classic look's tighter corners, for the same stock components. */
val ClassicShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/** Returns [SwitchColors] styled to the Momentum color palette. */
@Composable
fun momentumSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = if (AppLook.classic) Color.White else MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.accentFill,
    uncheckedThumbColor = if (AppLook.classic) MaterialTheme.colorScheme.checkRing else MaterialTheme.colorScheme.outline,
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
    val cardGap get() = if (AppLook.classic) 8.dp else 12.dp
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
