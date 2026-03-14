package com.momentum.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class ChipItem(
    val id: String,
    val label: String,
)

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
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedId == null,
            onClick = { onSelect(null) },
            label = { Text("All") },
        )
        chips.forEach { chip ->
            FilterChip(
                selected = selectedId == chip.id,
                onClick = { onSelect(if (selectedId == chip.id) null else chip.id) },
                label = { Text(chip.label) },
            )
        }
    }
}
