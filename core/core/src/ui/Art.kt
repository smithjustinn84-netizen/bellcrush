package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

// What a field is drawn with when no bell stands on it: an interval workout's own shape, and a joint's range.

/** A stretch of a workout as [IntervalArt] draws it: how [long] it is beside the others, and whether it is [work]. */
@Immutable
data class ArtBar(val long: Float, val work: Boolean)

/**
 * A workout's shape as large as the field takes it: a tall bar for each stretch of work, in the field's ink, and a low
 * one pressed into it for each rest, standing at [foot] of the way down and [tall] of that height, from [from] of the
 * way across, and running [out] past the field's end, or with 1 just reaching it. For conditioning.
 */
@Composable
fun IntervalArt(
    field: Field,
    modifier: Modifier = Modifier,
    bars: List<ArtBar> = PlainBars,
    foot: Float = 1f,
    from: Float = 0f,
    out: Float = BARS_OUT,
    tall: Float = WORK_TALL,
) {
    Spacer(
        modifier.fillMaxSize().clipToBounds().drawBehind {
            val shown = bars.take(MOST_BARS)
            val seam = Sizes.seam.toPx()
            val room = size.width * (1f - from)
            // No bar takes more than its share, or a workout of one long round would fill the field with it.
            val long = maxOf(shown.sumOf { it.long.toDouble() }.toFloat() / out, shown.maxOf { it.long } / BAR_MOST)
            val floor = size.height * foot
            val work = floor * tall
            var x = size.width * from
            shown.forEach { bar ->
                val across = room * bar.long / long
                val high = if (bar.work) work else work * REST_TALL
                drawRect(
                    if (bar.work) field.ink else field.inset,
                    Offset(x, floor - high),
                    Size((across - seam).coerceAtLeast(1f), high),
                )
                x += across
            }
        },
    )
}

/** Work and rest by turns, for a field that stands for conditioning and no one workout. */
private val PlainBars = List(MOST_BARS) { ArtBar(1f, work = it % 2 == 0) }

private const val MOST_BARS = 9

/** The bars run this far past the field's end, of its width. */
private const val BARS_OUT = 1.08f
private const val BAR_MOST = 0.4f

private const val WORK_TALL = 0.72f
private const val REST_TALL = 0.33f
