package com.momentum.app.util

import java.time.LocalTime

enum class TimeOfDay {
    MORNING,    // 5:00 - 11:59
    AFTERNOON,  // 12:00 - 16:59
    EVENING,    // 17:00 - 20:59
    NIGHT;      // 21:00 - 4:59

    companion object {
        fun current(): TimeOfDay {
            val hour = LocalTime.now().hour
            return when {
                hour in 5..11 -> MORNING
                hour in 12..16 -> AFTERNOON
                hour in 17..20 -> EVENING
                else -> NIGHT
            }
        }
    }

    val greeting: String get() = when (this) {
        MORNING -> "Good morning"
        AFTERNOON -> "Good afternoon"
        EVENING -> "Good evening"
        NIGHT -> "Good evening"
    }

    val emoji: String get() = when (this) {
        MORNING -> "\u2600\uFE0F"    // ☀️
        AFTERNOON -> "\uD83C\uDF24"  // 🌤
        EVENING -> "\uD83C\uDF05"    // 🌅
        NIGHT -> "\uD83C\uDF19"      // 🌙
    }

    val motivationalHint: String get() = when (this) {
        MORNING -> "A great day to make progress"
        AFTERNOON -> "Keep the momentum going"
        EVENING -> "Wind down with a quick log"
        NIGHT -> "Rest up for tomorrow"
    }
}
