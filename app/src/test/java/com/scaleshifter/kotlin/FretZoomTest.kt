package com.scaleshifter.kotlin

import com.scaleshifter.kotlin.ui.fretboard.fretWidthPx
import com.scaleshifter.kotlin.ui.fretboard.zoomedOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FretZoomTest {
    @Test fun roundedFretWidthKeepsLastStepReachable() {
        val cell = fretWidthPx(1000, 7f)
        assertTrue(24 * cell - 1000 >= (24 - 7) * cell)
    }

    @Test fun zoomKeepsContentBelowFingersAndStaysInRange() {
        assertEquals(500f, zoomedOffset(200f, 100f, 100f, 2f, 1000f), 0f)
        assertEquals(0f, zoomedOffset(0f, 100f, 100f, 0.5f, 1000f), 0f)
        assertEquals(1000f, zoomedOffset(900f, 100f, 100f, 2f, 1000f), 0f)
    }
}
