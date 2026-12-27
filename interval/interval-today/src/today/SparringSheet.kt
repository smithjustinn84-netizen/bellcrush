package dev.justinsmith.bellcrush.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.timer.SparringSetup
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.today.resources.Res
import dev.justinsmith.bellcrush.today.resources.sparring_fewer
import dev.justinsmith.bellcrush.today.resources.sparring_more
import dev.justinsmith.bellcrush.today.resources.sparring_note
import dev.justinsmith.bellcrush.today.resources.sparring_rest
import dev.justinsmith.bellcrush.today.resources.sparring_round
import dev.justinsmith.bellcrush.today.resources.sparring_rounds
import dev.justinsmith.bellcrush.today.resources.sparring_start
import dev.justinsmith.bellcrush.today.resources.sparring_title
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.LocalRowInset
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StartButton
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.lift.ui.Stepper
import kotlinx.coroutines.flow.onStart
import org.jetbrains.compose.resources.stringResource

/**
 * The sparring timer's sheet, from a BJJ day's card: how long a round is, the rest between and how many, opening on
 * [setup], the last one started. Start hands back what it stands at, which runs as sparring and is kept for next
 * time; the draft is the sheet's own until then, kept through a rotation.
 */
@Composable
internal fun SparringSheet(setup: SparringSetup, onStart: (SparringSetup) -> Unit, onDismiss: () -> Unit) {
    var round by rememberSaveable { mutableIntStateOf(setup.roundSeconds) }
    var rest by rememberSaveable { mutableIntStateOf(setup.restSeconds) }
    var rounds by rememberSaveable { mutableIntStateOf(setup.rounds) }
    BellcrushSheet(title = stringResource(Res.string.sparring_title), onDismiss = onDismiss) { hide ->
        SparringFields(
            SparringSetup(round, rest, rounds),
            onChange = {
                round = it.roundSeconds
                rest = it.restSeconds
                rounds = it.rounds
            },
            onStart = {
                hide()
                onStart(SparringSetup(round, rest, rounds))
            },
        )
    }
}

/** The sheet's content: a stepper a part of [setup], what a run of it does, and Start with how long it runs. */
@Composable
internal fun SparringFields(
    setup: SparringSetup,
    onChange: (SparringSetup) -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = BellcrushTheme.palette
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.space16)) {
        Text(
            stringResource(Res.string.sparring_title),
            style = BellcrushTheme.type.title,
            color = palette.text,
            modifier = Modifier.semantics { heading() },
        )
        ListCard {
            SparringField(
                stringResource(Res.string.sparring_round),
                formatClock(setup.roundSeconds),
                setup.roundSeconds,
                SparringSetup.ROUND_SECONDS,
                SparringSetup.ROUND_STEP_SECONDS,
            ) { onChange(setup.copy(roundSeconds = it)) }
            RowDivider()
            SparringField(
                stringResource(Res.string.sparring_rest),
                formatClock(setup.restSeconds),
                setup.restSeconds,
                SparringSetup.REST_SECONDS,
                SparringSetup.REST_STEP_SECONDS,
            ) { onChange(setup.copy(restSeconds = it)) }
            RowDivider()
            SparringField(
                stringResource(Res.string.sparring_rounds),
                setup.rounds.toString(),
                setup.rounds,
                SparringSetup.ROUNDS,
                step = 1,
            ) { onChange(setup.copy(rounds = it)) }
        }
        Text(stringResource(Res.string.sparring_note), style = BellcrushTheme.type.meta, color = palette.textDim)
        StartButton(
            onStart,
            Modifier.fillMaxWidth(),
            label = stringResource(Res.string.sparring_start),
            trailing = formatClock(setup.totalSeconds),
        )
    }
}

/** One part of the setup: its [label], and its [shown] value between − and +, a [step] at a time within [range]. */
@Composable
private fun SparringField(
    label: String,
    shown: String,
    value: Int,
    range: IntRange,
    step: Int,
    onValue: (Int) -> Unit,
) {
    // Large text gives the value a line of its own: beside the name "5:00" would be cut to "5…".
    val under = isLargeText()
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = LocalRowInset.current, vertical = Spacing.space8),
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
        itemVerticalAlignment = Alignment.CenterVertically,
        maxItemsInEachRow = if (under) 1 else 2,
    ) {
        Text(
            label,
            style = BellcrushTheme.type.label,
            color = BellcrushTheme.palette.text,
            modifier = Modifier.weight(1f),
        )
        Stepper(
            value = shown,
            fewer = stringResource(Res.string.sparring_fewer, label),
            more = stringResource(Res.string.sparring_more, label),
            canLower = value - step >= range.first,
            canRaise = value + step <= range.last,
            onStep = { onValue((value + it * step).coerceIn(range)) },
            modifier = Modifier.weight(1f),
            compact = true,
        )
    }
}

@PreviewFormFactors
@Composable
private fun SparringFieldsPreview() {
    BellcrushTheme { SparringFields(SparringSetup(), onChange = {}, onStart = {}, Modifier.padding(Spacing.space16)) }
}
