package dev.justinsmith.bellcrush.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import dev.justinsmith.bellcrush.model.SnatchCount
import dev.justinsmith.bellcrush.timer.IntervalConfig
import dev.justinsmith.bellcrush.timer.WorkoutEngine
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.SnatchAsk
import dev.justinsmith.bellcrush.ui.SnatchQuestion
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.risingEnter
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.summary_hand_care
import org.jetbrains.compose.resources.stringResource

/**
 * The summary's snatches: "About how many snatches a set?" ([ask], counted through [onCount]), then how to look after
 * the hands, as Lift's summary says it, rising in once the count and the day's others come to enough ([handCare]).
 * Under the summary's lines, as wide as its content, on the card the heart rate takes above it.
 */
@Composable
internal fun SummarySnatches(
    ask: SnatchAsk,
    handCare: Boolean,
    onCount: (SnatchCount?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .tile()
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SnatchQuestion(ask, onCount = onCount)
        AnimatedVisibility(handCare, enter = risingEnter()) {
            Text(
                stringResource(Res.string.summary_hand_care),
                style = BellcrushTheme.type.meta,
                color = BellcrushTheme.palette.textDim,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.space12),
            )
        }
    }
}

/** The summary of a workout whose snatches are counted, the count open and the hands' line under it. */
@PreviewFormFactors
@Composable
private fun SummarySnatchesPreview() {
    val done = generateSequence(WorkoutEngine.start(IntervalConfig()).state) { WorkoutEngine.advance(it).state }
        .first { it.isDone }
    val counted = SnatchCount(perSet = 8, bellKg = 16.0)
    val bells = listOf(12.0, 16.0, 20.0)
    WorkoutPreview(
        done.toUiState(running = false, elapsedSeconds = done.config.totalSeconds).copy(
            snatches = SnatchAsk(counted, opensOn = counted, bells = bells),
            handCare = true,
        ),
    )
}
