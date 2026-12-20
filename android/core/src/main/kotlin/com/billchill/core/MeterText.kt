package com.billchill.core

/** Picks the meter's kWh reading out of OCR text. */
object MeterText {
    private val number = Regex("""(?<![\d.])(\d{4,6})(?:\.(\d{1,2}))?(?![\d])""")

    fun pick(text: String): Double? {
        // "3200 imp/kWh" and "rev/kWh" are the meter's constant, not the reading.
        val lines = text.lines().filterNot { Regex("""imp|rev|/\s*kwh""", RegexOption.IGNORE_CASE).containsMatchIn(it) }
        val onKwhLine = lines.filter { it.contains("kwh", ignoreCase = true) }.flatMap { candidates(it) }
        return (onKwhLine.ifEmpty { lines.flatMap { candidates(it) } }).firstOrNull()
    }

    private fun candidates(line: String) = number.findAll(line).map { m ->
        (m.groupValues[1] + if (m.groupValues[2].isNotEmpty()) "." + m.groupValues[2] else "").toDouble()
    }.toList()

    /** A reading that goes backwards, or jumps more than 40 units a day, is probably misread. */
    fun plausible(reading: Double, last: Double?, daysSinceLast: Double): Boolean =
        last == null || (reading >= last && reading - last <= 40 * maxOf(daysSinceLast, 1.0))
}
