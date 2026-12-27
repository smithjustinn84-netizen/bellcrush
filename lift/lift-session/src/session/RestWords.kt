package dev.justinsmith.lift.session

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import dev.justinsmith.bellcrush.platform.HeartRateZone
import dev.justinsmith.bellcrush.ui.BadgeBpm
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.FieldSlab
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.OnField
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RepeatButton
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.ZoneDot
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellLine
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.restMoment
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.lift.domain.DEFAULT_BELL_KG
import dev.justinsmith.lift.domain.RestClock
import dev.justinsmith.lift.domain.RestState
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.session_rest
import dev.justinsmith.lift.session.resources.session_rest_heart_cd
import dev.justinsmith.lift.session.resources.session_rest_heart_down
import dev.justinsmith.lift.session.resources.session_rest_heart_high
import dev.justinsmith.lift.session.resources.session_rest_heart_ready
import dev.justinsmith.lift.session.resources.session_rest_less_cd
import dev.justinsmith.lift.session.resources.session_rest_more_cd
import dev.justinsmith.lift.session.resources.session_rest_skip
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/** A rest as the session shows it: its clock, how much of it is [left], read where it is drawn, and what steps it. */
@Stable
internal class SessionRest(
    val state: RestState,
    val heart: RestHeart?,
    val left: () -> Float,
    val onStep: (Int) -> Unit,
    val onSkip: () -> Unit,
)

/**
 * A rest's words, under the stage it is counted on and with the lights as low: what the [bell] says as it settles, the
 * [turn]th time; that this is a rest, and what the heart rate makes of the next set; and − and +, which make it and
 * every rest after shorter or longer, beside Skip. Its last seconds tick under the thumb, in step with the beeps.
 */
@Composable
internal fun RestWords(rest: SessionRest, bell: BellBody, turn: Int, modifier: Modifier = Modifier) {
    val field = StageLight.night(bell).field
    val large = isLargeText()
    RestTicks(rest.state.secondsLeft, rest.state.secondsLeft in 1..RestClock.COUNTDOWN)
    OnField(field) {
        Column(
            modifier.fillMaxWidth().padding(
                horizontal = Spacing.space16,
            ).padding(top = Spacing.space12, bottom = Spacing.space16),
            verticalArrangement = Arrangement.spacedBy(Spacing.space8),
        ) {
            BellLine(bell.temper, restMoment(rest.state.seconds), turn, field.ink)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
            ) {
                Text(stringResource(Res.string.session_rest), style = BellcrushTheme.type.section, color = field.ink)
                if (!large) rest.heart?.let { RestHeartLine(it) }
            }
            // With large text it has a line of its own, which the number and BPM would break in beside another.
            if (large) rest.heart?.let { RestHeartLine(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
                RestSteps(rest.state, rest.onStep, field)
                FieldSlab(
                    stringResource(Res.string.session_rest_skip),
                    rest.onSkip,
                    field,
                    Modifier.weight(1f).heightIn(min = Sizes.stepper),
                    quiet = true,
                )
            }
        }
    }
}

/**
 * The heart rate beside the rest's name, as the heart rate reads everywhere (a dot in its zone's colour beating
 * with it, the number, a dim BPM), and what it says of the next set: on its way down, ready (in
 * full ink, with a tick under the thumb as it turns), or still high. It advises; the clock is the lifter's.
 */
@Composable
private fun RestHeartLine(heart: RestHeart) {
    val workout = BellcrushTheme.workout
    val ready = heart.standing == RestHeart.Standing.Ready
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(ready) { if (ready) haptics.performHapticFeedback(HapticFeedbackType.Confirm) }
    val ink by animateColorAsState(
        if (ready) workout.onGround else workout.onGroundDim,
        tween(Motion.STATE_MILLIS, easing = StandardEasing),
        label = "restHeart",
    )
    val zone by animateColorAsState(
        workout.heartZones.of(heart.zone),
        tween(Motion.STATE_MILLIS, easing = StandardEasing),
        label = "restHeartZone",
    )
    val standing = stringResource(
        when (heart.standing) {
            RestHeart.Standing.ComingDown -> Res.string.session_rest_heart_down
            RestHeart.Standing.Ready -> Res.string.session_rest_heart_ready
            RestHeart.Standing.StillHigh -> Res.string.session_rest_heart_high
        },
    )
    val description = stringResource(Res.string.session_rest_heart_cd, heart.bpm, standing)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        ZoneDot(zone, heart.bpm)
        BadgeBpm(heart.bpm, workout.onGround, workout.onGroundDim)
        Text(
            standing,
            style = BellcrushTheme.type.caption,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A tick under the thumb on each of the rest's last seconds, in step with the beeps. */
@Composable
private fun RestTicks(secondsLeft: Int, countingDown: Boolean) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(secondsLeft) {
        if (countingDown) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
}

/** The rest's − and +, which make it and every rest after shorter or longer. */
@Composable
private fun RestSteps(rest: RestState, onStep: (Int) -> Unit, field: Field) {
    RepeatButton(
        "−",
        stringResource(Res.string.session_rest_less_cd),
        enabled = rest.seconds > RestClock.MIN_SECONDS,
        onStep = { onStep(-1) },
        field = field,
    )
    RepeatButton(
        "+",
        stringResource(Res.string.session_rest_more_cd),
        enabled = rest.seconds < RestClock.MAX_SECONDS,
        onStep = { onStep(1) },
        field = field,
    )
}

@PreviewFormFactors
@Composable
private fun RestWordsPreview() {
    val rests = listOf(
        RestState(90, 71, 0.2f) to RestHeart(156, RestHeart.Standing.StillHigh, HeartRateZone.Zone4),
        RestState(90, 44, 0.5f) to RestHeart(138, RestHeart.Standing.ComingDown, HeartRateZone.Zone3),
        RestState(90, 12, 0.85f) to RestHeart(112, RestHeart.Standing.Ready, HeartRateZone.Zone2),
    )
    val bell = BellBody(DEFAULT_BELL_KG)
    BellcrushTheme {
        Column(Modifier.background(StageLight.night(bell).field.fill)) {
            rests.forEachIndexed { turn, (state, heart) ->
                RestWords(
                    SessionRest(state, heart, left = {
                        1 - state.progress
                    }, onStep = {}, onSkip = {}),
                    bell,
                    turn,
                )
            }
        }
    }
}
