package dev.justinsmith.interval.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.interval.model.PerceivedEffort
import dev.justinsmith.interval.model.SnatchCount
import dev.justinsmith.interval.platform.HeartRate
import dev.justinsmith.interval.platform.Recovery
import dev.justinsmith.interval.platform.heartLoad
import dev.justinsmith.interval.platform.heartRateZone
import dev.justinsmith.interval.presets.PresetDraft
import dev.justinsmith.interval.presets.PresetEditorHost
import dev.justinsmith.interval.presets.rememberPresetDraft
import dev.justinsmith.interval.timer.Preset
import dev.justinsmith.interval.timer.formatCount
import dev.justinsmith.interval.ui.AccentButton
import dev.justinsmith.interval.ui.Arrival
import dev.justinsmith.interval.ui.HeartReading
import dev.justinsmith.interval.ui.HowWasIt
import dev.justinsmith.interval.ui.IntervalTheme
import dev.justinsmith.interval.ui.JoinedText
import dev.justinsmith.interval.ui.LinkRow
import dev.justinsmith.interval.ui.LocalRestingHeartRate
import dev.justinsmith.interval.ui.Motion
import dev.justinsmith.interval.ui.PosterScroll
import dev.justinsmith.interval.ui.ScaledHeartRateChart
import dev.justinsmith.interval.ui.SecondaryButton
import dev.justinsmith.interval.ui.Sizes
import dev.justinsmith.interval.ui.Spacing
import dev.justinsmith.interval.ui.StatusBarOver
import dev.justinsmith.interval.ui.ZoneBreakdown
import dev.justinsmith.interval.ui.bell.StageShare
import dev.justinsmith.interval.ui.bell.WordsBeside
import dev.justinsmith.interval.ui.bell.afterLights
import dev.justinsmith.interval.ui.bell.litUntilDark
import dev.justinsmith.interval.ui.bell.rememberFinishLights
import dev.justinsmith.interval.ui.countUp
import dev.justinsmith.interval.ui.effortWord
import dev.justinsmith.interval.ui.fadeWhenMoreBelow
import dev.justinsmith.interval.ui.isLargeText
import dev.justinsmith.interval.ui.presetNameOrCustom
import dev.justinsmith.interval.ui.rememberEntrance
import dev.justinsmith.interval.ui.risingEnter
import dev.justinsmith.interval.ui.seam
import dev.justinsmith.interval.ui.tile
import dev.justinsmith.interval.ui.windowDpSize
import dev.justinsmith.interval.ui.workoutDescription
import dev.justinsmith.interval.workout.resources.Res
import dev.justinsmith.interval.workout.resources.common_joined
import dev.justinsmith.interval.workout.resources.summary_how_was_it
import dev.justinsmith.interval.workout.resources.summary_note_placeholder
import dev.justinsmith.interval.workout.resources.workout_close
import dev.justinsmith.interval.workout.resources.workout_heart_average_peak
import dev.justinsmith.interval.workout.resources.workout_heart_load
import dev.justinsmith.interval.workout.resources.workout_heart_recovery
import dev.justinsmith.interval.workout.resources.workout_repeat
import dev.justinsmith.interval.workout.resources.workout_save_preset
import dev.justinsmith.interval.workout.resources.workout_share
import dev.justinsmith.interval.workout.resources.workout_stat_calories
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/**
 * What the workout came to, on its poster ([FinishStage]), over what there is to say of it, tile by tile, and what next
 * at the foot: Share, Repeat and Close. Save as preset shows only for a shape no preset has. The stage is as
 * the workout left it ([floor]) and moves up into its place; the tiles come after it, in order.
 */
@Composable
internal fun SummaryLayout(
    state: WorkoutUiState,
    landscape: Boolean,
    onRepeat: () -> Unit,
    onSavePreset: (Preset) -> Unit,
    onExit: () -> Unit,
    onShare: (String) -> Unit,
    reflection: SummaryReflection,
    onSharePicture: suspend (ByteArray) -> Unit = {},
    floor: StageFloor? = null,
) {
    var draft by rememberPresetDraft()
    var sharing by rememberSaveable { mutableStateOf(false) }
    val healthNotes = healthNotes(state)
    // Synchronous, and the notes change with each letter of the note typed: no coroutine to start and cancel.
    SideEffect(healthNotes) { reflection.onDescribeForHealth(healthNotes) }
    val shareText = workoutShareText(state)
    val entrance = rememberEntrance()
    val actions = FinishActions(
        onShare = { sharing = true },
        onRepeat = onRepeat,
        onExit = onExit,
        onSave = { draft = PresetDraft.saveCurrent(state.config) },
    )
    Box(Modifier.fillMaxSize().background(IntervalTheme.palette.background)) {
        if (landscape) {
            SidewaysFinish(state, entrance, reflection, actions, floor)
        } else {
            UprightFinish(state, entrance, reflection, actions, floor)
        }
    }
    PresetEditorHost(
        draft = draft,
        onDraftChange = { draft = it },
        prepSeconds = state.config.prepSeconds,
        presets = state.presets,
        onSave = { _, preset -> onSavePreset(preset) },
    )
    if (sharing) SummaryShareSheet(state, shareText, onShare, onSharePicture) { sharing = false }
}

private const val STAGE_OF_SIDE = 0.62f

/** What there is to do on the summary. */
private class FinishActions(
    val onShare: () -> Unit,
    val onRepeat: () -> Unit,
    val onExit: () -> Unit,
    val onSave: () -> Unit,
)

/** Upright: the area behind the status bar, the tiles under it edge to edge, the way out at the foot. */
@Composable
private fun UprightFinish(
    state: WorkoutUiState,
    entrance: MutableTransitionState<Boolean>,
    reflection: SummaryReflection,
    actions: FinishActions,
    floor: StageFloor?,
) {
    val bars = WindowInsets.safeDrawing
    val lights = rememberFinishLights()
    val after = Modifier.afterLights(state.bell, lights)
    Column(Modifier.fillMaxSize().litUntilDark(state.bell, lights)) {
        val pinned = !isLargeText()
        PosterScroll(
            state.finishField,
            poster = {
                val insets = bars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).asPaddingValues()
                FinishStage(state, insets, windowDpSize().height * StageShare.FINISH, lights, floor = floor)
            },
            Modifier.weight(1f),
        ) {
            Column(after.windowInsetsPadding(bars.only(WindowInsetsSides.Horizontal))) {
                FinishTiles(state, entrance, reflection, actions.onSave)
                if (!pinned) ShareAndRepeat(actions, Modifier.padding(Spacing.space16))
            }
        }
        FinishFoot(
            actions,
            after
                .windowInsetsPadding(bars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(Spacing.space16),
            all = pinned,
        )
    }
}

/** Sideways: the area down the left, the tiles scrolling on the right over the way out, all of it lit until dark. */
@Composable
private fun SidewaysFinish(
    state: WorkoutUiState,
    entrance: MutableTransitionState<Boolean>,
    reflection: SummaryReflection,
    actions: FinishActions,
    floor: StageFloor?,
) {
    val bars = WindowInsets.safeDrawing
    val lights = rememberFinishLights()
    StatusBarOver(state.finishField)
    Row(Modifier.fillMaxSize().litUntilDark(state.bell, lights)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            val insets = bars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start).asPaddingValues()
            val tall = maxHeight
            Column(
                Modifier
                    .fillMaxSize()
                    .background(state.finishField.fill)
                    .litUntilDark(state.bell, lights)
                    .verticalScroll(rememberScrollState()),
            ) {
                WordsBeside { FinishStage(state, insets, tall * STAGE_OF_SIDE, lights, floor = floor) }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().afterLights(state.bell, lights).windowInsetsPadding(
                bars.only(WindowInsetsSides.Vertical + WindowInsetsSides.End),
            ),
        ) {
            val scroll = rememberScrollState()
            Column(Modifier.weight(1f).fadeWhenMoreBelow(scroll).verticalScroll(scroll)) {
                FinishTiles(state, entrance, reflection, actions.onSave)
            }
            FinishFoot(actions, Modifier.padding(Spacing.space16))
        }
    }
}

/** Close, and beside it with [all] Share and Repeat; with large text those scroll with the rest. */
@Composable
private fun FinishFoot(actions: FinishActions, modifier: Modifier = Modifier, all: Boolean = true) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        if (all) ShareAndRepeat(actions, Modifier.weight(2f))
        AccentButton(stringResource(Res.string.workout_close), actions.onExit, Modifier.weight(1f), paired = true)
    }
}

@Composable
private fun ShareAndRepeat(actions: FinishActions, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        SecondaryButton(stringResource(Res.string.workout_share), actions.onShare, Modifier.weight(1f), paired = true)
        SecondaryButton(stringResource(Res.string.workout_repeat), actions.onRepeat, Modifier.weight(1f), paired = true)
    }
}

/**
 * Under the area, rising in turn: the class it logged, how many snatches a set for a workout of them, "How was it?",
 * what the watch read, the calories and the way to keep a shape no preset has.
 */
@Composable
private fun FinishTiles(
    state: WorkoutUiState,
    entrance: MutableTransitionState<Boolean>,
    reflection: SummaryReflection,
    onSave: () -> Unit,
) {
    Column(Modifier.padding(top = Sizes.seam), verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
        if (state.classLogged) Arrival(entrance, CLASS_STEP) { ClassLoggedLine(reflection.onUnlogClass) }
        state.snatches?.let { ask ->
            Arrival(entrance, CLASS_STEP) { SummarySnatches(ask, state.handCare, reflection.onCountSnatches) }
        }
        Arrival(entrance, HOW_STEP) {
            HowWasIt(
                title = stringResource(Res.string.summary_how_was_it),
                efforts = PerceivedEffort.entries,
                effort = state.effort,
                effortLabel = { effortWord(it.level) },
                onEffortChange = reflection.onEffortChange,
                note = state.note,
                onNoteChange = reflection.onNoteChange,
                notePlaceholder = stringResource(Res.string.summary_note_placeholder),
                noteMaxLength = PerceivedEffort.NOTE_MAX_LENGTH,
            )
        }
        if (state.week != null) Arrival(entrance, HOW_STEP) { FinishWeek(state) }
        // Under what is asked, since the heart rate arrives late and would push it away from the thumb.
        HeartRateLine(state.heartRate, state.heartRateSamples, state.maxHeartRate, state.recovery, state.heartLoad)
        state.calories?.let { calories ->
            Arrival(entrance, CLASS_STEP) {
                Stat(formatCount(countUp(calories)), stringResource(Res.string.workout_stat_calories))
            }
        }
        if (state.canSavePreset) {
            Arrival(entrance, SAVE_STEP) {
                LinkRow(stringResource(Res.string.workout_save_preset), subtitle = null, onSave, Modifier.tile())
            }
        }
    }
}

/**
 * The workout's heart rate once read from the health store, if a watch recorded it (it arrives after the rest),
 * on the tile the live heart rate takes: the average read out as the workout's card reads it, held still, with
 * its zone, then the heart rate over the workout and its time in each zone, and under them the peak, how far
 * it fell after work and the load.
 */
@Composable
private fun HeartRateLine(
    heartRate: HeartRate?,
    samples: List<Int>?,
    maxBpm: Int,
    recovery: Recovery?,
    load: Int?,
) {
    AnimatedVisibility(heartRate != null, enter = risingEnter()) {
        val shown = heartRate ?: return@AnimatedVisibility
        Column(
            Modifier.fillMaxWidth().tile().padding(Spacing.space16),
            verticalArrangement = Arrangement.spacedBy(Spacing.space12),
        ) {
            HeartReading(
                shown.averageBpm,
                heartRateZone(shown.averageBpm, maxBpm, LocalRestingHeartRate.current),
                onWorkoutGround = false,
                beating = false,
                keepsHeight = false,
            )
            if (!samples.isNullOrEmpty()) {
                ScaledHeartRateChart(samples, maxBpm = maxBpm)
                ZoneBreakdown(samples, maxBpm = maxBpm)
            }
            val read = listOfNotNull(
                stringResource(Res.string.workout_heart_average_peak, shown.peakBpm),
                recovery?.let { stringResource(Res.string.workout_heart_recovery, it.average, it.seconds) },
                load?.let { stringResource(Res.string.workout_heart_load, it) },
            )
            JoinedText(
                read.joinToString(JOINED),
                style = IntervalTheme.type.meta,
                color = IntervalTheme.palette.textDim,
            )
        }
    }
}

/** What the summary's "How was it?" does: keeps the effort and the note, and hands on their words. */
class SummaryReflection(
    val onEffortChange: (PerceivedEffort) -> Unit = {},
    val onNoteChange: (String) -> Unit = {},
    /** The effort and note in words for the health store's note, null with neither said. */
    val onDescribeForHealth: (String?) -> Unit = {},
    /** About how many snatches a set, from "About how many snatches a set?"; null takes the count away. */
    val onCountSnatches: (SnatchCount?) -> Unit = {},
    /** Takes back the BJJ class a workout of sparring logged as it finished. */
    val onUnlogClass: () -> Unit = {},
)

/** The effort and the note as one line, "Hard · Felt strong", either alone, or null with neither. */
@Composable
internal fun healthNotes(state: WorkoutUiState): String? {
    val word = state.effort?.let { effortWord(it.level) }
    val note = state.note.trim().ifEmpty { null }
    return when {
        word != null && note != null -> stringResource(Res.string.common_joined, word, note)
        else -> word ?: note
    }
}

/** The tiles arrive in this order, each [Motion.STAGGER_MILLIS] steps after the area. */
private const val CLASS_STEP = 3
private const val HOW_STEP = 4
private const val SAVE_STEP = 5

/** A figure on a tile of its own, its name at the start of the row. */
@Composable
private fun Stat(value: String, label: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .tile()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = IntervalTheme.type.label,
            color = IntervalTheme.palette.text,
            modifier = Modifier.weight(1f),
        )
        Text(value, style = IntervalTheme.type.stat, color = IntervalTheme.palette.text)
    }
}

/** The workout's name and shape: "Tabata · 20s on · 10s off · ×8", or "Custom · …" for one no preset has. */
@Composable
internal fun shapeText(state: WorkoutUiState): String = stringResource(
    Res.string.common_joined,
    presetNameOrCustom(state.presetName),
    workoutDescription(state.config),
)

/** How the heart rate's two readings are joined on one line, as `common_joined` joins. */
private const val JOINED = " · "
