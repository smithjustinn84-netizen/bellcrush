package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.skiaCanvas
import androidx.compose.ui.graphics.skiaPaint
import org.jetbrains.skia.BlendMode
import org.jetbrains.skia.VertexMode

@Suppress("detekt.LongParameterList") // The platform call's own parameters.
internal actual fun Canvas.drawTriangles(
    points: FloatArray,
    colors: IntArray,
    vertexCount: Int,
    corners: ShortArray,
    cornerCount: Int,
    paint: Paint,
    width: Int,
    height: Int,
) {
    // The colors times the paint, which is white.
    skiaCanvas.drawVertices(
        VertexMode.TRIANGLES,
        points,
        colors,
        null,
        corners,
        BlendMode.MODULATE,
        paint.skiaPaint,
    )
}
