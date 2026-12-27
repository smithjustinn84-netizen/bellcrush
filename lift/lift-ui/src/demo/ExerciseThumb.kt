package dev.justinsmith.lift.ui.demo

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.ui.DemoDisplayMode
import dev.justinsmith.bellcrush.ui.ExerciseDemoCanvas
import dev.justinsmith.bellcrush.ui.ExerciseRep
import dev.justinsmith.bellcrush.ui.Sizes

/**
 * A static close-up still of [rep] in a list row ([DemoDisplayMode.Thumb]): decoration beside the row's
 * words, which name the exercise, so a screen reader hears nothing of it.
 */
@Composable
fun ExerciseThumb(rep: ExerciseRep, modifier: Modifier = Modifier) {
    ExerciseDemoCanvas(
        rep = rep,
        modifier = modifier
            .size(Sizes.figureThumbWidth, Sizes.figureThumbHeight),
        progress = rep.still,
        contentDescription = null,
        mode = DemoDisplayMode.Thumb,
        tracksView = false,
    )
}
