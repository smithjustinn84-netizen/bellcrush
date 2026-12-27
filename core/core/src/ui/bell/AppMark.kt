package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.justinsmith.bellcrush.ui.field

/** The bell the app is known by, on its icon, its launch screen and its opening: a 16, the one most people start on. */
val MarkBell = BellBody(16.0)

/**
 * The app's icon, drawn where the app shows it itself: [MarkBell] on time pressed flat, on its own yellow; or [flat],
 * the same bell with no light on it, on black. `tools/render_icon_3d.py` makes the icons of the platforms from the very
 * same drawing (IconArtTest), so there is one bell and not two.
 */
@Composable
fun AppMark(modifier: Modifier = Modifier, flat: Boolean = false) {
    val painter = rememberBellPainter()
    val art = remember(painter) { MarkArt(painter) }
    Spacer(
        modifier.clipToBounds().clearAndSetSemantics {}.drawBehind {
            with(art) { if (flat) drawFlat(MarkAt.Icon) else drawIcon(MarkAt.Icon) }
        },
    )
}

/** Where the bell stands on a square picture: a hand and where its foot is, both in widths of the square. */
@Suppress("detekt.MagicNumber") // Each place is these two numbers.
internal enum class MarkAt(val hand: Float, val foot: Float) {
    /** All of an icon a platform rounds the corners of: whole, as big as the corners leave it. */
    Icon(0.32f, 0.85f),

    /** Android's adaptive icon, whose edge is cut off in whatever shape a launcher likes: whole, in the safe circle. */
    Adaptive(0.232f, 0.76f),

    /** A launch screen: whole, alone and in the middle, in the circle Android's keeps. */
    Launch(OpeningStage.HAND, OpeningStage.FOOT),
}

/** The app's icon in the layers the platforms ask for. */
internal class MarkArt(private val painter: BellPainter) {
    private val pose = BellPose.awake(MarkBell)
    private val day = StageLight.day(MarkBell)

    /** The whole icon, its yellow with it. */
    fun DrawScope.drawIcon(at: MarkAt) {
        drawRect(day.field.fill)
        drawFront(at, slab = day.figures, shadow = day.shadow, sky = day.field.fill)
    }

    /** What stands before the ground: what it throws on the wall ([shadow], if there is a wall), the slab, the bell. */
    fun DrawScope.drawFront(at: MarkAt, slab: Color?, shadow: Color?, sky: Color, dim: Float = 0f) {
        val foot = Offset(size.width / 2, size.height * at.foot)
        val hand = size.width * at.hand
        with(painter) {
            if (shadow != null) drawThrown(MarkBell, pose, foot, hand, shadow, floor = size.height)
            if (slab != null) {
                drawRect(slab, Offset(0f, foot.y), Size(size.width, size.height - foot.y))
                drawContact(foot, hand * MarkBell.girth)
            }
            drawBell(MarkBell, pose, foot, hand, sky, dim)
        }
    }

    /** The bell and the slab in one colour each and no light, the eyes left open to the ground. */
    fun DrawScope.drawFlat(at: MarkAt) {
        val night = StageLight.night(MarkBell)
        val foot = Offset(size.width / 2, size.height * at.foot)
        drawRect(night.field.fill)
        // Cut flat where it stands.
        clipRect(bottom = foot.y) {
            with(painter) {
                drawMark(MarkBell, pose, foot, size.width * at.hand, MarkBell.paint.body, night.field.fill)
            }
        }
        val gap = size.height * SLIT
        drawRect(MarkBell.paint.body, Offset(0f, foot.y + gap), Size(size.width, size.height - foot.y - gap))
    }

    private companion object {
        /** Between a flat bell and the flat slab it stands on, or they would be one shape. */
        const val SLIT = 0.022f
    }
}
