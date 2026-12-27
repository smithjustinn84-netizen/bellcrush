@file:Suppress("detekt.MagicNumber") // The bell's own proportions, in hands and in balls: LivingBellShader.kt's.

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import dev.justinsmith.bellcrush.ui.BellPaint
import dev.justinsmith.bellcrush.ui.PhaseColors
import dev.justinsmith.bellcrush.ui.ShaderProgram
import dev.justinsmith.bellcrush.ui.set
import dev.justinsmith.bellcrush.ui.shaderProgram
import kotlinx.coroutines.flow.transform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** A painter of living bells for whoever holds it; one draws any number of them, one after another. */
@Composable
internal fun rememberBellPainter(): BellPainter {
    val solid = LocalSolidBells.current
    return remember(solid) { BellPainter(if (solid) shaderProgram(LIVING_BELL_SKSL) else null) }
}

/**
 * Whether bells are drawn solid where the platform can. A UI test's are flat, as an older Android's are: a solid one
 * is some millions of steps a frame, which a test has no graphics chip to take.
 */
val LocalSolidBells = staticCompositionLocalOf { true }

/**
 * Draws a [BellBody] in a [BellPose]: solid, by [LIVING_BELL_SKSL], or where the platform has no shaders (`program`
 * null, Android before 13) in flat shapes under the same light. Both stand on the same foot at the same size.
 */
internal class BellPainter(private val program: ShaderProgram?) {
    private val outline = Path()
    private val ring = Path()

    /**
     * [body] standing with its foot at [foot], a hand [hand] pixels wide. [sky] is what is behind it, which its steel
     * catches the edge of; [dim] is how low the lights are.
     */
    fun DrawScope.drawBell(
        body: BellBody,
        pose: BellPose,
        foot: Offset,
        hand: Float,
        sky: Color,
        dim: Float = 0f,
    ) {
        val unit = hand * body.girth
        val shader = program
        if (shader == null || unit * density.coerceAtLeast(1f) < SMALLEST_SOLID) {
            drawFlat(body, pose, foot, hand, dim)
            return
        }
        val crown = 1 / body.girth
        val wide = unit * max(2.7f, 2.8f * crown)
        val under = unit * 0.18f
        val tall = unit * (2.1f + 1.25f * crown) + under
        val box = Size(wide, tall)
        val ink = if (body.isIron) PhaseColors.onGround else PhaseColors.ink
        translate(foot.x - wide / 2, foot.y - tall + under) {
            with(shader) {
                set("at", wide / 2, tall - under)
                set("unit", unit)
                set("turn", pose.yaw, pose.pitch, pose.roll, pose.squash)
                set("brow", pose.browLift, 0f, 0f, crown)
                set("tipped", cos(pose.browTip), sin(pose.browTip), cos(pose.browNod), sin(pose.browNod))
                set("eyes", pose.lidLeft, pose.lidRight, pose.slant, 0f)
                set("gaze", pose.lookX, pose.lookY, pose.from, pose.gone)
                set("dim", dim)
                set("paint", if (body.isIron) IRON else body.paint.body)
                set("shade", body.paint.inShade)
                set("ink", ink)
                set("sky", sky)
            }
            drawRect(shader.brush(), size = box)
        }
    }

    /**
     * [body] on its way down to [foot], or there: awake in the air, and asleep once it is down, each its own way by its
     * [place] in the row; with no place it stays awake.
     */
    fun DrawScope.drawFalling(body: BellBody, place: Int?, foot: Offset, hand: Float, fall: Fall) {
        if (fall.lift > SEEN) return
        val awake = BellPose.awake(body)
        val pose = if (place == null || fall.lift > 0f) awake else awake.asleep(place)
        drawBell(
            body,
            pose.copy(squash = fall.squash),
            foot.copy(y = foot.y - fall.lift * hand),
            hand,
            Color.Transparent,
        )
    }

    /** The bell all in [color], the window of its handle open: what it throws on the wall. */
    fun DrawScope.drawSilhouette(body: BellBody, pose: BellPose, foot: Offset, hand: Float, color: Color) {
        val unit = hand * body.girth
        withTransform({
            translate(foot.x, foot.y)
            rotate(pose.roll * DEGREES, Offset.Zero)
            scale(1 / sqrt(pose.squash), pose.squash, Offset.Zero)
        }) {
            shapeHandle(unit, hand, pose)
            outline.rewind()
            outline.addOval(Rect(Offset(0f, -unit * FOOT), unit))
            // One shape, or a thin colour would show where the ball is let into the handle.
            outline.op(ring, outline, PathOperation.Union)
            // Flat where it stands, as the bell is.
            clipRect(-hand * WIDEST, -hand * TALLEST, hand * WIDEST, 0f) { drawPath(outline, color) }
        }
    }

    /** What the bell throws on a wall behind it, lit from high on the left: up it and to the right from its [floor]. */
    @Suppress("detekt.LongParameterList") // A bell where it stands, and the wall.
    fun DrawScope.drawThrown(body: BellBody, pose: BellPose, foot: Offset, hand: Float, shadow: Color, floor: Float) =
        withTransform({ transform(leaning(floor)) }) { drawSilhouette(body, pose, foot, hand, shadow) }

    /** What a ball [unit] round keeps the light from on whatever it stands on at [foot]. */
    fun DrawScope.drawContact(foot: Offset, unit: Float) = scale(1f, CONTACT_FLAT, foot) {
        drawCircle(
            Brush.radialGradient(
                0f to Color.Black.copy(alpha = CONTACT),
                CONTACT_CORE to Color.Black.copy(alpha = CONTACT),
                1f to Color.Transparent,
                center = foot,
                radius = unit,
            ),
            unit,
            foot,
        )
    }

    /** The bell as a mark: its shape all in [color], and its eyes in [ink]. */
    @Suppress("detekt.LongParameterList") // A bell where it stands, and two colours.
    fun DrawScope.drawMark(body: BellBody, pose: BellPose, foot: Offset, hand: Float, color: Color, ink: Color) {
        val unit = hand * body.girth
        drawSilhouette(body, pose, foot, hand, color)
        val middle = foot - Offset(0f, unit * FOOT)
        drawEye(pose, middle, unit, hand, left = true, ink)
        drawEye(pose, middle, unit, hand, left = false, ink)
    }

    /**
     * The handle as [LIVING_BELL_SKSL] has it seen from the front: a frame that flares as it comes down to the ball and
     * is turned in under itself there, with a window in it.
     */
    private fun shapeHandle(unit: Float, hand: Float, pose: BellPose) {
        val middle = -unit * 2 * FOOT - hand * pose.browLift
        fun up(hands: Float) = middle - hands * hand
        ring.rewind()
        ring.fillType = PathFillType.EvenOdd
        ring.moveTo(-0.34f * hand, up(0.845f))
        for (side in SIDES) {
            fun out(hands: Float) = side * hands * hand
            if (side > 0) {
                ring.lineTo(out(0.34f), up(0.845f))
                ring.cubicTo(out(0.62f), up(0.845f), out(0.84f), up(0.63f), out(0.848f), up(0.36f))
                ring.cubicTo(out(0.852f), up(0.20f), out(0.96f), up(0.06f), out(0.96f), up(-0.16f))
                ring.cubicTo(out(0.96f), up(-0.46f), out(0.72f), up(-0.705f), out(0.42f), up(-0.705f))
            } else {
                ring.lineTo(out(0.42f), up(-0.705f))
                ring.cubicTo(out(0.72f), up(-0.705f), out(0.96f), up(-0.46f), out(0.96f), up(-0.16f))
                ring.cubicTo(out(0.96f), up(0.06f), out(0.852f), up(0.20f), out(0.848f), up(0.36f))
                ring.cubicTo(out(0.84f), up(0.63f), out(0.62f), up(0.845f), out(0.34f), up(0.845f))
            }
        }
        ring.close()
        val window = Rect(-0.47f * hand, up(0.475f), 0.47f * hand, up(-0.215f))
        ring.addRoundRect(RoundRect(window, CornerRadius(hand * 0.14f)))
    }

    private fun DrawScope.drawFlat(body: BellBody, pose: BellPose, foot: Offset, hand: Float, dim: Float) {
        val unit = hand * body.girth
        val middle = Offset(0f, -unit * 0.86f)
        val low = 1 - 0.25f * dim
        fun lit(color: Color) = lerp(Color.Black, color, low)
        withTransform({
            translate(foot.x, foot.y)
            rotate(pose.roll * DEGREES, Offset.Zero)
            scale(1 / sqrt(pose.squash), pose.squash, Offset.Zero)
        }) {
            shapeHandle(unit, hand, pose)
            val top = middle.y - unit * 0.86f - hand * (0.86f + pose.browLift)
            drawPath(
                ring,
                Brush.verticalGradient(
                    0f to lit(STEEL_LIT),
                    0.3f to lit(STEEL),
                    0.42f to lit(STEEL_DARK),
                    1f to lit(STEEL),
                    startY = top,
                    endY = middle.y - unit * 0.7f,
                ),
            )
            outline.rewind()
            outline.addOval(Rect(middle, unit))
            clipRect(bottom = 0f, left = -unit, right = unit, top = middle.y - unit) {
                val paint = if (body.isIron) IRON else body.paint.body
                val shade = lit(body.paint.inShade)
                // With the lights down it is the paint's own deeper hue that shows, not a dirtier one.
                val shown = lit(lerp(paint, body.paint.inShade, 0.3f * dim))
                val bright = lit(lerp(paint, Color.White, 0.22f * (1 - 0.7f * dim)))
                drawPath(outline, roundedBy(bright, shown, shade, middle, unit))
                drawPath(outline, rimmedBy(shade, middle, unit))
            }
            val ink = lit(if (body.isIron) PhaseColors.onGround else PhaseColors.ink)
            drawEye(pose, middle, unit, hand, left = true, ink)
            drawEye(pose, middle, unit, hand, left = false, ink)
        }
    }

    /** The light on a ball of [paint], from high on the left, where it is [bright], round to its [shade]. */
    private fun roundedBy(
        bright: Color,
        paint: Color,
        shade: Color,
        middle: Offset,
        unit: Float,
    ) = Brush.radialGradient(
        0f to bright,
        0.45f to paint,
        0.62f to paint,
        1f to shade,
        center = middle + Offset(-unit * 0.36f, -unit * 0.40f),
        radius = unit * 1.62f,
    )

    /** Its edge turning away all round, which is what parts it from a wall of the same paint. */
    private fun rimmedBy(shade: Color, middle: Offset, unit: Float) = Brush.radialGradient(
        0.80f to shade.copy(alpha = 0f),
        1f to shade.copy(alpha = 0.75f),
        center = middle,
        radius = unit,
    )

    @Suppress("detekt.LongParameterList") // Where an eye goes on a bell, and which.
    private fun DrawScope.drawEye(pose: BellPose, middle: Offset, unit: Float, hand: Float, left: Boolean, ink: Color) {
        val radius = hand * 0.215f
        val side = if (left) -1f else 1f
        val lid = if (left) pose.lidLeft else pose.lidRight
        val at = middle + Offset(
            side * hand * 0.262f + pose.lookX * hand * 0.05f + pose.yaw * unit * 0.8f,
            -(unit * 0.40f - hand * 0.10f) - pose.lookY * hand * 0.05f,
        )
        if (lid >= 0.9f) {
            val half = radius * 0.92f
            drawRect(ink, at + Offset(-half, radius * 0.62f), Size(half * 2, hand * 0.052f))
            return
        }
        rotate(-side * pose.slant * DEGREES, at) {
            clipRect(
                at.x - radius * 1.5f,
                at.y - radius * 1.04f * (1 - 2 * lid),
                at.x + radius * 1.5f,
                at.y + radius * 1.5f,
            ) {
                drawArc(
                    ink,
                    startAngle = (pose.from + pose.gone) * 360f - 90f + side * pose.slant * DEGREES,
                    sweepAngle = (1 - pose.gone) * 360f,
                    useCenter = true,
                    topLeft = at - Offset(radius, radius),
                    size = Size(radius * 2, radius * 2),
                )
            }
        }
    }

    companion object {
        /** The light is above and to the left, so what stands on the [floor] is thrown up the wall and to the right. */
        fun leaning(floor: Float): Matrix = Matrix().apply {
            this[1, 0] = -LEAN
            this[1, 1] = THROWN_TALL
            this[3, 0] = LEAN * floor
            this[3, 1] = floor * (1 - THROWN_TALL)
        }

        private val SIDES = intArrayOf(1, -1)

        /** Taller and wider than any bell is, in hands. */
        private const val TALLEST = 6f
        private const val WIDEST = 3f

        private const val LEAN = 0.62f
        private const val THROWN_TALL = 0.94f
        private const val CONTACT = 0.55f
        private const val CONTACT_CORE = 0.35f
        private const val CONTACT_FLAT = 0.16f
        private const val DEGREES = 180f / PI.toFloat()

        /** How far under the ball's middle its flat foot is, in balls. */
        private const val FOOT = 0.86f

        /** A ball smaller than this many pixels round is drawn flat: nothing of the light would be seen on it. */
        private const val SMALLEST_SOLID = 11f
        private val IRON = Color(0xFF1C1D21)
        private val STEEL_LIT = Color(0xFFD5D8DE)
        private val STEEL = Color(0xFF7C818B)
        private val STEEL_DARK = Color(0xFF2B2D33)
    }
}

/** No competition colour: bare black iron, whose eyes are light. */
internal val BellBody.isIron: Boolean get() = paint.body == BellPaintIron

private val BellPaintIron = BellPaint.Iron.body
