@file:OptIn(ExperimentalLayoutApi::class)

package dev.justinsmith.bellcrush.plan

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.history.WorkoutKind
import dev.justinsmith.bellcrush.history.kind
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.history_kind_strength
import dev.justinsmith.bellcrush.history.resources.plan_lift_day
import dev.justinsmith.bellcrush.model.PlanWorkout
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.Fields
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.configDescription
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.pressScale
import dev.justinsmith.lift.domain.ProgramDay
import dev.justinsmith.lift.ui.LoadArt
import dev.justinsmith.lift.ui.field
import org.jetbrains.compose.resources.stringResource

/**
 * A planned workout painted on its day: on the colour of what it is done with, its name over what is in it, and × at
 * the end. The whole block is the remove button, read by [description].
 */
@Composable
internal fun PlanBlock(plan: PlanEntry, description: String, onRemove: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val field = plan.ground
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.listRow)
            .field(field)
            .clickable(
                interaction,
                LocalIndication.current,
                role = Role.Button,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onRemove()
                },
            )
            .pressScale(interaction)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(end = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(Sizes.listRow), contentAlignment = Alignment.Center) { PlanArt(plan, field) }
        Column(Modifier.weight(1f).padding(vertical = Spacing.space8)) {
            Text(blockName(plan.workout), style = BellcrushTheme.type.label, color = field.ink)
            blockDetail(plan)?.let { Text(it, style = BellcrushTheme.type.caption, color = field.dim) }
        }
        Icon(BellcrushIcons.Close, null, tint = field.dim, modifier = Modifier.size(Sizes.chipIcon))
    }
}

/** What a plan stands on: its bell's colour, the coach's for the clock, or the quiet ground of what has neither. */
internal val PlanEntry.ground: Field
    @Composable @ReadOnlyComposable
    get() = when (val workout = workout) {
        is PlanWorkout.Lift -> load.field

        is PlanWorkout.SportDay -> Fields.sport

        is PlanWorkout.Interval -> if (workout.config.kind ==
            WorkoutKind.Mobility
        ) {
            Fields.mobility
        } else {
            Fields.work
        }
    }

/** What a plan is done with, at the start of its block. */
@Composable
internal fun PlanArt(plan: PlanEntry, field: Field) {
    val workout = plan.workout
    if (workout is PlanWorkout.Lift) {
        LoadArt(plan.load, Modifier.size(IntervalSizes.recordLoad))
    } else {
        Icon(planIcon(workout), null, tint = field.ink, modifier = Modifier.size(Sizes.icon))
    }
}

/** A block's name: short for a plan of the program's next day, whose day is under it. */
@Composable
private fun blockName(workout: PlanWorkout): String =
    if (workout == PlanWorkout.Lift.ProgramDay) stringResource(Res.string.history_kind_strength) else planName(workout)

/** What is in it: the program's day it comes to, or an interval workout's shape; nothing more to say of a sport. */
@Composable
internal fun blockDetail(plan: PlanEntry): String? = when (val workout = plan.workout) {
    is PlanWorkout.Lift -> plan.programDay?.let { stringResource(Res.string.plan_lift_day, it) }
    is PlanWorkout.Interval -> configDescription(workout.config)
    is PlanWorkout.SportDay -> null
}
