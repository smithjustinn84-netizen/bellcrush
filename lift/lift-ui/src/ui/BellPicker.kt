package dev.justinsmith.lift.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import dev.justinsmith.bellcrush.ui.BellPaint
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellSpot
import dev.justinsmith.bellcrush.ui.bell.handIn
import dev.justinsmith.bellcrush.ui.bell.tallBy
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.lift.domain.Equipment
import dev.justinsmith.lift.domain.standardBells

/**
 * Every size a bell comes in, as the rack they stand on: shelf over shelf, each bell to scale over its weight. One
 * [owned] is there, awake, in its own colour; one that isn't is only its mark on the wall. A tap puts a bell in its
 * place, dropped in, or takes it out. With large text there are half as many to a shelf, so no weight breaks. [sizes]
 * are the ones offered, and [described] says one aloud. With [pairs] the first of each stands there already, and the
 * tap is for the second.
 */
@Composable
fun BellPicker(
    owned: Set<Double>,
    onToggle: (Double) -> Unit,
    modifier: Modifier = Modifier,
    sizes: List<Double> = standardBells,
    pairs: Boolean = false,
    described: @Composable (Double) -> String = { weightValue(it, Equipment.Kettlebell) },
) {
    val across = if (isLargeText()) BELLS_ACROSS / 2 else BELLS_ACROSS
    val widest = remember(sizes) { BellBody(sizes.maxOrNull() ?: standardBells.last()) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val hand = widest.handIn(maxWidth / across, pairs)
        Column {
            sizes.chunked(across).forEach { row ->
                // As tall as its own tallest: the light ones' shelf has no empty air over it.
                val tall = BellBody(row.max()).tallBy(hand) + Spacing.space16
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { kg ->
                        BellPlace(
                            kg,
                            described(kg),
                            kg in owned,
                            { onToggle(kg) },
                            DpSize(hand, tall),
                            pairs,
                            Modifier.weight(1f),
                        )
                    }
                    repeat(across - row.size) { EmptyPlace(tall, Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * One bell's place: the bell, the shelf it is on, and under the shelf its weight. [room] is the hand it is drawn to,
 * and how tall the place is.
 */
@Composable
private fun BellPlace(
    kg: Double,
    said: String,
    owned: Boolean,
    onToggle: () -> Unit,
    room: DpSize,
    pair: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = BellcrushTheme.palette
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val number by animateColorAsState(
        if (owned) palette.text else palette.textDim,
        tween(Motion.STATE_MILLIS),
        label = "number",
    )
    Column(
        modifier
            .toggleable(owned, interaction, LocalIndication.current, role = Role.Checkbox) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onToggle()
            }
            .semantics { text = AnnotatedString(said) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BellSpot(
            remember(kg) { BellBody(kg) },
            owned,
            room.width,
            Modifier.fillMaxWidth().height(room.height),
            pair,
        )
        Spacer(Modifier.fillMaxWidth().height(LiftSizes.shelf).background(palette.text))
        Text(
            bellNumber(kg),
            Modifier.padding(vertical = Spacing.space8).clearAndSetSemantics {},
            style = BellcrushTheme.type.value,
            color = number,
        )
    }
}

/** The shelf goes on where the sizes run out. */
@Composable
private fun EmptyPlace(tall: Dp, modifier: Modifier = Modifier) = Column(modifier) {
    Spacer(Modifier.fillMaxWidth().height(tall))
    Spacer(Modifier.fillMaxWidth().height(LiftSizes.shelf).background(BellcrushTheme.palette.text))
}

private const val BELLS_ACROSS = 4

@PreviewFormFactors
@Composable
private fun BellPickerPreview() {
    var owned by remember { mutableStateOf(BellPaint.sizes.filterIndexed { i, _ -> i % 2 == 0 }.toSet()) }
    BellcrushTheme {
        Column(Modifier.background(BellcrushTheme.palette.surface)) {
            BellPicker(owned, { owned = if (it in owned) owned - it else owned + it })
            BellPicker(owned.take(1).toSet(), {}, sizes = owned.toList(), pairs = true)
        }
    }
}
