package com.momentum.app.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.TimeZone

class SkyTest {

    /** Distance between two phases on the cycle, so 0.98 and 0.01 count as close. */
    private fun phaseGap(a: Double, b: Double): Double = minOf(Math.abs(a - b), 1 - Math.abs(a - b))

    @Test
    fun `known new moons are close to phase zero`() {
        assertTrue(phaseGap(Sky.moonPhase(LocalDate.of(2024, 1, 11)), 0.0) < 0.04)
        assertTrue(phaseGap(Sky.moonPhase(LocalDate.of(2026, 12, 9)), 0.0) < 0.04)
    }

    @Test
    fun `known full moons are close to phase one half`() {
        assertTrue(phaseGap(Sky.moonPhase(LocalDate.of(2024, 1, 25)), 0.5) < 0.04)
        assertTrue(phaseGap(Sky.moonPhase(LocalDate.of(2025, 3, 14)), 0.5) < 0.04)
        assertTrue(phaseGap(Sky.moonPhase(LocalDate.of(2026, 12, 24)), 0.5) < 0.04)
    }

    @Test
    fun `phase always lies between zero and one`() {
        var day = LocalDate.of(1999, 1, 1)
        repeat(4000) {
            val p = Sky.moonPhase(day)
            assertTrue(p >= 0.0 && p < 1.0)
            day = day.plusDays(1)
        }
    }

    @Test
    fun `hemisphere is read from the time zone`() {
        assertTrue(Sky.isSouthern(TimeZone.getTimeZone("Australia/Sydney")))
        assertTrue(Sky.isSouthern(TimeZone.getTimeZone("America/Sao_Paulo")))
        assertFalse(Sky.isSouthern(TimeZone.getTimeZone("Asia/Kolkata")))
        assertFalse(Sky.isSouthern(TimeZone.getTimeZone("Europe/Paris")))
    }
}
