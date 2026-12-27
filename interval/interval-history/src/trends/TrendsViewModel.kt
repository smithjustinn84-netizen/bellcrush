package dev.justinsmith.bellcrush.trends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.justinsmith.bellcrush.data.HistoryStore
import dev.justinsmith.bellcrush.data.SettingsStore
import dev.justinsmith.bellcrush.platform.DAY_CHECK_MILLIS
import dev.justinsmith.bellcrush.platform.DEFAULT_MAX_BPM
import dev.justinsmith.bellcrush.platform.TimestampFormatter
import dev.justinsmith.bellcrush.platform.WallClock
import dev.justinsmith.bellcrush.platform.days
import dev.justinsmith.bellcrush.timer.WeightUnit
import dev.justinsmith.lift.data.LiftActivity
import dev.justinsmith.lift.domain.TestId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** A record on the timeline, dated as the Log dates a day. */
data class RecordLine(val date: String, val moment: RecordMoment)

/** The dates under a line's two ends: its first point and its [latest]. */
data class LineDates(val first: String, val latest: String)

/**
 * Trends as the page shows it: [trends] with the weight in [unit], each week's Monday
 * as a date in [dates], each of [records] dated, and the dates the heart's recovery ([recoveryDates]) and each test's
 * attempts ([testDates]) run between, for those with a line. [loading] until the first is built.
 */
data class TrendsUiState(
    val trends: Trends = Trends(),
    val unit: WeightUnit = WeightUnit.Kg,
    val dates: List<String> = emptyList(),
    val records: List<RecordLine> = emptyList(),
    val recoveryDates: LineDates? = null,
    val testDates: Map<TestId, LineDates> = emptyMap(),
    val loading: Boolean = true,
)

/**
 * The Log's Trends: built again from the interval workouts, the recorded classes, Lift's sessions and the body's
 * settings as any of them changes, and at midnight, so the weeks move on with the page open. The build walks the
 * whole of both logs, so it runs on [computation].
 */
class TrendsViewModel(
    historyStore: HistoryStore,
    settingsStore: SettingsStore,
    lift: LiftActivity,
    private val timestamps: TimestampFormatter,
    clock: WallClock,
    dayCheckMillis: Long = DAY_CHECK_MILLIS,
    computation: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    val state: StateFlow<TrendsUiState> = combine(
        historyStore.history,
        historyStore.classes,
        lift.sessions,
        settingsStore.appSettings,
        clock.days(timestamps, dayCheckMillis),
    ) { history, classes, sessions, app, today ->
        val trends = trends(
            history = history,
            sessions = sessions,
            classes = classes,
            today = today,
            dayOf = timestamps::dayNumber,
            unit = app.body.unit,
            maxBpm = app.body.maxHeartRate ?: DEFAULT_MAX_BPM,
            restingBpm = app.body.restingHeartRate,
        )
        TrendsUiState(
            trends = trends,
            unit = app.body.unit,
            dates = trends.weeks.map { timestamps.dateOfDay(it.weekStart) },
            records = trends.records.map { RecordLine(timestamps.dateOfDay(it.epochDay), it) },
            recoveryDates = timestamps.ends(trends.recovery.map { it.epochDay }),
            testDates = trends.tests.mapNotNull { trend ->
                timestamps.ends(trend.days)?.let { trend.test to it }
            }.toMap(),
            loading = false,
        )
    }
        .flowOn(computation)
        .stateIn(viewModelScope, SharingStarted.Eagerly, TrendsUiState())
}

/** The dates of the first and the latest of [days], null with fewer than two, which are no line. */
private fun TimestampFormatter.ends(days: List<Long>): LineDates? =
    if (days.size < 2) null else LineDates(dateOfDay(days.first()), dateOfDay(days.last()))
