package com.momentum.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import java.time.DayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * The first day of the week used by every week-shaped view (the home week row, the month
 * calendar). Set from the user's choice in Settings; defaults to the device locale.
 */
val LocalWeekStart = staticCompositionLocalOf { localeWeekStart() }

/** Settings key and values for the first day of the week. */
object WeekStart {
    const val KEY = "week_start"
    const val SUNDAY = "sunday"
    const val MONDAY = "monday"

    /** Resolves a stored value; anything else (including "not set") follows the locale. */
    fun parse(value: String?): DayOfWeek = when (value) {
        SUNDAY -> DayOfWeek.SUNDAY
        MONDAY -> DayOfWeek.MONDAY
        else -> localeWeekStart()
    }

    fun toSetting(day: DayOfWeek): String = if (day == DayOfWeek.MONDAY) MONDAY else SUNDAY
}

/** Sunday or Monday, whichever the device locale uses; other locale conventions map to Sunday. */
fun localeWeekStart(): DayOfWeek =
    if (WeekFields.of(Locale.getDefault()).firstDayOfWeek == DayOfWeek.MONDAY) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
