package com.billchill.core

/** Measured AC power at one setpoint (from Watt Check). */
data class WattPoint(val setpointC: Int, val watts: Double)

/** A night plan. offMinutes is the clock time the AC turns off, in minutes after midnight. */
data class Plan(val setpointC: Int, val sleepRamp: Boolean, val offMinutes: Int)

data class Status(
    val unitsSoFar: Double,
    val dayOfCycle: Int,
    val cycleDays: Int,
    val baseDailyUnits: Double,
    val limitUnits: Double,
) {
    val daysLeft: Int get() = (cycleDays - dayOfCycle).coerceAtLeast(0)
}

/** What the user asked for. Null means "no preference". */
data class Constraints(
    val minSetpoint: Int = 24,
    val maxSetpoint: Int = 27,
    val earliestOff: Int? = null,
    val sleepRamp: Boolean? = null,
    /** True when the person named a clock time ("off at 4"): switch off exactly then, not later. */
    val exactOff: Boolean = false,
) {
    /** Whether a plan's switch-off time is allowed by this wish. */
    fun allowsOff(off: Int) = earliestOff == null || (if (exactOff) off == earliestOff else off >= earliestOff)
}

data class PlanResult(
    val plan: Plan,
    val acUnitsPerNight: Double,
    val projectedUnits: Double,
    val marginUnits: Double,
)
