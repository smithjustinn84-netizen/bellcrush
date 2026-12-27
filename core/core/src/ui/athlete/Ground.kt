package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The floor under the athlete: a pool of light it stands in, and the shadow it casts there. The shadow is each part's
 * own soft patch, darker and sharper the nearer it is to the floor, so a planted foot is plainly planted and a raised
 * one plainly isn't. From above the floor is z = 0; else y = 0. Makes nothing as it runs.
 */
@Suppress("detekt.MagicNumber") // Light's shares, and how fine a floor is.
internal class Ground(private val fromAbove: Boolean, private val cell: Float) {
    /** Each part casting a shadow, as from here to there: across the floor, along it, and how high, then its radius. */
    private val parts = FloatArray(MOST * STRIDE)
    private var count = 0
    private var slopeX = 0f
    private var slopeY = 0f

    fun clear(camera: Camera) {
        count = 0
        // Away from the key light, which is over the viewer's left shoulder.
        slopeX = camera.across.x * 0.26f - camera.back.x * 0.12f
        slopeY = if (fromAbove) {
            camera.across.y * 0.26f - camera.back.y * 0.12f
        } else {
            camera.across.z * 0.26f - camera.back.z * 0.12f
        }
    }

    /** A part from [from] to [to], [radius] thick. */
    fun cast(from: Vec, to: Vec, radius: Float) {
        if (count == MOST) return
        val i = STRIDE * count++
        end(i, from)
        end(i + 3, to)
        parts[i + 6] = radius
    }

    private fun end(i: Int, at: Vec) {
        val high = max(0f, if (fromAbove) at.z else at.y)
        parts[i] = at.x + slopeX * high
        parts[i + 1] = (if (fromAbove) at.y else at.z) + slopeY * high
        parts[i + 2] = high
    }

    /** Lays the pool of [light], [radius] round ([x], [y]) on the floor. */
    @Suppress("detekt.LongParameterList") // A disc's own numbers.
    fun pool(floor: Floor, light: Color, x: Float, y: Float, radius: Float, height: Float = 0f) {
        val rings = 6
        val around = 40
        var inner = -1
        for (ring in 0..rings) {
            val share = ring / rings.toFloat()
            val fade = 1f - eased(share, 0.15f, 1f)
            val color = light.copy(alpha = light.alpha * fade).toArgb()
            var first = -1
            for (step in 0..<around) {
                val turn = 2 * PI.toFloat() * step / around
                val v = point(floor, x + cos(turn) * radius * share, y + sin(turn) * radius * share, height, color)
                if (first < 0) first = v
            }
            if (inner >= 0) {
                for (step in 0..<around) {
                    val n = (step + 1) % around
                    floor.pane(inner + step, inner + n, first + n, first + step)
                }
            }
            inner = first
        }
    }

    /** Lays the shadow of every part [cast], in [shade] at its darkest, at [height] on the floor. */
    fun shadow(floor: Floor, shade: Color, height: Float = 0f) {
        if (count == 0 || shade.alpha == 0f) return
        var left = Float.MAX_VALUE
        var right = -Float.MAX_VALUE
        var low = Float.MAX_VALUE
        var high = -Float.MAX_VALUE
        for (i in 0..<count) {
            val p = i * STRIDE
            for (e in p..p + 3 step 3) {
                val room = spread(parts[p + 6], parts[e + 2]) * REACH
                left = min(left, parts[e] - room)
                right = max(right, parts[e] + room)
                low = min(low, parts[e + 1] - room)
                high = max(high, parts[e + 1] + room)
            }
        }
        // On a grid that stays put, so the shadow slides over it rather than shimmering with it.
        val fromX = kotlin.math.floor(left / cell).toInt()
        val toX = min(ceil(right / cell).toInt(), fromX + WIDEST)
        val fromY = kotlin.math.floor(low / cell).toInt()
        val toY = min(ceil(high / cell).toInt(), fromY + WIDEST)
        val wide = toX - fromX + 1
        val ink = shade.toArgb() and 0xFFFFFF
        val dark = shade.alpha * 255f
        var first = -1
        for (gy in fromY..toY) {
            for (gx in fromX..toX) {
                val alpha = (dark * darkness(gx * cell, gy * cell)).toInt().coerceIn(0, 255)
                val v = point(floor, gx * cell, gy * cell, height, (alpha shl 24) or ink)
                if (first < 0) first = v
            }
        }
        for (row in 0..<toY - fromY) {
            for (column in 0..<toX - fromX) {
                val v = first + row * wide + column
                floor.pane(v, v + 1, v + wide + 1, v + wide)
            }
        }
    }

    private fun spread(radius: Float, high: Float) = radius * 0.85f + high * 0.30f

    private fun darkness(x: Float, y: Float): Float {
        var lit = 1f
        for (i in 0..<count) {
            val p = i * STRIDE
            val ax = parts[p]
            val ay = parts[p + 1]
            val bx = parts[p + 3] - ax
            val by = parts[p + 4] - ay
            val along = (((x - ax) * bx + (y - ay) * by) / (bx * bx + by * by + 1e-6f)).coerceIn(0f, 1f)
            val high = parts[p + 2] + (parts[p + 5] - parts[p + 2]) * along
            val radius = parts[p + 6]
            val wide = spread(radius, high)
            val dx = x - ax - bx * along
            val dy = y - ay - by * along
            val away = (dx * dx + dy * dy) / (wide * wide * REACH * REACH)
            if (away >= 1f) continue
            val thin = radius / wide
            val near = 1f - away
            lit *= 1f - min(0.9f, thin * thin * 0.95f) * near * near * near
        }
        return 1f - lit
    }

    private fun point(floor: Floor, x: Float, y: Float, height: Float, color: Int): Int =
        if (fromAbove) floor.point(x, y, height, color) else floor.point(x, height, y, color)

    private companion object {
        const val MOST = 32
        const val STRIDE = 7

        /** How many of its own spreads a part's patch goes out to. */
        const val REACH = 2.3f

        /** The most cells a side: a floor for something carried far doesn't run away. */
        const val WIDEST = 90
    }
}
