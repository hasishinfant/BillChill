package com.billchill.core

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class PulseDetectorTest {
    /** 30 fps, dark LED around 50 with noise, a 2-frame blink at 160 every [periodMs]. */
    private fun run(periodMs: Long, seconds: Int, seed: Int = 1): PulseDetector {
        val d = PulseDetector(); val r = Random(seed)
        var t = 0L
        while (t < seconds * 1000) {
            val phase = (t - 2500).mod(periodMs)
            val lit = t >= 2500 && phase < 66
            d.feed(t, if (lit) 160.0 + r.nextDouble(-5.0, 5.0) else 50.0 + r.nextDouble(-4.0, 4.0))
            t += 33
        }
        return d
    }

    @Test fun countsEveryBlink() = assertEquals(9, run(periodMs = 2000, seconds = 20).count)

    @Test fun fastBlinksStillCounted() = assertEquals(22, run(periodMs = 800, seconds = 20).count) // blinks at 2.5 s + 0.8 s × 0..21

    @Test fun noiseAloneCountsNothing() {
        val d = PulseDetector(); val r = Random(3)
        for (i in 0 until 600) d.feed(i * 33L, 50.0 + r.nextDouble(-6.0, 6.0))
        assertEquals(0, d.count)
    }

    @Test fun wattsFromBlinkIntervals() {
        // Design example: 10 blinks in 8 s at 3200 imp/kWh is 1,406 W.
        assertEquals(1406.25, Energy.watts(10, 3200, 8.0), 0.01)
        val d = run(periodMs = 800, seconds = 20)   // 0.8 s per blink at 3200 imp/kWh = 1,406 W
        assertEquals(1406.0, d.watts(3200)!!, 30.0)
    }
}
