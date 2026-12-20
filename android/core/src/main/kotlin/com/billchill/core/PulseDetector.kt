package com.billchill.core

import kotlin.math.max
import kotlin.math.sqrt

/**
 * Counts the electricity meter's LED blinks from the brightness of a small patch of camera frames.
 * Feed one brightness value per frame. A blink is a jump well above the recent average,
 * counted once, after the brightness has dropped back down.
 */
class PulseDetector(
    private val windowMs: Long = 2000,
    private val minGapMs: Long = 120,
    private val minJump: Double = 12.0,
) {
    private val window = ArrayDeque<Pair<Long, Double>>()
    private var armed = true
    private var lastBlinkAt = Long.MIN_VALUE / 2
    val blinkTimes = mutableListOf<Long>()
    val count: Int get() = blinkTimes.size

    /** Returns true when this frame starts a new blink. */
    fun feed(timeMs: Long, brightness: Double): Boolean {
        while (window.isNotEmpty() && timeMs - window.first().first > windowMs) window.removeFirst()
        var blink = false
        if (window.size >= 15) {
            val mean = window.sumOf { it.second } / window.size
            val sd = sqrt(window.sumOf { (it.second - mean) * (it.second - mean) } / window.size)
            if (armed && brightness > mean + max(3 * sd, minJump) && timeMs - lastBlinkAt >= minGapMs) {
                blink = true; armed = false; lastBlinkAt = timeMs; blinkTimes += timeMs
            } else if (!armed && brightness < mean + max(sd, minJump / 3)) {
                armed = true
            }
        }
        window.addLast(timeMs to brightness)
        return blink
    }

    /** Watts from the blinks seen so far, or null until there are at least two. */
    fun watts(impPerKwh: Int): Double? {
        if (blinkTimes.size < 2) return null
        val seconds = (blinkTimes.last() - blinkTimes.first()) / 1000.0
        return Energy.watts(blinkTimes.size - 1, impPerKwh, seconds)
    }

    fun reset() { window.clear(); blinkTimes.clear(); armed = true; lastBlinkAt = Long.MIN_VALUE / 2 }
}

object Energy {
    /** Each blink is 1/impPerKwh kWh. watts = 3,600,000 × intervals ÷ (imp/kWh × seconds). */
    fun watts(intervals: Int, impPerKwh: Int, seconds: Double): Double =
        3_600_000.0 * intervals / (impPerKwh * seconds)
}
