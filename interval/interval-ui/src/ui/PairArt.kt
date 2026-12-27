package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import dev.justinsmith.bellcrush.timer.Activity
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.PressedFigures
import dev.justinsmith.bellcrush.ui.bell.StageStill
import dev.justinsmith.bellcrush.ui.bell.pressedWidth
import dev.justinsmith.bellcrush.ui.bell.stageFigures
import dev.justinsmith.bellcrush.ui.resources.Res
import dev.justinsmith.bellcrush.ui.resources.common_joined
import dev.justinsmith.bellcrush.ui.resources.config_rounds_short
import dev.justinsmith.bellcrush.ui.resources.field_rest_label
import dev.justinsmith.bellcrush.ui.resources.field_rounds_label
import dev.justinsmith.bellcrush.ui.resources.field_work_label
import org.jetbrains.compose.resources.stringResource

// An interval workout drawn as what it is made of: so long in the light, so long in the dark, so many times.

/** What every round of a workout is: [work] seconds and [rest] seconds, [rounds] times. */
@Immutable
data class WorkRest(val work: Int, val rest: Int, val rounds: Int) {
    /** How much of the two together is work, kept to where both still hold their number. */
    fun share(least: Float): Float = (work.toFloat() / (work + rest)).coerceIn(least, 1f - least)
}

/** The one round this workout repeats; null for a ladder, a sequence, sets, a time cap, or work with no rest. */
val IntervalConfig.pair: WorkRest?
    get() = WorkRest(workSeconds, restSeconds, rounds)
        .takeIf { then.isEmpty() && sets == 1 && !isLadder && !capped && restSeconds > 0 }

/**
 * [pair] across a poster: its work in the light, its rest in the dark, each as wide as it is long beside the other with
 * its time cut to fill it, and how many times under them.
 */
@Composable
fun PairBoard(pair: WorkRest, modifier: Modifier = Modifier) {
    val share = pair.share(BOARD_LEAST)
    Row(modifier.fillMaxSize().clearAndSetSemantics {}) {
        BoardBlock(
            stringResource(Res.string.field_work_label),
            stageFigures(pair.work),
            Fields.work,
            Modifier.weight(share * TIMES),
        )
        BoardBlock(
            stringResource(Res.string.field_rest_label),
            stageFigures(pair.rest),
            Fields.rest,
            Modifier.weight((1f - share) * TIMES),
            CoachLight.paint,
        )
        BoardBlock(
            stringResource(Res.string.field_rounds_label),
            pair.rounds.toString(),
            Fields.done,
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun BoardBlock(
    label: String,
    figure: String,
    field: Field,
    modifier: Modifier = Modifier,
    ink: Color = field.ink,
) {
    Column(
        modifier.fillMaxHeight().background(field.fill).padding(Spacing.space12),
        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        // On one line, and no larger than the narrowest block has room for: the words under the board say it all again.
        TextScaleAtMost(BOARD_TEXT) {
            Text(label, style = BellcrushTheme.type.label, color = ink, softWrap = false, maxLines = 1)
        }
        PressedFigures(figure, ink, Modifier.weight(1f).fillMaxWidth())
    }
}

/**
 * What a tile says beside [config]'s [WorkoutSwatch]: how many times and how long in all where the swatch has the work
 * and the rest on it ("×8 · 4:00"), else its shape in words and how long.
 */
@Composable
fun swatchDetail(config: IntervalConfig): String {
    val said = config.pair?.let { stringResource(Res.string.config_rounds_short, it.rounds) }
    return stringResource(
        Res.string.common_joined,
        said ?: workoutDescription(config),
        formatClock(config.totalSeconds),
    )
}

/**
 * A workout on a swatch: its work over its rest, each in its colour with its time in it, read as [configDescription]'s
 * words; else its first stretches.
 */
@Composable
fun BoxScope.WorkoutSwatch(config: IntervalConfig, modifier: Modifier = Modifier) {
    val pair = config.pair
    if (pair == null) {
        StageStill(
            LocalCoach.current,
            wholeMinutes(config.totalSeconds).toString(),
            modifier.fillMaxSize(),
        )
        return
    }
    val share = pair.share(SWATCH_LEAST)
    val description = configDescription(config)
    Column(modifier.fillMaxSize().clearAndSetSemantics { text = AnnotatedString(description) }) {
        SwatchBlock(stageFigures(pair.work), Fields.work, Modifier.weight(share))
        SwatchBlock(stageFigures(pair.rest), Fields.rest, Modifier.weight(1f - share), CoachLight.paint)
    }
}

/** How long a plan of [seconds] takes, in minutes: to the nearest, and never none. */
fun wholeMinutes(seconds: Int): Int = ((seconds + SECONDS / 2) / SECONDS).coerceAtLeast(1)

/** The whole minutes in [seconds] trained, as the Log counts them, so a day says one time on both; never none. */
fun minutesTrained(seconds: Int): Int = (seconds / SECONDS).coerceAtLeast(1)

private const val SECONDS = 60

@Composable
private fun SwatchBlock(figure: String, field: Field, modifier: Modifier = Modifier, ink: Color = field.ink) = Box(
    modifier.fillMaxWidth().background(field.fill).padding(Spacing.space8),
) { PressedFigures(figure, ink, Modifier.fillMaxSize()) }

/**
 * What a workout is, on a row of a list: its work and its rest as two blocks as wide as they are long, with how many
 * times after them and the activity where it has one. A shape that is more than one round over and over, and any with
 * large text, is said in [description]'s words over its [MiniTimeline] instead. Read aloud as [description] either way.
 */
@Composable
fun WorkoutShape(config: IntervalConfig, description: String, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val pair = config.pair
    if (pair == null || isLargeText()) {
        Column(modifier) {
            Text(
                description,
                style = BellcrushTheme.type.meta,
                color = palette.textDim,
                maxLines = if (isLargeText()) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
            )
            MiniTimeline(config, Modifier.padding(top = Spacing.space8))
        }
        return
    }
    val share = pair.share(BAR_LEAST)
    Row(
        modifier.fillMaxWidth().padding(top = Spacing.space8).clearAndSetSemantics {
            text = AnnotatedString(description)
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Row(Modifier.weight(1f).height(IntervalSizes.pairBar)) {
            BarBlock(stageFigures(pair.work), Fields.work, Modifier.weight(share))
            BarBlock(stageFigures(pair.rest), Fields.rest, Modifier.weight(1f - share), CoachLight.paint)
        }
        Column(Modifier.weight(BAR_AFTER)) {
            Text(
                stringResource(Res.string.config_rounds_short, pair.rounds),
                style = BellcrushTheme.type.control,
                color = palette.text,
                maxLines = 1,
            )
            if (config.activity != Activity.General) {
                Text(
                    stringResource(config.activity.labelRes),
                    style = BellcrushTheme.type.caption,
                    color = palette.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BarBlock(figure: String, field: Field, modifier: Modifier = Modifier, ink: Color = field.ink) = Box(
    modifier.fillMaxHeight().background(field.fill).padding(horizontal = Spacing.space8),
    contentAlignment = Alignment.CenterStart,
) {
    val tall = IntervalSizes.barFigure
    PressedFigures(figure, ink, Modifier.size(pressedWidth(figure, tall), tall))
}

/** The least share either of the two keeps, so its number fits: on a poster, a swatch and a row. */
private const val BOARD_LEAST = 0.42f
private const val SWATCH_LEAST = 0.38f
private const val BAR_LEAST = 0.28f

/** How many times the width of the rounds the work and the rest take together, and what a row's rounds take. */
private const val TIMES = 3.3f
private const val BAR_AFTER = 0.42f

/** The most the system's text size grows a board's labels. */
private const val BOARD_TEXT = 1.15f

@PreviewFormFactors
@Composable
private fun PairArtPreview() {
    val shapes = listOf(
        IntervalConfig(workSeconds = 20, restSeconds = 10, rounds = 8),
        IntervalConfig(workSeconds = 20, restSeconds = 40, rounds = 10, activity = Activity.Kettlebell),
        IntervalConfig(workSeconds = 300, restSeconds = 60, rounds = 5),
        IntervalConfig(workSeconds = 20, restSeconds = 10, rounds = 6, workStepSeconds = 10),
    )
    BellcrushTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
            shapes.take(2).forEach { config ->
                Box(Modifier.fillMaxWidth().height(IntervalSizes.trainArtHeight).field(Fields.work)) {
                    config.pair?.let { PairBoard(it) }
                }
            }
            shapes.forEach { config ->
                SwatchTile(Fields.work, "Shape", detail = configDescription(config), art = {
                    WorkoutSwatch(config)
                })
                Column(Modifier.fillMaxWidth().tile().padding(Spacing.space16)) {
                    Text("Shape", style = BellcrushTheme.type.section, color = BellcrushTheme.palette.text)
                    WorkoutShape(config, workoutDescription(config))
                }
            }
        }
    }
}
