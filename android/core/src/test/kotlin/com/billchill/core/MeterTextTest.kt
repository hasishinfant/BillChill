package com.billchill.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MeterTextTest {
    @Test fun prefersTheKwhLine() = assertEquals(12131.4, MeterText.pick("SR NO 2024\nIMP/kWh 3200\n12131.4 kWh")!!, 1e-9)
    @Test fun fallsBackToAnyNumber() = assertEquals(12131.0, MeterText.pick("BESCOM\n12131")!!, 1e-9)
    @Test fun nothingFound() = assertNull(MeterText.pick("BESCOM 3 PH"))
    @Test fun plausibility() {
        assertTrue(MeterText.plausible(12131.0, 12100.0, 2.0))
        assertFalse(MeterText.plausible(12090.0, 12100.0, 2.0))
        assertFalse(MeterText.plausible(12300.0, 12100.0, 2.0))
    }
}
