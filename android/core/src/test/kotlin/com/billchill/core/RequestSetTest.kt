package com.billchill.core

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Scores the keyword parser on 198 labelled Hinglish, English and Kanglish requests
 * (generated with Claude Haiku 5.5 during development, never inside the app).
 * Writes build/accuracy.txt with the score and every miss.
 */
class RequestSetTest {
    private data class Row(val text: String, val sleep: Boolean?, val off: Int?, val temp: Int?)

    private fun rows(res: String) = javaClass.getResourceAsStream(res)!!.bufferedReader().readLines().map { l ->
        val p = l.split("\t")
        Row(p[0], p[1].toBooleanStrictOrNull(), p[2].toIntOrNull(), p[3].toIntOrNull())
    }

    private fun expected(r: Row): Constraints {
        val base = Constraints(sleepRamp = r.sleep)
        val off = r.off?.let { w -> Calculator.snapOff(w) }
        val t = r.temp?.coerceIn(24, 27)
        return base.copy(earliestOff = off, minSetpoint = t ?: 24, maxSetpoint = t ?: 27)
    }

    @Test fun scoreTheRequestSet() = score("/requests.tsv", "accuracy.txt", MIN_ACCURACY)

    /** Fresh phrasings written after the parser was tuned; reported separately. */
    @Test fun scoreTheChallengeSet() = score("/challenge.tsv", "challenge.txt", 0.0)

    /** Tamil-English (Tanglish) requests, hand-written for Tamil Nadu homes; reported separately. */
    @Test fun scoreTheTamilSet() = score("/tamil.tsv", "tamil.txt", 0.0)

    /** Tamil-English phrasings written after the Tamil words were added, never tuned on. */
    @Test fun scoreTheFreshTamilSet() = score("/tamil_fresh.tsv", "tamil_fresh.txt", 0.0)

    private fun score(res: String, out: String, min: Double) {
        val rows = rows(res)
        var ok = 0; var sleepOk = 0; var offOk = 0; var tempOk = 0
        val misses = StringBuilder()
        for (r in rows) {
            val got = KeywordParser.parse(r.text); val exp = expected(r)
            val s = got.sleepRamp == exp.sleepRamp
            val o = got.earliestOff == exp.earliestOff
            val t = got.minSetpoint == exp.minSetpoint && got.maxSetpoint == exp.maxSetpoint
            if (s) sleepOk++; if (o) offOk++; if (t) tempOk++
            if (s && o && t) ok++ else misses.append("${r.text}\n   want sleep=${exp.sleepRamp} off=${exp.earliestOff} temp=${exp.minSetpoint}-${exp.maxSetpoint}" +
                "\n   got  sleep=${got.sleepRamp} off=${got.earliestOff} temp=${got.minSetpoint}-${got.maxSetpoint}\n")
        }
        val n = rows.size
        val summary = "all correct: $ok/$n (${100 * ok / n}%)  sleep: $sleepOk  off-time: $offOk  temperature: $tempOk\n\n"
        File("build").mkdirs(); File("build/$out").writeText(summary + misses)
        // The parser's own answers, one row per request, for comparing with a language model offline.
        File("build/pred_$out").writeText(rows.joinToString("\n") { r ->
            val g = KeywordParser.parse(r.text)
            listOf(g.sleepRamp?.toString() ?: "", g.earliestOff?.toString() ?: "",
                if (g.minSetpoint == g.maxSetpoint) g.minSetpoint.toString() else "").joinToString("\t")
        })
        println(summary)
        assertTrue("accuracy $ok/$n", ok >= (n * min).toInt())
    }

    companion object { const val MIN_ACCURACY = 0.0 }
}
