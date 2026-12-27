package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.timer.Flow
import dev.justinsmith.bellcrush.timer.builtInFlows

// A flow drawn as what is done in it: the moves themselves.

/** The move a flow is known by at a glance: its first that has a figure. */
val Flow.poseRep: ExerciseRep? get() = moves.firstNotNullOfOrNull { it.rep }

/**
 * [flow]'s moves as a strip of film: a still of each in order, its frame as wide as the move is long, running off the
 * end where there are more. Drawn, not read: the row it is on says how many there are.
 */
@Composable
fun FlowFilm(flow: Flow, modifier: Modifier = Modifier, height: Dp = IntervalSizes.film) {
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .clearAndSetSemantics {}
            .wrapContentWidth(Alignment.Start, unbounded = true),
        horizontalArrangement = Arrangement.spacedBy(Sizes.seam),
    ) {
        flow.moves.take(FILM_FRAMES).forEach { move ->
            val wide = (IntervalSizes.filmMinute * (move.totalSeconds / SECONDS_IN_MINUTE)).coerceIn(
                height,
                height * WIDEST,
            )
            Box(
                Modifier.width(wide).height(height).clipToBounds().background(Fields.mobility.fill),
                contentAlignment = Alignment.Center,
            ) { move.rep?.let { Pose(it, Modifier.requiredSize(height)) } }
        }
    }
}

/** A still of [rep] on mobility's field, as large as [size], standing at the end of what it is laid on. */
@Composable
fun BoxScope.PoseArt(rep: ExerciseRep, size: Dp, modifier: Modifier = Modifier) =
    Pose(rep, modifier.align(Alignment.BottomEnd).requiredSize(size))

/** A still of [rep] filling a swatch. */
@Composable
fun BoxScope.PoseSwatch(rep: ExerciseRep?, modifier: Modifier = Modifier) {
    rep?.let { Pose(it, modifier.align(Alignment.Center).fillMaxSize()) }
}

@Composable
private fun Pose(rep: ExerciseRep, modifier: Modifier = Modifier) = ExerciseDemoCanvas(
    rep = rep,
    modifier = modifier,
    progress = rep.still,
    colors = ExerciseDemoColors.paper,
    mode = DemoDisplayMode.Thumb,
    tracksView = false,
)

private const val FILM_FRAMES = 8
private const val WIDEST = 2.2f
private const val SECONDS_IN_MINUTE = 60f

@PreviewFormFactors
@Composable
private fun FlowFilmPreview() {
    BellcrushTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
            builtInFlows.forEach { FlowFilm(it) }
            Box(Modifier.fillMaxWidth().height(IntervalSizes.trainArtHeight).field(Fields.mobility)) {
                builtInFlows.first().poseRep?.let { PoseArt(it, IntervalSizes.trainArtHeight) }
            }
        }
    }
}
