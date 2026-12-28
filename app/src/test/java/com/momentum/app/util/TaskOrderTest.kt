package com.momentum.app.util

import com.momentum.app.data.model.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskOrderTest {
    private val today = "2026-12-29"

    private fun task(
        id: String, due: String? = today, priority: Int = 0, order: Int = 0, done: Boolean = false,
    ) = TaskEntity(
        id = id, title = id, dueDate = due, priority = priority, sortOrder = order,
        completedAt = if (done) today else null, createdAt = today,
    )

    @Test
    fun `overdue comes first, then today, undated and later`() {
        val sorted = listOf(
            task("later", "2027-01-05"), task("undated", null), task("today"), task("overdue", "2026-12-20"),
        ).sortedWith(TaskOrder.comparator(today))
        assertEquals(listOf("overdue", "today", "undated", "later"), sorted.map { it.id })
    }

    @Test
    fun `within a block important tasks lead, then the dragged order`() {
        val sorted = listOf(
            task("c", order = 3), task("a", order = 1), task("flagged", priority = 1, order = 9), task("b", order = 2),
        ).sortedWith(TaskOrder.comparator(today))
        assertEquals(listOf("flagged", "a", "b", "c"), sorted.map { it.id })
    }

    @Test
    fun `a neighbour is the nearest open task of the same block and importance`() {
        val list = listOf(
            task("flagged", priority = 1), task("a"), task("done", done = true), task("b"), task("later", "2027-01-05"),
        )
        assertEquals("b", TaskOrder.neighbour(list, "a", up = false, today = today)?.id)
        assertEquals("a", TaskOrder.neighbour(list, "b", up = true, today = today)?.id)
        // Not past the important task above, nor into the next block below.
        assertNull(TaskOrder.neighbour(list, "a", up = true, today = today))
        assertNull(TaskOrder.neighbour(list, "b", up = false, today = today))
    }

    @Test
    fun `a finished or unknown task has no neighbour`() {
        val list = listOf(task("a"), task("done", done = true), task("b"))
        assertNull(TaskOrder.neighbour(list, "done", up = true, today = today))
        assertNull(TaskOrder.neighbour(list, "missing", up = true, today = today))
    }
}
