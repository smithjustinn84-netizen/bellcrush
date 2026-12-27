@file:Suppress("detekt.MagicNumber") // The proportions of ten figures, each used once: a name would say no more.

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * What stands on a number, for the number to give under: a ball [half] as wide as it is, its middle at [centre],
 * [sink] deep in the tops.
 */
internal class Load(val centre: Float, val half: Float, val sink: Float)

/**
 * The app's own figures: ten heavy blocks with windows in them, and a colon. They are drawn for the box they are given
 * and never stretched to it, so they fill any width at any height; pressed flatter, their bars keep their iron
 * and it is the windows that close, until a figure is a bar.
 *
 * One of these belongs to one place that draws it: it keeps the path and the outlines it draws with.
 */
internal class Figures {
    private val outline = Outline()
    private val window = Outline()
    private val otherWindow = Outline()
    private val path = Path().apply { fillType = PathFillType.EvenOdd }

    /**
     * [text], its digits and colons, filling [width] by [height] with its feet at [base] and its left side at [left].
     * [shut] closes the windows, from 0, as the figures are drawn, to 1, one solid bar. The path is this one's own:
     * it stands until the next is asked for.
     */
    @Suppress("detekt.LongParameterList") // A box, and what is done to what fills it.
    fun path(
        text: String,
        left: Float,
        base: Float,
        width: Float,
        height: Float,
        shut: Float = 0f,
        load: Load? = null,
    ): Path {
        path.rewind()
        path.fillType = PathFillType.EvenOdd
        if (text.isEmpty() || width <= 0f || height <= 0f) return path
        val gap = min(width * GAP, height * 0.10f + width * 0.008f) * (1 - shut)
        val share = (width - gap * (text.length - 1)) / text.sumOf { advance(it).toDouble() }.toFloat()
        var at = left
        for ((i, figure) in text.withIndex()) {
            val wide = share * advance(figure)
            cut(figure, wide, height, shut)
            // Shut, the figures are one bar: only its own two ends are turned.
            if (shut > 0f) outline.settle(shut, wide, height, first = i == 0, last = i == text.lastIndex)
            val bend = Bend(at, wide, base, height, load, width * 0.03f, gap * 0.4f)
            bend.add(outline)
            bend.add(window)
            bend.add(otherWindow)
            at += wide + gap
        }
        return path
    }

    /** Puts an outline into the path where its figure stands, giving under the load. */
    private inner class Bend(
        val left: Float,
        val wide: Float,
        val base: Float,
        val height: Float,
        val load: Load?,
        val step: Float,
        val spare: Float,
    ) {
        /** How far its sides go out, of their way from its middle: never into the figure next to it. */
        private val spread = if (load == null) 0f else min(load.sink / height * 0.35f, spare / (wide / 2))

        fun add(outline: Outline) {
            var first = true
            outline.walk(step) { x, y ->
                val up = height - y
                val share = (up / height).coerceIn(0f, 1f)
                val px = bentX(left + x, share)
                val py = base - up + given(left + x, share)
                if (first) path.moveTo(px, py) else path.lineTo(px, py)
                first = false
            }
            if (!first) path.close()
        }

        /**
         * How far down a point is pressed: in the tops the ball's own curve, and just past it a lip that is pushed up.
         * Deeper in, the weight has spread: the give is wider than the ball, and has no edge to show in a window.
         */
        private fun given(x: Float, share: Float): Float {
            val on = load ?: return 0f
            val off = abs(x - on.centre) / on.half
            val cup = max(0f, 1 - off * off * 0.92f)
            val lip = 0.1f * exp(-((off - 1.12f) / 0.16f).pow(2))
            val top = eased((share - 0.72f) / 0.28f)
            val deep = 1 - eased(off / 1.75f)
            return on.sink * (deep + (cup - lip - deep) * top) * share.pow(1.7f)
        }

        /** The iron pressed out of the top goes to the sides. */
        private fun bentX(x: Float, share: Float): Float {
            if (spread == 0f) return x
            return x + (x - left - wide / 2) * spread * sin(PI.toFloat() * share)
        }
    }

    private fun cut(figure: Char, w: Float, h: Float, shut: Float) {
        outline.clear()
        window.clear()
        otherWindow.clear()
        val cut = Cut(w, h, shut)
        when (figure) {
            '0' -> cut.zero()
            '1' -> cut.one()
            '2' -> cut.two()
            '3' -> cut.three()
            '4' -> cut.four()
            '5' -> cut.five()
            '6' -> cut.six()
            '7' -> cut.seven()
            '8' -> cut.eight()
            '9' -> cut.nine()
            ':' -> cut.colon()
        }
    }

    /** One figure's measures in a box of [w] by [h], and how each is cut from them. y runs down from the top. */
    @Suppress("detekt.TooManyFunctions") // Ten figures and a colon.
    private inner class Cut(val w: Float, val h: Float, val shut: Float) {
        /** 1 for a figure lying flatter than it is wide, 0 for one that stands. */
        val flat = eased((0.95f - h / w) / 0.55f)

        /** The stem's width and the bar's: a figure is two of the one across and three of the other down. */
        val stem = w * (0.355f + 0.02f * flat)
        val bar = softMin(0.335f * w, 0.262f * h, 0.1f * w).let { it + (h / 3 - it) * shut }

        /** What is left between two bars: a window's height. */
        val gap = max((h - 3 * bar) / 2, 0f)
        val bowl = min(0.47f * w, (0.4f + 0.08f * flat) * h)
        val inner = min((w - 2 * stem) / 2, gap / 2) * 0.92f

        /** A cut end's corner, and one hardly turned. */
        val end = min(0.1f * w, 0.14f * h)
        val sharp = 0.012f * w

        // The four edges between bars and windows, from the top.
        val y1 = bar
        val y2 = bar + gap
        val y3 = 2 * bar + gap
        val y4 = 2 * bar + 2 * gap
        val far = w - stem

        /** How far an open bowl's end hooks back into its window, and the corner over it. */
        val hook = (gap * 0.62f * (1 - flat)).let { it * eased((it / end - 0.35f) / 0.5f) }

        /** Where the bar begins to thicken into its hook: at it, or for a small one all along, or it is a nick. */
        val swell = stem + (far - inner - stem) * (1 - eased(hook / end))

        /** Lying flat a bowl has no hook, only the round end of its bar: a step too small to be one would be a nick. */
        val hooked = hook > 0.5f
        val hookCorner = if (hook > end) bowl else min(bowl, bar / 2)
        val blunt = min(bowl, bar / 2)

        // The waist of a 3 and an 8.
        val waist = min(0.085f * w, 0.1f * h) * (1 - shut)
        val waistTall = min(bar * 0.72f, 0.16f * h)

        private fun Outline.window(top: Float, foot: Float) {
            if (foot - top < 0.2f) return
            val r = min((w - 2 * stem) / 2, (foot - top) / 2) * 0.92f
            to(stem, top, r).to(stem, foot, r).to(far, foot, r).to(far, top, r)
        }

        private fun Outline.waistRight() = to(w, h / 2 - waistTall, waistTall * 0.9f)
            .to(w - waist, h / 2, waistTall * 0.55f)
            .to(w, h / 2 + waistTall, waistTall * 0.9f)

        private fun Outline.hookAtTop() = if (hooked) {
            to(far, y1, inner).to(swell, y1, inner)
                .to(stem, y1 + hook, end * 0.6f).to(0f, y1 + hook, end).to(0f, 0f, hookCorner)
        } else {
            to(far, y1, inner).to(0f, y1, blunt).to(0f, 0f, blunt)
        }

        private fun Outline.hookAtFoot() = if (hooked) {
            to(0f, h, hookCorner).to(0f, y4 - hook, end)
                .to(stem, y4 - hook, end * 0.6f).to(swell, y4, inner).to(far, y4, inner)
        } else {
            to(0f, h, blunt).to(0f, y4, blunt).to(far, y4, inner)
        }

        fun zero() {
            outline.to(0f, 0f, bowl).to(w, 0f, bowl).to(w, h, bowl).to(0f, h, bowl)
            val top = bar + (h / 2 - bar) * shut
            window.window(top, h - top)
        }

        fun eight() {
            outline.to(0f, 0f, bowl * 0.92f).to(w, 0f, bowl * 0.92f).waistRight()
                .to(w, h, bowl).to(0f, h, bowl)
                .to(0f, h / 2 + waistTall, waistTall * 0.9f)
                .to(waist, h / 2, waistTall * 0.55f)
                .to(0f, h / 2 - waistTall, waistTall * 0.9f)
            window.window(y1, y2)
            otherWindow.window(y3, y4)
        }

        fun six() {
            outline.to(0f, 0f, bowl)
            if (hooked) {
                outline.to(w, 0f, hookCorner).to(w, y1 + hook, end)
                    .to(far, y1 + hook, end * 0.6f).to(w - swell, y1, inner)
            } else {
                outline.to(w, 0f, blunt).to(w, y1, blunt)
            }
            outline.to(stem, y1, inner).to(stem, y2, sharp)
                .to(w, y2, bowl * 0.8f).to(w, h, bowl).to(0f, h, bowl)
            window.window(y3, y4)
        }

        fun nine() {
            outline.to(w, h, bowl).hookAtFoot().to(far, y3, sharp)
                .to(0f, y3, bowl * 0.8f).to(0f, 0f, bowl).to(w, 0f, bowl)
            window.window(y1, y2)
        }

        fun three() {
            val tongue = 0.3f * w
            outline.to(w, 0f, bowl).waistRight().to(w, h, bowl).hookAtFoot()
                .to(far, y3, inner).to(tongue, y3, end / 2).to(tongue, y2, end / 2).to(far, y2, inner)
                .hookAtTop()
        }

        fun two() {
            val lean = bar * 0.1f * (1 - flat)
            val foldX = stem * (1 - flat * 0.45f)
            outline.to(w, 0f, bowl).to(w, y3 - lean, bowl * 0.9f)
                .to(foldX, y4 + (y3 - y4) * flat, end * 0.4f + (inner - end * 0.4f) * flat)
                .to(foldX, y4, sharp + inner * flat)
                .to(w, y4, end).to(w, h, end).to(0f, h, end)
                .to(0f, y2 + lean, bowl * 0.9f).to(far, y2, min(inner, gap / 2))
                .hookAtTop()
        }

        fun five() {
            outline.to(0f, 0f, end).to(w, 0f, end).to(w, y1, end)
                .to(stem, y1, min(inner, end * 0.4f + inner * flat)).to(stem, y2, min(inner, sharp + inner * flat))
                .to(w, y2, bowl).to(w, h, bowl).hookAtFoot()
                .to(far, y3, inner).to(0f, y3, end)
        }

        fun four() {
            val foot = h - softMin(0.3f * h, bar * 1.15f, 0.1f * w) * (1 - shut)
            val head = foot - bar - (foot - bar) * 0.5f * shut
            val right = w * 0.94f
            val post = right - stem * 1.05f
            outline.to(max(w * 0.4f, post - h * 1.5f), 0f, end).to(right, 0f, end)
                .to(right, head, sharp).to(w, head, end * 0.6f).to(w, foot, end * 0.6f).to(right, foot, sharp)
                .to(right, h, end).to(post, h, end).to(post, foot, sharp)
                .to(0f, foot, end).to(0f, head - min(bar, head) * 0.12f, end)
            if (head > bar / 2 && shut < 0.6f) {
                val corner = stem * 0.86f
                window.to(corner + (post - corner) * 0.2f * flat, head, min(inner, end))
                    .to(post, min(head * 0.42f, head - 1f), end * 0.2f)
                    .to(post, head, min(inner, end))
            }
        }

        fun seven() {
            val lean = min(0.3f * w, 0.62f * h)
            val open = max(0f, 1 - 1.6f * shut)
            val under = y1 + (h - y1) * shut
            outline.to(0f, 0f, end).to(w, 0f, end).to(w, bar * 0.95f, end * 1.4f)
                .to(w - lean * open, h, end).to((w - lean - stem * (1.12f + 0.35f * flat)) * open, h, end)
                .to((w - stem * 1.15f) * (1 - shut), under, end * 0.4f).to(0f, under, end)
        }

        /** Standing, a stem and its flag; the flatter it lies, the more of a foot it has to be known by. */
        fun one() {
            val foot = eased((1.05f - h / w * 0.62f) / 0.75f)
            val thick = w * 0.72f
            val right = w - 0.1f * w * foot * (1 - shut)
            val leftSide = (w - thick - 0.1f * w * foot) * (1 - shut)
            val flag = min(0.2f * h, 0.5f * w) * (1 - shut)
            val step = h - bar * 0.86f
            outline.to(leftSide + thick * 0.1f * (1 - shut), 0f, end * 1.2f).to(right, 0f, end)
            if (foot < 0.05f) {
                outline.to(right, h, end).to(leftSide, h, end)
            } else {
                outline.to(right, step, sharp).to(w, step, end * 0.7f).to(w, h, end)
                    .to(0f, h, end).to(0f, step, end * 0.7f).to(leftSide, step, sharp)
            }
            // Shut, the flag folds into the middle of the side, clear of the corners the bar is turned at.
            fun fold(y: Float) = y + (h / 2 - y) * shut
            outline.to(leftSide, fold(flag + bar * 0.55f), sharp).to(0f, fold(flag + bar * 0.62f), end * 0.7f)
                .to(0f, fold(flag), end)
        }

        fun colon() {
            val dot = min(w * 0.92f, h * 0.3f)
            val x = (w - dot) / 2
            outline.dot(x, h * 0.3f - dot / 2, dot)
            window.dot(x, h * 0.74f - dot / 2, dot)
        }

        private fun Outline.dot(x: Float, y: Float, across: Float) {
            val r = across * 0.47f
            to(x, y, r).to(x + across, y, r).to(x + across, y + across, r).to(x, y + across, r)
        }
    }

    companion object {
        /** The room between two figures, as a share of the number's width. */
        private const val GAP = 0.028f

        /** How wide [figure] stands beside another. */
        fun advance(figure: Char): Float = when (figure) {
            '1' -> 0.66f
            ':' -> 0.34f
            else -> 1f
        }
    }
}

/** The smaller of [a] and [b], rounded off where they meet over [over], so a measure has no kink as a box changes. */
private fun softMin(a: Float, b: Float, over: Float): Float {
    val near = max(over - abs(a - b), 0f) / over
    return min(a, b) - near * near * over / 4
}

/** Smooth from 0 to 1. */
internal fun eased(share: Float): Float = share.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
