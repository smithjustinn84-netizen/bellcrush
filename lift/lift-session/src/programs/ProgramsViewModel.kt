package dev.justinsmith.lift.programs

import androidx.compose.runtime.key
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.justinsmith.lift.data.GearStore
import dev.justinsmith.lift.data.ProgramStore
import dev.justinsmith.lift.data.SessionStore
import dev.justinsmith.lift.data.SetStore
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.Program
import dev.justinsmith.lift.domain.ProgramDay
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.domain.RestClock
import dev.justinsmith.lift.domain.leadLoad
import dev.justinsmith.lift.domain.setsOldestFirst
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * The program followed, if any, and its next day; the programs the user made; and the rest between sets, which
 * each day's length is estimated with; and whether a bar is owned, which shows the barbell programs.
 */
data class ProgramsUiState(
    val following: Program? = null,
    val followingDay: ProgramDay? = null,
    val custom: List<Program> = emptyList(),
    val restSeconds: Int = RestClock.DEFAULT_SECONDS,
    val bar: Boolean = false,
    val dumbbells: Boolean = false,
    /** What [followingDay] is known by, as Today shows it: the load its first lift is done at. */
    val followingLoad: Load? = null,
)

/** What the user owns and has done, which says what a day of a program is lifted at. */
private class Lifter(
    val bells: List<Double>,
    val bar: Double?,
    val dumbbells: List<Double>,
    val sessions: List<LiftSession>,
)

/** The built-in programs, the ones the user made, which one is followed and its next day. */
class ProgramsViewModel(
    private val programStore: ProgramStore,
    setStore: SetStore,
    gearStore: GearStore,
    sessionStore: SessionStore,
) : ViewModel() {
    val state: StateFlow<ProgramsUiState> =
        combine(
            programStore.following,
            programStore.programDay,
            programStore.customPrograms,
            setStore.restSeconds,
            combine(gearStore.bells, gearStore.bar, gearStore.dumbbells, sessionStore.sessions, ::Lifter),
        ) { following, day, custom, rest, lifter ->
            build(following, day, custom, rest, lifter)
        }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                build(
                    programStore.following.value,
                    programStore.programDay.value,
                    programStore.customPrograms.value,
                    setStore.restSeconds.value,
                    Lifter(
                        gearStore.bells.value,
                        gearStore.bar.value,
                        gearStore.dumbbells.value,
                        sessionStore.sessions.value,
                    ),
                ),
            )

    private fun build(following: Program?, day: ProgramDay?, custom: List<Program>, rest: Int, lifter: Lifter) =
        ProgramsUiState(
            following,
            day,
            custom,
            rest,
            bar = lifter.bar != null,
            dumbbells = lifter.dumbbells.isNotEmpty(),
            followingLoad = day?.leadLoad(lifter.sessions.setsOldestFirst(), lifter.bells, lifter.bar),
        )

    /** Follows [key] from its first day; the program followed already keeps its place. */
    fun follow(key: ProgramKey) {
        if (key != programStore.following.value?.key) programStore.follow(key)
    }

    fun stop() {
        programStore.stopFollowing()
    }
}
