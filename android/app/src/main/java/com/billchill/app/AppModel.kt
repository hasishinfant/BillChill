package com.billchill.app

import android.content.Context
import java.time.LocalDate
import com.billchill.core.Reading
import com.billchill.core.Household
import com.billchill.core.Baseline
import com.billchill.core.Money
import com.billchill.core.PlanWords
import com.billchill.core.Scheme
import com.billchill.core.Schemes
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.billchill.core.AcLink
import com.billchill.core.Calculator
import com.billchill.core.IrAcLink
import com.billchill.core.Plan
import com.billchill.core.PlanResult
import com.billchill.core.SimulatedAcLink
import com.billchill.core.Status
import com.billchill.core.WattPoint

/**
 * The household's numbers, kept on the phone. They come from the family: the bill's reading and date,
 * later meter scans, and their usual AC night. Nothing here is invented except the sample home,
 * which is labelled as such wherever it shows.
 */
object AppModel {
    /** The state's billing rules. Sets the cycle length; the limit is the family's own number. */
    var schemeId by mutableStateOf(Schemes.KARNATAKA.id)
    val scheme: Scheme get() = Schemes.byId(schemeId)
    /** Days in a billing cycle: 60 in Tamil Nadu, 30 in Karnataka, typed in for Other. */
    var cycleDays by mutableIntStateOf(Schemes.KARNATAKA.cycleDays)
    var setupDone by mutableStateOf(false)
    /** True while the app shows the made-up sample home instead of the family's own. */
    var isSample by mutableStateOf(false)
    var limitUnits by mutableDoubleStateOf(200.0)
    /** Whole-system electrical input in watts. 2-ton default; Watt Check replaces it with a measurement. */
    var ratedWatts by mutableDoubleStateOf(2200.0)
    var impPerKwh by mutableIntStateOf(3200)
    var bedtime by mutableIntStateOf(23 * 60)
    /** Non-AC use per day, used only until two readings a day apart let the app learn it. */
    var baseDailyManual by mutableDoubleStateOf(Baseline.UNITS_PER_DAY)
    /** The day the meter was read for the last bill (epoch day). Day 1 of the cycle. */
    var cycleStartEpochDay by mutableLongStateOf(today())
    var cycleStartReading by mutableDoubleStateOf(0.0)
    /** Readings taken since the bill, one per day at most. */
    val readings = mutableStateListOf<Reading>()
    var habitSetpoint by mutableIntStateOf(18)
    var habitOff by mutableIntStateOf(6 * 60 + 30)
    val curve = mutableStateListOf<WattPoint>()
    /** The whole house with the AC off, from Watt Check. AC watts are measured on top of this. */
    var houseWatts by mutableStateOf<Double?>(null)
    var lastPlan by mutableStateOf<PlanResult?>(null)
    /** Price per unit above the limit, typed from the family's own bill (Karnataka, Other). Tamil Nadu uses the official slabs. */
    var pricePerUnit by mutableStateOf<Double?>(null)
    /** The language of the last request, so the plan is spoken back in it. */
    var lastLang by mutableStateOf<PlanWords.Lang?>(null)
    /** Remind at bedtime with tonight's plan. */
    var bedtimeNudge by mutableStateOf(true)

    /** Estimated rupees for a cycle ending at [units], or null when the app has no price. */
    fun rupees(units: Double): Double? = Money.bill(scheme, units, limitUnits, pricePerUnit)
    /** Language to speak in: the last request's, else the state's. */
    val speakLang: PlanWords.Lang get() = lastLang ?: when (schemeId) { "tn" -> PlanWords.Lang.TA; "ka" -> PlanWords.Lang.KN; else -> PlanWords.Lang.EN }

    fun today() = LocalDate.now().toEpochDay()
    val dayOfCycle: Int get() = Household.dayOfCycle(cycleStartEpochDay, today(), cycleDays)
    val latestReading: Double get() = readings.lastOrNull()?.kwh ?: cycleStartReading
    val latestReadingDay: Long get() = readings.lastOrNull()?.epochDay ?: cycleStartEpochDay
    /** True once the billing cycle is past its last day: the family should start the new one. */
    val cycleOver: Boolean get() = !isSample && today() - cycleStartEpochDay + 1 > cycleDays
    /** Set once settings are read, so a second load (bedtime alarm, activity re-created) never overwrites live state. */
    var loaded = false

    /** How the family runs the AC today, before BillChill. */
    val habit: Plan get() = Plan(setpointC = habitSetpoint, sleepRamp = false, offMinutes = habitOff)

    /** Non-AC use learned from the bill reading and later scans. Never for the sample home. */
    val learnedBase: Double?
        get() = if (isSample) null
        else Household.learnedBaseDaily(listOf(Reading(cycleStartEpochDay, cycleStartReading)) + readings, unitsPerNight(habit))
    val baseDailyUnits: Double get() = learnedBase ?: baseDailyManual

    fun addReading(kwh: Double) {
        val d = today()
        readings.removeAll { it.epochDay == d }
        readings.add(Reading(d, kwh))
    }

    /** Starts the family's own home from setup. */
    fun setup(scheme: Scheme, cycle: Int, limit: Double, billReading: Double, daysSinceBill: Int, readingNow: Double?, usualTemp: Int, usualOff: Int, bed: Int) {
        isSample = false; setupDone = true
        schemeId = scheme.id; cycleDays = cycle; baseDailyManual = Baseline.UNITS_PER_DAY
        limitUnits = limit; cycleStartReading = billReading
        cycleStartEpochDay = today() - daysSinceBill
        readings.clear(); readingNow?.let { addReading(it) }
        habitSetpoint = usualTemp; habitOff = usualOff; bedtime = bed
        lastPlan = null
    }

    /** A made-up Gruha Jyothi home: day 18 of 30, 90 of 200 units used, a 1500 W AC at 18°C until 06:30. Mirrors SchemesTest. */
    fun loadSample() {
        isSample = true; setupDone = true
        schemeId = Schemes.KARNATAKA.id; cycleDays = 30
        limitUnits = 200.0; ratedWatts = 1500.0; bedtime = 23 * 60; baseDailyManual = Baseline.UNITS_PER_DAY; pricePerUnit = 6.0
        cycleStartEpochDay = today() - 17; cycleStartReading = 12000.0
        readings.clear(); addReading(12090.0)
        habitSetpoint = 18; habitOff = 6 * 60 + 30
        curve.clear(); houseWatts = null; lastPlan = null
    }

    /** The phone's IR blaster if it has one, otherwise the on-screen simulation. */
    var ac: AcLink = SimulatedAcLink()
    val acIsSimulated get() = ac is SimulatedAcLink

    fun status() = Status(
        unitsSoFar = (latestReading - cycleStartReading).coerceAtLeast(0.0),
        dayOfCycle = dayOfCycle, cycleDays = cycleDays,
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
        val ir = ConsumerIrTransmitter(ctx)
        if (ir.available && ac is SimulatedAcLink) ac = IrAcLink(ir, { java.time.LocalTime.now().let { it.hour * 60 + it.minute } })
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        limitUnits = p.getFloat("limit", limitUnits.toFloat()).toDouble()
        ratedWatts = p.getFloat("rated", ratedWatts.toFloat()).toDouble()
        impPerKwh = p.getInt("imp", impPerKwh)
        bedtime = p.getInt("bedtime", bedtime)
        baseDailyManual = p.getFloat("base", baseDailyManual.toFloat()).toDouble()
        cycleStartReading = p.getFloat("start", cycleStartReading.toFloat()).toDouble()
        habitSetpoint = p.getInt("habitT", habitSetpoint)
        habitOff = p.getInt("habitOff", habitOff)
        houseWatts = p.getFloat("houseW", -1f).takeIf { it >= 0 }?.toDouble()
        pricePerUnit = p.getFloat("price", -1f).takeIf { it > 0 }?.toDouble()
        bedtimeNudge = p.getBoolean("nudge", true)
        curve.clear()
        p.getString("curve", "")!!.split(';').filter { it.contains(':') }.forEach {
            val (t, w) = it.split(':'); curve.add(WattPoint(t.toInt(), w.toDouble()))
        }
        // Homes saved before schemes existed were set up as Karnataka, monthly.
        schemeId = p.getString("scheme", Schemes.KARNATAKA.id)!!
        cycleDays = p.getInt("cycle", scheme.cycleDays)
        readings.clear()
        if (p.contains("setup")) {
            setupDone = p.getBoolean("setup", false); isSample = p.getBoolean("sample", false)
            cycleStartEpochDay = p.getLong("startDay", today())
            p.getString("readings", "")!!.split(';').filter { it.contains(':') }.forEach {
                val (d, k) = it.split(':'); readings.add(Reading(d.toLong(), k.toDouble()))
            }
        } else if (p.contains("limit")) {
            // Saved by an older version, whose numbers were the made-up defaults: keep them as the sample home.
            setupDone = true; isSample = true
            cycleStartEpochDay = today() - (p.getInt("day", 14) - 1)
            addReading(p.getFloat("latest", cycleStartReading.toFloat()).toDouble())
        }
        // The sample is rebuilt on every start, so its day and numbers never drift or go stale.
        if (isSample) loadSample()
        loaded = true
    }

    fun save(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("setup", setupDone).putBoolean("sample", isSample)
            .putString("scheme", schemeId).putInt("cycle", cycleDays)
            .putFloat("limit", limitUnits.toFloat()).putFloat("rated", ratedWatts.toFloat())
            .putInt("imp", impPerKwh).putInt("bedtime", bedtime)
            .putFloat("base", baseDailyManual.toFloat()).putLong("startDay", cycleStartEpochDay)
            .putFloat("start", cycleStartReading.toFloat())
            .putString("readings", readings.joinToString(";") { "${it.epochDay}:${it.kwh}" })
            .putInt("habitT", habitSetpoint).putInt("habitOff", habitOff)
            .putFloat("houseW", houseWatts?.toFloat() ?: -1f)
            .putFloat("price", pricePerUnit?.toFloat() ?: -1f).putBoolean("nudge", bedtimeNudge)
            .putString("curve", curve.joinToString(";") { "${it.setpointC}:${it.watts}" })
            .apply()
    }
}
