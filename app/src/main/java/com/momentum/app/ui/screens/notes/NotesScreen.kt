package com.momentum.app.ui.screens.notes

import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import com.momentum.app.ui.theme.asInk
import com.momentum.app.util.Checklist
import com.momentum.app.ui.components.IconLabel
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import com.momentum.app.ui.theme.LocalWindowLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.momentum.app.ui.animation.fadingEdges
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.ui.components.EmptyHint
import com.momentum.app.ui.components.EmptyState
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.components.MomentumDialog
import com.momentum.app.ui.components.MomentumLargeTopBar
import com.momentum.app.ui.components.MomentumTextField
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.components.TagPill
import com.momentum.app.ui.sound.Sfx
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.util.Analytics
import com.momentum.app.util.DateUtils
import com.momentum.app.util.Haptics
import com.momentum.app.util.NoteFormat
import com.momentum.app.ui.components.ARCHIVED_BELOW
import com.momentum.app.ui.components.ArchiveBar
import androidx.compose.ui.platform.LocalConfiguration
import com.momentum.app.ui.components.MomentumChip
import com.momentum.app.ui.screens.journal.rememberJournalPhoto
import com.momentum.app.ui.theme.Ui
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale

/**
 * The Notes side of the Tasks tab: every note, pinned ones first, with a search once there
 * are enough to need one.
 *
 * @param onOpenNote Called with a note id to open it.
 * @param onNewNote Called to start a new note.
 */
@Composable
fun NotesScreen(
    onOpenNote: (String) -> Unit,
    onNewNote: () -> Unit,
    viewModel: NotesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Analytics.screenView("NotesScreen") }
    val state by viewModel.state.collectAsState()
    val query by viewModel.query.collectAsState()
    val items = state.items
    var actionsFor by remember { mutableStateOf<NoteItem?>(null) }
    var deleting by remember { mutableStateOf<NoteItem?>(null) }
    val colorFilter by viewModel.color.collectAsState()
    var showArchived by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                MomentumLargeTopBar(
                    title = "Notes",
                    subtitle = when {
                        items == null -> " "
                        state.total == 0 && state.archived.isNotEmpty() -> "${state.archived.size} archived"
                        state.total == 0 -> "Nothing written down yet"
                        state.total == 1 -> "1 note"
                        else -> "${state.total} notes"
                    },
                )
            }
        },
    ) { padding ->
        if (items != null && state.total == 0 && state.archived.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No notes yet",
                    subtitle = "Lists, ideas, things to remember",
                    ctaText = "Write a note",
                    onCta = onNewNote,
                    icon = AppIcons.resolve("note"),
                )
            }
        } else {
            val scroll = rememberLazyStaggeredGridState()
            LazyVerticalStaggeredGrid(
                state = scroll,
                // One column on a phone, two on a tablet or an opened foldable.
                columns = StaggeredGridCells.Fixed(LocalWindowLayout.current.columns),
                modifier = Modifier.fillMaxSize().padding(padding).fadingEdges(scroll),
                contentPadding = PaddingValues(start = Spacing.screen, end = Spacing.screen, top = Spacing.sm, bottom = Ui.listBottom),
                verticalItemSpacing = Spacing.cardGap,
                horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap),
            ) {
                // A search is only worth its space once the list is longer than a screen.
                if (state.total > 4) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        MomentumTextField(
                            value = query,
                            onValueChange = viewModel::search,
                            label = "Search notes",
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                Icon(AppIcons.resolve("search"), contentDescription = null, modifier = Modifier.size(IconSize.md))
                            },
                        )
                    }
                }
                // Colours become a filter once a couple of notes have one.
                if (state.colors.isNotEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            MomentumChip(selected = colorFilter == null, onClick = { viewModel.filterBy(null) }, label = "All")
                            state.colors.forEach { choice ->
                                MomentumChip(
                                    selected = colorFilter == choice,
                                    onClick = { viewModel.filterBy(if (colorFilter == choice) null else choice) },
                                    label = choice.label,
                                    leadingIcon = AppIcons.resolve("circle"),
                                    accentColor = choice.color,
                                )
                            }
                        }
                    }
                }
                if (items != null && items.isEmpty() && (query.isNotBlank() || colorFilter != null)) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        EmptyHint(
                            if (query.isNotBlank()) "No note matches \u201C${query.trim()}\u201D."
                            else "No ${colorFilter?.label?.lowercase()} notes.",
                        )
                    }
                }
                if (items != null && state.total == 0 && query.isBlank() && colorFilter == null) {
                    item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                        Box(
                            modifier = Modifier.height((LocalConfiguration.current.screenHeightDp * 0.55f).dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            EmptyState(
                                title = "All notes are archived",
                                subtitle = ARCHIVED_BELOW,
                                ctaText = "Write a note",
                                onCta = onNewNote,
                                icon = AppIcons.resolve("archive"),
                            )
                        }
                    }
                }
                items(items.orEmpty(), key = { it.note.id }) { item ->
                    NoteCard(
                        item = item,
                        onClick = { onOpenNote(item.note.id) },
                        onLongClick = { Haptics.pickup(); actionsFor = item },
                        modifier = Modifier.animateItem(),
                    )
                }
                if (state.archived.isNotEmpty()) {
                    item(key = "archive_bar", span = StaggeredGridItemSpan.FullLine) {
                        ArchiveBar(
                            archivedCount = state.archived.size,
                            expanded = showArchived,
                            onToggle = { showArchived = !showArchived },
                            modifier = Modifier.animateItem(),
                        )
                    }
                    if (showArchived) {
                        items(state.archived, key = { "archived_${it.note.id}" }) { item ->
                            NoteCard(
                                item = item,
                                onClick = { onOpenNote(item.note.id) },
                                onLongClick = { Haptics.pickup(); actionsFor = item },
                                modifier = Modifier.animateItem().alpha(0.7f),
                            )
                        }
                    }
                }
            }
        }
    }

    actionsFor?.let { item ->
        val pinned = item.note.pinned == 1
        ActionSheet(
            visible = true,
            title = item.note.title.ifBlank { "Note" },
            onDismiss = { actionsFor = null },
            actions = buildList {
                val archived = item.note.archivedAt != null
                if (!archived) {
                    add(SheetAction(if (pinned) "Unpin" else "Pin to top", AppIcons.resolve("pin"), color = Hue.Sun) {
                        viewModel.setPinned(item.note.id, !pinned)
                    })
                }
                add(SheetAction(if (archived) "Bring back" else "Archive", AppIcons.resolve("archive")) {
                    Haptics.done()
                    viewModel.setArchived(item.note.id, !archived)
                })
                add(SheetAction("Delete", AppIcons.resolve("trash-2"), destructive = true) { deleting = item })
            },
        )
    }

    deleting?.let { item ->
        MomentumDialog(
            title = "Delete this note?",
            text = "It cannot be brought back.",
            confirmText = "Delete",
            dismissText = "Cancel",
            onConfirm = {
                Haptics.warn(); Sfx.play(SoundEvent.DELETED)
                viewModel.delete(item.note.id)
                deleting = null
            },
            onDismiss = { deleting = null },
            isDanger = true,
        )
    }
}

/** A note in the list: its title, the first lines of its text, when it changed and its goal. */
@Composable
private fun NoteCard(item: NoteItem, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val note = item.note
    val thumb = rememberJournalPhoto(note.photo, maxEdge = 600)
    MomentumCard(
        modifier = modifier, padding = Spacing.lg, onClick = onClick, onLongClick = onLongClick,
        tint = NoteColor.of(note.color)?.color,
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(120.dp).clip(Ui.field),
            )
            Spacer(Modifier.height(Spacing.md))
        }
        if (note.title.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (note.pinned == 1) PinMark()
            }
        }
        if (note.body.isNotBlank()) {
            if (note.title.isNotBlank()) Spacer(Modifier.height(Spacing.xs))
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = remember(note.body) { NoteFormat.preview(note.body) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (note.title.isBlank() && note.pinned == 1) PinMark()
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = DateUtils.formatFriendly(note.updatedAt.take(10)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
            val steps = remember(note.checklist) { Checklist.parse(note.checklist) }
            if (steps.isNotEmpty()) {
                Spacer(Modifier.width(Spacing.sm))
                IconLabel(
                    icon = AppIcons.resolve("list"),
                    text = "${steps.count { it.done }}/${steps.size}",
                    modifier = Modifier.alignByBaseline(),
                )
            }
            Spacer(Modifier.weight(1f))
            item.goalName?.let { TagPill(text = it, color = parseHexColor(item.goalColor) ?: Hue.Goals) }
        }
    }
}

@Composable
private fun PinMark() {
    Spacer(Modifier.width(Spacing.sm))
    Icon(
        AppIcons.resolve("pin"), contentDescription = "Pinned",
        tint = Hue.Sun.asInk, modifier = Modifier.size(16.dp),
    )
}
