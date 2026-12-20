package com.billchill.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class KeywordParserTest {
    @Test fun plainFreeBillKeepsDefaults() = assertEquals(Constraints(), KeywordParser.parse("Bill free rakhna hai"))

    @Test fun coldMeansSleepRamp() = assertEquals(true, KeywordParser.parse("Raat ko thand lagti hai").sleepRamp)

    @Test fun sleepWellMeansLateOff() =
        assertEquals(330, KeywordParser.parse("Free bill chahiye, par neend kharab nahi honi chahiye").earliestOff)

    @Test fun explicitTemperature() {
        val c = KeywordParser.parse("25 degree pe chalao")
        assertEquals(25, c.minSetpoint); assertEquals(25, c.maxSetpoint)
    }

    @Test fun temperatureClampedToSafeRange() = assertEquals(24, KeywordParser.parse("18 degree").minSetpoint)

    @Test fun offTimeSnapsToSearchedTimes() =
        assertEquals(240, KeywordParser.parse("4 baje band kar do").earliestOff)

    @Test fun englishOffTime() = assertEquals(390, KeywordParser.parse("turn off at 6:30 am").earliestOff)

    @Test fun numberWithoutOffWordIsIgnored() = assertNull(KeywordParser.parse("5 baje uthna hai").earliestOff)

    @Test fun eveningHoursWithoutAmMeanTonight() {
        assertEquals(60, KeywordParser.parse("raatri 11 ge band maadi").earliestOff)   // 23:00, nearest searched time 01:00
        assertEquals(390, KeywordParser.parse("subah 6:30 tak chalao").earliestOff)
        assertEquals(60, KeywordParser.parse("switch off at 12").earliestOff)          // midnight
    }

    @Test fun halfHourOffTimes() = assertEquals(150, KeywordParser.parse("2:30 baje band kar do").earliestOff)

    @Test fun tamilEnglishOffTimes() {
        assertEquals(240, KeywordParser.parse("4 mani ku off pannu").earliestOff)
        assertEquals(180, KeywordParser.parse("moonu manikku AC ah niruthunga").earliestOff)
        assertEquals(360, KeywordParser.parse("kaalai 6 mani varaikkum odattum").earliestOff)
        assertEquals(330, KeywordParser.parse("bill 500 units kulla irukkanum, nalla thoonganum").earliestOff)
    }

    @Test fun tamilEnglishSleepAndTemperature() {
        assertEquals(true, KeywordParser.parse("amma ku kulirudhu").sleepRamp)
        assertEquals(false, KeywordParser.parse("sleep mode venam, 26 la vai").sleepRamp)
        assertEquals(26, KeywordParser.parse("sleep mode venam, 26 la vai").minSetpoint)
        assertNull(KeywordParser.parse("kulir illama, aana nalla thoonganum").sleepRamp)
        assertNull(KeywordParser.parse("bill 500 units kulla irukkanum").earliestOff)   // 500 is a count, not a time
    }

    @Test fun clockTimeIsExactButMorningIsAtLeast() {
        assertTrue(KeywordParser.parse("4 gantege off maadi").exactOff)
        assertTrue(KeywordParser.parse("turn off at 6:30 am").exactOff)
        assertFalse(KeywordParser.parse("Free bill chahiye, par neend kharab nahi honi chahiye").exactOff)
    }

    @Test fun kannadaEnglishOffTimeButNotADuration() {
        assertEquals(240, KeywordParser.parse("4 gantege off maadi").earliestOff)
        assertNull(KeywordParser.parse("AC 4 ghante chalao").earliestOff)      // four hours, not four o'clock
    }
}
