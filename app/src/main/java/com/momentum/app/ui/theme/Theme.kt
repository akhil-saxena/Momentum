package com.momentum.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** Brand and semantic color palette used to build the light and dark color schemes. */
object MomentumColors {
    val Rose = Color(0xFFE88D9B)
    val RoseBright = Color(0xFFF2A0AD)
    val RoseLight = Color(0xFFFDE8EC)
    val RoseDark = Color(0xFFE8567A)
    val LightBackground = Color(0xFFFAFAF8)
    val LightSurface = Color(0xFFFFFFFF)
    val LightOnSurface = Color(0xFF1A1A1A)
    val LightOutline = Color(0xFFE8E4E0)
    val LightOutlineVariant = Color(0xFFF2EFEC)
    val DarkBackground = Color(0xFF0D0D0F)
    val DarkSurface = Color(0xFF1A1A1F)
    val DarkOnSurface = Color(0xFFF0F0F0)
    val DarkOutline = Color(0xFF2C2C35)
    val DarkOutlineVariant = Color(0xFF1F1F28)
    val Error = Color(0xFFE05252)
    val Success = Color(0xFF4CAF50)
    val SuccessBright = Color(0xFF66BB6A)
    val TextTertiary = Color(0xFFA3A3A3)
}

/** Material 3 light color scheme derived from [MomentumColors]. */
val LightColors = lightColorScheme(
    primary = MomentumColors.Rose,
    onPrimary = Color.White,
    primaryContainer = MomentumColors.RoseLight,
    onPrimaryContainer = MomentumColors.RoseDark,
    secondary = MomentumColors.Rose,
    background = MomentumColors.LightBackground,
    surface = MomentumColors.LightSurface,
    onBackground = MomentumColors.LightOnSurface,
    onSurface = MomentumColors.LightOnSurface,
    outline = MomentumColors.LightOutline,
    outlineVariant = MomentumColors.LightOutlineVariant,
    error = MomentumColors.Error,
    onError = Color.White,
    surfaceVariant = MomentumColors.LightOutlineVariant,
    onSurfaceVariant = Color(0xFF6B6B6B),
    surfaceContainerHighest = Color(0xFFE8E4E0),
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
    surfaceContainerHighest = Color(0xFF222222),
)

/** Material 3 dark color scheme derived from [MomentumColors]. */
val DarkColors = darkColorScheme(
    primary = MomentumColors.RoseBright,
    onPrimary = Color.White,
    primaryContainer = MomentumColors.RoseDark,
    onPrimaryContainer = MomentumColors.RoseLight,
    secondary = MomentumColors.RoseBright,
    background = MomentumColors.DarkBackground,
    surface = MomentumColors.DarkSurface,
    onBackground = MomentumColors.DarkOnSurface,
    onSurface = MomentumColors.DarkOnSurface,
    outline = MomentumColors.DarkOutline,
    outlineVariant = MomentumColors.DarkOutlineVariant,
    error = MomentumColors.Error,
    onError = Color.White,
    surfaceVariant = MomentumColors.DarkOutlineVariant,
    onSurfaceVariant = Color(0xFFB0B0B0),
    surfaceContainerHighest = Color(0xFF2C2C35),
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
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MomentumTypography,
        content = content,
    )
}

/** Returns [TopAppBarColors] that match the app background with no scroll tint change. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun momentumTopAppBarColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.background,
    scrolledContainerColor = MaterialTheme.colorScheme.background,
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
}

/** Default color and icon options presented when creating a new goal/project. */
object ProjectDefaults {
    val COLORS = listOf(
        "#E88D9B", "#F0A8B8", "#B8A9C9", "#89CFF0",
        "#77DD77", "#FFB347", "#E06B63", "#AEC6CF",
        "#8B9A8B", "#D4A843", "#CB99C9", "#836953",
    )
    val ICONS = listOf(
        "target", "book", "code", "briefcase",
        "activity", "award", "star", "zap",
        "heart", "globe", "music", "pen-tool",
    )
}
