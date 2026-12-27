package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

/**
 * A [field] that leads what is under it: [title] in the wide face at its foot, under an [eyebrow] and over a [detail]
 * where there are any, and [art] at its end, cut off by its edge as a poster's is. It is at least [height] tall and
 * grows with its words. With large text the art goes and the words stay. [action] stands under it all on
 * the same field, clear of the art.
 */
@Composable
fun FieldPlate(
    title: String,
    field: Field,
    height: Dp,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    detail: String? = null,
    style: TextStyle = BellcrushTheme.type.headline,
    padding: PaddingValues = PaddingValues(Spacing.space16),
    wordsShare: Float = PLATE_WORDS_SHARE,
    action: (@Composable () -> Unit)? = null,
    art: @Composable BoxScope.() -> Unit = {},
) {
    val large = isLargeText()
    Column(modifier.fillMaxWidth().clipToBounds().field(field)) {
        Box(Modifier.fillMaxWidth().heightIn(min = height)) {
            if (!large) Box(Modifier.matchParentSize(), content = art)
            Column(
                Modifier.align(Alignment.BottomStart).padding(padding).fillMaxWidth(if (large) 1f else wordsShare),
                verticalArrangement = Arrangement.spacedBy(Spacing.space4),
            ) {
                eyebrow?.let { Text(it, style = BellcrushTheme.type.caption, color = field.dim) }
                Text(title, Modifier.evenLines().semantics { heading() }, field.ink, style = style)
                detail?.let { JoinedText(it, style = BellcrushTheme.type.meta, color = field.dim) }
            }
        }
        action?.let {
            Box(
                Modifier.fillMaxWidth().padding(
                    start = Spacing.space16,
                    end = Spacing.space16,
                    bottom = Spacing.space16,
                ),
            ) {
                it()
            }
        }
    }
}

/** How far across a [FieldPlate] its words run, short of the art. */
private const val PLATE_WORDS_SHARE = 0.62f
