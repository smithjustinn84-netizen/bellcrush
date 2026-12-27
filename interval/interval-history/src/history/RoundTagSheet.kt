package dev.justinsmith.bellcrush.history

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.class_partner_better
import dev.justinsmith.bellcrush.history.resources.class_partner_better_row
import dev.justinsmith.bellcrush.history.resources.class_partner_even
import dev.justinsmith.bellcrush.history.resources.class_partner_even_row
import dev.justinsmith.bellcrush.history.resources.class_partner_newer
import dev.justinsmith.bellcrush.history.resources.class_partner_newer_row
import dev.justinsmith.bellcrush.history.resources.class_round
import dev.justinsmith.bellcrush.history.resources.class_stuck_back_taken
import dev.justinsmith.bellcrush.history.resources.class_stuck_back_taken_row
import dev.justinsmith.bellcrush.history.resources.class_stuck_closed_guard
import dev.justinsmith.bellcrush.history.resources.class_stuck_closed_guard_row
import dev.justinsmith.bellcrush.history.resources.class_stuck_half_guard
import dev.justinsmith.bellcrush.history.resources.class_stuck_half_guard_row
import dev.justinsmith.bellcrush.history.resources.class_stuck_passing
import dev.justinsmith.bellcrush.history.resources.class_stuck_passing_row
import dev.justinsmith.bellcrush.history.resources.class_stuck_standing
import dev.justinsmith.bellcrush.history.resources.class_stuck_standing_row
import dev.justinsmith.bellcrush.history.resources.class_stuck_under_mount
import dev.justinsmith.bellcrush.history.resources.class_stuck_under_mount_row
import dev.justinsmith.bellcrush.history.resources.class_stuck_under_side_control
import dev.justinsmith.bellcrush.history.resources.class_stuck_under_side_control_row
import dev.justinsmith.bellcrush.history.resources.class_tag_partner
import dev.justinsmith.bellcrush.history.resources.class_tag_stuck
import dev.justinsmith.bellcrush.history.resources.class_tag_went
import dev.justinsmith.bellcrush.history.resources.class_tags_hint
import dev.justinsmith.bellcrush.history.resources.class_went_even
import dev.justinsmith.bellcrush.history.resources.class_went_even_row
import dev.justinsmith.bellcrush.history.resources.class_went_rough
import dev.justinsmith.bellcrush.history.resources.class_went_rough_row
import dev.justinsmith.bellcrush.history.resources.class_went_well
import dev.justinsmith.bellcrush.history.resources.class_went_well_row
import dev.justinsmith.bellcrush.history.resources.common_done
import dev.justinsmith.bellcrush.history.resources.common_joined
import dev.justinsmith.bellcrush.model.Partner
import dev.justinsmith.bellcrush.model.Position
import dev.justinsmith.bellcrush.model.RoundTags
import dev.justinsmith.bellcrush.model.RoundWent
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.surfaceButton
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A round's tags, a row of chips each: who it was against, how it went and, on a BJJ class ([offersStuck]), where
 * it got stuck. A tap on a chip sets it, a tap on the one set clears it, and each is kept at once ([onTag], with the
 * round's tags whole), so there is nothing to save: Done only closes the sheet.
 */
@Composable
fun RoundTagSheet(round: RoundLine, offersStuck: Boolean, onTag: (RoundTags) -> Unit, onDismiss: () -> Unit) {
    val palette = BellcrushTheme.palette
    val tags = round.tags
    BellcrushSheet(title = stringResource(Res.string.class_round, round.number), onDismiss = onDismiss) { hide ->
        Text(
            stringResource(
                Res.string.common_joined,
                stringResource(Res.string.class_round, round.number),
                round.length,
            ),
            style = BellcrushTheme.type.title,
            color = palette.text,
        )
        Text(stringResource(Res.string.class_tags_hint), style = BellcrushTheme.type.meta, color = palette.textDim)
        TagChoices(Res.string.class_tag_partner, Partner.entries, tags.partner, ::partnerWord) {
            onTag(tags.copy(partner = it))
        }
        TagChoices(Res.string.class_tag_went, RoundWent.entries, tags.went, ::wentChipWord) {
            onTag(tags.copy(went = it))
        }
        if (offersStuck) {
            TagChoices(Res.string.class_tag_stuck, Position.entries, tags.stuck, ::stuckWord) {
                onTag(tags.copy(stuck = it))
            }
        }
        AccentButton(stringResource(Res.string.common_done), onClick = hide, modifier = Modifier.fillMaxWidth())
    }
}

/** One tag's choices under its [label], [picked] marked; [onPick] hears the one tapped, or null for [picked]. */
@Composable
private fun <T> TagChoices(
    label: StringResource,
    choices: List<T>,
    picked: T?,
    word: (T) -> StringResource,
    onPick: (T?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        Text(
            stringResource(label),
            style = BellcrushTheme.type.label,
            color = BellcrushTheme.palette.textDim,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(
            Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
            verticalArrangement = Arrangement.spacedBy(Spacing.space8),
        ) {
            choices.forEach { choice ->
                TagChip(stringResource(word(choice)), selected = choice == picked) {
                    onPick(choice.takeUnless { it == picked })
                }
            }
        }
    }
}

@Composable
private fun TagChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val palette = BellcrushTheme.palette
    val shape = Corners.control
    val spec = tween<Color>(Motion.STATE_MILLIS, easing = StandardEasing)
    val fill by animateColorAsState(if (selected) palette.accentTint else palette.surface, spec, label = "fill")
    val line by animateColorAsState(if (selected) palette.accent else palette.line, spec, label = "line")
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .heightIn(min = Sizes.pillHeight)
            // One choice of a few, which a second tap clears: read out as a radio button, selected or not.
            .surfaceButton(
                interaction,
                shape,
                fill,
                onClick = onClick,
                role = Role.RadioButton,
                haptic = HapticFeedbackType.SegmentTick,
            )
            .border(Sizes.border, line, shape)
            .semantics { this.selected = selected }
            .padding(horizontal = Spacing.space16, vertical = Spacing.space8),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = BellcrushTheme.type.label, color = palette.text)
    }
}

/**
 * What a round's row says of its [tags] after its numbers ("Better partner · Went well · Stuck in half guard"), each
 * whole, as nothing beside it says what "Better" or "Half guard" is of; null of none.
 */
@Composable
internal fun roundTagsText(tags: RoundTags): String? {
    val words = listOfNotNull(
        tags.partner?.let { stringResource(partnerRowWord(it)) },
        tags.went?.let { stringResource(wentRowWord(it)) },
        tags.stuck?.let { stringResource(stuckRowWord(it)) },
    )
    return words.reduceOrNull { joined, word -> stringResource(Res.string.common_joined, joined, word) }
}

internal fun partnerWord(partner: Partner) = when (partner) {
    Partner.Newer -> Res.string.class_partner_newer
    Partner.Even -> Res.string.class_partner_even
    Partner.Better -> Res.string.class_partner_better
}

private fun partnerRowWord(partner: Partner) = when (partner) {
    Partner.Newer -> Res.string.class_partner_newer_row
    Partner.Even -> Res.string.class_partner_even_row
    Partner.Better -> Res.string.class_partner_better_row
}

private fun stuckRowWord(position: Position) = when (position) {
    Position.Standing -> Res.string.class_stuck_standing_row
    Position.ClosedGuard -> Res.string.class_stuck_closed_guard_row
    Position.HalfGuard -> Res.string.class_stuck_half_guard_row
    Position.UnderSideControl -> Res.string.class_stuck_under_side_control_row
    Position.UnderMount -> Res.string.class_stuck_under_mount_row
    Position.BackTaken -> Res.string.class_stuck_back_taken_row
    Position.Passing -> Res.string.class_stuck_passing_row
}

private fun wentChipWord(went: RoundWent) = when (went) {
    RoundWent.Rough -> Res.string.class_went_rough
    RoundWent.Even -> Res.string.class_went_even
    RoundWent.Well -> Res.string.class_went_well
}

private fun wentRowWord(went: RoundWent) = when (went) {
    RoundWent.Rough -> Res.string.class_went_rough_row
    RoundWent.Even -> Res.string.class_went_even_row
    RoundWent.Well -> Res.string.class_went_well_row
}

/** The word for a position a round got stuck in: "Half guard". */
fun stuckWord(position: Position): StringResource = when (position) {
    Position.Standing -> Res.string.class_stuck_standing
    Position.ClosedGuard -> Res.string.class_stuck_closed_guard
    Position.HalfGuard -> Res.string.class_stuck_half_guard
    Position.UnderSideControl -> Res.string.class_stuck_under_side_control
    Position.UnderMount -> Res.string.class_stuck_under_mount
    Position.BackTaken -> Res.string.class_stuck_back_taken
    Position.Passing -> Res.string.class_stuck_passing
}
