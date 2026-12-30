package com.momentum.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * One quiet line above a task list that has late tasks: how many, and a way to bring them all
 * to today at once instead of opening each to change its date.
 *
 * @param count Open tasks whose due date has passed; the caller shows the row only above zero.
 */
@Composable
fun OverdueRow(count: Int, onMoveToToday: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$count overdue",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onMoveToToday) {
            Text("Move to today", style = MaterialTheme.typography.labelLarge)
        }
    }
}
