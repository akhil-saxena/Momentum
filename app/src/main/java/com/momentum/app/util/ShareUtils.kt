package com.momentum.app.util

import android.content.Context
import android.content.Intent

object ShareUtils {

    /**
     * Shares a clean, minimal goal progress update.
     * Just the essentials — what you're working on and how far along you are.
     */
    fun shareGoalProgress(
        context: Context,
        name: String,
        totalLogged: Double,
        totalTarget: Double?,
        unit: String,
        streak: Int = 0,
        startDate: String? = null,
        deadline: String? = null,
        milestonesDone: Int = 0,
        milestonesTotal: Int = 0,
    ) {
        val lines = mutableListOf<String>()

        lines.add(name)

        if ((totalTarget ?: 0.0) > 0) {
            val pct = ((totalLogged / totalTarget!!) * 100).toInt().coerceAtMost(100)
            lines.add("${formatNum(totalLogged)} / ${formatNum(totalTarget)} $unit ($pct%)")
        } else {
            lines.add("${formatNum(totalLogged)} $unit logged")
        }

        lines.add("")
        lines.add("Tracked with Momentum")

        val text = lines.joinToString("\n")

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share progress"))
    }

    fun shareWeeklySummary(
        context: Context,
        totalLogged: Double,
        unit: String,
        streakMax: Int,
        goalCount: Int,
    ) {
        val text = "${formatNum(totalLogged)} $unit across $goalCount ${if (goalCount == 1) "goal" else "goals"} this week\n\nTracked with Momentum"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share weekly summary"))
    }
}
