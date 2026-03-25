package com.momentum.app.ui.screens.calendar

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

    // Parse stripe colors, filtering out intensity 0
    val parsedStripes = stripes.filter { it.intensity > 0 }.mapNotNull { stripe ->
        try {
            Color(android.graphics.Color.parseColor(stripe.color)) to stripe.intensity
        } catch (_: Exception) { null }
    }

    // Primary color for text: first stripe color or accent
    val dayColor = parsedStripes.firstOrNull()?.first ?: accentColor

    val shape = RoundedCornerShape(Radius.sm)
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
        if (isSelected) append(", selected")
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .then(if (isToday) Modifier.pulseOnChange(info?.logged) else Modifier)
            .clip(shape)
            .drawBehind {
                if (parsedStripes.isEmpty()) return@drawBehind
                val stripeWidth = size.width / parsedStripes.size
                parsedStripes.forEachIndexed { i, (color, intensity) ->
                    val alpha = when {
                        isSelected && intensity == 2 -> 0.30f
                        isSelected && intensity == 1 -> 0.16f
                        intensity == 2 -> 0.22f
                        intensity == 1 -> 0.10f
                        else -> 0f
                    }
                    drawRect(
                        color = color.copy(alpha = alpha),
                        topLeft = Offset(stripeWidth * i, 0f),
                        size = Size(stripeWidth, size.height),
                    )
                }
            }
            .then(
                if (isToday && !isSelected) Modifier.border(1.5.dp, dayColor, shape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = dayLabel },
    ) {
        // Day number
        Text(
            text = dayNum.toString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = when {
                isSelected -> dayColor
                isToday -> dayColor
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.align(Alignment.Center),
        )

        // Task dots row at bottom
        if (dots.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dots.forEach { dot ->
                    val dotColor = dot.color?.let { hex ->
                        try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { null }
                    } ?: onSurfaceVariant
                    val dotSize = if (dot.isOverflow) 2.dp else 4.dp

                    if (dot.isOverflow) {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .background(onSurfaceVariant, CircleShape),
                        )
                    } else if (dot.completed) {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .background(dotColor, CircleShape),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .border(1.dp, dotColor, CircleShape),
                        )
                    }
                }
            }
        }
    }
}
