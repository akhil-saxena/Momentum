package com.momentum.app.engine

import com.momentum.app.data.dao.DailyTotal
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.model.HabitLogEntity
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReviewEngineTest {

    // A Monday-to-Sunday week; "today" is its Thursday
    private val monday = LocalDate.of(2026, 12, 21)
    private val today = monday.plusDays(3)
    private fun day(offset: Long) = monday.plusDays(offset).toString()

    private fun task(id: String, due: String? = null, done: String? = null) =
        TaskEntity(id = id, title = id, dueDate = due, completedAt = done, createdAt = day(0))
    private val goal = ProjectEntity(id = "g", name = "Run", createdAt = day(-30))
    private val habit = HabitEntity(id = "h", name = "Walk", startDate = day(-30), createdAt = day(-30))

    private fun build(
        tasks: List<TaskEntity> = emptyList(),
        totals: List<DailyTotal> = emptyList(),
        habits: List<HabitEntity> = emptyList(),
        logs: List<HabitLogEntity> = emptyList(),
        journal: List<JournalEntryEntity> = emptyList(),
    ) = ReviewEngine.build(monday, today, tasks, if (totals.isEmpty()) emptyMap() else mapOf(goal to totals), habits, logs, journal)

    @Test
    fun `tasks are counted by when they were completed and when they were due`() {
        val review = build(
            tasks = listOf(
                task("done this week", due = day(1), done = day(1)),
                task("due but open", due = day(2)),
                task("done last week", due = day(-3), done = day(-3)),
                task("old task finished this week", due = day(-9), done = day(0)),
            ),
        )
        assertEquals(2, review.tasksDone)
        assertEquals(2, review.tasksDue)
    }

    @Test
    fun `a goal shows this week against last week`() {
        val review = build(totals = listOf(DailyTotal(day(-2), 3.0), DailyTotal(day(0), 2.0), DailyTotal(day(2), 4.0)))
        val week = review.goals.single()
        assertEquals(6.0, week.amount, 0.0)
        assertEquals(3.0, week.previous, 0.0)
    }

    @Test
    fun `a goal with nothing logged in either week is left out`() {
        assertTrue(build(totals = listOf(DailyTotal(day(-20), 3.0))).goals.isEmpty())
    }

    @Test
    fun `habit days after today are not counted as missed`() {
        val review = build(habits = listOf(habit), logs = listOf(HabitLogEntity("h", day(0), 1), HabitLogEntity("h", day(2), 1)))
        val week = review.habits.single()
        assertEquals(listOf(true, false, true, false, null, null, null), week.days)
        assertEquals(2, week.done)
        assertEquals(4, week.scheduled)
        assertEquals(0.5f, review.habitRate!!, 0.0001f)
    }

    @Test
    fun `a counted habit is done only at its target`() {
        val water = habit.copy(targetCount = 8)
        val review = build(habits = listOf(water), logs = listOf(HabitLogEntity("h", day(0), 5), HabitLogEntity("h", day(1), 8)))
        assertEquals(listOf(false, true, false, false, null, null, null), review.habits.single().days)
    }

    @Test
    fun `moods line up with the days of the week`() {
        val review = build(
            journal = listOf(
                JournalEntryEntity(day(0), "a", 4, "t"), JournalEntryEntity(day(2), "b", null, "t"),
                JournalEntryEntity(day(3), "", 2, "t"), JournalEntryEntity(day(-1), "last week", 5, "t"),
            ),
        )
        assertEquals(listOf(4, null, null, 2, null, null, null), review.moods)
        assertEquals(3, review.journalDays)
        assertEquals(3f, review.averageMood!!, 0.0001f)
    }

    @Test
    fun `best day is the one most was finished on`() {
        val review = build(
            tasks = listOf(task("a", done = day(1)), task("b", done = day(1)), task("c", done = day(2))),
            habits = listOf(habit),
            logs = listOf(HabitLogEntity("h", day(2), 1)),
        )
        // Tuesday: two tasks. Wednesday: one task and the habit. A tie keeps the earlier day.
        assertEquals(monday.plusDays(1), review.bestDay)
    }

    @Test
    fun `an empty week has no rate, no mood and no best day`() {
        val review = build()
        assertTrue(review.isEmpty)
        assertNull(review.habitRate)
        assertNull(review.averageMood)
        assertNull(review.bestDay)
    }
}
