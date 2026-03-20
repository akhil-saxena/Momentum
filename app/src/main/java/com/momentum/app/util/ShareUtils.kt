package com.momentum.app.util

import android.content.Context
import android.content.Intent

object ShareUtils {
    fun shareGoalProgress(
        context: Context,
        name: String,
        totalLogged: Double,
        totalTarget: Double?,
        unit: String,
        streak: Int,
    ) {
        val progress = if ((totalTarget ?: 0.0) > 0) {
            val pct = ((totalLogged / totalTarget!!) * 100).toInt()
            "$pct% complete (${formatNum(totalLogged)} / ${formatNum(totalTarget)} $unit)"
        } else {
            "${formatNum(totalLogged)} $unit logged"
        }

        val streakText = if (streak > 0) " \uD83D\uDD25 ${streak}-day streak!" else ""

        val text = "\uD83C\uDFAF $name\n$progress$streakText\n\nTracked with Momentum"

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
        val streakText = if (streakMax > 0) "\uD83D\uDD25 ${streakMax}-day streak\n" else ""
        val text = "\uD83D\uDCCA Weekly Progress\n${formatNum(totalLogged)} $unit logged across $goalCount goals\n$streakText\nTracked with Momentum"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Weekly Summary"))
    }
}
