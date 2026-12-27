package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.timer.Activity
import dev.justinsmith.bellcrush.timer.Block
import dev.justinsmith.bellcrush.timer.Course
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.Phase
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import kotlin.time.Duration.Companion.seconds

/** Individual round peaks drawn on a waveform before falling back to block-level summary bars. */
private const val MAX_WAVEFORM_ROUNDS = 40

/**
 * The workout's intensity profile as a stepped waveform: work intervals rise to full height in the timer's red, warm-up
 * and cool-down sit at mid-height in a medium wash, rests sit low in its blue, and get-ready leads in subtly in
 * [BellcrushPalette.surfaceVariant]. A flow, or another [work] colour, rests in [BellcrushPalette.timelineRest].
 * Each bar is a strip of its phase as wide as it is long. Decorative: the text beside it says the same thing.
 */
@Composable
fun Timeline(
    config: IntervalConfig,
    modifier: Modifier = Modifier,
    height: Dp = IntervalSizes.timeline,
    gap: Dp = IntervalSizes.timelineGap,
    showPrep: Boolean = true,
    work: Color = workInk(config),
) {
    val palette = BellcrushTheme.palette
    val segments = remember(config, showPrep) { timelineSegments(config, showPrep) }
    val inks = WaveInks(
        work = work,
        bookend = work.copy(alpha = BOOKEND_ALPHA),
        rest = if (work == palette.mobilityMark) palette.timelineRest else palette.restMark,
        prep = palette.surfaceVariant,
    )
    Spacer(
        modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics {}
            .drawWithCache { waveform(segments, gap.toPx(), inks) },
    )
}

/** What [config]'s work is drawn in: a flow's in mobility's sage, any other in the coach's paint. */
@Composable
@ReadOnlyComposable
private fun workInk(config: IntervalConfig): Color = with(BellcrushTheme.palette) {
    if (config.activity == Activity.Mobility) mobilityMark else CoachLight.paint
}

private data class WaveInks(val work: Color, val bookend: Color, val rest: Color, val prep: Color)

/** A bar of the waveform, placed: built once a size in [waveform]. */
private class WaveBar(val at: Offset, val size: Size, val ink: Color)

/** The bars placed, once a size, set of segments and palette. */
private fun CacheDrawScope.waveform(segments: List<Pair<Phase, Int>>, gapPx: Float, inks: WaveInks): DrawResult {
    val totalSeconds = segments.sumOf { it.second }
    if (segments.isEmpty() || totalSeconds <= 0) return onDrawBehind {}
    val count = segments.size
    // Shrink gap smoothly when many rounds are packed into a narrow card so bars never vanish.
    val maxGap = if (count > 1) (size.width * MAX_GAP_SHARE / (count - 1)).coerceAtMost(gapPx) else 0f
    val availableWidth = (size.width - maxGap * (count - 1)).coerceAtLeast(1f)
    var x = 0f
    val bars = segments.map { (phase, seconds) ->
        val w = (availableWidth * (seconds.toFloat() / totalSeconds)).coerceAtLeast(MIN_BAR_PX)
        val h = size.height * phaseHeight(phase)
        val ink = when (phase) {
            Phase.Prep -> inks.prep
            Phase.Work -> inks.work
            Phase.WarmUp, Phase.CoolDown -> inks.bookend
            Phase.Rest, Phase.SetRest, Phase.Done -> inks.rest
        }
        val bar = WaveBar(Offset(x, size.height - h), Size(w, h), ink)
        x += w + maxGap
        bar
    }
    return onDrawBehind { bars.forEach { drawRect(it.ink, it.at, it.size) } }
}

private fun phaseHeight(phase: Phase): Float = when (phase) {
    Phase.Work -> WORK_HEIGHT
    Phase.WarmUp, Phase.CoolDown -> BOOKEND_HEIGHT
    Phase.Rest, Phase.SetRest, Phase.Done -> REST_HEIGHT
    Phase.Prep -> PREP_HEIGHT
}

/** [config]'s stretches as [IntervalArt] draws them, its get-ready left out. */
fun artBars(config: IntervalConfig): List<ArtBar> =
    timelineSegments(config, showPrep = false).map { (phase, seconds) ->
        ArtBar(seconds.toFloat(), phase == Phase.Work)
    }

internal fun timelineSegments(config: IntervalConfig, showPrep: Boolean): List<Pair<Phase, Int>> {
    val course = Course.of(config).filter { showPrep || it.phase != Phase.Prep }
    if (config.blocks.sumOf { it.rounds } <= MAX_WAVEFORM_ROUNDS) {
        return course.map { it.phase to it.seconds }
    }
    // Past MAX_WAVEFORM_ROUNDS, fold each block into its work and rest shares so the silhouette stays legible.
    fun total(phase: Phase, block: Int) = course.filter { it.phase == phase && it.block == block }.sumOf { it.seconds }
    return buildList {
        course.takeWhile { it.phase != Phase.Work }.forEach { add(it.phase to it.seconds) }
        config.blocks.indices.forEach { block ->
            add(Phase.Work to total(Phase.Work, block))
            if (total(Phase.Rest, block) > 0) add(Phase.Rest to total(Phase.Rest, block))
            course.filter { it.block == block && config.isBlockRest(it) }.forEach { add(Phase.Rest to it.seconds) }
        }
        val coolDown = course.filter { it.phase == Phase.CoolDown }.sumOf { it.seconds }
        if (coolDown > 0) add(Phase.CoolDown to coolDown)
    }
}

/** A value in a pill of its own colour, on a pale wash of it: "0:20" in work red, "×8" in accent. */
@Composable
fun ValuePill(
    text: String,
    color: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    height: Dp = IntervalSizes.valuePill,
    style: TextStyle = BellcrushTheme.type.stat,
) {
    Box(
        modifier
            .heightIn(min = height)
            .clip(Corners.control)
            .background(tint)
            .padding(horizontal = Spacing.space16, vertical = Spacing.space4),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = style, color = color)
    }
}

/**
 * A [Timeline] at a list card's size: compact, and without the get-ready segment, which is the user's own. A row
 * marked by its kind passes that mark as [work], so the shape and the stripe beside it are one colour.
 */
@Composable
fun MiniTimeline(config: IntervalConfig, modifier: Modifier = Modifier, work: Color = workInk(config)) {
    Timeline(
        config,
        modifier = modifier,
        height = Sizes.timelineMini,
        gap = Sizes.timelineMiniGap,
        showPrep = false,
        work = work,
    )
}

private const val WORK_HEIGHT = 1.0f
private const val BOOKEND_HEIGHT = 0.56f
private const val REST_HEIGHT = 0.28f
private const val PREP_HEIGHT = 0.18f
private const val BOOKEND_ALPHA = 0.45f
private const val MAX_GAP_SHARE = 0.30f
private const val MIN_BAR_PX = 1.5f

@PreviewFormFactors
@Composable
private fun TimelineWaveformPreview() {
    val tabata = IntervalConfig(workSeconds = 20, restSeconds = 10, rounds = 8)
    val mvo2 = IntervalConfig(workSeconds = 15, restSeconds = 15, rounds = 20)
    val sequence = IntervalConfig(
        workSeconds = 30,
        restSeconds = 15,
        rounds = 4,
        then = listOf(Block(workSeconds = 45, restSeconds = 15, rounds = 3)),
        blockRestSeconds = 60,
        warmUpSeconds = 120,
        coolDownSeconds = 120,
    )
    BellcrushTheme {
        Column(Modifier.padding(Spacing.space16), verticalArrangement = Arrangement.spacedBy(Spacing.space16)) {
            Timeline(tabata)
            MiniTimeline(tabata)
            Timeline(mvo2, showPrep = false)
            Timeline(sequence)
        }
    }
}
