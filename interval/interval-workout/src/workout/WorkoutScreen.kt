package dev.justinsmith.bellcrush.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.justinsmith.bellcrush.platform.AskToShowNotifications
import dev.justinsmith.bellcrush.platform.HeartRate
import dev.justinsmith.bellcrush.platform.KeepScreenOn
import dev.justinsmith.bellcrush.platform.LiveHeartRateState
import dev.justinsmith.bellcrush.platform.Recovery
import dev.justinsmith.bellcrush.platform.Sharer
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.Phase
import dev.justinsmith.bellcrush.timer.Preset
import dev.justinsmith.bellcrush.timer.WeekStanding
import dev.justinsmith.bellcrush.timer.WorkoutEngine
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.MoveDetail
import dev.justinsmith.bellcrush.ui.OnField
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StatusBarOver
import dev.justinsmith.bellcrush.ui.bell.WordsBeside
import dev.justinsmith.bellcrush.ui.bell.rememberNight
import dev.justinsmith.bellcrush.ui.bell.stageLight
import dev.justinsmith.bellcrush.ui.of
import dev.justinsmith.bellcrush.ui.windowIsLandscape
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.workout_pause
import dev.justinsmith.bellcrush.workout.resources.workout_resume
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.floor

/**
 * Resolves the screen's ViewModel, scoped to its back-stack entry, and binds it to [WorkoutScreen]. [id] is
 * the route's, by which the ViewModel knows its own saved progress from an older workout's.
 */
@Composable
fun WorkoutRoute(id: Long, onExit: () -> Unit, modifier: Modifier = Modifier, flow: String? = null) {
    val sharer = koinInject<Sharer>()
    val viewModel = koinViewModel<WorkoutViewModel> { parametersOf(id, flow) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Apart from the state: it moves every tick, and only the ground reads it, where it is drawn.
    val progress = viewModel.progress.collectAsStateWithLifecycle()
    if (state.running && state.keepScreenOn) KeepScreenOn()
    if (!state.isDone) AskToShowNotifications()
    val exit by rememberUpdatedState(onExit)
    LaunchedEffect(state.leaving) { if (state.leaving) exit() }
    // The summary's heart rate, each time it comes into view without one: a watch may sync after the workout ends.
    LifecycleStartEffect(state.isDone, state.heartRate == null) {
        if (state.isDone && state.heartRate == null) viewModel.readHeartRate()
        onStopOrDispose {}
    }
    WorkoutScreen(
        state = state,
        progress = remember(progress) { { progress.value } },
        onTogglePause = viewModel::togglePause,
        onSkip = viewModel::skip,
        onBack = viewModel::back,
        onAddTime = viewModel::addTime,
        onFinishRound = viewModel::roundDone,
        onUndoRound = viewModel::undoRound,
        onToggleHeart = viewModel::toggleHeartTrace,
        onRestart = viewModel::restart,
        onEndEarly = viewModel::endEarly,
        onSavePreset = viewModel::saveAsPreset,
        onExit = onExit,
        modifier = modifier,
        onShare = sharer::shareText,
        onSharePicture = { sharer.shareImage(SHARED_PICTURE, it) },
        reflection = SummaryReflection(
            viewModel::setEffort,
            viewModel::setNote,
            viewModel::describeForHealth,
            viewModel::countSnatches,
            viewModel::unlogClass,
        ),
    )
}

/**
 * The full-screen timer, with no tab bar: the bell on the time that is left. Work is its paint from wall to wall and
 * everything between is the dark, so the phase reads from across a room; tapping the stage pauses or resumes. A
 * wider-than-tall window has the words and the controls beside the stage.
 *
 * End, which shows once paused, or the system back gesture, pauses and asks first; backing out resumes it, or leaves
 * it paused if it was paused already. A workout that ends, early or not, turns into its summary.
 *
 * With a keyboard (desktop, a Chromebook, a tablet's keyboard cover): Space or Enter pauses and
 * resumes, the arrow keys go back and skip, and Escape ends, the same as the End button. In a time cap, Enter is a
 * round done and Backspace takes it back.
 *
 * [progress], how far through its interval the workout is, and the phase colour are providers read where they
 * are drawn: the one moves every tick and the other every frame of a crossfade, and neither recomposes the screen.
 */
@Composable
fun WorkoutScreen(
    state: WorkoutUiState,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    onAddTime: () -> Unit,
    onRestart: () -> Unit,
    onEndEarly: () -> Unit,
    onSavePreset: (Preset) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    progress: () -> Float = { 0f },
    onShare: (String) -> Unit = {},
    reflection: SummaryReflection = SummaryReflection(),
    onSharePicture: suspend (ByteArray) -> Unit = {},
    onFinishRound: () -> Unit = {},
    onUndoRound: () -> Unit = {},
    onToggleHeart: () -> Unit = {},
) {
    var confirmingEnd by rememberSaveable { mutableStateOf(false) }
    // Whether End paused the workout to ask, so backing out resumes only what it paused: one paused already stays so.
    var pausedToAsk by rememberSaveable { mutableStateOf(false) }
    // A flow's move read on its page while the workout runs on.
    var readingMove by rememberSaveable { mutableStateOf(false) }
    val requestEnd = {
        pausedToAsk = state.running
        if (state.running) onTogglePause()
        confirmingEnd = true
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !state.isDone,
        onBackCompleted = requestEnd,
    )
    val focus = remember { FocusRequester() }
    var rootFocused by remember { mutableStateOf(false) }
    // Key events only reach Compose through a focused node; take focus back after the dialog closes or summary arrives.
    LaunchedEffect(confirmingEnd, state.isDone) { if (!confirmingEnd) focus.requestFocus() }
    // Built afresh each time, since requestEnd reads this composition's state.
    val actions = rememberWorkoutActions(
        WorkoutActions(
            onTogglePause,
            onSkip,
            onBack,
            onAddTime,
            onEnd = requestEnd,
            onOpenMove = { readingMove = true },
            onFinishRound = onFinishRound,
            onUndoRound = onUndoRound,
            onToggleHeart = onToggleHeart,
        ),
    )
    val floor = remember { StageFloor() }
    // Sideways by the window: the workout fills it, so nothing need measure to know.
    val landscape = windowIsLandscape()
    Box(
        modifier
            .fillMaxSize()
            .background(BellcrushTheme.workout.ground)
            .focusRequester(focus)
            .onFocusChanged { rootFocused = it.isFocused }
            .focusable()
            .workoutKeys(enabled = !confirmingEnd, state, rootFocused, actions, onExit),
    ) {
        if (state.isDone) {
            SummaryLayout(state, landscape, onRestart, onSavePreset, onExit, onShare, reflection, onSharePicture, floor)
        } else {
            RunningWorkout(state, progress, landscape, actions, floor)
        }
    }
    if (confirmingEnd && !state.isDone) {
        EndDialog(
            state,
            pausedToAsk,
            onEnd = {
                confirmingEnd = false
                if (state.hasProgress) onEndEarly() else onExit()
            },
            onDismiss = {
                confirmingEnd = false
                if (pausedToAsk && state.paused) onTogglePause()
            },
        )
    }
    if (readingMove && !state.isDone) MoveReading(state, onClose = { readingMove = false })
}

/**
 * The workout as it runs: on the stage, with the user's bell standing on the time, and under its floor what the bell
 * says, or a flow's move and the figure doing it.
 */
@Composable
private fun RunningWorkout(
    state: WorkoutUiState,
    progress: () -> Float,
    landscape: Boolean,
    actions: WorkoutActions,
    floor: StageFloor,
) {
    val field = state.field
    StatusBarOver(field)
    val night = rememberNight(state.scene)
    Spacer(Modifier.fillMaxSize().stageLight(state.bell, night))
    OnField(field) {
        if (landscape) {
            WordsBeside { SidewaysStage(state, field, progress, night, actions, floor) }
        } else {
            StagedWorkout(state, field, progress, night, actions, floor)
        }
    }
}

/** The page of the flow's move held or coming, a sheet over the running workout; nothing once the flow is over. */
@Composable
private fun MoveReading(state: WorkoutUiState, onClose: () -> Unit) {
    val flow = state.flow ?: return
    val step = flow.step ?: return
    BellcrushSheet(title = step.move.name, onDismiss = onClose) { hide ->
        MoveDetail(step.move, number = step.number, of = flow.of, onBack = hide)
    }
}

/** What the workout runs on: the bell's own colour with the lights up, night with them down ([StageLight]). */
internal val WorkoutUiState.field: Field get() = scene.light.field

/**
 * Space or Enter pauses and resumes, the arrow keys go back and skip (only while the root workout surface
 * itself holds focus, so Tab/arrow navigation across controls stays intact), and Escape ends or exits. In a time
 * cap Enter is a round done and Backspace takes it back.
 */
private fun Modifier.workoutKeys(
    enabled: Boolean,
    state: WorkoutUiState,
    rootFocused: Boolean,
    actions: WorkoutActions,
    onExit: () -> Unit,
): Modifier = onKeyEvent { event ->
    val inCap = state.cap?.live == true
    val action = when {
        state.isDone -> if (event.key == Key.Escape) onExit else null
        event.key == Key.Escape -> actions.onEnd
        !rootFocused -> null
        inCap && (event.key == Key.Enter || event.key == Key.NumPadEnter) -> actions.onFinishRound
        inCap && event.key == Key.Backspace -> actions.onUndoRound
        event.key == Key.Spacebar || event.key == Key.Enter || event.key == Key.NumPadEnter -> actions.onTogglePause
        event.key == Key.DirectionLeft -> actions.onBack
        event.key == Key.DirectionRight -> actions.onSkip
        else -> null
    }
    if (!enabled || event.type != KeyEventType.KeyDown || action == null) return@onKeyEvent false
    action()
    true
}

/**
 * Upright: the stage from the top of the screen down to its floor, nothing over it; under the floor what the bell says
 * and where the workout stands, and Back, Pause and Skip at the thumb.
 */
@Composable
private fun StagedWorkout(
    state: WorkoutUiState,
    field: Field,
    progress: () -> Float,
    night: () -> Float,
    actions: WorkoutActions,
    floor: StageFloor,
) {
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val sides = Modifier.padding(horizontal = Spacing.space16)
    val asides: @Composable RowScope.() -> Unit = { Asides(state, actions) }
    Column(Modifier.fillMaxSize().padding(bottom = safe.calculateBottomPadding() + Spacing.space12)) {
        Column(Modifier.weight(1f).tapToPause(state, actions.onTogglePause)) {
            WorkoutStage(
                state,
                progress,
                night,
                head = safe.calculateTopPadding() + Spacing.space8,
                Modifier.weight(1f).fillMaxWidth(),
                actions,
                floor,
            )
            val words = sides.padding(vertical = Spacing.space12).fillMaxWidth()
            state.flow?.let { FlowWords(state, it, actions.onOpenMove, asides, words) }
                ?: StageWords(state, asides, words)
        }
        Column(sides, verticalArrangement = Arrangement.spacedBy(Spacing.space12)) {
            WorkoutHeart(state, actions.onToggleHeart)
            state.cap?.let {
                CapTally(it)
                RoundDoneButton(state, field, actions.onFinishRound, Modifier.fillMaxWidth())
            }
            BottomControls(state, field, actions)
        }
    }
}

/**
 * What is seldom wanted and never by accident: End, once the workout is paused, and ten seconds more, then and
 * whenever there is no work to do. Neither is ever over the stage.
 */
@Composable
private fun Asides(state: WorkoutUiState, actions: WorkoutActions) {
    if (state.paused) EndPill(actions.onEnd)
    val waits = state.paused || state.phase != Phase.Work
    if (state.takesTime && waits) {
        AddTimePill(actions.onAddTime)
    }
}

/** A time cap runs as it was set, so it has no time to add. */
internal val WorkoutUiState.takesTime: Boolean get() = cap?.live != true

/** Sideways: the stage takes the height there is, and the words and every control stand beside it. */
@Composable
private fun SidewaysStage(
    state: WorkoutUiState,
    field: Field,
    progress: () -> Float,
    night: () -> Float,
    actions: WorkoutActions,
    floor: StageFloor,
) {
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        WorkoutStage(
            state,
            progress,
            night,
            head = Spacing.space8,
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(bottom = safe.calculateBottomPadding() + Spacing.space16)
                .tapToPause(state, actions.onTogglePause),
            actions,
            floor,
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(top = safe.calculateTopPadding(), bottom = safe.calculateBottomPadding())
                .padding(Spacing.space12),
            verticalArrangement = Arrangement.spacedBy(Spacing.space8),
        ) {
            val asides: @Composable RowScope.() -> Unit = { Asides(state, actions) }
            val words = Modifier.weight(1f).fillMaxWidth().tapToPause(state, actions.onTogglePause)
            state.flow?.let { FlowWords(state, it, actions.onOpenMove, asides, words, filling = true) }
                ?: StageWords(state, asides, words)
            WorkoutHeart(state, actions.onToggleHeart)
            state.cap?.let {
                CapTally(it)
                RoundDoneButton(state, field, actions.onFinishRound, Modifier.fillMaxWidth())
            }
            BottomControls(state, field, actions)
        }
    }
}

/** The stage and its words pause or resume on tap, with no ripple: the lights and the toggle haptic answer. */
@Composable
private fun Modifier.tapToPause(state: WorkoutUiState, onTogglePause: () -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    return clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        enabled = !state.isDone,
        onClickLabel = stringResource(if (state.running) Res.string.workout_pause else Res.string.workout_resume),
        onClick = {
            haptics.performHapticFeedback(
                if (state.running) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn,
            )
            onTogglePause()
        },
    )
}

@Composable
internal fun WorkoutPreview(state: WorkoutUiState, progress: Float = 0f) {
    BellcrushTheme {
        WorkoutScreen(
            state = state,
            progress = { progress },
            onTogglePause = {},
            onSkip = {},
            onBack = {},
            onAddTime = {},
            onRestart = {},
            onEndEarly = {},
            onSavePreset = {},
            onExit = {},
        )
    }
}

internal val previewWork = WorkoutEngine.tick(
    WorkoutEngine.advance(WorkoutEngine.start(IntervalConfig()).state).state,
    PREVIEW_INTO_WORK_MILLIS,
).state

@PreviewFormFactors
@Composable
private fun WorkoutScreenPreview() {
    WorkoutPreview(previewWork.toUiState(running = true), previewWork.progress)
}

@PreviewFormFactors
@Composable
private fun WorkoutScreenHeartRatePreview() {
    WorkoutPreview(
        previewWork.toUiState(running = true).copy(liveHeartRate = LiveHeartRateState.Reading(bpm = 158)),
        previewWork.progress,
    )
}

/** How far into its first work interval the preview shows the workout, so its number is part crushed. */
private const val PREVIEW_INTO_WORK_MILLIS = 12_000L

@PreviewFormFactors
@Composable
private fun WorkoutScreenSummaryPreview() {
    val done = generateSequence(WorkoutEngine.start(IntervalConfig()).state) { WorkoutEngine.advance(it).state }
        .first { it.isDone }
    WorkoutPreview(
        done.toUiState(running = false, elapsedSeconds = done.config.totalSeconds)
            .copy(bellKg = 24.0, week = WeekStanding(count = 3, goal = 4, streak = 2)),
    )
}

@PreviewFormFactors
@Composable
private fun WorkoutScreenSummaryHeartPreview() {
    val done = generateSequence(WorkoutEngine.start(IntervalConfig()).state) { WorkoutEngine.advance(it).state }
        .first { it.isDone }
    val samples = listOf(96, 118, 142, 157, 163, 149, 131, 152, 166, 171, 154, 136, 158, 168, 150, 128)
    WorkoutPreview(
        done.toUiState(running = false, elapsedSeconds = done.config.totalSeconds).copy(
            heartRate = HeartRate(averageBpm = samples.average().toInt(), peakBpm = samples.max()),
            heartRateSamples = samples,
            recovery = previewRecovery,
            heartLoad = PREVIEW_HEART_LOAD,
        ),
    )
}

/** A watch's heart rate over the preview's workout, falling a little less after each work. */
private val previewRecovery = Recovery(drops = listOf(24, 21, 19), seconds = 60)

private const val PREVIEW_HEART_LOAD = 42

/** The name a summary shared as a picture goes by. */
private const val SHARED_PICTURE = "workout.png"
