package com.momentum.app.util

/** One line of a task's checklist. */
data class ChecklistItem(val text: String, val done: Boolean)

/**
 * A task's checklist, kept as plain text in the task itself: one item per line, `[x] ` in
 * front of a finished item and `[ ] ` in front of an open one. Storing it as text means a
 * checklist needs no table of its own and travels with the task through backup and restore.
 */
object Checklist {
    private const val DONE = "[x] "
    private const val OPEN = "[ ] "

    fun parse(stored: String): List<ChecklistItem> = stored.lineSequence()
        .filter { it.isNotBlank() }
        .map { line ->
            when {
                line.startsWith(DONE) -> ChecklistItem(line.removePrefix(DONE), true)
                line.startsWith(OPEN) -> ChecklistItem(line.removePrefix(OPEN), false)
                else -> ChecklistItem(line.trim(), false) // tolerate a line with no marker
            }
        }
        .toList()

    /** Blank items are dropped, and a line break inside an item is flattened to a space. */
    fun format(items: List<ChecklistItem>): String = items
        .map { it.copy(text = it.text.replace('\n', ' ').trim()) }
        .filter { it.text.isNotEmpty() }
        .joinToString("\n") { (if (it.done) DONE else OPEN) + it.text }
}
