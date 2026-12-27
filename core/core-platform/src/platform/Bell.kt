package dev.justinsmith.bellcrush.platform

import kotlin.io.encoding.Base64
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign

/**
 * The bell the app's sounds are played on: iron struck once, recorded, and played faster or slower for a higher note
 * or a lower one, which is what a smaller bell or a heavier one does ([BellTakes], tools/forge_bell.py). Tapped, it is
 * gone in a few hundredths of a second and quieter than a strike; put down, it has the thump of a floor under it; a
 * pair is the note and the one an octave below.
 */
internal object Bell {
    private val iron: FloatArray by lazy { unpacked(BellTakes.bell()) }
    private val ground: FloatArray by lazy { unpacked(BellTakes.floor()) }

    /**
     * Strikes [note] into [out] from the sample [from], for [length] of them. It is let go over the last of them,
     * [letGo] long, so it is silent at both ends.
     */
    fun strike(note: Note, out: FloatArray, from: Int, length: Int, letGo: Int) {
        val step = note.hertz / BellTakes.HERTZ * BellTakes.RATE / ToneSynth.SAMPLE_RATE
        val fall = BellTakes.RATE.toDouble() / ToneSynth.SAMPLE_RATE
        val hand = HAND_SECONDS * ToneSynth.SAMPLE_RATE
        for (i in 0 until length) {
            val sample = when (note.touch) {
                Touch.Struck -> iron.at(i * step)
                Touch.Tapped -> iron.at(i * step) * exp(-i / hand)
                Touch.PutDown -> iron.at(i * step) + ground.at(i * fall)
                Touch.Pair -> iron.at(i * step) + iron.at(i * step / 2)
            }
            val left = min(1f, (length - 1 - i).toFloat() / letGo)
            out[from + i] = sample * eased(left)
        }
    }

    /** From 0 to 1 with no corner at either end, so a ring let go doesn't sound cut. */
    private fun eased(share: Float): Float = ((1 - cos(PI * share)) / 2).toFloat()

    /** The sample at [place], between two of them on the curve through the four round it; silence past the end. */
    private fun FloatArray.at(place: Double): Float {
        val whole = floor(place).toInt()
        if (whole + 2 >= size) return 0f
        val t = (place - whole).toFloat()
        val before = this[maxOf(0, whole - 1)]
        val here = this[whole]
        val next = this[whole + 1]
        val after = this[whole + 2]
        val bend = 2 * before - 5 * here + 4 * next - after
        val turn = 3 * (here - next) + after - before
        return here + (next - before + (bend + turn * t) * t) * t / 2
    }

    private fun unpacked(text: String): FloatArray {
        val bytes = Base64.Mime.decode(text)
        return FloatArray(bytes.size) {
            val curved = bytes[it] / Byte.MAX_VALUE.toFloat()
            curved.sign * ((1 + MU).pow(abs(curved)) - 1) / MU
        }
    }

    /** How fast a hand on the bell takes its ring: to a third in this long. */
    private const val HAND_SECONDS = 0.075f

    private const val MU = 255f
}
