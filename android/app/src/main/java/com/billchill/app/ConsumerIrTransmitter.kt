package com.billchill.app

import android.content.Context
import android.hardware.ConsumerIrManager
import com.billchill.core.IrTransmitter

/** The phone's own IR blaster. [available] is false on phones without one, such as the Galaxy M35. */
class ConsumerIrTransmitter(context: Context) : IrTransmitter {
    private val manager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    override val available get() = manager?.hasIrEmitter() == true
    override fun transmit(carrierHz: Int, pattern: IntArray): Boolean = try {
        manager?.transmit(carrierHz, pattern); manager != null
    } catch (e: Exception) { false }
}
