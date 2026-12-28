package com.momentum.app.util

import com.momentum.app.data.model.TaskEntity

/**
 * The one order tasks are listed in, shared by the Tasks tab and the Tasks widget so the two
 * never disagree: overdue, then today, then undated, then later; within each, important
 * tasks first, then the order they were dragged into, then by date.
 */
object TaskOrder {

    /** Which block of the list a task falls in: 0 overdue, 1 today, 2 undated, 3 later. */
    fun group(task: TaskEntity, today: String): Int {
        val due = task.dueDate
        return when {
            due == null -> 2
            DateUtils.isBefore(due, today) -> 0
            due == today -> 1
            else -> 3
        }
    }

    fun comparator(today: String): Comparator<TaskEntity> =
        compareBy<TaskEntity> { group(it, today) }
            .thenByDescending { it.priority }
            .thenBy { it.sortOrder }
            .thenBy { it.dueDate ?: "" }

    /**
     * The task one place above or below [id] that it can change places with: the nearest open
     * task in the same block and of the same importance. Null at either end, or if [id] is
     * done or missing.
     *
     * @param ordered the tasks in listed order
     */
    fun neighbour(ordered: List<TaskEntity>, id: String, up: Boolean, today: String): TaskEntity? {
        val index = ordered.indexOfFirst { it.id == id }
        val task = ordered.getOrNull(index) ?: return null
        if (task.completedAt != null) return null
        val candidates = if (up) ordered.subList(0, index).asReversed() else ordered.subList(index + 1, ordered.size)
        return candidates.firstOrNull {
            it.completedAt == null && group(it, today) == group(task, today) && it.priority == task.priority
        }
    }
}
