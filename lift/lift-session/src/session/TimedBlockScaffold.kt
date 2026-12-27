package dev.justinsmith.lift.session

import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.platform.KeepScreenOn
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ConfirmDialog
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.ExerciseDemoColors
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.FieldSlab
import dev.justinsmith.bellcrush.ui.LARGE_FONT_SCALE
import dev.justinsmith.bellcrush.ui.OnField
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StatusBarOver
import dev.justinsmith.bellcrush.ui.TextScaleAtMost
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellLine
import dev.justinsmith.bellcrush.ui.bell.CrushStage
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.Moment
import dev.justinsmith.bellcrush.ui.bell.Press
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.StagePile
import dev.justinsmith.bellcrush.ui.bell.StageScene
import dev.justinsmith.bellcrush.ui.bell.WordsBeside
import dev.justinsmith.bellcrush.ui.bell.heldToSecond
import dev.justinsmith.bellcrush.ui.bell.rememberNight
import dev.justinsmith.bellcrush.ui.bell.stageLight
import dev.justinsmith.bellcrush.ui.isLandscape
import dev.justinsmith.bellcrush.ui.surfaceButton
import dev.justinsmith.bellcrush.ui.windowIsRoomy
import dev.justinsmith.lift.domain.Exercise
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.common_cancel
import dev.justinsmith.lift.session.resources.common_joined
import dev.justinsmith.lift.session.resources.emom_next
import dev.justinsmith.lift.session.resources.emom_stop
import dev.justinsmith.lift.session.resources.next_figure_cd
import dev.justinsmith.lift.ui.LiftSizes
import dev.justinsmith.lift.ui.demo.ExerciseGhost
import dev.justinsmith.lift.ui.demo.rep
import dev.justinsmith.lift.ui.liftName
import org.jetbrains.compose.resources.stringResource

/**
 * Where a timed block stands, worded: what [TimedBlockScaffold] draws of an EMOM or a density block. [scene] is its
 * bell does to the time that is left, [says] what it has to say about it; [beat] changes at each moment a haptic marks
 * (a phase, a minute, a round). [working] is while [action] is live, [over] once the block is done and Stop no longer
 * asks. As it is [landed] (an EMOM's last minute's set done) the beat is firmer under the thumb.
 */
@Immutable
internal data class TimedBlock(
    val scene: StageScene,
    val says: Pair<Moment, Int>,
    val phaseWord: String,
    val heading: String,
    val task: TaskWords,
    val action: String,
    val stopTitle: String,
    val stopText: String,
    val secondsLeft: Int,
    val beat: Any,
    val working: Boolean,
    val over: Boolean,
    /** Whether its last set is done with time still on the clock: the block is in the bag. */
    val landed: Boolean = false,
    /** What it came to, in words, once it is over: "10 minutes". */
    val came: String = "",
) {
    val field: Field get() = scene.light.field
}

/** The bell a block is done with, or for a lift done with anything else, the one that coaches. */
@Composable
internal fun blockBell(load: Load): BellBody = (load as? Load.Bell)?.let { BellBody(it.kg) } ?: LocalCoach.current

/** A block's stage: work presses its time flat, a rest lets it rise, and before and after it the bell waits on it. */
internal fun blockScene(
    body: BellBody,
    press: Press,
    of: Int,
    load: Load,
    pile: StagePile,
    figures: String? = null,
) = StageScene(
    body,
    press,
    of.coerceAtLeast(1),
    if (press == Press.Down || press == Press.Standing) StageLight.day(body) else StageLight.night(body),
    figures,
    pair = (load as? Load.Bell)?.double == true,
    pile = pile,
)

/** The set or round to do, as read aloud ([plain]) and as drawn: its lift, or that it is next, over how much of it. */
@Immutable
internal data class TaskWords(val plain: String, val lift: String, val amount: String)

/** "Two-hand swing" over "24 kg × 10", or with [next] "Next: two-hand swing", for the rest before it. */
@Composable
internal fun taskWords(name: String, task: String, next: Boolean = false): TaskWords = if (next) {
    TaskWords(
        stringResource(Res.string.emom_next, stringResource(Res.string.common_joined, name, task)),
        stringResource(Res.string.emom_next, name),
        task,
    )
} else {
    TaskWords(stringResource(Res.string.common_joined, name, task), name, task)
}

/**
 * A timed block's page, the workout's own stage: the bell the block is done with standing on the time that is left, and
 * and on what is behind; under the floor what it has to say, the phase and how far in it is, and the lift, done by a
 * ghost ([figure]) beside what to do. One big [TimedBlock.action] is at the foot beside Stop, under a count of what is
 * done where there is one ([track], a density block's rounds). Space or Enter does the action while it is live, Escape
 * asks to stop, as Stop does until the block is over. A haptic marks each [TimedBlock.beat]; the beeps come from the
 * session's timers. [left] is
 * the seconds left as they run; [heart] the live heart rate, by the phase while a sensor is in use.
 */
@Composable
internal fun TimedBlockScaffold(
    block: TimedBlock,
    left: () -> Float,
    onAction: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    heart: @Composable () -> Unit = {},
    figure: @Composable () -> Unit = {},
    track: @Composable () -> Unit = {},
) {
    var confirmingStop by rememberSaveable { mutableStateOf(false) }
    val requestStop = { if (!block.over) confirmingStop = true }
    val focus = remember { FocusRequester() }
    var rootFocused by remember { mutableStateOf(false) }
    LaunchedEffect(confirmingStop) { if (!confirmingStop) focus.requestFocus() }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(block.beat) {
        val firm = block.over || block.landed
        haptics.performHapticFeedback(if (firm) HapticFeedbackType.LongPress else HapticFeedbackType.Confirm)
    }
    val night = rememberNight(block.scene)
    KeepScreenOn()
    StatusBarOver(block.field)
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .stageLight(block.scene.body, night)
            .focusRequester(focus)
            .onFocusChanged { rootFocused = it.isFocused }
            .focusable()
            .timedBlockKeys(
                enabled = !confirmingStop && !block.over,
                canAct = rootFocused && block.working,
                onAction = onAction,
                onStop = requestStop,
            ),
    ) {
        OnField(block.field) {
            val slots = BlockSlots(heart, figure, track, night, left)
            if (isLandscape) {
                WordsBeside { LandscapeBlock(block, onAction, requestStop, slots) }
            } else {
                PortraitBlock(block, onAction, requestStop, slots)
            }
        }
    }
    if (confirmingStop && !block.over) {
        ConfirmDialog(
            title = block.stopTitle,
            text = block.stopText,
            confirm = stringResource(Res.string.emom_stop),
            dismiss = stringResource(Res.string.common_cancel),
            onConfirm = {
                confirmingStop = false
                onStop()
            },
            onDismiss = { confirmingStop = false },
            destructive = true,
        )
    }
}

/** What a block's page is handed to draw round its words: see [TimedBlockScaffold]. */
private class BlockSlots(
    val heart: @Composable () -> Unit,
    val figure: @Composable () -> Unit,
    val track: @Composable () -> Unit,
    val night: () -> Float,
    val left: () -> Float,
)

private fun Modifier.timedBlockKeys(
    enabled: Boolean,
    canAct: Boolean,
    onAction: () -> Unit,
    onStop: () -> Unit,
): Modifier = onKeyEvent { event ->
    if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
    when (event.key) {
        Key.Spacebar, Key.Enter, Key.NumPadEnter -> if (canAct) {
            onAction()
            true
        } else {
            false
        }

        Key.Escape -> {
            onStop()
            true
        }

        else -> false
    }
}

/** Upright: the stage from the top of the window, nothing over it, and the words under it. */
@Composable
private fun PortraitBlock(
    block: TimedBlock,
    onAction: () -> Unit,
    onStop: () -> Unit,
    slots: BlockSlots,
) {
    val bars = WindowInsets.safeDrawing
    val top = bars.asPaddingValues().calculateTopPadding()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BlockStage(block, slots, top + Spacing.space8, Modifier.weight(1f).fillMaxWidth())
        Column(
            Modifier
                .widthIn(max = Sizes.contentWide)
                .windowInsetsPadding(bars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(Spacing.space16),
            verticalArrangement = Arrangement.spacedBy(Spacing.space12),
        ) {
            BlockWords(block, slots.figure, slots.heart)
            slots.track()
            BlockControls(block, onAction, onStop)
        }
    }
}

/** Stop, and beside it the action: as Back and Pause lie in the workout, the wide one the one the thumb is after. */
@Composable
private fun BlockControls(block: TimedBlock, onAction: () -> Unit, onStop: () -> Unit) = Row(
    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
    horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
) {
    StopButton(block, onStop, Modifier.fillMaxHeight())
    ActionButton(block, onAction, Modifier.weight(1f))
}

/** Sideways, as the workout lies: the stage as tall as the window, and everything to read and to press at its end. */
@Composable
private fun LandscapeBlock(
    block: TimedBlock,
    onAction: () -> Unit,
    onStop: () -> Unit,
    slots: BlockSlots,
) {
    val bars = WindowInsets.safeDrawing
    Row(Modifier.fillMaxSize()) {
        BlockStage(
            block,
            slots,
            bars.asPaddingValues().calculateTopPadding(),
            Modifier.weight(1f).fillMaxHeight().padding(bottom = Spacing.space16),
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .windowInsetsPadding(bars.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
                .padding(Spacing.space12),
            verticalArrangement = Arrangement.spacedBy(Spacing.space12),
        ) {
            Box(Modifier.weight(1f).verticalScroll(rememberScrollState()), contentAlignment = Alignment.BottomStart) {
                BlockWords(block, slots.figure, slots.heart)
            }
            slots.track()
            BlockControls(block, onAction, onStop)
        }
    }
}

/** The bell on the time left, the clock said as words for whoever can't see it. */
@Composable
private fun BlockStage(block: TimedBlock, slots: BlockSlots, head: Dp, modifier: Modifier = Modifier) {
    val shown by rememberUpdatedState(block.secondsLeft)
    val source by rememberUpdatedState(slots.left)
    Box(modifier) {
        CrushStage(
            block.scene,
            secondsLeft = remember { { heldToSecond(source(), shown) } },
            running = !block.over,
            night = slots.night,
            head = head,
            modifier = Modifier.fillMaxSize(),
        )
        val clock = formatClock(block.secondsLeft)
        Spacer(Modifier.fillMaxSize().clearAndSetSemantics { text = AnnotatedString(clock) })
    }
}

/** What the bell says as the headline, the phase and how far in it is, and the lift with the ghost that does it. */
@Composable
private fun BlockWords(
    block: TimedBlock,
    figure: @Composable () -> Unit,
    heart: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ink = BellcrushTheme.workout.onGround
    // No larger than large text begins, so the stage keeps its room.
    TextScaleAtMost(LARGE_FONT_SCALE) {
        Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
                BellLine(block.scene.body.temper, block.says.first, block.says.second, ink, of = block.came, lines = 2)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        block.phaseWord,
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = BellcrushTheme.type.section,
                        color = ink,
                    )
                    Text(block.heading, style = BellcrushTheme.type.section, color = BellcrushTheme.workout.onGroundDim)
                    heart()
                }
                Column(
                    Modifier.padding(top = Spacing.space8).clearAndSetSemantics {
                        text = AnnotatedString(block.task.plain)
                    },
                ) {
                    Text(block.task.lift, style = BellcrushTheme.type.section, color = ink)
                    Text(block.task.amount, style = BellcrushTheme.type.headline, color = ink)
                }
            }
            figure()
        }
    }
}

/**
 * A timed block's lift done by the athlete in white ([ExerciseGhost], solid), [TimedBlockScaffold]'s figure: the
 * movement in the corner of the eye through the count-in, the work and the rest, [still] once the block is over.
 * Nothing for a lift with no figure.
 */
@Composable
internal fun BlockFigure(exercise: Exercise, double: Boolean, still: Boolean) {
    val rep = exercise.rep ?: return
    ExerciseGhost(
        rep,
        contentDescription = stringResource(Res.string.next_figure_cd, liftName(exercise, double)),
        paused = still,
        colors = ExerciseDemoColors.workout(),
        size = blockFigureSize(),
        solid = true,
    )
}

@Composable
private fun blockFigureSize() = if (windowIsRoomy()) LiftSizes.blockFigureWide else LiftSizes.blockFigure

/** Stop, which asks first. */
@Composable
private fun StopButton(block: TimedBlock, onStop: () -> Unit, modifier: Modifier = Modifier) = FieldSlab(
    stringResource(Res.string.emom_stop),
    onStop,
    block.field,
    modifier.widthIn(min = Sizes.pillWidth),
    quiet = true,
)

/** The action (Set done, Round done): the slab of ink the thumb is after, live only while working. */
@Composable
private fun ActionButton(block: TimedBlock, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val field = block.field
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .heightIn(min = LiftSizes.roundDone)
            .surfaceButton(
                interaction,
                Corners.control,
                if (block.working) field.ink else field.inset,
                onClick = onAction,
                enabled = block.working,
            )
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        contentAlignment = Alignment.Center,
    ) {
        // Its word grows no further than large text begins, on one line: past that it takes two, the button half
        // the screen.
        TextScaleAtMost(LARGE_FONT_SCALE) {
            Text(
                block.action,
                style = BellcrushTheme.type.title,
                color = if (block.working) field.onInk else field.dim,
                maxLines = 1,
            )
        }
    }
}
