package com.momentum.app.ui.screens.habits

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import com.momentum.app.ui.theme.ComponentSize
import com.momentum.app.ui.theme.contentOrWhite
import com.momentum.app.ui.theme.checkRing
import com.momentum.app.ui.theme.asInk
import com.momentum.app.ui.theme.AppLook
import com.momentum.app.ui.animation.SparkleBurst
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import com.momentum.app.ui.sound.SoundEvent
import com.momentum.app.ui.sound.Sfx
import androidx.compose.foundation.ExperimentalFoundationApi
import com.momentum.app.ui.components.IconLabel
import com.momentum.app.ui.components.SheetAction
import com.momentum.app.ui.components.ActionSheet
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.model.HabitLogEntity
import com.momentum.app.engine.HabitEngine
import com.momentum.app.engine.HabitStats
import com.momentum.app.ui.animation.bounceOnClick
import com.momentum.app.ui.components.IconBadge
import com.momentum.app.ui.components.MomentumCard
import com.momentum.app.ui.theme.AppIcons
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.ui.theme.Ui
import com.momentum.app.ui.theme.parseHexColor
import com.momentum.app.util.Haptics
import java.time.LocalDate

/** How one of the last few days went for a habit. */
enum class DayMark { DONE, MISSED, OPEN, OFF }

/** One recent day of a habit, for the row of day circles. */
data class HabitDay(val date: LocalDate, val mark: DayMark, val count: Int)

/**
 * A habit as the screens show it on one day.
 *
 * @property count Times done on that day.
 * @property scheduled Whether that day is one of the habit's days.
 * @property recent The seven days ending today, oldest first.
 */
data class HabitItem(
    val habit: HabitEntity,
    val count: Int,
    val scheduled: Boolean,
    val stats: HabitStats,
    val recent: List<HabitDay>,
) {
    val done: Boolean get() = count >= habit.targetCount
    val color: Color get() = parseHexColor(habit.color) ?: Hue.Habits

    /** "Done", "5 of 8 glasses", or what is left to say when nothing is logged. */
    fun statusText(): String = when {
        habit.targetCount > 1 -> "$count of ${habit.targetCount} ${habit.unit}".trim()
        done -> "Done"
        scheduled -> "Not done yet"
        else -> "Not scheduled"
    }
}

/**
 * Builds the view of [habit] on [date] from its logs.
 *
 * @param logs This habit's logs; other habits' rows must already be filtered out.
 * @param today The real current day; streaks are always as of today, whatever [date] is shown.
 */
fun buildHabitItem(habit: HabitEntity, logs: List<HabitLogEntity>, today: LocalDate, date: LocalDate = today): HabitItem {
    val start = runCatching { LocalDate.parse(habit.startDate) }.getOrDefault(today)
    val counts = logs.associate { it.date to it.count }
    val doneDates = logs.filter { it.count >= habit.targetCount }
        .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        .toSet()
    val recent = (6L downTo 0L).map { back ->
        val day = today.minusDays(back)
        val count = counts[day.toString()] ?: 0
        val mark = when {
            !HabitEngine.isScheduled(habit.days, start, day) -> if (count >= habit.targetCount) DayMark.DONE else DayMark.OFF
            count >= habit.targetCount -> DayMark.DONE
            day == today -> DayMark.OPEN
            else -> DayMark.MISSED
        }
        HabitDay(day, mark, count)
    }
    return HabitItem(
        habit = habit,
        count = counts[date.toString()] ?: 0,
        scheduled = HabitEngine.isScheduled(habit.days, start, date),
        stats = HabitEngine.stats(habit.days, start, doneDates, today),
        recent = recent,
    )
}

/**
 * The control that marks a habit done. A plain habit shows a ring that fills with a check; a
 * counted habit shows its progress as an arc around the count. Each tap adds one, and a tap
 * on a finished habit clears the day.
 *
 * @param onSetCount When given, pressing and holding a counted habit opens shortcuts that set
 *   the day's count directly: finish it in one go, add one, or clear it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitCheck(
    item: HabitItem,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    enabled: Boolean = true,
    onSetCount: ((Int) -> Unit)? = null,
) {
    val context = LocalContext.current
    var showShortcuts by remember { mutableStateOf(false) }
    val color = item.color
    val target = item.habit.targetCount
    val fraction by animateFloatAsState(
        targetValue = (item.count.toFloat() / target).coerceIn(0f, 1f),
        label = "habitProgress",
    )
    val fill by animateColorAsState(if (item.done) color else Color.Transparent, label = "habitFill")
    val track = MaterialTheme.colorScheme.outlineVariant
    val describe = if (target > 1) "${item.habit.name}: ${item.count} of $target" else item.habit.name

    // The count gives a small hop each time it changes.
    val hop = remember { Animatable(1f) }
    LaunchedEffect(item.count) {
        if (item.count > 0) {
            hop.snapTo(1.25f)
            hop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f))
        }
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
      // Drawn over the check and allowed to spill past it, so it sits outside the clipped box.
      SparkleBurst(active = item.done, color = color, modifier = Modifier.matchParentSize())
      Box(
        modifier = Modifier
            .matchParentSize()
            // A day that cannot be ticked (it has not happened yet) shows its check faded.
            .alpha(if (enabled) 1f else 0.4f)
            .bounceOnClick(0.88f)
            .clip(Ui.round)
            .combinedClickable(
                enabled = enabled,
                role = Role.Checkbox,
                onLongClickLabel = if (onSetCount != null && target > 1) "More ways to count it" else null,
                onLongClick = if (onSetCount != null && target > 1) {
                    { Haptics.pickup(); Sfx.play(SoundEvent.SHEET_OPEN); showShortcuts = true }
                } else null,
                onClick = {
                    when {
                        // A tap on a finished habit clears the day.
                        item.done -> { Haptics.tick(); Sfx.play(SoundEvent.TASK_UNDO) }
                        item.count + 1 >= target -> { Haptics.done(); Sfx.play(SoundEvent.HABIT_DONE) }
                        // Each step of a counted habit sounds a little higher than the last.
                        else -> {
                            Haptics.tick()
                            Sfx.play(SoundEvent.HABIT_STEP, pitch = 1f + 0.5f * (item.count + 1) / target)
                        }
                    }
                    onStep()
                },
            )
            .semantics { contentDescription = if (item.done) "Done: $describe" else "Mark done: $describe" },
        contentAlignment = Alignment.Center,
    ) {
        val classic = AppLook.classic
        // In the classic look a plain habit is ticked like a task, and a counted one has a
        // tinted disc with a plus; its count is written out beside it by the row.
        val counted = classic && target > 1 && !item.done
        val ring = MaterialTheme.colorScheme.checkRing
        // A bigger one than usual, as on the habit's own page, keeps its proportions.
        val across = if (size > 48.dp) size - 12.dp else ComponentSize.check
        if (counted) {
            Box(
                Modifier.size(across).background(color.copy(alpha = 0.24f), Ui.round),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    AppIcons.resolve("plus"), contentDescription = null, tint = color.asInk,
                    modifier = Modifier.size(across * 0.6f).graphicsLayer { scaleX = hop.value; scaleY = hop.value },
                )
            }
        } else Canvas(modifier = Modifier.size(across)) {
            val stroke = 2.5.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawCircle(color = fill, radius = this.size.minDimension / 2)
            if (!item.done) {
                drawArc(
                    color = if (target > 1) track else if (classic) ring else color.copy(alpha = 0.55f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke),
                )
                if (target > 1 && fraction > 0f) {
                    drawArc(
                        color = color,
                        startAngle = -90f, sweepAngle = 360f * fraction, useCenter = false,
                        topLeft = Offset(inset, inset), size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
        when {
            item.done -> Icon(
                AppIcons.resolve("check"), contentDescription = null,
                tint = color.contentOrWhite,
                modifier = Modifier.size(across * 0.56f).graphicsLayer { scaleX = hop.value; scaleY = hop.value },
            )
            target > 1 && !classic -> Text(
                text = item.count.toString(),
                // Three digits only fit the circle a size down.
                style = if (item.count > 99) MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp) else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (item.count > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { scaleX = hop.value; scaleY = hop.value },
            )
        }
      }
    }

    if (onSetCount != null) {
        val unit = item.habit.unit
        ActionSheet(
            visible = showShortcuts,
            title = "${item.habit.name} \u00B7 ${item.statusText()}",
            onDismiss = { showShortcuts = false },
            actions = listOfNotNull(
                SheetAction("Mark all $target $unit done".replace("  ", " "), AppIcons.resolve("check"), color = color) {
                    Haptics.done(); Sfx.play(SoundEvent.HABIT_DONE); onSetCount(target)
                }.takeIf { !item.done },
                SheetAction("Add one", AppIcons.resolve("plus"), color = color) {
                    onSetCount(item.count + 1)
                }.takeIf { item.count + 1 < target },
                SheetAction("Take one off", AppIcons.resolve("minus"), color = Hue.Sun) {
                    onSetCount(item.count - 1)
                }.takeIf { item.count > 0 },
                SheetAction("Clear the day", AppIcons.resolve("x"), destructive = true) {
                    onSetCount(0)
                }.takeIf { item.count > 0 },
            ),
        )
    }
}

/** "5 / 8" in the habit's colour, beside its check in the classic look; nothing for a plain habit. */
@Composable
fun HabitCount(item: HabitItem, modifier: Modifier = Modifier) {
    if (!AppLook.classic || item.habit.targetCount <= 1) return
    Text(
        text = "${item.count} / ${item.habit.targetCount}",
        style = MaterialTheme.typography.labelLarge,
        color = item.color.asInk,
        maxLines = 1,
        modifier = modifier.padding(end = Spacing.xs),
    )
}

/** What the classic look says under a habit's name: its streak, or else when it repeats. */
@Composable
fun HabitLine(item: HabitItem) {
    if (item.stats.currentStreak > 0) StreakLabel(item.stats.currentStreak)
    else Text(
        text = HabitEngine.describeSchedule(item.habit.days),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** A flame and "12 day streak", or nothing when there is no streak to show. */
@Composable
fun StreakLabel(days: Int, modifier: Modifier = Modifier) {
    if (days <= 0) return
    if (AppLook.classic) {
        Text(
            text = "$days day streak",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = modifier,
        )
        return
    }
    IconLabel(
        icon = AppIcons.resolve("flame"),
        text = if (days == 1) "1 day" else "$days days",
        tint = Hue.Sun.asInk,
        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * The last seven days as small circles under their weekday letters: filled when done, an
 * outline for today while it is still open, a faint dot when missed, and nothing on days the
 * habit is not scheduled.
 *
 * @param onDayClick When set, each day becomes tappable (used to fix a day after the fact).
 */
@Composable
fun RecentDays(
    days: List<HabitDay>,
    color: Color,
    modifier: Modifier = Modifier,
    dot: Dp = 10.dp,
    onDayClick: ((HabitDay) -> Unit)? = null,
) {
    val today = LocalDate.now()
    Row(
        modifier = modifier,
        // The tappable version spans its card; the compact one sits in a tight group.
        horizontalArrangement = if (onDayClick != null) Arrangement.SpaceBetween else Arrangement.spacedBy(Spacing.xs),
    ) {
        days.forEach { day ->
            val letter = day.date.dayOfWeek.name.take(1)
            val isToday = day.date == today
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = if (onDayClick != null) {
                    Modifier
                        .clip(Ui.small)
                        .clickable(onClickLabel = "Change ${day.date}") { onDayClick(day) }
                        .padding(horizontal = Spacing.xs, vertical = Spacing.xs)
                } else Modifier,
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Spacing.xs))
                val base = Modifier.size(dot).clip(Ui.round)
                Box(
                    modifier = when (day.mark) {
                        DayMark.DONE -> base.background(color)
                        DayMark.OPEN -> base.border(1.5.dp, color, Ui.round)
                        DayMark.MISSED -> base.background(MaterialTheme.colorScheme.outlineVariant)
                        DayMark.OFF -> base
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    if (day.mark == DayMark.OFF) {
                        Box(Modifier.size(3.dp).clip(Ui.round).background(MaterialTheme.colorScheme.outlineVariant))
                    }
                }
            }
        }
    }
}

/**
 * A habit in the Habits list: what it is, when it repeats, how the week went, and its check.
 */
@Composable
fun HabitCard(
    item: HabitItem,
    onStep: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSetCount: ((Int) -> Unit)? = null,
) {
    MomentumCard(modifier = modifier, padding = Spacing.lg, onClick = onClick, onLongClick = onLongClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!AppLook.classic) {
                IconBadge(icon = AppIcons.resolve(item.habit.icon), color = item.color)
                Spacer(Modifier.width(Spacing.md))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                if (AppLook.classic) HabitLine(item)
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        text = if (item.habit.targetCount > 1) item.statusText() else HabitEngine.describeSchedule(item.habit.days),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    StreakLabel(item.stats.currentStreak)
                }
            }
            Spacer(Modifier.width(Spacing.sm))
            // The room around the check is for fingers; the circle itself sits on the card's
            // margin, in line with the ones on the Tasks page.
            val shift = Modifier.offset(x = (44.dp - ComponentSize.check) / 2)
            HabitCount(item, shift)
            HabitCheck(item = item, onStep = onStep, onSetCount = onSetCount, modifier = shift)
        }
        Spacer(Modifier.height(Spacing.md))
        RecentDays(days = item.recent, color = item.color, modifier = Modifier.padding(start = if (AppLook.classic) 0.dp else 54.dp))
    }
}
