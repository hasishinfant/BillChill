package com.billchill.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.billchill.core.Calculator
import com.billchill.core.Plan
import com.billchill.core.PlanResult
import com.billchill.core.SimulatedAcLink
import com.billchill.core.Status
import com.billchill.core.WattPoint

/** The household's numbers, kept on the phone. Defaults are a typical Bengaluru home; all editable. */
object AppModel {
    var limitUnits by mutableDoubleStateOf(200.0)
    var ratedWatts by mutableDoubleStateOf(1500.0)
    var impPerKwh by mutableIntStateOf(3200)
    var bedtime by mutableIntStateOf(23 * 60)
    var baseDailyUnits by mutableDoubleStateOf(2.0)
    var dayOfCycle by mutableIntStateOf(14)
    const val CYCLE_DAYS = 30
    var cycleStartReading by mutableDoubleStateOf(12000.0)
    var latestReading by mutableDoubleStateOf(12100.0)
    val curve = mutableStateListOf<WattPoint>()
    var lastPlan by mutableStateOf<PlanResult?>(null)

    /** How the family runs the AC today, before BillChill. */
    val habit = Plan(setpointC = 18, sleepRamp = false, offMinutes = 6 * 60 + 30)

    val ac = SimulatedAcLink()

    fun status() = Status(
        unitsSoFar = (latestReading - cycleStartReading).coerceAtLeast(0.0),
        dayOfCycle = dayOfCycle, cycleDays = CYCLE_DAYS,
        baseDailyUnits = baseDailyUnits, limitUnits = limitUnits,
    )

    fun unitsPerNight(plan: Plan) = Calculator.acUnitsPerNight(plan, curve, ratedWatts, bedtime)
    fun projection(plan: Plan) = Calculator.project(status(), unitsPerNight(plan))

    fun addWattPoint(p: WattPoint) {
        curve.removeAll { it.setpointC == p.setpointC }
        curve.add(p); curve.sortBy { it.setpointC }
    }

    private const val PREFS = "billchill"

    fun load(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        limitUnits = p.getFloat("limit", limitUnits.toFloat()).toDouble()
        ratedWatts = p.getFloat("rated", ratedWatts.toFloat()).toDouble()
        impPerKwh = p.getInt("imp", impPerKwh)
        bedtime = p.getInt("bedtime", bedtime)
        baseDailyUnits = p.getFloat("base", baseDailyUnits.toFloat()).toDouble()
        dayOfCycle = p.getInt("day", dayOfCycle)
        cycleStartReading = p.getFloat("start", cycleStartReading.toFloat()).toDouble()
        latestReading = p.getFloat("latest", latestReading.toFloat()).toDouble()
        curve.clear()
        p.getString("curve", "")!!.split(';').filter { it.contains(':') }.forEach {
            val (t, w) = it.split(':'); curve.add(WattPoint(t.toInt(), w.toDouble()))
        }
    }

    fun save(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat("limit", limitUnits.toFloat()).putFloat("rated", ratedWatts.toFloat())
            .putInt("imp", impPerKwh).putInt("bedtime", bedtime)
            .putFloat("base", baseDailyUnits.toFloat()).putInt("day", dayOfCycle)
            .putFloat("start", cycleStartReading.toFloat()).putFloat("latest", latestReading.toFloat())
            .putString("curve", curve.joinToString(";") { "${it.setpointC}:${it.watts}" })
            .apply()
    }
}
