package dev.justinsmith.bellcrush.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.home.resources.Res
import dev.justinsmith.bellcrush.home.resources.timer_add_block
import dev.justinsmith.bellcrush.home.resources.timer_make_cap
import dev.justinsmith.bellcrush.home.resources.timer_make_intervals
import dev.justinsmith.bellcrush.presets.EditorMode
import dev.justinsmith.bellcrush.presets.PresetDraft
import dev.justinsmith.bellcrush.presets.PresetEditorHost
import dev.justinsmith.bellcrush.presets.rememberPresetDraft
import dev.justinsmith.bellcrush.timer.Activity
import dev.justinsmith.bellcrush.timer.ConfigField
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.Preset
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.timer.valueOf
import dev.justinsmith.bellcrush.timer.withBlockAdded
import dev.justinsmith.bellcrush.ui.ActivitySheet
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.LARGE_FONT_SCALE
import dev.justinsmith.bellcrush.ui.LadderField
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.SheetField
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.ValueSheet
import dev.justinsmith.bellcrush.ui.bell.BellSpot
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.tallBy
import dev.justinsmith.bellcrush.ui.bell.wideBy
import dev.justinsmith.bellcrush.ui.isLandscape
import dev.justinsmith.bellcrush.ui.isLargeText
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Resolves the page's ViewModel, scoped to its back-stack entry, and binds it to [TimerScreen]. */
@Composable
fun TimerRoute(
    onStart: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val viewModel = koinViewModel<TimerViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    TimerScreen(
        state = state,
        onStep = viewModel::step,
        onSet = viewModel::set,
        onSavePreset = viewModel::savePreset,
        onStart = onStart,
        onOpenSettings = onOpenSettings,
        onSetActivity = viewModel::setActivity,
        onApplyConfig = viewModel::applyConfig,
        onCapChange = viewModel::setCapped,
        modifier = modifier,
        onBack = onBack,
    )
}

/**
 * The Timer: the session total, then Work, Rest and Rounds as three tall rows, each with its own − and +
 * (hold to run), the sets, the warm-up and the cool-down as a row of chips under them, and Start within thumb
 * reach. Tapping a value opens its edit sheet for the quick picks, and for what changes it:
 * the ladder on the work's, the rest between sets on the sets'. A page pushed from the presets, it has a Back
 * ([onBack]) and keeps inside the safe area itself.
 */
@Composable
fun TimerScreen(
    state: TimerUiState,
    onStep: (ConfigField, Int) -> Unit,
    onSet: (ConfigField, Int) -> Unit,
    onSavePreset: (Preset) -> Unit,
    onStart: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onSetActivity: (Activity) -> Unit = {},
    onApplyConfig: (IntervalConfig) -> Unit = {},
    onBack: (() -> Unit)? = null,
    onCapChange: (Boolean) -> Unit = {},
) {
    var choosingActivity by rememberSaveable { mutableStateOf(false) }
    val onEditActivity = { choosingActivity = true }
    // Saved by name: an enum is not saveable on every platform.
    var editingName by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = editingName?.let(ConfigField::valueOf)
    val onEdit = { field: ConfigField -> editingName = field.name }
    var draft by rememberPresetDraft()
    val onSave = { draft = PresetDraft.saveCurrent(state.config) }
    val onEditBlocks = { draft = PresetDraft.timer(state.config) }
    BoxWithConstraints(modifier.fillMaxSize().background(BellcrushTheme.palette.background)) {
        if (isLandscape) {
            // Sideways: the total and Start on the left, the three rows on the right.
            Row(Modifier.fillMaxSize().safeDrawingPadding(), horizontalArrangement = Arrangement.Center) {
                Column(Modifier.width(Sizes.setupColumnLandscape).fillMaxHeight()) {
                    TimerTitleBar(state.canSavePreset, onSave, onOpenSettings, onBack)
                    Total(state, onEditActivity, Modifier.padding(horizontal = Spacing.space16))
                    CoachOnStart(Modifier.weight(1f).fillMaxWidth())
                    StartRow(onStart, Modifier.padding(horizontal = Spacing.space16).padding(bottom = Spacing.space16))
                }
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = Sizes.contentWide)
                        .fillMaxHeight()
                        .padding(top = Spacing.space16, bottom = Spacing.space16, end = Spacing.space16),
                ) {
                    if (state.config.isSequence) {
                        SequenceRows(state.config, onEditBlocks, onEdit)
                    } else {
                        StepperRows(state.config, onStep, onEdit)
                    }
                }
            }
        } else {
            // Upright: one column, as wide as a tablet's.
            // Larger text needs more height for the same rows: below it they would be squeezed, so they scroll.
            val fontScale = LocalDensity.current.fontScale
            val expandRows =
                maxHeight >= COMPACT_PORTRAIT_HEIGHT * fontScale.coerceAtLeast(1f) && fontScale <= LARGE_FONT_SCALE
            val column = Modifier.align(Alignment.TopCenter).safeDrawingPadding().widthIn(max = Sizes.contentWide)
            Box(column.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    TimerTitleBar(state.canSavePreset, onSave, onOpenSettings, onBack)
                    TimerBody(state, expandRows, onStep, onEdit, onEditActivity, onEditBlocks, Modifier.weight(1f))
                    StartRow(
                        onStart,
                        Modifier.padding(Spacing.space16),
                    )
                }
            }
        }
    }
    editing?.let { field ->
        val addBlock = { draft = PresetDraft.timer(state.config.withBlockAdded()).also { editingName = null } }
        val setCap = { capped: Boolean -> onCapChange(capped).also { editingName = null } }
        TimerValueSheet(field, state, onStep, onSet, addBlock, onDismiss = { editingName = null }, onCapChange = setCap)
    }
    if (choosingActivity) {
        ActivitySheet(
            selected = state.config.activity,
            onSelect = onSetActivity,
            onDismiss = { choosingActivity = false },
        )
    }
    PresetEditorHost(
        draft = draft,
        onDraftChange = { draft = it },
        prepSeconds = state.config.prepSeconds,
        presets = state.presets,
        // The Timer's own workout, shaped in the editor, goes back on the Timer.
        onSave = { opened, preset ->
            if (opened.mode == EditorMode.Timer) onApplyConfig(preset.config) else onSavePreset(preset)
        },
    )
}

/**
 * [field]'s edit sheet, with what changes that value under its quick picks rather than on the Timer: the ladder
 * on the work's, and the rest between sets on the sets' once there is more than one, and the way to a sequence,
 * Add a block, which opens the editor with a second through [onAddBlock].
 */
@Composable
private fun TimerValueSheet(
    field: ConfigField,
    state: TimerUiState,
    onStep: (ConfigField, Int) -> Unit,
    onSet: (ConfigField, Int) -> Unit,
    onAddBlock: () -> Unit,
    onDismiss: () -> Unit,
    onCapChange: (Boolean) -> Unit = {},
) {
    val config = state.config
    ValueSheet(
        field = field,
        value = config.valueOf(field),
        total = state.total,
        onStep = { onStep(field, it) },
        onPick = { onSet(field, it) },
        onDismiss = onDismiss,
    ) {
        when {
            field == ConfigField.Work -> Column {
                LadderField(config, onStep = { onStep(ConfigField.WorkStep, it) })
                CapSwitch(capped = false, onCapChange)
            }

            field == ConfigField.Rounds -> CapSwitch(capped = false, onCapChange)

            field == ConfigField.Cap -> CapSwitch(capped = true, onCapChange)

            field == ConfigField.Sets -> Column {
                if (config.sets > 1) {
                    SheetField(ConfigField.SetRest, config.setRestSeconds, onStep = { onStep(ConfigField.SetRest, it) })
                }
                QuietTextButton(
                    stringResource(Res.string.timer_add_block),
                    onClick = onAddBlock,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

/** The way between the two kinds of workout, on the sheets of what each has: a time cap, or work and rest again. */
@Composable
private fun CapSwitch(capped: Boolean, onCapChange: (Boolean) -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        QuietTextButton(
            stringResource(if (capped) Res.string.timer_make_intervals else Res.string.timer_make_cap),
            onClick = { onCapChange(!capped) },
        )
    }
}

@Composable
private fun TimerBody(
    state: TimerUiState,
    expandRows: Boolean,
    onStep: (ConfigField, Int) -> Unit,
    onEdit: (ConfigField) -> Unit,
    onEditActivity: () -> Unit,
    onEditBlocks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = if (expandRows) Modifier else Modifier.verticalScroll(rememberScrollState())
    Column(modifier.then(scroll)) {
        TotalUnderCoach(state, onEditActivity)
        val rowModifier = if (expandRows) Modifier.weight(1f) else Modifier
        Column(rowModifier) {
            if (state.config.isSequence) {
                SequenceRows(state.config, onEditBlocks, onEdit, fillHeight = expandRows)
            } else {
                StepperRows(state.config, onStep, onEdit, fillHeight = expandRows)
            }
        }
    }
}

/** Sideways, the coach standing on Start, as big as the room under the total; nothing where there is little. */
@Composable
private fun CoachOnStart(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.BottomCenter) {
        val coach = LocalCoach.current
        val least = IntervalSizes.timerCoach
        // As tall as the room: how tall the least one stands says how much bigger that is.
        val hand = minOf(least * (maxHeight / coach.tallBy(least)), IntervalSizes.timerCoachMost)
        if (hand >= least) {
            BellSpot(coach, true, hand, Modifier.size(coach.wideBy(hand), coach.tallBy(hand)))
        }
    }
}

/** The total, and beside it the coach, standing on what comes under it: the work, which is as tall as it is long. */
@Composable
private fun TotalUnderCoach(state: TimerUiState, onEditActivity: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.space16), verticalAlignment = Alignment.Bottom) {
        Total(state, onEditActivity, Modifier.weight(1f).padding(bottom = Spacing.space12))
        // Large text takes the room; the coach says nothing the page doesn't.
        if (!isLargeText()) {
            val coach = LocalCoach.current
            val hand = IntervalSizes.timerCoach
            BellSpot(coach, true, hand, Modifier.size(coach.wideBy(hand), coach.tallBy(hand)))
        }
    }
}

@Composable
private fun TimerPreview() {
    val config = IntervalConfig(prepSeconds = 10, workSeconds = 20, restSeconds = 10, rounds = 8)
    BellcrushTheme {
        TimerScreen(
            state = TimerUiState(
                config = config,
                total = formatClock(config.totalSeconds),
                presetName = "Tabata",
            ),
            onStep = { _, _ -> },
            onSet = { _, _ -> },
            onSavePreset = {},
            onStart = {},
            onOpenSettings = {},
            onBack = {},
        )
    }
}

@PreviewFormFactors
@Composable
private fun TimerScreenPreview() {
    TimerPreview()
}

/**
 * Below this portrait height (at a font scale of 1, grown with a larger one) or above [LARGE_FONT_SCALE], the
 * upper fields scroll above a pinned Start row. It is the height the three rows need to share for each to hold
 * its name over its value at the smallest size (80 dp a row), with the row of chips and all that is fixed round
 * them; shorter, and sharing would clip the values.
 */
private val COMPACT_PORTRAIT_HEIGHT = 730.dp
