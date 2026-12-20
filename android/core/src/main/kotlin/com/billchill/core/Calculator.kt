package com.billchill.core

import kotlin.math.abs

/** All the arithmetic. The language model never computes numbers; it calls these. */
object Calculator {
    /** Plans must end the month at least this many units under the limit. */
    const val SAFETY_MARGIN = 5.0
    /** Switch-off times the planner considers: every half hour from 01:00 to 07:00. */
    val OFF_TIMES = (2..14).map { it * 30 }

    /** The planner's off time nearest to a clock time, measured round the clock (23:00 is near 01:00). */
    fun snapOff(minutes: Int): Int = OFF_TIMES.minBy { val d = Math.floorMod(it - minutes, 1440); minOf(d, 1440 - d) }

    /** Watts at a setpoint: the measured curve if there is one, else an estimate from the rating. */
    fun acWatts(setpointC: Int, curve: List<WattPoint>, ratedWatts: Double): Double {
        val pts = curve.sortedBy { it.setpointC }.distinctBy { it.setpointC }
        if (pts.size >= 2) {
            val segments = pts.zipWithNext()
            val (a, b) = segments.firstOrNull { setpointC <= it.second.setpointC } ?: segments.last()
            val f = (setpointC - a.setpointC).toDouble() / (b.setpointC - a.setpointC)
            return (a.watts + f * (b.watts - a.watts)).coerceAtLeast(0.0)
        }
        // About 6% less energy per degree warmer: Bureau of Energy Efficiency, via Ministry of Power
        // (PIB, 2018) https://pib.gov.in/PressReleasePage.aspx?PRID=1537124 . The 70% duty at 24°C is a
        // starting guess; Watt Check replaces this whole formula with the family's own measurement.
        return ratedWatts * 0.7 * (1 - 0.06 * (setpointC - 24)).coerceAtLeast(0.3)
    }

    fun hoursOn(bedtime: Int, offMinutes: Int): Double = ((offMinutes - bedtime + 1440) % 1440) / 60.0

    /** Units (kWh) for one night. Sleep ramp: +1°C after the first hour, +2°C after the second. */
    fun acUnitsPerNight(plan: Plan, curve: List<WattPoint>, rated: Double, bedtime: Int): Double {
        val h = hoursOn(bedtime, plan.offMinutes)
        val w = { t: Int -> acWatts(t, curve, rated) }
        val wh = if (!plan.sleepRamp) w(plan.setpointC) * h
        else w(plan.setpointC) * minOf(h, 1.0) +
            w(plan.setpointC + 1) * (minOf(h, 2.0) - 1).coerceAtLeast(0.0) +
            w(plan.setpointC + 2) * (h - 2).coerceAtLeast(0.0)
        return wh / 1000
    }

    fun project(s: Status, acUnitsPerNight: Double): Double =
        s.unitsSoFar + s.daysLeft * (s.baseDailyUnits + acUnitsPerNight)

    private fun all(s: Status, curve: List<WattPoint>, rated: Double, bedtime: Int, c: Constraints) =
        (c.minSetpoint..c.maxSetpoint).flatMap { t ->
            listOf(false, true).filter { c.sleepRamp == null || it == c.sleepRamp }.flatMap { ramp ->
                OFF_TIMES.filter { c.allowsOff(it) }.map { off ->
                    val p = Plan(t, ramp, off)
                    val ac = acUnitsPerNight(p, curve, rated, bedtime)
                    val proj = project(s, ac)
                    PlanResult(p, ac, proj, s.limitUnits - proj)
                }
            }
        }

    /** Plans that stay SAFETY_MARGIN under the limit: coolest first, then latest off, then no ramp. */
    fun searchPlans(s: Status, curve: List<WattPoint>, rated: Double, bedtime: Int, c: Constraints): List<PlanResult> =
        all(s, curve, rated, bedtime, c)
            .filter { it.marginUnits >= SAFETY_MARGIN }
            .sortedWith(compareBy<PlanResult>({ it.plan.setpointC }, { -it.plan.offMinutes }, { it.plan.sleepRamp }))

    /** When nothing fits: the plan that goes over by the least. */
    fun leastOverrun(s: Status, curve: List<WattPoint>, rated: Double, bedtime: Int, c: Constraints): PlanResult =
        all(s, curve, rated, bedtime, c).maxBy { it.marginUnits }

    /**
     * When the wishes leave no plan under the limit: the plan that stays free while giving up the least.
     * Each 30 minutes of earlier switch-off, each degree outside the wished range and a different sleep
     * setting count as one step given up. Ties go to the later switch-off, then the cooler setpoint.
     * Null when even dropping every wish cannot keep the month free.
     */
    fun closestFreePlan(s: Status, curve: List<WattPoint>, rated: Double, bedtime: Int, wishes: Constraints): PlanResult? =
        searchPlans(s, curve, rated, bedtime, Constraints())
            .minWithOrNull(compareBy<PlanResult>({ givenUp(it.plan, wishes) }, { -it.plan.offMinutes }, { it.plan.setpointC }))

    fun givenUp(p: Plan, w: Constraints): Double {
        val off = w.earliestOff?.let { (if (w.exactOff) abs(it - p.offMinutes) else (it - p.offMinutes).coerceAtLeast(0)) / 30.0 } ?: 0.0
        val temp = when {
            p.setpointC < w.minSetpoint -> (w.minSetpoint - p.setpointC).toDouble()
            p.setpointC > w.maxSetpoint -> (p.setpointC - w.maxSetpoint).toDouble()
            else -> 0.0
        }
        val sleep = if (w.sleepRamp != null && w.sleepRamp != p.sleepRamp) 1.0 else 0.0
        return off + temp + sleep
    }
}
