package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.platform.LocalDensity
import com.momentum.app.ui.theme.LocalWeekStart
import androidx.compose.foundation.layout.offset
import com.momentum.app.ui.theme.Hue
import com.momentum.app.ui.theme.AppIcons
import androidx.compose.material3.Icon
import com.momentum.app.ui.theme.Ui
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.DayInfo
import com.momentum.app.ui.animation.pulseOnChange
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import java.time.LocalDate

/** Weekday initials starting from Sunday; rotated to the chosen first day when drawn. */
private val WEEKDAY_HEADERS = listOf("S", "M", "T", "W", "T", "F", "S")

/**
 * Month calendar grid composable displaying weekday headers and day cells.
 * Each cell shows intensity-colored stripes for logged progress and task dots.
 *
 * @param year the year to render
 * @param month the month (1-12) to render
 * @param dayData map of date strings to [DayInfo] with stripes and task dots
 * @param selectedDay currently selected date string, or null
 * @param onDayClick called with the date string when a day cell is tapped
 */
@Composable
fun CalendarGrid(
    year: Int,
    month: Int,
    dayData: Map<String, DayInfo>,
    selectedDay: String?,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onDayClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = DateUtils.getDaysInMonth(year, month)
    // Columns start on the user's first day of the week (0 = Sunday, 1 = Monday)
    val startIndex = LocalWeekStart.current.value % 7
    val firstDayOffset = (DateUtils.getWeekDayIndex(days.first()) - startIndex + 7) % 7
    val today = DateUtils.today()

    Column(modifier = modifier.fillMaxWidth()) {
        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            (0..6).map { WEEKDAY_HEADERS[(it + startIndex) % 7] }.forEach { header ->
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(Spacing.sm))

        val totalCells = firstDayOffset + days.size
        val rows = (totalCells + 6) / 7

        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (col in 0..6) {
                    val index = row * 7 + col - firstDayOffset
                    if (index in days.indices) {
                        val date = days[index]
                        val info = dayData[date]
                        val dayNum = LocalDate.parse(date).dayOfMonth
                        val isToday = date == today
                        val isSelected = date == selectedDay

                        DayCell(
                            dayNum = dayNum,
                            info = info,
                            isToday = isToday,
                            isSelected = isSelected,
                            accentColor = accentColor,
                            onClick = { onDayClick(date) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    dayNum: Int,
    info: DayInfo?,
    isToday: Boolean,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stripes = info?.goalStripes ?: emptyList()
    val dots = info?.taskDots ?: emptyList()
    val habitCount = info?.habitCount ?: 0

    // Parse stripe colors, filtering out intensity 0
    val parsedStripes = stripes.filter { it.intensity > 0 }.mapNotNull { stripe ->
        try {
            Color(android.graphics.Color.parseColor(stripe.color)) to stripe.intensity
        } catch (_: Exception) { null }
    }

    // Primary color for text: first stripe color or accent
    val dayColor = parsedStripes.firstOrNull()?.first ?: accentColor

    val shape = Ui.small
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    // Accessibility label
    val dayLabel = buildString {
        append("Day $dayNum")
        if (isToday) append(", today")
        if (parsedStripes.isNotEmpty()) {
            val anyFull = stripes.any { it.intensity == 2 }
            append(if (anyFull) ", progress met target" else ", partial progress")
        }
        if (dots.isNotEmpty()) {
            val completed = dots.count { it.completed && !it.isOverflow }
            val total = info?.taskCount ?: dots.size
            append(", $completed of $total tasks completed")
        }
        if (habitCount > 0) append(", ${info?.habitsDone ?: 0} of $habitCount habits done")
        if (isSelected) append(", selected")
    }

    val hasMarkers = parsedStripes.isNotEmpty() || (info?.taskCount ?: 0) > 0 || habitCount > 0
    val today = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .then(if (isToday) Modifier.pulseOnChange(info?.logged) else Modifier)
            .clip(shape)
            .then(
                when {
                    isSelected -> Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                    isToday -> Modifier.border(1.5.dp, today, shape)
                    else -> Modifier
                }
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = dayLabel },
    ) {
        // Day number; sits a little higher when markers share the cell
        Text(
            text = dayNum.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                isToday -> today
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = if (hasMarkers) (-4).dp else 0.dp),
        )

        // Markers: shape says what it is, color says which, fill says whether it is done.
        // A circle is goal progress (filled once the day's target is met); a square is tasks
        // (filled once all are complete); a diamond is habits (filled once all are done).
        if (hasMarkers) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                parsedStripes.take(3).forEach { (color, intensity) ->
                    DayMarker(color = color, filled = intensity == 2, shape = CircleShape)
                }
                val taskCount = info?.taskCount ?: 0
                if (taskCount > 0) {
                    DayMarker(
                        color = Hue.Tasks,
                        filled = (info?.completedTaskCount ?: 0) >= taskCount,
                        shape = RoundedCornerShape(2.dp),
                    )
                }
                if (habitCount > 0) {
                    DayMarker(
                        color = Hue.Grape,
                        filled = (info?.habitsDone ?: 0) >= habitCount,
                        shape = Diamond,
                    )
                }
            }
        }
    }
}

/** A square stood on its corner: the marker for habits. */
private val Diamond = GenericShape { size, _ ->
    moveTo(size.width / 2, 0f)
    lineTo(size.width, size.height / 2)
    lineTo(size.width / 2, size.height)
    lineTo(0f, size.height / 2)
    close()
}

/** One 6dp marker in a calendar cell: solid when done, outlined when not. */
@Composable
private fun DayMarker(color: Color, filled: Boolean, shape: androidx.compose.ui.graphics.Shape) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .then(
                if (filled) Modifier.background(color, shape)
                else Modifier.border(1.5.dp, color, shape)
            ),
    )
}

/** Explains the calendar's day markers. Shown once under the month grid. */
@Composable
fun CalendarLegend(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendItem("Goals") { DayMarker(MaterialTheme.colorScheme.primary, true, CircleShape) }
        LegendItem("Tasks") { DayMarker(Hue.Tasks, true, RoundedCornerShape(2.dp)) }
        LegendItem("Habits") { DayMarker(Hue.Grape, true, Diamond) }
        LegendItem("Open") { DayMarker(MaterialTheme.colorScheme.onSurfaceVariant, false, CircleShape) }
    }
}

@Composable
private fun LegendItem(label: String, marker: @Composable () -> Unit) {
    val style = MaterialTheme.typography.labelSmall
    // Centring on the text's line box puts the marker level with the capitals, which reads as
    // too high beside mostly lowercase words. Nudging it down by a fraction of the font size
    // lines it up with the middle of the lowercase letters instead.
    val nudge = with(LocalDensity.current) { (style.fontSize * 0.14f).toDp() }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Box(modifier = Modifier.offset(y = nudge)) { marker() }
        Text(label, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
