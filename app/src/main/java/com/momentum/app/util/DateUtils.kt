package com.momentum.app.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Format a number: integer if whole, one decimal if fractional (e.g. 2, 2.5, 10) */
fun formatNum(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString()
    else "%.1f".format(value)

object DateUtils {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val displayFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM")
    private val shortFormatter = DateTimeFormatter.ofPattern("MMM d")

    fun today(): String = LocalDate.now().format(formatter)

    fun formatDisplay(date: String): String =
        LocalDate.parse(date, formatter).format(displayFormatter)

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

    fun daysFromNow(date: String): Long =
        ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(date, formatter))

    fun daysBetween(a: String, b: String): Long =
        ChronoUnit.DAYS.between(LocalDate.parse(a, formatter), LocalDate.parse(b, formatter))

    fun addDays(date: String, days: Int): String =
        LocalDate.parse(date, formatter).plusDays(days.toLong()).format(formatter)

    fun getDaysInMonth(year: Int, month: Int): List<String> {
        val start = LocalDate.of(year, month, 1)
        return (0 until start.lengthOfMonth()).map {
            start.plusDays(it.toLong()).format(formatter)
        }
    }

    fun getWeekDayIndex(date: String): Int {
        // 0=Sunday, matching the TypeScript convention
        return LocalDate.parse(date, formatter).dayOfWeek.value % 7
    }

    fun isAfter(a: String, b: String): Boolean =
        LocalDate.parse(a, formatter).isAfter(LocalDate.parse(b, formatter))

    fun isBefore(a: String, b: String): Boolean =
        LocalDate.parse(a, formatter).isBefore(LocalDate.parse(b, formatter))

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
