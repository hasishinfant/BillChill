package com.billchill.core

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Turns units into what the family feels: rupees, the day they cross the line, and tonight's budget. */
object Money {
    /**
     * Tamil Nadu domestic (LT-IA) rates the consumer pays, per unit, bi-monthly, telescopic. TNERC Tariff Order
     * No. 7 of 2026, para 2.3: the payable tariff stays as in Tariff Order No. 6 of 2025, the "existing" column.
     */
    val TN_SLABS = listOf(400.0 to 4.95, 500.0 to 6.65, 600.0 to 8.80, 800.0 to 9.95, 1000.0 to 11.05, Double.MAX_VALUE to 12.15)

    /** Rupees for the first [units] units at telescopic slab rates. */
    fun slabCharge(units: Double, slabs: List<Pair<Double, Double>> = TN_SLABS): Double {
        var total = 0.0; var from = 0.0
        for ((upTo, rate) in slabs) {
            if (units <= from) break
            total += (min(units, upTo) - from) * rate
            from = upTo
        }
        return total
    }

    /** Free units in Tamil Nadu: 200 when the cycle stays at or under 500 units, otherwise 100 (from 10 May 2026). */
    fun tnFreeUnits(units: Double) = if (units <= 500.0) 200.0 else 100.0

    /**
     * Estimated energy charge for a cycle, in rupees, or null when the app has no price to use.
     * Tamil Nadu: slab rates with the free units taken off the bottom. Karnataka and Other: units above the
     * limit times the price per unit the family typed from their own bill.
     */
    fun bill(scheme: Scheme, units: Double, limit: Double, pricePerUnit: Double?): Double? = when (scheme.id) {
        Schemes.TAMIL_NADU.id -> max(0.0, slabCharge(units) - slabCharge(min(units, tnFreeUnits(units))))
        else -> pricePerUnit?.let { max(0.0, units - limit) * it }
    }

    /** Day of the cycle on which the total first goes over the limit at [unitsPerDay], or null if it never does. */
    fun crossingDay(s: Status, unitsPerDay: Double): Int? {
        if (s.unitsSoFar > s.limitUnits) return s.dayOfCycle
        if (unitsPerDay <= 0) return null
        val days = ceil((s.limitUnits - s.unitsSoFar) / unitsPerDay).toInt().coerceAtLeast(1)
        val day = s.dayOfCycle + days
        return if (day <= s.cycleDays) day else null
    }

    /** AC units a night that keep the cycle the safety margin under the limit. Zero when nothing is left. */
    fun nightlyBudget(s: Status): Double {
        if (s.daysLeft <= 0) return 0.0
        val left = s.limitUnits - Calculator.SAFETY_MARGIN - s.unitsSoFar - s.baseDailyUnits * s.daysLeft
        return max(0.0, left / s.daysLeft)
    }
}
