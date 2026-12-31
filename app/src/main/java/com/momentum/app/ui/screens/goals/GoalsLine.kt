package com.momentum.app.ui.screens.goals

import com.momentum.app.data.model.ProjectDashboardItem

/**
 * One line on how today stands across all goals, for the top of the Goals page in the classic
 * look. Null when there is nothing to say it about.
 */
internal fun goalsLine(goals: List<ProjectDashboardItem>): String? {
    val open = goals.filterNot { (it.project.totalTarget ?: 0.0).let { target -> target > 0 && it.totalLogged >= target } }
    if (goals.isEmpty()) return null
    if (open.isEmpty()) return if (goals.size == 1) "This goal is reached." else "Every goal here is reached."
    val due = open.filter { it.requiredToday > 0 }
    if (due.isEmpty()) return "Nothing is asked of you today. Anything you log puts you ahead."
    return todayLine(done = due.count { it.loggedToday >= it.requiredToday }, due = due.size)
}

/** @param due goals that ask for something today; @param done how many of those have had it. */
internal fun todayLine(done: Int, due: Int): String = when {
    done >= due -> if (due == 1) "Today's goal is done." else "All ${spell(due)} goals are done for today."
    done == 0 -> if (due == 1) "One goal would like some time today." else "${spell(due).cap()} goals would like some time today."
    else -> "${spell(done).cap()} of ${spell(due)} goals ${if (done == 1) "is" else "are"} done for today."
}

private val words = listOf("no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten")

private fun spell(n: Int) = words.getOrElse(n) { n.toString() }

private fun String.cap() = replaceFirstChar { it.uppercase() }
