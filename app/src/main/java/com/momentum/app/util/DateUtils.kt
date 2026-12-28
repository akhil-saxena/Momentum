package com.momentum.app.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Format a number: integer if whole, one decimal if fractional (e.g. 2, 2.5, 10) */
fun formatNum(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString()
    else "%.1f".format(value)

/**
 * Formats an amount with its unit, using the singular for exactly one: "1 book", "2 books",
 * "1.5 hours". Units are whatever the user typed, so only a plain trailing "s" is dropped.
 */
fun formatAmount(value: Double, unit: String): String {
    val singular = value == 1.0 && unit.length > 2 && unit.endsWith("s") && !unit.endsWith("ss")
    return "${formatNum(value)} ${if (singular) unit.dropLast(1) else unit}".trim()
}

/**
 * Date manipulation and formatting utilities for the Momentum app.
 *
 * All date strings use ISO-8601 local date format (yyyy-MM-dd) as the canonical
 * representation throughout the application. This object provides parsing, formatting,
 * comparison, and range-generation helpers built on [java.time].
 */
object DateUtils {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val displayFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM")
    private val shortFormatter = DateTimeFormatter.ofPattern("MMM d")

    /** @return today's date as an ISO-8601 string (yyyy-MM-dd). */
    fun today(): String = LocalDate.now().format(formatter)

    /**
     * Formats a date string for full display (e.g., "Wednesday, 15 March").
     *
     * @param date an ISO-8601 date string
     * @return the formatted display string
     */
    fun formatDisplay(date: String): String =
        LocalDate.parse(date, formatter).format(displayFormatter)

    /**
     * Formats a date string in short form (e.g., "Mar 15").
     *
     * @param date an ISO-8601 date string
     * @return the short formatted string
     */
    fun formatShort(date: String): String =
        LocalDate.parse(date, formatter).format(shortFormatter)

    /** Friendly label: "Today", "Tomorrow", "Yesterday", or short date */
    fun formatFriendly(date: String): String {
        val today = LocalDate.now()
        val d = LocalDate.parse(date, formatter)
        return when (ChronoUnit.DAYS.between(today, d)) {
            0L -> "Today"
            1L -> "Tomorrow"
            -1L -> "Yesterday"
            else -> d.format(shortFormatter)
        }
    }

    /**
     * Calculates the number of days between today and the given date.
     *
     * @param date an ISO-8601 date string
     * @return positive if the date is in the future, negative if in the past
     */
    fun daysFromNow(date: String): Long =
        ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(date, formatter))

    /**
     * Calculates the number of days between two dates.
     *
     * @param a the start date (ISO-8601)
     * @param b the end date (ISO-8601)
     * @return the number of days from [a] to [b]
     */
    fun daysBetween(a: String, b: String): Long =
        ChronoUnit.DAYS.between(LocalDate.parse(a, formatter), LocalDate.parse(b, formatter))

    /**
     * Adds the specified number of days to a date.
     *
     * @param date the base date (ISO-8601)
     * @param days the number of days to add (can be negative)
     * @return the resulting date as an ISO-8601 string
     */
    fun addDays(date: String, days: Int): String =
        LocalDate.parse(date, formatter).plusDays(days.toLong()).format(formatter)

    /**
     * Returns all days in the given month as ISO-8601 date strings.
     *
     * @param year the year
     * @param month the month (1-12)
     * @return a list of all date strings in the month
     */
    fun getDaysInMonth(year: Int, month: Int): List<String> {
        val start = LocalDate.of(year, month, 1)
        return (0 until start.lengthOfMonth()).map {
            start.plusDays(it.toLong()).format(formatter)
        }
    }

    /**
     * Returns the day-of-week index where 0 = Sunday, matching the TypeScript convention.
     *
     * @param date an ISO-8601 date string
     * @return the day-of-week index (0 = Sunday, 6 = Saturday)
     */
    fun getWeekDayIndex(date: String): Int {
        // 0=Sunday, matching the TypeScript convention
        return LocalDate.parse(date, formatter).dayOfWeek.value % 7
    }

    /**
     * Checks whether date [a] is strictly after date [b].
     *
     * @param a an ISO-8601 date string
     * @param b an ISO-8601 date string
     * @return true if [a] is after [b]
     */
    fun isAfter(a: String, b: String): Boolean =
        LocalDate.parse(a, formatter).isAfter(LocalDate.parse(b, formatter))

    /**
     * Checks whether date [a] is strictly before date [b].
     *
     * @param a an ISO-8601 date string
     * @param b an ISO-8601 date string
     * @return true if [a] is before [b]
     */
    fun isBefore(a: String, b: String): Boolean =
        LocalDate.parse(a, formatter).isBefore(LocalDate.parse(b, formatter))

    /**
     * Generates a list of all dates (inclusive) between [start] and [end].
     *
     * @param start the start date (ISO-8601)
     * @param end the end date (ISO-8601)
     * @return a list of ISO-8601 date strings from start to end
     */
    fun getDateRange(start: String, end: String): List<String> {
        val dates = mutableListOf<String>()
        var current = LocalDate.parse(start, formatter)
        val endDate = LocalDate.parse(end, formatter)
        while (!current.isAfter(endDate)) {
            dates.add(current.format(formatter))
            current = current.plusDays(1)
        }
        return dates
    }
}

/**
 * Formats a stored 24-hour "HH:mm" time for display as a 12-hour clock, e.g. "14:30" to
 * "2:30 PM". Returns the input unchanged if it is not in that form.
 */
fun formatClockTime(time: String): String {
    val parts = time.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()
    val minute = parts.getOrNull(1)?.toIntOrNull()
    if (parts.size != 2 || hour == null || minute == null || hour !in 0..23 || minute !in 0..59) return time
    val hour12 = if (hour % 12 == 0) 12 else hour % 12
    return "%d:%02d %s".format(hour12, minute, if (hour < 12) "AM" else "PM")
}
