package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.LARGE_FONT_SCALE
import dev.justinsmith.bellcrush.ui.TextScaleAtMost
import dev.justinsmith.bellcrush.ui.athlete.Held
import dev.justinsmith.bellcrush.ui.evenLines
import dev.justinsmith.bellcrush.ui.longestWordWidth
import dev.justinsmith.bellcrush.ui.windowIsRoomy
import dev.justinsmith.core.resources.Res
import dev.justinsmith.core.resources.coach_dry_done
import dev.justinsmith.core.resources.coach_dry_held
import dev.justinsmith.core.resources.coach_dry_last
import dev.justinsmith.core.resources.coach_dry_long
import dev.justinsmith.core.resources.coach_dry_ready
import dev.justinsmith.core.resources.coach_dry_rest
import dev.justinsmith.core.resources.coach_dry_short
import dev.justinsmith.core.resources.coach_dry_today
import dev.justinsmith.core.resources.coach_dry_work
import dev.justinsmith.core.resources.coach_eager_done
import dev.justinsmith.core.resources.coach_eager_held
import dev.justinsmith.core.resources.coach_eager_last
import dev.justinsmith.core.resources.coach_eager_long
import dev.justinsmith.core.resources.coach_eager_ready
import dev.justinsmith.core.resources.coach_eager_rest
import dev.justinsmith.core.resources.coach_eager_short
import dev.justinsmith.core.resources.coach_eager_today
import dev.justinsmith.core.resources.coach_eager_work
import dev.justinsmith.core.resources.coach_steady_done
import dev.justinsmith.core.resources.coach_steady_held
import dev.justinsmith.core.resources.coach_steady_last
import dev.justinsmith.core.resources.coach_steady_long
import dev.justinsmith.core.resources.coach_steady_ready
import dev.justinsmith.core.resources.coach_steady_rest
import dev.justinsmith.core.resources.coach_steady_short
import dev.justinsmith.core.resources.coach_steady_today
import dev.justinsmith.core.resources.coach_steady_work
import dev.justinsmith.core.resources.coach_stern_done
import dev.justinsmith.core.resources.coach_stern_held
import dev.justinsmith.core.resources.coach_stern_last
import dev.justinsmith.core.resources.coach_stern_long
import dev.justinsmith.core.resources.coach_stern_ready
import dev.justinsmith.core.resources.coach_stern_rest
import dev.justinsmith.core.resources.coach_stern_short
import dev.justinsmith.core.resources.coach_stern_today
import dev.justinsmith.core.resources.coach_stern_work
import dev.justinsmith.core.resources.coach_still_done
import dev.justinsmith.core.resources.coach_still_held
import dev.justinsmith.core.resources.coach_still_last
import dev.justinsmith.core.resources.coach_still_long
import dev.justinsmith.core.resources.coach_still_ready
import dev.justinsmith.core.resources.coach_still_rest
import dev.justinsmith.core.resources.coach_still_short
import dev.justinsmith.core.resources.coach_still_today
import dev.justinsmith.core.resources.coach_still_work
import org.jetbrains.compose.resources.StringArrayResource
import org.jetbrains.compose.resources.stringArrayResource

/**
 * The moments a bell has something to say in. What it says of work that is [Done] is said of something: how many
 * rounds, how many sets.
 */
enum class Moment { Today, Ready, Work, Last, ShortRest, Rest, LongRest, Held, Done }

/** What a rest of [seconds] is to a bell: under half a minute there is only time to shake the hands. */
fun restMoment(seconds: Int): Moment = if (seconds < A_REST) Moment.ShortRest else Moment.Rest

private const val A_REST = 30

/** What moves on what the bells say from day to day, so a workout done again doesn't open with the same words. */
val LocalCoachDay = staticCompositionLocalOf { 0 }

/**
 * What a bell of [temper] says at [moment], the [turn]th time it comes round: its lines are taken in order from where
 * the day has them ([LocalCoachDay]), so none comes twice in a row. [of] is what it is said of, for the ones that are
 * said of something. Its words are the page's headline, never a bubble's.
 */
@Composable
fun bellLine(temper: Temper, moment: Moment, turn: Int = 0, of: String = ""): String {
    val lines = stringArrayResource(linesOf(temper, moment))
    return if (lines.isEmpty()) "" else lines[(turn + LocalCoachDay.current).mod(lines.size)].replace(OF, of)
}

private const val OF = "%1\$s"

/**
 * [bellLine] as the headline under a stage, a line to a sentence where that takes no more lines than it has to or than
 * the [lines] there is room for, else lines that come out alike. No larger than large text begins, so the stage keeps
 * its room.
 */
@Composable
fun BellLine(
    temper: Temper,
    moment: Moment,
    turn: Int,
    color: Color,
    modifier: Modifier = Modifier,
    of: String = "",
    lines: Int = 1,
) = Said(bellLine(temper, moment, turn, of), color, modifier, lines)

/** [line] as a bell says it: see [BellLine]. */
@Composable
fun Said(
    line: String,
    color: Color,
    modifier: Modifier = Modifier,
    lines: Int = 1,
) = TextScaleAtMost(LARGE_FONT_SCALE) {
    val full = saidStyle()
    val longest = longestWordWidth(line, full)
    val measurer = rememberTextMeasurer()
    // One node with its text, so that a heading set on it is a heading with words in it.
    BoxWithConstraints(modifier.semantics(mergeDescendants = true) {}) {
        // Beside a figure there can be less room than its longest word is wide, and a word is never broken.
        val share = if (longest < constraints.maxWidth) 1f else constraints.maxWidth / (longest + 1f)
        // As tall as that many lines come out, which is more than their heights: the floor over them never moves.
        val tall = remember(full, lines, measurer) {
            measurer.measure(List(lines) { "X" }.joinToString("\n"), full).size.height
        }
        val room = with(LocalDensity.current) { tall.toDp() }
        val (broken, style) = remember(line, full, share, constraints.maxWidth, lines, measurer) {
            measurer.broken(line, full.times(share), constraints.maxWidth, lines)
        }
        // Read out, and found, as it is written.
        val spoken = Modifier.clearAndSetSemantics { text = AnnotatedString(line) }
        Text(broken, Modifier.heightIn(min = room).evenLines(room).then(spoken), color, style = style)
    }
}

/**
 * [line] with a break after each sentence where that takes no more lines than it has to, and its [style]: with room for
 * more [lines] than one it is set a little smaller, down to the last of [SMALLER], before it takes another.
 */
private fun TextMeasurer.broken(line: String, style: TextStyle, width: Int, lines: Int): Pair<String, TextStyle> {
    val apart = line.replace(SENTENCE_END, "$1\n")
    fun count(text: String, style: TextStyle) =
        measure(text, style, constraints = Constraints(maxWidth = width)).lineCount
    val sizes = if (lines > 1) SMALLER.map { style.times(it) } else listOf(style)
    return sizes.firstNotNullOfOrNull { size ->
        listOf(apart, line).firstOrNull { count(it, size) <= lines }?.let { it to size }
    } ?: ((if (count(apart, style) <= count(line, style)) apart else line) to style)
}

private fun TextStyle.times(share: Float) = copy(fontSize = fontSize * share, lineHeight = lineHeight * share)

private val SMALLER = listOf(1f, 0.94f, 0.88f, 0.82f)

/** The end of a sentence that another comes after. */
private val SENTENCE_END = Regex("([.?!]) ")

/** How large what a bell says is set under its stage: read from across the room wherever the window has the room. */
@Composable
fun saidStyle(): TextStyle = BellcrushTheme.type.run { if (windowIsRoomy()) billboard else poster }

private fun linesOf(temper: Temper, moment: Moment): StringArrayResource = when (temper) {
    Temper.Eager -> when (moment) {
        Moment.Today -> Res.array.coach_eager_today
        Moment.Ready -> Res.array.coach_eager_ready
        Moment.Work -> Res.array.coach_eager_work
        Moment.Last -> Res.array.coach_eager_last
        Moment.ShortRest -> Res.array.coach_eager_short
        Moment.Rest -> Res.array.coach_eager_rest
        Moment.LongRest -> Res.array.coach_eager_long
        Moment.Held -> Res.array.coach_eager_held
        Moment.Done -> Res.array.coach_eager_done
    }

    Temper.Dry -> when (moment) {
        Moment.Today -> Res.array.coach_dry_today
        Moment.Ready -> Res.array.coach_dry_ready
        Moment.Work -> Res.array.coach_dry_work
        Moment.Last -> Res.array.coach_dry_last
        Moment.ShortRest -> Res.array.coach_dry_short
        Moment.Rest -> Res.array.coach_dry_rest
        Moment.LongRest -> Res.array.coach_dry_long
        Moment.Held -> Res.array.coach_dry_held
        Moment.Done -> Res.array.coach_dry_done
    }

    Temper.Steady -> when (moment) {
        Moment.Today -> Res.array.coach_steady_today
        Moment.Ready -> Res.array.coach_steady_ready
        Moment.Work -> Res.array.coach_steady_work
        Moment.Last -> Res.array.coach_steady_last
        Moment.ShortRest -> Res.array.coach_steady_short
        Moment.Rest -> Res.array.coach_steady_rest
        Moment.LongRest -> Res.array.coach_steady_long
        Moment.Held -> Res.array.coach_steady_held
        Moment.Done -> Res.array.coach_steady_done
    }

    Temper.Stern -> when (moment) {
        Moment.Today -> Res.array.coach_stern_today
        Moment.Ready -> Res.array.coach_stern_ready
        Moment.Work -> Res.array.coach_stern_work
        Moment.Last -> Res.array.coach_stern_last
        Moment.ShortRest -> Res.array.coach_stern_short
        Moment.Rest -> Res.array.coach_stern_rest
        Moment.LongRest -> Res.array.coach_stern_long
        Moment.Held -> Res.array.coach_stern_held
        Moment.Done -> Res.array.coach_stern_done
    }

    Temper.Still -> when (moment) {
        Moment.Today -> Res.array.coach_still_today
        Moment.Ready -> Res.array.coach_still_ready
        Moment.Work -> Res.array.coach_still_work
        Moment.Last -> Res.array.coach_still_last
        Moment.ShortRest -> Res.array.coach_still_short
        Moment.Rest -> Res.array.coach_still_rest
        Moment.LongRest -> Res.array.coach_still_long
        Moment.Held -> Res.array.coach_still_held
        Moment.Done -> Res.array.coach_still_done
    }
}
