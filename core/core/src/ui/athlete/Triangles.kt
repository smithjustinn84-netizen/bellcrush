package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Paint

/**
 * Draws triangles whose corners each have a color, blended between them. [points] is x and y a vertex, [colors] one
 * ARGB a vertex and [corners] three vertices a triangle, in the order they are painted: the last [cornerCount] on
 * must be zeros, since Skia takes the array whole. [width] and [height] are the canvas's, for a phone that has to
 * draw them to a bitmap first.
 */
@Suppress("detekt.LongParameterList") // The platform call's own parameters.
internal expect fun Canvas.drawTriangles(
    points: FloatArray,
    colors: IntArray,
    vertexCount: Int,
    corners: ShortArray,
    cornerCount: Int,
    paint: Paint,
    width: Int,
    height: Int,
)
