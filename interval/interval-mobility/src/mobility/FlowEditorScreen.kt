package dev.justinsmith.bellcrush.mobility

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.mobility.resources.Res
import dev.justinsmith.bellcrush.mobility.resources.flow_add_move
import dev.justinsmith.bellcrush.mobility.resources.flow_clash
import dev.justinsmith.bellcrush.mobility.resources.flow_copy_name
import dev.justinsmith.bellcrush.mobility.resources.flow_delete
import dev.justinsmith.bellcrush.mobility.resources.flow_deleted
import dev.justinsmith.bellcrush.mobility.resources.flow_edit_title
import dev.justinsmith.bellcrush.mobility.resources.flow_move_unnamed
import dev.justinsmith.bellcrush.mobility.resources.flow_moves
import dev.justinsmith.bellcrush.mobility.resources.flow_name
import dev.justinsmith.bellcrush.mobility.resources.flow_name_label
import dev.justinsmith.bellcrush.mobility.resources.flow_name_placeholder
import dev.justinsmith.bellcrush.mobility.resources.flow_new_title
import dev.justinsmith.bellcrush.mobility.resources.flow_no_moves
import dev.justinsmith.bellcrush.mobility.resources.flow_note
import dev.justinsmith.bellcrush.mobility.resources.flow_note_label
import dev.justinsmith.bellcrush.mobility.resources.flow_note_placeholder
import dev.justinsmith.bellcrush.mobility.resources.flow_reorder_move_cd
import dev.justinsmith.bellcrush.mobility.resources.flow_save
import dev.justinsmith.bellcrush.mobility.resources.flow_saved
import dev.justinsmith.bellcrush.mobility.resources.flow_total
import dev.justinsmith.bellcrush.mobility.resources.flow_undo
import dev.justinsmith.bellcrush.mobility.resources.flow_use
import dev.justinsmith.bellcrush.mobility.resources.flow_use_after
import dev.justinsmith.bellcrush.mobility.resources.flow_use_before
import dev.justinsmith.bellcrush.mobility.resources.mobility_move_time_sides
import dev.justinsmith.bellcrush.timer.Flow
import dev.justinsmith.bellcrush.timer.FlowDraft
import dev.justinsmith.bellcrush.timer.FlowUse
import dev.justinsmith.bellcrush.timer.Move
import dev.justinsmith.bellcrush.timer.builtInFlows
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.timer.keyed
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.ControlTile
import dev.justinsmith.bellcrush.ui.DragHandle
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.MoveNumberBadge
import dev.justinsmith.bellcrush.ui.MoveThumb
import dev.justinsmith.bellcrush.ui.NameField
import dev.justinsmith.bellcrush.ui.NoticeAction
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.ScrollPage
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.SegmentedPicker
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.longestWordWidth
import dev.justinsmith.bellcrush.ui.pressScale
import dev.justinsmith.bellcrush.ui.rememberReorderState
import dev.justinsmith.bellcrush.ui.reorderItem
import dev.justinsmith.bellcrush.ui.rep
import dev.justinsmith.bellcrush.ui.seam
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Duration.Companion.seconds

/**
 * Resolves the editor's ViewModel for the flow [id] (one of the user's), a copy of the shipped flow [copyOf], or a
 * new one, and binds it to [FlowEditorScreen]. [onDone] leaves it, saved, deleted or not.
 */
@Composable
fun FlowEditorRoute(id: Long?, copyOf: String?, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val copyName = copyOf?.let { key ->
        builtInFlows.keyed(key)?.let { stringResource(Res.string.flow_copy_name, it.name) }
    }
    val copy = copyOf?.let { key -> copyName?.let { FlowCopy(key, it) } }
    val viewModel = koinViewModel<FlowEditorViewModel>(key = "flow-$id-$copyOf") { parametersOf(id, copy) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val done by rememberUpdatedState(onDone)
    val notices = LocalNotices.current
    val saved = stringResource(Res.string.flow_saved)
    val deleted = stringResource(Res.string.flow_deleted)
    val undo = stringResource(Res.string.flow_undo)
    val actions = remember(viewModel, notices, saved, deleted, undo) {
        FlowEditorActions(
            onChange = viewModel::change,
            onSave = {
                if (viewModel.save()) {
                    notices.show(saved)
                    done()
                }
            },
            onDelete = {
                viewModel.delete()?.let { flow ->
                    notices.show(deleted, NoticeAction(undo) { viewModel.restore(flow) })
                }
                done()
            },
            onBack = { done() },
        )
    }
    FlowEditorScreen(state, actions, modifier)
}

/** What the editor's controls do. Each defaults to nothing, so a preview or test sets only its own. */
@Immutable
class FlowEditorActions(
    val onChange: ((FlowDraft) -> FlowDraft) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * A flow being built: its name, when it is for and a note, then its moves in order, each opening on a sheet to
 * change it, and Add a move, which offers the library's mat moves and holds and one typed in. Save is there once it
 * is a flow and like no other; a draft with another's moves and times says which.
 */
@Composable
fun FlowEditorScreen(state: FlowEditorUiState, actions: FlowEditorActions, modifier: Modifier = Modifier) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    val draft = state.draft
    val title = stringResource(if (state.edits) Res.string.flow_edit_title else Res.string.flow_new_title)
    ScrollPage(title, modifier, navigation = { BackAction(actions.onBack) }, foot = { Foot(state, actions) }) {
        FlowWords(draft, actions.onChange)
        TitledTile(stringResource(Res.string.flow_moves)) {
            MoveList(
                draft.moves,
                onOpen = { editing = it },
                onMove = { index, by -> actions.onChange { it.moving(index, by) } },
            )
            SecondaryButton(
                stringResource(Res.string.flow_add_move),
                { adding = true },
                Modifier.fillMaxWidth().padding(Spacing.space16),
                enabled = draft.roomForMore,
            )
        }
        if (state.edits) {
            QuietTextButton(
                stringResource(Res.string.flow_delete),
                actions.onDelete,
                Modifier.align(Alignment.CenterHorizontally).padding(top = Spacing.space12),
                destructive = true,
            )
        }
    }
    if (adding) {
        AddMoveSheet(
            onPick = { move ->
                adding = false
                actions.onChange { it.adding(move) }
                editing = draft.moves.size
            },
            onDismiss = { adding = false },
        )
    }
    editing?.let { index -> draft.moves.getOrNull(index) }?.let { move ->
        val index = checkNotNull(editing)
        MoveSheet(
            move,
            onChange = { changed -> actions.onChange { it.replacing(index, changed) } },
            onRemove = {
                editing = null
                actions.onChange { it.removing(index) }
            },
            onDismiss = { editing = null },
        )
    }
}

/** The flow's name, when it is for, and its note. */
@Composable
private fun FlowWords(draft: FlowDraft, onChange: ((FlowDraft) -> FlowDraft) -> Unit) {
    val name = rememberTextFieldState(draft.name)
    val note = rememberTextFieldState(draft.note)
    val change by rememberUpdatedState(onChange)
    LaunchedEffect(name, note) {
        snapshotFlow { name.text.toString() to note.text.toString() }.collect { (typedName, typedNote) ->
            change {
                val same = it.name == typedName && it.note == typedNote
                if (same) it else it.copy(name = typedName, note = typedNote)
            }
        }
    }
    // Each field under its name: filled in, a field with only a placeholder to say what it is says nothing.
    Column {
        ControlTile(stringResource(Res.string.flow_name), Modifier.seam()) {
            NameField(
                name,
                placeholder = stringResource(Res.string.flow_name_placeholder),
                label = stringResource(Res.string.flow_name_label),
                maxLength = Flow.NAME_MAX_LENGTH,
                capitalization = KeyboardCapitalization.Sentences,
            )
        }
        ControlTile(stringResource(Res.string.flow_use), Modifier.seam()) {
            SegmentedPicker(
                FlowUse.entries,
                draft.use,
                label = {
                    stringResource(if (it == FlowUse.Before) Res.string.flow_use_before else Res.string.flow_use_after)
                },
                onSelect = { use -> change { it.copy(use = use) } },
                check = false,
                maxLines = 2,
            )
        }
        ControlTile(stringResource(Res.string.flow_note), Modifier.seam()) {
            NameField(
                note,
                placeholder = stringResource(Res.string.flow_note_placeholder),
                label = stringResource(Res.string.flow_note_label),
                maxLength = Flow.NOTE_MAX_LENGTH,
            )
        }
    }
}

/**
 * The moves in order, each a row that opens it and, with more than one, starts with a handle that drags it to another
 * place ([onMove], a place at a time); or, with none, a line saying so.
 */
@Composable
private fun MoveList(moves: List<Move>, onOpen: (Int) -> Unit, onMove: (index: Int, by: Int) -> Unit) {
    val palette = BellcrushTheme.palette
    if (moves.isEmpty()) {
        Text(
            stringResource(Res.string.flow_no_moves),
            style = BellcrushTheme.type.meta,
            color = palette.textDim,
            modifier = Modifier.padding(horizontal = Spacing.space16),
        )
        return
    }
    val order = rememberReorderState()
    Column {
        moves.forEachIndexed { index, move ->
            Column(
                Modifier
                    .reorderItem(order, index)
                    .background(if (order.dragging == index) palette.surfaceVariant else palette.surface),
            ) {
                val name = move.name.ifBlank { stringResource(Res.string.flow_move_unnamed) }
                EditorMoveRow(
                    index + 1,
                    move,
                    onOpen = { onOpen(index) },
                    handle = if (moves.size > 1) {
                        {
                            DragHandle(
                                stringResource(Res.string.flow_reorder_move_cd, name),
                                index,
                                moves.size,
                                order,
                                onMove,
                            )
                        }
                    } else {
                        null
                    },
                )
                if (index < moves.lastIndex) RowDivider()
            }
        }
    }
}

@Composable
private fun EditorMoveRow(number: Int, move: Move, onOpen: () -> Unit, handle: (@Composable () -> Unit)?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (handle != null) Box(Modifier.padding(start = Spacing.space4)) { handle() }
        EditorMoveRowBody(
            number,
            move,
            onOpen,
            Modifier
                .weight(1f)
                .then(if (handle == null) Modifier.padding(start = Spacing.space16) else Modifier),
        )
    }
}

@Composable
private fun EditorMoveRowBody(number: Int, move: Move, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = Sizes.listRow)
            .clickable(interaction, LocalIndication.current, role = Role.Button, onClick = onOpen)
            .pressScale(interaction)
            .padding(end = Spacing.space16, top = Spacing.space12, bottom = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        MoveNumberBadge(number)
        Column(Modifier.weight(1f)) {
            val name = move.name.ifBlank { stringResource(Res.string.flow_move_unnamed) }
            // The time at the name's end, or under it with large text, where "0:40 a side" leaves a name no room.
            BesideOrUnder(
                main = {
                    Text(
                        name,
                        style = BellcrushTheme.type.label,
                        color = if (move.name.isBlank()) palette.danger else palette.text,
                    )
                },
                trailing = {
                    val time = formatClock(move.seconds)
                    Text(
                        if (move.sided) stringResource(Res.string.mobility_move_time_sides, time) else time,
                        style = BellcrushTheme.type.label,
                        color = palette.textDim,
                    )
                },
                gap = Spacing.space12,
                mainMinWidth = longestWordWidth(name, BellcrushTheme.type.label),
                under = isLargeText(),
            )
            if (move.cue.isNotBlank()) Text(move.cue, style = BellcrushTheme.type.meta, color = palette.textDim)
        }
        move.rep?.let { MoveThumb(it) }
    }
}

/** How long it runs, what it clashes with, and Save, in view under the moves however many there are. */
@Composable
private fun ColumnScope.Foot(state: FlowEditorUiState, actions: FlowEditorActions) {
    val palette = BellcrushTheme.palette
    state.clash?.let {
        Text(stringResource(Res.string.flow_clash, it.name), style = BellcrushTheme.type.meta, color = palette.danger)
    }
    state.total?.let {
        Text(
            stringResource(Res.string.flow_total, it),
            style = BellcrushTheme.type.meta,
            color = palette.textDim,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
    AccentButton(stringResource(Res.string.flow_save), actions.onSave, Modifier.fillMaxWidth(), state.canSave)
}

/** A copy of the shipped flow whose moves are Lift's exercises, so its rows have their figures. */
@PreviewFormFactors
@Composable
private fun FlowEditorScreenPreview() {
    val flow = builtInFlows.first { flow -> flow.moves.any { it.exercise != null } }
    BellcrushTheme {
        FlowEditorScreen(
            state = FlowEditorUiState(
                draft = FlowDraft.copyOf(flow, "My ${flow.name.lowercase()}"),
                total = formatClock(flow.config(prepSeconds = 10).totalSeconds),
            ),
            actions = FlowEditorActions(),
        )
    }
}
