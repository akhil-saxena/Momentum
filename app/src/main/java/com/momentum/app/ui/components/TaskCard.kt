package com.momentum.app.ui.components

import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.checkRing
import com.momentum.app.ui.theme.onAccentFill
import com.momentum.app.ui.theme.accentFill
import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.animation.SparkleBurst
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.TextLayoutResult
import com.momentum.app.util.formatClockTime
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.theme.cardBorder
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.ui.animation.MomentumMotion
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.raised

/**
 * Presentation model for a task rendered by [TaskCard].
 *
 * @property goalColor Hex color string (e.g. "#E88D9B") for the goal indicator dot.
 * @property recurring Recurrence label such as "daily" or "weekly"; "none" means non-recurring.
 * @property isOverdue When true and the task is incomplete, the due date is shown in the error color.
 */
data class TaskDisplayData(
    val id: String,
    val title: String,
    val isCompleted: Boolean,
    val dueDate: String?,
    val dueTime: String?,
    val goalName: String?,
    val goalColor: String?,
    val recurring: String?,
    val isOverdue: Boolean = false,
    /** Flagged as important. */
    val important: Boolean = false,
    /** Checklist items finished and in total; the total is 0 when the task has no checklist. */
    val checklistDone: Int = 0,
    val checklistTotal: Int = 0,
)

/**
 * Task list item card with a circular checkbox, animated strikethrough, and metadata row
 * (due date, recurrence badge) and a pill naming its goal. The checkbox and content areas have independent
 * click targets.
 *
 * @param task Data to display.
 * @param onToggle Called when the checkbox area is tapped.
 * @param onClick Called when the content area is tapped (opens task details).
 * @param dimmed When true, drops the shadow and applies a translucent background.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun TaskCard(
    task: TaskDisplayData,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onLongPress: () -> Unit = {},
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val strikethroughProgress = remember { Animatable(if (task.isCompleted) 1f else 0f) }
    val checkScale = remember { Animatable(if (task.isCompleted) 1f else 0f) }
    var titleLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(task.isCompleted) {
        strikethroughProgress.animateTo(
            targetValue = if (task.isCompleted) 1f else 0f,
            animationSpec = tween(durationMillis = 300),
        )
    }

    LaunchedEffect(task.isCompleted) {
        if (task.isCompleted) {
            checkScale.snapTo(0f)
            checkScale.animateTo(1f, animationSpec = MomentumMotion.bounce)
        } else {
            checkScale.snapTo(1f)
        }
    }

    val shape = Ui.card
    val rowPadding = if (AppLook.classic) 6.dp else Spacing.sm
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .bounceOnClick(0.98f)
            .then(if (dimmed) Modifier else Modifier.raised(shape)),
        shape = shape,
        border = if (dimmed) null else cardBorder(),
        color = if (dimmed) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongPress)
                .padding(start = Spacing.lg, top = rowPadding, bottom = rowPadding, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Leading mark in the goal's color, or the task color when unlinked
            val markColor = (parseHexColor(task.goalColor) ?: Hue.Tasks).let { if (task.isCompleted) it.copy(alpha = 0.5f) else it }
            // The classic look has no mark: its goal is named under the title instead.
            val classic = AppLook.classic
            if (!classic) {
                IconBadge(icon = AppIcons.resolve("check-square"), color = markColor)
                Spacer(Modifier.width(Spacing.md))
            }
            // Content area
            Column(
                modifier = Modifier
                    .weight(1f),
            ) {
                Text(
                    text = task.title,
                    // One line through each line of text, drawn in reading order, so a
                    // title that wraps is struck through properly.
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        val layout = titleLayout
                        if (strikethroughProgress.value > 0f && layout != null) {
                            val lines = layout.lineCount
                            for (line in 0 until lines) {
                                val fraction = (strikethroughProgress.value * lines - line).coerceIn(0f, 1f)
                                if (fraction <= 0f) break
                                val y = (layout.getLineTop(line) + layout.getLineBottom(line)) / 2
                                val left = layout.getLineLeft(line)
                                val right = layout.getLineRight(line)
                                drawLine(
                                    color = onSurfaceVariantColor,
                                    start = Offset(left, y),
                                    end = Offset(left + (right - left) * fraction, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }
                        }
                    },
                    onTextLayout = { titleLayout = it },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val hasSubtitle = !task.dueDate.isNullOrBlank() || task.dueTime != null ||
                    (task.recurring != null && task.recurring != "none") || task.important || task.checklistTotal > 0 ||
                    (classic && task.goalName != null)
                if (hasSubtitle) {
                    Spacer(Modifier.height(if (classic) 2.dp else Spacing.xs))
                    val muted = MaterialTheme.colorScheme.onSurfaceVariant
                    val formattedTime = task.dueTime?.let { formatClockTime(it) }
                    val displayDate = listOfNotNull(task.dueDate?.takeIf { it.isNotBlank() }, formattedTime)
                        .joinToString(" · ")
                    val dateColor = if (task.isOverdue && !task.isCompleted) MaterialTheme.colorScheme.error else muted
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        if (task.important) {
                            // The flag leads the date as one item, so the gap between them stays tight.
                            IconLabel(
                                icon = AppIcons.resolve("important"),
                                text = displayDate,
                                tint = Hue.Berry.asInk.copy(alpha = if (task.isCompleted) 0.5f else 1f),
                                textColor = dateColor,
                                iconDescription = "Important",
                                iconInset = 2.dp,
                                modifier = Modifier.alignByBaseline(),
                            )
                        } else if (displayDate.isNotEmpty()) {
                            Text(
                                displayDate, style = MaterialTheme.typography.labelSmall, color = dateColor,
                                modifier = Modifier.alignByBaseline(),
                            )
                        }
                        if (task.checklistTotal > 0) {
                            IconLabel(
                                icon = AppIcons.resolve("list"),
                                text = "${task.checklistDone}/${task.checklistTotal}",
                                modifier = Modifier.alignByBaseline(),
                            )
                        }
                        if (task.recurring != null && task.recurring != "none") {
                            IconLabel(
                                icon = AppIcons.resolve("repeat"),
                                text = task.recurring.replaceFirstChar { it.uppercase() },
                                modifier = Modifier.alignByBaseline(),
                            )
                        }
                        if (classic && task.goalName != null) {
                            GoalDot(
                                text = task.goalName, color = markColor,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                }
            }

            // The goal this task belongs to, as a pill in the goal's color
            task.goalName?.takeUnless { classic }?.let { name ->
                Spacer(Modifier.width(Spacing.sm))
                TagPill(text = name, color = markColor)
            }

            // Checkbox: accent ring when open, filled accent with a check when done
            Box(
                modifier = Modifier
                    .clip(Ui.check)
                    .toggleable(
                        value = task.isCompleted,
                        role = Role.Checkbox,
                        onValueChange = { onToggle() },
                    )
                    .semantics { contentDescription = "Done: ${task.title}" }
                    .padding(Spacing.md)
                    .size(ComponentSize.check),
                contentAlignment = Alignment.Center,
            ) {
                SparkleBurst(
                    active = task.isCompleted,
                    color = MaterialTheme.colorScheme.accentFill,
                    modifier = Modifier.fillMaxSize(),
                )
                if (task.isCompleted) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(Ui.check)
                            .background(MaterialTheme.colorScheme.accentFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            AppIcons.resolve("check"),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onAccentFill,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer {
                                    scaleX = checkScale.value
                                    scaleY = checkScale.value
                                },
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(2.dp, MaterialTheme.colorScheme.checkRing, Ui.check),
                    )
                }
            }
        }
    }
}
