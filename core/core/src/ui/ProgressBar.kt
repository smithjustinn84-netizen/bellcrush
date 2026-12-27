package dev.justinsmith.bellcrush.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.justinsmith.bellcrush.platform.prefersReducedMotion

/**
 * A bar filled to [share] (0 to 1) in [color] over a quiet track, growing to each new share. With [growIn] it starts
 * empty and springs out to its share as it arrives (at once under reduced motion): for bars that come in with their
 * card, as the week's do in the Log. It says nothing to a screen reader: the words beside it carry the figures.
 */
@Composable
fun ProgressBar(share: Float, color: Color, modifier: Modifier = Modifier, growIn: Boolean = false) {
    val still = !growIn || prefersReducedMotion()
    var arrived by remember { mutableStateOf(still) }
    LaunchedEffect(Unit) { arrived = true }
    val spec: AnimationSpec<Float> = if (growIn) growSpring() else tween(Motion.ENTER_MILLIS, easing = EnterEasing)
    val shown by animateFloatAsState(if (arrived) share.coerceIn(0f, 1f) else 0f, spec)
    Spacer(
        modifier
            .fillMaxWidth()
            .height(Sizes.progressBar)
            .background(BellcrushTheme.palette.surfaceVariant)
            .drawBehind {
                // A spring may carry it a hair past its share: never past the track.
                drawRect(color, size = size.copy(width = size.width * shown.coerceIn(0f, 1f)))
            },
    )
}

/** The spring a bar grows in on: soft, landing with the slightest give. */
private fun growSpring(): AnimationSpec<Float> = spring(dampingRatio = GROW_DAMPING, stiffness = Spring.StiffnessLow)

private const val GROW_DAMPING = 0.8f

/**
 * A run of [count] laps, a stripe each, the first [done] filled in [color], the one under way after them
 * ([current]) as its outline, the rest [upcoming]: a program's days as strips rather than a bar. Past [MAX_LAPS] a lap
 * would be too thin to see, so it draws a [ProgressBar] of the same share instead. Decorative: its caller says
 * where it stands in words.
 */
@Composable
fun LapBar(
    count: Int,
    done: Int,
    color: Color,
    modifier: Modifier = Modifier,
    current: Boolean = true,
    upcoming: Color = BellcrushTheme.palette.surfaceVariant,
) {
    if (count > MAX_LAPS || count <= 0) {
        ProgressBar(if (count <= 0) 0f else done.toFloat() / count, color, modifier)
        return
    }
    Spacer(
        modifier
            .fillMaxWidth()
            .height(Sizes.lapBar)
            .drawBehind {
                val gap = Sizes.lapGap.toPx()
                val each = (size.width - gap * (count - 1)) / count
                val outline = Stroke(Sizes.hairline.toPx() * 2)
                repeat(count) { index ->
                    val left = index * (each + gap)
                    val lap = Size(each, size.height)
                    when {
                        index < done -> drawRect(color, Offset(left, 0f), lap)

                        index == done && current -> {
                            val inset = outline.width / 2
                            drawRect(
                                color,
                                Offset(left + inset, inset),
                                Size(each - outline.width, size.height - outline.width),
                                style = outline,
                            )
                        }

                        else -> drawRect(upcoming, Offset(left, 0f), lap)
                    }
                }
            },
    )
}

/** The most laps a [LapBar] draws one by one; a longer run is a [ProgressBar]. */
const val MAX_LAPS = 60
