package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.model.HabitLogEntity
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TaskEntity
import java.time.LocalDate

/** What was logged on one goal in a week, against the week before. */
data class GoalWeek(val goal: ProjectEntity, val amount: Double, val previous: Double)

/**
 * One habit's week.
 *
 * @property days Seven entries from the first day of the week: true done, false missed, null
 *   when the habit was not scheduled or the day has not happened yet.
 */
data class HabitWeek(val habit: HabitEntity, val days: List<Boolean?>) {
    val done: Int get() = days.count { it == true }
    val scheduled: Int get() = days.count { it != null }
}

/**
 * A week summed up across everything the app tracks.
 *
 * @property tasksDue Tasks that were due in the week, done or not.
 * @property habitRate Habit days done out of habit days scheduled so far, or null if none.
 * @property moods The journal's mood for each of the seven days, null where none was given.
 * @property bestDay The day most things were finished on, or null if nothing was.
 */
data class WeekReview(
    val start: LocalDate,
    val end: LocalDate,
    val tasksDone: Int,
    val tasksDue: Int,
    val goals: List<GoalWeek>,
    val habits: List<HabitWeek>,
    val habitRate: Float?,
    val moods: List<Int?>,
    val journalDays: Int,
    val bestDay: LocalDate?,
) {
    val averageMood: Float? get() = moods.filterNotNull().takeIf { it.isNotEmpty() }?.average()?.toFloat()

    /** True when the week has nothing in it to review. */
    val isEmpty: Boolean
        get() = tasksDone == 0 && tasksDue == 0 && goals.isEmpty() && habits.all { it.scheduled == 0 } && journalDays == 0
}

/**
 * Builds the weekly review. Pure: it is handed everything it needs, so it is unit tested
 * without a database.
 */
object ReviewEngine {

    /**
     * @param start First day of the week being reviewed.
     * @param today The real current day; days after it have not happened and are left out.
     * @param goalTotals For each goal, its daily totals covering this week and the one before.
     */
    fun build(
        start: LocalDate,
        today: LocalDate,
        tasks: List<TaskEntity>,
        goalTotals: Map<ProjectEntity, List<DailyTotal>>,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>,
        journal: List<JournalEntryEntity>,
    ): WeekReview {
        val end = start.plusDays(6)
        val week = (0L..6L).map { start.plusDays(it) }
        fun inWeek(date: String?) = date != null && date >= start.toString() && date <= end.toString()

        val doneTasks = tasks.filter { inWeek(it.completedAt?.take(10)) }
        val dueTasks = tasks.filter { inWeek(it.dueDate) }

        val previousStart = start.minusDays(7).toString()
        val goals = goalTotals.map { (goal, totals) ->
            GoalWeek(
                goal = goal,
                amount = totals.filter { inWeek(it.date) }.sumOf { it.total },
                previous = totals.filter { it.date >= previousStart && it.date < start.toString() }.sumOf { it.total },
            )
        }.filter { it.amount > 0 || it.previous > 0 }.sortedByDescending { it.amount }

        val counts = habitLogs.groupBy { it.habitId }.mapValues { (_, logs) -> logs.associate { it.date to it.count } }
        val habitWeeks = habits.filter { it.archivedAt == null }.map { habit ->
            val habitStart = runCatching { LocalDate.parse(habit.startDate) }.getOrDefault(today)
            HabitWeek(
                habit = habit,
                days = week.map { day ->
                    when {
                        day.isAfter(today) || !HabitEngine.isScheduled(habit.days, habitStart, day) -> null
                        else -> (counts[habit.id]?.get(day.toString()) ?: 0) >= habit.targetCount
                    }
                },
            )
        }.filter { it.scheduled > 0 }
        val scheduled = habitWeeks.sumOf { it.scheduled }

        val entries = journal.filter { inWeek(it.date) }.associateBy { it.date }

        // The day most was finished: tasks completed plus habits done.
        val finishedPerDay = week.associateWith { day ->
            doneTasks.count { it.completedAt?.take(10) == day.toString() } +
                habitWeeks.count { it.days[week.indexOf(day)] == true }
        }
        val best = finishedPerDay.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key

        return WeekReview(
            start = start,
            end = end,
            tasksDone = doneTasks.size,
            tasksDue = dueTasks.size,
            goals = goals,
            habits = habitWeeks,
            habitRate = if (scheduled == 0) null else habitWeeks.sumOf { it.done }.toFloat() / scheduled,
            moods = week.map { entries[it.toString()]?.mood },
            journalDays = entries.size,
            bestDay = best,
        )
    }
}
