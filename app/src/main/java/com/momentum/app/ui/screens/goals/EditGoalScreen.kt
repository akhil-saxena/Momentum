package com.momentum.app.ui.screens.goals

import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.theme.onAccentFill
import com.momentum.app.ui.theme.accentFill
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.raised
import com.momentum.app.ui.components.MomentumPickerField
import com.momentum.app.ui.components.MomentumTopBar
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.data.model.TagEntity
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumDivider
import com.momentum.app.ui.components.MomentumIconButton
import com.momentum.app.ui.components.MomentumOutlinedButton
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.momentumSwitchColors
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.Haptics
import java.time.Instant
import java.time.ZoneId

/**
 * Form screen for editing an existing goal's properties including name, icon, color,
 * target, dates, planning mode, and rest days. Also provides archive and delete actions.
 *
 * @param onNavigateBack called when the user saves, discards, archives, or deletes
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditGoalScreen(
    onNavigateBack: () -> Unit = {},
    onGoalDeleted: () -> Unit = {},
    viewModel: EditGoalViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("EditGoalScreen") }

    val project by viewModel.project.collectAsState()
    val p = project ?: return

    var name by remember(p.id) { mutableStateOf(p.name) }
    var nameTouched by remember { mutableStateOf(false) }
    var icon by remember(p.id) { mutableStateOf(p.icon) }
    var color by remember(p.id) { mutableStateOf(p.color) }
    var unit by remember(p.id) { mutableStateOf(p.unit) }
    var targetAmount by remember(p.id) { mutableStateOf(p.totalTarget?.toString() ?: "") }
    var targetTouched by remember { mutableStateOf(false) }
    var startDate by remember(p.id) { mutableStateOf(p.startDate ?: DateUtils.today()) }
    var deadline by remember(p.id) { mutableStateOf(p.deadline ?: "") }
    var planningMode by remember(p.id) { mutableStateOf(p.planningMode) }
    var restDays by remember(p.id) { mutableStateOf(p.restDays) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }

    // Determine initial rest preset from existing restDays value
    val initialRestPreset = when (restDays) {
        "[]" -> "every_day"
        "[0,6]", "[0, 6]" -> "weekdays"
        else -> "custom"
    }
    var restPreset by remember(p.id) { mutableStateOf(initialRestPreset) }
    val selectedDays = remember(p.id) {
        val parsed = restDays.removeSurrounding("[", "]")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
        mutableStateListOf<Int>().apply { addAll(parsed) }
    }

    // Tags
    val allTags by viewModel.allTags.collectAsState()
    val currentTagIds by viewModel.currentTagIds.collectAsState()
    val selectedTagIds = remember(p.id) { mutableStateListOf<String>() }
    var tagsInitialized by remember(p.id) { mutableStateOf(false) }
    LaunchedEffect(currentTagIds) {
        if (!tagsInitialized && currentTagIds.isNotEmpty()) {
            selectedTagIds.clear()
            selectedTagIds.addAll(currentTagIds)
            tagsInitialized = true
        } else if (!tagsInitialized && currentTagIds.isEmpty()) {
            // Also mark initialized when confirmed empty so we don't re-run
            tagsInitialized = true
        }
    }
    var showNewTagField by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }

    val selectedColor = parseHexColor(color) ?: MaterialTheme.colorScheme.primary

    // Track unsaved changes
    var hasChanges by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showMoreActions by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(name, icon, color, unit, targetAmount, startDate, deadline, planningMode, restDays) {
        hasChanges = name != p.name || icon != p.icon || color != p.color || unit != p.unit ||
            targetAmount != (p.totalTarget?.toString() ?: "") ||
            startDate != (p.startDate ?: DateUtils.today()) ||
            deadline != (p.deadline ?: "") || planningMode != p.planningMode ||
            restDays != p.restDays
    }

    BackHandler(enabled = hasChanges) { showDiscardDialog = true }

    // Inline validation
    val nameError = nameTouched && name.isBlank()
    val targetError = targetTouched && targetAmount.isNotBlank() &&
        (targetAmount.toDoubleOrNull() == null || (targetAmount.toDoubleOrNull() ?: 0.0) <= 0.0)
    val saveEnabled = name.isNotBlank() && !targetError

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = "Edit goal",
                onBack = { if (hasChanges) showDiscardDialog = true else onNavigateBack() },
                actions = {
                    MomentumCircleButton(
                        icon = AppIcons.resolve("more-horizontal"),
                        onClick = { showMoreActions = true },
                        contentDescription = "More actions",
                    )
                },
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

            // 3. Target amount with inline validation
            MomentumTextField(
                value = targetAmount,
                onValueChange = { targetAmount = it; targetTouched = true },
                label = "Total target",
                suffix = unit,
                modifier = Modifier.focusRequester(targetFocusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                isError = targetError,
                supportingText = if (targetError) "Enter a number above zero" else null,
            )

            // 4. Start date + deadline as 2 separate pickers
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
                    // 5. Planning mode — toggle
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

                    // 6. Rest days — toggle to enable, then show weekday picker
                    var restDaysEnabled by remember(p.id) { mutableStateOf(selectedDays.isNotEmpty()) }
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

            // 7. Tags section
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
                            hasChanges = true
                        },
                        label = tag.name,
                        accentColor = tagColor,
                    )
                }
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
                                    hasChanges = true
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
                                hasChanges = true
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

            // Save button
            Button(
                onClick = {
                    if (!saveEnabled) return@Button
                    viewModel.updateGoalWithTags(
                        p.copy(
                            name = name,
                            icon = icon,
                            color = color,
                            totalTarget = targetAmount.toDoubleOrNull(),
                            startDate = startDate,
                            deadline = deadline.ifBlank { null },
                            planningMode = planningMode,
                            restDays = restDays,
                            updatedAt = DateUtils.today(),
                        ),
                        selectedTagIds.toSet(),
                    )
                    Haptics.done(); Sfx.play(SoundEvent.CREATED)
                    Toast.makeText(context, "Changes saved", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ComponentSize.buttonHeight)
                    .then(
                        if (saveEnabled) Modifier.raised(Ui.control, 6.dp)
                        else Modifier
                    ),
                enabled = saveEnabled,
                shape = Ui.control,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.accentFill,
                    contentColor = MaterialTheme.colorScheme.onAccentFill,
                ),
            ) {
                Text("Save changes", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    // Archive and delete sit behind the header's "more" button, away from Save
    ActionSheet(
        visible = showMoreActions,
        title = name.ifBlank { "Goal" },
        onDismiss = { showMoreActions = false },
        actions = listOf(
            SheetAction("Archive", AppIcons.resolve("archive")) {
                Haptics.done(); Sfx.play(SoundEvent.ARCHIVED); viewModel.archiveGoal(); onNavigateBack()
            },
            SheetAction("Delete", AppIcons.resolve("trash-2"), destructive = true) { showDeleteDialog = true },
        ),
    )
    if (showDeleteDialog) {
        MomentumDialog(
            title = "Delete goal?",
            text = "Delete \u201C${name}\u201D and all its logs, tasks and milestones?",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = {
                Haptics.warn(); Sfx.play(SoundEvent.DELETED)
                // The undo bar says "Goal deleted" and offers to put it back.
                viewModel.deleteGoal()
                onGoalDeleted()
            },
            onDismiss = { showDeleteDialog = false },
            isDanger = true,
        )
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
            text = "What you changed here will not be saved.",
            confirmText = "Discard",
            dismissText = "Keep editing",
            onConfirm = { onNavigateBack() },
            onDismiss = { showDiscardDialog = false },
            isDanger = true,
        )
    }
}
