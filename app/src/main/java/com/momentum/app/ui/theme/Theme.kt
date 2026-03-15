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

@Composable
fun MomentumTheme(
    themeMode: String = "system",
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColors else LightColors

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun momentumTopAppBarColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.background,
    scrolledContainerColor = MaterialTheme.colorScheme.background,
)

@Composable
fun momentumSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
)

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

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
