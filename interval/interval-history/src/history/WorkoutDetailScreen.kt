package dev.justinsmith.bellcrush.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.data.FlowStore
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.common_cancel
import dev.justinsmith.bellcrush.history.resources.common_joined
import dev.justinsmith.bellcrush.history.resources.detail_cap_block
import dev.justinsmith.bellcrush.history.resources.detail_cap_pace
import dev.justinsmith.bellcrush.history.resources.detail_cap_rounds
import dev.justinsmith.bellcrush.history.resources.detail_cap_splits
import dev.justinsmith.bellcrush.history.resources.detail_close_cd
import dev.justinsmith.bellcrush.history.resources.detail_delete_confirm
import dev.justinsmith.bellcrush.history.resources.detail_delete_menu
import dev.justinsmith.bellcrush.history.resources.detail_delete_text
import dev.justinsmith.bellcrush.history.resources.detail_delete_title
import dev.justinsmith.bellcrush.history.resources.detail_how_it_went
import dev.justinsmith.bellcrush.history.resources.detail_note_placeholder
import dev.justinsmith.bellcrush.history.resources.detail_plan_again
import dev.justinsmith.bellcrush.history.resources.detail_planned_done
import dev.justinsmith.bellcrush.history.resources.detail_repeat
import dev.justinsmith.bellcrush.history.resources.detail_share_menu
import dev.justinsmith.bellcrush.history.resources.detail_work
import dev.justinsmith.bellcrush.history.resources.history_calories
import dev.justinsmith.bellcrush.history.resources.history_ended_early
import dev.justinsmith.bellcrush.history.resources.history_more_options_cd
import dev.justinsmith.bellcrush.history.resources.notice_undo
import dev.justinsmith.bellcrush.history.resources.notice_workout_deleted
import dev.justinsmith.bellcrush.model.CapScore
import dev.justinsmith.bellcrush.model.PerceivedEffort
import dev.justinsmith.bellcrush.model.PlanWorkout
import dev.justinsmith.bellcrush.model.SnatchCount
import dev.justinsmith.bellcrush.plan.AddToPlanSheet
import dev.justinsmith.bellcrush.plan.DayChoice
import dev.justinsmith.bellcrush.platform.HeartRate
import dev.justinsmith.bellcrush.platform.Recovery
import dev.justinsmith.bellcrush.platform.Sharer
import dev.justinsmith.bellcrush.platform.days
import dev.justinsmith.bellcrush.platform.heartLoad
import dev.justinsmith.bellcrush.platform.heartRateZone
import dev.justinsmith.bellcrush.timer.MILLIS_PER_SECOND
import dev.justinsmith.bellcrush.timer.SECONDS_PER_MINUTE
import dev.justinsmith.bellcrush.timer.builtInPresets
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.timer.formatCount
import dev.justinsmith.bellcrush.timer.weekdayOf
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushMenu
import dev.justinsmith.bellcrush.ui.BellcrushMenuItem
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ConfirmDialog
import dev.justinsmith.bellcrush.ui.HeartReading
import dev.justinsmith.bellcrush.ui.HowWasIt
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.LocalRestingHeartRate
import dev.justinsmith.bellcrush.ui.NoticeAction
import dev.justinsmith.bellcrush.ui.Poster
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.ScaledHeartRateChart
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.SnatchQuestion
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TabGrid
import dev.justinsmith.bellcrush.ui.Timeline
import dev.justinsmith.bellcrush.ui.ZoneBreakdown
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.LoggedPoster
import dev.justinsmith.bellcrush.ui.bell.StageCaption
import dev.justinsmith.bellcrush.ui.bell.StagePile
import dev.justinsmith.bellcrush.ui.bell.loggedField
import dev.justinsmith.bellcrush.ui.effortWord
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.workoutDescription
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Resolves the page's ViewModel for the workout stored under [id] and binds it to [WorkoutDetailScreen].
 * Repeating puts it on the Timer, then [onStartWorkout] (a flow, by its key, without the Timer); once it is gone, deleted here or cleared, [onBack].
 * [inPane] when it sits beside History's log.
 */
@Composable
fun WorkoutDetailRoute(
    id: Long,
    onBack: () -> Unit,
    onStartWorkout: (flow: String?) -> Unit,
    modifier: Modifier = Modifier,
    inPane: Boolean = false,
) {
    val sharer = koinInject<Sharer>()
    val flows = koinInject<FlowStore>()
    val viewModel = koinViewModel<WorkoutDetailViewModel>(key = "workout-$id") { parametersOf(id) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Each time the page comes into view without a heart rate: a watch may have synced since the summary.
    val unread = state.workout?.heartRate == null
    LifecycleStartEffect(unread) {
        if (unread) viewModel.readHeartRate()
        onStopOrDispose {}
    }
    val gone = state.workout == null
    val leave by rememberUpdatedState(onBack)
    LaunchedEffect(gone) { if (gone) leave() }
    val notices = LocalNotices.current
    val undo = stringResource(Res.string.notice_undo)
    val deleted = stringResource(Res.string.notice_workout_deleted)
    WorkoutDetailScreen(
        state = state,
        onBack = onBack,
        onRepeat = {
            val flow = state.workout?.config?.let { flowKeyOf(it, flows.flows.value) }
            if (flow == null) viewModel.putOnTimer()
            onStartWorkout(flow)
        },
        // The notice outlives this page, which leaves once the workout is gone.
        onDelete = {
            viewModel.delete()
            notices.show(deleted, NoticeAction(undo, viewModel::restore))
        },
        onPlanWeekly = viewModel::planWeekly,
        onPlanOnce = viewModel::planOnce,
        onUseMax = viewModel::useMaxHeartRate,
        modifier = modifier,
        inPane = inPane,
        onShare = sharer::shareText,
        onSharePicture = { sharer.shareImage(SHARED_PICTURE, it) },
        onCountSnatches = viewModel::countSnatches,
        onEffortChange = viewModel::setEffort,
        onNoteChange = viewModel::setNote,
    )
}

/**
 * One finished workout: when it was, its shape and timeline, its figures, and the ways to repeat it now,
 * plan it again, share it as a picture or in words, or (from the overflow, behind a confirmation) delete it.
 * Beside History's log ([inPane]) it closes rather than going back, as Settings does beside the Timer.
 */
@Composable
fun WorkoutDetailScreen(
    state: WorkoutDetailUiState,
    onBack: () -> Unit,
    onRepeat: () -> Unit,
    onDelete: () -> Unit,
    onPlanWeekly: (PlanWorkout, Set<Int>) -> Unit,
    onPlanOnce: (PlanWorkout, Long) -> Unit,
    modifier: Modifier = Modifier,
    inPane: Boolean = false,
    onShare: (String) -> Unit = {},
    onCountSnatches: (SnatchCount?) -> Unit = {},
    onUseMax: (Int) -> Unit = {},
    onEffortChange: (PerceivedEffort?) -> Unit = {},
    onNoteChange: (String) -> Unit = {},
    onSharePicture: suspend (ByteArray) -> Unit = {},
) {
    val workout = state.workout ?: return
    var sharing by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    var planning by rememberSaveable { mutableStateOf(false) }
    val title = workout.presetName ?: workoutDescription(workout.config)
    val shareText = workoutShareText(workout)
    val coach = LocalCoach.current
    val ink = loggedField(coach).ink
    TabGrid(
        title,
        modifier,
        poster = Poster(loggedField(coach)) { insets ->
            DetailPoster(workout, title, coach, insets, beside = inPane) {
                if (inPane) {
                    Spacer(Modifier.weight(1f))
                    IconAction(BellcrushIcons.Close, stringResource(Res.string.detail_close_cd), onBack, tint = ink)
                } else {
                    BackAction(onBack, Modifier.offset(x = -Spacing.space12), tint = ink)
                    Spacer(Modifier.weight(1f))
                }
                DetailMenu(ink, onShare = { sharing = true }, onDelete = { confirming = true })
            }
        },
    ) {
        item(key = "total") { DetailTotal(workout, Modifier.seam()) }
        workout.heartRate?.let { item(key = "heart") { DetailHeart(workout, it, onUseMax, Modifier.seam()) } }
        item(key = "how") { DetailHow(workout, onEffortChange, onNoteChange, Modifier.seam()) }
        workout.snatches?.let { ask ->
            item(key = "snatches") { SummaryCard(Modifier.seam()) { SnatchQuestion(ask, onCountSnatches) } }
        }
        item(key = "again") {
            Column(
                Modifier.padding(Spacing.space16),
                verticalArrangement = Arrangement.spacedBy(Spacing.space8),
            ) {
                AccentButton(stringResource(Res.string.detail_repeat), onRepeat, Modifier.fillMaxWidth())
                SecondaryButton(
                    stringResource(Res.string.detail_plan_again),
                    { planning = true },
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
    if (planning) {
        AddToPlanSheet(
            choices = state.choices,
            days = state.days,
            onPlanWeekly = onPlanWeekly,
            onPlanOnce = onPlanOnce,
            onDismiss = { planning = false },
            weekday = state.todayWeekday,
        )
    }
    if (sharing) DetailShareSheet(workout, shareText, onShare, onSharePicture) { sharing = false }
    if (confirming) {
        ConfirmDialog(
            title = stringResource(Res.string.detail_delete_title),
            text = stringResource(Res.string.detail_delete_text, title, dayHeading(workout.day)),
            confirm = stringResource(Res.string.detail_delete_confirm),
            dismiss = stringResource(Res.string.common_cancel),
            onConfirm = {
                confirming = false
                onDelete()
            },
            onDismiss = { confirming = false },
            destructive = true,
        )
    }
}

/** The page's overflow in the poster's [ink]: Share, as a picture or in words, and Delete, which asks first. */
@Composable
private fun DetailMenu(ink: Color, onShare: () -> Unit, onDelete: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    BellcrushMenu(
        expanded = open,
        onExpandedChange = { open = it },
        items = {
            BellcrushMenuItem(
                stringResource(Res.string.detail_share_menu),
                onClick = {
                    open = false
                    onShare()
                },
            )
            BellcrushMenuItem(stringResource(Res.string.detail_delete_menu), onDelete, destructive = true)
        },
    ) {
        IconAction(
            BellcrushIcons.More,
            stringResource(Res.string.history_more_options_cd),
            onClick = { open = true },
            tint = ink,
        )
    }
}

/**
 * The workout with the lights down: the coach asleep on how long it went, and under it its name, its shape, when it was
 * and whether it was planned or cut short.
 */
@Composable
private fun DetailPoster(
    workout: FinishedWorkout,
    title: String,
    coach: BellBody,
    insets: PaddingValues,
    beside: Boolean,
    bar: @Composable RowScope.() -> Unit,
) {
    val field = loggedField(coach)
    LoggedPoster(coach, workout.total, insets, pile = StagePile(workout.rounds), beside = beside, bar = bar) {
        StageCaption(title, field.ink, Modifier.fillMaxWidth())
        if (workout.presetName != null) {
            Text(workoutDescription(workout.config), style = BellcrushTheme.type.label, color = field.ink)
        }
        val moment = stringResource(Res.string.common_joined, dayHeading(workout.day), workout.time)
        val badge = when {
            workout.endedEarly -> stringResource(Res.string.history_ended_early)
            workout.planned -> stringResource(Res.string.detail_planned_done)
            else -> null
        }
        JoinedText(moment, style = BellcrushTheme.type.label, color = field.ink)
        badge?.let { Text(it, style = BellcrushTheme.type.label, color = field.ink) }
    }
}

/**
 * Its heart rate as a workout's summary reads it: the average, its dot held still, with the heart rate drawn and its
 * time in each zone; under them the peak, the recovery and the load.
 */
@Composable
private fun DetailHeart(
    workout: FinishedWorkout,
    heartRate: HeartRate,
    onUseMax: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    SummaryCard(modifier) {
        HeartReading(
            heartRate.averageBpm,
            heartRateZone(heartRate.averageBpm, workout.maxHeartRate, LocalRestingHeartRate.current),
            onWorkoutGround = false,
            beating = false,
        )
        val samples = workout.heartRateSamples
        if (!samples.isNullOrEmpty()) {
            ScaledHeartRateChart(samples, maxBpm = workout.maxHeartRate)
            ZoneBreakdown(samples, maxBpm = workout.maxHeartRate)
        }
        HeartInsights(heartRate.peakBpm, workout.recovery, workout.heartLoad)
        workout.peakAboveMax?.let { peak -> MaxNudge(peak, workout.maxHeartRate, onUse = { onUseMax(peak) }) }
    }
}

/** How hard it felt and the note on it. */
@Composable
private fun DetailHow(
    workout: FinishedWorkout,
    onEffortChange: (PerceivedEffort?) -> Unit,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    key(workout.id) {
        HowWasIt(
            title = stringResource(Res.string.detail_how_it_went),
            efforts = PerceivedEffort.entries,
            effort = workout.effort,
            effortLabel = { effortWord(it.level) },
            onEffortChange = { picked -> onEffortChange(if (picked == workout.effort) null else picked) },
            note = workout.note.orEmpty(),
            onNoteChange = onNoteChange,
            notePlaceholder = stringResource(Res.string.detail_note_placeholder),
            noteMaxLength = PerceivedEffort.NOTE_MAX_LENGTH,
            modifier = modifier,
        )
    }
}

/** What its time went on: its rounds as bars, the work in it, and any time cap's rounds. */
@Composable
private fun DetailTotal(workout: FinishedWorkout, modifier: Modifier = Modifier) {
    SummaryCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.space16)) {
            Timeline(workout.config, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
                Stat(stringResource(Res.string.detail_work), workout.work)
                workout.calories?.let { Stat(stringResource(Res.string.history_calories), formatCount(it)) }
            }
            workout.caps.forEach { cap -> CapFigures(cap, block = cap.block.takeIf { workout.config.isSequence }) }
        }
    }
}

/**
 * A time cap's rounds and the average round, with the fastest and slowest under them; in a sequence, after its
 * [block] (0-based).
 */
@Composable
private fun CapFigures(cap: CapScore, block: Int?) {
    val palette = BellcrushTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        block?.let {
            Text(
                stringResource(Res.string.detail_cap_block, it + 1),
                style = BellcrushTheme.type.caption,
                color = palette.textDim,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
            Stat(
                stringResource(Res.string.detail_cap_rounds, cap.capSeconds / SECONDS_PER_MINUTE),
                cap.rounds.toString(),
            )
            cap.paceMillis?.let {
                Stat(stringResource(Res.string.detail_cap_pace), formatClock((it / MILLIS_PER_SECOND).toInt()))
            }
        }
        val fastest = cap.fastestMillis
        val slowest = cap.slowestMillis
        if (fastest != null && slowest != null && cap.rounds > 1) {
            Text(
                stringResource(
                    Res.string.detail_cap_splits,
                    formatClock((fastest / MILLIS_PER_SECOND).toInt()),
                    formatClock((slowest / MILLIS_PER_SECOND).toInt()),
                ),
                style = BellcrushTheme.type.meta,
                color = palette.textDim,
            )
        }
    }
}

/** The preview's today, a Thursday the 15th. */
private const val PREVIEW_TODAY = 20_741L

@PreviewFormFactors
@Composable
private fun WorkoutDetailScreenPreview() {
    val hiit = builtInPresets[1]
    val workout = FinishedWorkout(
        id = 4,
        presetName = hiit.name,
        config = hiit.config,
        day = HistoryDay.On("Wednesday, Oct 14"),
        time = "7:05 AM",
        total = "9:40",
        work = "5:00",
        rounds = hiit.config.blocks.sumOf { it.rounds },
        calories = 84,
        endedEarly = false,
        planned = true,
        effort = PerceivedEffort.Hard,
        note = "Legs heavy from Tuesday, held the pace to the end.",
        heartRate = HeartRate(averageBpm = 148, peakBpm = 174),
    )
    WorkoutDetailPreview(workout)
}

@PreviewFormFactors
@Composable
private fun WorkoutDetailScreenHeartPreview() {
    val hiit = builtInPresets[1]
    val samples = List(PREVIEW_HEART_SAMPLES) { index ->
        val inWork = index % PREVIEW_ROUND_SAMPLES < PREVIEW_WORK_SAMPLES
        PREVIEW_HEART_BASE + index / 2 + if (inWork) PREVIEW_WORK_RISE else 0
    }
    val fading = Recovery(listOf(34, 31, 26, 19), seconds = 60)
    WorkoutDetailPreview(
        FinishedWorkout(
            id = 4,
            presetName = hiit.name,
            config = hiit.config,
            day = HistoryDay.On("Wednesday, Oct 14"),
            time = "7:05 AM",
            total = "9:40",
            work = "5:00",
            rounds = hiit.config.blocks.sumOf { it.rounds },
            calories = 84,
            endedEarly = false,
            planned = true,
            heartRate = HeartRate(averageBpm = 158, peakBpm = 194),
            heartRateSamples = samples,
            recovery = fading,
            heartLoad = 41,
            peakAboveMax = 194,
        ),
    )
}

private const val PREVIEW_HEART_SAMPLES = 116
private const val PREVIEW_ROUND_SAMPLES = 15
private const val PREVIEW_WORK_SAMPLES = 8
private const val PREVIEW_HEART_BASE = 112
private const val PREVIEW_WORK_RISE = 24

@Composable
private fun WorkoutDetailPreview(workout: FinishedWorkout) {
    val state = WorkoutDetailUiState(
        workout,
        days = (0 until 14).map { DayChoice(PREVIEW_TODAY + it, weekdayOf(PREVIEW_TODAY + it), 15 + it) },
        todayWeekday = 4,
    )
    BellcrushTheme {
        WorkoutDetailScreen(
            state = state,
            onBack = {},
            onRepeat = {},
            onDelete = {},
            onPlanWeekly = { _, _ -> },
            onPlanOnce = { _, _ -> },
        )
    }
}

/** The name a workout shared as a picture goes by. */
private const val SHARED_PICTURE = "workout.png"
