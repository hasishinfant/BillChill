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
}
