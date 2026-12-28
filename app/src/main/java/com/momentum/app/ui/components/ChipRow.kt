package com.momentum.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.momentum.app.ui.theme.Spacing

/** Represents a single selectable chip in a [ChipRow]. */
data class ChipItem(
    val id: String,
    val label: String,
)

/**
 * Horizontally scrollable row of filter chips with an implicit "All" option.
 * Tapping the currently selected chip deselects it (returns null).
 *
 * @param chips Available filter options.
 * @param selectedId ID of the currently selected chip, or null for "All".
 * @param onSelect Called with the selected chip ID, or null when "All" is chosen.
 */
@Composable
fun ChipRow(
    chips: List<ChipItem>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        MomentumChip(
            selected = selectedId == null,
            onClick = { onSelect(null) },
            label = "All",
        )
        chips.forEach { chip ->
            MomentumChip(
                selected = selectedId == chip.id,
                onClick = { onSelect(if (selectedId == chip.id) null else chip.id) },
                label = chip.label,
            )
        }
    }
}
