package dev.justinsmith.bellcrush.ui.athlete

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.nativeCanvas
import java.nio.IntBuffer

internal actual fun newPrint(): Print = BitmapPrint()

/** A bitmap written over each frame: the canvas takes its copy before the next is drawn. */
private class BitmapPrint : Print {
    private var bitmap: Bitmap? = null
    override val width get() = bitmap?.width ?: 0
    override val height get() = bitmap?.height ?: 0

    override fun draw(canvas: Canvas, raster: Raster) {
        val print = bitmap?.takeIf { it.width == raster.width && it.height == raster.height }
            ?: Bitmap.createBitmap(raster.width, raster.height, Bitmap.Config.ARGB_8888).also { bitmap = it }
        print.copyPixelsFromBuffer(IntBuffer.wrap(raster.pixels, 0, raster.width * raster.height))
        canvas.nativeCanvas.drawBitmap(print, raster.left.toFloat(), raster.top.toFloat(), null)
    }
}
