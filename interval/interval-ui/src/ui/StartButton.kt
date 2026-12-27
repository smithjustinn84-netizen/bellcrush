package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import dev.justinsmith.bellcrush.ui.resources.Res
import dev.justinsmith.bellcrush.ui.resources.common_start_workout
import org.jetbrains.compose.resources.stringResource

/**
 * The one action a screen is for: Start workout, or what else it starts by its [label], a slab of [color] with how
 * long it takes ([trailing]) at its end in the tall face, as the clock it leads to is.
 */
@Composable
fun StartButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(Res.string.common_start_workout),
    trailing: String? = null,
    color: Color = BellcrushTheme.palette.accent,
) {
    val ink = BellcrushTheme.palette.onFill(color)
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val large = isLargeText()
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = IntervalSizes.start)
            .pressScale(interaction)
            .clip(Corners.control)
            .background(color)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onClick()
            }
            .padding(horizontal = Spacing.space20, vertical = Spacing.space12),
        horizontalArrangement = Arrangement.spacedBy(
            Spacing.space12,
            if (trailing == null) Alignment.CenterHorizontally else Alignment.Start,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            BellcrushIcons.Play,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(IntervalSizes.playIcon),
        )
        when {
            trailing == null -> Text(label, style = BellcrushTheme.type.button, color = ink)

            // Too wide to stand beside the label with large text: the length goes under it.
            large -> Column(Modifier.weight(1f)) {
                Text(label, style = BellcrushTheme.type.button, color = ink)
                Text(trailing, style = BellcrushTheme.type.value, color = ink)
            }

            else -> {
                Text(label, style = BellcrushTheme.type.button, color = ink, modifier = Modifier.weight(1f))
                Text(trailing, style = BellcrushTheme.type.value, color = ink, softWrap = false)
            }
        }
    }
}
