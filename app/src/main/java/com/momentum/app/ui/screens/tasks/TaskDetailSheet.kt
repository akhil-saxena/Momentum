package com.momentum.app.ui.screens.tasks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TaskEntity
import com.momentum.app.ui.components.MomentumBottomSheet

@Composable
fun TaskDetailSheet(
    task: TaskEntity?,
    goals: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: (String) -> Unit,
) {
    MomentumBottomSheet(visible = task != null, onDismiss = onDismiss) {
        val t = task ?: return@MomentumBottomSheet

        var title by remember(t.id) { mutableStateOf(t.title) }
        var selectedGoalId by remember(t.id) { mutableStateOf(t.goalId) }
        var notes by remember(t.id) { mutableStateOf(t.notes ?: "") }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Edit Task", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            if (goals.isNotEmpty()) {
                Text("Goal", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedGoalId == null,
                        onClick = { selectedGoalId = null },
                        label = { Text("None") },
                    )
                    goals.forEach { goal ->
                        FilterChip(
                            selected = selectedGoalId == goal.id,
                            onClick = { selectedGoalId = goal.id },
                            label = { Text(goal.name) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onDelete(t.id); onDismiss() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Delete")
                }
                Button(
                    onClick = {
                        onSave(t.copy(
                            title = title,
                            goalId = selectedGoalId,
                            notes = notes.ifBlank { null },
                        ))
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
