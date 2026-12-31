package com.momentum.app.ui.screens.habits

import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.theme.contentOrWhite
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import java.time.LocalTime
import com.momentum.app.util.formatClockTime
import com.momentum.app.ui.components.MomentumPickerField
import androidx.core.content.ContextCompat
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.widget.Toast
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.engine.HabitEngine
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.components.ChoiceGroup
import com.momentum.app.ui.components.MomentumButton
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumSegmented
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.components.MomentumTopBar
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.screens.goals.IconColorPicker
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.LocalWeekStart
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.util.Analytics
import com.momentum.app.util.Haptics
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/**
 * Creates a habit or edits one: its name and look, the days it repeats on, whether it is
 * done once a day or counted several times, and an optional reminder time.
 *
 * @param prefillName Name offered for a new habit (from an idea chip).
 * @param prefillIcon Icon offered for a new habit.
 * @param onClosed Called after saving, or when backing out.
 * @param onRemoved Called after the habit is archived or deleted from here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEditScreen(
    onClosed: () -> Unit,
    onRemoved: () -> Unit,
    prefillName: String = "",
    prefillIcon: String = "",
    viewModel: HabitEditViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView(if (viewModel.isNew) "NewHabitScreen" else "EditHabitScreen") }
    val existing by viewModel.existing.collectAsState()

    var name by rememberSaveable { mutableStateOf(prefillName) }
    var nameTouched by rememberSaveable { mutableStateOf(false) }
    var icon by rememberSaveable { mutableStateOf(prefillIcon.ifBlank { "heart" }) }
    var color by rememberSaveable { mutableStateOf(Hue.HABIT_COLORS.first()) }
    var days by rememberSaveable { mutableStateOf(HabitEngine.EVERY_DAY) }
    var certainDays by rememberSaveable { mutableStateOf(false) }
    var counted by rememberSaveable { mutableStateOf(false) }
    var countText by rememberSaveable { mutableStateOf("3") }
    var unit by rememberSaveable { mutableStateOf("") }
    var reminder by rememberSaveable { mutableStateOf<String?>(null) }
    var loaded by rememberSaveable { mutableStateOf(viewModel.isNew) }
    var changed by rememberSaveable { mutableStateOf(false) }

    // Fill the form once when the habit being edited arrives.
    LaunchedEffect(existing) {
        val habit = existing
        if (habit != null && !loaded) {
            name = habit.name; icon = habit.icon; color = habit.color
            days = habit.days; certainDays = habit.days != HabitEngine.EVERY_DAY
            counted = habit.targetCount > 1
            if (counted) countText = habit.targetCount.toString()
            unit = habit.unit
            reminder = habit.reminderTime
            loaded = true
        }
    }

    var showIconPicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    // A reminder is no use without permission to notify: if it is refused, the reminder is
    // switched back off so the screen never promises one that cannot arrive.
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            reminder = null
            Toast.makeText(context, "Allow notifications for Momentum to get reminders", Toast.LENGTH_LONG).show()
        }
    }
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    val accent = parseHexColor(color) ?: Hue.Habits
    val count = countText.toIntOrNull()
    val nameError = nameTouched && name.isBlank()
    val countError = counted && (count == null || count < 2 || count > 99)
    val canSave = loaded && name.isNotBlank() && !countError
    val close = { if (changed) showDiscard = true else onClosed() }
    BackHandler(enabled = changed) { showDiscard = true }

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = if (viewModel.isNew) "New habit" else "Edit habit",
                onBack = close,
                actions = {
                    if (!viewModel.isNew) {
                        MomentumCircleButton(
                            icon = AppIcons.resolve("more-horizontal"),
                            onClick = { showMore = true },
                            contentDescription = "More actions",
                        )
                    }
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
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .padding(top = Spacing.sm)
                        .size(ComponentSize.goalIconSize)
                        .clip(Ui.badge)
                        .background(accent.copy(alpha = 0.15f))
                        .clickable(onClickLabel = "Choose icon and colour") { showIconPicker = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AppIcons.resolve(icon), contentDescription = "Habit icon", tint = accent.asInk,
                        modifier = Modifier.size(ComponentSize.goalIconInnerSize),
                    )
                }
                MomentumTextField(
                    value = name,
                    onValueChange = { name = it; nameTouched = true; changed = true },
                    label = "Habit name",
                    modifier = Modifier.weight(1f),
                    isError = nameError,
                    supportingText = if (nameError) "Give the habit a name" else null,
                    keyboardOptions = KeyboardOptions.Default.copy(
                        imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences,
                    ),
                )
            }

            ChoiceGroup(label = "Repeat") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    MomentumSegmented(
                        options = listOf(false to "Every day", true to "Certain days"),
                        selected = certainDays,
                        onSelect = {
                            certainDays = it; changed = true
                            if (!it) days = HabitEngine.EVERY_DAY
                        },
                    )
                    if (certainDays) {
                        WeekdayPicker(
                            mask = days,
                            accent = accent,
                            onToggle = { day ->
                                val current = HabitEngine.fromMask(days)
                                val next = if (day in current) current - day else current + day
                                // At least one day stays selected; a habit on no days is no habit.
                                if (next.isNotEmpty()) { days = HabitEngine.toMask(next); changed = true }
                            },
                        )
                    }
                }
            }

            ChoiceGroup(label = "Each day") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    MomentumSegmented(
                        options = listOf(false to "Once", true to "Several times"),
                        selected = counted,
                        onSelect = { counted = it; changed = true },
                    )
                    if (counted) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            MomentumTextField(
                                value = countText,
                                onValueChange = { text -> countText = text.filter(Char::isDigit).take(2); changed = true },
                                label = "Times",
                                modifier = Modifier.weight(1f),
                                isError = countError,
                                supportingText = if (countError) "From 2 to 99" else null,
                                keyboardOptions = KeyboardOptions.Default.copy(
                                    keyboardType = KeyboardType.Number, imeAction = ImeAction.Next,
                                ),
                            )
                            MomentumTextField(
                                value = unit,
                                onValueChange = { unit = it.take(16); changed = true },
                                label = "Of what (optional)",
                                modifier = Modifier.weight(1.4f),
                                keyboardOptions = KeyboardOptions.Default.copy(
                                    imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.None,
                                ),
                            )
                        }
                    }
                }
            }

            MomentumPickerField(
                label = "Reminder",
                value = reminder?.let { formatClockTime(it) } ?: "Off",
                onClick = { showTimePicker = true },
                icon = AppIcons.resolve("bell"),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(Spacing.xs))
            MomentumButton(
                text = if (viewModel.isNew) "Create habit" else "Save changes",
                onClick = {
                    Haptics.done(); Sfx.play(SoundEvent.CREATED)
                    viewModel.save(
                        name = name, icon = icon, color = color,
                        days = if (certainDays) days else HabitEngine.EVERY_DAY,
                        targetCount = if (counted) count ?: 2 else 1,
                        unit = unit,
                        reminderTime = reminder,
                        onDone = onClosed,
                    )
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    IconColorPicker(
        visible = showIconPicker,
        onDismiss = { showIconPicker = false },
        selectedIcon = icon,
        selectedColor = color,
        onIconSelected = { icon = it; changed = true },
        onColorSelected = { color = it; changed = true },
    )

    ActionSheet(
        visible = showMore,
        title = name.ifBlank { "Habit" },
        onDismiss = { showMore = false },
        actions = listOf(
            SheetAction("Archive", AppIcons.resolve("archive"), color = Hue.Sun) { Sfx.play(SoundEvent.ARCHIVED); viewModel.archive(onRemoved) },
            SheetAction("Delete", AppIcons.resolve("trash-2"), destructive = true) { showDelete = true },
        ),
    )

    if (showTimePicker) {
        val current = reminder?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        val timeState = rememberTimePickerState(initialHour = current?.hour ?: 20, initialMinute = current?.minute ?: 0)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    reminder = "%02d:%02d".format(timeState.hour, timeState.minute)
                    changed = true
                    showTimePicker = false
                    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    if (needsPermission) notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text("Set") }
            },
            dismissButton = {
                Row {
                    if (reminder != null) {
                        TextButton(onClick = { reminder = null; changed = true; showTimePicker = false }) {
                            Text("Turn off", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
                }
            },
            text = { TimePicker(state = timeState) },
        )
    }

    if (showDelete) {
        MomentumDialog(
            title = "Delete \u201C$name\u201D?",
            text = "The habit and its whole history will be removed.",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = { Haptics.warn(); Sfx.play(SoundEvent.DELETED); showDelete = false; viewModel.delete(onRemoved) },
            onDismiss = { showDelete = false },
            isDanger = true,
        )
    }

    if (showDiscard) {
        MomentumDialog(
            title = "Discard changes?",
            text = "What you changed here will not be saved.",
            confirmText = "Discard",
            dismissText = "Keep editing",
            onConfirm = { showDiscard = false; onClosed() },
            onDismiss = { showDiscard = false },
            isDanger = true,
        )
    }
}

/** Seven round toggles, one per weekday, starting on the user's first day of the week. */
@Composable
private fun WeekdayPicker(mask: Int, accent: androidx.compose.ui.graphics.Color, onToggle: (DayOfWeek) -> Unit) {
    val first = LocalWeekStart.current
    val selected = HabitEngine.fromMask(mask)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (0L..6L).map { first.plus(it) }.forEach { day ->
            val on = day in selected
            val fullName = day.getDisplayName(TextStyle.FULL, Locale.getDefault())
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(Ui.round)
                    .background(if (on) accent else MaterialTheme.colorScheme.surfaceContainerHighest)
                    .toggleable(value = on, role = Role.Checkbox, onValueChange = { Sfx.play(SoundEvent.TOGGLE); onToggle(day) })
                    .semantics { contentDescription = fullName },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (on) accent.contentOrWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
