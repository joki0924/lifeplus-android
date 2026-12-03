package com.health.lifeplus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionTest {
    @Test
    fun appPreferenceOrDisabledAnimatorStopsMotion() {
        assertTrue(motionReduced(true, 1f))
        assertTrue(motionReduced(false, 0f))
        assertFalse(motionReduced(false, .5f))
    }

    @Test
    fun navigationUsesOppositeDirectionsForForwardAndBack() {
        assertEquals(1, navigationDirection(Page.Today, Page.Statistics))
        assertEquals(-1, navigationDirection(Page.Statistics, Page.Today))
        assertEquals(1, navigationDirection(Page.Insights, Page.Sleep))
        assertEquals(-1, navigationDirection(Page.Edit, Page.Today))
        assertEquals(1, navigationDirection(Page.Insights, Page.Widgets))
    }
}
