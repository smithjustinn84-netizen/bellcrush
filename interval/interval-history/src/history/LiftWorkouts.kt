package dev.justinsmith.bellcrush.history

import dev.justinsmith.bellcrush.model.LiftWorkout
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.sets

/** The finished sessions among these, newest first as they came, as History and Plan count them. */
fun List<LiftSession>.asLiftWorkouts(): List<LiftWorkout> = mapNotNull { session ->
    session.finishedAtEpochMillis?.let { finished ->
        LiftWorkout(
            session.uid,
            finished,
            session.elapsedSeconds(finished),
            session.title,
            session.sets.mapNotNull { (it.load as? Load.Bell)?.kg }.maxOrNull(),
        )
    }
}
