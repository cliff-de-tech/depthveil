package dev.cliffdetech.depthveil.core.model

import org.junit.Assert.*
import org.junit.Test

class ProjectRulesTest {
    @Test fun trimsProjectName() = assertEquals("Violet horizon", normalizedProjectName(" Violet horizon "))
    @Test(expected = IllegalArgumentException::class) fun blankNameRejected() { normalizedProjectName("  ") }
    @Test(expected = IllegalArgumentException::class) fun controlCharacterRejected() { normalizedProjectName("a\nb") }
    @Test(expected = IllegalArgumentException::class) fun longNameRejected() { normalizedProjectName("a".repeat(81)) }
    @Test fun previewPreservesAspect() {
        assertEquals(512 to 1024, ImportLimits.previewSize(2000, 4000))
        assertEquals(1024 to 512, ImportLimits.previewSize(4000, 2000))
        assertEquals(120 to 60, ImportLimits.previewSize(120, 60))
    }
    @Test fun invalidDimensionsRejected() {
        assertFalse(ImportLimits.accepts(0, 100))
        assertFalse(ImportLimits.accepts(24000, 24000))
        assertFalse(ImportLimits.accepts(Int.MAX_VALUE, Int.MAX_VALUE))
        assertTrue(ImportLimits.accepts(1080, 2340))
    }
}
