package com.billchill.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {
    @Test fun slabsAreTelescopic() {
        assertEquals(400 * 4.95, Money.slabCharge(400.0), 1e-6)
        assertEquals(400 * 4.95 + 100 * 6.65 + 50 * 8.80, Money.slabCharge(550.0), 1e-6)
    }

    @Test fun tamilNaduLosesHundredFreeUnitsPastFiveHundred() {
        val at500 = Money.bill(Schemes.TAMIL_NADU, 500.0, 500.0, null)!!
        val at501 = Money.bill(Schemes.TAMIL_NADU, 501.0, 500.0, null)!!
        assertEquals(300 * 4.95 - 100 * 4.95 + 100 * 6.65, at500, 1e-6)   // 200 free, off the bottom
        assertTrue("one unit more costs about Rs 500", at501 - at500 > 480)
        assertEquals(0.0, Money.bill(Schemes.TAMIL_NADU, 150.0, 500.0, null)!!, 1e-6)
    }

    @Test fun karnatakaChargesOnlyUnitsAboveTheEntitlementAndNeedsAPrice() {
        assertNull(Money.bill(Schemes.KARNATAKA, 250.0, 200.0, null))
        assertEquals(50 * 6.0, Money.bill(Schemes.KARNATAKA, 250.0, 200.0, 6.0)!!, 1e-6)
        assertEquals(0.0, Money.bill(Schemes.KARNATAKA, 180.0, 200.0, 6.0)!!, 1e-6)
    }

    @Test fun crossingDayAndNightlyBudget() {
        val s = Status(unitsSoFar = 90.0, dayOfCycle = 18, cycleDays = 30, baseDailyUnits = 3.15, limitUnits = 200.0)
        assertEquals(26, Money.crossingDay(s, 14.0))               // 110 left at 14 a day: 8 days
        assertNull(Money.crossingDay(s, 5.0))                     // 60 more by day 30, never crosses
        assertEquals((200 - 5 - 90 - 3.15 * 12) / 12, Money.nightlyBudget(s), 1e-9)
        assertEquals(0.0, Money.nightlyBudget(s.copy(unitsSoFar = 199.0)), 0.0)
    }

    @Test fun speaksTheLanguageItWasAskedIn() {
        assertEquals(PlanWords.Lang.TA, PlanWords.detect("Amma ku kulirudhu"))
        assertEquals(PlanWords.Lang.KN, PlanWords.detect("4 gantege off maadi"))
        assertEquals(PlanWords.Lang.HI, PlanWords.detect("Free bill chahiye, par neend kharab nahi honi chahiye"))
        assertEquals(PlanWords.Lang.EN, PlanWords.detect("switch off at 4 am"))
        val p = Plan(setpointC = 26, sleepRamp = true, offMinutes = 330)
        assertEquals("Tonight: 26 degrees, sleep mode on, off at 05:30. The bill stays under 200 units.", PlanWords.say(p, 200, PlanWords.Lang.EN))
        assertTrue(PlanWords.say(p, 500, PlanWords.Lang.TA).contains("500"))
    }

    @Test fun englishWithDoIsNotHindi() {
        assertEquals(PlanWords.Lang.EN, PlanWords.detect("please do switch off at 4"))
        assertEquals(PlanWords.Lang.HI, PlanWords.detect("4 baje band kar do"))
    }
}
