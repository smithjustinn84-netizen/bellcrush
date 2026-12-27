package dev.justinsmith.bellcrush.platform

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.pow

/** One note of a [Tone]: the [Bell] struck at [hertz] and heard for [millis], in its [touch]. */
data class Note(val hertz: Double, val millis: Int, val touch: Touch = Touch.Struck)

/**
 * How the bell is played: [Struck] and left to ring, [Tapped] with a hand on it, [PutDown] on the floor, or as a
 * [Pair], struck together with one twice as heavy.
 */
enum class Touch { Struck, Tapped, PutDown, Pair }

/**
 * A sound's notes, one after the other with no gap: a hand stops each as the next is struck, and the last rings out.
 * All end in silence, so none clicks into the next.
 */
data class Tone(val notes: List<Note>) {
    constructor(vararg notes: Note) : this(notes.toList())

    val millis: Int get() = notes.sumOf { it.millis }

    /** How long into it a voice is heard over it: its last strike has landed and fallen to a ring. */
    val clearMillis: Int
        get() {
            val last = notes.last()
            return millis - last.millis + if (last.touch == Touch.Tapped) TAP_FALLS else STRIKE_FALLS
        }

    private companion object {
        const val TAP_FALLS = 90
        const val STRIKE_FALLS = 160
    }
}

/**
 * The app's sounds, its own rather than borrowed from the platform, so both sides sound the same on a phone, an iPhone
 * and a desktop: one kettlebell struck, the coach's own voice when it says nothing. [countdown] is it tapped, as each
 * of the last seconds lands on screen; [halfway] struck once, higher; [start] once, low; [work] twice, rising from the
 * countdown's note; [rest] twice, falling, and put down on the floor; [finished] three times, up to the octave of
 * [start], the last a pair of bells left to ring; [bell] twice on one note, a round of sparring's start and end;
 * [warning] two low taps. Each side says which of them its cues are (the interval workout's `Beep`s, Lift's
 * `EmomCue`s); a [TonePlayer] takes [samples] as 16-bit PCM ([pcm16]) or as a WAV file in memory ([wav]), mono at
 * [SAMPLE_RATE].
 *
 * A cue's line comes with its tone and is said once the tone is clear of it ([Tone.clearMillis], [SpeakerAfterTones]).
 */
object ToneSynth {
    const val SAMPLE_RATE = 44_100
    const val BYTES_PER_SAMPLE = 2

    /** The longest a sound lasts, [finished]'s. */
    const val MAX_MILLIS = 1_500

    /** The loudest a sample gets: headroom under full scale for the platform's mixer. */
    const val PEAK = 0.94f

    /** The same for a sound that is all taps: what counts down to a change is under the change. */
    private const val TAPPED_PEAK = 0.73f

    // All in D: work and the finish answer the note the countdown taps.
    private const val A4 = 440.0
    private const val D5 = 587.33
    private const val FS5 = 739.99
    private const val A5 = 880.0
    private const val D6 = 1174.66

    /** Each of an interval's last seconds. */
    val countdown = Tone(Note(D5, millis = 240, touch = Touch.Tapped))

    /** Halfway through an interval. */
    val halfway = Tone(Note(FS5, millis = 480))

    /** Get ready, and the warm-up. */
    val start = Tone(Note(D5, millis = 650))

    /** Go: work, an EMOM's minute, a rest's end. */
    val work = Tone(Note(D5, millis = 180), Note(A5, millis = 570))

    /** Into a rest. */
    val rest = Tone(Note(A5, millis = 180), Note(D5, millis = 570, touch = Touch.PutDown))

    /** The end of a workout, or of an EMOM. */
    val finished = Tone(Note(FS5, millis = 180), Note(A5, millis = 180), Note(D6, millis = 1_100, touch = Touch.Pair))

    /** Heart rate crossed into a high-effort zone (Zones 4–5). */
    val zoneUp = Tone(Note(A5, millis = 130), Note(D6, millis = 270))

    /** Heart rate dropped back into recovery (Zones 1–2). */
    val zoneDown = Tone(Note(D6, millis = 130), Note(A5, millis = 270))

    /** A round of sparring starts or ends: struck twice, the second left to ring. */
    val bell = Tone(Note(A5, millis = 200), Note(A5, millis = 600))

    /** Ten seconds left of a round of sparring: two taps under every other sound. */
    val warning = Tone(Note(A4, millis = 140, touch = Touch.Tapped), Note(A4, millis = 200, touch = Touch.Tapped))

    /** Every tone, for what checks them all. */
    val all: List<Tone> = listOf(countdown, halfway, start, work, rest, finished, zoneUp, zoneDown, bell, warning)

    /** [tone]'s samples, -1 to 1, silent at both ends. */
    fun samples(tone: Tone): FloatArray {
        val out = FloatArray(samplesIn(tone.millis))
        var at = 0
        tone.notes.forEachIndexed { index, note ->
            val last = index == tone.notes.lastIndex
            val length = samplesIn(note.millis)
            val letGo = if (last) (length * RINGS_OUT).toInt() else samplesIn(STOPPED_MILLIS)
            Bell.strike(note, out, at, length, letGo)
            at += length
        }
        val tapped = tone.notes.all { it.touch == Touch.Tapped }
        val leading = samplesIn(tone.millis - tone.notes.last().millis)
        val peak = if (tapped) TAPPED_PEAK else PEAK
        return raised(out).also { sound ->
            for (i in sound.indices) sound[i] *= if (i < leading) peak * LEADING else peak
        }
    }

    /**
     * [sound] turned up by [RAISED_DECIBELS] over its loudest, and its strikes held at full scale: struck iron is one
     * tall instant and a quiet ring, and it is the ring that is heard over music. The hold follows the sound a few
     * milliseconds at a time, never sample by sample, which would turn iron to plastic.
     */
    private fun raised(sound: FloatArray): FloatArray {
        val loudest = sound.maxOf { abs(it) }
        val turnedUp = 10f.pow(RAISED_DECIBELS / 20f) / loudest
        val step = samplesIn(HOLD_MILLIS)
        val held = FloatArray(sound.size / step + 2) { block ->
            // The loudest of the block and of those beside it, so the hold is on before a strike comes.
            val from = ((block - 1) * step).coerceIn(0, sound.size)
            val until = ((block + 1) * step).coerceIn(0, sound.size)
            var tallest = 0f
            for (i in from until until) tallest = maxOf(tallest, abs(sound[i]))
            min(turnedUp, 1f / tallest.coerceAtLeast(QUIET))
        }
        return FloatArray(sound.size) { i ->
            val block = i / step
            val along = (i % step).toFloat() / step
            sound[i] * (held[block] * (1 - along) + held[block + 1] * along)
        }
    }

    /** How loud a note is that leads to another, beside the last. */
    private const val LEADING = 0.8f

    /** How long a hand takes to stop a note the next one follows. */
    private const val STOPPED_MILLIS = 55

    /** The share of the last note over which it is let go. */
    private const val RINGS_OUT = 0.6f

    private const val RAISED_DECIBELS = 13.5f
    private const val HOLD_MILLIS = 4
    private const val QUIET = 1e-6f

    /** Each tone's PCM, made by the first to ask for it and kept: an iron ring takes a frame or two to draw. */
    private val made: Map<Tone, Lazy<ShortArray>> = all.associateWith { lazy { drawn(it) } }

    /** Makes every tone, so none is made as it is first played: on the main thread, as the screen changes with it. */
    fun makeAll() = made.values.forEach { it.value }

    /** [tone]'s samples as signed 16-bit PCM, for Android's `AudioTrack`. One array for all who ask: only read it. */
    fun pcm16(tone: Tone): ShortArray = made[tone]?.value ?: drawn(tone)

    private fun drawn(tone: Tone): ShortArray {
        val samples = samples(tone)
        return ShortArray(samples.size) { (samples[it] * Short.MAX_VALUE).toInt().toShort() }
    }

    /** [tone] as a WAV file in memory: [WAV_HEADER_BYTES] of header, then [pcm16] little-endian. */
    fun wav(tone: Tone): ByteArray {
        val pcm = pcm16(tone)
        val data = pcm.size * BYTES_PER_SAMPLE
        val out = ByteArray(WAV_HEADER_BYTES + data)
        var at = 0
        fun ascii(text: String) = text.forEach { out[at++] = it.code.toByte() }
        fun int(value: Int, bytes: Int) = repeat(bytes) { out[at++] = (value ushr (BITS_PER_BYTE * it)).toByte() }
        ascii("RIFF")
        int(WAV_HEADER_BYTES - RIFF_HEADER_BYTES + data, INT_BYTES)
        ascii("WAVE")
        ascii("fmt ")
        int(FORMAT_CHUNK_BYTES, INT_BYTES)
        int(PCM_FORMAT, SHORT_BYTES)
        int(CHANNELS, SHORT_BYTES)
        int(SAMPLE_RATE, INT_BYTES)
        int(SAMPLE_RATE * BYTES_PER_SAMPLE * CHANNELS, INT_BYTES)
        int(BYTES_PER_SAMPLE * CHANNELS, SHORT_BYTES)
        int(BYTES_PER_SAMPLE * BITS_PER_BYTE, SHORT_BYTES)
        ascii("data")
        int(data, INT_BYTES)
        pcm.forEach { int(it.toInt(), SHORT_BYTES) }
        return out
    }

    private fun samplesIn(millis: Int): Int = millis * SAMPLE_RATE / MILLIS_PER_SECOND

    const val WAV_HEADER_BYTES = 44
    private const val RIFF_HEADER_BYTES = 8
    private const val FORMAT_CHUNK_BYTES = 16
    private const val PCM_FORMAT = 1
    private const val CHANNELS = 1
    private const val INT_BYTES = 4
    private const val SHORT_BYTES = 2
    private const val BITS_PER_BYTE = 8
    private const val MILLIS_PER_SECOND = 1000
}

/**
 * Plays [ToneSynth]'s tones, mixed over the user's music. One per process, which both sides' cue players play
 * through: Android's on the media stream, iOS's on the Ambient session, the desktop's through Java Sound. A tone
 * that fails to build or play is logged and goes unheard; a missing beep must never stop a workout.
 */
interface TonePlayer {
    fun play(tone: Tone)

    /** Lets go of what the platform holds for the tones. The container calls it on close. */
    fun release() = Unit
}

/** Plays nothing: a test's, and anything built without a platform's. */
object NoTones : TonePlayer {
    override fun play(tone: Tone) = Unit
}
