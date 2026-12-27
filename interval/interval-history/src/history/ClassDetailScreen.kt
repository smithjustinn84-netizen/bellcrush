package dev.justinsmith.bellcrush.history

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.class_detail_close_cd
import dev.justinsmith.bellcrush.history.resources.class_detail_delete_menu
import dev.justinsmith.bellcrush.history.resources.class_detail_delete_text
import dev.justinsmith.bellcrush.history.resources.class_detail_delete_title
import dev.justinsmith.bellcrush.history.resources.class_detail_no_rounds
import dev.justinsmith.bellcrush.history.resources.class_detail_rounds
import dev.justinsmith.bellcrush.history.resources.class_round
import dev.justinsmith.bellcrush.history.resources.class_round_drop
import dev.justinsmith.bellcrush.history.resources.class_round_figures
import dev.justinsmith.bellcrush.history.resources.class_round_tag
import dev.justinsmith.bellcrush.history.resources.class_round_tag_action
import dev.justinsmith.bellcrush.history.resources.common_cancel
import dev.justinsmith.bellcrush.history.resources.common_joined
import dev.justinsmith.bellcrush.history.resources.detail_delete_confirm
import dev.justinsmith.bellcrush.history.resources.history_more_options_cd
import dev.justinsmith.bellcrush.history.resources.notice_class_deleted
import dev.justinsmith.bellcrush.model.Partner
import dev.justinsmith.bellcrush.model.Position
import dev.justinsmith.bellcrush.model.RoundTags
import dev.justinsmith.bellcrush.model.RoundWent
import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.plan.sportTitle
import dev.justinsmith.bellcrush.platform.heartLoad
import dev.justinsmith.bellcrush.platform.heartRateZone
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushMenu
import dev.justinsmith.bellcrush.ui.BellcrushMenuItem
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ConfirmDialog
import dev.justinsmith.bellcrush.ui.HeartReading
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.LocalRestingHeartRate
import dev.justinsmith.bellcrush.ui.Poster
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.ScaledHeartRateChart
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TabGrid
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.ZoneBreakdown
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.LoggedPoster
import dev.justinsmith.bellcrush.ui.bell.loggedField
import dev.justinsmith.bellcrush.ui.pressScale
import dev.justinsmith.bellcrush.ui.seam
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Resolves the page's ViewModel for the class that started at [startedAtEpochMillis] and binds it to
 * [ClassDetailScreen]; once it is gone, deleted here or cleared, [onBack]. [inPane] when it sits beside History's log.
 */
@Composable
fun ClassDetailRoute(
    startedAtEpochMillis: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    inPane: Boolean = false,
) {
    val viewModel = koinViewModel<ClassDetailViewModel>(key = "class-$startedAtEpochMillis") {
        parametersOf(startedAtEpochMillis)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val gone = state.recorded == null
    val leave by rememberUpdatedState(onBack)
    LaunchedEffect(gone) { if (gone) leave() }
    val notices = LocalNotices.current
    val deleted = stringResource(Res.string.notice_class_deleted)
    ClassDetailScreen(
        state = state,
        onBack = onBack,
        // The notice outlives this page, which leaves once the class is gone.
        onDelete = {
            viewModel.delete()
            notices.show(deleted)
        },
        onTag = viewModel::tag,
        modifier = modifier,
        inPane = inPane,
    )
}

/**
 * One class recorded on a sensor: when it was, how long, its heart rate drawn over its length with the rounds
 * shaded, then a row a round saying its length, heart rate, how far that fell after and its tags. A round's row
 * opens its [RoundTagSheet], each tap there kept at once through [onTag] (the round's number and its tags whole).
 * The overflow deletes the recording, behind a confirmation; the day it was logged on stays.
 */
@Composable
fun ClassDetailScreen(
    state: ClassDetailUiState,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onTag: (Int, RoundTags) -> Unit,
    modifier: Modifier = Modifier,
    inPane: Boolean = false,
    tagging: Int? = null,
) {
    val recorded = state.recorded ?: return
    var confirming by rememberSaveable { mutableStateOf(false) }
    // The round whose sheet is open, by its number.
    var open by rememberSaveable { mutableStateOf(tagging) }
    val title = sportTitle(recorded.sport)
    val coach = LocalCoach.current
    val ink = loggedField(coach).ink
    TabGrid(
        title,
        modifier,
        poster = Poster(loggedField(coach)) { insets ->
            ClassPoster(recorded, title, coach, insets, beside = inPane) {
                if (!inPane) BackAction(onBack, Modifier.offset(x = -Spacing.space12), tint = ink)
                Spacer(Modifier.weight(1f))
                if (inPane) {
                    IconAction(
                        BellcrushIcons.Close,
                        stringResource(Res.string.class_detail_close_cd),
                        onBack,
                        tint = ink,
                    )
                }
                ClassMenu(ink) { confirming = true }
            }
        },
    ) {
        item(key = "heart") { ClassHeart(recorded, Modifier.seam()) }
        item(key = "rounds") {
            ClassRounds(recorded.rounds, recorded.went, onOpen = { open = it }, Modifier.seam())
        }
    }
    recorded.rounds.firstOrNull { it.number == open }?.let { round ->
        RoundTagSheet(
            round,
            offersStuck = recorded.offersStuck,
            onTag = { onTag(round.number, it) },
            onDismiss = { open = null },
        )
    }
    if (confirming) {
        ConfirmDialog(
            title = stringResource(Res.string.class_detail_delete_title),
            text = stringResource(Res.string.class_detail_delete_text, title, dayHeading(recorded.day)),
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

/** The page's overflow in the poster's [ink]: Delete, which asks first. */
@Composable
private fun ClassMenu(ink: Color, onDelete: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    BellcrushMenu(
        expanded = open,
        onExpandedChange = { open = it },
        items = {
            BellcrushMenuItem(
                stringResource(Res.string.class_detail_delete_menu),
                onClick = onDelete,
                destructive = true,
            )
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

/** The class with the lights down: the coach asleep on how long it was, and under it what it was and when. */
@Composable
private fun ClassPoster(
    recorded: RecordedClass,
    title: String,
    coach: BellBody,
    insets: PaddingValues,
    beside: Boolean,
    bar: @Composable RowScope.() -> Unit,
) {
    val ink = loggedField(coach).ink
    LoggedPoster(coach, recorded.length, insets, beside = beside, bar = bar) {
        Text(
            title,
            style = BellcrushTheme.type.title,
            color = ink,
            modifier = Modifier.semantics { heading() },
        )
        JoinedText(
            stringResource(Res.string.common_joined, dayHeading(recorded.day), recorded.time),
            style = BellcrushTheme.type.label,
            color = ink,
            modifier = Modifier.padding(top = Spacing.space8),
        )
    }
}

/**
 * Its heart rate as a finished workout's reads: the average with its zone, its dot held still, the heart rate drawn
 * with a band a round, and the time in each zone; under them the peak and what the class cost the heart.
 */
@Composable
private fun ClassHeart(recorded: RecordedClass, modifier: Modifier = Modifier) {
    SummaryCard(modifier) {
        recorded.averageBpm?.let { average ->
            HeartReading(
                average,
                heartRateZone(average, recorded.maxHeartRate, LocalRestingHeartRate.current),
                onWorkoutGround = false,
                beating = false,
            )
        }
        ScaledHeartRateChart(recorded.samples, maxBpm = recorded.maxHeartRate, marks = recorded.marks)
        ZoneBreakdown(recorded.samples, maxBpm = recorded.maxHeartRate)
        HeartInsights(peak = recorded.peakBpm, recovery = null, load = recorded.heartLoad)
    }
}

/** A row a round, or a line saying none was found; a round's row opens its tags ([onOpen], with its number). */
@Composable
private fun ClassRounds(
    rounds: List<RoundLine>,
    went: WentCounts,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = BellcrushTheme.palette
    TitledTile(stringResource(Res.string.class_detail_rounds), modifier) {
        if (went.any) {
            JoinedText(
                roundsWent(rounds.size, went),
                style = BellcrushTheme.type.meta,
                color = palette.textDim,
                modifier = Modifier.padding(horizontal = Spacing.space16).padding(bottom = Spacing.space8),
            )
        }
        if (rounds.isEmpty()) {
            Text(
                stringResource(Res.string.class_detail_no_rounds),
                style = BellcrushTheme.type.body,
                color = palette.textDim,
                modifier = Modifier.padding(Spacing.space16),
            )
        }
        rounds.forEachIndexed { index, round ->
            if (index > 0) RowDivider()
            RoundRow(round, onOpen = { onOpen(round.number) })
        }
    }
}

/**
 * A round's length, heart rate and recovery, then its tags; one untagged says "Tag" at its end instead. Read as one
 * row, which a tap opens.
 */
@Composable
private fun RoundRow(round: RoundLine, onOpen: () -> Unit) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val tags = roundTagsText(round.tags)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(
                interaction,
                LocalIndication.current,
                role = Role.Button,
                onClickLabel = stringResource(Res.string.class_round_tag_action),
                onClick = onOpen,
            )
            .pressScale(interaction)
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(
                    Res.string.common_joined,
                    stringResource(Res.string.class_round, round.number),
                    round.length,
                ),
                style = BellcrushTheme.type.label,
                color = palette.text,
            )
            val figures = stringResource(Res.string.class_round_figures, round.averageBpm, round.peakBpm)
            val drop = round.drop?.let { stringResource(Res.string.class_round_drop, it, round.dropSeconds) }
            Text(
                drop?.let { stringResource(Res.string.common_joined, figures, it) } ?: figures,
                style = BellcrushTheme.type.meta,
                color = palette.textDim,
            )
            if (tags != null) JoinedText(tags, style = BellcrushTheme.type.meta, color = palette.text)
        }
        if (tags == null) {
            Text(stringResource(Res.string.class_round_tag), style = BellcrushTheme.type.label, color = palette.accent)
        }
    }
}

@PreviewFormFactors
@Composable
private fun ClassDetailScreenPreview() {
    BellcrushTheme {
        ClassDetailScreen(ClassDetailUiState(previewClass()), onBack = {}, onDelete = {}, onTag = { _, _ -> })
    }
}

/** The first round's sheet open over the page, its three tags set. */
@PreviewFormFactors
@Composable
private fun RoundTagSheetPreview() {
    BellcrushTheme {
        ClassDetailScreen(
            ClassDetailUiState(previewClass()),
            onBack = {},
            onDelete = {},
            onTag = { _, _ -> },
            tagging = 1,
        )
    }
}

private fun previewClass(): RecordedClass {
    val samples = List(PREVIEW_SAMPLES) { index ->
        val inRound = index in PREVIEW_ROUND_ONE || index in PREVIEW_ROUND_TWO
        (if (inRound) PREVIEW_HIGH else PREVIEW_LOW) + index % PREVIEW_WAVE * PREVIEW_RIPPLE
    }
    val recorded = RecordedClass(
        sport = Sport.Bjj,
        day = HistoryDay.On("Wednesday, Oct 14"),
        time = "6:32 PM",
        length = "1:02:10",
        averageBpm = 138,
        peakBpm = 181,
        heartLoad = PREVIEW_HEART_LOAD,
        samples = samples,
        marks = listOf(PREVIEW_ROUND_ONE, PREVIEW_ROUND_TWO).map {
            it.first.toFloat() / PREVIEW_SAMPLES..it.last.toFloat() / PREVIEW_SAMPLES
        },
        rounds = listOf(
            RoundLine(
                1,
                "5:05",
                averageBpm = 164,
                peakBpm = 178,
                drop = 24,
                dropSeconds = 60,
                tags = RoundTags(Partner.Better, RoundWent.Well, Position.HalfGuard),
            ),
            RoundLine(2, "4:55", averageBpm = 169, peakBpm = 181, drop = 11, dropSeconds = 30),
        ),
        offersStuck = true,
        went = WentCounts(well = 1),
    )
    return recorded
}

private const val PREVIEW_SAMPLES = 120
private val PREVIEW_ROUND_ONE = 40..65
private val PREVIEW_ROUND_TWO = 75..100
private const val PREVIEW_WAVE = 5
private const val PREVIEW_RIPPLE = 3
private const val PREVIEW_HIGH = 162
private const val PREVIEW_LOW = 108
private const val PREVIEW_HEART_LOAD = 96
