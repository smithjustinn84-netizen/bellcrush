package dev.justinsmith.bellcrush.ui

import androidx.compose.ui.graphics.Color
import dev.justinsmith.bellcrush.timer.Phase

/** The colour the workout shows for [phase]: its ground. */
fun WorkoutColors.of(phase: Phase): Color = when (phase) {
    // The warm-up winds up like get ready, the cool-down winds down like rest.
    Phase.Prep, Phase.WarmUp -> prep

    Phase.Work -> work

    Phase.Rest, Phase.CoolDown -> rest

    Phase.SetRest -> setRest

    Phase.Done -> done
}
