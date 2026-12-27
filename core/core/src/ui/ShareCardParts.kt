package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/** The athlete doing [rep], held at [progress] (or the pose it is known by), standing on the card's [field]. */
@Composable
internal fun ShareFigure(rep: ExerciseRep, progress: Float?, field: Field, modifier: Modifier = Modifier) {
    val colors = remember(field) {
        ExerciseDemoColors(
            body = field.ink,
            far = field.dim,
            joint = field.fill,
            reference = field.inset,
            bell = field.ink,
        )
    }
    ExerciseDemoCanvas(
        rep,
        modifier.width(Sizes.shareFigureWidth).fillMaxHeight(),
        progress = (progress ?: rep.still).coerceIn(rep.earliest, 1f),
        colors = colors,
        mode = DemoDisplayMode.Compact,
    )
}

/** The heart rate over the workout, its peak among the figures under it. */
@Composable
internal fun ShareHeartLine(heartRate: ShareHeartRate, modifier: Modifier = Modifier) {
    if (heartRate.peakBpm == null) return
    HeartRateChart(
        samples = heartRate.samples,
        maxBpm = heartRate.maxBpm,
        marks = heartRate.marks,
        height = Sizes.shareHeartChart,
        surfaceColor = Fields.iron.fill,
        modifier = modifier.fillMaxWidth(),
    )
}
