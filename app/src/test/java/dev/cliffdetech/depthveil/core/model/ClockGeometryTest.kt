package dev.cliffdetech.depthveil.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ClockGeometryTest {
    @Test fun minuteBoundary() {
        assertEquals(60_000L, nextMinuteDelay(120_000L))
        assertEquals(1L, nextMinuteDelay(119_999L))
        assertEquals(30_000L, nextMinuteDelay(150_000L))
    }
    @Test fun defaultIndependentStretch() {
        val config = ClockGeometry()
        assertEquals(.9f, config.scaleX, .001f)
        assertEquals(1.9f, config.scaleY, .001f)
    }
    @Test(expected = IllegalArgumentException::class)
    fun invalidStretchRejected() { ClockGeometry(scaleY = Float.NaN) }
    @Test(expected = IllegalArgumentException::class)
    fun invalidAnchorRejected() { ClockGeometry(anchorX = 1.2f) }
}
