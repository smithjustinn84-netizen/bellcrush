package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.windowDpSize

/**
 * A page's opening: the bell on a stage from the top of the window, the [bar]'s two ends either side of its handle, and
 * what it is about in [words] under it, on one wall lit by the [body]'s day, or [night], or as low as the [lights] are
 * where they are the stage's to put out. A window on its side has the stage at its start and the words at its end,
 * unless it is [beside] something already; large text takes some of the stage for itself. [stage] is told how much of
 * its top the system has, with [clear] under that.
 */
@Suppress("detekt.ContentSlotReused") // The window is one way up or the other, never both.
@Composable
fun StagePoster(
    body: BellBody,
    insets: PaddingValues,
    stage: @Composable (head: Dp, Modifier) -> Unit,
    modifier: Modifier = Modifier,
    night: Boolean = false,
    lights: (() -> Float)? = null,
    share: Float = StageShare.FULL,
    beside: Boolean = false,
    clear: Dp = Spacing.space24,
    bar: @Composable RowScope.() -> Unit = {},
    words: @Composable ColumnScope.() -> Unit,
) {
    val low = animateFloatAsState(if (night) 1f else 0f, tween(Motion.STATE_MILLIS, easing = StandardEasing))
    val top = insets.calculateTopPadding()
    val foot = insets.calculateBottomPadding()
    val direction = LocalLayoutDirection.current
    val sides = Modifier.padding(
        start = insets.calculateStartPadding(direction),
        end = insets.calculateEndPadding(direction),
    )
    val window = windowDpSize()
    val inside = PaddingValues(Spacing.space16, Spacing.space12, Spacing.space16, Spacing.space16)
    val wall = modifier.fillMaxWidth().clipToBounds().stageLight(body, lights ?: { low.value })
    if (window.width > window.height && !beside) {
        val least = window.height * (if (window.height < Sizes.posterBeside) StageShare.SIDE else share)
        Box(wall.heightIn(min = least)) {
            Box(Modifier.matchParentSize()) {
                WordsBeside {
                    stage(top, Modifier.fillMaxWidth(HALF).fillMaxHeight().padding(bottom = Spacing.space16))
                }
            }
            Column(
                Modifier.align(Alignment.CenterEnd).fillMaxWidth(HALF).then(sides).padding(top = top, bottom = foot),
            ) {
                StageBar(bar)
                Column(Modifier.fillMaxWidth().padding(inside), content = words)
            }
        }
        return
    }
    val tall = window.height * share * if (isLargeText()) StageShare.LARGE_TEXT else 1f
    Box(wall) {
        Column {
            stage(top + clear, Modifier.fillMaxWidth().height(tall))
            Column(Modifier.fillMaxWidth().then(sides).padding(inside).padding(bottom = foot), content = words)
        }
        Box(Modifier.then(sides).padding(top = top)) { StageBar(bar) }
    }
}

@Composable
private fun StageBar(bar: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = Sizes.titleBar).padding(start = Spacing.space16, end = Spacing.space4),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
    content = bar,
)

/** How much of the window's height a stage takes over its words. */
object StageShare {
    const val FULL = 0.46f

    /** Where the bell is to be picked up, so all of it is in sight. */
    const val WHOLE = 0.5f

    /** Where the work ends: the bell, what it came to and all it left under that. */
    const val FINISH = 0.52f

    /** Where there is something to read before anything to do. */
    const val QUIET = 0.36f

    /** On a phone on its side, words and all. */
    internal const val SIDE = 0.8f
    internal const val LARGE_TEXT = 0.64f
}

private const val HALF = 0.5f
