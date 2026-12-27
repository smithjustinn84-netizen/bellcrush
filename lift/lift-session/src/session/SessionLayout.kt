package dev.justinsmith.lift.session

import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.justinsmith.bellcrush.platform.LiveHeartRateState
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.Fields
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.StatusBarOver
import dev.justinsmith.bellcrush.ui.bell.RestOnStage
import dev.justinsmith.bellcrush.ui.bell.SetStage
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.WordsBeside
import dev.justinsmith.bellcrush.ui.bell.paintedWall
import dev.justinsmith.bellcrush.ui.enterExpanding
import dev.justinsmith.bellcrush.ui.exitShrinking
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.isLandscape
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.density_start
import dev.justinsmith.lift.session.resources.hold_time_it
import dev.justinsmith.lift.session.resources.next_emom
import dev.justinsmith.lift.session.resources.session_extra_set
import dev.justinsmith.lift.session.resources.session_finish
import dev.justinsmith.lift.session.resources.session_log
import org.jetbrains.compose.resources.stringResource

/** Maximum share of window width the primary column takes on compact landscape phones. */
internal const val LANDSCAPE_PRIMARY_SHARE = 0.45f

/** The stage's share of the page's height, with a set waiting on it and with a rest's words under it. */
private const val SET_SHARE = 0.46f
private const val REST_SHARE = 0.40f

/** What large text leaves of them, so that the set still shows under it. */
private const val BESIDE_LARGE = 0.64f

/** The stage's share of the width beside its words. */
private const val STAGE_OF_SIDE = 0.5f

/**
 * Whether a session's screens (the session, its summary) are upright on a window wider than a phone, as a tablet
 * held upright is: they keep one column, the width of the Timer's choices rather than a phone's. Two columns
 * there left the fixed one mostly empty between its numbers and its buttons.
 */
internal val BoxWithConstraintsScope.isWideUpright: Boolean
    get() = !isLandscape && maxWidth >= Sizes.setupColumnLandscape + Sizes.listColumn

/** The session screen's parts, which [SessionLayout] lays out in one column or two. */
internal class SessionParts(
    /** The set to do; null only while there is nothing to show. */
    val board: SetBoard?,
    /** The rest counting down after the last one; null while none does. */
    val rest: SessionRest?,
    /** How many sets are logged, by which the bell finds something else to say. */
    val logged: Int,
    /** Whether the bell going through the reps is felt. */
    val beats: Boolean,
    /** What a tap on the bell does, putting it down: logs the set; null where that takes more than a tap. */
    val onPutDown: (() -> Unit)?,
    /**
     * The title bar, on the stage's [Field]: with the session's [numbers] in it beside the stage, and only its two
     * actions over it, either side of the bell's handle.
     */
    val bar: @Composable (on: Field, numbers: Boolean) -> Unit,
    /** The session's numbers, where the bar hasn't the room. */
    val tiles: @Composable (form: TilesForm) -> Unit,
    /** What goes with that set: how it is done, and what is offered in its place. */
    val beside: @Composable ColumnScope.() -> Unit,
    /** The day's plan, and what is done. */
    val plan: @Composable ColumnScope.() -> Unit,
    /** Finish and Log set. */
    val foot: @Composable () -> Unit,
)

/**
 * Upright, one column that scrolls: the stage from the very top of the window, its bell standing on the reps to do or
 * asleep on the rest that is left; its words; the session's numbers; then what goes with the set and what is done; and
 * Log set under it all. On its side the stage has half the window to itself, and its words, the rest and
 * Log set stand beside it.
 */
@Composable
internal fun SessionLayout(parts: SessionParts, modifier: Modifier = Modifier) {
    val night = animateFloatAsState(
        if (parts.rest != null) 1f else 0f,
        tween(Motion.STATE_MILLIS, easing = StandardEasing),
        label = "night",
    )
    val low = remember(night) { { night.value } }
    BoxWithConstraints(
        modifier.fillMaxSize().background(BellcrushTheme.palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (isLandscape) SessionOnItsSide(parts, low) else UprightSession(parts, low, maxHeight, wide = isWideUpright)
    }
}

/** What the stage and the bar over it stand on now: the bell's own paint, or the dark while a rest runs. */
private val SessionParts.field: Field?
    get() = board?.let { (if (rest != null) StageLight.night(it.bell) else StageLight.day(it.bell)).field }

/** [SessionLayout] on its side: the stage, and everything else. */
@Composable
private fun SessionOnItsSide(parts: SessionParts, night: () -> Float) {
    val insets = WindowInsets.safeDrawing
    Row(Modifier.fillMaxSize()) {
        parts.board?.let { board ->
            BoxWithConstraints(Modifier.fillMaxWidth(STAGE_OF_SIDE).fillMaxHeight()) {
                val floor = maxHeight - Spacing.space24
                Box(Modifier.fillMaxSize().paintedWall(board.bell, night, floor)) {
                    val head = insets.asPaddingValues().calculateTopPadding()
                    WordsBeside { SessionStage(board, parts, night, head, Modifier.fillMaxWidth().height(floor)) }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Sizes.seam),
            ) {
                val edges = insets.only(WindowInsetsSides.End + WindowInsetsSides.Top)
                val field = parts.field
                Column(Modifier.then(if (field == null) Modifier else Modifier.background(field.fill))) {
                    Box(Modifier.windowInsetsPadding(edges)) { parts.bar(field ?: Fields.iron, true) }
                    Column(Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.End))) { StageWords(parts) }
                }
                Column(
                    Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.End)),
                    verticalArrangement = Arrangement.spacedBy(Sizes.seam),
                ) {
                    if (isLargeText()) parts.tiles(TilesForm.Rows)
                    parts.beside(this)
                    parts.plan(this)
                }
            }
            Box(Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.End + WindowInsetsSides.Bottom))) {
                parts.foot()
            }
        }
    }
}

/** A rest's words, opening over the set's as it starts and closing as it ends. */
@Composable
private fun ColumnScope.StageWords(parts: SessionParts) {
    val board = parts.board ?: return
    CapturedAnimatedVisibility(parts.rest != null, enter = enterExpanding(), exit = exitShrinking()) {
        parts.rest?.let {
            RestWords(it, board.bell, parts.logged - 1, Modifier.background(StageLight.night(board.bell).field.fill))
        }
    }
    SetWords(board, Modifier.paintedWall(board.bell, { 0f }, 0.dp))
}

/** [SessionLayout] upright, [wide] on a tablet, in a window [tall]. */
@Composable
private fun UprightSession(parts: SessionParts, night: () -> Float, tall: Dp, wide: Boolean) {
    val large = isLargeText()
    val insets = WindowInsets.safeDrawing
    val scroll = rememberScrollState()
    parts.field?.let { StatusBarOver(it) }
    Column(Modifier.widthIn(max = if (wide) Sizes.contentWide else Sizes.content).fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            Column(
                Modifier
                    .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal))
                    .verticalScroll(scroll)
                    .padding(bottom = Spacing.space16),
                verticalArrangement = Arrangement.spacedBy(Sizes.seam),
            ) {
                parts.board?.let { board ->
                    val room by animateDpAsState(
                        tall * (if (parts.rest != null) REST_SHARE else SET_SHARE) * if (large) BESIDE_LARGE else 1f,
                        tween(Motion.STATE_MILLIS, easing = StandardEasing),
                        label = "stage",
                    )
                    Column {
                        SessionStage(
                            board,
                            parts,
                            night,
                            head = insets.asPaddingValues().calculateTopPadding() + Spacing.space24,
                            Modifier.paintedWall(board.bell, night, room).fillMaxWidth().height(room),
                        )
                        StageWords(parts)
                    }
                }
                parts.tiles(if (large && !wide) TilesForm.Rows else TilesForm.Row)
                parts.beside(this)
                parts.plan(this)
            }
            BarOver(parts, scrolled = { scroll.value > 0 })
        }
        Box(Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))) {
            parts.foot()
        }
    }
}

/** The bar, clear on the wall while the page is at its top, on a ground of the same once anything goes under it. */
@Composable
private fun BarOver(parts: SessionParts, scrolled: () -> Boolean) {
    val field = parts.field ?: Field(BellcrushTheme.palette.background)
    val under by remember(scrolled) { derivedStateOf(scrolled) }
    val ground = animateFloatAsState(if (under) 1f else 0f, tween(Motion.CONTENT_MILLIS), label = "bar")
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    Box(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(field.fill, alpha = ground.value) }
            .windowInsetsPadding(insets),
    ) { parts.bar(field, false) }
}

/** The bell on what there is to do, the time or the reps as words for whoever can't see them. A tap puts it down. */
@Composable
private fun SessionStage(
    board: SetBoard,
    parts: SessionParts,
    night: () -> Float,
    head: Dp,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val rest = parts.rest
    val left by rememberUpdatedState(rest?.left)
    val seconds = rest?.state?.seconds
    val counting = remember(seconds) { seconds?.let { RestOnStage(it) { (left?.invoke() ?: 0f) * it } } }
    val putDown by rememberUpdatedState(parts.onPutDown)
    Box(modifier.pointerInput(Unit) { detectTapGestures { putDown?.invoke() } }) {
        SetStage(
            board.onStage,
            counting,
            night,
            head,
            onCrush = { if (parts.beats) haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
            Modifier.fillMaxSize(),
        )
        val words = rest?.let { formatClock(it.state.secondsLeft) } ?: board.count?.count
        words?.let {
            Spacer(
                Modifier.fillMaxSize().clearAndSetSemantics {
                    text = AnnotatedString(it)
                    if (rest == null) liveRegion = LiveRegionMode.Polite
                },
            )
        }
    }
}

/**
 * The live heart rate and the max its zone is from, as the [clocks] give them: computed, so of their ticks only a
 * change in what the sensor reads reaches whoever shows it.
 */
@Composable
internal fun rememberLiveHeart(clocks: () -> SessionClocks): Pair<LiveHeartRateState, Int> {
    val heart by remember(clocks) { computedStateOf(structuralEqualityPolicy()) { clocks().heart } }
    return heart
}

/** The session's foot: the round a test's cap cut short, over the buttons ([SessionButtons]). */
@Composable
internal fun SessionFoot(
    state: SessionUiState,
    actions: SessionActions,
    onFinish: () -> Unit,
    onOpenSheet: () -> Unit,
    onTimeHold: (() -> Unit)? = null,
) {
    Column {
        state.partRoundOf?.let { round ->
            PartRound(
                round,
                actions.onLogPartRound,
                Modifier.padding(start = Spacing.space16, end = Spacing.space16, top = Spacing.space8),
            )
        }
        SessionButtons(state, actions, onFinish, onOpenSheet, onTimeHold)
    }
}

/**
 * Finish beside Log set, or the clock of what has one: Start EMOM when an EMOM block is up next, Start the clock when a
 * density block is, Time it for a hold ([onTimeHold]). Once a program day's sets are done, Extra set beside Finish in
 * the accent.
 */
@Composable
private fun SessionButtons(
    state: SessionUiState,
    actions: SessionActions,
    onFinish: () -> Unit,
    onOpenSheet: () -> Unit,
    onTimeHold: (() -> Unit)?,
) {
    val next = state.upNext
    BoxWithConstraints(Modifier.padding(Spacing.space16)) {
        // The quiet button takes a third, or its word's width if that is more (large text), so it never breaks
        // inside its word ("Finis / h"); the accent one the rest.
        val quiet = Modifier.widthIn(min = (maxWidth - Spacing.space8) / QUIET_SHARE)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
            if (state.dayDone) {
                SecondaryButton(stringResource(Res.string.session_extra_set), onOpenSheet, quiet)
                AccentButton(stringResource(Res.string.session_finish), onFinish, Modifier.weight(1f))
            } else {
                SecondaryButton(stringResource(Res.string.session_finish), onFinish, quiet)
                val emom = next?.emomMinutes != null
                val density = next?.densityMinutes != null
                AccentButton(
                    stringResource(
                        when {
                            emom -> Res.string.next_emom
                            density -> Res.string.density_start
                            onTimeHold != null -> Res.string.hold_time_it
                            else -> Res.string.session_log
                        },
                    ),
                    onClick = when {
                        emom || density -> actions.onStartPlannedClock
                        onTimeHold != null -> onTimeHold
                        next != null -> actions.onLogNext
                        else -> actions.onLog
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** The quiet button's share of the foot's row at an ordinary size: a third. */
private const val QUIET_SHARE = 3
