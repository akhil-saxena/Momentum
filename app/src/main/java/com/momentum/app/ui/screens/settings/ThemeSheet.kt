package com.momentum.app.ui.screens.settings

import com.momentum.app.ui.components.LookPreview
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.ThemeMode
import com.momentum.app.ui.theme.accentFill

/** A family of themes that share a look, and the ways it comes. */
internal enum class ThemeFamily(
    val label: String,
    val detail: String,
    /** As [detail], short enough to stand under a picture. */
    val line: String,
    val shades: List<Pair<String, String>>,
) {
    MEADOW(
        "Meadow", "Soft cards under a painted sky", "A painted sky",
        listOf(ThemeMode.SYSTEM to "Auto", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark"),
    ),
    ROSE(
        "Rose", "The original look, with a touch of pink", "The original",
        listOf(ThemeMode.ROSE_SYSTEM to "Auto", ThemeMode.ROSE to "Light", ThemeMode.ROSE_DARK to "Dark"),
    ),
}

/** A theme's name where there is no preview beside it, such as "Rose, dark". */
internal fun themeName(mode: String): String {
    ThemeFamily.entries.forEach { family ->
        family.shades.firstOrNull { it.first == mode }?.let { return "${family.label}, ${it.second.lowercase()}" }
    }
    // A theme from a newer version, which this one draws as its default.
    return themeName(ThemeMode.SYSTEM)
}

/**
 * Every theme as a small picture of the home screen in it. Choosing one changes the app at once
 * and leaves the sheet open, so they can be tried one after another.
 */
@Composable
internal fun ThemeSheet(
    visible: Boolean,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet)
                .selectableGroup(),
        ) {
            Text("Theme", style = MaterialTheme.typography.headlineSmall)
            ThemeFamily.entries.forEach { family ->
                Spacer(Modifier.height(Spacing.lg))
                Text(family.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    family.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.md))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    family.shades.forEach { (mode, shade) ->
                        ThemeTile(
                            mode = mode, label = shade, family = family.label,
                            isSelected = mode == selected,
                            onClick = { onSelect(mode) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.lg))
            Text(
                "Auto follows your phone's light and dark.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ThemeTile(
    mode: String,
    label: String,
    family: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                role = Role.RadioButton, onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = "$family, $label"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ThemePicture(mode, isSelected)
        Spacer(Modifier.height(Spacing.xs))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** The home screen in the theme [mode], with a ring around the one in use. */
@Composable
private fun ThemePicture(mode: String, isSelected: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val outer = RoundedCornerShape(16.dp)
    val inner = RoundedCornerShape(12.dp)
    // The ring stands clear of the picture, so it reads on light and dark ones alike.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, if (isSelected) scheme.accentFill else Color.Transparent, outer)
            .padding(4.dp)
            .aspectRatio(PICTURE_RATIO)
            .clip(inner)
            .border(1.dp, scheme.outline.copy(alpha = 0.6f), inner),
    ) {
        LookPreview(mode, Modifier.fillMaxSize())
    }
}

/** Width over height of a [ThemePicture]. */
private const val PICTURE_RATIO = 0.66f
