package dev.justinsmith.lift.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.RollingText
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.rememberRising
import dev.justinsmith.bellcrush.ui.stampIn
import dev.justinsmith.bellcrush.ui.surfaceButton
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.CustomExercise
import dev.justinsmith.lift.domain.Doubles
import dev.justinsmith.lift.domain.Equipment
import dev.justinsmith.lift.domain.Exercise
import dev.justinsmith.lift.domain.Side
import dev.justinsmith.lift.domain.UnknownExercise
import dev.justinsmith.lift.ui.resources.Res
import dev.justinsmith.lift.ui.resources.common_joined
import dev.justinsmith.lift.ui.resources.exercise_unknown
import dev.justinsmith.lift.ui.resources.lift_double
import dev.justinsmith.lift.ui.resources.lift_double_dumbbells
import dev.justinsmith.lift.ui.resources.record_tag
import dev.justinsmith.lift.ui.resources.session_title_more
import dev.justinsmith.lift.ui.resources.session_title_two
import dev.justinsmith.lift.ui.resources.side_left
import dev.justinsmith.lift.ui.resources.side_right
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** An exercise's name: "Two-hand swing". */
@Composable
fun exerciseName(exercise: Exercise): String = when (exercise) {
    is BuiltInExercise -> stringResource(exercise.label())
    is CustomExercise -> exercise.name
    is UnknownExercise -> stringResource(Res.string.exercise_unknown)
}

/** An exercise's name read outside a composition, as [exerciseName] says it: a spreadsheet's. */
suspend fun exerciseNameOf(exercise: Exercise): String = when (exercise) {
    is BuiltInExercise -> getString(exercise.label())
    is CustomExercise -> exercise.name
    is UnknownExercise -> getString(Res.string.exercise_unknown)
}

/** A lift's name read outside a composition, as [liftName] says it: "Press · Two bells". */
suspend fun liftNameOf(exercise: Exercise, double: Boolean): String = if (double &&
    exercise.doubles == Doubles.Optional
) {
    getString(Res.string.common_joined, exerciseNameOf(exercise), getString(exercise.equipment.doubleWords()))
} else {
    exerciseNameOf(exercise)
}

private fun Equipment.doubleWords(): StringResource =
    if (this == Equipment.Dumbbell) Res.string.lift_double_dumbbells else Res.string.lift_double

/** What a lift done with two of [equipment] is said to be done with: "Two bells", or "Two dumbbells". */
@Composable
fun doubleLabel(equipment: Equipment): String = stringResource(equipment.doubleWords())

/**
 * A lift's name, saying when it is done with two bells: "Press · Two bells". A lift only done with two, like
 * the Armor Building Complex, says so in its name already.
 */
@Composable
fun liftName(exercise: Exercise, double: Boolean): String = if (double && exercise.doubles == Doubles.Optional) {
    stringResource(Res.string.common_joined, exerciseName(exercise), doubleLabel(exercise.equipment))
} else {
    exerciseName(exercise)
}

@Composable
fun sideName(side: Side): String = stringResource(
    if (side ==
        Side.Left
    ) {
        Res.string.side_left
    } else {
        Res.string.side_right
    },
)

/**
 * A session's name from the lifts in it, in the order done: "Press", "Two-hand swing and Turkish get-up",
 * "Clean and 2 more". Empty for a session with none.
 */
@Composable
fun sessionTitle(exercises: List<Exercise>): String = when (exercises.size) {
    0 -> ""
    1 -> exerciseName(exercises[0])
    2 -> stringResource(Res.string.session_title_two, exerciseName(exercises[0]), exerciseName(exercises[1]))
    else -> stringResource(Res.string.session_title_more, exerciseName(exercises[0]), exercises.size - 1)
}

/**
 * One of a set of choices laid out in a wrapping row: selected, it is a slab of ink, as a [SegmentedPicker]'s
 * chosen segment and a day picked are, following the state rather than snapping. A pick ticks; a [Role.Checkbox]
 * answers as a switch.
 */
@Composable
fun Choice(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton,
    icon: DrawableResource? = null,
) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val spec = tween<Color>(Motion.STATE_MILLIS, easing = StandardEasing)
    val fill by animateColorAsState(if (selected) palette.accent else palette.surfaceVariant, spec, label = "fill")
    val ink by animateColorAsState(if (selected) palette.onAccent else palette.text, spec, label = "ink")
    val haptic = when {
        role != Role.Checkbox -> HapticFeedbackType.SegmentTick
        selected -> HapticFeedbackType.ToggleOff
        else -> HapticFeedbackType.ToggleOn
    }
    Box(
        modifier
            .sizeIn(minWidth = LiftSizes.choiceWidth, minHeight = Sizes.pillHeight)
            .surfaceButton(interaction, Corners.control, fill, onClick = onClick, role = role, haptic = haptic)
            .semantics {
                if (role == Role.Checkbox) {
                    toggleableState = ToggleableState(selected)
                } else {
                    this.selected = selected
                }
            }
            .padding(horizontal = Spacing.space12, vertical = Spacing.space4),
        contentAlignment = Alignment.Center,
    ) {
        if (icon == null) {
            Text(text, style = BellcrushTheme.type.label, color = ink)
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
            ) {
                Icon(
                    vectorResource(icon),
                    contentDescription = null,
                    tint = if (selected) palette.onAccent else palette.textDim,
                    modifier = Modifier.size(Sizes.iconInline),
                )
                Text(text, style = BellcrushTheme.type.label, color = ink)
            }
        }
    }
}

/**
 * The tag on a set, or a record on the summary, that beat a record standing: "Record" on the accent's tint.
 * On a set logged while the session is up it [stamp]s in, once the row has risen into place; a record
 * already standing as the screen opened is simply tagged.
 */
@Composable
fun RecordTag(modifier: Modifier = Modifier, stamp: Boolean = false) {
    val palette = BellcrushTheme.palette
    Text(
        stringResource(Res.string.record_tag),
        style = BellcrushTheme.type.caption,
        color = palette.accent,
        modifier = modifier
            .stampIn(stamp, delayMillis = Motion.ENTER_MILLIS)
            .clip(Corners.control)
            .background(palette.accentTint)
            .padding(horizontal = Spacing.space8, vertical = Spacing.space4),
    )
}

/** [Choice]s for each of [options], wrapping onto as many lines as they need. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceRow(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: (T) -> DrawableResource? = { null },
) {
    FlowRow(
        modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
        verticalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        options.forEach { option ->
            Choice(label(option), option == selected, onClick = { onSelect(option) }, icon = icon(option))
        }
    }
}

/**
 * A figure with its caption on a tile: "Time 14:32". Given the number behind it as [rank], the figure rolls
 * to each new value; a figure that ticks every second (Time) passes none and simply changes.
 */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, rank: Int? = null) {
    val palette = BellcrushTheme.palette
    Column(
        modifier
            .tile()
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(label, style = BellcrushTheme.type.caption, color = palette.textDim)
        if (rank != null) {
            RollingText(value, rising = rememberRising(rank), style = BellcrushTheme.type.stat, color = palette.text)
        } else {
            Text(value, style = BellcrushTheme.type.stat, color = palette.text)
        }
    }
}
