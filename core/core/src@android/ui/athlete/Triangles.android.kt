package dev.justinsmith.bellcrush.ui.athlete

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.nativePaint
import android.graphics.Canvas as BitmapCanvas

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
    val canvas = nativeCanvas
    // The GPU draws vertices from Android 10 on; before it a hardware canvas drops them without a word.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q || !canvas.isHardwareAccelerated) {
        canvas.drawTriangles(points, colors, vertexCount, corners, cornerCount, paint.nativePaint)
        return
    }
    if (width <= 0 || height <= 0) return
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    BitmapCanvas(bitmap).drawTriangles(points, colors, vertexCount, corners, cornerCount, paint.nativePaint)
    canvas.drawBitmap(bitmap, 0f, 0f, null)
}

@Suppress("detekt.LongParameterList") // As above.
private fun BitmapCanvas.drawTriangles(
    points: FloatArray,
    colors: IntArray,
    vertexCount: Int,
    corners: ShortArray,
    cornerCount: Int,
    paint: android.graphics.Paint,
) = drawVertices(
    BitmapCanvas.VertexMode.TRIANGLES,
    vertexCount * 2,
    points,
    0,
    null,
    0,
    colors,
    0,
    corners,
    0,
    cornerCount,
    paint,
)
