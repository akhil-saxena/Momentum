package com.momentum.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatClockTimeTest {
    @Test
    fun `afternoon time becomes 12-hour PM`() = assertEquals("2:30 PM", formatClockTime("14:30"))

    @Test
    fun `midnight and noon use 12`() {
        assertEquals("12:00 AM", formatClockTime("00:00"))
        assertEquals("12:05 PM", formatClockTime("12:05"))
    }

    @Test
    fun `morning keeps its hour and pads minutes`() = assertEquals("9:05 AM", formatClockTime("09:05"))

    @Test
    fun `anything that is not HH mm is returned unchanged`() {
        assertEquals("", formatClockTime(""))
        assertEquals("soon", formatClockTime("soon"))
        assertEquals("25:00", formatClockTime("25:00"))
        assertEquals("10:75", formatClockTime("10:75"))
    }
}
