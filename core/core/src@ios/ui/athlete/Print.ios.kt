@file:OptIn(ExperimentalForeignApi::class)

package dev.justinsmith.bellcrush.ui.athlete

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.posix.memcpy

internal actual fun copyPixels(pixels: IntArray, bytes: ByteArray, count: Int) {
    if (count == 0) return
    pixels.usePinned { from ->
        bytes.usePinned { to -> memcpy(to.addressOf(0), from.addressOf(0), (count * Int.SIZE_BYTES).convert()) }
    }
}
