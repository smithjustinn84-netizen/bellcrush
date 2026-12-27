package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle

// The page is a mat: tiles laid edge to edge across the window, the floor showing in the seams between them.

/** A tile's surface: [fill], cut to [shape]. */
@Composable
fun Modifier.tile(shape: Shape = Corners.tile, fill: Color = BellcrushTheme.palette.surface): Modifier =
    clip(shape).background(fill)

/** The seam under a tile, before whatever is laid next to it. */
fun Modifier.seam(): Modifier = padding(bottom = Sizes.seam)

/**
 * A tile that says what it holds: its [title], a [note] under it where one helps, and [trailing] at the title's end.
 * [content] runs the tile's whole width, so rows carry their own padding and anything else takes [Spacing.space16].
 */
@Composable
fun TitledTile(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    style: TextStyle = BellcrushTheme.type.headline,
    trailing: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().tile()) {
        BesideOrUnder(
            main = {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        title,
                        style = style,
                        color = BellcrushTheme.palette.text,
                        modifier = Modifier.semantics { heading() },
                    )
                    note?.let { Text(it, style = BellcrushTheme.type.meta, color = BellcrushTheme.palette.textDim) }
                }
            },
            trailing = trailing,
            gap = Spacing.space12,
            modifier = Modifier.padding(
                start = Spacing.space16,
                end = Spacing.space16,
                top = Spacing.space16,
                bottom = Spacing.space8,
            ),
        )
        content()
    }
}

/** A [TitledTile] around one control, a field or a picker, which stands clear of the tile's edges. */
@Composable
fun ControlTile(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    TitledTile(title, modifier, note) {
        Column(
            Modifier.fillMaxWidth().padding(start = Spacing.space16, end = Spacing.space16, bottom = Spacing.space16),
            verticalArrangement = Arrangement.spacedBy(Spacing.space8),
            content = content,
        )
    }
}
