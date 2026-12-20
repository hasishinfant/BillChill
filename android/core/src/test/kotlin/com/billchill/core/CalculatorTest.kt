package com.billchill.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorTest {
    private val curve = listOf(WattPoint(18, 1400.0), WattPoint(24, 1050.0))
    private val status = Status(unitsSoFar = 100.0, dayOfCycle = 14, cycleDays = 30,
                                baseDailyUnits = 2.0, limitUnits = 200.0)
    private val bedtime = 23 * 60

    @Test fun interpolatesMeasuredCurve() =
        assertEquals(1225.0, Calculator.acWatts(21, curve, ratedWatts = 1500.0), 0.01)

    @Test fun extrapolatesPastTheCurve() =
        assertEquals(992.0, Calculator.acWatts(25, curve, 1500.0), 1.0)

    @Test fun estimatesWithoutCurve() =
        assertEquals(1500 * 0.7 * 0.94, Calculator.acWatts(25, emptyList(), 1500.0), 0.01)

    @Test fun hoursAcrossMidnight() =
        assertEquals(6.5, Calculator.hoursOn(bedtime, offMinutes = 5 * 60 + 30), 1e-9)

    @Test fun unitsPerNightFlat() =
        assertEquals(1.05 * 6.5, Calculator.acUnitsPerNight(Plan(24, false, 330), curve, 1500.0, bedtime), 1e-6)

    @Test fun sleepRampUsesLessThanFlat() {
        val flat = Calculator.acUnitsPerNight(Plan(24, false, 330), curve, 1500.0, bedtime)
        val ramp = Calculator.acUnitsPerNight(Plan(24, true, 330), curve, 1500.0, bedtime)
        assertTrue(ramp < flat)
    }

    @Test fun projection() =
        assertEquals(100.0 + 16 * (2.0 + 3.0), Calculator.project(status, acUnitsPerNight = 3.0), 1e-9)

    @Test fun searchKeepsOnlyPlansUnderLimitWithMargin() {
        val r = Calculator.searchPlans(status, curve, 1500.0, bedtime, Constraints())
        assertTrue(r.isNotEmpty())
        assertTrue(r.all { it.marginUnits >= Calculator.SAFETY_MARGIN })
    }

    @Test fun searchPrefersCoolestThenLatestOff() {
        val r = Calculator.searchPlans(status, curve, 1500.0, bedtime, Constraints())
        val first = r.first().plan
        assertTrue(r.all { it.plan.setpointC >= first.setpointC })
    }

    @Test fun searchRespectsConstraints() {
        val c = Constraints(minSetpoint = 25, maxSetpoint = 26, earliestOff = 330, sleepRamp = true)
        val roomier = status.copy(unitsSoFar = 70.0) // late off needs more room under the limit
        val r = Calculator.searchPlans(roomier, curve, 1500.0, bedtime, c)
        assertTrue(r.isNotEmpty())
        assertTrue(r.all { it.plan.setpointC in 25..26 && it.plan.offMinutes >= 330 && it.plan.sleepRamp })
    }

    @Test fun aNamedClockTimeIsExact() {
        val r = Calculator.searchPlans(status.copy(unitsSoFar = 70.0), curve, 1500.0, bedtime, Constraints(earliestOff = 240, exactOff = true))
        assertTrue(r.isNotEmpty())
        assertTrue(r.all { it.plan.offMinutes == 240 })
        // Switching off later than the named time is a change, just like earlier.
        assertEquals(1.0, Calculator.givenUp(Plan(24, true, 270), Constraints(earliestOff = 240, exactOff = true)), 1e-9)
    }

    @Test fun searchReturnsEmptyWhenNothingFits() {
        val tight = status.copy(unitsSoFar = 199.0)
        assertTrue(Calculator.searchPlans(tight, curve, 1500.0, bedtime, Constraints()).isEmpty())
    }

    @Test fun leastOverrunWhenNothingFits() {
        val tight = status.copy(unitsSoFar = 199.0)
        val best = Calculator.leastOverrun(tight, curve, 1500.0, bedtime, Constraints())
        assertEquals(27, best.plan.setpointC)
        assertEquals(Calculator.OFF_TIMES.first(), best.plan.offMinutes)
    }

    @Test fun closestFreePlanGivesUpTheLeast() {
        // The demo household: 100 units by day 14, 2 units a day without the AC, a 1500 W AC, bed at 23:00.
        val st = Status(unitsSoFar = 100.0, dayOfCycle = 14, cycleDays = 30, baseDailyUnits = 2.0, limitUnits = 200.0)
        val wishes = Constraints(earliestOff = 330)
        assertTrue(Calculator.searchPlans(st, emptyList(), 1500.0, 23 * 60, wishes).isEmpty())
        val free = Calculator.closestFreePlan(st, emptyList(), 1500.0, 23 * 60, wishes)!!
        assertTrue(free.marginUnits >= Calculator.SAFETY_MARGIN)
        assertTrue(free.plan.offMinutes < 330)
        // Nothing that stays free gives up less.
        val best = Calculator.givenUp(free.plan, wishes)
        for (p in Calculator.searchPlans(st, emptyList(), 1500.0, 23 * 60, Constraints())) assertTrue(Calculator.givenUp(p.plan, wishes) >= best)
    }

    @Test fun noFreePlanAtAllGivesNull() {
        val st = Status(unitsSoFar = 199.0, dayOfCycle = 29, cycleDays = 30, baseDailyUnits = 5.0, limitUnits = 200.0)
        assertEquals(null, Calculator.closestFreePlan(st, emptyList(), 1500.0, 23 * 60, Constraints()))
    }

    @Test fun givenUpCountsEachKindOfCompromise() {
        val w = Constraints(minSetpoint = 24, maxSetpoint = 24, earliestOff = 330, sleepRamp = false)
        assertEquals(0.0, Calculator.givenUp(Plan(24, false, 330), w), 1e-9)
        assertEquals(5.0, Calculator.givenUp(Plan(26, true, 270), w), 1e-9)  // 2 degrees + sleep + 60 min
    }
}
