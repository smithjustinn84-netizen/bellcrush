package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.LARGE_FONT_SCALE
import dev.justinsmith.bellcrush.ui.RepeatButton
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TextScaleAtMost
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.SetOnStage
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.StagePile
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.ui.field
import dev.justinsmith.lift.ui.loadLine

/**
 * One number on the board stepped either way: how many reps, or how heavy. [fewer] and [more] are what its two buttons
 * say aloud.
 */
@Immutable
internal class BoardStep(
    val fewer: String,
    val more: String,
    val canLower: Boolean,
    val canRaise: Boolean,
    val onStep: (Int) -> Unit,
)

/** A set as the board reads: [count] of it, "× 10" or a hold's "0:30", and in words, [each]: "10 reps". */
@Immutable
internal class BoardCount(val count: String, val each: String, val step: BoardStep?)

/**
 * The set to do, as the session shows it: the [number]th of the day, [eyebrow] saying where in it that is, [detail] its
 * place in a superset, [note] the plates a side or what was lifted last time. The [bell] stands on how many of
 * it: the set's own, or for a lift done with anything else, the one that coaches, who is there for every set.
 */
@Immutable
internal class SetBoard(
    val number: Int,
    val eyebrow: String,
    val name: String,
    val load: Load,
    val count: BoardCount?,
    val loadStep: BoardStep?,
    val bell: BellBody,
    /** The sets behind it, which it stands on. */
    val pile: StagePile,
    val detail: String? = null,
    val note: String? = null,
) {
    /** What of it stands on the stage: its count bare of its "×", which the words say. */
    val onStage: SetOnStage get() = SetOnStage(
        number,
        bell,
        figures = count?.count?.trimStart { !it.isDigit() } ?: (number - 1).toString(),
        pair = (load as? Load.Bell)?.double == true,
        pile = pile,
    )
}

/**
 * The words of a set, under the stage its bell is on: what it is, and under that how many and how heavy, each between
 * its − and +.
 */
@Composable
internal fun SetWords(board: SetBoard, modifier: Modifier = Modifier) {
    val field = StageLight.day(board.bell).field
    Column(
        modifier.fillMaxWidth().padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalArrangement = Arrangement.spacedBy(Spacing.space4),
    ) {
        Text(board.eyebrow, style = BellcrushTheme.type.meta, color = field.dim)
        TextScaleAtMost(LARGE_FONT_SCALE) {
            Text(
                board.name,
                style = BellcrushTheme.type.poster,
                color = field.ink,
                modifier = Modifier.semantics { heading() },
            )
        }
        board.detail?.let { JoinedText(it, style = BellcrushTheme.type.meta, color = field.dim) }
        board.count?.let { BoardSteppers(it, board, field) }
        board.note?.let {
            Text(
                it,
                style = BellcrushTheme.type.meta,
                color = field.dim,
                modifier = Modifier.padding(top = Spacing.space4),
            )
        }
    }
}

/** The count and the load to step, side by side, or one over the other with large text, which would break in two. */
@Composable
private fun BoardSteppers(count: BoardCount, board: SetBoard, field: Field) {
    val load = loadLine(board.load)
    if (isLargeText()) {
        Column(Modifier.padding(top = Spacing.space4), verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
            BoardStepper(count.each, count.step, field)
            load?.let { BoardStepper(it, board.loadStep, field) }
        }
    } else {
        Row(
            Modifier.fillMaxWidth().padding(top = Spacing.space4),
            horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
        ) {
            // A count says what of: "10 reps" is longer than "24 kg".
            BoardStepper(count.each, count.step, field, Modifier.weight(COUNT_SHARE))
            load?.let { BoardStepper(it, board.loadStep, field, Modifier.weight(1f)) }
        }
    }
}

/** How much more room the count is given than the load beside it. */
private const val COUNT_SHARE = 1.16f

/** What a side of the board counts, between its − and +; the words alone where there is nothing to step. */
@Composable
private fun BoardStepper(words: String, step: BoardStep?, field: Field, modifier: Modifier = Modifier) {
    Row(modifier.heightIn(min = Sizes.stepper), verticalAlignment = Alignment.CenterVertically) {
        step?.let { RepeatButton("−", it.fewer, it.canLower, { step.onStep(-1) }, field = field) }
        BasicText(
            words,
            Modifier
                .weight(1f)
                .then(if (step == null) Modifier else Modifier.padding(horizontal = Spacing.space4))
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = BellcrushTheme.type.value.copy(
                color = field.ink,
                textAlign = if (step == null) TextAlign.Start else TextAlign.Center,
            ),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = BellcrushTheme.type.caption.fontSize,
                maxFontSize = BellcrushTheme.type.value.fontSize,
            ),
        )
        step?.let { RepeatButton("+", it.more, it.canRaise, { step.onStep(1) }, field = field) }
    }
}

/** Whether a load has a thing to stand on the board: not the mat, a band or the body alone. */
internal val Load.weighed: Boolean get() = this is Load.Bell || this is Load.Bar || this is Load.Dumbbell
