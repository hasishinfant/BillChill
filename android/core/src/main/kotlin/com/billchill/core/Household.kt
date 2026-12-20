package com.billchill.core

/** A meter reading and the day it was taken (days since 1970-01-01, as java.time.LocalDate.toEpochDay). */
data class Reading(val epochDay: Long, val kwh: Double)

/** Turns the family's own dates and meter readings into the numbers the calculator needs. */
object Household {
    /** Day of the billing cycle, counting the bill's reading day as day 1. */
    fun dayOfCycle(cycleStartEpochDay: Long, todayEpochDay: Long, cycleDays: Int): Int =
        (todayEpochDay - cycleStartEpochDay + 1).toInt().coerceIn(1, cycleDays)

    /** Units a day in total, from the first and last reading. Null until two readings are at least a day apart. */
    fun dailyTotal(readings: List<Reading>): Double? {
        val r = readings.sortedBy { it.epochDay }
        if (r.size < 2) return null
        val days = r.last().epochDay - r.first().epochDay
        if (days < 1) return null
        val perDay = (r.last().kwh - r.first().kwh) / days
        return if (perDay < 0) null else perDay
    }

    /**
     * Units a day used by everything except the AC: the measured daily total minus what the family's usual
     * AC night uses. Assumes the AC ran like the usual night on each of those days. Never below zero.
     */
    fun learnedBaseDaily(readings: List<Reading>, usualAcUnitsPerNight: Double): Double? =
        dailyTotal(readings)?.let { (it - usualAcUnitsPerNight).coerceAtLeast(0.0) }

    /** "06:30" or "6:30" or "6" -> 390. Null when it is not a time. */
    fun parseClock(text: String): Int? {
        val m = Regex("""^\s*(\d{1,2})(?:[:.](\d{2}))?\s*$""").find(text) ?: return null
        val h = m.groupValues[1].toInt(); val min = m.groupValues[2].ifEmpty { "0" }.toInt()
        return if (h in 0..23 && min in 0..59) h * 60 + min else null
    }
}
