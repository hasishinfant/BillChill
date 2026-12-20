package com.billchill.core

import com.billchill.ir.HitachiAc1
import com.billchill.ir.HitachiMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The phone's IR emitter. The Android app implements it with ConsumerIrManager. */
interface IrTransmitter {
    val available: Boolean
    fun transmit(carrierHz: Int, pattern: IntArray): Boolean
}

/**
 * Sends a plan as one IR frame in the Hitachi AC1 protocol: cool mode, the setpoint, the AC's own sleep
 * program and an off timer counted from now. Not verified against a real AC yet.
 */
class IrAcLink(
    private val tx: IrTransmitter,
    private val bedtimeMinutes: () -> Int,
    private val repeats: Int = 2,
) : AcLink {
    override val name = "IR (Hitachi AC1 protocol)"
    private val _state = MutableStateFlow(AcState())
    override val state: StateFlow<AcState> = _state

    override suspend fun apply(plan: Plan): Boolean {
        if (!tx.available) return false
        val frame = frameFor(plan, bedtimeMinutes())
        var ok = true
        repeat(repeats) { i ->
            ok = tx.transmit(HitachiAc1.CARRIER_HZ, HitachiAc1.encode(frame)) && ok
            if (i < repeats - 1) delay(150)
        }
        if (ok) _state.value = AcState(true, plan.setpointC, plan.sleepRamp, plan.offMinutes, _state.value.received + 1)
        return ok
    }

    companion object {
        /** Minutes from bedtime to the plan's off time, wrapping past midnight. */
        fun offTimerMinutes(offClockMinutes: Int, bedtime: Int): Int = ((offClockMinutes - bedtime) % 1440 + 1440) % 1440

        fun frameFor(plan: Plan, bedtime: Int): ByteArray = HitachiAc1(
            mode = HitachiMode.Cool,
            temp = plan.setpointC,
            sleep = if (plan.sleepRamp) 1 else 0,
            offTimerMinutes = offTimerMinutes(plan.offMinutes, bedtime),
            swingV = false,
        ).bytes()
    }
}
