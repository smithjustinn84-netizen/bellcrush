package dev.justinsmith.lift.ui.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.DemoDisplayMode
import dev.justinsmith.bellcrush.ui.ExerciseDemoCanvas
import dev.justinsmith.bellcrush.ui.ExerciseDemoColors
import dev.justinsmith.bellcrush.ui.ExerciseRep
import dev.justinsmith.bellcrush.ui.KettlebellReps
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.rememberRepPlayer

/**
 * [rep] done over and over as a ghost beside a running timer ([DemoDisplayMode.Ghost]): the figure and what it
 * holds as one quiet outline, [size] square ([Sizes.figureGhost] unless a stage gives it more), with no ground of
 * its own, so it stands on whatever it is laid on (give it [colors] for that ground). It is there to be glanced
 * at, not tapped: the words beside it name the lift, so it is read aloud only when handed a
 * [contentDescription]. [paused] holds it where it is, as a timer that is over does; it stops by itself off
 * screen, and stands still for whoever asks for less motion. [solid] is for a timer read from across the room, where an
 * outline is lost: the figure filled in, in plaster white.
 */
@Composable
fun ExerciseGhost(
    rep: ExerciseRep,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    paused: Boolean = false,
    colors: ExerciseDemoColors = ExerciseDemoColors.theme(),
    size: Dp = Sizes.figureGhost,
    solid: Boolean = false,
) {
    val player = rememberRepPlayer(rep)
    LaunchedEffect(player, paused) {
        if (paused) player.pause() else player.play()
    }
    ExerciseDemoCanvas(
        rep = rep,
        modifier = modifier.size(size).then(if (solid) Modifier.graphicsLayer { colorFilter = plaster } else Modifier),
        progress = player.heldAt,
        colors = if (solid) colors.copy(shadow = Color.Transparent) else colors,
        contentDescription = contentDescription,
        position = player.position,
        mode = if (solid) DemoDisplayMode.Compact else DemoDisplayMode.Ghost,
    )
}

/** How much of a colour's lightness each channel is. */
private val LIGHTNESS = floatArrayOf(0.30f, 0.59f, 0.11f)

/** Every colour to its lightness, and that lifted to between a light grey and white. */
private val plaster = ColorFilter.colorMatrix(
    ColorMatrix(
        FloatArray(ColorMatrix().values.size) { cell ->
            val row = cell / MATRIX_ROW
            when {
                row == ALPHA -> if (cell % MATRIX_ROW == ALPHA) 1f else 0f
                cell % MATRIX_ROW == OFFSET -> PLASTER_LEAST * MAX_CHANNEL
                cell % MATRIX_ROW == ALPHA -> 0f
                else -> LIGHTNESS[cell % MATRIX_ROW] * PLASTER_RANGE
            }
        },
    ),
)

private const val MATRIX_ROW = 5
private const val ALPHA = 3
private const val OFFSET = 4
private const val MAX_CHANNEL = 255f
private const val PLASTER_LEAST = 0.46f
private const val PLASTER_RANGE = 0.9f

/** Ghosts held partway through a rep, on a surface and on the workout's ground, each over the figure filled in. */
@PreviewFormFactors
@Composable
private fun ExerciseGhostPreview() {
    val reps = listOf(
        KettlebellReps.Snatch,
        KettlebellReps.GobletSquat,
        KettlebellReps.GetUp,
        BarbellBackSquatDemo,
        HaloDemo,
    )
    BellcrushTheme {
        Column {
            GhostRows(reps, BellcrushTheme.palette.surface, ExerciseDemoColors.theme())
            GhostRows(reps, BellcrushTheme.workout.ground, ExerciseDemoColors.workout())
        }
    }
}

@Composable
private fun GhostRows(reps: List<ExerciseRep>, ground: Color, colors: ExerciseDemoColors) {
    Column(
        Modifier.background(ground).padding(Spacing.space16),
        verticalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        listOf(DemoDisplayMode.Ghost, DemoDisplayMode.Compact).forEach { mode ->
            listOf(PREVIEW_EARLY, PREVIEW_LATE).forEach { at ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
                    reps.forEach { rep ->
                        ExerciseDemoCanvas(
                            rep = rep,
                            modifier = Modifier.size(Sizes.figureGhost),
                            progress = at,
                            colors = colors,
                            mode = mode,
                            tracksView = false,
                        )
                    }
                }
            }
        }
    }
}

private const val PREVIEW_EARLY = 0.3f
private const val PREVIEW_LATE = 0.7f
