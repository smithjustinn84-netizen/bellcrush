package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.GroupLabel
import dev.justinsmith.bellcrush.ui.ModalBackHandler
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.SegmentedPicker
import dev.justinsmith.bellcrush.ui.SheetColumns
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.sheetIsSideways
import dev.justinsmith.lift.domain.CustomExercise
import dev.justinsmith.lift.domain.Exercise
import dev.justinsmith.lift.domain.Side
import dev.justinsmith.lift.domain.band
import dev.justinsmith.lift.domain.bands
import dev.justinsmith.lift.domain.weighedKg
import dev.justinsmith.lift.library.ExerciseDetailContent
import dev.justinsmith.lift.library.ExerciseDetailUiState
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.emom_fewer_minutes
import dev.justinsmith.lift.session.resources.emom_minutes
import dev.justinsmith.lift.session.resources.emom_more_minutes
import dev.justinsmith.lift.session.resources.emom_start
import dev.justinsmith.lift.session.resources.exercise_editor_new
import dev.justinsmith.lift.session.resources.log_back_to_set
import dev.justinsmith.lift.session.resources.log_change
import dev.justinsmith.lift.session.resources.log_edit_save
import dev.justinsmith.lift.session.resources.log_edit_title
import dev.justinsmith.lift.session.resources.log_fewer_reps
import dev.justinsmith.lift.session.resources.log_first_side
import dev.justinsmith.lift.session.resources.log_held
import dev.justinsmith.lift.session.resources.log_kind_emom
import dev.justinsmith.lift.session.resources.log_kind_set
import dev.justinsmith.lift.session.resources.log_less_time
import dev.justinsmith.lift.session.resources.log_more_reps
import dev.justinsmith.lift.session.resources.log_more_time
import dev.justinsmith.lift.session.resources.log_reps
import dev.justinsmith.lift.session.resources.log_reps_each_minute
import dev.justinsmith.lift.session.resources.log_side
import dev.justinsmith.lift.session.resources.log_title
import dev.justinsmith.lift.session.resources.next_how_to
import dev.justinsmith.lift.session.resources.session_log
import dev.justinsmith.lift.ui.ChoiceRow
import dev.justinsmith.lift.ui.LoadPicker
import dev.justinsmith.lift.ui.SetStepper
import dev.justinsmith.lift.ui.Stepper
import dev.justinsmith.lift.ui.cues
import dev.justinsmith.lift.ui.exerciseFacts
import dev.justinsmith.lift.ui.exerciseName
import dev.justinsmith.lift.ui.sideName
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/** What the Log sheet adds: one set now, or an EMOM of the set every minute. */
private enum class LogKind { Set, Emom }

/**
 * Pick a set or an EMOM, then what it is done with and the exercise, its load (a bell or two, weight added
 * to bodyweight, a band, or none on the mat) and its reps, or for a hold how long; for a set, the side of a
 * one-sided exercise, for an EMOM its minutes and first side. A hold is only ever a set. Then log the set, or
 * start the EMOM. A hold can also be timed here: the sheet counts it down and closes once it is logged, unless
 * it offers the other side. Closing it mid-hold drops the hold.
 */
@Composable
internal fun LogSetSheet(
    state: SessionUiState,
    clocks: () -> SessionClocks,
    actions: SessionActions,
    onDismiss: () -> Unit,
) {
    val draft = state.draft
    val editing = state.editing != null
    // Saved by name: an enum is not saveable on every platform.
    var kindName by rememberSaveable { mutableStateOf(LogKind.Set.name) }
    val kind = if (draft.held || editing) LogKind.Set else LogKind.valueOf(kindName)
    // Change swaps the sheet for the library until an exercise is picked, and the library's Add for a new
    // exercise of that name until it is saved, when the sheet comes back with it picked.
    var picking by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf<String?>(null) }
    // How to swaps the set for the exercise's page until Back to the set.
    var reading by rememberSaveable { mutableStateOf(false) }
    val onClose = {
        actions.onOpenExercise(null)
        actions.onCancelHold()
        actions.onCancelEdit()
        onDismiss()
    }
    val sideways = sheetIsSideways()
    val list = if (choosesInList(state, picking, adding, reading)) {
        exerciseChoiceList(state, actions, onPick = { picking = false }, onAdd = {
            picking = false
            adding = it
        })
    } else {
        null
    }
    BellcrushSheet(
        logSheetTitle(draft.exercise, reading, adding != null, editing),
        onDismiss = onClose,
        list = list,
        foot = if (!sideways && state.showsSet(adding, reading)) {
            { hide -> SheetAction(kind, editing, actions, hide) }
        } else {
            null
        },
    ) { hide ->
        val hold = state.hold
        // Computed: the sheet's root then hears the clocks only as a hold's second turns, not on every tick.
        val holdState = remember(clocks) { computedStateOf(structuralEqualityPolicy()) { clocks().holdState } }.value
        CloseWhenTimed(timing = hold != null, offering = state.otherSide != null, hide)
        if (hold != null && holdState != null) {
            HoldCountdown(hold, holdState, actions.onStopHold)
            return@BellcrushSheet
        }
        state.detail?.takeIf { reading }?.let { detail ->
            ExercisePage(detail, onBack = { reading = false }, actions)
            return@BellcrushSheet
        }
        adding?.let { name ->
            NewExercise(name, onSave = { adding = null })
            return@BellcrushSheet
        }
        // The set and what it is done with first, then the rest of it and the action: side by side on a phone on its
        // side.
        SheetColumns(
            sideways,
            first = {
                DraftStage(draft, actions.onDraft, emom = kind == LogKind.Emom)
                if (!draft.held && !editing) LogKindPicker(kind, onSelect = { kindName = it.name })
                // A set logged keeps its exercise: what it was done with is what it was.
                ExerciseCard(
                    draft.exercise,
                    onChange = if (editing) null else ({ picking = true }),
                    onHowTo = {
                        actions.onOpenExercise(draft.exercise.key)
                        reading = true
                    },
                )
                DraftLoad(state, actions)
            },
            second = {
                HowMuch(state, kind, actions)
                if (sideways) SheetAction(kind, editing, actions, hide)
            },
            modifier = Modifier.padding(vertical = Spacing.space8),
        )
    }
}

/**
 * Whether the Log sheet is on the set itself, not on what takes its place: a hold running, an exercise being added or
 * one's page. Its action is then pinned, in view however long the sheet is.
 */
private fun SessionUiState.showsSet(adding: String?, reading: Boolean): Boolean =
    hold == null && adding == null && !(reading && detail != null)

/**
 * The set as it stands so far: its bell (or the coach) on its reps (each minute's, for an [emom]), or for a hold on how
 * long, in steps of five seconds.
 */
@Composable
internal fun DraftStage(draft: SetDraft, onDraft: ((SetDraft) -> SetDraft) -> Unit, emom: Boolean = false) {
    if (draft.held) {
        SetStepper(
            stringResource(Res.string.log_held),
            formatClock(draft.seconds),
            draft.load,
            fewer = stringResource(Res.string.log_less_time),
            more = stringResource(Res.string.log_more_time),
            canLower = draft.seconds > SetDraft.SECONDS_STEP,
            canRaise = draft.seconds < SetDraft.MAX_SECONDS,
            onStep = { step -> onDraft { it.copy(seconds = it.seconds + step * SetDraft.SECONDS_STEP) } },
        )
    } else {
        SetStepper(
            stringResource(if (emom) Res.string.log_reps_each_minute else Res.string.log_reps),
            draft.reps.toString(),
            draft.load,
            fewer = stringResource(Res.string.log_fewer_reps),
            more = stringResource(Res.string.log_more_reps),
            canLower = draft.reps > 1,
            canRaise = draft.reps < SetDraft.MAX_REPS,
            onStep = { step -> onDraft { it.copy(reps = it.reps + step) } },
        )
    }
}

/**
 * Whether the library is the Log sheet's whole list: while it [picking] an exercise, unless one is being added
 * by name, a hold is running or the exercise's page is up ([reading]), each of which takes the sheet instead.
 */
private fun choosesInList(state: SessionUiState, picking: Boolean, adding: String?, reading: Boolean): Boolean =
    picking && state.showsSet(adding, reading)

/** The Log sheet's title: the exercise while its page is up, else what the sheet is doing. */
@Composable
private fun logSheetTitle(exercise: Exercise, reading: Boolean, adding: Boolean, editing: Boolean): String =
    if (reading) {
        exerciseName(exercise)
    } else {
        stringResource(
            when {
                adding -> Res.string.exercise_editor_new
                editing -> Res.string.log_edit_title
                else -> Res.string.log_title
            },
        )
    }

/**
 * The exercise's page in place of the set, with no Edit and no sessions to open from here, and Back to the set
 * ([onBack]), which the back gesture also does; either closes the page.
 */
@Composable
private fun ExercisePage(detail: ExerciseDetailUiState, onBack: () -> Unit, actions: SessionActions) {
    val back = {
        onBack()
        actions.onOpenExercise(null)
    }
    ModalBackHandler(back)
    Column(Modifier.padding(vertical = Spacing.space8)) {
        ExerciseDetailContent(detail, onEdit = null, onOpenSession = null)
        SecondaryButton(
            stringResource(Res.string.log_back_to_set),
            back,
            Modifier.fillMaxWidth().padding(top = Spacing.space16, bottom = Spacing.space8),
        )
    }
}

/** A set or an EMOM, while the sheet may still be either. */
@Composable
private fun LogKindPicker(kind: LogKind, onSelect: (LogKind) -> Unit, modifier: Modifier = Modifier) {
    SegmentedPicker(
        LogKind.entries,
        kind,
        label = { stringResource(if (it == LogKind.Set) Res.string.log_kind_set else Res.string.log_kind_emom) },
        onSelect = onSelect,
        modifier = modifier.padding(bottom = Spacing.space8),
    )
}

/** What else there is to a set: a hold's timing, an EMOM's minutes, the side of a one-sided lift. */
@Composable
private fun ColumnScope.HowMuch(state: SessionUiState, kind: LogKind, actions: SessionActions) {
    val draft = state.draft
    val editing = state.editing != null
    if (draft.held && !editing) TimeHold(state.otherSide, actions)
    if (kind == LogKind.Emom) EmomMinutes(draft, actions)
    if (draft.exercise.sided(draft.doubled)) SidePicker(draft, first = kind == LogKind.Emom, actions)
    if (kind == LogKind.Set) WarmUpSwitch(draft.warmUp) { actions.onDraft { it.copy(warmUp = !it.warmUp) } }
}

/** The side of a one-sided exercise: the set's, or an EMOM's [first]. */
@Composable
private fun SidePicker(draft: SetDraft, first: Boolean, actions: SessionActions) {
    GroupLabel(stringResource(if (first) Res.string.log_first_side else Res.string.log_side))
    ChoiceRow(Side.entries, draft.side, { sideName(it) }, { side -> actions.onDraft { it.copy(side = side) } })
}

/** What the sheet does last: Save set for a set logged, Log set, or Start EMOM; then it closes. */
@Composable
private fun SheetAction(kind: LogKind, editing: Boolean, actions: SessionActions, hide: () -> Unit) {
    AccentButton(
        stringResource(
            when {
                editing -> Res.string.log_edit_save
                kind == LogKind.Set -> Res.string.session_log
                else -> Res.string.emom_start
            },
        ),
        onClick = {
            when {
                editing -> actions.onSaveEdit()
                kind == LogKind.Set -> actions.onLog()
                else -> actions.onStartEmom()
            }
            hide()
        },
        modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.space8),
    )
}

/**
 * The exercise the set is of, its facts under its name, How to ([onHowTo]) for its page, and Change, with
 * [onChange], to pick another.
 */
@Composable
internal fun ExerciseCard(exercise: Exercise, onChange: (() -> Unit)?, onHowTo: (() -> Unit)? = null) {
    val palette = BellcrushTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.space12)) {
        Column {
            Text(
                exerciseName(exercise),
                style = BellcrushTheme.type.title,
                color = palette.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(exerciseFacts(exercise), style = BellcrushTheme.type.meta, color = palette.textDim)
            (exercise as? CustomExercise)?.cues?.takeIf { it.isNotBlank() }?.let { cues ->
                Text(cues, style = BellcrushTheme.type.meta, color = palette.text)
            }
        }
        if (onHowTo != null || onChange != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
                onHowTo?.let { SecondaryButton(stringResource(Res.string.next_how_to), it, Modifier.weight(1f)) }
                onChange?.let { SecondaryButton(stringResource(Res.string.log_change), it, Modifier.weight(1f)) }
            }
        }
    }
}

/** The load the set takes, from the draft: a bell or a dumbbell (or two), the bar, weight added, a band, or none. */
@Composable
private fun DraftLoad(state: SessionUiState, actions: SessionActions) {
    val draft = state.draft
    LoadPicker(
        draft.exercise,
        draft.double,
        kg = draft.load.weighedKg,
        band = draft.band,
        bells = state.bells,
        bands = state.bands,
        onKg = { kg -> kg?.let { picked -> actions.onDraft { it.withKg(picked) } } },
        onBand = { band -> band?.let { picked -> actions.onDraft { it.copy(band = picked) } } },
        onDouble = { actions.onDraft { it.copy(double = !it.double) } },
        ownsBells = state.ownsBells,
        bar = state.bar,
        dumbbells = state.dumbbells,
    )
}

/** A count from 1 to [max], large, with − and + that repeat while held. */
@Composable
private fun CountStepper(value: Int, fewer: String, more: String, max: Int, onStep: (Int) -> Unit) {
    Stepper(value.toString(), fewer, more, canLower = value > 1, canRaise = value < max, onStep = onStep)
}

/** How many minutes an EMOM started from the sheet runs. */
@Composable
private fun EmomMinutes(draft: SetDraft, actions: SessionActions) {
    GroupLabel(stringResource(Res.string.emom_minutes))
    CountStepper(
        draft.minutes,
        fewer = stringResource(Res.string.emom_fewer_minutes),
        more = stringResource(Res.string.emom_more_minutes),
        max = SetDraft.MAX_MINUTES,
        onStep = { step -> actions.onDraft { it.copy(minutes = it.minutes + step) } },
    )
}
