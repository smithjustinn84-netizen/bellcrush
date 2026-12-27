package dev.justinsmith.bellcrush.platform

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ToneSynthTest {
    private val tones = ToneSynth.all

    private fun Int.samples() = this * ToneSynth.SAMPLE_RATE / 1000

    @Test
    fun `every tone keeps its length and starts and ends in silence`() {
        for (tone in tones) {
            val samples = ToneSynth.samples(tone)
            assertTrue(tone.millis <= ToneSynth.MAX_MILLIS, "$tone is ${tone.millis} ms")
            assertEquals(tone.millis.samples(), samples.size, "$tone's length")
            assertTrue(abs(samples.first()) < 0.01f, "$tone starts at ${samples.first()}")
            assertEquals(0f, abs(samples.last()), "$tone's last sample")
        }
    }

    @Test
    fun `every tone peaks under full scale`() {
        for (tone in tones) {
            val peak = ToneSynth.samples(tone).maxOf { abs(it) }
            assertTrue(peak < ToneSynth.PEAK + 0.001f, "$tone peaks at $peak")
            assertTrue(peak > 0.7f, "$tone peaks at $peak")
        }
    }

    @Test
    fun `a strike is heard the moment it is asked for`() {
        // What is on screen lands with it: ten milliseconds in, the bell has been struck.
        for (tone in tones) {
            val samples = ToneSynth.samples(tone)
            val opening = samples.take(10.samples()).maxOf { abs(it) }
            val firstNote = samples.take(tone.notes.first().millis.samples()).maxOf { abs(it) }
            assertTrue(opening > firstNote * 0.7f, "$tone has only reached $opening of $firstNote")
        }
    }

    @Test
    fun `every tone is heard from a phone whose speaker has no bass`() {
        for (tone in tones) {
            val loud = loudest(withoutBass(ToneSynth.samples(tone)))
            assertTrue(loud > -16f, "$tone is $loud dB from a phone")
        }
    }

    @Test
    fun `the countdown is under the change it counts to`() {
        val tap = loudest(ToneSynth.samples(ToneSynth.countdown))
        for (change in listOf(ToneSynth.work, ToneSynth.rest, ToneSynth.finished)) {
            val struck = loudest(ToneSynth.samples(change))
            assertTrue(struck - tap > 2f, "$change is only ${struck - tap} dB over a tap")
        }
    }

    @Test
    fun `a line said once a tone is clear finds it rung down`() {
        for (tone in tones) {
            val samples = ToneSynth.samples(tone)
            val ring = samples.drop(tone.clearMillis.samples()).toFloatArray()
            val left = loudest(ring) - loudest(samples)
            assertTrue(left < -7f, "$tone is only $left dB under its strikes at ${tone.clearMillis} ms")
        }
    }

    @Test
    fun `work is heard to rise and rest to fall from a phone`() {
        val (workFirst, workLast) = brightness(ToneSynth.work)
        val (restFirst, restLast) = brightness(ToneSynth.rest)
        assertTrue(workLast > workFirst * 1.3f, "work goes from $workFirst Hz to $workLast")
        assertTrue(restLast < restFirst / 1.3f, "rest goes from $restFirst Hz to $restLast")
    }

    @Test
    fun `a note that leads to another is under it`() {
        for (tone in listOf(ToneSynth.work, ToneSynth.rest, ToneSynth.finished)) {
            val samples = ToneSynth.samples(tone)
            val lead = tone.notes.first().millis.samples()
            val last = (tone.millis - tone.notes.last().millis).samples()
            val first = samples.take(lead).maxOf { abs(it) }
            assertTrue(first < samples.drop(last).maxOf { abs(it) } * 0.9f, "$tone leads at $first")
        }
    }

    @Test
    fun `each note is silent where it ends so the notes meet without a click`() {
        for (tone in tones) {
            val samples = ToneSynth.samples(tone)
            var at = 0
            for (note in tone.notes) {
                at += note.millis.samples()
                assertTrue(abs(samples[at - 1]) < 0.001f, "$tone's note before $at ends at ${samples[at - 1]}")
            }
            assertEquals(samples.size, at)
        }
    }

    @Test
    fun `work rises from the countdown's note and rest falls back to it on the floor`() {
        val tapped = ToneSynth.countdown.notes.single().hertz
        val work = ToneSynth.work.notes
        val rest = ToneSynth.rest.notes
        assertEquals(tapped, work.first().hertz)
        assertTrue(work[0].hertz < work[1].hertz, "work rises: $work")
        assertEquals(tapped, rest.last().hertz)
        assertTrue(rest[0].hertz > rest[1].hertz, "rest falls: $rest")
        val putDown = tones.filter { tone -> tone.notes.any { it.touch == Touch.PutDown } }
        assertEquals(listOf(ToneSynth.rest), putDown, "only rest is put down")
    }

    @Test
    fun `finished climbs three notes to the octave of start and rings the longest`() {
        val finished = ToneSynth.finished.notes.map { it.hertz }
        assertEquals(3, finished.size)
        assertEquals(finished.sorted(), finished, "finished rises: $finished")
        assertEquals(ToneSynth.start.notes.single().hertz * 2, finished.last(), 1.0)
        assertEquals(ToneSynth.finished, tones.maxBy { it.millis })
    }

    @Test
    fun `the round's bell strikes one note twice and the warning taps twice below every other tone`() {
        val bell = ToneSynth.bell.notes
        val warning = ToneSynth.warning.notes
        assertEquals(2, bell.size)
        assertEquals(bell[0].hertz, bell[1].hertz)
        assertTrue(bell[0].millis < bell[1].millis, "the second strike rings on: $bell")
        assertEquals(2, warning.size)
        val lowest = (tones - ToneSynth.warning).flatMap { it.notes }.minOf { it.hertz }
        assertTrue(warning.all { it.hertz < lowest }, "the warning sits under $lowest: $warning")
    }

    @Test
    fun `the countdown is the shortest tone and a single tap`() {
        val countdown = ToneSynth.countdown
        assertEquals(1, countdown.notes.size)
        for (tone in tones - ToneSynth.countdown) {
            assertTrue(countdown.millis < tone.millis, "$tone is shorter than the countdown")
        }
    }

    /** [samples] as a phone gives them: what is under 450 Hz mostly gone. */
    private fun withoutBass(samples: FloatArray): FloatArray {
        var out = samples
        repeat(2) {
            val kept = 1 / (1 + 2 * PI * 450 / ToneSynth.SAMPLE_RATE)
            var before = 0f
            var passed = 0.0
            out = FloatArray(out.size) { i ->
                passed = kept * (passed + out[i] - before)
                before = out[i]
                passed.toFloat()
            }
        }
        return out
    }

    /**
     * How bright the first and the last note of [tone] are from a phone, in hertz: twice a sound crosses zero for each
     * of its waves.
     */
    private fun brightness(tone: Tone): Pair<Float, Float> {
        val heard = withoutBass(ToneSynth.samples(tone))
        fun hertz(from: Int): Float {
            val stretch = heard.copyOfRange((from + 15).samples(), (from + 140).samples())
            return stretch.asList().zipWithNext().count { (a, b) -> a < 0 != b < 0 } / 2 / 0.125f
        }
        return hertz(0) to hertz(tone.millis - tone.notes.last().millis)
    }

    /** The loudest tenth of a second of [samples], in decibels under full scale. */
    private fun loudest(samples: FloatArray): Float {
        val window = WINDOW_MILLIS.samples()
        var sum = 0.0
        var most = 0.0
        for (i in samples.indices) {
            sum += samples[i] * samples[i]
            if (i >= window) sum -= samples[i - window] * samples[i - window]
            most = max(most, sum)
        }
        return 20 * log10(sqrt(most / window)).toFloat()
    }

    @Test
    fun `the pcm carries every sample scaled to 16 bits`() {
        for (tone in tones) {
            val samples = ToneSynth.samples(tone)
            val pcm = ToneSynth.pcm16(tone)
            assertEquals(samples.size, pcm.size)
            val loudest = samples.indices.maxBy { abs(samples[it]) }
            assertEquals((samples[loudest] * Short.MAX_VALUE).toInt(), pcm[loudest].toInt())
        }
    }

    @Test
    fun `a wav wraps the pcm in a 44-byte header that says mono 16-bit at the sample rate`() {
        val wav = ToneSynth.wav(ToneSynth.work)
        val pcm = ToneSynth.pcm16(ToneSynth.work)
        fun ascii(at: Int, length: Int) = wav.copyOfRange(at, at + length).decodeToString()
        fun int(at: Int, bytes: Int) = (0 until bytes).sumOf { (wav[at + it].toInt() and 0xFF) shl (8 * it) }
        assertEquals(ToneSynth.WAV_HEADER_BYTES + pcm.size * 2, wav.size)
        assertEquals("RIFF", ascii(0, 4))
        assertEquals(wav.size - 8, int(4, 4))
        assertEquals("WAVE", ascii(8, 4))
        assertEquals("fmt ", ascii(12, 4))
        assertEquals(16, int(16, 4))
        assertEquals(1, int(20, 2), "PCM")
        assertEquals(1, int(22, 2), "mono")
        assertEquals(ToneSynth.SAMPLE_RATE, int(24, 4))
        assertEquals(ToneSynth.SAMPLE_RATE * 2, int(28, 4), "byte rate")
        assertEquals(2, int(32, 2), "block align")
        assertEquals(16, int(34, 2), "bits per sample")
        assertEquals("data", ascii(36, 4))
        assertEquals(pcm.size * 2, int(40, 4))
        val loudest = pcm.indices.maxBy { abs(pcm[it].toInt()) }
        assertEquals(pcm[loudest].toInt(), int(44 + loudest * 2, 2).toShort().toInt(), "a sample little-endian")
    }

    private companion object {
        const val WINDOW_MILLIS = 100
    }
}
