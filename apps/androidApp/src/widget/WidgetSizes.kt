package dev.justinsmith.bellcrush.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The widget's own sizes; its spacing is core's `Spacing`. */
internal object WidgetSizes {
    /** The week's picture is this many times as wide as it is tall, and the bell and its number this much of that. */
    const val PICTURE = 2f
    const val STAGE = 1.14f

    val button = 40.dp
    val buttonWide = 104.dp

    /** The shortcut's glyph on a square button, where a short widget has no room for its words. */
    val glyph = 24.dp

    /** A line of [caption]. */
    val words = 22.dp

    /** A widget this tall stands the week over the buttons; below it, one row. */
    val tallFrom = 110.dp

    /** A widget this wide puts the buttons beside the week. */
    val wideFrom = 220.dp

    /** What two cells by two come to on most phones, for the picker's preview. */
    val preview = DpSize(170.dp, 180.dp)

    val caption = 16.sp
    val streak = 14.sp
    val label = 14.sp
}
