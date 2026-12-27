package dev.justinsmith.bellcrush.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.OnField
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.BellLine
import dev.justinsmith.bellcrush.ui.bell.DropStage
import dev.justinsmith.bellcrush.ui.bell.FinishLights
import dev.justinsmith.bellcrush.ui.bell.Moment
import dev.justinsmith.bellcrush.ui.bell.stageLight
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.workout_cap_rounds
import dev.justinsmith.bellcrush.workout.resources.workout_done
import dev.justinsmith.bellcrush.workout.resources.workout_ended
import dev.justinsmith.bellcrush.workout.resources.workout_stat_time
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What a finished workout came to, on the stage it was done on: every round of it lies there pressed to a bar, the time
 * it took grows out of the last of them, and the bell comes down on that, puts the lights out and goes to sleep
 * ([DropStage]); a time cap's rounds, which are its score, stand for the time. Under it what the bell has to say of
 * it and what the workout was. The pile's foot is [height] down, and comes there from the [floor] it was left on.
 */
@Composable
internal fun FinishStage(
    state: WorkoutUiState,
    insets: PaddingValues,
    height: Dp,
    lights: FinishLights,
    modifier: Modifier = Modifier,
    floor: StageFloor? = null,
) {
    val field = state.finishField
    val haptics = LocalHapticFeedback.current
    val firm = state.week?.justMet == true
    val capped = state.caps.isNotEmpty()
    val time = formatClock(state.elapsedSeconds)
    val said = if (capped) {
        pluralStringResource(Res.plurals.workout_cap_rounds, state.capRounds, state.capRounds)
    } else {
        "${stringResource(Res.string.workout_stat_time)} $time"
    }
    var foot by remember { mutableFloatStateOf(0f) }
    OnField(field) {
        Column(modifier.fillMaxWidth().stageLight(state.bell, lights.night)) {
            DropStage(
                state.bell,
                if (capped) state.capRounds.toString() else time,
                head = insets.calculateTopPadding() + Spacing.space8,
                onLand = {
                    haptics.performHapticFeedback(
                        if (firm) HapticFeedbackType.LongPress else HapticFeedbackType.Confirm,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .onGloballyPositioned { foot = it.boundsInRoot().bottom }
                    .semantics { contentDescription = said },
                pile = state.pile,
                lights = lights,
                below = { floor?.let { (it.down - foot).coerceAtLeast(0f) } ?: 0f },
            )
            // They are the dark's: they come up as the lights go down.
            FinishWords(
                state,
                field,
                Modifier.graphicsLayer { alpha = lights.night() }.padding(insets.sides()).padding(Spacing.space16),
            )
        }
    }
}

/** What the bell has to say to it, and what the workout was. */
@Composable
private fun FinishWords(state: WorkoutUiState, field: Field, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.space12)) {
        BesideOrUnder(
            main = {
                Text(
                    stringResource(if (state.ended) Res.string.workout_ended else Res.string.workout_done),
                    style = BellcrushTheme.type.section,
                    color = field.ink,
                    modifier = Modifier.semantics { heading() },
                )
            },
            trailing = { SavedLine(state.saved) },
            gap = Spacing.space4,
            under = isLargeText(),
        )
        BellLine(state.bell.temper, Moment.Done, state.week?.count ?: 0, field.ink, of = pileText(state))
        // How many is what the bell has just said, but for a workout that stopped short of them all.
        when {
            state.caps.isNotEmpty() -> CapSummaryLines(state)
            state.ended -> Text(roundsText(state), style = BellcrushTheme.type.label, color = field.ink)
        }
        JoinedText(shapeText(state), style = BellcrushTheme.type.label, color = field.ink)
    }
}

/** The room the system takes at either side, and none of what it takes above. */
@Composable
private fun PaddingValues.sides(): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(start = calculateStartPadding(direction), end = calculateEndPadding(direction))
}
