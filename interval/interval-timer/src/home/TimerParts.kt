package dev.justinsmith.bellcrush.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import dev.justinsmith.bellcrush.home.resources.Res
import dev.justinsmith.bellcrush.home.resources.activity_choose_cd
import dev.justinsmith.bellcrush.home.resources.activity_title
import dev.justinsmith.bellcrush.home.resources.common_calories_estimate
import dev.justinsmith.bellcrush.home.resources.common_joined
import dev.justinsmith.bellcrush.home.resources.common_prep_line
import dev.justinsmith.bellcrush.home.resources.timer_block
import dev.justinsmith.bellcrush.home.resources.timer_block_rest
import dev.justinsmith.bellcrush.home.resources.timer_edit_blocks
import dev.justinsmith.bellcrush.home.resources.timer_save_as_preset_cd
import dev.justinsmith.bellcrush.home.resources.timer_title
import dev.justinsmith.bellcrush.home.resources.timer_total
import dev.justinsmith.bellcrush.timer.Activity
import dev.justinsmith.bellcrush.timer.ConfigField
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.timer.valueOf
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BookendRow
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.FieldStepButton
import dev.justinsmith.bellcrush.ui.Fields
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.RollingText
import dev.justinsmith.bellcrush.ui.SettingsAction
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StartButton
import dev.justinsmith.bellcrush.ui.TitleBar
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import dev.justinsmith.bellcrush.ui.bell.PressedFigures
import dev.justinsmith.bellcrush.ui.bell.pressedWidth
import dev.justinsmith.bellcrush.ui.bell.stageFigures
import dev.justinsmith.bellcrush.ui.blockDescription
import dev.justinsmith.bellcrush.ui.displayText
import dev.justinsmith.bellcrush.ui.editRes
import dev.justinsmith.bellcrush.ui.enterExpanding
import dev.justinsmith.bellcrush.ui.exitShrinking
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.labelRes
import dev.justinsmith.bellcrush.ui.ladderNote
import dev.justinsmith.bellcrush.ui.landingSpring
import dev.justinsmith.bellcrush.ui.presetNameOrCustom
import dev.justinsmith.bellcrush.ui.rememberRising
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.shortDurationText
import dev.justinsmith.bellcrush.ui.surfaceButton
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.bellcrush.ui.windowIsRoomy
import org.jetbrains.compose.resources.stringResource

/**
 * The title, after Back ([onBack]) where the Timer is a page, with + to save a shape no preset has yet,
 * and the settings gear. The + grows in as the shape leaves the presets behind and shrinks away as it lands
 * on one, the gear sliding over to make room, so the bar never jumps.
 */
@Composable
internal fun TimerTitleBar(
    canSavePreset: Boolean,
    onSave: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    TitleBar(stringResource(Res.string.timer_title), navigation = { onBack?.let { BackAction(it) } }) {
        AnimatedVisibility(
            canSavePreset,
            enter = fadeIn(tween(Motion.STATE_MILLIS)) + scaleIn(tween(Motion.STATE_MILLIS)) +
                expandHorizontally(tween(Motion.STATE_MILLIS)),
            exit = fadeOut(tween(Motion.STATE_MILLIS)) + scaleOut(tween(Motion.STATE_MILLIS)) +
                shrinkHorizontally(tween(Motion.STATE_MILLIS)),
        ) {
            IconAction(
                BellcrushIcons.Add,
                stringResource(Res.string.timer_save_as_preset_cd),
                onClick = onSave,
            )
        }
        SettingsAction(onOpenSettings)
    }
}

/**
 * "Tabata · Total" over the session's length, the get-ready countdown when there is one, and the
 * calories it should burn once a body weight is set. The length and the calories roll as the steppers
 * change them, up when they grow and down when they shrink.
 */
@Composable
internal fun Total(state: TimerUiState, onEditActivity: () -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val seconds = state.config.totalSeconds
    val rising = rememberRising(seconds)
    // The line keeps its last countdown while it shrinks away, rather than reading "0:00" as it goes.
    val prep = state.config.prepSeconds
    var lastPrep by remember { mutableIntStateOf(prep) }
    SideEffect { if (prep > 0) lastPrep = prep }
    Column(modifier.fillMaxWidth()) {
        Text(
            stringResource(
                Res.string.common_joined,
                presetNameOrCustom(state.presetName),
                stringResource(Res.string.timer_total),
            ),
            style = BellcrushTheme.type.caption,
            color = palette.textDim,
        )
        RollingText(state.total, rising, style = BellcrushTheme.type.display, color = palette.text)
        AnimatedVisibility(
            prep > 0,
            enter = enterExpanding(),
            exit = exitShrinking(),
        ) {
            Text(
                stringResource(Res.string.common_prep_line, formatClock(if (prep > 0) prep else lastPrep)),
                style = BellcrushTheme.type.meta,
                color = palette.textDim,
            )
        }
        Row(
            Modifier.padding(top = Spacing.space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
        ) {
            ActivityPill(state.config.activity, onEditActivity)
            state.calories?.let { calories ->
                RollingText(
                    stringResource(Res.string.common_calories_estimate, calories),
                    rising,
                    style = BellcrushTheme.type.meta,
                    color = palette.textDim,
                )
            }
        }
    }
}

/**
 * What the work intervals are spent doing, as a small pill, "Activity" before it, with a chevron that opens the
 * picker. Shown with or without a body weight, so the activity can be set before calories are turned on.
 */
@Composable
private fun ActivityPill(activity: Activity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(activity.labelRes)
    val description = stringResource(Res.string.activity_choose_cd, label)
    Row(
        modifier
            .heightIn(min = Sizes.pillHeight)
            .surfaceButton(interaction, Corners.control, palette.surfaceVariant, onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(start = Spacing.space16, end = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space4),
    ) {
        // Named, since "General" alone says nothing of what it is.
        Text(
            stringResource(Res.string.activity_title),
            style = BellcrushTheme.type.meta,
            color = palette.textDim,
            modifier = Modifier.padding(end = Spacing.space4),
        )
        Text(label, style = BellcrushTheme.type.label, color = palette.text)
        Icon(
            BellcrushIcons.Chevron,
            contentDescription = null,
            tint = palette.textDim,
            modifier = Modifier.size(Sizes.icon),
        )
    }
}

/**
 * Work, Rest and Rounds in the height they're given (or stacking naturally when scrolling): the work and the rest
 * share it by how long each is, so a step of either gives it room or presses it flat, and the rounds, a count and no
 * time, keep a height of their own but where the window has plenty; then one row of quiet chips under them: the sets,
 * the warm-up and the cool-down. Everything else is on the sheet of the value it changes: a ladder on the work's,
 * whose row says it ("Work · +10s a round"), and the rest between sets on the sets'. So the three rows keep the
 * height and the colour.
 */
@Composable
internal fun ColumnScope.StepperRows(
    config: IntervalConfig,
    onStep: (ConfigField, Int) -> Unit,
    onEdit: (ConfigField) -> Unit,
    fillHeight: Boolean = true,
) {
    val ladder = ladderNote(config)
    // A time cap is its one length: no rest after it to time, no rounds or sets to count ahead.
    val fields = if (config.capped) listOf(ConfigField.Cap) else ConfigField.shape
    val worked by animateFloatAsState(config.workShare, landingSpring(), label = "work")
    val counted = if (windowIsRoomy()) Modifier.weight(COUNTED) else Modifier.height(IntervalSizes.countedRow)
    fields.forEachIndexed { index, field ->
        if (index > 0) Spacer(Modifier.size(Sizes.seam))
        val room = when (field) {
            ConfigField.Work -> Modifier.weight(worked)
            ConfigField.Rest -> Modifier.weight(1f - worked)
            ConfigField.Rounds -> counted
            else -> Modifier.weight(1f)
        }
        StepperRow(
            field,
            config.valueOf(field),
            onStep = { onStep(field, it) },
            onEdit = { onEdit(field) },
            modifier = if (fillHeight) room else Modifier,
            note = ladder.takeIf { field == ConfigField.Work },
            fills = fillHeight,
        )
    }
    Spacer(Modifier.size(Sizes.seam))
    val chips = if (config.capped) ConfigField.bookends else listOf(ConfigField.Sets) + ConfigField.bookends
    BookendRow(config, onEdit, fields = chips)
}

/** How much of the height work and rest take together is the work's: by its time, kept to where both hold a number. */
private val IntervalConfig.workShare: Float
    get() = if (workSeconds + restSeconds == 0) {
        1f - LEAST_SHARE
    } else {
        (workSeconds.toFloat() / (workSeconds + restSeconds)).coerceIn(LEAST_SHARE, 1f - LEAST_SHARE)
    }

private const val LEAST_SHARE = 0.38f

/** What the rounds take beside the two, in a window with the room. */
private const val COUNTED = 0.3f

/**
 * A sequence on the Timer, whose blocks the three rows can't hold: one card of them, each "Block 2" over what it runs
 * ("40s on · 20s off · ×3"), and the rest between them, which opens the editor through [onEditBlocks]; then the
 * warm-up and cool-down under it, as for one block.
 */
@Composable
internal fun ColumnScope.SequenceRows(
    config: IntervalConfig,
    onEditBlocks: () -> Unit,
    onEdit: (ConfigField) -> Unit,
    fillHeight: Boolean = true,
) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    // Sharing the height, a long sequence scrolls within its card; in a page that scrolls, the page does.
    val height = if (fillHeight) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier
    Column(
        Modifier
            .fillMaxWidth()
            .surfaceButton(
                interaction,
                Corners.tile,
                palette.surface,
                onClick = onEditBlocks,
                onClickLabel = stringResource(Res.string.timer_edit_blocks),
            )
            .then(height)
            .padding(Spacing.space16),
        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        config.blocks.forEachIndexed { index, block ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
                Text(
                    stringResource(Res.string.timer_block, index + 1),
                    style = BellcrushTheme.type.label,
                    color = palette.textDim,
                )
                Text(blockDescription(block), style = BellcrushTheme.type.section, color = palette.text)
            }
        }
        if (config.blockRestSeconds > 0) {
            Text(
                stringResource(Res.string.timer_block_rest, shortDurationText(config.blockRestSeconds)),
                style = BellcrushTheme.type.label,
                color = palette.textDim,
            )
        }
        // What a tap does, as a row that leads on says it; the card itself is the button.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.space4),
        ) {
            Text(
                stringResource(Res.string.timer_edit_blocks),
                style = BellcrushTheme.type.label,
                color = palette.accent,
            )
            Icon(
                BellcrushIcons.Chevron,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(Sizes.icon),
            )
        }
    }
    Spacer(Modifier.size(Sizes.seam))
    BookendRow(config, onEdit, fields = ConfigField.bookends)
}

/**
 * One value as a tile, laid in the colour the workout will run it in, its number cut to fill it: a long stretch stands
 * tall and a short one lies flat, as the bell will leave them. − and + are pressed into it by the thumb, the name over
 * the number, and both open the edit sheet. A [note] follows the name, dimmer: what else shapes the value, such as a
 * ladder's step. A tile [fills] the height it is given, or on a page that scrolls is as tall as its number.
 */
@Composable
private fun StepperRow(
    field: ConfigField,
    value: Int,
    onStep: (Int) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    fills: Boolean = true,
) {
    val ground = field.field
    val name = stringResource(field.labelRes)
    val noted = note?.let { stringResource(Res.string.common_joined, name, it) }
    val label = buildAnnotatedString {
        withStyle(SpanStyle(color = ground.ink)) { append(name) }
        // The name is the line's start in every language the join is written for; the rest of it is the note.
        noted?.let { append(it.removePrefix(name)) }
    }
    // The whole tile opens the sheet, so its ripple fills it; − and + take their own taps.
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = IntervalSizes.intervalRow)
            .field(ground)
            .clickable(role = Role.Button, onClickLabel = stringResource(field.editRes), onClick = onEdit)
            .padding(start = Spacing.space16, end = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Column(
            Modifier.weight(1f).fillMaxHeight().padding(top = Spacing.space8, bottom = Spacing.space12),
            verticalArrangement = Arrangement.spacedBy(Spacing.space4),
        ) {
            Text(
                label,
                style = BellcrushTheme.type.label,
                color = ground.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // With no height to share, a weight would leave it none at all.
            val room = if (fills) Modifier.weight(1f, fill = false).fillMaxSize() else Modifier.fillMaxWidth()
            StepperFigure(field, value, ground, room)
        }
        FieldStepButton(field, value, more = false, onStep = onStep, on = ground)
        FieldStepButton(field, value, more = true, onStep = onStep, on = ground)
    }
}

/** The number itself, as tall as its tile leaves it and as wide as it goes without a digit losing its shape. */
@Composable
private fun StepperFigure(field: ConfigField, value: Int, ground: Field, modifier: Modifier = Modifier) {
    val said = field.displayText(value)
    val figures = when (field) {
        ConfigField.Rounds -> value.toString()
        else -> stageFigures(value)
    }
    BoxWithConstraints(
        modifier.heightIn(min = IntervalSizes.stepperFigure).clearAndSetSemantics { text = AnnotatedString(said) },
    ) {
        val tall = if (constraints.hasBoundedHeight) maxHeight else IntervalSizes.stepperFigureLoose
        // The dark is told by the coach's own paint, as the running workout's is.
        val ink = if (ground == Fields.rest) CoachLight.paint else ground.ink
        val widest = pressedWidth(figures, tall) * if (figures.length > 1) WIDEST else WIDEST_ALONE
        PressedFigures(figures, ink, Modifier.size(minOf(maxWidth, widest), tall))
    }
}

/** How much wider than its own shape a number is stretched to fill its tile, and a digit with none beside it. */
private const val WIDEST = 1.8f
private const val WIDEST_ALONE = 1.25f

/** Start workout, full-width at the foot of the Timer. */
@Composable
internal fun StartRow(onStart: () -> Unit, modifier: Modifier = Modifier) {
    StartButton(onStart, modifier.fillMaxWidth())
}
