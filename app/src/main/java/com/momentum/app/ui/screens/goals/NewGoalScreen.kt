package com.momentum.app.ui.screens.goals

import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.theme.onAccentFill
import com.momentum.app.ui.theme.accentFill
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.raised
import com.momentum.app.ui.components.MomentumPickerField
import com.momentum.app.ui.components.MomentumTopBar
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import com.momentum.app.data.model.TagEntity
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumOutlinedButton
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.momentumSwitchColors
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import androidx.compose.ui.platform.LocalContext
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.Haptics
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

/**
 * Form screen for creating a new goal. Supports optional pre-filled values from
 * goal templates on the dashboard. Includes icon/color picker, unit selection,
 * target amount, date range, planning mode, and rest day configuration.
 *
 * @param onNavigateBack called when the user saves or discards and should return to the previous screen
 * @param prefillName optional template-provided goal name
 * @param prefillIcon optional template-provided icon name
 * @param prefillUnit optional template-provided unit
 * @param prefillTarget optional template-provided target amount
 */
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
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("NewGoalScreen") }

    val standardUnits = listOf("hours", "pages", "words", "km", "minutes", "sessions", "reps", "chapters")
    val resolvedUnit = when {
        prefillUnit.isBlank() -> "hours"
        prefillUnit in standardUnits -> prefillUnit
        else -> prefillUnit // keep as custom value directly
    }
    var name by remember { mutableStateOf(prefillName) }
    var nameTouched by remember { mutableStateOf(false) }
    var icon by remember { mutableStateOf(prefillIcon.ifBlank { "target" }) }
    var color by remember { mutableStateOf("#E88D9B") }
    var unit by remember { mutableStateOf(resolvedUnit) }
    var customUnit by remember { mutableStateOf(if (resolvedUnit !in standardUnits && resolvedUnit != "hours") resolvedUnit else "") }
    var targetAmount by remember { mutableStateOf(prefillTarget) }
    var targetTouched by remember { mutableStateOf(false) }
    var startDate by remember { mutableStateOf(DateUtils.today()) }
    var deadline by remember { mutableStateOf("") }
    var planningMode by remember { mutableStateOf("smart") }
    var restDays by remember { mutableStateOf("[]") }
    var showIconPicker by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }

    // Rest days preset tracking
    var restPreset by remember { mutableStateOf("every_day") }
    val selectedDays = remember { mutableStateListOf<Int>() }

    // Tags
    val allTags by viewModel.allTags.collectAsState()
    val selectedTagIds = remember { mutableStateListOf<String>() }
    var showNewTagField by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }

    val isCustomUnit = unit !in standardUnits
    val selectedColor = parseHexColor(color) ?: MaterialTheme.colorScheme.primary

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
    val createEnabled = name.isNotBlank() && !targetError

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = "New goal",
                onBack = { if (hasChanges) showDiscardDialog = true else onNavigateBack() },
            )
        },
    ) { padding ->
        val scroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .fadingEdges(scroll)
                .verticalScroll(scroll)
                .padding(horizontal = Spacing.screen, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.field),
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
                        .clip(Ui.badge)
                        .background(selectedColor.copy(alpha = 0.15f))
                        .clickable { showIconPicker = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.resolve(icon),
                        contentDescription = "Goal icon",
                        tint = selectedColor.asInk,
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
                    supportingText = if (nameError) "Give the goal a name" else null,
                    keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next, capitalization = KeyboardCapitalization.Sentences),
                    keyboardActions = KeyboardActions(
                        onNext = { targetFocusRequester.requestFocus() },
                    ),
                )
            }

            // 3. Unit selection — scrollable chips, custom text field when none selected
            Text("Unit", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                standardUnits.forEach { opt ->
                    MomentumChip(
                        selected = unit == opt,
                        onClick = {
                            if (unit == opt) { unit = ""; customUnit = "" } // deselect → show custom field
                            else { unit = opt; customUnit = "" }
                        },
                        label = opt.replaceFirstChar { it.uppercase() },
                    )
                }
            }
            if (isCustomUnit) {
                MomentumTextField(
                    value = customUnit,
                    onValueChange = { customUnit = it; unit = it },
                    label = "Custom unit",
                )
            }

            // 4. Target amount with inline validation
            MomentumTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it; targetTouched = true },
                label = "Total target",
                suffix = unit.ifBlank { null },
                modifier = Modifier.focusRequester(targetFocusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                isError = targetError,
                supportingText = if (targetError) "Enter a number above zero" else null,
            )

            // 5. Start date + deadline as 2 separate pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                MomentumPickerField(
                    label = "Start",
                    value = DateUtils.formatShort(startDate),
                    onClick = { showStartDatePicker = true },
                    icon = AppIcons.resolve("calendar"),
                    modifier = Modifier.weight(1f),
                )
                MomentumPickerField(
                    label = "Deadline",
                    value = if (deadline.isNotBlank()) DateUtils.formatShort(deadline) else "None",
                    onClick = { showDeadlinePicker = true },
                    icon = AppIcons.resolve("flag"),
                    modifier = Modifier.weight(1f),
                )
            }

            // Planning options, grouped in one card
            MomentumCard {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.field)) {
                    // 6. Planning mode — toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Adjust as I go", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (planningMode == "smart") "Each day's target follows how far along you are"
                                else "The same amount every day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            colors = momentumSwitchColors(),
                            checked = planningMode == "smart",
                            onCheckedChange = { planningMode = if (it) "smart" else "fixed" },
                        )
                    }

                    // 7. Rest days — toggle to enable, then show weekday picker
                    var restDaysEnabled by remember { mutableStateOf(selectedDays.isNotEmpty()) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Rest days", style = MaterialTheme.typography.titleSmall)
                            Text("Take days off from your goal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            colors = momentumSwitchColors(),
                            checked = restDaysEnabled,
                            onCheckedChange = {
                                restDaysEnabled = it
                                if (!it) { selectedDays.clear(); restDays = "[]"; restPreset = "every_day" }
                            },
                        )
                    }
                    if (restDaysEnabled) {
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
                                    },
                                    label = dayName,
                                )
                            }
                        }
                    }
                }
            }

            // 8. Tags section
            Text("Tags", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                allTags.forEach { tag ->
                    val tagColor = parseHexColor(tag.color)
                    MomentumChip(
                        selected = tag.id in selectedTagIds,
                        onClick = {
                            if (tag.id in selectedTagIds) selectedTagIds.remove(tag.id)
                            else selectedTagIds.add(tag.id)
                        },
                        label = tag.name,
                        accentColor = tagColor,
                    )
                }
                // "+" button to add a new tag
                MomentumChip(
                    selected = false,
                    onClick = { showNewTagField = !showNewTagField },
                    label = "Add tag",
                    leadingIcon = AppIcons.resolve("plus"),
                )
            }
            if (showNewTagField) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MomentumTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        label = "New tag name",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newTagName.isNotBlank()) {
                                    viewModel.createTag(newTagName) { tag ->
                                        selectedTagIds.add(tag.id)
                                    }
                                    newTagName = ""
                                    showNewTagField = false
                                }
                            },
                        ),
                    )
                    OutlinedButton(
                        onClick = {
                            if (newTagName.isNotBlank()) {
                                viewModel.createTag(newTagName) { tag ->
                                    selectedTagIds.add(tag.id)
                                }
                                newTagName = ""
                                showNewTagField = false
                            }
                        },
                        shape = Ui.control,
                        modifier = Modifier.height(ComponentSize.pillButtonHeight),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text("Add", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            // Create button
            Button(
                onClick = {
                    if (!createEnabled) return@Button
                    val effectiveUnit = unit.ifBlank { "units" }
                    viewModel.createGoalWithTags(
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
                        selectedTagIds.toSet(),
                    )
                    Haptics.done(); Sfx.play(SoundEvent.CREATED)
                    Toast.makeText(context, "Goal created", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ComponentSize.buttonHeight)
                    .then(
                        if (createEnabled) Modifier.raised(Ui.control, 6.dp)
                        else Modifier
                    ),
                enabled = createEnabled,
                shape = Ui.control,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.accentFill,
                    contentColor = MaterialTheme.colorScheme.onAccentFill,
                ),
            ) {
                Text("Create goal", style = MaterialTheme.typography.labelLarge)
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

    // Start date picker
    if (showStartDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = runCatching {
                java.time.LocalDate.parse(startDate).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrElse {
                java.time.LocalDate.now().atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        startDate = Instant.ofEpochMilli(it).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showStartDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }

    // Deadline picker
    if (showDeadlinePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = deadline.takeIf { it.isNotBlank() }?.let {
                java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDeadlinePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        deadline = Instant.ofEpochMilli(it).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDeadlinePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDeadlinePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }

    // Unsaved changes dialog
    if (showDiscardDialog) {
        MomentumDialog(
            title = "Discard changes?",
            text = "What you typed here will not be saved.",
            confirmText = "Discard",
            dismissText = "Keep editing",
            onConfirm = { onNavigateBack() },
            onDismiss = { showDiscardDialog = false },
            isDanger = true,
        )
    }
}
