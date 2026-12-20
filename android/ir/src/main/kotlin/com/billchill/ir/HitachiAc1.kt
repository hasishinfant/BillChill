package com.billchill.ir

/*
 * Port of the HITACHI_AC1 (13 byte, 104 bit) encoder from IRremoteESP8266.
 * Upstream: https://github.com/crankyoldgit/IRremoteESP8266 (LGPL-2.1). See LICENSE-NOTICE.txt.
 *
 * Untested on a real air conditioner so far. Hitachi sells several incompatible IR protocols
 * (AC, AC1, AC2, AC344, AC424); which one a given indoor unit uses is not known yet.
 */

enum class HitachiMode(val bits: Int) { Dry(0b0010), Fan(0b0100), Cool(0b0110), Heat(0b1001), Auto(0b1110) }

enum class HitachiFan(val bits: Int) { Auto(1), High(2), Med(4), Low(8) }

/** The two remote models the protocol tells apart in byte 3. */
enum class HitachiModel(val bits: Int) { A(0b10), B(0b01) }

class HitachiAc1(
    var model: HitachiModel = HitachiModel.A,
    var power: Boolean = true,
    var powerToggle: Boolean = false,
    mode: HitachiMode = HitachiMode.Auto,
    temp: Int = 25,
    fan: HitachiFan = HitachiFan.Auto,
    sleep: Int = 0,
    var offTimerMinutes: Int = 0,
    var onTimerMinutes: Int = 0,
    var swingV: Boolean = true,
    var swingH: Boolean = false,
    var swingToggle: Boolean = false,
) {
    var mode: HitachiMode = mode
        set(value) {
            if (value == HitachiMode.Auto) tempBacking = AUTO_TEMP  // upstream sets the temperature before the mode
            field = value; sleep = sleep; fan = fan
        }
    private var tempBacking: Int = temp
    var tempC: Int
        get() = tempBacking
        set(value) { if (mode != HitachiMode.Auto) tempBacking = value.coerceIn(MIN_TEMP, MAX_TEMP) }
    /** 0 = off, 1..4 = the AC's own sleep programs. Only Cool and Auto accept it. */
    var sleep: Int = sleep
        set(value) { field = if (mode == HitachiMode.Auto || mode == HitachiMode.Cool) value.coerceIn(0, 4) else 0 }
    var fan: HitachiFan = fan
        set(value) {
            field = when (mode) {
                HitachiMode.Dry -> HitachiFan.Low
                HitachiMode.Auto -> HitachiFan.Auto
                HitachiMode.Heat, HitachiMode.Fan -> if (value == HitachiFan.Auto) HitachiFan.Low else value
                else -> value
            }
        }

    init {
        // Run the setters' rules on the constructor values, in the upstream order.
        this.mode = mode; this.tempC = temp; this.sleep = sleep; this.fan = fan
    }

    /** The 13-byte state with a valid checksum. */
    fun bytes(): ByteArray {
        val b = IntArray(STATE_LENGTH)
        b[0] = 0xB2; b[1] = 0xAE; b[2] = 0x4D
        b[3] = (model.bits shl 6) or 0x11
        b[4] = 0xF0
        b[5] = (mode.bits shl 4) or fan.bits
        b[6] = 0x80 or (reverseBits(tempC - TEMP_DELTA, 5) shl 2)
        val off = reverseBits(offTimerMinutes, 16); val on = reverseBits(onTimerMinutes, 16)
        b[7] = (off shr 8) and 0xFF; b[8] = off and 0xFF
        b[9] = (on shr 8) and 0xFF; b[10] = on and 0xFF
        b[11] = (swingToggle.bit() shl 0) or (sleep shl 1) or (powerToggle.bit() shl 4) or (power.bit() shl 5) or
            (swingV.bit() shl 6) or (swingH.bit() shl 7)
        b[12] = checksum(b)
        return ByteArray(STATE_LENGTH) { b[it].toByte() }
    }

    /** Alternating mark/space durations in microseconds, starting with a mark, for a 38 kHz carrier. */
    fun pulses(): IntArray = encode(bytes())

    companion object {
        const val STATE_LENGTH = 13
        const val CARRIER_HZ = 38_000
        const val MIN_TEMP = 16
        const val MAX_TEMP = 32
        const val AUTO_TEMP = 25
        private const val TEMP_DELTA = 7
        private const val HDR_MARK = 3400
        private const val HDR_SPACE = 3400
        private const val BIT_MARK = 400
        private const val ONE_SPACE = 1250
        private const val ZERO_SPACE = 500
        private const val GAP = 100_000

        private fun Boolean.bit() = if (this) 1 else 0

        fun reverseBits(value: Int, bits: Int): Int {
            var v = value; var r = 0
            repeat(bits) { r = (r shl 1) or (v and 1); v = v shr 1 }
            return r
        }

        /** Sum of the bit-reversed nibbles of bytes 5..11, bit-reversed again. */
        fun checksum(state: IntArray): Int {
            var sum = 0
            for (i in 5 until STATE_LENGTH - 1) {
                sum += reverseBits(state[i] and 0xF, 4)
                sum += reverseBits((state[i] shr 4) and 0xF, 4)
            }
            return reverseBits(sum and 0xFF, 8)
        }

        fun validChecksum(state: ByteArray): Boolean =
            state.size == STATE_LENGTH && (state[12].toInt() and 0xFF) == checksum(IntArray(STATE_LENGTH) { state[it].toInt() and 0xFF })

        /** Header, 104 bits most significant first, footer mark and the inter-message gap. */
        fun encode(state: ByteArray): IntArray {
            val out = ArrayList<Int>(2 + 2 * STATE_LENGTH * 8 + 2)
            out += HDR_MARK; out += HDR_SPACE
            for (byte in state) for (bit in 7 downTo 0) {
                out += BIT_MARK; out += if ((byte.toInt() shr bit) and 1 == 1) ONE_SPACE else ZERO_SPACE
            }
            out += BIT_MARK; out += GAP
            return out.toIntArray()
        }

        /** Read the temperature back out of a frame (used to check frames from a remote). */
        fun tempOf(state: ByteArray): Int = reverseBits((state[6].toInt() shr 2) and 0x1F, 5) + TEMP_DELTA
    }
}
