package com.momentum.app.util

import androidx.room.withTransaction
import com.momentum.app.data.db.MomentumDatabase
import com.momentum.app.data.model.HabitEntity
import com.momentum.app.data.model.HabitLogEntity
import com.momentum.app.data.model.JournalEntryEntity
import com.momentum.app.data.model.NoteEntity
import com.momentum.app.data.model.LogEntity
import com.momentum.app.engine.HabitEngine
import com.momentum.app.data.model.MilestoneEntity
import com.momentum.app.data.model.ProjectEntity
import com.momentum.app.data.model.ProjectTagMap
import com.momentum.app.data.model.SettingsEntity
import com.momentum.app.data.model.TagEntity
import com.momentum.app.data.model.TaskEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Fills the database with a demo dataset for screenshots and manual testing.
 *
 * The data is chosen so that every visual state appears somewhere: goals that are ahead,
 * behind, finished and archived; a live streak and a broken one; tasks that are overdue,
 * timed, recurring, linked to a goal, completed and archived; tags and milestones; habits
 * that are done, part-done, due, broken and archived; notes that are pinned, linked to a
 * goal and untitled; and a few days of journal with and without a mood.
 * Dates are relative to today, so the dataset always looks current.
 *
 * It **replaces everything in the database**. It is only reachable from a debug build, via
 * the `demo_data` launch extra handled in MainActivity.
 */
@Singleton
class SampleDataSeeder @Inject constructor(
    private val database: MomentumDatabase,
) {
    private fun id() = UUID.randomUUID().toString()

    suspend fun seedDemo() {
        val today = LocalDate.now()
        val random = Random(42) // fixed seed: the same picture on every run
        val projects = database.projectDao()
        val logs = database.logDao()
        val tasks = database.taskDao()
        val milestones = database.milestoneDao()
        val tags = database.tagDao()
        val settings = database.settingsDao()

        database.withTransaction {
            database.clearAllTables()

            // ── Tags ────────────────────────────────────────────────────
            val learning = TagEntity(id(), "Learning", "#3D8FD9", today.toString())
            val health = TagEntity(id(), "Health", "#3FA066", today.toString())
            val work = TagEntity(id(), "Work", "#E8607A", today.toString())
            val money = TagEntity(id(), "Money", "#E99A2B", today.toString())
            listOf(learning, health, work, money).forEach { tags.upsert(it) }

            fun goal(
                name: String, icon: String, color: String, unit: String, target: Double,
                startedDaysAgo: Long, deadlineInDays: Long?, tag: TagEntity, archived: Boolean = false,
            ): ProjectEntity {
                val start = today.minusDays(startedDaysAgo)
                val project = ProjectEntity(
                    id = id(), name = name, icon = icon, color = color, totalTarget = target,
                    startDate = start.toString(), deadline = deadlineInDays?.let { today.plusDays(it).toString() },
                    planningMode = "smart", unit = unit, archived = if (archived) 1 else 0,
                    createdAt = start.toString(),
                )
                return project
            }
            suspend fun save(project: ProjectEntity, tag: TagEntity) {
                projects.upsert(project)
                tags.addTagMapping(ProjectTagMap(project.id, tag.id))
            }
            suspend fun log(project: ProjectEntity, daysAgo: Long, amount: Double, note: String = "") {
                val date = today.minusDays(daysAgo).toString()
                logs.upsert(LogEntity(id(), project.id, date, amount, note, project.unit, date))
            }

            // ── Goal: a live streak, partly done today ──────────────────
            val run = goal("Run 400 km", "activity", "#3FA066", "km", 400.0, 130, 60, health)
            save(run, health)
            for (d in 130L downTo 10L) if (random.nextInt(4) != 0) log(run, d, listOf(2.0, 3.0, 3.0, 4.0).random(random))
            for (d in 9L downTo 1L) log(run, d, listOf(2.0, 3.0, 4.0).random(random)) // nine-day streak
            log(run, 0, 2.0, "Easy lap before work")

            // ── Goal: steady, nothing logged today, with milestones ─────
            val read = goal("Read 12 books", "book", "#3D8FD9", "books", 12.0, 90, 120, learning)
            save(read, learning)
            listOf(84L, 71L, 60L, 47L, 33L, 19L, 6L).forEach { log(read, it, 1.0) }
            milestones.upsert(MilestoneEntity(id(), read.id, "Halfway", today.minusDays(19).toString(), 50.0, null, "completed"))
            milestones.upsert(MilestoneEntity(id(), read.id, "Ten books", today.plusDays(70).toString(), 83.0, null, "pending"))

            // ── Goal: behind, streak broken ─────────────────────────────
            val spanish = goal("Learn Spanish", "globe", "#7E5BD6", "hours", 40.0, 70, 80, learning)
            save(spanish, learning)
            listOf(66L, 61L, 57L, 52L, 44L, 38L, 30L, 22L, 17L, 12L, 5L).forEach {
                log(spanish, it, listOf(1.0, 1.5, 2.0).random(random))
            }

            // ── Goal: ahead of schedule ─────────────────────────────────
            val trip = goal("Save for Lisbon", "star", "#E99A2B", "euros", 2400.0, 80, 100, money)
            save(trip, money)
            listOf(78L, 64L, 50L, 36L, 22L, 8L).forEach { log(trip, it, 250.0) }

            // ── Goal: finished ──────────────────────────────────────────
            val launch = goal("Finish launch plan", "briefcase", "#E8607A", "hours", 20.0, 30, 10, work)
            save(launch.copy(confettiShown = 1), work)
            listOf(28L, 24L, 20L, 15L, 11L, 7L, 4L, 2L).forEach { log(launch, it, 2.5) }

            // ── Goal: archived ──────────────────────────────────────────
            val piano = goal("Practise piano", "music", "#B56FAF", "hours", 50.0, 200, null, learning, archived = true)
            save(piano, learning)
            log(piano, 150, 3.0)

            // ── Tasks ───────────────────────────────────────────────────
            fun task(
                title: String, dueInDays: Long? = null, time: String? = null, goal: ProjectEntity? = null,
                recurring: String? = null, completedDaysAgo: Long? = null, archived: Boolean = false,
                notes: String? = null, important: Boolean = false, checklist: String = "",
            ) = TaskEntity(
                id = id(), title = title,
                dueDate = dueInDays?.let { today.plusDays(it).toString() }, dueTime = time,
                goalId = goal?.id, recurring = recurring,
                completedAt = completedDaysAgo?.let { today.minusDays(it).toString() },
                archivedAt = if (archived) today.minusDays(1).toString() else null,
                notes = notes, createdAt = today.minusDays(3).toString(),
                priority = if (important) 1 else 0, checklist = checklist,
            )
            listOf(
                task("Renew passport", dueInDays = -2, notes = "Photos are in the blue folder", important = true,
                    checklist = "[x] Fill in the form\n[x] Get photos taken\n[ ] Post it"),      // overdue
                task("Team standup", dueInDays = 0, time = "10:00", goal = launch),                    // timed, linked
                task("Buy groceries", dueInDays = 0, time = "17:30"),                                   // timed
                task("Review chapter notes", dueInDays = 0, goal = read),                               // linked, untimed
                task("Plan tomorrow", dueInDays = 0, time = "21:30", recurring = "daily"),             // recurring
                task("Inbox zero", dueInDays = 0, completedDaysAgo = 0),                                // done today
                task("Morning stretch", dueInDays = 0, goal = run, completedDaysAgo = 0),              // done, linked
                task("Call mum", dueInDays = 1, time = "18:30"),
                task("Book train tickets", dueInDays = 3, goal = trip, important = true),
                task("Spanish vocabulary quiz", dueInDays = 5, goal = spanish, recurring = "weekly"),
                task("Sort holiday photos"),                                                            // no date
                task("Cancel old subscription", dueInDays = -6, completedDaysAgo = 5, archived = true), // archived
            ).forEach { tasks.upsert(it) }

            // ── Habits ──────────────────────────────────────────────────
            val habits = database.habitDao()
            suspend fun habit(
                name: String, icon: String, color: String, startedDaysAgo: Long,
                days: Int = HabitEngine.EVERY_DAY, target: Int = 1, unit: String = "",
                archived: Boolean = false, reminder: String? = null,
                /** Count logged for a given number of days ago; 0 means not done. */
                done: (Long) -> Int,
            ) {
                val start = today.minusDays(startedDaysAgo)
                val entity = HabitEntity(
                    id = id(), name = name, icon = icon, color = color, days = days,
                    targetCount = target, unit = unit, startDate = start.toString(),
                    archivedAt = if (archived) today.minusDays(2).toString() else null,
                    createdAt = start.toString(), reminderTime = reminder,
                )
                habits.upsert(entity)
                for (d in startedDaysAgo downTo 0L) {
                    val date = today.minusDays(d)
                    if (!HabitEngine.isScheduled(days, start, date)) continue
                    val count = done(d).coerceIn(0, target)
                    if (count > 0) habits.upsertLog(HabitLogEntity(entity.id, date.toString(), count))
                }
            }
            val weekdays = HabitEngine.toMask(DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
            // A long live streak, already done today
            habit("Morning walk", "activity", "#3FA066", 120) { d -> if (d <= 23 || random.nextInt(5) != 0) 1 else 0 }
            // Counted through the day, part-way there today
            habit("Drink water", "sun", "#3D8FD9", 60, target = 8, unit = "glasses") { d ->
                if (d == 0L) 5 else if (random.nextInt(4) == 0) 6 else 8
            }
            // Weekdays only, not done yet today, streak intact
            habit("Read before bed", "book", "#7E5BD6", 45, days = weekdays, reminder = "21:30") { d -> if (d == 0L || d == 12L) 0 else 1 }
            // Patchy: streak broken yesterday
            habit("Meditate", "heart", "#E99A2B", 30) { d -> if (d == 1L || d == 0L || random.nextInt(3) == 0) 0 else 1 }
            // Archived
            habit("No phone at dinner", "star", "#E8607A", 80, archived = true) { d -> if (d > 2 && random.nextInt(3) != 0) 1 else 0 }

            // ── Notes ───────────────────────────────────────────────────
            val notes = database.noteDao()
            suspend fun note(
                title: String, body: String, daysAgo: Long, goal: ProjectEntity? = null, pinned: Boolean = false,
                checklist: String = "",
            ) {
                val day = today.minusDays(daysAgo)
                notes.upsertNote(
                    NoteEntity(
                        id = id(), title = title, body = body, goalId = goal?.id, pinned = if (pinned) 1 else 0,
                        createdAt = day.toString(), updatedAt = day.atTime(9, 30).toString(), checklist = checklist,
                    ),
                )
            }
            note(
                "Lisbon packing list", "Carry-on only. Check the weather the day before.", 1, goal = trip, pinned = true,
                checklist = "[x] Passport\n[x] Adapter\n[ ] Comfortable shoes\n[ ] Sunscreen\n[ ] Book for the flight",
            )
            note("Spanish phrases to practise", "\u00BFD\u00F3nde est\u00E1 la estaci\u00F3n?\nMe gustar\u00EDa un caf\u00E9, por favor.\nNo entiendo, \u00BFpuede repetir?", 3, goal = spanish)
            note("Books to read next", "The Remains of the Day\nPiranesi\nA Gentleman in Moscow", 6, goal = read)
            note("Gift ideas", "Mum: the blue scarf she liked\nSam: concert tickets", 9)
            note("", "Ask the landlord about the boiler service before January.", 14)

            // ── Journal ─────────────────────────────────────────────────
            suspend fun journal(daysAgo: Long, mood: Int?, body: String) {
                val day = today.minusDays(daysAgo)
                notes.upsertEntry(JournalEntryEntity(day.toString(), body, mood, day.atTime(21, 40).toString()))
            }
            // The same date a year back, for "on this day".
            today.minusYears(1).let { day ->
                notes.upsertEntry(
                    JournalEntryEntity(
                        day.toString(),
                        "First week of running. Managed 2 km and had to walk the last bit. Signed up for Spanish too.",
                        3, day.atTime(22, 5).toString(),
                    ),
                )
            }
            // A scattering of moods further back, so the mood chart has a month to draw.
            listOf(10L to 3, 11L to 4, 13L to 4, 14L to 2, 16L to 3, 18L to 5, 19L to 4, 22L to 3, 24L to 4, 27L to 5)
                .forEach { (daysAgo, mood) -> journal(daysAgo, mood, "") }
            journal(0, 4, "Good start to the week. The morning run felt easy for once, and I finally sent the passport forms.")
            journal(1, 5, "Long walk by the river with Sam. No phone, just talking. More days like this.")
            journal(2, 3, "Quiet day. Read two chapters and went to bed early.")
            journal(4, 2, "Tired and behind on Spanish. Skipped the lesson. Tomorrow, twenty minutes, no excuses.")
            journal(5, null, "Reminder to self: the launch plan is done. Let it be done.")
            journal(8, 4, "Hit 280 km. Six months ago 5 km felt impossible.")

            // Skip onboarding and the one-time tips so screens show their normal state
            listOf("onboarding_complete", "tip_goals_shown", "tip_tasks_shown").forEach {
                settings.set(SettingsEntity(it, "true"))
            }
        }
    }
}
