package dev.justinsmith.lift.data

import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.ProgramId
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.domain.Side
import dev.justinsmith.lift.fakes.FakeLiftStorage
import dev.justinsmith.lift.fakes.logSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Settings' Clear the log on Lift's side: every finished session goes, and nothing else does. */
class ClearSessionsTest {
    private var now = 1_000L
    private val storage = FakeLiftStorage()
    private val repository = storage.repository(now = { now })
    private val sessions = repository.sessions

    /** A session of one set, finished a minute after it was started and a second before the next thing. */
    private fun finishSession(title: String, program: ProgramKey? = null) {
        sessions.startSession(program)
        repository.sets.logSet(BuiltInExercise.Press, 16.0, 5, Side.Left)
        now += 60_000
        sessions.finishSession(title)
        now += 1_000
    }

    @Test
    fun `clearing leaves every finished session as a tombstone`() {
        finishSession("Deleted before")
        sessions.deleteSession(sessions.sessions.value.single().uid)
        val deletedAt = now
        finishSession("Press")
        finishSession("Press again")
        sessions.clearSessions()

        assertTrue(sessions.sessions.value.isEmpty())
        val rows = storage.sessions.sessions.value
        assertTrue(rows.all { it.deleted })
        // One already deleted keeps the time it was deleted.
        assertEquals(listOf(deletedAt, now, now), rows.map { it.updatedAtEpochMillis })
    }

    @Test
    fun `clearing keeps the session in progress with its sets`() {
        finishSession("Press")
        sessions.startSession()
        repository.sets.logSet(BuiltInExercise.TwoHandSwing, 24.0, 10, null)
        val active = assertNotNull(sessions.active.value)
        sessions.clearSessions()

        assertTrue(sessions.sessions.value.isEmpty())
        assertEquals(active, sessions.active.value)
        sessions.finishSession("Swings")
        assertEquals(listOf("Swings"), sessions.sessions.value.map { it.title })
    }

    @Test
    fun `clearing keeps the program followed and its day goes by the sessions left`() {
        val ladders = ProgramKey.BuiltIn(ProgramId.PressLadders)
        // Two days done before it was taken up here, which no session in the log says.
        repository.programs.follow(ladders, daysDone = 2)
        finishSession("Press", ladders)
        assertEquals(4, repository.programs.programDay.value?.number)
        sessions.clearSessions()

        assertEquals(ladders, repository.programs.following.value?.key)
        assertEquals(3, repository.programs.programDay.value?.number)
    }
}
