@file:Suppress("detekt.MagicNumber") // A face small enough for a switch, in shares of its ball.

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.ui.Motion

/**
 * The coach as the thumb of a switch: a ball of [paint] with its two clocks for eyes in [ink]. [awake] is on; off, its
 * eyes are shut. It rolls over as it goes from one to the other.
 */
@Composable
internal fun BellThumb(awake: Boolean, paint: Color, ink: Color, modifier: Modifier = Modifier) {
    val still = prefersReducedMotion()
    val on by animateFloatAsState(if (awake) 1f else 0f, tween(Motion.STATE_MILLIS), label = "roll")
    Spacer(
        modifier.drawBehind {
            drawCircle(paint)
            // Halfway over it is asleep or awake: its face is out of sight there, near enough.
            rotate(if (still) 0f else 360f * on) { drawFace(on > 0.5f, ink) }
        },
    )
}

private fun DrawScope.drawFace(awake: Boolean, ink: Color) {
    val ball = size.minDimension / 2
    val eye = ball * 0.31f
    for (side in intArrayOf(-1, 1)) {
        val at = center + Offset(side * ball * 0.40f, -ball * 0.10f)
        if (awake) {
            drawArc(ink, 0f, 270f, useCenter = true, at - Offset(eye, eye), Size(eye * 2, eye * 2))
        } else {
            val tall = ball * 0.14f
            drawRect(ink, at + Offset(-eye, eye * 0.4f), Size(eye * 2, tall))
        }
    }
}
