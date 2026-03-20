package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

private val WEEKDAY_HEADERS = listOf("S", "M", "T", "W", "T", "F", "S")

/**
 * Month calendar grid composable displaying weekday headers and day cells.
 * Each cell is color-coded based on activity level (goal progress and/or tasks).
 *
 * @param year the year to render
 * @param month the month (1-12) to render
 * @param dayData map of date strings to [DayInfo] with logged/task counts
 * @param selectedDay currently selected date string, or null
 * @param onDayClick called with the date string when a day cell is tapped
 */
@Composable
fun CalendarGrid(
    year: Int,
    month: Int,
    dayData: Map<String, DayInfo>,
    selectedDay: String?,
    accentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    onDayClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = DateUtils.getDaysInMonth(year, month)
    val firstDayOffset = DateUtils.getWeekDayIndex(days.first())
    val today = DateUtils.today()
    val primaryColor = accentColor

    Column(modifier = modifier.fillMaxWidth()) {
        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            WEEKDAY_HEADERS.forEach { header ->
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(Spacing.xs))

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
                        val isFuture = DateUtils.isAfter(date, today)

                        DayCell(
                            dayNum = dayNum,
                            info = info,
                            isToday = isToday,
                            isSelected = isSelected,
                            isFuture = isFuture,
                            accentColor = primaryColor,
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
    isFuture: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Combined activity: goals + tasks
    val hasActivity = info != null && (info.hasLog || info.taskCount > 0)
    val activityLevel = when {
        isFuture || info == null -> 0
        info.goalActivityCount > 0 && info.taskCount > 0 -> 3 // both
        info.goalActivityCount > 0 -> 2 // goals only
        info.taskCount > 0 -> 1 // tasks only
        else -> 0
    }

    val activityBg = when {
        isFuture -> Color.Transparent
        activityLevel >= 2 -> accentColor.copy(alpha = 0.12f + activityLevel * 0.06f)
        activityLevel == 1 -> accentColor.copy(alpha = 0.08f)
        else -> Color.Transparent
    }

    val shape = RoundedCornerShape(Radius.sm)

    val dayLabel = buildString {
        append("Day $dayNum")
        if (isToday) append(", today")
        if (hasActivity) append(", has activity")
        if (isSelected) append(", selected")
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .then(if (isToday) Modifier.pulseOnChange(info?.logged) else Modifier)
            .clip(shape)
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else activityBg)
            .then(
                if (isToday && !isSelected) Modifier.border(1.5.dp, accentColor, shape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = dayLabel },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = dayNum.toString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                isToday -> accentColor
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}
