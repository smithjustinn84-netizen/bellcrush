package dev.justinsmith.lift.history

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.platform.Sharer
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushMenu
import dev.justinsmith.bellcrush.ui.BellcrushMenuItem
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ConfirmDialog
import dev.justinsmith.bellcrush.ui.HowWasIt
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.NoticeAction
import dev.justinsmith.bellcrush.ui.Poster
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TabGrid
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.LoggedPoster
import dev.justinsmith.bellcrush.ui.bell.StageCaption
import dev.justinsmith.bellcrush.ui.bell.loggedField
import dev.justinsmith.bellcrush.ui.effortWord
import dev.justinsmith.bellcrush.ui.pressScale
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.MuscleMap
import dev.justinsmith.lift.domain.PerceivedEffort
import dev.justinsmith.lift.domain.SetLog
import dev.justinsmith.lift.domain.newRecords
import dev.justinsmith.lift.domain.sets
import dev.justinsmith.lift.session.SHARED_PICTURE
import dev.justinsmith.lift.session.SessionShareSheet
import dev.justinsmith.lift.session.SessionStats
import dev.justinsmith.lift.session.bell
import dev.justinsmith.lift.session.markedLiftName
import dev.justinsmith.lift.session.movedLine
import dev.justinsmith.lift.session.pile
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.common_cancel
import dev.justinsmith.lift.session.resources.common_joined
import dev.justinsmith.lift.session.resources.detail_how_it_went
import dev.justinsmith.lift.session.resources.detail_muscles_worked
import dev.justinsmith.lift.session.resources.detail_set_number
import dev.justinsmith.lift.session.resources.detail_sets_open
import dev.justinsmith.lift.session.resources.detail_sets_shut
import dev.justinsmith.lift.session.resources.history_close_cd
import dev.justinsmith.lift.session.resources.history_delete
import dev.justinsmith.lift.session.resources.history_delete_text
import dev.justinsmith.lift.session.resources.history_delete_title
import dev.justinsmith.lift.session.resources.history_more_options_cd
import dev.justinsmith.lift.session.resources.history_program_day
import dev.justinsmith.lift.session.resources.history_share
import dev.justinsmith.lift.session.resources.notice_session_deleted
import dev.justinsmith.lift.session.resources.session_edit_set_cd
import dev.justinsmith.lift.session.resources.session_set_removed
import dev.justinsmith.lift.session.resources.session_undo
import dev.justinsmith.lift.session.resources.share_card_sets
import dev.justinsmith.lift.session.resources.summary_note_placeholder
import dev.justinsmith.lift.session.sessionShareText
import dev.justinsmith.lift.session.stageFigure
import dev.justinsmith.lift.session.stageUnit
import dev.justinsmith.lift.ui.MusclesWorkedCard
import dev.justinsmith.lift.ui.field
import dev.justinsmith.lift.ui.programName
import dev.justinsmith.lift.ui.setLine
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Resolves a finished session's ViewModel and binds it to [LiftDetailScreen]; [inPane] beside History's log. */
@Composable
fun LiftDetailRoute(uid: String, onBack: () -> Unit, modifier: Modifier = Modifier, inPane: Boolean = false) {
    val sharer = koinInject<Sharer>()
    val viewModel = koinViewModel<LiftDetailViewModel>(key = uid) { parametersOf(uid) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Each time the page comes into view without a heart rate: a watch may have synced since the summary.
    val unread = state.session?.averageBpm == null
    LifecycleStartEffect(unread) {
        if (unread) viewModel.readHeartRate()
        onStopOrDispose {}
    }
    val notices = LocalNotices.current
    val undo = stringResource(Res.string.session_undo)
    val deleted = stringResource(Res.string.notice_session_deleted)
    LiftDetailScreen(
        state,
        onDelete = {
            viewModel.delete()
            notices.show(deleted, NoticeAction(undo, viewModel::restore))
        },
        onBack = onBack,
        modifier = modifier,
        inPane = inPane,
        onShare = sharer::shareText,
        onSharePicture = { sharer.shareImage(SHARED_PICTURE, it) },
        onEffortChange = viewModel::setEffort,
        onNoteChange = viewModel::setNote,
        onUpdateSet = viewModel::updateSet,
        onRemoveSet = { set, removedText ->
            viewModel.removeSet(set.id)?.let { removed ->
                notices.show(removedText, NoticeAction(undo) { viewModel.restoreSet(removed) })
            }
        },
    )
}

/**
 * A finished session's page: its title, when and which program day it was, its numbers and records, inline
 * editing for effort, notes, and every logged set by lift, and from the overflow Share, as a picture or in words,
 * and Delete (behind a confirmation). On a wider window the lifts sit side by side. Once the session is gone, deleted
 * from here or elsewhere, the page goes back. Beside History's log ([inPane]) it closes rather than going back.
 */
@Composable
fun LiftDetailScreen(
    state: LiftDetailUiState,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    inPane: Boolean = false,
    onShare: (String) -> Unit = {},
    onEffortChange: (PerceivedEffort?) -> Unit = {},
    onNoteChange: (String) -> Unit = {},
    onUpdateSet: (SetLog) -> Unit = {},
    onRemoveSet: (SetLog, removedText: String) -> Unit = { _, _ -> },
    onSharePicture: suspend (ByteArray) -> Unit = {},
) {
    val session = state.session
    val back by rememberUpdatedState(onBack)
    LaunchedEffect(session == null) { if (session == null) back() }
    if (session == null) return
    var sharing by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    var editingSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingSet = editingSetId?.let { id -> session.sets.firstOrNull { it.id == id } }
    val muscles = remember(session) { MuscleMap.of(session) }
    val body = session.bell
    val field = loggedField(body)
    // One column on a phone; a wider window puts the numbers in one column and the lifts beside them.
    TabGrid(
        session.title,
        modifier,
        poster = Poster(field) { insets ->
            DetailPoster(state, session, body, insets, back = onBack.takeUnless { inPane }) {
                if (inPane) {
                    IconAction(
                        BellcrushIcons.Close,
                        stringResource(Res.string.history_close_cd),
                        onBack,
                        tint = field.ink,
                    )
                }
                DetailMenu(field.ink, onShare = { sharing = true }, onDelete = { confirming = true })
            }
        },
    ) {
        // A cell of its own, so on a wide window the numbers keep a column's width and the lifts sit beside them.
        item(key = "numbers") { Numbers(session, state, Modifier.seam()) }
        item(key = "how") {
            HowItWent(session, onEffortChange, onNoteChange, Modifier.seam())
        }
        session.sets.groupBy { it.exercise to it.double }.forEach { (lift, sets) ->
            item(key = "lift-${lift.first.key}-${lift.second}") {
                // Spaced below rather than above, so beside the numbers a lift's label lines up with their top.
                LiftSets(
                    markedLiftName(lift.first, lift.second, sets.firstNotNullOfOrNull { state.supersetMarks[it.id] }),
                    sets,
                    onEditSet = { editingSetId = it.id },
                    modifier = Modifier.seam(),
                )
            }
        }
        if (!muscles.isEmpty) {
            item(key = "muscles") { MusclesWorked(muscles, Modifier.seam()) }
        }
    }
    LiftDetailOverlays(
        state,
        session,
        editingSet,
        confirming,
        onUpdateSet,
        onRemoveSet,
        onDismissEdit = { editingSetId = null },
        onConfirmDelete = {
            confirming = false
            onDelete()
        },
        onDismissDelete = { confirming = false },
    )
    if (sharing) LiftDetailShare(state, session, onShare, onSharePicture, onDismiss = { sharing = false })
}

/** Share's sheet for the session, headed by when it was, as the words it sends are. */
@Composable
private fun LiftDetailShare(
    state: LiftDetailUiState,
    session: LiftSession,
    onShare: (String) -> Unit,
    onSharePicture: suspend (ByteArray) -> Unit,
    onDismiss: () -> Unit,
) {
    val moment = stringResource(Res.string.common_joined, state.date, state.time)
    val text = sessionShareText(session, state.records, moment)
    SessionShareSheet(
        eyebrow = state.date,
        session = session,
        records = state.records,
        text = text,
        onShareText = onShare,
        onSharePicture = onSharePicture,
        onDismiss = onDismiss,
        week = state.week,
        maxHeartRate = state.maxHeartRate,
    )
}

@Composable
private fun LiftDetailOverlays(
    state: LiftDetailUiState,
    session: LiftSession,
    editingSet: SetLog?,
    confirming: Boolean,
    onUpdateSet: (SetLog) -> Unit,
    onRemoveSet: (SetLog, removedText: String) -> Unit,
    onDismissEdit: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
) {
    editingSet?.let { set ->
        val removedText = stringResource(Res.string.session_set_removed, setLine(set))
        EditSetSheet(
            set = set,
            state = state,
            canRemove = session.sets.size > 1,
            onSave = onUpdateSet,
            onRemove = { onRemoveSet(it, removedText) },
            onDismiss = onDismissEdit,
        )
    }
    if (confirming) {
        ConfirmDialog(
            title = stringResource(Res.string.history_delete_title),
            text = stringResource(Res.string.history_delete_text),
            confirm = stringResource(Res.string.history_delete),
            dismiss = stringResource(Res.string.common_cancel),
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDelete,
            destructive = true,
        )
    }
}

/** The page's overflow in the poster's [ink]: Share, as a picture or in words, and Delete, which asks first. */
@Composable
private fun DetailMenu(ink: Color, onShare: () -> Unit, onDelete: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    BellcrushMenu(
        expanded = open,
        onExpandedChange = { open = it },
        items = {
            BellcrushMenuItem(
                stringResource(Res.string.history_share),
                onClick = {
                    open = false
                    onShare()
                },
            )
            BellcrushMenuItem(stringResource(Res.string.history_delete), onDelete, destructive = true)
        },
    ) {
        IconAction(
            BellcrushIcons.More,
            stringResource(Res.string.history_more_options_cd),
            onClick = { open = true },
            tint = ink,
        )
    }
}

/** The session's numbers, its heart rate's zones by the max heart rate set in Settings. */
@Composable
private fun Numbers(session: LiftSession, state: LiftDetailUiState, modifier: Modifier = Modifier) {
    // The poster says the weight.
    SessionStats(session, state.records, modifier, maxBpm = state.maxHeartRate, moved = false)
}

/**
 * One lift's logged sets in a card under its name; tapping a set opens it for editing. Sets the same one after the
 * other are one row that says how many, which opens onto each.
 */
@Composable
private fun LiftSets(
    name: String,
    sets: List<SetLog>,
    onEditSet: (SetLog) -> Unit,
    modifier: Modifier = Modifier,
) {
    TitledTile(name, modifier.animateContentSize()) {
        remember(sets) { sets.runs() }.forEachIndexed { i, run ->
            if (i > 0) RowDivider()
            val first = run.first()
            if (run.size == 1) {
                val line = setLine(first)
                DetailSetRow(line, stringResource(Res.string.session_edit_set_cd, line)) { onEditSet(first) }
            } else {
                var open by rememberSaveable(first.id) { mutableStateOf(false) }
                SetRunRow(first, run.size, open) { open = !open }
                if (open) {
                    run.forEachIndexed { j, set ->
                        RowDivider()
                        val number = stringResource(Res.string.detail_set_number, j + 1)
                        val line = stringResource(Res.string.common_joined, number, setLine(set))
                        DetailSetRow(number, stringResource(Res.string.session_edit_set_cd, line)) { onEditSet(set) }
                    }
                }
            }
        }
    }
}

/** The sets in their order, those the same one after the other together. */
private fun List<SetLog>.runs(): List<List<SetLog>> = fold(emptyList()) { runs, set ->
    val last = runs.lastOrNull()
    if (last != null && last.first().sameAs(set)) runs.dropLast(1) + listOf(last + set) else runs + listOf(listOf(set))
}

/** Whether [other] is this set done again: its load, how much of it, its side, and whether it was a warm-up. */
private fun SetLog.sameAs(other: SetLog): Boolean =
    copy(id = other.id, loggedAtEpochMillis = other.loggedAtEpochMillis) == other

/** [count] sets like [set] as one row, "24 kg × 10" and at its end "4 sets"; a tap opens or shuts the list of them. */
@Composable
private fun SetRunRow(set: SetLog, count: Int, open: Boolean, onToggle: () -> Unit) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val expanded = stringResource(if (open) Res.string.detail_sets_open else Res.string.detail_sets_shut)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.listRow)
            .clickable(interaction, LocalIndication.current, role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = expanded }
            .pressScale(interaction)
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Text(setLine(set), Modifier.weight(1f), style = BellcrushTheme.type.body, color = palette.text)
        Text(
            pluralStringResource(Res.plurals.share_card_sets, count, count),
            style = BellcrushTheme.type.label,
            color = palette.text,
        )
        Icon(
            BellcrushIcons.Chevron,
            null,
            tint = palette.textDim,
            modifier = Modifier.size(Sizes.icon).rotate(if (open) CHEVRON_UP else CHEVRON_DOWN),
        )
    }
}

private const val CHEVRON_DOWN = 90f
private const val CHEVRON_UP = -90f

/** One set, [line]; a tap, read out as [editLabel], opens it to change. */
@Composable
private fun DetailSetRow(line: String, editLabel: String, onClick: () -> Unit) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.listRow)
            .clickable(
                interaction,
                LocalIndication.current,
                onClickLabel = editLabel,
                role = Role.Button,
                onClick = onClick,
            )
            .pressScale(interaction)
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Text(line, style = BellcrushTheme.type.body, color = palette.text, modifier = Modifier.weight(1f))
        Icon(BellcrushIcons.Chevron, null, tint = palette.textDim, modifier = Modifier.size(Sizes.icon))
    }
}

/** The muscles the session worked, as a body map over their names. */
@Composable
private fun MusclesWorked(muscles: MuscleMap, modifier: Modifier = Modifier) {
    TitledTile(stringResource(Res.string.detail_muscles_worked), modifier) {
        MusclesWorkedCard(muscles)
    }
}

/** How hard it felt and the note on it, editable inline. */
@Composable
private fun HowItWent(
    session: LiftSession,
    onEffortChange: (PerceivedEffort?) -> Unit,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    key(session.uid) {
        HowWasIt(
            title = stringResource(Res.string.detail_how_it_went),
            efforts = PerceivedEffort.entries,
            effort = session.effort,
            effortLabel = { effortWord(it.level) },
            onEffortChange = { picked -> onEffortChange(if (picked == session.effort) null else picked) },
            note = session.note.orEmpty(),
            onNoteChange = onNoteChange,
            notePlaceholder = stringResource(Res.string.summary_note_placeholder),
            noteMaxLength = PerceivedEffort.NOTE_MAX_LENGTH,
            modifier = modifier,
        )
    }
}

/**
 * The session with the lights down: the heaviest bell in it asleep on the weight it moved, and under it the title, when
 * it was and the program's day it was, if it was one. [back] leads out of a page of its own.
 */
@Composable
private fun DetailPoster(
    state: LiftDetailUiState,
    session: LiftSession,
    body: BellBody,
    insets: PaddingValues,
    back: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
) {
    val field = loggedField(body)
    LoggedPoster(
        body,
        session.stageFigure(LocalWeightUnit.current),
        insets,
        said = movedLine(session),
        pile = session.pile(LocalCoach.current, of = session.sets.size),
        beside = back == null,
        bar = {
            back?.let { BackAction(it, Modifier.offset(x = -Spacing.space12), tint = field.ink) }
            Spacer(Modifier.weight(1f))
            actions()
        },
    ) {
        StageCaption(session.title, field.ink, Modifier.fillMaxWidth(), session.stageUnit())
        Spacer(Modifier.height(Spacing.space4))
        JoinedText(
            stringResource(Res.string.common_joined, state.date, state.time),
            style = BellcrushTheme.type.label,
            color = field.ink,
        )
        val program = state.program
        val day = session.day
        if (program != null && day != null) {
            Text(
                stringResource(Res.string.history_program_day, programName(program), day),
                style = BellcrushTheme.type.label,
                color = field.ink,
            )
        }
    }
}

/** A session of swings then goblet squats, a set every two minutes, for the preview. */
private val previewSets = List(6) { index ->
    val exercise = if (index < 4) BuiltInExercise.TwoHandSwing else BuiltInExercise.GobletSquat
    SetLog.of(index + 1L, exercise, kg = if (index < 4) 24.0 else 16.0, reps = 10, side = null, index * 120_000L)
}

@PreviewFormFactors
@Composable
private fun LiftDetailScreenPreview() {
    val session = LiftSession(
        "s",
        startedAtEpochMillis = 0,
        finishedAtEpochMillis = 1_500_000,
        title = "Swings and squats",
        sets = previewSets,
        effort = PerceivedEffort.Hard,
        note = "Swings felt snappy. Squats slow out of the hole.",
        averageBpm = 132,
        peakBpm = 164,
    )
    BellcrushTheme {
        LiftDetailScreen(
            LiftDetailUiState(session, "Saturday, Nov 14", "7:42 AM", newRecords(emptyList(), session)),
            onDelete = {},
            onBack = {},
        )
    }
}
