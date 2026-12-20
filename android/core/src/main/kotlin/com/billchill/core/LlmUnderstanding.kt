package com.billchill.core

/**
 * Everything about the on-device language model that can be tested without a phone:
 * the prompt, reading the model's JSON reply, and merging it with the keyword parser.
 * The model only chooses constraints. The calculator still produces every number.
 */
object LlmUnderstanding {
    const val SYSTEM = """You turn a family's request about their bedroom air conditioner into JSON. Reply with JSON only.
Fields:
- "sleep": true if they want the AC to ease off or warm up gradually, want the AC's sleep mode, or someone feels cold. false if they want a constant temperature or no sleep mode. null if they say nothing about it.
- "off": the time they want the AC to switch off or keep running until, as 24-hour "HH:MM" (for example "05:30"). null if no time is given. Ignore numbers that are not a time.
- "temp": the temperature in Celsius they ask for, as an integer. null if none is given. Ignore numbers that are not a temperature.
The request may be English, Hindi in Roman letters, Kannada in Roman letters, or a mix."""

    /** Worked examples shown to the model. None of them appear in the test sets. */
    val SHOTS: List<Pair<String, String>> = listOf(
        "keep it at 24 and turn off at 6 am" to """{"sleep":null,"off":"06:00","temp":24}""",
        "raat ko dheere dheere thanda kam karna" to """{"sleep":true,"off":null,"temp":null}""",
        "no sleep mode, constant 26 please" to """{"sleep":false,"off":null,"temp":26}""",
        "we are 5 people, bill 180 units ke andar rakhna" to """{"sleep":null,"off":null,"temp":null}""",
        "3 baje band kar do aur 25 pe rakho" to """{"sleep":null,"off":"03:00","temp":25}""",
        "mommy ko thand lagti hai, sleep mode laga do" to """{"sleep":true,"off":null,"temp":null}""",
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
            Calculator.OFF_TIMES.minBy { kotlin.math.abs(it - (hour * 60 + min)) }
        }
        val temp = tempM.groupValues[1].toIntOrNull()?.coerceIn(24, 27)
        return Constraints(
            minSetpoint = temp ?: 24, maxSetpoint = temp ?: 27,
            earliestOff = off, sleepRamp = sleep,
        )
    }

    /** True when the constraints pin the temperature to one value. */
    private fun hasTemp(c: Constraints) = c.minSetpoint == c.maxSetpoint

    /**
     * Combines the model's answer with the keyword parser's. The model wins where it commits to a value,
     * and the parser fills what the model left empty. With no model answer the parser's result stands.
     */
    fun merge(llm: Constraints?, parser: Constraints): Constraints {
        if (llm == null) return parser
        val temp = if (hasTemp(llm)) llm else parser
        return Constraints(
            minSetpoint = temp.minSetpoint, maxSetpoint = temp.maxSetpoint,
            earliestOff = llm.earliestOff ?: parser.earliestOff,
            sleepRamp = llm.sleepRamp ?: parser.sleepRamp,
        )
    }
}
