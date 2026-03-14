package com.momentum.app.ui.screens.goals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGoalScreen(
    onNavigateBack: () -> Unit = {},
    prefillName: String = "",
    prefillIcon: String = "",
    prefillUnit: String = "",
    prefillTarget: String = "",
    viewModel: NewGoalViewModel = hiltViewModel(),
) {
    val standardUnits = listOf("hours", "pages", "words", "km")
    val resolvedUnit = when {
        prefillUnit.isBlank() -> "hours"
        prefillUnit in standardUnits -> prefillUnit
        else -> "custom"
    }
    var name by remember { mutableStateOf(prefillName) }
    var nameTouched by remember { mutableStateOf(false) }
    var icon by remember { mutableStateOf(prefillIcon.ifBlank { "target" }) }
    var color by remember { mutableStateOf("#E88D9B") }
    var unit by remember { mutableStateOf(resolvedUnit) }
    var customUnit by remember { mutableStateOf(if (resolvedUnit == "custom") prefillUnit else "") }
    var targetAmount by remember { mutableStateOf(prefillTarget) }
    var targetTouched by remember { mutableStateOf(false) }
    var startDate by remember { mutableStateOf(DateUtils.today()) }
    var deadline by remember { mutableStateOf("") }
    var planningMode by remember { mutableStateOf("smart") }
    var restDays by remember { mutableStateOf("[]") }
    var showIconPicker by remember { mutableStateOf(false) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    // Rest days preset tracking
    var restPreset by remember { mutableStateOf("every_day") }
    val selectedDays = remember { mutableStateListOf<Int>() }

    val unitOptions = listOf("hours", "pages", "words", "km", "custom")
    val selectedColor = try {
        Color(android.graphics.Color.parseColor(color))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    // Track unsaved changes
    var hasChanges by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    // Set hasChanges whenever any field changes from defaults
    LaunchedEffect(name, icon, color, unit, customUnit, targetAmount, startDate, deadline, planningMode, restDays) {
        hasChanges = name.isNotBlank() || icon != (prefillIcon.ifBlank { "target" }) ||
            color != "#E88D9B" || unit != resolvedUnit || customUnit.isNotBlank() ||
            targetAmount.isNotBlank() || deadline.isNotBlank() || planningMode != "smart"
    }

    BackHandler(enabled = hasChanges) { showDiscardDialog = true }

    // Inline validation
    val nameError = nameTouched && name.isBlank()
    val targetError = targetTouched && targetAmount.isNotBlank() &&
        (targetAmount.toDoubleOrNull() == null || (targetAmount.toDoubleOrNull() ?: 0.0) <= 0.0)
    val createEnabled = name.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Goal") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (hasChanges) showDiscardDialog = true else onNavigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            // 1. Icon circle + name field (inline row, matching RN)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Icon circle - 40dp, inline
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(selectedColor.copy(alpha = 0.15f))
                        .clickable { showIconPicker = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = FeatherIcon.resolve(icon),
                        contentDescription = "Goal icon",
                        tint = selectedColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                // Name field takes remaining space
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameTouched = true; hasChanges = true },
                    label = { Text("Goal name") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    singleLine = true,
                    isError = nameError,
                    supportingText = if (nameError) { { Text("Goal name is required") } } else null,
                )
            }

            // 3. Unit selection
            Spacer(Modifier.height(8.dp))
            Text("Unit", style = MaterialTheme.typography.labelMedium)
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                unitOptions.forEach { opt ->
                    FilterChip(
                        selected = unit == opt,
                        onClick = { unit = opt },
                        label = { Text(opt.replaceFirstChar { it.uppercase() }, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.outlineVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        shape = RoundedCornerShape(20.dp),
                    )
                }
            }
            if (unit == "custom") {
                OutlinedTextField(
                    value = customUnit,
                    onValueChange = { customUnit = it },
                    label = { Text("Custom unit name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    singleLine = true,
                )
            }

            // 4. Target amount with inline validation
            OutlinedTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it; targetTouched = true },
                label = { Text("Total target (optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent,
                ),
                singleLine = true,
                isError = targetError,
                supportingText = if (targetError) {
                    { Text("Target must be a positive number") }
                } else null,
            )

            // 5. Date range picker
            Spacer(Modifier.height(8.dp))
            Text("Date Range", style = MaterialTheme.typography.labelMedium)
            OutlinedButton(
                onClick = { showDateRangePicker = true },
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    if (startDate.isNotBlank() || deadline.isNotBlank())
                        "${DateUtils.formatDisplay(startDate)} — ${if (deadline.isNotBlank()) DateUtils.formatDisplay(deadline) else "No end"}"
                    else "Set date range",
                )
            }

            // 6. Planning mode — vertical radio cards
            Spacer(Modifier.height(8.dp))
            Text("Planning Mode", style = MaterialTheme.typography.labelMedium)

            // Smart card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { planningMode = "smart" },
                colors = CardDefaults.cardColors(
                    containerColor = if (planningMode == "smart") MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface,
                ),
            ) {
                Row(modifier = Modifier.padding(Spacing.lg), verticalAlignment = Alignment.Top) {
                    RadioButton(selected = planningMode == "smart", onClick = { planningMode = "smart" })
                    Spacer(Modifier.width(Spacing.md))
                    Column {
                        Text("Smart Planning", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Adapts your daily target based on progress, milestones, and deadline. If you fall behind, it recalculates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(Spacing.sm))

            // Fixed card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { planningMode = "fixed" },
                colors = CardDefaults.cardColors(
                    containerColor = if (planningMode == "fixed") MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface,
                ),
            ) {
                Row(modifier = Modifier.padding(Spacing.lg), verticalAlignment = Alignment.Top) {
                    RadioButton(selected = planningMode == "fixed", onClick = { planningMode = "fixed" })
                    Spacer(Modifier.width(Spacing.md))
                    Column {
                        Text("Fixed Daily Target", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Set a consistent daily amount. Your target stays the same regardless of progress.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 7. Rest days presets + custom
            Spacer(Modifier.height(8.dp))
            Text("Rest Days", style = MaterialTheme.typography.labelMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                FilterChip(
                    selected = restPreset == "every_day",
                    onClick = { restPreset = "every_day"; restDays = "[]"; selectedDays.clear() },
                    label = { Text("Every day", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.outlineVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    shape = RoundedCornerShape(20.dp),
                )
                FilterChip(
                    selected = restPreset == "weekdays",
                    onClick = {
                        restPreset = "weekdays"
                        restDays = "[0,6]"
                        selectedDays.clear()
                        selectedDays.addAll(listOf(0, 6))
                    },
                    label = { Text("Weekdays", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.outlineVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    shape = RoundedCornerShape(20.dp),
                )
                FilterChip(
                    selected = restPreset == "custom",
                    onClick = { restPreset = "custom" },
                    label = { Text("Custom", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.outlineVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    shape = RoundedCornerShape(20.dp),
                )
            }

            if (restPreset == "custom") {
                val dayNames = listOf("S", "M", "T", "W", "T", "F", "S")
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    dayNames.forEachIndexed { index, dayName ->
                        FilterChip(
                            selected = index in selectedDays,
                            onClick = {
                                if (index in selectedDays) selectedDays.remove(index) else selectedDays.add(index)
                                restDays = selectedDays.sorted().toString()
                            },
                            label = { Text(dayName, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.outlineVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            shape = RoundedCornerShape(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(Spacing.sm))

            // Create button
            Button(
                onClick = {
                    if (!createEnabled) return@Button
                    val effectiveUnit = if (unit == "custom") customUnit.ifBlank { "units" } else unit
                    viewModel.createGoal(
                        ProjectEntity(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            icon = icon,
                            color = color,
                            totalTarget = targetAmount.toDoubleOrNull(),
                            startDate = startDate,
                            deadline = deadline.ifBlank { null },
                            planningMode = planningMode,
                            unit = effectiveUnit,
                            restDays = restDays,
                            createdAt = DateUtils.today(),
                        ),
                    )
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                enabled = createEnabled,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = selectedColor),
            ) {
                Text("Create Goal", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    // Icon/color picker
    IconColorPicker(
        visible = showIconPicker,
        onDismiss = { showIconPicker = false },
        selectedIcon = icon,
        selectedColor = color,
        onIconSelected = { icon = it },
        onColorSelected = { color = it },
    )

    // Date range picker dialog
    if (showDateRangePicker) {
        val dateRangePickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateRangePickerState.selectedStartDateMillis?.let {
                        startDate = Instant.ofEpochMilli(it)
                            .atZone(ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    dateRangePickerState.selectedEndDateMillis?.let {
                        deadline = Instant.ofEpochMilli(it)
                            .atZone(ZoneId.systemDefault()).toLocalDate().toString()
                    }
                    showDateRangePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) { Text("Cancel") }
            },
        ) {
            DateRangePicker(state = dateRangePickerState, modifier = Modifier.height(500.dp))
        }
    }

    // Unsaved changes dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes that will be lost.") },
            confirmButton = {
                TextButton(onClick = { onNavigateBack() }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep Editing") }
            },
        )
    }
}
