package com.momentum.app.ui.screens.goals

import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.theme.parseHexColor
import androidx.compose.runtime.LaunchedEffect
import com.momentum.app.ui.components.IconLabel
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.components.ActionSheet
import com.momentum.app.util.Haptics
import androidx.compose.ui.platform.LocalContext
import com.momentum.app.ui.components.TagPill
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.theme.Ui
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.ProjectDashboardItem
import com.momentum.app.ui.components.AnimatedProgressBar
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.IconSize
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import com.momentum.app.util.formatNum

enum class ProjectAction { ARCHIVE, DELETE }

/**
 * Card composable displaying a goal's name, icon, progress bar, logged/target stats,
 * and deadline countdown. Used on the Goals dashboard in a scrollable list.
 *
 * @param item dashboard data including the project entity, total logged, and daily required message
 * @param onClick called when the card body is tapped to navigate to goal detail
 * @param onMenuAction called with [ProjectAction.ARCHIVE] or [ProjectAction.DELETE] from the long-press menu
 * @param tagName the goal's first tag, shown as a pill beside the title
 */
@Composable
fun ProjectCard(
    item: ProjectDashboardItem,
    onClick: () -> Unit,
    onMenuAction: (ProjectAction) -> Unit,
    modifier: Modifier = Modifier,
    tagName: String? = null,
    menuOnHold: Boolean = true,
    showMenu: Boolean = false,
    onMenuShown: () -> Unit = {},
) {
    val project = item.project
    val projectColor = parseHexColor(project.color) ?: MaterialTheme.colorScheme.primary

    val progress = if ((project.totalTarget ?: 0.0) > 0) {
        (item.totalLogged / project.totalTarget!!).toFloat().coerceIn(0f, 1f)
    } else 0f

    val percentText = "${(progress * 100).toInt()}%"
    val loggedText = if ((project.totalTarget ?: 0.0) > 0) {
        "${formatNum(item.totalLogged)} / ${formatNum(project.totalTarget!!)} ${project.unit}"
    } else if (item.totalLogged > 0) {
        "${formatNum(item.totalLogged)} ${project.unit}"
    } else null

    val isCompleted = (project.totalTarget ?: 0.0) > 0 && item.totalLogged >= project.totalTarget!!
    val daysText = if (project.deadline != null) {
        if (isCompleted) {
            "Reached"
        } else {
            val days = DateUtils.daysFromNow(project.deadline)
            when {
                days == 1L -> "1 day left"
                days > 1 -> "$days days left"
                days == 0L -> "Due today"
                days == -1L -> "1 day overdue"
                else -> "${-days} days overdue"
            }
        }
    } else null

    val isOverdue = daysText?.contains("overdue") == true
    // A finished goal needs no pacing advice; the engine's message is about pace, not done-ness.
    val showNudge = !isCompleted && item.requiredMessage.isNotBlank() &&
        !(progress > 0f && item.requiredMessage.contains("not started", ignoreCase = true))

    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    // A list that lets cards be dragged opens the menu itself, once a hold ends without a drag.
    LaunchedEffect(showMenu) {
        if (showMenu) {
            menuOpen = true
            onMenuShown()
        }
    }

    Box(modifier = modifier) {
    if (AppLook.classic) ClassicGoalCard(
        name = project.name,
        icon = project.icon,
        color = projectColor,
        progress = progress,
        amount = loggedText,
        deadline = daysText,
        late = isOverdue,
        tag = tagName,
        line = if (isCompleted) "Goal reached" else item.requiredMessage.takeIf { showNudge },
        onClick = onClick,
        onLongClick = { Haptics.pickup(); if (menuOnHold) menuOpen = true },
    )
    if (!AppLook.classic) MomentumCard(
        onClick = onClick,
        onLongClick = { Haptics.pickup(); if (menuOnHold) menuOpen = true },
    ) {
        // Header: tinted icon + name + menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            IconBadge(icon = AppIcons.resolve(project.icon), color = projectColor)
            Spacer(Modifier.width(Spacing.md))
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (tagName != null) {
                Spacer(Modifier.width(Spacing.sm))
                TagPill(text = tagName, color = projectColor)
            }
        }

        // Today nudge, hidden when it says "not started" but there is progress
        if (isCompleted) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = "Goal reached",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (showNudge) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = item.requiredMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(Spacing.md))

        // Deadline on the left, amount and percentage on the right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (daysText != null) {
                val deadlineColor = if (isOverdue) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                IconLabel(
                    icon = AppIcons.resolve("calendar"),
                    text = daysText,
                    tint = deadlineColor,
                    style = MaterialTheme.typography.bodySmall,
                    gap = Spacing.xs,
                    modifier = Modifier.alignByBaseline(),
                )
            } else {
                Spacer(Modifier.width(0.dp))
            }
            Text(
                text = listOfNotNull(
                    loggedText,
                    percentText.takeIf { (project.totalTarget ?: 0.0) > 0 },
                ).joinToString(" \u00B7 "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }

        Spacer(Modifier.height(Spacing.sm))

        AnimatedProgressBar(
            progress = progress,
            color = projectColor,
        )
    }
    // Archive and delete live behind a long press; both are also on the goal's edit screen.
    ActionSheet(
        visible = menuOpen,
        title = project.name,
        onDismiss = { menuOpen = false },
        actions = listOf(
            SheetAction("Archive", AppIcons.resolve("archive")) { onMenuAction(ProjectAction.ARCHIVE) },
            SheetAction("Delete", AppIcons.resolve("trash-2"), destructive = true) { onMenuAction(ProjectAction.DELETE) },
        ),
    )
    } // end Box
}

/**
 * A goal as the first version showed it: its icon in a circle of its colour, how much and how
 * long, the bar, and one line of advice in the goal's own colour.
 */
@Composable
private fun ClassicGoalCard(
    name: String,
    icon: String,
    color: Color,
    progress: Float,
    amount: String?,
    deadline: String?,
    late: Boolean,
    tag: String?,
    line: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    MomentumCard(padding = Spacing.lg, onClick = onClick, onLongClick = onLongClick) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconBadge(icon = AppIcons.resolve(icon), color = color, size = 36.dp)
            Spacer(Modifier.width(Spacing.md))
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (tag != null) {
                Spacer(Modifier.width(Spacing.sm))
                Text(
                    tag, style = MaterialTheme.typography.labelSmall, color = muted, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 112.dp),
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(amount ?: "Nothing logged yet", style = MaterialTheme.typography.bodySmall, color = muted)
            if (deadline != null) Text(
                deadline, style = MaterialTheme.typography.bodySmall,
                color = if (late) MaterialTheme.colorScheme.error else muted,
            )
        }
        Spacer(Modifier.height(Spacing.sm))
        AnimatedProgressBar(progress = progress, color = color)
        if (line != null) {
            Spacer(Modifier.height(10.dp))
            Text(line, style = MaterialTheme.typography.bodySmall, color = color.asInk)
        }
    }
}
