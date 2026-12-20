package com.billchill.core

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the AC is set to, as far as BillChill knows. */
data class AcState(
    val on: Boolean = true,
    val setpointC: Int = 18,
    val sleep: Boolean = false,
    val offMinutes: Int? = null,
    /** Increments each time a plan arrives; the UI beeps when it changes. */
    val received: Int = 0,
)

/** The last hop from the phone to the AC. One interface, so an IR sender can replace the simulation. */
interface AcLink {
    val name: String
    val state: StateFlow<AcState>
    suspend fun apply(plan: Plan): Boolean
}

/** Stands in for the IR hop on phones without an IR blaster (the prototype runs on a Galaxy M35). */
class SimulatedAcLink(private val latencyMs: Long = 400) : AcLink {
    override val name = "Simulated AC"
    private val _state = MutableStateFlow(AcState())
    override val state: StateFlow<AcState> = _state

    override suspend fun apply(plan: Plan): Boolean {
        delay(latencyMs) // about the time of a real IR frame and the AC's beep
        _state.value = AcState(
            on = true,
            setpointC = plan.setpointC,
            sleep = plan.sleepRamp,
            offMinutes = plan.offMinutes,
            received = _state.value.received + 1,
        )
        return true
    }
}

/** 330 -> "05:30" */
fun clock(minutes: Int): String = "%02d:%02d".format(minutes / 60 % 24, minutes % 60)
