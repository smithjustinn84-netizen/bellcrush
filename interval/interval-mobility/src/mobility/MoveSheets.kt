package dev.justinsmith.bellcrush.mobility

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import dev.justinsmith.bellcrush.mobility.resources.Res
import dev.justinsmith.bellcrush.mobility.resources.flow_add_move
import dev.justinsmith.bellcrush.mobility.resources.move_cue_label
import dev.justinsmith.bellcrush.mobility.resources.move_cue_placeholder
import dev.justinsmith.bellcrush.mobility.resources.move_done
import dev.justinsmith.bellcrush.mobility.resources.move_held_hint
import dev.justinsmith.bellcrush.mobility.resources.move_held_still
import dev.justinsmith.bellcrush.mobility.resources.move_less_cd
import dev.justinsmith.bellcrush.mobility.resources.move_library
import dev.justinsmith.bellcrush.mobility.resources.move_more_cd
import dev.justinsmith.bellcrush.mobility.resources.move_name_label
import dev.justinsmith.bellcrush.mobility.resources.move_name_placeholder
import dev.justinsmith.bellcrush.mobility.resources.move_own
import dev.justinsmith.bellcrush.mobility.resources.move_remove
import dev.justinsmith.bellcrush.mobility.resources.move_sided
import dev.justinsmith.bellcrush.mobility.resources.move_sided_hint
import dev.justinsmith.bellcrush.mobility.resources.move_time
import dev.justinsmith.bellcrush.mobility.resources.move_time_side
import dev.justinsmith.bellcrush.mobility.resources.move_title
import dev.justinsmith.bellcrush.mobility.resources.move_type
import dev.justinsmith.bellcrush.mobility.resources.move_type_hint
import dev.justinsmith.bellcrush.timer.Move
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.timer.steppedSeconds
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.GroupLabel
import dev.justinsmith.bellcrush.ui.LinkRow
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.LocalRowInset
import dev.justinsmith.bellcrush.ui.NameField
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.RepeatButton
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.ToggleRow
import dev.justinsmith.lift.ui.exerciseName
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/**
 * The moves a flow can take: the library's mat moves and holds, each by name, and one typed in. [onPick] hands over
 * the move picked, which the editor adds and opens to set its time.
 */
@Composable
internal fun AddMoveSheet(onPick: (Move) -> Unit, onDismiss: () -> Unit) {
    BellcrushSheet(stringResource(Res.string.flow_add_move), onDismiss) {
        val typed = Move(name = "", seconds = Move.SECONDS_RANGE.first + 4 * Move.SECONDS_STEP, cue = "")
        GroupLabel(stringResource(Res.string.move_own))
        ListCard {
            LinkRow(stringResource(Res.string.move_type), stringResource(Res.string.move_type_hint), { onPick(typed) })
        }
        GroupLabel(stringResource(Res.string.move_library))
        ListCard {
            libraryMoves.forEachIndexed { index, exercise ->
                if (index > 0) RowDivider()
                val move = libraryMove(exercise)
                LinkRow(exerciseName(exercise), move.cue.takeIf { it.isNotEmpty() }, { onPick(move) })
            }
        }
    }
}

/**
 * One move of the flow: its name and how it is done, its time in steps of five seconds, whether it is done a side at
 * a time and whether it is held still. Each change is handed on as it is made ([onChange]); Done closes it, Remove
 * takes it out of the flow ([onRemove]).
 */
@Composable
internal fun MoveSheet(move: Move, onChange: (Move) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    BellcrushSheet(move.name.ifBlank { stringResource(Res.string.move_title) }, onDismiss) { hide ->
        MoveWords(move, onChange)
        MoveTime(move, onChange)
        ListCard {
            ToggleRow(
                stringResource(Res.string.move_sided),
                stringResource(Res.string.move_sided_hint),
                move.sided,
                onToggle = { onChange(move.copy(sided = !move.sided)) },
            )
            RowDivider()
            ToggleRow(
                stringResource(Res.string.move_held_still),
                stringResource(Res.string.move_held_hint),
                move.held,
                onToggle = { onChange(move.copy(held = !move.held)) },
            )
        }
        AccentButton(stringResource(Res.string.move_done), hide, Modifier.fillMaxWidth())
        QuietTextButton(
            stringResource(Res.string.move_remove),
            onRemove,
            Modifier.align(Alignment.CenterHorizontally),
            destructive = true,
        )
    }
}

@Composable
private fun MoveWords(move: Move, onChange: (Move) -> Unit) {
    val name = rememberTextFieldState(move.name)
    val cue = rememberTextFieldState(move.cue)
    // The move as it stands when a word is typed, its time and sides included, not as the sheet opened on it.
    val current by rememberUpdatedState(move)
    val change by rememberUpdatedState(onChange)
    // Read as typed: the sheet hands each change on, so the draft and its clash follow the words.
    LaunchedEffect(name, cue) {
        snapshotFlow { name.text.toString() to cue.text.toString() }.collect { (typedName, typedCue) ->
            if (typedName != current.name || typedCue != current.cue) {
                change(current.copy(name = typedName, cue = typedCue))
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        NameField(
            name,
            placeholder = stringResource(Res.string.move_name_placeholder),
            label = stringResource(Res.string.move_name_label),
            maxLength = Move.NAME_MAX_LENGTH,
            capitalization = KeyboardCapitalization.Sentences,
        )
        NameField(
            cue,
            placeholder = stringResource(Res.string.move_cue_placeholder),
            label = stringResource(Res.string.move_cue_label),
            maxLength = Move.CUE_MAX_LENGTH,
            multiLine = true,
        )
    }
}

@Composable
private fun MoveTime(move: Move, onChange: (Move) -> Unit) {
    val palette = BellcrushTheme.palette
    ListCard {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = LocalRowInset.current, vertical = Spacing.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
        ) {
            Text(
                stringResource(if (move.sided) Res.string.move_time_side else Res.string.move_time),
                style = BellcrushTheme.type.label,
                color = palette.text,
                modifier = Modifier.weight(1f),
            )
            RepeatButton(
                "−",
                stringResource(Res.string.move_less_cd),
                enabled = move.seconds > Move.SECONDS_RANGE.first,
                onStep = { onChange(move.steppedSeconds(-1)) },
                modifier = Modifier.size(Sizes.segment),
            )
            Text(
                formatClock(move.seconds),
                style = BellcrushTheme.type.value,
                color = palette.text,
                textAlign = TextAlign.Center,
            )
            RepeatButton(
                "+",
                stringResource(Res.string.move_more_cd),
                enabled = move.seconds < Move.SECONDS_RANGE.last,
                onStep = { onChange(move.steppedSeconds(1)) },
                modifier = Modifier.size(Sizes.segment),
            )
        }
    }
}
