package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.CustomExercise
import dev.justinsmith.lift.domain.Exercise
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.SetLog
import dev.justinsmith.lift.domain.Side
import dev.justinsmith.lift.domain.bands
import dev.justinsmith.lift.domain.faults
import dev.justinsmith.lift.domain.stepped
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.board_hold_side
import dev.justinsmith.lift.session.resources.board_reps
import dev.justinsmith.lift.session.resources.board_reps_side
import dev.justinsmith.lift.session.resources.log_fewer_reps
import dev.justinsmith.lift.session.resources.log_heavier
import dev.justinsmith.lift.session.resources.log_less_time
import dev.justinsmith.lift.session.resources.log_lighter
import dev.justinsmith.lift.session.resources.log_more_reps
import dev.justinsmith.lift.session.resources.log_more_time
import dev.justinsmith.lift.session.resources.next_change
import dev.justinsmith.lift.session.resources.next_figure_cd
import dev.justinsmith.lift.session.resources.next_how_to
import dev.justinsmith.lift.session.resources.next_how_to_cd
import dev.justinsmith.lift.session.resources.next_last_time
import dev.justinsmith.lift.session.resources.next_start_with
import dev.justinsmith.lift.session.resources.next_watch_for
import dev.justinsmith.lift.ui.countLine
import dev.justinsmith.lift.ui.cues
import dev.justinsmith.lift.ui.demo.ExerciseBand
import dev.justinsmith.lift.ui.demo.rep
import dev.justinsmith.lift.ui.liftName
import dev.justinsmith.lift.ui.platesLine
import dev.justinsmith.lift.ui.setLine
import dev.justinsmith.lift.ui.sideName
import dev.justinsmith.lift.ui.words
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

// The pieces a card about one set shares: Up next on a program day, and Next set in a free session.

/**
 * Who does the lift, and how: the figure at it ([ExerciseBand]) beside the worst fault the lift is prone to, How to for
 * its page (as a tap on the figure is, [onHowTo] by the exercise's key) and, when [onChange] is given, Change to pick
 * another lift. As a record lands ([celebrating], the set's id while its moment is on) the figure raises what it
 * holds, or takes a bow. The words take the whole tile for a lift with no figure, and with large text, which it would
 * push off the page: How to opens the same page.
 */
@Composable
internal fun FigureTile(
    exercise: Exercise,
    double: Boolean,
    onHowTo: (String) -> Unit,
    onChange: (() -> Unit)? = null,
    celebrating: Long? = null,
) {
    val rep = exercise.rep?.takeUnless { isLargeText() }
    if (rep == null) {
        Column(Modifier.fillMaxWidth().tile()) {
            Fault(exercise, Modifier.padding(start = Spacing.space16, end = Spacing.space16, top = Spacing.space16))
            FigureActions(exercise, double, onHowTo, onChange, Modifier.fillMaxWidth())
        }
        return
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).tile()) {
        ExerciseBand(
            rep = rep,
            contentDescription = stringResource(Res.string.next_figure_cd, liftName(exercise, double)),
            onClick = { onHowTo(exercise.key) },
            onClickLabel = stringResource(Res.string.next_how_to),
            modifier = Modifier.weight(FIGURE_SHARE).fillMaxHeight(),
            celebrating = celebrating,
        )
        Column(Modifier.weight(1f - FIGURE_SHARE).fillMaxHeight()) {
            Box(Modifier.weight(1f).padding(horizontal = Spacing.space16, vertical = Spacing.space12)) {
                Fault(exercise)
            }
            FigureActions(exercise, double, onHowTo, onChange)
        }
    }
}

/** The figure's share of its tile's width. */
private const val FIGURE_SHARE = 0.5f

/** How to and Change, side by side, each a slab pressed into the tile's foot. */
@Composable
private fun FigureActions(
    exercise: Exercise,
    double: Boolean,
    onHowTo: (String) -> Unit,
    onChange: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val howTo = stringResource(Res.string.next_how_to_cd, liftName(exercise, double))
    // The two go under each other where there isn't the width for both, on a small phone or in large text.
    FlowRow(modifier.padding(Spacing.space4)) {
        QuietTextButton(
            stringResource(Res.string.next_how_to),
            { onHowTo(exercise.key) },
            Modifier.semantics { contentDescription = howTo },
        )
        onChange?.let { QuietTextButton(stringResource(Res.string.next_change), it) }
    }
}

/**
 * What to keep in mind over the bar: the worst fault the lift is prone to, or with none (any but a ballistic or a
 * hinge) the first of its cues; nothing for a lift of the user's own that has neither.
 */
@Composable
private fun Fault(exercise: Exercise, modifier: Modifier = Modifier) {
    val worst = exercise.faults.firstOrNull()?.let { stringResource(it.words()) }
    val words = worst ?: firstCue(exercise) ?: return
    val title = if (worst != null) Res.string.next_watch_for else Res.string.next_start_with
    Column(modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
        Text(stringResource(title), style = BellcrushTheme.type.caption, color = BellcrushTheme.palette.textDim)
        Text(
            words,
            style = BellcrushTheme.type.meta,
            color = BellcrushTheme.palette.text,
            maxLines = CUE_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun firstCue(exercise: Exercise): String? = when (exercise) {
    is BuiltInExercise -> stringArrayResource(exercise.cues()).firstOrNull()
    is CustomExercise -> exercise.cues.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
    else -> null
}

private const val CUE_LINES = 4

/**
 * A step of a set's load either way: a bell, the bar's smallest plates or a band among what the user has
 * ([SessionUiState.bells], [SessionUiState.bar], [SessionUiState.bands]).
 */
@Composable
internal fun loadStep(load: Load, state: SessionUiState, onStep: (Int) -> Unit): BoardStep {
    val unit = LocalWeightUnit.current
    val canStep = { step: Int ->
        load.stepped(step, state.bells, state.bar, state.bands, unit, state.dumbbells) != null
    }
    return BoardStep(
        stringResource(Res.string.log_lighter),
        stringResource(Res.string.log_heavier),
        canLower = canStep(-1),
        canRaise = canStep(1),
        onStep = onStep,
    )
}

/** How much of a set there is, as its board counts it: reps, or a [held] set's length, a step at a time. */
@Composable
internal fun boardCount(amount: Int, held: Boolean, side: Side?, onStep: ((Int) -> Unit)?): BoardCount {
    val (least, most) = if (held) SetDraft.SECONDS_STEP to SetDraft.MAX_SECONDS else 1 to SetDraft.MAX_REPS
    val clock = formatClock(amount)
    return BoardCount(
        count = if (held) clock else countLine(amount, side = null),
        each = when {
            held && side != null -> stringResource(Res.string.board_hold_side, sideName(side), clock)
            held -> clock
            side != null -> stringResource(Res.string.board_reps_side, sideName(side), amount)
            else -> pluralStringResource(Res.plurals.board_reps, amount, amount)
        },
        step = onStep?.let {
            BoardStep(
                stringResource(if (held) Res.string.log_less_time else Res.string.log_fewer_reps),
                stringResource(if (held) Res.string.log_more_time else Res.string.log_more_reps),
                canLower = amount > least,
                canRaise = amount < most,
                onStep = it,
            )
        },
    )
}

/** What the board says under its steppers: the plates a side of a bar, or what was lifted last time ([last]). */
@Composable
internal fun boardNote(load: Load, bar: Double?, last: SetLog?): String? {
    val plates = (load as? Load.Bar)?.let { platesLine(it.kg, bar, LocalWeightUnit.current) }
    val before = last?.let { stringResource(Res.string.next_last_time, setLine(it)) }
    return listOfNotNull(plates, before).joinToString("\n").ifEmpty { null }
}
