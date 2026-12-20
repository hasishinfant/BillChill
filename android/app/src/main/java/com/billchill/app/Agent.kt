package com.billchill.app

import com.billchill.core.Calculator
import com.billchill.core.Constraints
import com.billchill.core.KeywordParser
import com.billchill.core.PlanResult
import com.billchill.core.clock
import kotlin.math.roundToInt

/** One visible step of the agent, so the judge sees the tool call and the calculator's answer separately. */
data class Step(val tool: String, val detail: String)

data class AgentResult(
    val steps: List<Step>, val plans: List<PlanResult>, val fallback: PlanResult?, val understoodBy: String,
    /** When no plan fits the wishes: the free plan that gives up the least, and what it gives up. */
    val tradeoff: PlanResult? = null, val tradeoffNote: String = "",
)

/** Turns words into constraints. The keyword parser today; the on-device LLM plugs in here. */
fun interface Understander {
    suspend fun understand(text: String): Pair<Constraints, String>
}

val keywordUnderstander = Understander { KeywordParser.parse(it) to "keyword parser (on the phone)" }

object Agent {
    suspend fun plan(text: String, understander: Understander = keywordUnderstander): AgentResult {
        AppModel.lastLang = com.billchill.core.PlanWords.detect(text)
        val m = AppModel
        val s = m.status()
        val steps = mutableListOf<Step>()
        steps += Step("get_status", "${s.unitsSoFar.roundToInt()} of ${s.limitUnits.roundToInt()} units used, ${s.daysLeft} days left")

        val (c, by) = understander.understand(text)
        steps += Step("list_plans", describe(c))

        val plans = Calculator.searchPlans(s, m.curve, m.ratedWatts, m.bedtime, c)
        val checked = (c.maxSetpoint - c.minSetpoint + 1) * (if (c.sleepRamp == null) 2 else 1) *
            Calculator.OFF_TIMES.count { c.allowsOff(it) }
        steps += Step("calculator", "checked $checked plans, ${plans.size} stay ${Calculator.SAFETY_MARGIN.toInt()}+ units under the limit")

        val fallback = if (plans.isEmpty()) Calculator.leastOverrun(s, m.curve, m.ratedWatts, m.bedtime, c) else null
        val tradeoff = if (plans.isEmpty()) Calculator.closestFreePlan(s, m.curve, m.ratedWatts, m.bedtime, c) else null
        val note = tradeoff?.let { givenUp(it, c) } ?: ""
        if (plans.isEmpty()) steps += Step(
            "relax_wishes",
            if (tradeoff != null) "smallest change that ${m.scheme.goal}: $note" else "even with no wishes, no plan ${m.scheme.goal}",
        )
        return AgentResult(steps, pickVaried(plans), fallback, by, tradeoff, note)
    }

    /** Up to three plans that differ: the coolest, the latest off, and the one with most margin. */
    private fun pickVaried(plans: List<PlanResult>): List<PlanResult> {
        if (plans.isEmpty()) return plans
        val picks = linkedSetOf(plans.first(), plans.maxBy { it.plan.offMinutes * 100 - it.plan.setpointC }, plans.maxBy { it.marginUnits })
        return picks.toList()
    }

    fun describe(c: Constraints): String {
        if (c == Constraints()) return "no specific wish heard, so every plan is open (24–27°C, any sleep setting, any off time)"
        return details(c)
    }

    private fun details(c: Constraints) = buildList {
        add("setpoint ${c.minSetpoint}–${c.maxSetpoint}°C")
        c.sleepRamp?.let { add(if (it) "sleep ramp on" else "sleep ramp off") }
        c.earliestOff?.let { add(if (c.exactOff) "off at ${clock(it)}" else "on until at least ${clock(it)}") }
    }.joinToString(", ")

    /** What a plan gives up against the wishes, in words. */
    fun givenUp(r: PlanResult, c: Constraints): String = buildList {
        val p = r.plan
        c.earliestOff?.let { if (!c.allowsOff(p.offMinutes)) add("switch off at ${clock(p.offMinutes)} instead of ${clock(it)}") }
        if (p.setpointC < c.minSetpoint || p.setpointC > c.maxSetpoint) add("${p.setpointC}°C instead of ${c.minSetpoint}–${c.maxSetpoint}°C")
        c.sleepRamp?.let { if (it != p.sleepRamp) add(if (p.sleepRamp) "use sleep mode" else "no sleep mode") }
    }.joinToString(", ").ifEmpty { "nothing you asked for" }

    fun explain(r: PlanResult): String {
        val p = r.plan
        val ramp = if (p.sleepRamp) ", warming 1°C after the first hour and 2°C after the second" else ""
        return "Start at ${p.setpointC}°C$ramp, off at ${clock(p.offMinutes)}. " +
            "About ${"%.1f".format(r.acUnitsPerNight)} units a night; the cycle ends near ${r.projectedUnits.roundToInt()} units."
    }
}
