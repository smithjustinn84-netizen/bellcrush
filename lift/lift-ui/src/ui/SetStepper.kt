package dev.justinsmith.lift.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.RepeatButton
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.GripStage
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.SetOnStage
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.stageLight
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.lift.domain.Load

/**
 * How much of a set, on its stage: the bell of its [load] (or the coach) standing on [value], with − and + either side
 * of it that repeat while held, each a step down or up. The number is pressed anew as it changes, and another bell
 * comes down in the place of the one there. [label] says what the number counts.
 */
@Composable
fun SetStepper(
    label: String,
    value: String,
    load: Load?,
    fewer: String,
    more: String,
    canLower: Boolean,
    canRaise: Boolean,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bell = load as? Load.Bell
    val body = bell?.let { BellBody(it.kg) } ?: LocalCoach.current
    val field = StageLight.day(body).field
    Column(
        modifier.fillMaxWidth().clip(Corners.tile).stageLight(body) { 0f }.padding(Spacing.space12),
    ) {
        Text(label, style = BellcrushTheme.type.section, color = field.ink)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RepeatButton("−", fewer, enabled = canLower, onStep = { onStep(-1) }, field = field)
            GripStage(
                SetOnStage(Unit, body, value, pair = bell?.double == true),
                asleep = false,
                head = Spacing.space4,
                Modifier.weight(1f).height(LiftSizes.setStage).semantics {
                    text = AnnotatedString(value)
                    liveRegion = LiveRegionMode.Polite
                },
                // What the bell throws on the wall runs on behind the button beside it.
                reach = Sizes.stepper + Spacing.space12,
            )
            RepeatButton("+", more, enabled = canRaise, onStep = { onStep(1) }, field = field)
        }
    }
}
