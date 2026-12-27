package dev.justinsmith.bellcrush.ui.athlete

import java.nio.ByteBuffer
import java.nio.ByteOrder

internal actual fun copyPixels(pixels: IntArray, bytes: ByteArray, count: Int) {
    ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(pixels, 0, count)
}
