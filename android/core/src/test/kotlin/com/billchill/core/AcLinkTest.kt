package com.billchill.core

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AcLinkTest {
    @Test fun applyUpdatesState() = runTest {
        val ac = SimulatedAcLink()
        assertEquals(18, ac.state.value.setpointC)
        assertTrue(ac.apply(Plan(25, sleepRamp = true, offMinutes = 330)))
        val s = ac.state.value
        assertEquals(25, s.setpointC); assertTrue(s.sleep); assertEquals(330, s.offMinutes); assertEquals(1, s.received)
    }

    @Test fun eachApplyCountsAsNewArrival() = runTest {
        val ac = SimulatedAcLink(latencyMs = 0)
        ac.apply(Plan(24, false, 270)); ac.apply(Plan(24, false, 270))
        assertEquals(2, ac.state.value.received)
    }

    @Test fun clockFormats() {
        assertEquals("05:30", clock(330)); assertEquals("00:00", clock(1440)); assertEquals("23:05", clock(23 * 60 + 5))
    }
}
