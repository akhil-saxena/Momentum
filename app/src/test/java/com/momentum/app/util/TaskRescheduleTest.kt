package com.momentum.app.util

import com.momentum.app.data.model.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskRescheduleTest {
    private val today = "2026-12-30"

    private fun task(
        id: String = "t",
        dueDate: String? = null,
        dueTime: String? = null,
        recurring: String? = null,
        completedAt: String? = null,
        archivedAt: String? = null,
    ) = TaskEntity(
        id = id, title = "Task $id", dueDate = dueDate, dueTime = dueTime, recurring = recurring,
        completedAt = completedAt, archivedAt = archivedAt, createdAt = "2026-12-01",
    )

    @Test
    fun `a task due before today is overdue`() {
        assertTrue(TaskReschedule.isOverdue(task(dueDate = "2026-12-29"), today))
        assertTrue(TaskReschedule.isOverdue(task(dueDate = "2025-01-01"), today))
    }

    @Test
    fun `a task due today or later, or with no date, is not overdue`() {
        assertFalse(TaskReschedule.isOverdue(task(dueDate = today), today))
        assertFalse(TaskReschedule.isOverdue(task(dueDate = "2026-12-31"), today))
        assertFalse(TaskReschedule.isOverdue(task(dueDate = null), today))
    }

    @Test
    fun `completed and archived tasks are never overdue`() {
        assertFalse(TaskReschedule.isOverdue(task(dueDate = "2026-12-01", completedAt = today), today))
        assertFalse(TaskReschedule.isOverdue(task(dueDate = "2026-12-01", archivedAt = today), today))
    }

    @Test
    fun `a date that cannot be read is not overdue`() {
        assertFalse(TaskReschedule.isOverdue(task(dueDate = "soon"), today))
        assertFalse(TaskReschedule.isOverdue(task(dueDate = "2026-12-01"), "not a date"))
    }

    @Test
    fun `overdue keeps only the late open tasks, in order`() {
        val tasks = listOf(
            task("a", dueDate = "2026-12-28"),
            task("b", dueDate = today),
            task("c", dueDate = "2026-12-20", completedAt = today),
            task("d", dueDate = "2026-11-02"),
            task("e"),
        )
        assertEquals(listOf("a", "d"), TaskReschedule.overdue(tasks, today).map { it.id })
    }

    @Test
    fun `moving changes the date and keeps the time and recurrence`() {
        val before = task(dueDate = "2026-12-20", dueTime = "17:30", recurring = "weekly")
        val after = TaskReschedule.moveTo(before, today)
        assertEquals(today, after.dueDate)
        assertEquals("17:30", after.dueTime)
        assertEquals("weekly", after.recurring)
        assertEquals(before.copy(dueDate = today), after)
    }

    @Test
    fun `a task can be moved to a day it is not already due on`() {
        assertTrue(TaskReschedule.canMoveTo(task(dueDate = "2026-12-20"), today))
        assertTrue(TaskReschedule.canMoveTo(task(dueDate = null), today))
        assertTrue(TaskReschedule.canMoveTo(task(dueDate = "2027-01-05"), today))
        assertFalse(TaskReschedule.canMoveTo(task(dueDate = today), today))
    }

    @Test
    fun `a finished or archived task cannot be moved`() {
        assertFalse(TaskReschedule.canMoveTo(task(dueDate = "2026-12-20", completedAt = today), today))
        assertFalse(TaskReschedule.canMoveTo(task(dueDate = "2026-12-20", archivedAt = today), today))
    }

    @Test
    fun `tomorrow crosses the end of a month and a year`() {
        assertEquals("2026-12-31", TaskReschedule.tomorrow(today))
        assertEquals("2027-01-01", TaskReschedule.tomorrow("2026-12-31"))
        assertEquals("2028-02-29", TaskReschedule.tomorrow("2028-02-28"))
    }

    @Test
    fun `the message counts one task or several`() {
        assertEquals("Moved 1 task to today", TaskReschedule.movedMessage(1))
        assertEquals("Moved 4 tasks to today", TaskReschedule.movedMessage(4))
        assertEquals("Moved 1 task to tomorrow", TaskReschedule.movedMessage(1, toTomorrow = true))
    }
}
