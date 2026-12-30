package com.momentum.app.ui.screens.notes

import com.momentum.app.ui.components.ChecklistEditor
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import com.momentum.app.ui.components.ChoiceGroup
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.components.MomentumCircleButton
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumTopBar
import com.momentum.app.ui.components.PlainTextField
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.util.Analytics
import com.momentum.app.util.Haptics

/**
 * Writes or edits one note: a title, the text, and optionally the goal it is about. It saves
 * itself on the way out, so there is nothing to confirm; an empty note is simply not kept.
 */
@Composable
fun NoteEditScreen(
    onNavigateBack: () -> Unit,
    viewModel: NoteEditViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("NoteEditScreen") }
    val draft by viewModel.draft.collectAsState()
    val goals by viewModel.goals.collectAsState()
    var showDelete by remember { mutableStateOf(false) }

    // Leaving the app mid-note (a call, the home button) must not lose it.
    LifecycleStartEffect(Unit) {
        onStopOrDispose { viewModel.save() }
    }

    var wantsChecklist by remember { mutableStateOf(false) }

    // A new note opens ready to type.
    val bodyFocus = remember { FocusRequester() }
    LaunchedEffect(draft.loaded) {
        if (draft.loaded && viewModel.isNew) bodyFocus.requestFocus()
    }

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = if (viewModel.isNew) "New note" else "Note",
                onBack = onNavigateBack,
                actions = {
                    if (!wantsChecklist && draft.checklist.isEmpty()) {
                        MomentumCircleButton(
                            icon = AppIcons.resolve("list"),
                            onClick = { wantsChecklist = true },
                            contentDescription = "Add a checklist",
                        )
                    }
                    MomentumCircleButton(
                        icon = AppIcons.resolve("pin"),
                        onClick = { viewModel.togglePinned() },
                        contentDescription = if (draft.pinned) "Unpin" else "Pin to top",
                        filled = draft.pinned,
                        containerColor = Hue.Sun,
                    )
                    if (!viewModel.isNew) {
                        MomentumCircleButton(
                            icon = AppIcons.resolve("trash-2"),
                            onClick = { showDelete = true },
                            contentDescription = "Delete note",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.lg),
        ) {
            PlainTextField(
                value = draft.title,
                onValueChange = viewModel::setTitle,
                placeholder = "Title",
                style = MaterialTheme.typography.headlineSmall,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.md))
            PlainTextField(
                value = draft.body,
                onValueChange = viewModel::setBody,
                placeholder = "Write something\u2026",
                modifier = Modifier.fillMaxWidth().focusRequester(bodyFocus),
            )
            // A note is words first. The checklist is there once it has been asked for, or
            // when the note already has one.
            if (wantsChecklist || draft.checklist.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.xl))
                ChecklistEditor(
                    checklist = draft.checklist,
                    onChange = viewModel::setChecklist,
                    newItem = draft.pendingStep,
                    onNewItemChange = viewModel::setPendingStep,
                )
            }
            if (goals.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.xl))
                ChoiceGroup(label = "About a goal") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        goals.forEach { goal ->
                            MomentumChip(
                                selected = draft.goalId == goal.id,
                                // Tapping the chosen goal again clears the link.
                                onClick = { viewModel.setGoal(if (draft.goalId == goal.id) null else goal.id) },
                                label = goal.name,
                                leadingIcon = AppIcons.resolve(goal.icon),
                                accentColor = parseHexColor(goal.color),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDelete) {
        MomentumDialog(
            title = "Delete this note?",
            text = "It cannot be brought back.",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = {
                Haptics.warn(); Sfx.play(SoundEvent.DELETED)
                showDelete = false
                viewModel.delete(onNavigateBack)
            },
            onDismiss = { showDelete = false },
            isDanger = true,
        )
    }
}
