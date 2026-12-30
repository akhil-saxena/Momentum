package com.momentum.app.ui.screens.goals

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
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
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.ProjectDefaults
import com.momentum.app.ui.theme.Spacing

/**
 * Bottom sheet picker for selecting a goal's icon and accent color.
 * Displays a grid of predefined colors and icons from [ProjectDefaults].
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
                .padding(start = Spacing.sheet, end = Spacing.sheet, top = Spacing.xs, bottom = Spacing.sheet),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text("Icon and colour", style = MaterialTheme.typography.headlineSmall)
            Text("Colour", style = MaterialTheme.typography.titleSmall)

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

            Text("Icon", style = MaterialTheme.typography.titleSmall)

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
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "Colour $colorHex" },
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
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = AppIcons.resolve(iconName),
            contentDescription = iconName.replace('-', ' ') + " icon",
            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(IconSize.md),
        )
    }
}
