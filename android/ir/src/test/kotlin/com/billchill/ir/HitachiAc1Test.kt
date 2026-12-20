package com.billchill.ir

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Vectors are copied from IRremoteESP8266's test/ir_Hitachi_test.cpp (LGPL-2.1). */
class HitachiAc1Test {
    private fun hex(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    private val cool32 = hex(0xB2, 0xAE, 0x4D, 0x91, 0xF0, 0x61, 0xCC, 0, 0, 0, 0, 0x30, 0x04)
    private val cool31 = hex(0xB2, 0xAE, 0x4D, 0x91, 0xF0, 0x61, 0x8C, 0, 0, 0, 0, 0x20, 0x68)
    private val cool30 = hex(0xB2, 0xAE, 0x4D, 0x91, 0xF0, 0x61, 0xF4, 0, 0, 0, 0, 0x20, 0xC4)
    private val auto25Swing = hex(0xB2, 0xAE, 0x4D, 0x91, 0xF0, 0xE1, 0xA4, 0, 0, 0, 0, 0x61, 0x24)
    private val knownGood = hex(0xB2, 0xAE, 0x4D, 0x51, 0xF0, 0x61, 0x84, 0, 0, 0, 0, 0x10, 0x98)

    @Test fun upstreamChecksumsAreValid() {
        for (v in listOf(cool32, cool31, cool30, auto25Swing, knownGood)) assertTrue(HitachiAc1.validChecksum(v))
    }

    @Test fun reconstructsKnownGoodFrame() {
        val ac = HitachiAc1(model = HitachiModel.B, power = false, powerToggle = true, mode = HitachiMode.Cool, temp = 23,
            fan = HitachiFan.Auto, swingV = false, swingH = false)
        assertArrayEquals(knownGood, ac.bytes())
    }

    @Test fun coolAtThirtyOneToThirtyTwo() {
        assertArrayEquals(cool31, HitachiAc1(mode = HitachiMode.Cool, temp = 31, swingV = false).bytes())
        assertArrayEquals(cool30, HitachiAc1(mode = HitachiMode.Cool, temp = 30, swingV = false).bytes())
        assertArrayEquals(cool32, HitachiAc1(mode = HitachiMode.Cool, temp = 32, swingV = false, powerToggle = true).bytes())
    }

    @Test fun autoModeIgnoresTemperature() {
        val ac = HitachiAc1(mode = HitachiMode.Auto, temp = 20, swingToggle = true)
        assertEquals(25, ac.tempC)
        assertArrayEquals(auto25Swing, ac.bytes())
    }

    @Test fun temperatureIsClampedToTheRemoteRange() {
        val ac = HitachiAc1(mode = HitachiMode.Cool)
        ac.tempC = 10; assertEquals(16, ac.tempC)
        ac.tempC = 40; assertEquals(32, ac.tempC)
    }

    @Test fun everyTemperatureRoundTrips() {
        for (t in 16..32) {
            val ac = HitachiAc1(mode = HitachiMode.Cool, temp = t)
            assertEquals(t, HitachiAc1.tempOf(ac.bytes()))
            assertTrue(HitachiAc1.validChecksum(ac.bytes()))
        }
    }

    @Test fun sleepOnlyInCoolAndAuto() {
        val cool = HitachiAc1(mode = HitachiMode.Cool, sleep = 2)
        assertEquals(2, cool.sleep)
        assertEquals(2, (cool.bytes()[11].toInt() shr 1) and 0b111)
        val fan = HitachiAc1(mode = HitachiMode.Fan, sleep = 2)
        assertEquals(0, fan.sleep)
        val dry = HitachiAc1(mode = HitachiMode.Dry, fan = HitachiFan.High)
        assertEquals(HitachiFan.Low, dry.fan)
    }

    @Test fun offTimerIsStoredBitReversed() {
        val ac = HitachiAc1(mode = HitachiMode.Cool, offTimerMinutes = 390)
        val b = ac.bytes()
        val stored = ((b[7].toInt() and 0xFF) shl 8) or (b[8].toInt() and 0xFF)
        assertEquals(390, HitachiAc1.reverseBits(stored, 16))
        assertTrue(HitachiAc1.validChecksum(b))
    }

    @Test fun pulsesMatchUpstreamTiming() {
        // Upstream: "m3400s3400" then bits for 0xB2 = 1,0,1,1,0,0,1,0 as mark 400 + space 1250 or 500.
        val p = HitachiAc1(model = HitachiModel.A).pulses()
        assertEquals(3400, p[0]); assertEquals(3400, p[1])
        assertEquals(listOf(1250, 500, 1250, 1250, 500, 500, 1250, 500), (0 until 8).map { p[3 + it * 2] })
        assertEquals(2 + 104 * 2 + 2, p.size)
        assertEquals(400, p[p.size - 2])
    }
}
