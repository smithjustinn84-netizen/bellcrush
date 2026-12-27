package dev.justinsmith.interval.di

import androidx.compose.ui.graphics.toArgb
import dev.justinsmith.interval.platform.ActiveWorkout
import dev.justinsmith.interval.platform.StatusColors
import dev.justinsmith.interval.ui.BellPaint
import dev.justinsmith.interval.ui.PhaseColors
import dev.justinsmith.interval.ui.bell.BellBody
import dev.justinsmith.interval.ui.bell.StageLight
import dev.justinsmith.interval.workout.WorkoutRecorder
import dev.justinsmith.interval.workout.WorkoutSession
import dev.justinsmith.interval.workout.WorkoutTicker
import dev.justinsmith.interval.workout.WorkoutViewModel
import dev.justinsmith.lift.data.LiftActivity
import dev.justinsmith.lift.domain.openingBellKg
import org.koin.core.module.Module
import org.koin.core.module.dsl.onClose
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.withOptions
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.math.abs

/**
 * The running workout, one per process: its [WorkoutSession], which the platform's off-screen keepers reach as the
 * [ActiveWorkout], with its clock and its recorder; the [StatusColors] they show it in, the coach's paint; and the
 * page's ViewModel, for the route's id and the flow it names, if any (`parametersOf(id, flow)`).
 */
val workoutModule: Module = module {
    single { WorkoutTicker(get()) }.withOptions {
        onClose { it?.close() }
    }
    single { WorkoutRecorder(get(), get(), get(), get(), get(), get(), get(), get()) }
    single {
        WorkoutSession(get(), get(), get(), get(), get(), get(), get(), get(), get(), get())
    } bind ActiveWorkout::class
    single { statusColors(BellBody(openingBellKg(get<LiftActivity>().bells.value))) }
    viewModel { (id: Long, flow: String?) -> WorkoutViewModel(id, flow, get(), get(), get(), get(), get(), get()) }
}

/** Off the screen as on it: work in [coach]'s paint, and everything between in near white or grey. */
private fun statusColors(coach: BellBody) = with(PhaseColors) {
    StatusColors(
        prep = onGround.toArgb(),
        work = StageLight.night(coach).figures.toArgb(),
        rest = onGround.toArgb(),
        done = done.toArgb(),
        paused = paused.toArgb(),
        setRest = onGround.toArgb(),
        bellKg = BellPaint.sizes.minBy { abs(it - coach.kilograms) }.toInt(),
    )
}
