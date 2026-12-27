package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.justinsmith.bellcrush.ui.BellcrushTheme

/**
 * A bell on its own, as large as the room it is given, with its foot at the foot of it: wide awake, or [asleep]; two of
 * them, side by side, for a [pair]. For a size in its place among others use a [BellRack], which keeps them to scale.
 * Drawn, not read: what holds it says the weight.
 */
@Composable
fun BellPortrait(
    body: BellBody,
    modifier: Modifier = Modifier,
    asleep: Boolean = false,
    pair: Boolean = false,
) {
    val painter = rememberBellPainter()
    val pose = remember(body, asleep) {
        BellPose.awake(body).let { if (asleep) it.copy(lidLeft = 1f, lidRight = 1f, gone = 0f, roll = LEANS) else it }
    }
    val sky = BellcrushTheme.palette.surface
    Spacer(
        modifier.clearAndSetSemantics {}.drawBehind {
            val across = if (pair) 2 else 1
            val hand = minOf(size.height / body.standing, size.width / (body.breadth * across))
            val wide = body.breadth * hand
            val floor = size.height / 2 + body.standing * hand / 2
            repeat(across) { i ->
                val x = size.width / 2 + wide * (i - (across - 1) / 2f)
                with(painter) { drawBell(body, pose, Offset(x, floor), hand, sky) }
            }
        },
    )
}

private const val LEANS = 0.055f
