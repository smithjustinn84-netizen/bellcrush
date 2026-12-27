package dev.justinsmith.lift.ui.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.DemoDisplayMode
import dev.justinsmith.bellcrush.ui.ExerciseDemoCanvas
import dev.justinsmith.bellcrush.ui.ExerciseDemoColors
import dev.justinsmith.bellcrush.ui.ExerciseRep
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.seam

/**
 * One still of a [FigureStrip]: a [rep] with the [name] it goes by and how much of it there is, where that is known.
 */
@Immutable
data class StripFigure(val rep: ExerciseRep, val name: String, val dose: String? = null)

/**
 * What is coming, at a glance: [figures] as stills edge to edge, each a dark figure on a warm plate
 * ([ExerciseDemoColors.paper]), or in the dark theme its own pale figure on a quiet one, with its name and dose under
 * it. Fewer than [FIGURES_ACROSS] share the row's width between them, no taller for it; past that the row runs off the
 * end and slides. With large text there are [LARGE_ACROSS], so that a name keeps its words whole. Decoration under
 * words that name the workout, so a screen reader hears none of it.
 */
@Composable
fun FigureStrip(figures: List<StripFigure>, modifier: Modifier = Modifier) {
    val type = BellcrushTheme.type
    val palette = BellcrushTheme.palette
    val dark = palette.background.luminance() < DARK_LUMINANCE
    BoxWithConstraints(modifier.fillMaxWidth().clearAndSetSemantics {}) {
        val most = if (isLargeText()) LARGE_ACROSS else FIGURES_ACROSS
        val across = if (figures.size > most) most - CUT_OFF else most.toFloat()
        val still = (maxWidth - Sizes.seam * (most - 1)) / across
        val few = figures.size < most
        val frame = if (few) (maxWidth - Sizes.seam * (figures.size - 1)) / figures.size else still
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Sizes.seam),
        ) {
            figures.forEach { figure ->
                Column(Modifier.width(frame)) {
                    ExerciseDemoCanvas(
                        rep = figure.rep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(still)
                            .background(if (dark) palette.surfaceVariant else ExerciseDemoColors.paperGround)
                            .padding(Spacing.space4),
                        progress = figure.rep.still,
                        colors = if (dark) ExerciseDemoColors.theme() else ExerciseDemoColors.paper,
                        contentDescription = null,
                        mode = DemoDisplayMode.Thumb,
                        tracksView = false,
                    )
                    Column(Modifier.padding(horizontal = Spacing.space8, vertical = Spacing.space8)) {
                        Text(
                            figure.name,
                            style = type.caption,
                            color = palette.text,
                            maxLines = NAME_LINES,
                            overflow = TextOverflow.Ellipsis,
                        )
                        figure.dose?.let {
                            Text(
                                it,
                                style = type.caption,
                                color = palette.textDim,
                                maxLines = NAME_LINES,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val DARK_LUMINANCE = 0.5f
private const val NAME_LINES = 2

/** How many stills stand side by side in a [FigureStrip]; of more, the last is cut by this much, and so says so. */
private const val FIGURES_ACROSS = 4
private const val LARGE_ACROSS = 2
private const val CUT_OFF = 0.4f
