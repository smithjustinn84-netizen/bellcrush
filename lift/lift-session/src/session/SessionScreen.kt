package dev.justinsmith.lift.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.platform.AskToShowNotifications
import dev.justinsmith.bellcrush.platform.KeepScreenOn
import dev.justinsmith.bellcrush.platform.LiveHeartRateState
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Celebration
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.HeartBeatBadge
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.LinkRow
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.NoticeAction
import dev.justinsmith.bellcrush.ui.Notices
import dev.justinsmith.bellcrush.ui.OnField
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.Radius
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TitleBar
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.lift.domain.Block
import dev.justinsmith.lift.domain.BlockKind
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.Exercise
import dev.justinsmith.lift.domain.ExerciseFilters
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.Program
import dev.justinsmith.lift.domain.ProgramDay
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.domain.RestState
import dev.justinsmith.lift.domain.SetLog
import dev.justinsmith.lift.domain.SupersetRest
import dev.justinsmith.lift.domain.nextSet
import dev.justinsmith.lift.domain.planRows
import dev.justinsmith.lift.library.ExerciseDetailSheet
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.next_program_day
import dev.justinsmith.lift.session.resources.next_program_day_hint
import dev.justinsmith.lift.session.resources.notice_record
import dev.justinsmith.lift.session.resources.session_add_cd
import dev.justinsmith.lift.session.resources.session_leave_cd
import dev.justinsmith.lift.session.resources.session_title
import dev.justinsmith.lift.session.resources.session_undo
import dev.justinsmith.lift.ui.field
import dev.justinsmith.lift.ui.setLine
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** What the session screen's controls do. */
data class SessionActions(
    val onDraft: ((SetDraft) -> SetDraft) -> Unit = {},
    val onFilters: ((ExerciseFilters) -> ExerciseFilters) -> Unit = {},
    // The Log sheet is off to add an exercise of the user's: once it is saved, the sheet has it picked.
    val onAddExercise: () -> Unit = {},
    val onLog: () -> Unit = {},
    val onLogNext: () -> Unit = {},
    /** The Log sheet opening: on a program day it starts on the set up next. */
    val onOpenLog: () -> Unit = {},
    /** The next set's load a step lighter (−1) or heavier (+1), for the rest of its block today. */
    val onStepLoad: (Int) -> Unit = {},
    /** The next set's reps, or a hold's seconds, a step fewer (−1) or more (+1), for that set alone. */
    val onStepCount: (Int) -> Unit = {},
    /** The sheet's draft a step lighter (−1) or heavier (+1): the Next set card's load in a free session. */
    val onStepDraftLoad: (Int) -> Unit = {},
    /** An exercise's page, by its key, opened; null closes it. */
    val onOpenExercise: (String?) -> Unit = {},
    /** The plan's next block started on its clock: an EMOM or a density block. */
    val onStartPlannedClock: () -> Unit = {},
    /** The EMOM the plan's next set opens logged as done, every minute's set, without its clock. */
    val onLogPlannedEmom: () -> Unit = {},
    val onTimePlannedHold: () -> Unit = {},
    val onStartEmom: () -> Unit = {},
    /** Times the sheet's hold; Stop logs the seconds held, Cancel drops it. */
    val onTimeHold: () -> Unit = {},
    val onStopHold: () -> Unit = {},
    val onCancelHold: () -> Unit = {},
    val onRemoveSet: (Long) -> Unit = {},
    val onRestoreSet: (SetLog) -> Unit = {},
    /** A set logged opened on the sheet to change, then saved or left as it was. */
    val onEditSet: (Long) -> Unit = {},
    val onSaveEdit: () -> Unit = {},
    val onCancelEdit: () -> Unit = {},
    /** Today's plan: block [Int] changed, given another exercise, skipped, or brought back. */
    val onChangeBlock: (Int, (Block) -> Block) -> Unit = { _, _ -> },
    val onSwapBlock: (Int, Exercise) -> Unit = { _, _ -> },
    val onSkipBlock: (Int) -> Unit = {},
    val onUnskipBlock: (Int) -> Unit = {},
    /** Today's plan: block [Int] paired with the one after it, resting by [SupersetRest]; null undoes the pair. */
    val onPairBlock: (Int, SupersetRest?) -> Unit = { _, _ -> },
    /** Today's plan: the block after block [Int]'s superset joined to it. */
    val onJoinBlock: (Int) -> Unit = {},
    /** Today's plan: block [Int]'s superset taking [Int] seconds between its blocks; null for none. */
    val onSwitchRest: (Int, Int?) -> Unit = { _, _ -> },
    /** The rest a step shorter (−1) or longer (+1), and every one after; or skipped. */
    val onStepRest: (Int) -> Unit = {},
    /** Takes the easier day offered on a taxed one. */
    val onUseEasier: () -> Unit = {},
    /** A free session made day [Int] (from 0) of [Program]: see [TodayPlanEditor.pickDay]. */
    val onPickDay: (Program, Int) -> Unit = { _, _ -> },
    val onSkipRest: () -> Unit = {},
    /** Adds the reps of the round a test's cap cut short. */
    val onLogPartRound: (Int) -> Unit = {},
    val onFinish: () -> Unit = {},
    /** Leaves the session for later, its sets kept. */
    val onLeave: () -> Unit = {},
    val onDiscard: () -> Unit = {},
)

/**
 * The session in progress: its time and weight moved, what is next and what is done, + in the title bar for the
 * Log sheet (another set or an EMOM), and Log set or Finish at the foot. [clocks] are read only where drawn.
 */
@Composable
fun SessionScreen(
    state: SessionUiState,
    clocks: () -> SessionClocks,
    actions: SessionActions,
    modifier: Modifier = Modifier,
) {
    var logging by rememberSaveable { mutableStateOf(false) }
    // ×, and Finish with nothing logged, since there is nothing to save: the same ask as Back.
    var leaving by rememberSaveable { mutableStateOf(false) }
    // Finish with sets of the program's day still to do.
    var finishingEarly by rememberSaveable { mutableStateOf(false) }
    // The exercise's page open over the session, from Up next or the Next set card.
    var reading by rememberSaveable { mutableStateOf(false) }
    // The library open over a free session, to pick the next set's lift.
    var picking by rememberSaveable { mutableStateOf(false) }
    // The programs open over a free session, to take a day of one.
    var pickingDay by rememberSaveable { mutableStateOf(false) }
    // The block of today's plan open to change, -1 for none: a plain number saves on every platform.
    var changing by rememberSaveable { mutableIntStateOf(-1) }
    KeepScreenOn()
    // The rest's notification off screen needs the platform's leave, asked as the first rest starts.
    if (state.asksToShowNotifications) AskToShowNotifications()
    val notices = LocalNotices.current
    // The record set whose moment is on, for the next lift's figure to mark; null between moments.
    var celebrating by remember { mutableStateOf<Long?>(null) }
    AnnounceRecord(state, notices, onCelebrate = { celebrating = it })
    val openSheet = {
        actions.onOpenLog()
        logging = true
    }
    val sets = setActions(actions, notices, onEdit = { logging = true })
    val opening = actions.copy(
        onOpenExercise = {
            actions.onOpenExercise(it)
            reading = true
        },
    )
    val timeHold = state.timingHold(actions, onSheet = { logging = true })
    val rest = remember(clocks) { RestReading(clocks) }
    val resting = rest.now != null
    val parts = SessionParts(
        // Not the set being changed on the sheet: the draft is that one until it is saved or left.
        board = heldWhile(
            state.editing != null,
            if (state.free) draftBoard(state, opening) else upNextBoard(state, opening),
        ),
        rest = rest.now?.let {
            SessionRest(it, rest.heart, { 1f - rest.gone() }, actions.onStepRest, actions.onSkipRest)
        },
        logged = state.session?.sets.orEmpty().size,
        onPutDown = (timeHold ?: state.logging(actions)).takeUnless { resting },
        bar = { on, numbers ->
            SessionBar(state, clocks, on, numbers, resting, onLeave = { leaving = true }, onAdd = openSheet)
        },
        tiles = { form -> SessionTiles(state, clocks, form, resting) },
        // A record has two beats of its own, which nothing else may be felt in.
        beats = state.latestRecord.let { it == null || it.id != state.session?.sets?.lastOrNull()?.id },
        beside = {
            SessionHeart(clocks)
            SetTiles(
                state = state,
                actions = opening,
                onPick = { picking = true },
                onPickDay = { pickingDay = true },
                onChange = { changing = it },
                celebrating = celebrating,
            )
        },
        plan = {
            if (!state.free && state.plan.isNotEmpty()) TodaysPlan(state, onOpen = { changing = it })
            LoggedSets(state.session?.sets.orEmpty(), state.recordSetIds, sets, state.ladderTopIds, state.supersetMarks)
        },
        foot = {
            SessionFoot(
                state,
                actions,
                onFinish = {
                    state.finishing({ leaving = true }, early = { finishingEarly = true }, done = actions.onFinish)
                },
                onOpenSheet = openSheet,
                onTimeHold = timeHold,
            )
        },
    )
    SessionLayout(parts, modifier)
    if (logging) LogSetSheet(state, clocks, actions, onDismiss = { logging = false })
    if (reading) ExercisePageSheet(state, actions, onDismiss = { reading = false })
    if (picking) ExercisePickerSheet(state, actions, onDismiss = { picking = false })
    if (pickingDay) ProgramDaySheet(state, onPick = actions.onPickDay, onDismiss = { pickingDay = false })
    PlanChanges(state, actions, changing, onChanging = { changing = it })
    SessionAsks(state, actions, leaving, finishingEarly) {
        leaving = false
        finishingEarly = false
    }
}

/**
 * The rest as the page shows it. What it says ([now]) changes once a second, and only while one runs; how much of it
 * is [gone] moves every tick, and is read where the ground behind it is drawn.
 */
@Stable
private class RestReading(clocks: () -> SessionClocks) {
    val now by computedStateOf(structuralEqualityPolicy()) { clocks().rest?.copy(progress = 0f) }
    val heart by computedStateOf(structuralEqualityPolicy()) { clocks().restHeart }
    val gone: () -> Float = heldShare { clocks().rest?.progress }
}

/** What a logged set does: comes off, offered back for a few seconds, or opens on the Log sheet to change. */
@Composable
private fun setActions(actions: SessionActions, notices: Notices, onEdit: () -> Unit): SetActions {
    val undo = stringResource(Res.string.session_undo)
    return SetActions(
        onRemove = { set, removedText ->
            actions.onRemoveSet(set.id)
            notices.show(removedText, NoticeAction(undo) { actions.onRestoreSet(set) })
        },
        onEdit = {
            actions.onEditSet(it.id)
            onEdit()
        },
    )
}

/**
 * × to leave and + for the Log sheet, on the stage's [field], either side of the session's [numbers] where the bar has
 * the room for them; with large text it has the title instead. The live heart rate stands beside + while a sensor is in
 * use, but for a rest, which says it itself with what it means for the next set. Each is on a slab of the field, since
 * the bell throws its shadow behind them.
 */
@Composable
private fun SessionBar(
    state: SessionUiState,
    clocks: () -> SessionClocks,
    field: Field,
    numbers: Boolean,
    resting: Boolean,
    onLeave: () -> Unit,
    onAdd: () -> Unit,
) {
    val (live, max) = rememberLiveHeart(clocks)
    val title = stringResource(Res.string.session_title)
    val leave = @Composable {
        IconAction(
            BellcrushIcons.Close,
            stringResource(Res.string.session_leave_cd),
            onLeave,
            tint = field.ink,
            ground = field.slab,
        )
    }
    val actions = @Composable {
        if (!resting) {
            OnField(field) {
                HeartBeatBadge(
                    live,
                    Modifier
                        .background(field.slab, RoundedCornerShape(Radius.control))
                        .padding(horizontal = Spacing.space8, vertical = Spacing.space4),
                    maxBpm = max,
                )
            }
        }
        IconAction(
            BellcrushIcons.Add,
            stringResource(Res.string.session_add_cd),
            onAdd,
            tint = field.ink,
            ground = field.slab,
        )
    }
    if (numbers && isLargeText()) {
        TitleBar(title, navigation = leave, actions = { actions() }, ink = field.ink)
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.titleBar)
            .padding(horizontal = Spacing.space4)
            .semantics { paneTitle = title },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leave()
        if (numbers) {
            SessionNumbers(
                state,
                clocks,
                field,
                Modifier.weight(1f).padding(horizontal = Spacing.space8),
                resting = resting,
                beating = live is LiveHeartRateState.Reading,
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        actions()
    }
}

/** What Finish does: with no set logged it only leaves, with some still to do it asks, else it is [done]. */
private fun SessionUiState.finishing(leave: () -> Unit, early: () -> Unit, done: () -> Unit) = when {
    session?.sets.isNullOrEmpty() -> leave()
    setsToGo != null -> early()
    else -> done()
}

/** What goes with the set on the board: how it is done, what is offered in its place, a day of a program to do. */
@Composable
private fun ColumnScope.SetTiles(
    state: SessionUiState,
    actions: SessionActions,
    onPick: () -> Unit,
    onPickDay: () -> Unit,
    onChange: (Int) -> Unit,
    celebrating: Long?,
) {
    if (state.free && state.editing == null) {
        DraftTiles(
            state.draft,
            actions,
            onChange = onPick,
            celebrating = celebrating,
        )
        // A day of any program, to do as this session instead of composing each set: offered until the first is logged.
        if (state.session?.sets.isNullOrEmpty()) {
            ListCard {
                LinkRow(
                    stringResource(Res.string.next_program_day),
                    stringResource(Res.string.next_program_day_hint),
                    onClick = onPickDay,
                )
            }
        }
    } else if (!state.free) {
        state.easier?.let { EasierCard(it, actions.onUseEasier) }
        UpNextTiles(
            state,
            actions,
            onChange = onChange,
            celebrating = celebrating,
        )
    }
}

/**
 * What starts the clock of a hold on the stage, [onSheet] being where it is timed; null where it is no hold, or there
 * is none to do.
 */
private fun SessionUiState.timingHold(actions: SessionActions, onSheet: () -> Unit): (() -> Unit)? {
    val next = upNext
    val start = when {
        dayDone || partRoundOf != null || editing != null -> null
        next != null -> actions.onTimePlannedHold.takeIf { next.set.held }
        else -> actions.onTimeHold.takeIf { draft.held }
    }
    return start?.let {
        {
            it()
            onSheet()
        }
    }
}

/** What logs the set on the stage as it stands; null where it opens a clock instead, or the day is done. */
private fun SessionUiState.logging(actions: SessionActions): (() -> Unit)? {
    val next = upNext
    return when {
        dayDone || partRoundOf != null || editing != null -> null
        next == null -> actions.onLog
        next.countSteps -> actions.onLogNext
        else -> null
    }
}

/** [now], but while [held] what it was before. */
@Composable
private fun <T> heldWhile(held: Boolean, now: T): T {
    val kept = remember { Kept(now) }
    if (!held) kept.value = now
    return kept.value
}

private class Kept<T>(var value: T)

/**
 * The page of the exercise up next, over the session: no Edit, as its sets and today's plan hold it as it is,
 * and no past session to open from here.
 */
@Composable
private fun ExercisePageSheet(state: SessionUiState, actions: SessionActions, onDismiss: () -> Unit) {
    val detail = state.detail ?: return
    ExerciseDetailSheet(
        detail,
        onOpenSession = null,
        onDismiss = {
            onDismiss()
            actions.onOpenExercise(null)
        },
        editable = false,
    )
}

/**
 * A set logged while the screen is up that beat a record is announced once, under the thumb (two beats,
 * [Motion.RECORD_BEAT_GAP_MILLIS] apart, which no other moment has), in a notice, and by the next lift's figure
 * ([onCelebrate] takes the set's id with the first beat and null once the figure's gesture is over, so a card that
 * comes in on the moment joins it and one that comes in later does not); a record already standing when the
 * screen opened (a session resumed) is not.
 */
@Composable
private fun AnnounceRecord(state: SessionUiState, notices: Notices, onCelebrate: (Long?) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val latest = state.latestRecord
    val recordText = latest?.let { stringResource(Res.string.notice_record, setLine(it)) }
    val seenAtOpen = remember { latest?.id }
    val celebrate by rememberUpdatedState(onCelebrate)
    LaunchedEffect(latest?.id) {
        if (latest != null && latest.id != seenAtOpen && recordText != null) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            notices.show(recordText)
            celebrate(latest.id)
            delay(Motion.RECORD_BEAT_GAP_MILLIS)
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            delay(Celebration.MILLIS.toLong())
            celebrate(null)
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
private fun SessionScreenPreview() {
    val state = SessionUiState(
        session = LiftSession("s", startedAtEpochMillis = 0, finishedAtEpochMillis = null, "Swings", previewSets),
        ownsBells = true,
        bells = listOf(16.0, 24.0),
        draft = SetDraft(exercise = BuiltInExercise.GobletSquat, bellKg = 16.0),
        free = true,
        draftLastTime = previewSets.last(),
    )
    val clocks = SessionClocks(elapsed = "14:32", sinceLast = "0:38", rest = RestState(90, 52, 0.42f))
    BellcrushTheme {
        SessionScreen(state, { clocks }, SessionActions())
    }
}

@PreviewFormFactors
@Composable
private fun SessionScreenHeartPreview() {
    val state = SessionUiState(
        session = LiftSession("s", startedAtEpochMillis = 0, finishedAtEpochMillis = null, "Swings", previewSets),
        ownsBells = true,
        bells = listOf(16.0, 24.0),
        draft = SetDraft(exercise = BuiltInExercise.GobletSquat, bellKg = 16.0),
        free = true,
        draftLastTime = previewSets.last(),
    )
    val clocks = SessionClocks(
        elapsed = "14:32",
        sinceLast = "0:38",
        rest = RestState(90, 52, 0.42f),
        liveHeartRate = LiveHeartRateState.Reading(bpm = 138),
        liveSamples = listOf(88, 96, 121, 148, 156, 139, 118, 104, 126, 151, 159, 142, 121, 108, 129, 154, 161, 138),
    )
    BellcrushTheme {
        SessionScreen(state, { clocks }, SessionActions())
    }
}

@PreviewFormFactors
@Composable
private fun SessionScreenSupersetPreview() {
    // A triset taking a short rest between lifts: Up next says the round and the switch.
    fun Block.inTriset() = copy(superset = SupersetRest.Shared, supersetSize = 3, switchRest = 15)
    val squat = Block(BuiltInExercise.GobletSquat, rounds = 3, reps = 10).inTriset()
    val row = Block(BuiltInExercise.Row, rounds = 3, reps = 10).inTriset()
    val plank = Block(BuiltInExercise.Plank, rounds = 3, reps = 30).inTriset()
    val day =
        ProgramDay(
            Program(ProgramKey.Custom("p"), listOf(listOf(squat, row, plank)), 3, 4, "Squat and row"),
            1,
            1,
            listOf(squat, row, plank),
        )
    val next = day.nextSet(emptyList())!!
    val state = SessionUiState(
        session = LiftSession(
            "s",
            startedAtEpochMillis = 0,
            finishedAtEpochMillis = null,
            "Squat and row",
            emptyList(),
        ),
        ownsBells = true,
        upNext = UpNext(
            next.set,
            Load.Bell(16.0),
            next.number,
            next.total,
            null,
            superset = next.superset,
            straightOn = next.straightOn,
            toPartner = next.toPartner,
            switchRest = next.switchRest,
            round = next.round,
            rounds = next.rounds,
        ),
        programDay = day,
        plan = day.planRows(emptyList()),
    )
    BellcrushTheme {
        SessionScreen(state, { SessionClocks(elapsed = "0:12") }, SessionActions())
    }
}

@PreviewFormFactors
@Composable
private fun SessionScreenEmomPreview() {
    // A day opening on an EMOM: Start EMOM at the foot, and on the card its sets logged as done without the clock.
    val swings = Block(BuiltInExercise.TwoHandSwing, rounds = 10, reps = 10, kind = BlockKind.Emom)
    val day = ProgramDay(Program(ProgramKey.Custom("p"), listOf(listOf(swings)), 3, 4, "Swings"), 1, 1, listOf(swings))
    val next = day.nextSet(emptyList())!!
    val state = SessionUiState(
        session = LiftSession("s", startedAtEpochMillis = 0, finishedAtEpochMillis = null, "Swings", emptyList()),
        ownsBells = true,
        upNext = UpNext(next.set, Load.Bell(24.0), next.number, next.total, next.emomMinutes),
        programDay = day,
        plan = day.planRows(emptyList()),
    )
    BellcrushTheme {
        SessionScreen(state, { SessionClocks(elapsed = "11:02") }, SessionActions())
    }
}

/** The sheet over a free session: an exercise, its bell and its reps. */
@PreviewFormFactors
@Composable
private fun LogSetSheetPreview() {
    val state = SessionUiState(
        session = LiftSession("s", startedAtEpochMillis = 0, finishedAtEpochMillis = null, "Swings", emptyList()),
        ownsBells = true,
        bells = listOf(16.0, 24.0),
        draft = SetDraft(exercise = BuiltInExercise.GobletSquat, bellKg = 16.0),
        free = true,
    )
    BellcrushTheme {
        // A page for it to open over.
        Spacer(Modifier.fillMaxSize())
        LogSetSheet(state, { SessionClocks(elapsed = "14:32") }, SessionActions(), onDismiss = {})
    }
}
