package com.momentum.app.ui.screens.notes

import com.momentum.app.ui.theme.content
import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.components.ChecklistEditor
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.components.FormattedTextField
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.screens.journal.JournalPhotoSection
import com.momentum.app.ui.theme.Ui
import com.momentum.app.util.NoteFormat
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
 * The note editor: a title and words, with whatever else the note has been given below them
 * (a picture, a checklist, a colour, a goal). There is no save button; it saves on leaving.
 *
 * A bar above the keyboard holds what can be added to the text and to the note.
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
    var showMore by remember { mutableStateOf(false) }
    var wantsChecklist by remember { mutableStateOf(false) }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setPhoto(uri)
    }

    // Leaving the app mid-note (a call, the home button) must not lose it.
    LifecycleStartEffect(Unit) {
        onStopOrDispose { viewModel.save() }
    }

    // The text is held with its cursor, so the bar can change the line being written.
    var body by remember { mutableStateOf(TextFieldValue("")) }
    LaunchedEffect(draft.loaded) {
        if (draft.loaded) body = TextFieldValue(draft.body, TextRange(draft.body.length))
    }
    fun setBody(next: TextFieldValue) {
        body = next
        viewModel.setBody(next.text)
    }
    fun format(kind: NoteFormat.Kind) {
        val edit = NoteFormat.toggle(body.text, body.selection.start, kind)
        setBody(TextFieldValue(edit.text, TextRange(edit.cursor)))
    }

    // A new note opens ready to type.
    val bodyFocus = remember { FocusRequester() }
    LaunchedEffect(draft.loaded) {
        if (draft.loaded && viewModel.isNew) bodyFocus.requestFocus()
    }

    Scaffold(
        topBar = {
            MomentumTopBar(
                title = if (viewModel.isNew) "New note" else "Note",
                subtitle = if (draft.archived) "Archived" else null,
                onBack = onNavigateBack,
                actions = {
                    if (!draft.archived) {
                        MomentumCircleButton(
                            icon = AppIcons.resolve("pin"),
                            onClick = { viewModel.togglePinned() },
                            contentDescription = if (draft.pinned) "Unpin" else "Pin to top",
                            // The classic look's header has bare icons only: a pinned note's
                            // turns amber, as its pin does in the list.
                            filled = draft.pinned && !AppLook.classic,
                            containerColor = Hue.Sun,
                            tint = when {
                                !AppLook.classic -> if (draft.pinned) Hue.Sun.content else MaterialTheme.colorScheme.onSurface
                                draft.pinned -> Hue.Sun.asInk
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    MomentumCircleButton(
                        icon = AppIcons.resolve("more-horizontal"),
                        onClick = { showMore = true },
                        contentDescription = "More actions",
                    )
                },
            )
        },
        bottomBar = {
            // Sits on the keyboard while typing, and at the foot of the screen otherwise.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MomentumCircleButton(AppIcons.resolve("heading"), { format(NoteFormat.Kind.HEADING) }, contentDescription = "Heading", size = 42.dp)
                MomentumCircleButton(AppIcons.resolve("list"), { format(NoteFormat.Kind.BULLET) }, contentDescription = "Bullet list", size = 42.dp)
                MomentumCircleButton(AppIcons.resolve("list-numbered"), { format(NoteFormat.Kind.NUMBERED) }, contentDescription = "Numbered list", size = 42.dp)
                Spacer(Modifier.weight(1f))
                if (!wantsChecklist && draft.checklist.isEmpty()) {
                    MomentumCircleButton(AppIcons.resolve("check-square"), { wantsChecklist = true }, contentDescription = "Add a checklist", size = 42.dp)
                }
                if (draft.photo == null) {
                    MomentumCircleButton(
                        AppIcons.resolve("image"),
                        { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        contentDescription = "Add a photo", size = 42.dp,
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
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
            FormattedTextField(
                value = body,
                onValueChange = { next ->
                    // Enter at the end of a list line carries the list on.
                    val carried = NoteFormat.continueList(body.text, next.text, next.selection.start)
                    setBody(if (carried != null) TextFieldValue(carried.text, TextRange(carried.cursor)) else next)
                },
                placeholder = "Write something\u2026",
                modifier = Modifier.fillMaxWidth().focusRequester(bodyFocus),
            )
            if (draft.photo != null) {
                Spacer(Modifier.height(Spacing.lg))
                JournalPhotoSection(photo = draft.photo, onPick = {}, onRemove = viewModel::removePhoto)
            }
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
            Spacer(Modifier.height(Spacing.xl))
            ChoiceGroup(label = "Colour") {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(color = null, label = "No colour", selected = draft.color == null) { viewModel.setColor(null) }
                    NoteColor.entries.forEach { choice ->
                        ColorDot(choice.color, choice.label, selected = draft.color == choice.name) { viewModel.setColor(choice) }
                    }
                }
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

    ActionSheet(
        visible = showMore,
        title = draft.title.ifBlank { "Note" },
        onDismiss = { showMore = false },
        actions = buildList {
            add(SheetAction("Turn into a task", AppIcons.resolve("check-circle"), color = Hue.Tasks) {
                viewModel.makeTask { made ->
                    if (made) { Haptics.done(); Sfx.play(SoundEvent.CREATED) }
                    Toast.makeText(
                        context, if (made) "Task added. The note is kept." else "Write something first", Toast.LENGTH_SHORT,
                    ).show()
                }
            })
            if (!viewModel.isNew || draft.title.isNotBlank() || draft.body.isNotBlank()) {
                add(SheetAction(if (draft.archived) "Bring back" else "Archive", AppIcons.resolve("archive")) {
                    Haptics.done()
                    viewModel.setArchived(!draft.archived) { if (!draft.archived) onNavigateBack() }
                })
            }
            if (!viewModel.isNew) {
                add(SheetAction("Delete", AppIcons.resolve("trash-2"), destructive = true) { showDelete = true })
            }
        },
    )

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

/** One choice of colour: a filled disc, ringed when it is the one chosen. */
@Composable
private fun ColorDot(color: Color?, label: String, selected: Boolean, onClick: () -> Unit) {
    val ring = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    Box(
        modifier = Modifier
            .size(36.dp)
            .border(2.dp, ring, Ui.round)
            .padding(5.dp)
            .background(color ?: MaterialTheme.colorScheme.surfaceContainerHighest, Ui.round)
            .then(if (color == null) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, Ui.round) else Modifier)
            .clip(Ui.round)
            .clickable(onClickLabel = label, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label; this.selected = selected },
    )
}
