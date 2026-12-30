package com.momentum.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import java.time.DayOfWeek
import java.util.Locale

/**
 * The first day of the week used by every week-shaped view (the home week row, the month
 * calendar). Set from the user's choice in Settings; defaults to the device locale.
 */
val LocalWeekStart = staticCompositionLocalOf { defaultWeekStart() }

/** Settings key and values for the first day of the week. */
object WeekStart {
    const val KEY = "week_start"
    const val SUNDAY = "sunday"
    const val MONDAY = "monday"

    /** Resolves a stored value; anything else (including "not set") is Monday. */
    fun parse(value: String?): DayOfWeek = when (value) {
        SUNDAY -> DayOfWeek.SUNDAY
        MONDAY -> DayOfWeek.MONDAY
        else -> defaultWeekStart()
    }

    fun toSetting(day: DayOfWeek): String = if (day == DayOfWeek.MONDAY) MONDAY else SUNDAY
}

/**
 * The first day of the week until the user chooses otherwise: Monday. (It used to follow the
 * phone's region, which put Sunday first for many people who plan their week from Monday.)
 */
fun defaultWeekStart(): DayOfWeek = DayOfWeek.MONDAY
