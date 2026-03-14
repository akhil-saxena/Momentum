package com.momentum.app.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.momentum.app.data.model.CalendarViewMode
import com.momentum.app.data.model.DayInfo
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
    val firstDayOffset = DateUtils.getWeekDayIndex(days.first()) // 0=Sunday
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

        Spacer(Modifier.height(4.dp))

        // Calendar rows
        val totalCells = firstDayOffset + days.size
        val rows = (totalCells + 6) / 7

        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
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
    viewMode: CalendarViewMode,
    projectColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isToday -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = dayNum.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = if (isToday) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
        )

        // Today dot
        if (isToday) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }

        // Indicator
        if (info != null) {
            when (viewMode) {
                CalendarViewMode.PROJECT -> {
                    if (info.hasLog) {
                        val fillRatio = if (info.required > 0) {
                            (info.logged / info.required).toFloat().coerceIn(0f, 1f)
                        } else 1f
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(projectColor.copy(alpha = 0.3f + fillRatio * 0.7f)),
                        )
                    }
                }
                CalendarViewMode.TASKS -> {
                    if (info.taskCount > 0) {
                        val allDone = info.completedTaskCount == info.taskCount
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (allDone) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                ),
                        )
                    }
                }
            }
        }
    }
}
