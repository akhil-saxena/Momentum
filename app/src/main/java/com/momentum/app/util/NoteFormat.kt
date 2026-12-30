package com.momentum.app.util

/**
 * The light formatting a note's text can carry. It is plain text with three line prefixes,
 * so a note reads sensibly anywhere it ends up: a heading starts with "# ", a bullet with
 * "- " and a numbered line with "1. ".
 */
object NoteFormat {
    enum class Kind { HEADING, BULLET, NUMBERED }

    /** Text after an edit, with where the cursor should sit. */
    data class Edit(val text: String, val cursor: Int)

    private val numbered = Regex("^(\\d+)\\. ")

    /** The prefix a line starts with and what kind it is, or null for a plain line. */
    fun prefixOf(line: String): Pair<Kind, String>? = when {
        line.startsWith("# ") -> Kind.HEADING to "# "
        line.startsWith("- ") -> Kind.BULLET to "- "
        else -> numbered.find(line)?.let { Kind.NUMBERED to it.value }
    }

    /**
     * Turns the line the cursor is on into [kind], or back into a plain line if it already
     * is one. A line of another kind changes kind rather than gaining a second prefix.
     */
    fun toggle(text: String, cursor: Int, kind: Kind): Edit {
        val at = cursor.coerceIn(0, text.length)
        val start = text.lastIndexOf('\n', at - 1) + 1
        val end = text.indexOf('\n', at).let { if (it < 0) text.length else it }
        val line = text.substring(start, end)
        val current = prefixOf(line)
        val bare = line.removePrefix(current?.second.orEmpty())
        val prefix = when {
            current?.first == kind -> ""
            kind == Kind.HEADING -> "# "
            kind == Kind.BULLET -> "- "
            else -> "${numberBefore(text, start) + 1}. "
        }
        val shift = prefix.length - (current?.second?.length ?: 0)
        return Edit(text.substring(0, start) + prefix + bare + text.substring(end), (at + shift).coerceAtLeast(start + prefix.length))
    }

    /** The number of the numbered line just above [lineStart], or 0 if there is none. */
    private fun numberBefore(text: String, lineStart: Int): Int {
        if (lineStart == 0) return 0
        val prevStart = text.lastIndexOf('\n', lineStart - 2) + 1
        return numbered.find(text.substring(prevStart, lineStart - 1))?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    /**
     * Carries a list on when Enter is pressed at the end of one of its lines: the new line
     * gets the next bullet or number. Enter on a line that holds only its bullet ends the
     * list instead, by clearing that bullet.
     *
     * @param before the text before the keystroke
     * @param after the text after it, as typed
     * @param cursor the cursor in [after]
     * @return [after] adjusted, or null if this keystroke was not such an Enter
     */
    fun continueList(before: String, after: String, cursor: Int): Edit? {
        if (after.length != before.length + 1 || cursor < 1 || cursor > after.length || after[cursor - 1] != '\n') return null
        if (after.removeRange(cursor - 1, cursor) != before) return null
        val lineStart = after.lastIndexOf('\n', cursor - 2) + 1
        val line = after.substring(lineStart, cursor - 1)
        val (kind, prefix) = prefixOf(line) ?: return null
        if (kind == Kind.HEADING) return null
        if (line == prefix) {
            // An empty bullet: drop it and the new line, leaving a plain empty line.
            return Edit(after.substring(0, lineStart) + after.substring(cursor), lineStart)
        }
        val next = if (kind == Kind.BULLET) "- " else "${(numbered.find(line)!!.groupValues[1].toInt()) + 1}. "
        return Edit(after.substring(0, cursor) + next + after.substring(cursor), cursor + next.length)
    }

    /** The text as it reads in a preview: headings without their mark, bullets as dots. */
    fun preview(text: String): String = text.lineSequence().joinToString("\n") { line ->
        when (prefixOf(line)?.first) {
            Kind.HEADING -> line.removePrefix("# ")
            Kind.BULLET -> "\u2022 " + line.removePrefix("- ")
            else -> line
        }
    }
}
