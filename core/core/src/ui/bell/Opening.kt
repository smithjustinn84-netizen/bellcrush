@file:Suppress("detekt.MagicNumber") // The opening's own beats, in seconds and in dp of the launch canvas.

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dev.justinsmith.bellcrush.ui.field
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.seconds

/** Where the bell stands as the app opens, and how long the opening is. */
object OpeningStage {
    /** Android's splash draws an icon with no background on a canvas this wide, and iOS's launch image matches it. */
    val Canvas = 288.dp

    /** A hand and the bell's foot on that canvas, in widths of it: whole, inside the circle Android keeps. */
    const val HAND = 0.25f
    const val FOOT = 0.79f

    /** The lights a little down, for the ground is black. */
    const val DIM = 0.12f

    /** From the launch screen's still picture to the bell standing on the name. */
    const val SECONDS = 1.1f

    /** When the bell hits the name: from its throw, as things fall. */
    val LANDS = RISES + THROWN_FOR * (1 + sqrt((TALL + THROW - FLAT) / THROW))
}

/**
 * The app's name, and [MarkBell] on it: up it shoots under the bell, throws it, and is pressed flat as the bell comes
 * down. At 0 of [seconds] it is the launch screen to the pixel, so one becomes the other unseen; from
 * [OpeningStage.SECONDS] on it stands. By [day] it is on the bell's own yellow, as the icon is, and small enough for a
 * card. It says nothing.
 */
@Composable
fun OpeningStage(name: String, seconds: () -> Float, modifier: Modifier = Modifier, day: Boolean = false) {
    val painter = rememberBellPainter()
    // In capitals, which are all as tall as each other: something to stand on.
    val words = rememberPressedWords(name.uppercase())
    val light = if (day) StageLight.day(MarkBell) else StageLight.night(MarkBell)
    val dim = if (day) 0f else OpeningStage.DIM
    Spacer(
        modifier.clearAndSetSemantics {}.drawBehind {
            val now = opening(seconds())
            val canvas = OpeningStage.Canvas.toPx()
            val stands = size.height / 2 + canvas * (OpeningStage.FOOT - 0.5f)
            val base = stands + FLAT.dp.toPx() + now.jolt.dp.toPx()
            val foot = Offset(size.width / 2, base - now.foot.dp.toPx())
            val width = min(canvas * 0.92f, size.width * 0.8f)
            val tall = now.letters.dp.toPx()
            val hand = canvas * OpeningStage.HAND
            if (day) with(painter) { drawThrown(MarkBell, now.pose, foot, hand, light.shadow, base) }
            with(words) { drawPressed(Offset((size.width - width) / 2, base - tall), width, tall, light.figures) }
            with(painter) { drawBell(MarkBell, now.pose, foot, hand, light.field.fill, dim) }
        },
    )
}

/** One moment of the opening, in dp over the name's foot: how tall its [letters] stand and where the bell's [foot]. */
@Immutable
internal class Opened(val letters: Float, val foot: Float, val jolt: Float, val pose: BellPose)

internal fun opening(seconds: Float): Opened {
    val rest = BellPose.awake(MarkBell)
    // Straight up from nothing, slowing as it tops out.
    val rising = (seconds / RISES).coerceIn(0f, 1f)
    val risen = TALL * (1 - (1 - rising) * (1 - rising))
    val since = seconds - RISES
    val flight = TALL + THROW * since * (2 * THROWN_FOR - since) / (THROWN_FOR * THROWN_FOR)
    val landed = seconds - OpeningStage.LANDS
    if (landed < 0f) {
        val foot = if (since <= 0f) max(FLAT, risen) else flight
        val up = if (foot > FLAT) eased(rising) else 0f
        val falling = (since / (OpeningStage.LANDS - RISES)).coerceIn(0f, 1f)
        return Opened(
            letters = if (since <= 0f) risen else min(TALL, flight),
            foot = foot,
            jolt = 0f,
            pose = rest.copy(
                lidLeft = rest.lidLeft * (1 - up),
                lidRight = rest.lidRight * (1 - up),
                browLift = rest.browLift + 0.18f * up,
                roll = 0f - 0.13f * sin(PI.toFloat() * falling),
                squash = 1 + 0.05f * up,
            ),
        )
    }
    val struck = exp(-landed * 8f)
    val settled = eased((landed - 0.18f) / 0.18f)
    val blink = sin(PI.toFloat() * ((landed - 0.30f) / 0.14f).coerceIn(0f, 1f))
    val pressed = FLAT * (1 - 0.35f * struck * cos(landed * 26f))
    return Opened(
        letters = pressed,
        foot = pressed,
        jolt = 9f * struck * cos(landed * 40f) * (if (landed == 0f) 0f else 1f),
        pose = rest.copy(
            lidLeft = max(rest.lidLeft * settled, blink),
            lidRight = max(rest.lidRight * settled, blink),
            browLift = rest.browLift + 0.18f * (1 - settled),
            squash = 1 - 0.15f * struck * cos(landed * 26f),
        ),
    )
}

/** How tall the name stands at its tallest, and pressed. */
private const val TALL = 128f
private const val FLAT = 25f

/** It is up in so long, and throws the bell this high over it, which takes so long; and then it falls. */
private const val RISES = 0.20f
private const val THROW = 16f
private const val THROWN_FOR = 0.11f
