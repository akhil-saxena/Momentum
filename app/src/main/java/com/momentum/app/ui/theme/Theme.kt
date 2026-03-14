package com.momentum.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Rose accent matching the React Native app
val Rose = Color(0xFFE88D9B)
val RoseLight = Color(0xFFFDE8EC)
val RoseDark = Color(0xFFE8567A)

private val LightColors = lightColorScheme(
    primary = Rose,
    onPrimary = Color.White,
    primaryContainer = RoseLight,
    background = Color(0xFFFAFAF8),
    surface = Color.White,
    onBackground = Color(0xFF1A1A1A),
    onSurface = Color(0xFF1A1A1A),
    outline = Color(0xFFE8E4E0),
    outlineVariant = Color(0xFFF2EFEC),
    error = Color(0xFFE05252),
)

private val DarkColors = darkColorScheme(
    primary = Rose,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3A1520),
    background = Color(0xFF0D0D0F),
    surface = Color(0xFF1A1A1F),
    onBackground = Color(0xFFF0F0F0),
    onSurface = Color(0xFFF0F0F0),
    outline = Color(0xFF2C2C35),
    outlineVariant = Color(0xFF1F1F28),
    error = Color(0xFFE05252),
)

@Composable
fun MomentumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
