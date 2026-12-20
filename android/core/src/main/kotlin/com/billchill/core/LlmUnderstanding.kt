package com.billchill.core

/**
 * Everything about the on-device language model that can be tested without a phone:
 * the prompt, reading the model's JSON reply, and comparing it with the keyword parser.
 * The model only chooses constraints. The calculator still produces every number.
 */
object LlmUnderstanding {
    const val SYSTEM = """You read a request about a bedroom air conditioner and extract three fields as JSON. Reply with JSON only.
Be strict. Use null for any field the request does not clearly state. Never guess and never copy values from the examples.
- "sleep": true only if the request asks for gradual change, the AC's sleep mode, or says someone feels cold. false only if it asks for a constant temperature or says no sleep mode. Otherwise null.
- "off": a clock time written in the request for the AC to switch off or run until, as 24-hour "HH:MM". Otherwise null. Numbers that are not times (people, units, rupees) are not times.
- "temp": a temperature in Celsius written in the request, as an integer. Otherwise null. Numbers that are not temperatures are not temperatures.
The request may be English, Hindi in Roman letters, Kannada in Roman letters, or a mix."""

    /** Worked examples shown to the model. None of them appear in the test sets. */
    val SHOTS: List<Pair<String, String>> = listOf(
        "keep it at 24 and turn off at 6 am" to """{"sleep":null,"off":"06:00","temp":24}""",
        "please keep the bill free this month" to """{"sleep":null,"off":null,"temp":null}""",
        "raat ko dheere dheere thanda kam karna" to """{"sleep":true,"off":null,"temp":null}""",
        "no sleep mode, constant 26 please" to """{"sleep":false,"off":null,"temp":26}""",
        "we are 5 people, bill 180 units ke andar rakhna" to """{"sleep":null,"off":null,"temp":null}""",
        "AC chalao" to """{"sleep":null,"off":null,"temp":null}""",
        "3 baje band kar do" to """{"sleep":null,"off":"03:00","temp":null}""",
        "mommy ko thand lagti hai, sleep mode laga do" to """{"sleep":true,"off":null,"temp":null}""",
        "garmi bahut hai, 25 pe rakho" to """{"sleep":null,"off":null,"temp":25}""",
        "sleep mode mat lagana" to """{"sleep":false,"off":null,"temp":null}""",
        "ratri 5 ge off maadi" to """{"sleep":null,"off":"05:00","temp":null}""",
        "thank you, good night" to """{"sleep":null,"off":null,"temp":null}""",
    )

    /** The Qwen2.5 chat template (ChatML), ending where the model should start writing. */
    fun qwenPrompt(request: String): String = buildString {
        append("<|im_start|>system\n").append(SYSTEM).append("<|im_end|>\n")
        for ((q, a) in SHOTS) {
            append("<|im_start|>user\n").append(q).append("<|im_end|>\n")
            append("<|im_start|>assistant\n").append(a).append("<|im_end|>\n")
        }
        append("<|im_start|>user\n").append(request.trim()).append("<|im_end|>\n<|im_start|>assistant\n")
    }

    private val sleepRe = Regex(""""sleep"\s*:\s*(true|false|null)""")
    private val offRe = Regex(""""off"\s*:\s*(?:"(\d{1,2}):(\d{2})"|null)""")
    private val tempRe = Regex(""""temp"\s*:\s*(-?\d{1,3}|null)""")

    /**
     * Reads the model's reply. Returns null when the reply is not usable, so the caller falls back
     * to the keyword parser. Every value is checked and clamped here, whatever the model wrote.
     */
    fun parseReply(raw: String): Constraints? {
        val start = raw.indexOf('{'); val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val json = raw.substring(start, end + 1)
        val sleepM = sleepRe.find(json) ?: return null
        val offM = offRe.find(json) ?: return null
        val tempM = tempRe.find(json) ?: return null
        val sleep = when (sleepM.groupValues[1]) { "true" -> true; "false" -> false; else -> null }
        val off = offM.groups[1]?.let { h ->
            val hour = h.value.toInt(); val min = offM.groupValues[2].toInt()
            if (hour > 23 || min > 59) return null
            Calculator.snapOff(hour * 60 + min)
        }
        val temp = tempM.groupValues[1].toIntOrNull()?.coerceIn(24, 27)
        return Constraints(
            minSetpoint = temp ?: 24, maxSetpoint = temp ?: 27,
            earliestOff = off, sleepRamp = sleep,
        )
    }

    /**
     * What the on-device model read, next to the keyword parser's reading. The parser's reading is what
     * gets planned. Measured on 242 labelled requests, a 0.5B model letting its answer win, or filling
     * gaps the parser left, scored below the parser alone, so the model only checks it.
     */
    data class Reading(val used: Constraints, val model: Constraints?) {
        // The model gives a time but not whether it was "at" or "at least until"; the parser's reading of that is kept.
        val modelAgrees: Boolean get() = model != null && model.copy(exactOff = used.exactOff) == used
    }

    fun check(llm: Constraints?, parser: Constraints) = Reading(used = parser, model = llm)
}
