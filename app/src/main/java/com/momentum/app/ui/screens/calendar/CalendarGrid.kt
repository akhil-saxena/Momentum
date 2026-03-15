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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.CalendarViewMode
import com.momentum.app.data.model.DayInfo
import com.momentum.app.ui.theme.Radius
import com.momentum.app.ui.theme.Spacing
import com.momentum.app.util.DateUtils
import java.time.LocalDate

private val WEEKDAY_HEADERS = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
fun CalendarGrid(
    year: Int,
    month: Int,
    dayData: Map<String, DayInfo>,
    selectedDay: String?,
    viewMode: CalendarViewMode,
    projectColor: Color,
    onDayClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = DateUtils.getDaysInMonth(year, month)
    val firstDayOffset = DateUtils.getWeekDayIndex(days.first())
    val today = DateUtils.today()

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

        // Calendar rows
        val totalCells = firstDayOffset + days.size
        val rows = (totalCells + 6) / 7

        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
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
                            viewMode = viewMode,
                            projectColor = projectColor,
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
    viewMode: CalendarViewMode,
    projectColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Heat-map background for activity
    val activityBg = when {
        isFuture -> Color.Transparent
        info == null -> Color.Transparent
        viewMode == CalendarViewMode.PROJECT && info.hasLog -> {
            val fill = if (info.required > 0) (info.logged / info.required).toFloat().coerceIn(0f, 1f) else 1f
            projectColor.copy(alpha = 0.08f + fill * 0.2f)
        }
        viewMode == CalendarViewMode.TASKS && info.taskCount > 0 -> {
            val allDone = info.completedTaskCount == info.taskCount
            if (allDone) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f)
        }
        else -> Color.Transparent
    }

    val shape = RoundedCornerShape(Radius.sm)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else activityBg)
            .then(
                if (isToday && !isSelected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = dayNum.toString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                isToday -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}
