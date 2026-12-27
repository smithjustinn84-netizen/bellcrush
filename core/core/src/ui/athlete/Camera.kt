package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.sin

/**
 * Where the athlete is seen from: [around] radians round it from square on, and [over] above the floor's level. The
 * floor is under y = 0, or, for a figure looked down on, behind z = 0 ([fromAbove]). It looks at [target] from
 * [AWAY] heights off, near enough for what is closer to be a little larger.
 */
internal class Camera(private val fromAbove: Boolean) {
    var around = 0f
        private set
    var over = 0f
        private set
    val target = Vec()

    /** Toward the eye, and across and up the picture. */
    val back = Vec(0f, 0f, 1f)
    val across = Vec(1f, 0f, 0f)
    val upward = Vec(0f, 1f, 0f)

    /** Straight up off the floor. */
    val rise = if (fromAbove) Vec(0f, 0f, 1f) else Vec(0f, 1f, 0f)

    /** Pixels to a standing height, and where [target] is on the canvas. */
    var scale = 1f
    var x = 0f
    var y = 0f

    fun look(around: Float, over: Float) {
        this.around = around
        this.over = over
        val flat = cos(over)
        if (fromAbove) {
            back.set(sin(around) * flat, -cos(around) * flat, sin(over))
        } else {
            back.set(sin(around) * flat, sin(over), cos(around) * flat)
        }
        across.cross(rise, back).unit()
        upward.cross(back, across).unit()
    }

    /** Goes [share] of the way to how [other], which looks the same way, frames what it looks at. */
    fun mixWith(other: Camera, share: Float) {
        target.scale(1f - share).add(other.target, share)
        scale = mix(scale, other.scale, share)
        x = mix(x, other.x, share)
        y = mix(y, other.y, share)
    }

    /** How much larger what is at this depth toward the eye is drawn. */
    fun nearness(depth: Float): Float = AWAY / (AWAY - depth)

    fun depthOf(px: Float, py: Float, pz: Float): Float =
        (px - target.x) * back.x + (py - target.y) * back.y + (pz - target.z) * back.z

    /** Where a point is on the canvas, in pixels. */
    fun place(px: Float, py: Float, pz: Float): Offset {
        val dx = px - target.x
        val dy = py - target.y
        val dz = pz - target.z
        val size = nearness(dx * back.x + dy * back.y + dz * back.z) * scale
        return Offset(
            x + (dx * across.x + dy * across.y + dz * across.z) * size,
            y - (dx * upward.x + dy * upward.y + dz * upward.z) * size,
        )
    }

    fun place(point: Vec): Offset = place(point.x, point.y, point.z)

    companion object {
        const val AWAY = 5.2f
    }
}
