package com.momentum.app.widget

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Writes widget data from the app process to SharedPreferences.
 * Widgets read from these prefs — no Room in the widget process.
 */
object WidgetDataProvider {

    private const val PREFS_NAME = "momentum_widget_data"
    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ── Write (called from app process) ──

    fun writeGoals(context: Context, goals: List<WidgetGoalData>) {
        prefs(context).edit().putString("goals", json.encodeToString(goals)).apply()
    }

    fun writeTasks(context: Context, tasks: List<WidgetTaskData>) {
        prefs(context).edit().putString("tasks", json.encodeToString(tasks)).apply()
    }

    fun writeHabits(context: Context, habits: List<WidgetHabitData>) {
        prefs(context).edit().putString("habits", json.encodeToString(habits)).apply()
    }

    // ── Read (called from widget process) ──

    fun readGoals(context: Context): List<WidgetGoalData> {
        val raw = prefs(context).getString("goals", null) ?: return emptyList()
        return try { json.decodeFromString(raw) } catch (_: Exception) { emptyList() }
    }

    fun readTasks(context: Context): List<WidgetTaskData> {
        val raw = prefs(context).getString("tasks", null) ?: return emptyList()
        return try { json.decodeFromString(raw) } catch (_: Exception) { emptyList() }
    }

    fun writeNotes(context: Context, notes: List<WidgetNoteData>) {
        prefs(context).edit().putString("notes", json.encodeToString(notes)).apply()
    }

    fun readNotes(context: Context): List<WidgetNoteData> {
        val raw = prefs(context).getString("notes", null) ?: return emptyList()
        return try { json.decodeFromString(raw) } catch (_: Exception) { emptyList() }
    }

    fun readHabits(context: Context): List<WidgetHabitData> {
        val raw = prefs(context).getString("habits", null) ?: return emptyList()
        return try { json.decodeFromString(raw) } catch (_: Exception) { emptyList() }
    }

    // ── Per-widget goal selection (for Log Progress widget) ──

    fun writeWidgetGoalId(context: Context, widgetId: Int, goalId: String) {
        prefs(context).edit().putString("widget_goal_$widgetId", goalId).apply()
    }

    fun readWidgetGoalId(context: Context, widgetId: Int): String? {
        return prefs(context).getString("widget_goal_$widgetId", null)
    }
}

@Serializable
data class WidgetGoalData(
    val id: String,
    val name: String,
    val color: String,
    val unit: String,
    val progress: Float,
    val loggedToday: Double,
    val totalLogged: Double,
    val totalTarget: Double,
    /** Goal icon name; defaulted so widget data saved by older versions still loads. */
    val icon: String = "target",
)

@Serializable
data class WidgetTaskData(
    val id: String,
    val title: String,
    val goalId: String? = null,
    val goalColor: String?,
    val dueDate: String?,
    val isCompleted: Boolean,
)

/** A note as the Notes widget shows it. */
@Serializable
data class WidgetNoteData(
    val id: String,
    /** The note's title, or its first line when it has none. */
    val title: String,
    /** One line of the note's text; empty when the title already says it all. */
    val preview: String = "",
    /** A short tag at the end of the row: checklist progress such as "2/5", or empty. */
    val detail: String = "",
)

/** A habit that applies today, as the Habits widget shows it. */
@Serializable
data class WidgetHabitData(
    val id: String,
    val name: String,
    val color: String,
    val icon: String = "heart",
    /** Times done today, and how many make the day complete. */
    val count: Int = 0,
    val target: Int = 1,
    val streak: Int = 0,
) {
    val done: Boolean get() = count >= target
}
