package dev.justinsmith.bellcrush.workout

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import dev.justinsmith.bellcrush.platform.LiveHeartRateState
import dev.justinsmith.bellcrush.platform.inUse
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.HeartZoneScale
import dev.justinsmith.bellcrush.ui.LiveHeartTrace
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.workout_heart_show_scale
import dev.justinsmith.bellcrush.workout.resources.workout_heart_show_trace
import org.jetbrains.compose.resources.stringResource

/**
 * The live heart rate under the workout's clock: the zones as a scale, or once tapped the heart rate so far as a
 * line with each work interval shaded, and back with another tap. Both keep the same room, so the clock stays
 * where it is. A tap here turns it and doesn't pause, as one anywhere else would. Draws nothing
 * without a sensor in use.
 */
@Composable
internal fun WorkoutHeart(state: WorkoutUiState, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    if (!state.liveHeartRate.inUse) return
    val workout = BellcrushTheme.workout
    val turning = modifier
        .fillMaxWidth()
        .clip(Corners.tile)
        .background(workout.control)
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = LocalIndication.current,
            onClickLabel = stringResource(
                if (state.heartTrace) Res.string.workout_heart_show_scale else Res.string.workout_heart_show_trace,
            ),
            role = Role.Button,
            onClick = onToggle,
        )
        .padding(horizontal = Spacing.space16, vertical = Spacing.space12)
    if (state.heartTrace) {
        LiveHeartTrace(
            state.liveHeartRate,
            state.liveSamples,
            turning,
            maxBpm = state.maxHeartRate,
            marks = state.liveMarks,
        )
    } else {
        HeartZoneScale(state.liveHeartRate, turning, maxBpm = state.maxHeartRate)
    }
}

@PreviewFormFactors
@Composable
private fun WorkoutScreenHeartTracePreview() {
    val samples = listOf(96, 104, 118, 131, 142, 151, 157, 160, 149, 137, 128, 139, 150, 158, 163, 158)
    val marks = listOf(0.1f..0.42f, 0.58f..0.9f)
    WorkoutPreview(
        previewWork.toUiState(running = true).copy(
            liveHeartRate = LiveHeartRateState.Reading(bpm = 158),
            liveSamples = samples,
            liveMarks = marks,
            heartTrace = true,
        ),
        previewWork.progress,
    )
}
