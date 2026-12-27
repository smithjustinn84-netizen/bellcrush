package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.isLargeText

/**
 * The line right under a stage's floor: what the page is about by its [name], and at its end, under the last of the
 * number, what that number counts ([unit]); with large text the unit comes first, so that it is the number's still.
 * Small, so what the bell says under it is the page's one headline. The unit is not read out: the number is drawn, so
 * whatever says that says its unit with it.
 */
@Composable
fun StageCaption(name: String, ink: Color, modifier: Modifier = Modifier, unit: String? = null) {
    val style = BellcrushTheme.type.section
    if (isLargeText()) {
        Column(modifier) {
            unit?.let { Text(it, Modifier.clearAndSetSemantics {}, ink, style = style) }
            Text(name, Modifier.semantics { heading() }, ink, style = style)
        }
    } else {
        BesideOrUnder(
            main = { Text(name, Modifier.semantics { heading() }, ink, style = style) },
            trailing = {
                unit?.let { Text(it, Modifier.clearAndSetSemantics {}, ink, textAlign = TextAlign.End, style = style) }
            },
            gap = Spacing.space8,
            modifier = modifier,
        )
    }
}
