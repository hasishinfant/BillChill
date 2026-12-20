package com.billchill.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmUnderstandingTest {
    @Test fun readsACleanReply() {
        val c = LlmUnderstanding.parseReply("""{"sleep":true,"off":"05:30","temp":25}""")!!
        assertEquals(true, c.sleepRamp); assertEquals(330, c.earliestOff); assertEquals(25, c.minSetpoint); assertEquals(25, c.maxSetpoint)
    }

    @Test fun nullsMeanNoPreference() {
        val c = LlmUnderstanding.parseReply("""{"sleep":null,"off":null,"temp":null}""")!!
        assertEquals(Constraints(), c)
    }

    @Test fun toleratesTextAroundTheJson() {
        val c = LlmUnderstanding.parseReply("Sure! ```json\n{\"sleep\": false, \"off\": null, \"temp\": 26}\n```")!!
        assertEquals(false, c.sleepRamp); assertEquals(26, c.minSetpoint)
    }

    @Test fun clampsTemperatureAndSnapsTime() {
        val c = LlmUnderstanding.parseReply("""{"sleep":null,"off":"04:10","temp":18}""")!!
        assertEquals(24, c.minSetpoint); assertEquals(240, c.earliestOff)
        assertEquals(27, LlmUnderstanding.parseReply("""{"sleep":null,"off":null,"temp":35}""")!!.maxSetpoint)
    }

    @Test fun rejectsReplyThatIsNotUsable() {
        assertNull(LlmUnderstanding.parseReply("I cannot help with that"))
        assertNull(LlmUnderstanding.parseReply("""{"sleep":"maybe","off":null,"temp":null}"""))
        assertNull(LlmUnderstanding.parseReply("""{"sleep":null,"off":"25:99","temp":null}"""))
        assertNull(LlmUnderstanding.parseReply("""{"sleep":null}"""))
    }

    @Test fun parserReadingIsAlwaysWhatGetsPlanned() {
        val parser = Constraints(minSetpoint = 25, maxSetpoint = 25, earliestOff = 270)
        val r = LlmUnderstanding.check(Constraints(sleepRamp = true), parser)
        assertEquals(parser, r.used); assertTrue(!r.modelAgrees)
    }

    @Test fun agreementNeedsTheSameReading() {
        val p = Constraints(earliestOff = 330)
        assertTrue(LlmUnderstanding.check(Constraints(earliestOff = 330), p).modelAgrees)
        assertTrue(!LlmUnderstanding.check(null, p).modelAgrees)
        assertEquals(p, LlmUnderstanding.check(null, p).used)
    }

    @Test fun promptEndsWhereTheModelStartsAndHasEveryShot() {
        val p = LlmUnderstanding.qwenPrompt("ac 25 pe rakho")
        assertTrue(p.endsWith("<|im_start|>user\nac 25 pe rakho<|im_end|>\n<|im_start|>assistant\n"))
        assertEquals(LlmUnderstanding.SHOTS.size + 2, Regex("<\\|im_start\\|>user").findAll(p).count() + 1)
    }

    @Test fun everyShotAnswerIsReadableByTheParser() {
        for ((_, a) in LlmUnderstanding.SHOTS) assertTrue(a, LlmUnderstanding.parseReply(a) != null)
    }
}
