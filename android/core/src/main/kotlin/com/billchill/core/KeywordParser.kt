package com.billchill.core

/**
 * Turns an English, Hinglish, Kannada-English or Tamil-English request into plan constraints without a language model.
 * It is the fallback when the on-device model is slow, hot or unsure, and it is scored
 * against a labelled request set in RequestSetTest.
 */
object KeywordParser {
    private val noSleep = Regex(
        """\b(no|naa|without|not|nahi|nahin|mat|band|off|bina)\s+(\w+\s+){0,2}(sleep|ramp)|(sleep|ramp)\s*(mode)?\s+(\w+\s+){0,2}(nahi|nahin|band|mat|off|nako|beda|bekilla|bedi|venam|vendam|vendaam|venaam|illama|illaama|illa)|dont use sleep|don't use sleep|sleep mode (is )?(off|not)|""" +
            """\b(constant|steady|flat|same temp\w*|fixed?|hold|no changes?|not changing|changing|unchanged|ek jaisa|ek hi|change aagbedi|change aagbeda|change maadbedi|maathaadh\w*|maathadh\w*|maathaam\w*|maatham\w*|apdiye|(mat|nahi|na) (badlo|badalna|change))\b"""
    )
    private val yesSleep = Regex(
        """\b(sleep mode|sleep ramp|gradual\w*|slowly|gentle|gently|dheere|aahista|ease|reduce (the )?cooling|kam karna|badhao|warm up|warmer|warm karo|warm karte|thoda warm|less cooling|taper|step up|raise it|konjam konjama|kammi pannu|warm aa|warm ah)\b"""
    )
    private val cold = Regex("""\b(cold|thand|thandi|chill|chills|chilly|shiver|shivering|kambal|blanket|sardi|thandh|thumba thand|kulir\w*)\b""")
    private val notCold = Regex("""not (too |very |so )?(cold|chilly)|nahi (jyada |bahut )?thand|thand nahi|kulir illa\w*""")
    private val morning = Regex("""subah tak|till morning|until morning|neend (poori|acchi|achhi|puri|kharab nahi)|beligge varege|varege nidde|sleep(s)? (well|comfortabl\w*)|chain ki neend|aaram se so|vidiy\w* varai\w*|nalla thoong\w*|nalla thookam""")
    private val offWord = Regex("""\b(off|band|bandh|bund|stop|shut|switch|turn|chalao|chalana|chalta|chalaao|run|till|until|tak|by|varege|irali|pannu|varaikkum|varai|odattum|odanum|aagattum|nirut\w*|niruth\w*|anach\w*|anaich\w*|odak\w*)\b""")
    private val words = mapOf("one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "eleven" to 11, "twelve" to 12)

    private val tamilNumbers = mapOf("onnu" to 1, "rendu" to 2, "moonu" to 3, "naalu" to 4, "anju" to 5, "aaru" to 6, "ezhu" to 7)

    private val time = Regex("""\b(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm|baje|bajey|bajne|bajke|bje|ge|varege|o'?\s?clock|oclock|mani\w*|gantege)?\b""")
    private val halfPast = Regex("""half past (\w+)""")
    private val morningWord = Regex("""\b(am|subah|morning|beligge|savere|sawere|kaalai\w*|vidiya\w*)\b""")
    private val quarterPast = Regex("""quarter past (\w+)""")
    private val unitAfter = Regex("""^\s*(units?|log|people|members?|rs|rupees?|kwh|days?|din|hours?|ghante|%|percent|years?|saal|bar|baar|per\b|peru)""")
    private val tempAfter = Regex("""^\s*(°|degrees?|deg\b|c\b|pe\b|par\b)""")

    fun parse(text: String): Constraints {
        val t = text.lowercase().replace("’", "'")
        var c = Constraints()

        // Temperature: a 16..30 number that is not a time and not a count of something else.
        var tempFound: Int? = null
        var offMinutes: Int? = null
        for (m in time.findAll(t)) {
            val h = m.groupValues[1].toInt()
            val mm = m.groupValues[2]
            val marker = m.groupValues[3]
            val after = t.substring(m.range.last + 1)
            val before = t.substring(0, m.range.first)
            if (unitAfter.containsMatchIn(after)) continue
            val isTime = marker.isNotEmpty() || mm.isNotEmpty() ||
                (h in 1..12 && Regex("""(at|by|till|until|to|upto)\s*$""").containsMatchIn(before) && !tempAfter.containsMatchIn(after))
            if (isTime && h in 0..24) {
                if (offMinutes == null && (offWord.containsMatchIn(t))) {
                    var hour = h % 12
                    if (marker == "pm" || (marker.isEmpty() && false)) hour += 12
                    if (marker.isEmpty() && h in 13..24) hour = h % 24
                    // A bedtime AC: 8 to 11 with no morning word is evening, and 12 is midnight.
                    if (marker != "am" && marker != "pm" && h in 8..11 && !morningWord.containsMatchIn(t)) hour = h + 12
                    offMinutes = hour * 60 + (mm.ifEmpty { "0" }.toInt())
                }
            } else if (h in 16..30 && mm.isEmpty() && tempFound == null) {
                tempFound = h
            }
        }
        halfPast.find(t)?.let { m -> words[m.groupValues[1]]?.let { offMinutes = it * 60 + 30 } }
        quarterPast.find(t)?.let { m -> words[m.groupValues[1]]?.let { offMinutes = it * 60 + 15 } }
        if (offMinutes == null) {
            Regex("""\b(onnu|rendu|moonu|naalu|anju|aaru|ezhu)\s+mani\w*""").find(t)?.let { m ->
                offMinutes = tamilNumbers[m.groupValues[1]]!! * 60
            }
        }
        if (offMinutes == null) {
            Regex("""(?:at|by|till|until|off at|stop at)\s+(one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve)\b""").find(t)?.let { m ->
                if (offWord.containsMatchIn(t)) offMinutes = words[m.groupValues[1]]!! * 60
            }
        }

        if (tempFound != null) { val v = tempFound.coerceIn(24, 27); c = c.copy(minSetpoint = v, maxSetpoint = v) }
        if (offMinutes != null) {
            val snapped = Calculator.snapOff(offMinutes!!)
            c = c.copy(earliestOff = snapped, exactOff = true)
        } else if (morning.containsMatchIn(t)) {
            c = c.copy(earliestOff = 5 * 60 + 30)
        }

        // Sleep ramp: a refusal wins, then an explicit request, then a cold family member.
        c = when {
            noSleep.containsMatchIn(t) && !Regex("""sleep mode (on|chahiye|lagao|laga do|podu|venum|vennum)""").containsMatchIn(t) -> c.copy(sleepRamp = false)
            yesSleep.containsMatchIn(t) -> c.copy(sleepRamp = true)
            cold.containsMatchIn(notCold.replace(t, " ")) -> c.copy(sleepRamp = true)
            else -> c
        }
        return c
    }
}
