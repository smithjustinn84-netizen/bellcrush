package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.ui.clockSizeIn

/**
 * A count going up as each is done, its number as tall as the row and its word small after it: "9" and "rounds" of
 * [whole], "9 rounds", which is what is read aloud.
 */
@Composable
fun CountUp(count: Int, whole: String, modifier: Modifier = Modifier, height: Dp = Sizes.roundCount) {
    val ink = BellcrushTheme.workout.onGround
    val number = count.toString()
    Row(
        modifier.clearAndSetSemantics {
            text = AnnotatedString(whole)
            liveRegion = LiveRegionMode.Polite
        },
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        RollingText(
            number,
            rising = true,
            style = countStyle(height),
            color = ink,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            whole.replaceFirst(number, "").trim(),
            Modifier.alignByBaseline(),
            style = BellcrushTheme.type.section,
            color = ink,
        )
    }
}

/** The tall face with its figures as high as [height]. */
@Composable
private fun countStyle(height: Dp) = clockSizeIn(Dp.Infinity, height, "0").let { size ->
    BellcrushTheme.type.clock.copy(fontSize = size, lineHeight = size * COUNT_LINE)
}

/** What a count is out of, of its own size; and its line, just over its figures. */
private const val COUNT_LINE = 0.8f

@Suppress("detekt.MagicNumber") // Sample counts.
@PreviewFormFactors
@Composable
private fun CountUpPreview() {
    BellcrushTheme {
        OnField(Fields.work) {
            Box(Modifier.fillMaxWidth().field(Fields.work).padding(Spacing.space16)) { CountUp(9, "9 rounds") }
        }
    }
}
