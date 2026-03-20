package com.momentum.app.ui.animation

import org.junit.Assert.assertEquals
import org.junit.Test

class MotionPresetsTest {

    @Test
    fun `staggerDelay returns 40ms per index`() {
        assertEquals(0, MomentumMotion.staggerDelay(0))
        assertEquals(40, MomentumMotion.staggerDelay(1))
        assertEquals(200, MomentumMotion.staggerDelay(5))
    }

    @Test
    fun `staggerDelay caps at 400ms`() {
        assertEquals(400, MomentumMotion.staggerDelay(10))
        assertEquals(400, MomentumMotion.staggerDelay(15))
        assertEquals(400, MomentumMotion.staggerDelay(100))
    }

    @Test
    fun `staggerDelay handles negative index`() {
        assertEquals(0, MomentumMotion.staggerDelay(-1))
    }
}
