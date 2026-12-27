package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.offset

/**
 * A tile known by its [Swatch]: [field] and its [art] down its whole start edge, then an optional [caption], the
 * [title] and a line of [detail], which open a look where [onClick] is given, and its own [trailing] control. With
 * large text the control goes under the words.
 */
@Composable
fun SwatchTile(
    field: Field,
    title: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    detail: String? = null,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    art: @Composable BoxScope.() -> Unit = {},
    trailing: @Composable () -> Unit = {},
) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val tap = if (onClick == null) {
        Modifier
    } else {
        Modifier.clickable(
            interaction,
            LocalIndication.current,
            role = Role.Button,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
    }
    Layout(
        contents = listOf(
            {
                Box(Modifier.clipToBounds().field(field), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize(), content = art)
                }
            },
            {
                BesideOrUnder(
                    main = {
                        Column(Modifier.fillMaxWidth()) {
                            caption?.let { Text(it, style = BellcrushTheme.type.caption, color = palette.textDim) }
                            Text(title, style = BellcrushTheme.type.section, color = palette.text)
                            detail?.let { JoinedText(it, style = BellcrushTheme.type.meta, color = palette.textDim) }
                        }
                    },
                    trailing = trailing,
                    gap = Spacing.space12,
                    modifier = Modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space12),
                    mainMinWidth = longestWordWidth(title, BellcrushTheme.type.section),
                    under = isLargeText(),
                )
            },
        ),
        modifier = modifier.fillMaxWidth().tile().then(tap),
    ) { (swatches, words), constraints ->
        // The words first, and the swatch as tall as they came to: asked how tall they would be instead, a row with a
        // control at its end answers for the control under it.
        val across = Sizes.swatch.roundToPx()
        val text = words.single().measure(
            constraints.copy(minHeight = 0).offset(horizontal = -across),
        )
        val height = maxOf(across, text.height)
        val swatch = swatches.single().measure(Constraints.fixed(across, height))
        layout(constraints.maxWidth, height) {
            swatch.placeRelative(0, 0)
            text.placeRelative(across, (height - text.height) / 2)
        }
    }
}
