package com.billchill.core

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class SchemesTest {
    @Test fun tamilNaduBillsEveryTwoMonthsUnderTheFiveHundredSlab() {
        assertEquals(60, Schemes.TAMIL_NADU.cycleDays)
        assertEquals(500.0, Schemes.TAMIL_NADU.defaultLimit, 0.0)
    }

    @Test fun karnatakaIsMonthlyWithTheTwoHundredCap() {
        assertEquals(30, Schemes.KARNATAKA.cycleDays)
        assertEquals(200.0, Schemes.KARNATAKA.defaultLimit, 0.0)
    }

    @Test fun everyPresetButOtherNamesASource() {
        Schemes.all.filter { it.id != "other" }.forEach { assertTrue(it.id, it.sources.isNotEmpty()) }
        assertTrue(Schemes.all.flatMap { it.sources }.all { it.url.startsWith("https://") })
    }

    @Test fun unknownIdFallsBackToKarnataka() {
        assertEquals(Schemes.KARNATAKA, Schemes.byId(null))
        assertEquals(Schemes.TAMIL_NADU, Schemes.byId("tn"))
    }

    @Test fun sixtyDayCycleCountsPastDayThirty() {
        assertEquals(45, Household.dayOfCycle(1000, 1044, Schemes.TAMIL_NADU.cycleDays))
        assertEquals(30, Household.dayOfCycle(1000, 1044, Schemes.KARNATAKA.cycleDays))
    }

    @Test fun baselineComesFromTheCeewOffSeasonMedian() {
        assertEquals(3.15, Baseline.UNITS_PER_DAY, 0.0)
        assertTrue(Baseline.source.url.contains("GOCHJH"))
    }

    /** A Tamil Nadu home mid-cycle: the habit overshoots 500, the Tamil request finds a plan under it. */
    @Test fun tamilNaduSampleHomeHasAPlanUnderTheSlabLine() {
        val s = Status(unitsSoFar = 220.0, dayOfCycle = 28, cycleDays = 60, baseDailyUnits = Baseline.UNITS_PER_DAY, limitUnits = 500.0)
        val habit = Plan(setpointC = 18, sleepRamp = false, offMinutes = 390)
        assertTrue(Calculator.project(s, Calculator.acUnitsPerNight(habit, emptyList(), 1500.0, 23 * 60)) > 600)
        val wishes = KeywordParser.parse("Bill 500 units kulla irukkanum, nalla thoonganum")
        val plans = Calculator.searchPlans(s, emptyList(), 1500.0, 23 * 60, wishes)
        assertTrue(plans.isNotEmpty())
        assertTrue(plans.all { it.projectedUnits <= 500.0 - Calculator.SAFETY_MARGIN })
    }

    /** The app's sample home (AppModel.loadSample): Gruha Jyothi, the habit overshoots 200, the headline request fits. */
    @Test fun gruhaJyothiSampleHomeHasAFreePlan() {
        val s = Status(unitsSoFar = 90.0, dayOfCycle = 18, cycleDays = 30, baseDailyUnits = Baseline.UNITS_PER_DAY, limitUnits = 200.0)
        val habit = Plan(setpointC = 18, sleepRamp = false, offMinutes = 390)
        assertTrue(Calculator.project(s, Calculator.acUnitsPerNight(habit, emptyList(), 1500.0, 23 * 60)) > 240)
        val wishes = KeywordParser.parse("Free bill chahiye, par neend kharab nahi honi chahiye")
        val plans = Calculator.searchPlans(s, emptyList(), 1500.0, 23 * 60, wishes)
        assertTrue(plans.isNotEmpty())
        assertTrue(plans.all { it.projectedUnits <= 200.0 - Calculator.SAFETY_MARGIN })
    }

    @Test fun karnatakaIsListedFirst() = assertEquals(Schemes.KARNATAKA, Schemes.all.first())
}
