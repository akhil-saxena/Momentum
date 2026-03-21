package com.momentum.app.ui.screens.goals

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumOutlinedButton
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.momentumTopAppBarColors
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.HapticUtils
import java.util.UUID

/**
 * Form screen for adding a new milestone to a goal. Milestones can be defined
 * by percentage of total target or by an absolute unit amount, with an optional target date.
 *
 * @param projectId the goal this milestone belongs to
 * @param unit the goal's measurement unit, used for labeling
 * @param onNavigateBack called after creating the milestone or pressing back
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMilestoneScreen(
    projectId: String,
    unit: String = "units",
    onNavigateBack: () -> Unit = {},
    viewModel: AddMilestoneViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("AddMilestoneScreen") }

    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var targetType by remember { mutableStateOf("percent") } // "percent" or "units"
    var targetValue by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = momentumTopAppBarColors(),
                title = { Text("Add Milestone") },
                navigationIcon = {
                    MomentumIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onNavigateBack,
                        contentDescription = "Back",
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            MomentumTextField(
                value = name,
                onValueChange = { name = it },
                label = "Milestone name",
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                singleLine = true,
            )

            MomentumOutlinedButton(
                text = if (date.isBlank()) "Set target date (optional)" else "Date: ${DateUtils.formatShort(date)}",
                onClick = { showDatePicker = true },
            )

            Text("Target type", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                MomentumChip(
                    selected = targetType == "percent",
                    onClick = { targetType = "percent" },
                    label = "By Percentage",
                )
                MomentumChip(
                    selected = targetType == "units",
                    onClick = { targetType = "units" },
                    label = "By ${unit.replaceFirstChar { it.uppercase() }}",
                )
            }

            MomentumTextField(
                value = targetValue,
                onValueChange = { targetValue = it },
                label = if (targetType == "percent") "Target %" else "Target $unit",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )

            Spacer(Modifier.weight(1f))

            MomentumButton(
                text = "Create Milestone",
                enabled = name.isNotBlank(),
                onClick = {
                    if (name.isBlank()) return@MomentumButton
                    val value = targetValue.toDoubleOrNull()
                    viewModel.createMilestone(
                        MilestoneEntity(
                            id = UUID.randomUUID().toString(),
                            projectId = projectId,
                            name = name,
                            date = date,
                            targetPercent = if (targetType == "percent") value else null,
                            targetUnits = if (targetType == "units") value else null,
                        )
                    )
                    HapticUtils.success(context)
                    Toast.makeText(context, "Milestone added", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                },
            )
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.takeIf { it.isNotBlank() }?.let {
                java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        date = java.time.Instant.ofEpochMilli(it)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}
