package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Opacity
import dev.justinsmith.bellcrush.ui.PhaseColors
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TextScaleAtMost
import kotlin.math.roundToInt

/**
 * A layer of a [Pile]: its number in [figures], none for one with nothing in it, [share] of the most, in [body]'s
 * paint,
 * and [since] when, said small at its start.
 */
@Immutable
data class PileLayer(val figures: String, val share: Float, val body: BellBody, val since: String = "")

/**
 * Time gone by, pressed: a number for each stretch of it, as wide as the page and as thick as it is large, one on the
 * other from the oldest up, in the paint of the heaviest bell lifted in it, and that of the newest asleep on the top.
 * A stretch with nothing in it is a thin pale seam. When each was is small at its start, and its number again at its
 * end,
 * where it can be read however flat it lies. For a dark wall. Drawn, not read.
 */
@Composable
fun Pile(layers: List<PileLayer>, modifier: Modifier = Modifier) = Layout(
    contents = listOf(
        { PileOfFigures(layers) },
        { layers.forEach { Aside(it.since, PhaseColors.onGroundDim) } },
        { layers.forEach { Aside(it.figures, PhaseColors.onGround) } },
    ),
    modifier.fillMaxWidth().clearAndSetSemantics {},
) { (piles, starts, ends), constraints ->
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    val since = starts.map { it.measure(loose) }
    val spent = ends.map { it.measure(loose) }
    val gap = Spacing.space8.roundToPx()
    val before = since.maxOf { it.width }.let { if (it > 0) it + gap else 0 }
    val after = spent.maxOf { it.width } + gap
    val wide = (constraints.maxWidth - before - after).coerceAtLeast(0)
    val pile = piles.firstOrNull()?.measure(Constraints.fixedWidth(wide))
    val tall = pile?.height ?: 0
    layout(constraints.maxWidth, tall) {
        pile?.place(before, 0)
        var floor = tall.toFloat()
        layers.forEachIndexed { i, layer ->
            val middle = floor - layer.thick * wide / 2
            // What is too thin for its words goes without, but for the seams of a stretch with nothing in it.
            if (layer.thick * wide >= since[i].height * READ_OVER) {
                since[i].place(0, (middle - since[i].height / 2).roundToInt())
                val end = constraints.maxWidth - spent[i].width
                spent[i].place(end, (middle - spent[i].height / 2).roundToInt())
            }
            floor -= (layer.thick + GAP) * wide
        }
    }
}

@Composable
private fun Aside(words: String, color: Color) = TextScaleAtMost(1f) {
    Text(words, color = color, style = BellcrushTheme.type.caption, maxLines = 1, softWrap = false)
}

@Composable
private fun PileOfFigures(layers: List<PileLayer>) {
    val painter = rememberBellPainter()
    val figures = remember { Figures() }
    val top = layers.lastOrNull()?.body ?: return
    Spacer(
        Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val wide = constraints.maxWidth
                val tall = wide * (top.standing * HAND + layers.sumOf { (it.thick + GAP).toDouble() }.toFloat())
                val placed = measurable.measure(constraints.copy(minHeight = tall.toInt(), maxHeight = tall.toInt()))
                layout(placed.width, placed.height) { placed.place(0, 0) }
            }
            .drawBehind {
                val wide = size.width
                var floor = size.height
                layers.forEachIndexed { i, layer ->
                    val thick = layer.thick * wide
                    val inset = wide * SLACK * (1 - layer.share)
                    // Put down one after another by hand: none quite over the last.
                    val aside = wide * ASIDE[i % ASIDE.size]
                    if (layer.figures.isEmpty()) {
                        drawRoundRect(
                            PhaseColors.onGround.copy(alpha = Opacity.UPCOMING),
                            Offset(inset + aside, floor - thick),
                            Size(wide - inset * 2, thick),
                            CornerRadius(thick / 2),
                        )
                    } else {
                        val load = if (i == layers.lastIndex) {
                            Load(wide / 2, top.girth * HAND * wide * FOOTPRINT, minOf(thick * SINKS, wide * SINKS_MOST))
                        } else {
                            null
                        }
                        drawPath(
                            figures.path(layer.figures, inset + aside, floor, wide - inset * 2, thick, load = load),
                            StageLight.night(layer.body).figures,
                        )
                    }
                    floor -= thick + GAP * wide
                }
                val newest = layers.last()
                val sink = if (newest.figures.isEmpty()) 0f else minOf(newest.thick * SINKS, SINKS_MOST)
                val pose = BellPose.awake(top).asleep(0)
                with(painter) {
                    val foot = Offset(wide / 2, floor + (GAP + sink) * wide)
                    drawBell(top, pose, foot, HAND * wide, PhaseColors.ground, dim = 1f)
                }
            },
    )
}

private val PileLayer.thick: Float get() = if (figures.isEmpty()) SEAM else THIN + (THICK - THIN) * share

/** In widths of the page: the bell's hand, the thickest and thinnest a number is pressed, a seam, and the gaps. */
private const val HAND = 0.115f
private const val THICK = 0.16f
private const val THIN = 0.055f
private const val SEAM = 0.014f
private const val GAP = 0.012f
private const val FOOTPRINT = 0.80f
private const val SINKS = 0.3f
private const val SINKS_MOST = 0.02f

/** A layer thinner than this share of a line of words is left without them. */
private const val READ_OVER = 0.8f

/** How much less than the page's width the least of them takes at either side, and how far off the middle they lie. */
private const val SLACK = 0.09f
private val ASIDE = floatArrayOf(0f, 0.012f, -0.008f, 0.006f, -0.014f)
