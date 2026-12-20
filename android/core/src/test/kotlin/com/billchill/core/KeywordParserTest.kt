package com.billchill.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        assertEquals(270, KeywordParser.parse("4 baje band kar do").earliestOff)

    @Test fun englishOffTime() = assertEquals(390, KeywordParser.parse("turn off at 6:30 am").earliestOff)

    @Test fun numberWithoutOffWordIsIgnored() = assertNull(KeywordParser.parse("5 baje uthna hai").earliestOff)
}
