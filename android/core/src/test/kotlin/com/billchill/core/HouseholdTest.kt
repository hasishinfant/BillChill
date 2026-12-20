package com.billchill.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HouseholdTest {
    @Test fun billReadingDayIsDayOne() {
        assertEquals(1, Household.dayOfCycle(100, 100, 30))
        assertEquals(14, Household.dayOfCycle(100, 113, 30))
        assertEquals(30, Household.dayOfCycle(100, 200, 30))  // overdue bill: stays on the last day
        assertEquals(1, Household.dayOfCycle(100, 90, 30))    // start date in the future
    }

    @Test fun dailyTotalNeedsTwoReadingsADayApart() {
        assertNull(Household.dailyTotal(listOf(Reading(10, 100.0))))
        assertNull(Household.dailyTotal(listOf(Reading(10, 100.0), Reading(10, 104.0))))
        assertEquals(6.0, Household.dailyTotal(listOf(Reading(10, 100.0), Reading(15, 130.0)))!!, 1e-9)
        assertEquals(6.0, Household.dailyTotal(listOf(Reading(15, 130.0), Reading(10, 100.0)))!!, 1e-9)  // order does not matter
    }

    @Test fun meterGoingBackwardsIsNotLearned() =
        assertNull(Household.dailyTotal(listOf(Reading(10, 130.0), Reading(15, 100.0))))

    @Test fun baseIsTotalMinusTheUsualAcNight() {
        val r = listOf(Reading(10, 100.0), Reading(20, 180.0))  // 8 units a day
        assertEquals(3.0, Household.learnedBaseDaily(r, 5.0)!!, 1e-9)
        assertEquals(0.0, Household.learnedBaseDaily(r, 9.0)!!, 1e-9)  // AC estimate above the total: never negative
    }

    @Test fun clockText() {
        assertEquals(390, Household.parseClock("06:30")); assertEquals(390, Household.parseClock("6.30"))
        assertEquals(360, Household.parseClock("6")); assertNull(Household.parseClock("25:00")); assertNull(Household.parseClock("six"))
    }
}
