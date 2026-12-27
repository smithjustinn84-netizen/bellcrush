package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.platform.DEFAULT_MAX_BPM
import dev.justinsmith.bellcrush.platform.heartRateZone
import dev.justinsmith.bellcrush.timer.formatElapsed
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.HeartReading
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.LocalRestingHeartRate
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.ScaledHeartRateChart
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.ZoneBreakdown
import dev.justinsmith.bellcrush.ui.countUp
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.PersonalRecord
import dev.justinsmith.lift.domain.tonnage
import dev.justinsmith.lift.ui.RecordRow
import dev.justinsmith.lift.ui.StatTile
import dev.justinsmith.lift.ui.resources.Res
import dev.justinsmith.lift.ui.resources.session_heart_average_peak
import dev.justinsmith.lift.ui.resources.session_moved
import dev.justinsmith.lift.ui.resources.session_time
import dev.justinsmith.lift.ui.resources.summary_records
import dev.justinsmith.lift.ui.resources.summary_reps
import dev.justinsmith.lift.ui.tonnageValue
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * A finished session's numbers: its time and reps, the weight moved, its heart rate once read from the health
 * store, then the [records] it set, if any, each tagged when [highlight]. The summary shows them as a session
 * ends, counting them up from nothing as they arrive ([countUp]), without the weight where its poster says it
 * ([moved]); its page in History shows them at once. The heart rate's zones are worked out from [maxBpm].
 */
@Composable
fun SessionStats(
    session: LiftSession,
    records: List<PersonalRecord>,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    countUp: Boolean = false,
    maxBpm: Int = DEFAULT_MAX_BPM,
    moved: Boolean = true,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
        TilePair(
            {
                StatTile(
                    stringResource(Res.string.session_time),
                    formatElapsed(countUp(session.elapsedSeconds(0), countUp)),
                    it,
                )
            },
            { StatTile(stringResource(Res.string.summary_reps), countUp(session.reps, countUp).toString(), it) },
        )
        if (moved) MovedTile(session, countUp)
        val average = session.averageBpm
        val peak = session.peakBpm
        if (average != null && peak != null) {
            // As the live heart card reads: the average with its zone, its dot held still since the session is
            // over, then the session's heart rate and its time in each zone, and the peak.
            ListCard {
                Column(
                    Modifier.padding(Spacing.space16),
                    verticalArrangement = Arrangement.spacedBy(Spacing.space12),
                ) {
                    HeartReading(
                        average,
                        heartRateZone(average, maxBpm, LocalRestingHeartRate.current),
                        onWorkoutGround = false,
                        beating = false,
                    )
                    val samples = session.heartRateSamples
                    if (!samples.isNullOrEmpty()) {
                        ScaledHeartRateChart(samples, maxBpm = maxBpm)
                        ZoneBreakdown(samples, maxBpm = maxBpm)
                    }
                    Text(
                        stringResource(Res.string.session_heart_average_peak, peak),
                        style = BellcrushTheme.type.meta,
                        color = BellcrushTheme.palette.textDim,
                    )
                }
            }
        }
        if (records.isNotEmpty()) {
            TitledTile(stringResource(Res.string.summary_records)) {
                records.forEachIndexed { i, record ->
                    if (i > 0) RowDivider()
                    RecordRow(record, tagged = highlight)
                }
            }
        }
    }
}

/** The weight moved, counting up whole and reading to the half once it has landed. */
@Composable
private fun MovedTile(session: LiftSession, countUp: Boolean) {
    StatTile(
        stringResource(Res.string.session_moved),
        tonnageValue(countedTonnage(session, countUp), LocalWeightUnit.current),
        Modifier.fillMaxWidth(),
    )
}

/** What [session] moved in the user's unit, on its way up from nothing with [countUp]: whole until it has landed. */
@Composable
fun countedTonnage(session: LiftSession, countUp: Boolean): Double {
    val tonnage = session.tonnage(LocalWeightUnit.current)
    val whole = tonnage.roundToInt()
    val counted = countUp(whole, countUp)
    return if (counted == whole) tonnage else counted.toDouble()
}

/**
 * Two tiles side by side, or with large text one over the other, each the whole width: half a phone's width breaks
 * a clock in two ("25:0 / 0").
 */
@Composable
private fun TilePair(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Sizes.seam),
        verticalArrangement = Arrangement.spacedBy(Sizes.seam),
        maxItemsInEachRow = if (isLargeText()) 1 else 2,
    ) {
        first(Modifier.weight(1f))
        second(Modifier.weight(1f))
    }
}
