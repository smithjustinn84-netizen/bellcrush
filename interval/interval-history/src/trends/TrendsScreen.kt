package dev.justinsmith.bellcrush.trends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.history.SummaryCard
import dev.justinsmith.bellcrush.history.WentCounts
import dev.justinsmith.bellcrush.history.WorkoutKind
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.trends_close_cd
import dev.justinsmith.bellcrush.history.resources.trends_empty
import dev.justinsmith.bellcrush.history.resources.trends_records_count
import dev.justinsmith.bellcrush.history.resources.trends_records_title
import dev.justinsmith.bellcrush.history.resources.trends_recovery_bpm
import dev.justinsmith.bellcrush.history.resources.trends_recovery_cd
import dev.justinsmith.bellcrush.history.resources.trends_recovery_faster
import dev.justinsmith.bellcrush.history.resources.trends_recovery_hint
import dev.justinsmith.bellcrush.history.resources.trends_recovery_range
import dev.justinsmith.bellcrush.history.resources.trends_recovery_slower
import dev.justinsmith.bellcrush.history.resources.trends_recovery_steady
import dev.justinsmith.bellcrush.history.resources.trends_recovery_title
import dev.justinsmith.bellcrush.history.resources.trends_test_cd
import dev.justinsmith.bellcrush.history.resources.trends_test_change
import dev.justinsmith.bellcrush.history.resources.trends_tests_title
import dev.justinsmith.bellcrush.history.resources.trends_title
import dev.justinsmith.bellcrush.model.Partner
import dev.justinsmith.bellcrush.model.Position
import dev.justinsmith.bellcrush.platform.heartLoad
import dev.justinsmith.bellcrush.timer.WeightUnit
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ChartEnds
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TabGrid
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.PersonalRecord
import dev.justinsmith.lift.domain.TestId
import dev.justinsmith.lift.domain.strengthTest
import dev.justinsmith.lift.ui.LoadArt
import dev.justinsmith.lift.ui.Sparkline
import dev.justinsmith.lift.ui.liftName
import dev.justinsmith.lift.ui.recordLine
import dev.justinsmith.lift.ui.testCount
import dev.justinsmith.lift.ui.testName
import dev.justinsmith.lift.ui.testResultLine
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.max
import kotlin.math.min
import kotlin.time.Duration.Companion.seconds

/** Resolves the page's ViewModel and binds it to [TrendsScreen]. [inPane] when it sits beside the Log. */
@Composable
fun TrendsRoute(onBack: () -> Unit, modifier: Modifier = Modifier, inPane: Boolean = false) {
    val viewModel = koinViewModel<TrendsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    TrendsScreen(state, onBack, modifier, inPane)
}

/**
 * How training has gone over the last twelve weeks, from both sides' logs: the time a week, the weight lifted and
 * the heart's load, each against a usual week; how fast the heart comes down after work; the records set, newest
 * first; and each test's results at one bell. A card with nothing to draw is left out.
 */
@Composable
fun TrendsScreen(state: TrendsUiState, onBack: () -> Unit, modifier: Modifier = Modifier, inPane: Boolean = false) {
    val palette = BellcrushTheme.palette
    var picked by rememberSaveable { mutableStateOf<TrendMetric?>(null) }
    val shown = state.trends.metrics.let { metrics -> picked?.takeIf { it in metrics } ?: metrics.firstOrNull() }
    TabGrid(
        stringResource(Res.string.trends_title),
        modifier,
        navigation = if (inPane) null else ({ BackAction(onBack) }),
        actions = {
            if (inPane) IconAction(BellcrushIcons.Close, stringResource(Res.string.trends_close_cd), onBack)
        },
    ) {
        if (state.loading) return@TabGrid
        if (state.trends.empty) {
            item(key = "empty") {
                Text(
                    stringResource(Res.string.trends_empty),
                    style = BellcrushTheme.type.body,
                    color = palette.textDim,
                    modifier = Modifier.padding(horizontal = Spacing.space16),
                )
            }
            return@TabGrid
        }
        shown?.let { metric ->
            item(key = "board") {
                Column(Modifier.seam(), verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
                    TrendBoard(state.trends, state.unit, state.dates, metric, { picked = it })
                    if (metric == TrendMetric.Rounds) RoundTags(state.trends)
                }
            }
        }
        if (state.trends.recovery.isNotEmpty()) {
            item(key = "recovery") { Box(Modifier.seam()) { RecoveryTrend(state.trends, state.recoveryDates) } }
        }
        if (state.records.isNotEmpty()) {
            item(key = "records") { Box(Modifier.seam()) { Records(state.records, state.trends.recordsInWeeks) } }
        }
        if (state.trends.tests.isNotEmpty()) {
            item(key = "tests") { Box(Modifier.seam()) { Tests(state.trends.tests, state.testDates) } }
        }
    }
}

/** The heart's drop a minute into its rests, a workout a point, the first and latest, and which way it is going. */
@Composable
private fun RecoveryTrend(trends: Trends, dates: LineDates?) {
    val palette = BellcrushTheme.palette
    val drops = trends.recovery.map { it.drop }
    SummaryCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
            Text(
                stringResource(Res.string.trends_recovery_title),
                style = BellcrushTheme.type.section,
                color = palette.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(Res.string.trends_recovery_hint),
                style = BellcrushTheme.type.caption,
                color = palette.textDim,
            )
        }
        Text(
            if (drops.size == 1) {
                stringResource(Res.string.trends_recovery_bpm, drops.single())
            } else {
                stringResource(Res.string.trends_recovery_range, drops.first(), drops.last())
            },
            style = BellcrushTheme.type.title,
            color = palette.text,
        )
        if (drops.size > 1) {
            Sparkline(
                heights = drops.heights(),
                description = stringResource(
                    Res.string.trends_recovery_cd,
                    drops.size,
                    drops.joinToString(),
                ),
            )
            dates?.let { ChartEnds(it.first, it.latest) }
        }
        trends.recoveryDirection?.let { direction ->
            Text(
                stringResource(
                    when (direction) {
                        RecoveryDirection.Faster -> Res.string.trends_recovery_faster
                        RecoveryDirection.Steady -> Res.string.trends_recovery_steady
                        RecoveryDirection.Slower -> Res.string.trends_recovery_slower
                    },
                ),
                style = BellcrushTheme.type.meta,
                color = if (direction == RecoveryDirection.Slower) palette.textDim else palette.text,
            )
        }
    }
}

/** The records set, newest first, a row each: the lift, the record as it stood after, and the day. */
@Composable
private fun Records(records: List<RecordLine>, inWeeks: Int) {
    val palette = BellcrushTheme.palette
    TitledTile(stringResource(Res.string.trends_records_title)) {
        if (inWeeks > 0) {
            Text(
                pluralStringResource(Res.plurals.trends_records_count, inWeeks, inWeeks),
                style = BellcrushTheme.type.meta,
                color = palette.textDim,
                modifier = Modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space12),
            )
            RowDivider()
        }
        records.forEachIndexed { index, line ->
            if (index > 0) RowDivider()
            RecordRow(line)
        }
    }
}

@Composable
private fun RecordRow(line: RecordLine) {
    val palette = BellcrushTheme.palette
    val record = line.moment.record
    val load = record.load
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space16),
    ) {
        LoadArt(load, Modifier.size(IntervalSizes.recordLoad))
        Column(Modifier.weight(1f)) {
            Text(liftName(record.exercise, record.double), style = BellcrushTheme.type.section, color = palette.text)
            Text(recordLine(record), style = BellcrushTheme.type.meta, color = palette.textDim)
        }
        Text(line.date, style = BellcrushTheme.type.meta, color = palette.textDim)
    }
}

/** What the record was set with, to draw beside it; null for one with no weight. */
private val PersonalRecord.load: Load?
    get() {
        val kg = when (this) {
            is PersonalRecord.Weighted -> heaviestKg
            is PersonalRecord.Held -> heaviestKg
            is PersonalRecord.Banded -> 0.0
        }
        return if (kg > 0) Load.of(exercise.equipment, kg, double) else null
    }

/** Each test attempted: its latest result at its bell, the first there beside it, and the line of them. */
@Composable
private fun Tests(tests: List<TestTrend>, dates: Map<TestId, LineDates>) {
    val palette = BellcrushTheme.palette
    TitledTile(stringResource(Res.string.trends_tests_title)) {
        tests.forEachIndexed { index, trend ->
            if (index > 0) RowDivider()
            val test = strengthTest(trend.test)
            val name = testName(trend.test)
            val latest = testResultLine(test, trend.latest, trend.load)
            Column(
                Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
                verticalArrangement = Arrangement.spacedBy(Spacing.space8),
            ) {
                Column {
                    Text(name, style = BellcrushTheme.type.label, color = palette.text)
                    Text(latest, style = BellcrushTheme.type.meta, color = palette.textDim)
                    if (trend.results.size > 1) {
                        Text(
                            stringResource(
                                Res.string.trends_test_change,
                                testCount(test, trend.first),
                                testCount(test, trend.latest),
                            ),
                            style = BellcrushTheme.type.meta,
                            color = palette.accent,
                        )
                    }
                }
                if (trend.results.size > 1) {
                    Sparkline(
                        heights = trend.results.heights(),
                        description = stringResource(
                            Res.string.trends_test_cd,
                            name,
                            latest,
                            trend.results.joinToString(),
                        ),
                    )
                    dates[trend.test]?.let { ChartEnds(it.first, it.latest) }
                }
            }
        }
    }
}

/** These values as a line's heights, the lowest at the foot and the highest at the top; level ones run mid-height. */
private fun List<Int>.heights(): List<Float> {
    val low = min()
    val span = max() - low
    return map { if (span == 0) LEVEL_HEIGHT else (it - low).toFloat() / span }
}

private const val LEVEL_HEIGHT = 0.5f

@PreviewFormFactors
@Composable
private fun TrendsScreenPreview() {
    val trends = previewTrends()
    BellcrushTheme {
        TrendsScreen(
            TrendsUiState(
                trends = trends,
                unit = WeightUnit.Kg,
                dates = previewDates,
                records = trends.records.mapIndexed { i, record ->
                    RecordLine("Nov ${PREVIEW_RECORD_DAY - i}", record)
                },
                loading = false,
            ),
            onBack = {},
        )
    }
}

/** Twelve weeks of a lifter's training, for the previews of this page and of its board. */
@Suppress("detekt.MagicNumber") // Sample records and rounds.
internal fun previewTrends(): Trends {
    val weeks = PREVIEW_MINUTES.mapIndexed { i, minutes ->
        val strength = minutes * 6 / 10
        val conditioning = if (i % 3 == 1) 0 else minutes * 3 / 10
        val mobility = minutes - strength - conditioning
        val lifted = strength * PREVIEW_KG_A_MINUTE
        TrendWeek(
            weekStart = i * PREVIEW_DAYS_PER_WEEK.toLong(),
            minutes = minutes,
            lifted = lifted,
            heartLoad = minutes * PREVIEW_LOAD_A_MINUTE / PREVIEW_LOAD_SCALE,
            current = i == PREVIEW_MINUTES.lastIndex,
            rounds = PREVIEW_ROUNDS[i],
            time = listOf(
                KindTime(WorkoutKind.Strength, strength * SECONDS_PER_MINUTE),
                KindTime(WorkoutKind.Conditioning, conditioning * SECONDS_PER_MINUTE),
                KindTime(WorkoutKind.Mobility, mobility * SECONDS_PER_MINUTE),
            ).filter { it.seconds > 0 },
            moved = previewBells(i, lifted),
        )
    }
    fun record(exercise: BuiltInExercise, kg: Double, reps: Int) =
        PersonalRecord.Weighted(exercise, heaviestKg = kg, repsAtHeaviest = reps, mostReps = reps, mostRepsKg = kg)
    return Trends(
        weeks = weeks,
        recovery = PREVIEW_DROPS.mapIndexed { i, drop -> RecoveryPoint(i.toLong(), drop) },
        records = listOf(
            RecordMoment(0, "s", record(BuiltInExercise.Snatch, 24.0, PREVIEW_RECORD_REPS)),
            RecordMoment(0, "p", record(BuiltInExercise.Press, 20.0, 5)),
            RecordMoment(0, "g", record(BuiltInExercise.GobletSquat, 28.0, 8)),
        ),
        recordsInWeeks = 3,
        tests = listOf(TestTrend(TestId.SnatchTest, Load.Bell(PREVIEW_BELL), PREVIEW_TESTS)),
        partners = listOf(
            PartnerRounds(Partner.Newer, rounds = 4, WentCounts(well = 3)),
            PartnerRounds(Partner.Better, rounds = 7, WentCounts(well = 1, even = 2, rough = 3)),
        ),
        stuck = listOf(StuckRounds(Position.HalfGuard, rounds = 4), StuckRounds(Position.BackTaken, rounds = 1)),
    )
}

/** The bells behind [lifted] in the preview's week [i]: a heavier one joining as the weeks go on. */
@Suppress("detekt.MagicNumber") // Sample weeks.
private fun previewBells(i: Int, lifted: Double): List<BellMoved> = when {
    lifted <= 0 -> emptyList()
    i < 4 -> listOf(BellMoved(16.0, lifted * 0.6), BellMoved(20.0, lifted * 0.4))
    i < 8 -> listOf(BellMoved(16.0, lifted * 0.3), BellMoved(20.0, lifted * 0.4), BellMoved(24.0, lifted * 0.3))
    else -> listOf(BellMoved(20.0, lifted * 0.3), BellMoved(24.0, lifted * 0.5), BellMoved(28.0, lifted * 0.2))
}

internal val previewDates = listOf(
    "Aug 31", "Sep 7", "Sep 14", "Sep 21", "Sep 28", "Oct 5", "Oct 12", "Oct 19", "Oct 26", "Nov 2", "Nov 9", "Nov 16",
)

private const val SECONDS_PER_MINUTE = 60
private const val PREVIEW_RECORD_DAY = 19
private val PREVIEW_MINUTES = listOf(95, 120, 80, 140, 0, 110, 150, 135, 160, 90, 170, 60)
private val PREVIEW_ROUNDS = listOf(5, 6, 0, 5, 0, 4, 6, 5, 7, 3, 6, 5)
private val PREVIEW_DROPS = listOf(22, 24, 23, 26, 25, 28, 29, 31)
private val PREVIEW_TESTS = listOf(78, 86, 94, 100)
private const val PREVIEW_DAYS_PER_WEEK = 7
private const val PREVIEW_KG_A_MINUTE = 24.0
private const val PREVIEW_LOAD_A_MINUTE = 3
private const val PREVIEW_LOAD_SCALE = 2
private const val PREVIEW_BELL = 24.0
private const val PREVIEW_RECORD_REPS = 12
