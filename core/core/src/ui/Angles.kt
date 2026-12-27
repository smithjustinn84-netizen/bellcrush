package dev.justinsmith.bellcrush.ui

import kotlin.math.PI

/** Angles in degrees, as Compose's arcs and rotations take them. */
object Angles {
    const val FULL_TURN = 360f
    const val HALF_TURN = 180f
    const val QUARTER_TURN = 90f

    /** [degrees] in radians, as `sin` and `cos` take them. */
    fun radians(degrees: Float): Float = degrees * (PI / HALF_TURN).toFloat()

    /** [radians] in degrees. */
    fun degrees(radians: Float): Float = radians * (HALF_TURN / PI).toFloat()
}
