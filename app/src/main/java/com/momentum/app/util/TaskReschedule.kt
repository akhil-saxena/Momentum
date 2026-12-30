package com.momentum.app.util

import com.momentum.app.data.model.TaskEntity
import java.time.LocalDate

/**
 * The date rules behind "Move to today" and "Move to tomorrow".
 *
 * Moving a task changes its due date and nothing else: the time of day, the recurrence and the
 * rest stay as they were. A recurring task works out its next date from its due date when it is
 * completed, so a moved task simply repeats from its new day, the same as when the date is
 * changed by hand in the task sheet.
 */
object TaskReschedule {

    /** An open task whose due date has passed. Dates that cannot be read are never overdue. */
    fun isOverdue(task: TaskEntity, today: String): Boolean {
        if (task.completedAt != null || task.archivedAt != null) return false
        val due = parse(task.dueDate) ?: return false
        val now = parse(today) ?: return false
        return due.isBefore(now)
    }

    /** The open, overdue tasks among [tasks], in the order given. */
    fun overdue(tasks: List<TaskEntity>, today: String): List<TaskEntity> =
        tasks.filter { isOverdue(it, today) }

    /**
     * Whether "Move to today" (or tomorrow, with [date] set to tomorrow) has anything to do:
     * the task is still open and is not already due on [date]. A task with no date can be moved.
     */
    fun canMoveTo(task: TaskEntity, date: String): Boolean =
        task.completedAt == null && task.archivedAt == null && task.dueDate != date

    /** [task] due on [date], keeping its time of day. */
    fun moveTo(task: TaskEntity, date: String): TaskEntity = task.copy(dueDate = date)

    /** The day after [today], or [today] itself if it cannot be read. */
    fun tomorrow(today: String): String = parse(today)?.plusDays(1)?.toString() ?: today

    /** What to tell the user after moving [count] tasks. */
    fun movedMessage(count: Int, toTomorrow: Boolean = false): String {
        val day = if (toTomorrow) "tomorrow" else "today"
        return if (count == 1) "Moved 1 task to $day" else "Moved $count tasks to $day"
    }

    private fun parse(date: String?): LocalDate? =
        date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
}
