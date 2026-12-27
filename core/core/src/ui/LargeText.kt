package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

/**
 * Past this font scale (the system's text size, 1 at its default) a screen trades what it shows beside for what
 * it can say whole: a week's days by their initials, the Timer's rows scrolling rather than sharing the height.
 */
const val LARGE_FONT_SCALE = 1.35f

/** Whether the system's text is large enough, past [LARGE_FONT_SCALE], that a crowded row should give way. */
@Composable
fun isLargeText(): Boolean = LocalDensity.current.fontScale > LARGE_FONT_SCALE

/**
 * [content] with the system's text growing no further than [max]: for words held in a shape of a fixed size, such as
 * a ring, that would run over it past that. Text the reader needs whole goes elsewhere at full size; this is for
 * what a shape frames, which says it again beside it or reads it aloud whole all the same.
 */
@Composable
fun TextScaleAtMost(max: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= max) {
        content()
    } else {
        CompositionLocalProvider(LocalDensity provides Density(density.density, max), content = content)
    }
}

/**
 * [main] with [trailing] at its end, or under it when beside it [main]'s longest word would not fit: text squeezed
 * narrower than a word breaks inside it ("Two-ha / nd swing"), which a reader can't follow. At an ordinary size
 * this is a row like any other, [main] wrapping between its words beside [trailing]; only with large text, or a
 * long word in a narrow window, does [trailing] drop under it, [gap] below and [underStart] in (where the words
 * start, in a row that leads with a mark). With [under] it goes under whatever fits: a row whose text wants
 * more than its longest word, such as a name a line rather than a word a line, asks for it with large text.
 * [main]'s own measure of its longest word is taken, or [mainMinWidth] (pixels) where that is more: Android's
 * counts a hyphen as a place to break, then breaks "Two-hand" inside "hand", so text that matters whole passes
 * [longestWordWidth].
 */
@Composable
fun BesideOrUnder(
    main: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    gap: Dp,
    modifier: Modifier = Modifier,
    mainMinWidth: Int = 0,
    underStart: Dp = 0.dp,
    under: Boolean = false,
) {
    Layout(contents = listOf(main, trailing), modifier = modifier) { (mains, trailings), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val end = trailings.map { it.measure(loose) }
        val gapPx = gap.roundToPx()
        val room = (constraints.maxWidth - end.widest() - gapPx).coerceAtLeast(0)
        val longestWord = maxOf(mainMinWidth, mains.maxOfOrNull { it.minIntrinsicWidth(Constraints.Infinity) } ?: 0)
        if (constraints.hasBoundedWidth && (under || longestWord > room)) {
            // Under: the main part the whole width, the trailing part below it.
            val top = mains.map { it.measure(loose) }
            val width = constraints.constrainWidth(maxOf(top.widest(), end.widest()))
            layout(width, constraints.constrainHeight(top.tallest() + gapPx + end.tallest())) {
                top.forEach { it.place(0, 0) }
                end.forEach { it.place(underStart.roundToPx(), top.tallest() + gapPx) }
            }
        } else {
            // Beside: the main part in what is left, the trailing part at the end, both centred on one line.
            val start = mains.map { it.measure(loose.copy(maxWidth = room)) }
            val height = maxOf(start.tallest(), end.tallest())
            val width = if (constraints.hasBoundedWidth) constraints.maxWidth else start.widest() + gapPx + end.widest()
            layout(width, constraints.constrainHeight(height)) {
                start.forEach { it.place(0, (height - it.height) / 2) }
                end.forEach { it.place(width - it.width, (height - it.height) / 2) }
            }
        }
    }
}

/**
 * Words set large or in a narrow place, wrapping only between them: in [style], or as much smaller as keeps the longest
 * whole ("tomorro / w" is not a word), which large text or a narrow window can ask for. A [heading] is one to a screen
 * reader; in a button the words are the button's own.
 */
@Composable
fun NameText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    heading: Boolean = false,
) {
    // The lines keep to the words' size, whatever that comes to.
    val leading = if (style.lineHeight.isSp) (style.lineHeight.value / style.fontSize.value).em else style.lineHeight
    Text(
        text,
        if (heading) modifier.semantics { heading() } else modifier,
        style = style.copy(lineHeight = leading),
        color = color,
        autoSize = remember(style.fontSize) { WholeWords(style.fontSize) },
    )
}

/** Text at its full [size], or the largest under it that breaks no word over two lines, down to [LEAST_OF_SIZE]. */
private data class WholeWords(private val size: TextUnit) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        var share = 1f
        while (share > LEAST_OF_SIZE &&
            performLayout(constraints, text, size * share).breaksAWord()
        ) {
            share -= SMALLER_BY
        }
        return size * share
    }

    private fun TextLayoutResult.breaksAWord(): Boolean {
        val said = layoutInput.text.text
        return (0 until lineCount - 1).any { line ->
            val end = getLineEnd(line)
            end in 1..<said.length && said[end - 1].isLetterOrDigit() && said[end].isLetterOrDigit()
        }
    }
}

private const val LEAST_OF_SIZE = 0.4f
private const val SMALLER_BY = 0.04f

private fun List<Placeable>.widest(): Int = maxOfOrNull { it.width } ?: 0

private fun List<Placeable>.tallest(): Int = maxOfOrNull { it.height } ?: 0

/** The width in pixels of [text]'s widest run between spaces, in [style]: what it takes to keep each word whole. */
@Composable
fun longestWordWidth(text: String, style: TextStyle): Int {
    val measurer = rememberTextMeasurer()
    return remember(text, style, measurer) {
        text.split(' ').filter { it.isNotEmpty() }.maxOfOrNull { word ->
            measurer.measure(word, style, softWrap = false, maxLines = 1).size.width
        } ?: 0
    }
}

/**
 * A text of a few lines broken where they come out as long as each other, not the last of them a word on its own: as
 * narrow as it goes on no more lines than it has to take, or than it has [room] for, down the page, if that is more.
 */
fun Modifier.evenLines(room: Dp = 0.dp): Modifier = layout { measurable, constraints ->
    var wide = constraints.maxWidth
    if (constraints.hasBoundedWidth) {
        val least = measurable.minIntrinsicWidth(Int.MAX_VALUE).coerceAtMost(wide)
        val tall = maxOf(measurable.minIntrinsicHeight(wide), room.roundToPx())
        var narrow = least
        while (narrow < wide) {
            val half = (narrow + wide) / 2
            if (measurable.minIntrinsicHeight(half) <= tall) wide = half else narrow = half + 1
        }
    }
    val placed = measurable.measure(constraints.copy(minWidth = 0, maxWidth = wide))
    layout(placed.width.coerceAtLeast(constraints.minWidth), placed.height) { placed.place(0, 0) }
}
