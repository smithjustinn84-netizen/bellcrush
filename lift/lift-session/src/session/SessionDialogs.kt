package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ConfirmDialog
import dev.justinsmith.bellcrush.ui.DialogChoice
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.sets
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.common_cancel
import dev.justinsmith.lift.session.resources.session_discard
import dev.justinsmith.lift.session.resources.session_discard_text
import dev.justinsmith.lift.session.resources.session_discard_title
import dev.justinsmith.lift.session.resources.session_early_finish
import dev.justinsmith.lift.session.resources.session_early_stay
import dev.justinsmith.lift.session.resources.session_early_text
import dev.justinsmith.lift.session.resources.session_early_title
import dev.justinsmith.lift.session.resources.session_leave
import dev.justinsmith.lift.session.resources.session_leave_discard
import dev.justinsmith.lift.session.resources.session_leave_empty_text
import dev.justinsmith.lift.session.resources.session_leave_text
import dev.justinsmith.lift.session.resources.session_leave_title
import dev.justinsmith.lift.session.resources.session_stay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What a session asks before it is left or ended, each while it is up: [leaving] by ×, or by Finish with nothing
 * logged, and [finishingEarly] with sets of the program's day still to do; the bell in hand does the asking. [onStay]
 * closes either.
 */
@Composable
internal fun SessionAsks(
    state: SessionUiState,
    actions: SessionActions,
    leaving: Boolean,
    finishingEarly: Boolean,
    onStay: () -> Unit,
) {
    // The bell of what is up next, or of the last set done.
    val up = (state.upNext?.load ?: state.session?.sets?.lastOrNull()?.load) as? Load.Bell
    val asker = up?.let { BellBody(it.kg) } ?: LocalCoach.current
    if (leaving) {
        LeaveDialog(
            running = null,
            hasSets = !state.session?.sets.isNullOrEmpty(),
            onLeave = actions.onLeave,
            onDiscard = actions.onDiscard,
            onDismiss = onStay,
            asker = asker,
        )
    }
    if (finishingEarly) FinishEarlyDialog(state.setsToGo, actions.onFinish, onStay, asker)
}

/**
 * "Leave the session?", Stay or Leave: what Leave does to the sets, or that there are none to keep. × and Back ask it
 * on every session, Finish on one with nothing logged. With sets to lose, Discard session stands under the two, and
 * asks once more before it drops them.
 */
@Composable
internal fun LeaveDialog(
    running: StringResource?,
    hasSets: Boolean,
    onLeave: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
    asker: BellBody = LocalCoach.current,
) {
    var discarding by rememberSaveable { mutableStateOf(false) }
    if (discarding) {
        ConfirmDialog(
            title = stringResource(Res.string.session_discard_title),
            text = stringResource(Res.string.session_discard_text),
            confirm = stringResource(Res.string.session_discard),
            dismiss = stringResource(Res.string.common_cancel),
            onConfirm = {
                onDismiss()
                onDiscard()
            },
            onDismiss = onDismiss,
            destructive = true,
            asker = asker,
        )
        return
    }
    val discard = stringResource(Res.string.session_leave_discard)
    ConfirmDialog(
        title = stringResource(Res.string.session_leave_title),
        text = stringResource(
            when {
                !hasSets -> Res.string.session_leave_empty_text
                running != null -> running
                else -> Res.string.session_leave_text
            },
        ),
        confirm = stringResource(Res.string.session_leave),
        dismiss = stringResource(Res.string.session_stay),
        onConfirm = {
            onDismiss()
            if (hasSets) onLeave() else onDiscard()
        },
        onDismiss = onDismiss,
        other = if (hasSets) DialogChoice(discard) { discarding = true } else null,
        asker = asker,
    )
}

/**
 * Finish with sets of the program's day still to do, [setsToGo] those done and all of them: the day would count as
 * done and the program move on, so a tap meant for Log set asks first.
 */
@Composable
private fun FinishEarlyDialog(
    setsToGo: Pair<Int, Int>?,
    onFinish: () -> Unit,
    onDismiss: () -> Unit,
    asker: BellBody = LocalCoach.current,
) {
    // Kept as asked, so the words stand while the dialog leaves.
    val (done, all) = remember { setsToGo } ?: return
    ConfirmDialog(
        title = stringResource(Res.string.session_early_title),
        text = stringResource(Res.string.session_early_text, done, all),
        confirm = stringResource(Res.string.session_early_finish),
        dismiss = stringResource(Res.string.session_early_stay),
        onConfirm = {
            onDismiss()
            onFinish()
        },
        onDismiss = onDismiss,
        asker = asker,
    )
}

@PreviewFormFactors
@Composable
private fun LeaveDialogPreview() {
    BellcrushTheme {
        // A page for it to open over.
        Spacer(Modifier.fillMaxSize())
        LeaveDialog(running = null, hasSets = true, onLeave = {}, onDiscard = {}, onDismiss = {})
    }
}

@PreviewFormFactors
@Composable
private fun FinishEarlyDialogPreview() {
    BellcrushTheme {
        // A page for it to open over.
        Spacer(Modifier.fillMaxSize())
        FinishEarlyDialog(setsToGo = 4 to 12, onFinish = {}, onDismiss = {})
    }
}
