package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.skiaCanvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorSpace
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

internal actual fun newPrint(): Print = ImagePrint()

/** Copies the first [count] of [pixels] into [bytes] as they lie in memory, the lowest byte first. */
internal expect fun copyPixels(pixels: IntArray, bytes: ByteArray, count: Int)

/** An image a frame, since Skia's never change. What was drawn holds its own reference, so the last can go. */
private class ImagePrint : Print {
    override var width = 0
        private set
    override var height = 0
        private set
    private var bytes = ByteArray(0)
    private var image: Image? = null

    override fun draw(canvas: Canvas, raster: Raster) {
        width = raster.width
        height = raster.height
        val count = width * height
        if (bytes.size != count * BYTES) bytes = ByteArray(count * BYTES)
        copyPixels(raster.pixels, bytes, count)
        image?.close()
        val info = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.PREMUL, ColorSpace.sRGB)
        val print = Image.makeRaster(info, bytes, width * BYTES)
        image = print
        canvas.skiaCanvas.drawImage(print, raster.left.toFloat(), raster.top.toFloat())
    }

    private companion object {
        const val BYTES = 4
    }
}
