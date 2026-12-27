package dev.justinsmith.bellcrush.trends

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import dev.justinsmith.bellcrush.history.kindWord
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.trends_bars_cd
import dev.justinsmith.bellcrush.history.resources.trends_heart_hint
import dev.justinsmith.bellcrush.history.resources.trends_heart_title
import dev.justinsmith.bellcrush.history.resources.trends_lifted_title
import dev.justinsmith.bellcrush.history.resources.trends_metric_heart
import dev.justinsmith.bellcrush.history.resources.trends_metric_lifted
import dev.justinsmith.bellcrush.history.resources.trends_metric_rounds
import dev.justinsmith.bellcrush.history.resources.trends_metric_time
import dev.justinsmith.bellcrush.history.resources.trends_other_load
import dev.justinsmith.bellcrush.history.resources.trends_rounds_title
import dev.justinsmith.bellcrush.history.resources.trends_so_far
import dev.justinsmith.bellcrush.history.resources.trends_this_week
import dev.justinsmith.bellcrush.history.resources.trends_time_title
import dev.justinsmith.bellcrush.history.resources.trends_usual
import dev.justinsmith.bellcrush.history.resources.trends_week_of
import dev.justinsmith.bellcrush.history.timeSpent
import dev.justinsmith.bellcrush.platform.heartLoad
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.timer.WeightUnit
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.Fields
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.PhaseColors
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.SegmentedPicker
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.TextScaleAtMost
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellPortrait
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.handIn
import dev.justinsmith.bellcrush.ui.bell.tallBy
import dev.justinsmith.bellcrush.ui.bell.wideBy
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.lift.domain.Equipment
import dev.justinsmith.lift.ui.tonnageValue
import dev.justinsmith.lift.ui.weightValue
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/** What the board can count a week by, each with what it is called on the switch and in full. */
enum class TrendMetric(internal val short: StringResource, internal val title: StringResource) {
    Time(Res.string.trends_metric_time, Res.string.trends_time_title),
    Lifted(Res.string.trends_metric_lifted, Res.string.trends_lifted_title),
    Heart(Res.string.trends_metric_heart, Res.string.trends_heart_title),
    Rounds(Res.string.trends_metric_rounds, Res.string.trends_rounds_title),
    ;

    /** How much of it [week] had. */
    fun of(week: TrendWeek): Double = when (this) {
        Time -> week.minutes.toDouble()
        Lifted -> week.lifted
        Heart -> week.heartLoad.toDouble()
        Rounds -> week.rounds.toDouble()
    }
}

/** What there is anything of to count by, in the switch's order. */
internal val Trends.metrics: List<TrendMetric>
    get() = listOfNotNull(
        TrendMetric.Time.takeIf { hasTime },
        TrendMetric.Lifted.takeIf { hasLifted },
        TrendMetric.Heart.takeIf { hasHeartLoad },
        TrendMetric.Rounds.takeIf { hasRounds },
    )

/** A share of a week's bar: its [color], and how much of it there is. */
private class Part(val color: Color, val amount: Double)

/**
 * The last twelve weeks on one board, by [metric]: how much the week picked came to, beside a usual one, and a bar a
 * week, the usual one dashed across them and the bell the picked one was done with standing on it, as it stands on the
 * days in the Log. A bar is in the paint of its week's heaviest bell, and one of the weight lifted has each bell in its
 * own. A tap on a bar picks that week; until then it is this one.
 */
@Composable
internal fun TrendBoard(
    trends: Trends,
    unit: WeightUnit,
    dates: List<String>,
    metric: TrendMetric,
    onMetric: (TrendMetric) -> Unit,
    modifier: Modifier = Modifier,
) {
    val weeks = trends.weeks
    val metrics = trends.metrics
    val field = Fields.iron
    var picked by rememberSaveable { mutableIntStateOf(weeks.lastIndex) }
    val week = weeks.getOrNull(picked) ?: weeks.last()
    val usual = weeks.usual(metric::of)
    val coach = LocalCoach.current
    Column(modifier.fillMaxWidth().field(field).padding(Spacing.space16)) {
        if (metrics.size > 1) {
            SegmentedPicker(metrics, metric, { stringResource(it.short) }, onMetric, check = false)
        }
        WeekFigure(metric, week, usual, unit, dates.getOrNull(picked), field)
        WeekColumns(
            weeks.map { it.parts(metric, coach) },
            usual,
            weeks.indexOf(week),
            week.bell ?: coach,
            { picked = it },
            stringResource(
                Res.string.trends_bars_cd,
                stringResource(metric.title),
                weeks.map { amount(metric, metric.of(it), unit) }.joinToString(),
            ),
            field,
            Modifier.padding(top = Spacing.space12),
        )
        Row(
            Modifier.fillMaxWidth().padding(top = Spacing.space8),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOfNotNull(dates.firstOrNull(), stringResource(Res.string.trends_this_week)).forEach {
                Text(it, style = BellcrushTheme.type.caption, color = field.dim)
            }
        }
        Split(week, metric, unit, field)
        if (metric == TrendMetric.Heart) {
            Text(
                stringResource(Res.string.trends_heart_hint),
                style = BellcrushTheme.type.caption,
                color = field.dim,
                modifier = Modifier.padding(top = Spacing.space16),
            )
        }
    }
}

/** [value] of a [metric] in words: "1h 54m", "2,880 kg", "38". */
@Composable
private fun amount(metric: TrendMetric, value: Double, unit: WeightUnit): String = when (metric) {
    TrendMetric.Time -> timeSpent((value * SECONDS_PER_MINUTE).roundToInt())
    TrendMetric.Lifted -> tonnageValue(value.roundToInt().toDouble(), unit)
    TrendMetric.Heart, TrendMetric.Rounds -> value.roundToInt().toString()
}

/** What the week came to, large, beside which week it is and what a usual one comes to; read out as one. */
@Composable
private fun WeekFigure(
    metric: TrendMetric,
    week: TrendWeek,
    usual: Double?,
    unit: WeightUnit,
    date: String?,
    field: Field,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.space20).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space16),
    ) {
        val style = BellcrushTheme.type.restClock
        // A figure on a board, as large as it fits whatever the system's text size.
        TextScaleAtMost(1f) {
            BasicText(
                amount(metric, metric.of(week), unit),
                Modifier.weight(1f, fill = false),
                style = style.copy(color = field.ink),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = BellcrushTheme.type.stat.fontSize,
                    maxFontSize = style.fontSize,
                ),
            )
        }
        Column {
            Text(
                if (week.current || date == null) {
                    stringResource(Res.string.trends_so_far)
                } else {
                    stringResource(Res.string.trends_week_of, date)
                },
                style = BellcrushTheme.type.label,
                color = field.ink,
            )
            usual?.let {
                Text(
                    stringResource(Res.string.trends_usual, amount(metric, it, unit)),
                    style = BellcrushTheme.type.meta,
                    color = field.dim,
                )
            }
        }
    }
}

/**
 * A column a week, [stacks] of parts from the ground up, all to one scale, [usual] dashed across and the [bell] of the
 * one [picked] on it. The whole reads as one node, [description] its words; a tap picks the week under it.
 */
@Composable
private fun WeekColumns(
    stacks: List<List<Part>>,
    usual: Double?,
    picked: Int,
    bell: BellBody,
    onPick: (Int) -> Unit,
    description: String,
    field: Field,
    modifier: Modifier = Modifier,
) {
    val still = prefersReducedMotion()
    val grown = remember(stacks.size) { Animatable(if (still) 1f else 0f) }
    var shown by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(description) {
        if (!still && shown != description) {
            grown.snapTo(0f)
            grown.animateTo(1f, tween(Motion.BARS_GROW_MILLIS, easing = StandardEasing))
        }
        shown = description
    }
    val amounts = stacks.map { week -> week.sumOf { it.amount } }
    val top = maxOf(amounts.max(), usual ?: 0.0).coerceAtLeast(1.0)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(IntervalSizes.trendChart)
            .semantics { contentDescription = description }
            .pointerInput(stacks.size) {
                detectTapGestures { at ->
                    onPick((at.x / size.width * stacks.size).toInt().coerceIn(stacks.indices))
                }
            },
    ) {
        val pitch = maxWidth / stacks.size
        // Every bell on it is drawn to the hand the heaviest has the room for, as on any shelf.
        val hand = Heaviest.handIn(pitch)
        val head = Heaviest.tallBy(hand)
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val wide = pitch.toPx() - Spacing.space4.toPx()
                val scale = ((size.height - head.toPx()) / top * grown.value).toFloat()
                stacks.forEachIndexed { i, parts ->
                    column(parts, Offset(i * pitch.toPx() + Spacing.space4.toPx() / 2, size.height), wide, scale, field)
                }
                if (usual != null) {
                    usualLine(size.height - (usual / top * (size.height - head.toPx())).toFloat(), field.ink)
                }
            },
        )
        val stands = (amounts[picked] / top).toFloat()
        BellPortrait(
            bell,
            Modifier
                .align(Alignment.BottomStart)
                .offset {
                    val up = (maxHeight - head).toPx() * stands * grown.value
                    IntOffset((pitch * picked + (pitch - bell.wideBy(hand)) / 2).roundToPx(), -up.roundToInt())
                }
                .size(bell.wideBy(hand), bell.tallBy(hand)),
            // The weeks before this one are over.
            asleep = picked != stacks.lastIndex,
        )
    }
}

/** What the bells on the board are to scale with. */
private val Heaviest = BellBody(48.0)

/** One week's [parts] stood on each other from [foot] up, [scale] pixels to one of what is counted. */
private fun DrawScope.column(parts: List<Part>, foot: Offset, wide: Float, scale: Float, field: Field) {
    if (parts.isEmpty()) {
        val none = Sizes.border.toPx()
        drawRect(field.dim, Offset(foot.x, foot.y - none), Size(wide, none))
        return
    }
    val gap = Sizes.border.toPx() * 2
    var y = foot.y
    parts.forEach { part ->
        val tall = (part.amount * scale).toFloat()
        // The gap is taken from the part above it, and never all of a thin one.
        val drawn = (tall - gap).coerceAtLeast(minOf(tall, gap))
        drawRect(part.color, Offset(foot.x, y - drawn), Size(wide, drawn))
        y -= tall
    }
}

private fun DrawScope.usualLine(y: Float, ink: Color) {
    val dash = Spacing.space8.toPx()
    drawLine(
        ink,
        Offset(0f, y),
        Offset(size.width, y),
        strokeWidth = Sizes.border.toPx() * 2,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash / 2)),
    )
}

/** What the week was made of: each kind of training, or each bell, and how much of it there was. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Split(week: TrendWeek, metric: TrendMetric, unit: WeightUnit, field: Field) {
    val named = when (metric) {
        TrendMetric.Time -> week.time.map {
            stringResource(kindWord(it.kind)) to it.seconds.toDouble() / SECONDS_PER_MINUTE
        }

        TrendMetric.Lifted -> week.moved.map {
            val words = it.kg?.let { kg -> weightValue(kg, Equipment.Kettlebell) }
            (words ?: stringResource(Res.string.trends_other_load)) to it.lifted
        }

        TrendMetric.Heart, TrendMetric.Rounds -> emptyList()
    }
    if (named.isEmpty()) return
    FlowRow(
        Modifier.fillMaxWidth().padding(top = Spacing.space16),
        horizontalArrangement = Arrangement.spacedBy(Spacing.space24),
        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        named.forEach { (name, spent) ->
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(name, style = BellcrushTheme.type.meta, color = field.dim)
                Text(amount(metric, spent, unit), style = BellcrushTheme.type.value, color = field.ink)
            }
        }
    }
}

/** The heaviest bell lifted that week; null for one without. */
private val TrendWeek.bell: BellBody? get() = moved.mapNotNull { it.kg }.maxOrNull()?.let(::BellBody)

/** What this week's bar is made of by [metric]: a part a bell where it is what they moved, or the one whole. */
private fun TrendWeek.parts(metric: TrendMetric, coach: BellBody): List<Part> {
    val whole = metric.of(this)
    if (whole <= 0) return emptyList()
    val paint = { body: BellBody -> StageLight.night(body).figures }
    val parts = when (metric) {
        TrendMetric.Lifted -> moved.map { Part(it.kg?.let { kg -> paint(BellBody(kg)) } ?: OTHER_LOAD, it.lifted) }
        else -> emptyList()
    }
    return parts.ifEmpty { listOf(Part(paint(bell ?: coach), whole)) }
}

/** What was lifted with anything but a bell has no bell's colour. */
private val OTHER_LOAD = PhaseColors.onGroundDim
private const val SECONDS_PER_MINUTE = 60

@PreviewFormFactors
@Composable
private fun TrendBoardPreview() {
    BellcrushTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
            TrendMetric.entries.take(2).forEach {
                TrendBoard(previewTrends(), WeightUnit.Kg, previewDates, it, {})
            }
        }
    }
}
