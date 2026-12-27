package dev.justinsmith.bellcrush.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

/**
 * The clock as big as the room for it: [clock]'s own width, a colon being half a digit's, filling [width], and
 * its digits no taller than [height]. Converted through [LocalDensity], so the system's text size changes nothing.
 */
@Composable
@ReadOnlyComposable
fun clockSizeIn(width: Dp, height: Dp, clock: String): TextUnit = with(LocalDensity.current) {
    val ems = clock.sumOf { if (it.isDigit()) DIGIT_EMS else COLON_EMS }.toFloat().coerceAtLeast(1f)
    minOf(width.toPx() / ems, height.toPx() / DIGIT_HEIGHT_EMS).toSp()
}

/** A digit's and the colon's widths in the tall face, and a digit's height. */
private const val DIGIT_EMS = 0.42
private const val COLON_EMS = 0.215
internal const val DIGIT_HEIGHT_EMS = 0.72f
