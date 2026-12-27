package dev.justinsmith.bellcrush.platform

import co.touchlab.kermit.Logger
import dev.justinsmith.bellcrush.storage.catchingFailures
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * The device's voice: Android's text-to-speech engine, iOS's speech synthesizer, nothing on the desktop. One per
 * process, which both sides speak through, the interval side's cues and Lift's coaching alike; each puts its own
 * lines into words and keeps its own switch (the voice in Settings governs both). A line cuts short the one still
 * being said. Implementations swallow platform failures: a missing line must never stop a workout.
 */
interface Speaker {
    /** Says [text] now, over whatever was being said. Called on the main thread. */
    fun speak(text: String)

    /** Lets go of the engine. The container calls it on close. */
    fun release() = Unit
}

/** A platform with no voice: the desktop's. */
object NoSpeaker : Speaker {
    override fun speak(text: String) = Unit
}

/**
 * [speaker], waiting for the tone a line comes with: its strikes would cover the first word, and the word the last
 * strike, which is the one that says work or rest. The newest line alone waits, as [Speaker] has it.
 */
class SpeakerAfterTones(
    private val speaker: Speaker,
    private val ducker: Ducker,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) : Speaker {
    private var waiting: Job? = null

    override fun speak(text: String) {
        waiting?.cancel()
        // Undispatched: with no tone to wait for, the line is said before this returns.
        waiting = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            ducker.toneClear()
            speaker.speak(text)
        }
    }

    override fun release() {
        scope.cancel()
        speaker.release()
    }
}

/**
 * Puts each line, of any kind [T], into [words] off the caller (reading strings suspends) and hands it to [say] on
 * [dispatcher], the main thread by default, one at a time and in order. Only the newest line waits its turn: one
 * overtaken by the next is stale, just as the speaker cuts a line short when the next one starts. Each is said
 * as [spokenForm] has it, so no side's words need spelling for the engine.
 */
class SpokenLines<T : Any>(
    dispatcher: CoroutineDispatcher = Dispatchers.Main,
    private val words: suspend (T) -> String,
    private val say: (String) -> Unit,
) {
    private val log = Logger.withTag("SpokenLines")
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val lines = Channel<T>(Channel.CONFLATED)

    init {
        scope.launch {
            for (line in lines) speakLogged(line)
        }
    }

    // A line that fails is logged and skipped, never thrown: as for every cue, a missing one must not
    // crash a workout, nor stop the lines after it.
    private suspend fun speakLogged(line: T) {
        catchingFailures(onFailure = { e -> log.w(e) { "Couldn't speak $line" } }) { say(spokenForm(words(line))) }
    }

    fun speak(line: T) {
        lines.trySend(line)
    }

    /** Stops speaking: lines still waiting are dropped. */
    fun close() {
        scope.cancel()
    }
}

private val REP = Regex("""\brep\b""", RegexOption.IGNORE_CASE)

/**
 * [text] as the device's voice should be handed it: the engines read "rep" as an abbreviation, "representative",
 * so the word alone is spelled out. "Reps" they say as written. What a screen shows keeps the short word.
 */
fun spokenForm(text: String): String =
    REP.replace(text) { if (it.value.first().isUpperCase()) "Repetition" else "repetition" }
