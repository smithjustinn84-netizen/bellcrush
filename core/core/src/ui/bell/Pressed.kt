package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Spacing
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A number in the app's own figures, cut to fill whatever room it is given: short and wide for a little time, tall for
 * a lot. [text] is digits and colons. Drawn, not read: whatever holds it says it.
 */
@Composable
fun PressedFigures(text: String, color: Color, modifier: Modifier = Modifier) {
    val figures = remember { Figures() }
    Spacer(
        modifier.clearAndSetSemantics {}.drawBehind {
            drawPath(figures.path(text, 0f, size.height, size.width, size.height), color)
        },
    )
}

/** How wide [text] stands at [height] in the figures' own proportions. */
fun pressedWidth(text: String, height: Dp): Dp =
    height * (text.sumOf { Figures.advance(it).toDouble() }.toFloat() * OWN_WIDTH + (text.length - 1) * OWN_GAP)

private const val OWN_WIDTH = 0.92f
private const val OWN_GAP = 0.08f

/**
 * A name cut to the width it is given and as tall as [height]: a heavy thing's is pressed flat, a light one's stands.
 * It is set in the poster's wide face or the numbers' tall one, whichever has to give less to fill its room. What hangs
 * under the line hangs under it. Read as the words it is.
 */
@Composable
fun PressedName(name: String, height: Dp, color: Color, modifier: Modifier = Modifier) {
    val words = rememberPressedWords(name)
    val hangs = name.any { it in HANGING }
    Spacer(
        modifier
            .layout { measurable, constraints ->
                val width = constraints.maxWidth
                val tall = words.standing(width.toFloat(), height.toPx())
                val room = Constraints.fixed(width, (tall * if (hangs) 1 + HANGS / CAPITALS else 1f).roundToInt())
                val placeable = measurable.measure(room)
                layout(room.maxWidth, room.maxHeight) { placeable.place(0, 0) }
            }
            .clearAndSetSemantics { text = AnnotatedString(name) }
            .drawBehind {
                with(words) { drawPressed(Offset.Zero, size.width, standing(size.width, height.toPx()), color) }
            },
    )
}

@Composable
internal fun rememberPressedWords(name: String): PressedWords {
    val measurer = rememberTextMeasurer()
    val type = BellcrushTheme.type
    val density = LocalDensity.current
    // Measured at one size whatever the system's text is: it is cut to its room either way.
    return remember(name, type, density) {
        val faces = listOf(type.poster, type.stat).map {
            measurer.measure(name, it.copy(fontSize = DRAWN_AT.sp), softWrap = false, maxLines = 1)
        }
        PressedWords(faces, with(density) { DRAWN_AT.sp.toPx() })
    }
}

/** One name in its two [faces], each drawn [em] pixels large. */
internal class PressedWords(private val faces: List<TextLayoutResult>, private val em: Float) {
    /** How tall the name stands in [width]: as [asked], unless it is so long that it would be squeezed past reading. */
    fun standing(width: Float, asked: Float): Float =
        min(asked, width / (faces.minOf { it.size.width } / (em * CAPITALS) * NARROWEST))

    /** The name with its capitals filling [width] by [height] from [at]. */
    fun DrawScope.drawPressed(at: Offset, width: Float, height: Float, color: Color) {
        if (height <= 0f) return
        val down = height / (em * CAPITALS)
        val drawn = faces.minBy { abs(ln(width / it.size.width / down)) }
        withTransform({
            translate(at.x, at.y)
            scale(width / drawn.size.width, down, Offset.Zero)
            translate(0f, em * CAPITALS - drawn.firstBaseline)
        }) { drawText(drawn, color) }
    }
}

/** The size a name is measured at, and of an em how tall its capitals are and how far its tails hang. */
private const val DRAWN_AT = 40
private const val CAPITALS = 0.711f
private const val HANGS = 0.17f

/** In a picture the bell is what is looked at: its number gives way to it. */
private const val LEAST_IN_A_PICTURE = 0.235f

/** The narrowest a letter is cut, in its own width. */
private const val NARROWEST = 0.68f
private const val HANGING = "gjpqy,;()"

/**
 * The stage in small, for a tile of a list or a picture: [body] on [figures], or [asleep] on them with the lights down;
 * handle and all where it is to be [whole], and over the [pile] of what was done to come to them; from wall to
 * wall where it [fills] what it is given. It holds still.
 */
@Composable
fun StageStill(
    body: BellBody,
    figures: String,
    modifier: Modifier = Modifier,
    asleep: Boolean = false,
    pair: Boolean = false,
    whole: Boolean = false,
    pile: StagePile? = null,
    fills: Boolean = false,
) {
    val painter = rememberBellPainter()
    val drawing = remember(painter) { StageDrawing(painter) }
    val scene = remember(body, figures, asleep, pair, whole, pile, fills) {
        StageScene(
            body,
            if (asleep) Press.Asleep else Press.Standing,
            of = 1,
            light = if (asleep) StageLight.night(body) else StageLight.day(body),
            figures = figures.ifEmpty { "0" },
            pair = pair,
            through = if (figures.isEmpty()) 1f else 0f,
            whole = whole,
            least = LEAST_IN_A_PICTURE,
            pile = pile,
            fills = fills,
        )
    }
    val low = scene.light.dim
    Spacer(
        modifier.clipToBounds().stageLight(body) { low }.clearAndSetSemantics {}.drawBehind {
            with(drawing) { drawStage(scene, 0f, 0f, low, size.height - Spacing.space4.toPx(), 0f, still = true) }
        },
    )
}
