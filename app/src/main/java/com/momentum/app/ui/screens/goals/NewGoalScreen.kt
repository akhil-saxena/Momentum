package com.momentum.app.ui.screens.goals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumOutlinedButton
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.FeatherIcon
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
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
                    MomentumIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = {
                            if (hasChanges) showDiscardDialog = true else onNavigateBack()
                        },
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
                .verticalScroll(rememberScrollState())
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            val targetFocusRequester = remember { FocusRequester() }

            // 1. Icon circle + name field (inline row, matching RN)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                // Icon circle
                Box(
                    modifier = Modifier
                        .padding(top = Spacing.sm)
                        .size(ComponentSize.goalIconSize)
                        .clip(CircleShape)
                        .background(selectedColor.copy(alpha = 0.15f))
                        .clickable { showIconPicker = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = FeatherIcon.resolve(icon),
                        contentDescription = "Goal icon",
                        tint = selectedColor,
                        modifier = Modifier.size(ComponentSize.goalIconInnerSize),
                    )
                }
                // Name field takes remaining space
                MomentumTextField(
                    value = name,
                    onValueChange = { name = it; nameTouched = true; hasChanges = true },
                    label = "Goal name",
                    modifier = Modifier.weight(1f),
                    isError = nameError,
                    supportingText = if (nameError) "Goal name is required" else null,
                    keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { targetFocusRequester.requestFocus() },
                    ),
                )
            }

            // 3. Unit selection
            Text("Unit", style = MaterialTheme.typography.labelMedium)
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                unitOptions.forEach { opt ->
                    MomentumChip(
                        selected = unit == opt,
                        onClick = { unit = opt },
                        label = opt.replaceFirstChar { it.uppercase() },
                    )
                }
            }
            if (unit == "custom") {
                MomentumTextField(
                    value = customUnit,
                    onValueChange = { customUnit = it },
                    label = "Custom unit name",
                )
            }

            // 4. Target amount with inline validation
            MomentumTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it; targetTouched = true },
                label = "Total target (optional)",
                modifier = Modifier.focusRequester(targetFocusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                isError = targetError,
                supportingText = if (targetError) "Target must be a positive number" else null,
            )

            // 5. Date range picker
            Text("Date Range", style = MaterialTheme.typography.labelMedium)
            MomentumOutlinedButton(
                text = if (startDate.isNotBlank() || deadline.isNotBlank())
                    "${DateUtils.formatDisplay(startDate)} — ${if (deadline.isNotBlank()) DateUtils.formatDisplay(deadline) else "No end"}"
                else "Set date range",
                onClick = { showDateRangePicker = true },
            )

            // 6. Planning mode — compact radio rows
            Text("Planning Mode", style = MaterialTheme.typography.labelMedium)

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.md))
                        .background(
                            if (planningMode == "smart") MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent,
                        )
                        .clickable { planningMode = "smart" }
                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = planningMode == "smart", onClick = { planningMode = "smart" })
                    Spacer(Modifier.width(Spacing.sm))
                    Column {
                        Text("Smart", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Recalculates daily target based on progress", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.md))
                        .background(
                            if (planningMode == "fixed") MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent,
                        )
                        .clickable { planningMode = "fixed" }
                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = planningMode == "fixed", onClick = { planningMode = "fixed" })
                    Spacer(Modifier.width(Spacing.sm))
                    Column {
                        Text("Fixed", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Same daily amount regardless of progress", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 7. Rest days — tap days to mark as rest
            Text("Rest Days", style = MaterialTheme.typography.labelMedium)
            Text(
                "Tap days you want off",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val dayNames = listOf("S", "M", "T", "W", "T", "F", "S")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                dayNames.forEachIndexed { index, dayName ->
                    MomentumChip(
                        selected = index in selectedDays,
                        onClick = {
                            if (index in selectedDays) selectedDays.remove(index) else selectedDays.add(index)
                            restDays = selectedDays.sorted().toString()
                            restPreset = if (selectedDays.isEmpty()) "every_day"
                                else if (selectedDays.sorted() == listOf(0, 6)) "weekdays"
                                else "custom"
                        },
                        label = dayName,
                    )
                }
            }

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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ComponentSize.buttonHeight),
                enabled = createEnabled,
                shape = RoundedCornerShape(Radius.xxl),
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
        MomentumDialog(
            title = "Discard changes?",
            text = "You have unsaved changes that will be lost.",
            confirmText = "Discard",
            dismissText = "Keep Editing",
            onConfirm = { onNavigateBack() },
            onDismiss = { showDiscardDialog = false },
            isDanger = true,
        )
    }
}
