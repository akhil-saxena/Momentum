package com.momentum.app.util

import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object ShareUtils {

    /**
     * Shares a rich, well-formatted goal progress card.
     * Adapts content based on what data is available — never shows empty fields.
     */
    fun shareGoalProgress(
        context: Context,
        name: String,
        totalLogged: Double,
        totalTarget: Double?,
        unit: String,
        streak: Int,
        startDate: String? = null,
        deadline: String? = null,
        milestonesDone: Int = 0,
        milestonesTotal: Int = 0,
    ) {
        val lines = mutableListOf<String>()

        // Title
        lines.add("$name")
        lines.add("")

        // Progress line
        if ((totalTarget ?: 0.0) > 0) {
            val pct = ((totalLogged / totalTarget!!) * 100).toInt().coerceAtMost(100)
            val bar = buildProgressBar(pct)
            lines.add("$bar ${pct}%")
            lines.add("${formatNum(totalLogged)} / ${formatNum(totalTarget)} $unit")
        } else {
            lines.add("${formatNum(totalLogged)} $unit logged")
        }

        // Streak
        if (streak > 0) {
            lines.add("")
            val fire = when {
                streak >= 30 -> "\uD83D\uDD25\uD83D\uDD25\uD83D\uDD25"
                streak >= 7 -> "\uD83D\uDD25\uD83D\uDD25"
                else -> "\uD83D\uDD25"
            }
            lines.add("$fire ${streak}-day streak")
        }

        // Milestones
        if (milestonesTotal > 0) {
            lines.add("\uD83C\uDFC1 $milestonesDone/$milestonesTotal milestones hit")
        }

        // Timeline
        if (deadline != null) {
            val today = LocalDate.now()
            val deadlineDate = LocalDate.parse(deadline)
            val daysLeft = ChronoUnit.DAYS.between(today, deadlineDate)
            val dateFormatted = deadlineDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
            if (daysLeft > 0) {
                lines.add("\uD83D\uDCC5 $daysLeft days left (due $dateFormatted)")
            } else if (daysLeft == 0L) {
                lines.add("\uD83D\uDCC5 Due today!")
            }
        }

        // Days active
        if (startDate != null) {
            val start = LocalDate.parse(startDate)
            val daysActive = ChronoUnit.DAYS.between(start, LocalDate.now())
            if (daysActive > 0) {
                lines.add("\uD83D\uDCC8 Active for $daysActive days")
            }
        }

        lines.add("")
        lines.add("Tracked with Momentum")

        val text = lines.joinToString("\n")

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Progress"))
    }

    fun shareWeeklySummary(
        context: Context,
        totalLogged: Double,
        unit: String,
        streakMax: Int,
        goalCount: Int,
    ) {
        val lines = mutableListOf<String>()

        lines.add("My Week in Review")
        lines.add("")
        lines.add("${formatNum(totalLogged)} $unit across $goalCount ${if (goalCount == 1) "goal" else "goals"}")
        if (streakMax > 0) {
            lines.add("\uD83D\uDD25 Best streak: $streakMax days")
        }
        lines.add("")
        lines.add("Tracked with Momentum")

        val text = lines.joinToString("\n")

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Weekly Summary"))
    }

    /**
     * Builds a visual text progress bar: [████████░░] style
     */
    private fun buildProgressBar(percent: Int): String {
        val filled = (percent / 10).coerceIn(0, 10)
        val empty = 10 - filled
        return "\u2588".repeat(filled) + "\u2591".repeat(empty)
    }
}
