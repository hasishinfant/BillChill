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

class IrAcLinkTest {
    private class Fake(override val available: Boolean = true) : IrTransmitter {
        val sent = mutableListOf<Pair<Int, IntArray>>()
        override fun transmit(carrierHz: Int, pattern: IntArray): Boolean { sent += carrierHz to pattern; return true }
    }

    @Test fun offTimerCountsFromBedtimeAcrossMidnight() {
        assertEquals(390, IrAcLink.offTimerMinutes(330, 23 * 60))  // 23:00 to 05:30
        assertEquals(180, IrAcLink.offTimerMinutes(2 * 60 + 30, 23 * 60 + 30))  // 23:30 to 02:30
        assertEquals(60, IrAcLink.offTimerMinutes(23 * 60, 22 * 60))
    }

    @Test fun planBecomesOneValidHitachiFrame() = runTest {
        val tx = Fake(); val link = IrAcLink(tx, { 23 * 60 }, repeats = 1)
        assertTrue(link.apply(Plan(25, sleepRamp = true, offMinutes = 330)))
        assertEquals(1, tx.sent.size); assertEquals(38_000, tx.sent[0].first)
        val frame = IrAcLink.frameFor(Plan(25, true, 330), 23 * 60)
        assertTrue(com.billchill.ir.HitachiAc1.validChecksum(frame))
        assertEquals(25, com.billchill.ir.HitachiAc1.tempOf(frame))
        assertEquals(1, (frame[11].toInt() shr 1) and 0b111)  // sleep program 1
        assertEquals(1, link.state.value.received)
    }

    @Test fun noEmitterMeansNothingIsSentAndStateIsUntouched() = runTest {
        val tx = Fake(available = false); val link = IrAcLink(tx, { 23 * 60 })
        assertTrue(!link.apply(Plan(25, false, 330)))
        assertTrue(tx.sent.isEmpty()); assertEquals(0, link.state.value.received)
    }

    @Test fun offTimerCountsFromWhenTheFrameIsSentNotFromBedtime() {
        // Applied at 21:30 for an 05:30 switch-off: the AC's timer must run 8 hours, not 6.5.
        assertEquals(480, IrAcLink.offTimerMinutes(330, 21 * 60 + 30))
    }
}
