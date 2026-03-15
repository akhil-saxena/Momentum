package com.momentum.app.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.components.MomentumBottomSheet
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.ProjectDefaults
import com.momentum.app.ui.theme.Spacing

/**
 * Bottom sheet picker for selecting a goal's icon and accent color.
 * Displays a grid of predefined colors and Feather icons from [ProjectDefaults].
 *
 * @param visible controls sheet visibility
 * @param onDismiss called when the sheet should close
 * @param selectedIcon currently selected icon name
 * @param selectedColor currently selected color hex string
 * @param onIconSelected called with the newly selected icon name
 * @param onColorSelected called with the newly selected color hex string
 */
@Composable
fun IconColorPicker(
    visible: Boolean,
    onDismiss: () -> Unit,
    selectedIcon: String,
    selectedColor: String,
    onIconSelected: (String) -> Unit,
    onColorSelected: (String) -> Unit,
) {
    MomentumBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xxl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text("Choose Color", style = MaterialTheme.typography.titleMedium)

            // Color grid — fixed rows, no scroll conflict
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ProjectDefaults.COLORS.take(6).forEach { colorHex ->
                    ColorCircle(colorHex, colorHex == selectedColor) { onColorSelected(colorHex) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ProjectDefaults.COLORS.drop(6).forEach { colorHex ->
                    ColorCircle(colorHex, colorHex == selectedColor) { onColorSelected(colorHex) }
                }
            }

            Text("Choose Icon", style = MaterialTheme.typography.titleMedium)

            // Icon grid — fixed rows, no scroll conflict
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ProjectDefaults.ICONS.take(6).forEach { iconName ->
                    IconCircle(iconName, iconName == selectedIcon) { onIconSelected(iconName) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ProjectDefaults.ICONS.drop(6).forEach { iconName ->
                    IconCircle(iconName, iconName == selectedIcon) { onIconSelected(iconName) }
                }
            }

            Spacer(Modifier.height(Spacing.lg))
        }
    }
}

@Composable
private fun ColorCircle(colorHex: String, isSelected: Boolean, onClick: () -> Unit) {
    val color = try { Color(android.graphics.Color.parseColor(colorHex)) } catch (_: Exception) { Color.Gray }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color)
            .then(if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
            .clickable(onClick = onClick),
    )
}

@Composable
private fun IconCircle(iconName: String, isSelected: Boolean, onClick: () -> Unit) {
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = FeatherIcon.resolve(iconName),
            contentDescription = iconName,
            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(IconSize.md),
        )
    }
}
