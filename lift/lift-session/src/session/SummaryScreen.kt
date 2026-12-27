package dev.justinsmith.lift.session

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.justinsmith.bellcrush.timer.WeekStanding
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.Arrival
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.HowWasIt
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.PosterScroll
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StatusBarOver
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.bell.WordsBeside
import dev.justinsmith.bellcrush.ui.bell.afterLights
import dev.justinsmith.bellcrush.ui.bell.litUntilDark
import dev.justinsmith.bellcrush.ui.bell.rememberFinishLights
import dev.justinsmith.bellcrush.ui.effortWord
import dev.justinsmith.bellcrush.ui.fadeWhenMoreBelow
import dev.justinsmith.bellcrush.ui.isLandscape
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.rememberEntrance
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.MuscleMap
import dev.justinsmith.lift.domain.PerceivedEffort
import dev.justinsmith.lift.domain.SaveScope
import dev.justinsmith.lift.domain.SetLog
import dev.justinsmith.lift.domain.formatPace
import dev.justinsmith.lift.domain.newRecords
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.common_joined
import dev.justinsmith.lift.session.resources.detail_muscles_worked
import dev.justinsmith.lift.session.resources.summary_close
import dev.justinsmith.lift.session.resources.summary_done
import dev.justinsmith.lift.session.resources.summary_hand_care
import dev.justinsmith.lift.session.resources.summary_heavy_grip
import dev.justinsmith.lift.session.resources.summary_how_was_it
import dev.justinsmith.lift.session.resources.summary_note_placeholder
import dev.justinsmith.lift.session.resources.summary_pace
import dev.justinsmith.lift.session.resources.summary_see_recap
import dev.justinsmith.lift.session.resources.summary_share
import dev.justinsmith.lift.ui.MusclesWorkedCard
import dev.justinsmith.lift.ui.liftName
import dev.justinsmith.lift.ui.weightValue
import org.jetbrains.compose.resources.stringResource

/**
 * A finished session: what it came to on its load's field ([SummaryPoster]), then its time and reps and any records it
 * set; for a program day changed in the session, the changes, to keep in the program with [onKeep].
 */
@Composable
fun SummaryScreen(
    finished: Finished,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onKeep: (SaveScope, String, Set<Int>) -> Unit = { _, _, _ -> },
    onShare: (String) -> Unit = {},
    reflection: SummaryReflection = SummaryReflection(),
    onSharePicture: suspend (ByteArray) -> Unit = {},
) {
    val palette = BellcrushTheme.palette
    val session = finished.session
    val healthNotes = healthNotes(finished)
    // Synchronous, and the notes change with each letter of the note typed: no coroutine to start and cancel.
    SideEffect(healthNotes) { reflection.onDescribeForHealth(healthNotes) }
    val shareText = sessionShareText(session, finished.records)
    val choices = rememberChangesChoices()
    val entrance = rememberEntrance()
    // Done, or Back, with the changes neither saved nor set aside asks once before the choice is lost.
    var asking by rememberSaveable { mutableStateOf(false) }
    var sharing by rememberSaveable { mutableStateOf(false) }
    val undecided = choices.undecided(finished)
    val leave = { if (undecided) asking = true else onDone() }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = undecided,
        onBackCompleted = leave,
    )
    if (asking) {
        UndecidedChangesDialog(finished, choices, onKeep, onLeave = {
            asking = false
            onDone()
        })
    }
    val parts = SummaryParts(choices, onKeep, reflection, leave, onShare = { sharing = true })
    BoxWithConstraints(modifier.fillMaxSize().background(palette.background)) {
        if (isLandscape) {
            SidewaysSummary(
                finished,
                entrance,
                parts,
                minOf(
                    Sizes.setupColumnLandscape,
                    maxWidth * LANDSCAPE_PRIMARY_SHARE,
                ),
            )
        } else {
            UprightSummary(finished, entrance, parts)
        }
    }
    if (sharing) {
        val done = stringResource(Res.string.summary_done)
        SessionShareSheet(
            done, session, finished.records, shareText, onShare, onSharePicture,
            onDismiss = { sharing = false }, week = finished.week, maxHeartRate = finished.maxHeartRate,
        )
    }
}

/** What the summary's parts do, handed to its upright layout as one value. */
private class SummaryParts(
    val choices: ChangesChoices,
    val onKeep: (SaveScope, String, Set<Int>) -> Unit,
    val reflection: SummaryReflection,
    val onLeave: () -> Unit,
    val onShare: () -> Unit,
)

/**
 * Upright: the poster behind the status bar and under it, edge to edge, everything there is to read; the way out stays
 * at the foot. With large text Share scrolls at the end, and Close alone stays.
 */
@Composable
private fun UprightSummary(finished: Finished, entrance: MutableTransitionState<Boolean>, parts: SummaryParts) {
    val bars = WindowInsets.safeDrawing
    val lights = rememberFinishLights()
    val after = Modifier.afterLights(finished.session.bell, lights)
    Column(Modifier.fillMaxSize().litUntilDark(finished.session.bell, lights)) {
        val pinned = !isLargeText()
        PosterScroll(
            finished.field,
            poster = { SummaryPoster(finished, bars.only(WindowInsetsSides.Top).asPaddingValues(), lights) },
            Modifier.weight(1f),
        ) {
            Column(after.windowInsetsPadding(bars.only(WindowInsetsSides.Horizontal))) {
                SummaryBody(finished, entrance, parts.choices, parts.onKeep, parts.reflection)
                if (!pinned) {
                    ShareButton(parts.onShare, Modifier.fillMaxWidth().padding(Spacing.space16))
                }
            }
        }
        SummaryFooter(
            finished,
            parts.onLeave,
            parts.onShare,
            after
                .windowInsetsPadding(bars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(Spacing.space16),
            share = pinned,
        )
    }
}

/** Sideways: the poster down the left, [posterWidth] of it, the numbers and changes scrolling on the right. */
@Composable
private fun SidewaysSummary(
    finished: Finished,
    entrance: MutableTransitionState<Boolean>,
    parts: SummaryParts,
    posterWidth: Dp,
) {
    val bars = WindowInsets.safeDrawing
    val bell = finished.session.bell
    val lights = rememberFinishLights()
    StatusBarOver(finished.field)
    Row(Modifier.fillMaxSize().litUntilDark(bell, lights)) {
        Box(
            Modifier
                .width(posterWidth)
                .fillMaxHeight()
                .background(finished.field.fill)
                .litUntilDark(bell, lights)
                .verticalScroll(rememberScrollState()),
        ) {
            WordsBeside {
                SummaryPoster(
                    finished,
                    bars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start).asPaddingValues(),
                    lights,
                    beside = true,
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .afterLights(bell, lights)
                .windowInsetsPadding(
                    bars.only(WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom),
                ),
        ) {
            val scroll = rememberScrollState()
            Column(Modifier.weight(1f).fadeWhenMoreBelow(scroll).verticalScroll(scroll)) {
                SummaryBody(finished, entrance, parts.choices, parts.onKeep, parts.reflection)
            }
            SummaryFooter(finished, parts.onLeave, parts.onShare, Modifier.padding(Spacing.space16))
        }
    }
}

/** The numbers counting up, the bests, what follows them and "How was it?", arriving in turn in either layout. */
@Composable
private fun SummaryBody(
    finished: Finished,
    entrance: MutableTransitionState<Boolean>,
    choices: ChangesChoices,
    onKeep: (SaveScope, String, Set<Int>) -> Unit,
    reflection: SummaryReflection,
) {
    Arrival(entrance, STATS_STEP) {
        SessionStats(
            finished.session,
            finished.records,
            Modifier.padding(top = Sizes.seam),
            highlight = true,
            countUp = true,
            maxBpm = finished.maxHeartRate,
            // The poster says the weight.
            moved = false,
        )
    }
    Arrival(entrance, BESTS_STEP) { BestsCard(finished) }
    Arrival(entrance, CHANGES_STEP) { AfterStats(finished, choices, onKeep) }
    if (finished.week !=
        null
    ) {
        Arrival(entrance, CHANGES_STEP) { SummaryWeek(finished, Modifier.padding(top = Sizes.seam)) }
    }
    Arrival(entrance, HOW_STEP) { SummaryHowWasIt(finished, reflection) }
    val muscles = remember(finished.session) { MuscleMap.of(finished.session) }
    if (!muscles.isEmpty) {
        Arrival(entrance, MUSCLES_STEP) {
            TitledTile(stringResource(Res.string.detail_muscles_worked), Modifier.padding(top = Sizes.seam)) {
                MusclesWorkedCard(muscles)
            }
        }
    }
}

/** What follows the numbers: the grip's notes, then what to keep for next time. */
@Composable
private fun AfterStats(finished: Finished, choices: ChangesChoices, onKeep: (SaveScope, String, Set<Int>) -> Unit) {
    Column {
        GripNotes(finished)
        NextTimeCards(finished, choices, onKeep)
    }
}

/** What the session means for next time: the changes to keep, and the blocks at the top of their range. */
@Composable
private fun NextTimeCards(finished: Finished, choices: ChangesChoices, onKeep: (SaveScope, String, Set<Int>) -> Unit) {
    ChangesCard(finished, choices, onKeep)
    ToppedOutCard(finished)
}

/** The summary's parts arrive in this order, each [Motion.STAGGER_MILLIS] steps after the poster. */
private const val STATS_STEP = 2
private const val BESTS_STEP = 3
private const val CHANGES_STEP = 4
private const val HOW_STEP = 5
private const val MUSCLES_STEP = 6

/** What the summary's "How was it?" does: keeps the effort and the note, and hands on their words. */
class SummaryReflection(
    val onEffortChange: (PerceivedEffort) -> Unit = {},
    val onNoteChange: (String) -> Unit = {},
    /** The effort and note in words for the health store's note, null with neither said. */
    val onDescribeForHealth: (String?) -> Unit = {},
)

@Composable
private fun SummaryHowWasIt(finished: Finished, reflection: SummaryReflection) {
    HowWasIt(
        title = stringResource(Res.string.summary_how_was_it),
        efforts = PerceivedEffort.entries,
        effort = finished.session.effort,
        effortLabel = { effortWord(it.level) },
        onEffortChange = reflection.onEffortChange,
        note = finished.note,
        onNoteChange = reflection.onNoteChange,
        notePlaceholder = stringResource(Res.string.summary_note_placeholder),
        noteMaxLength = PerceivedEffort.NOTE_MAX_LENGTH,
        modifier = Modifier.padding(top = Sizes.seam),
    )
}

/**
 * The lifts done faster than ever, a heavy day on the grip, and how to look after the hands after many snatches or
 * one-hand swings.
 */
@Composable
private fun GripNotes(finished: Finished) {
    val paces = finished.paces.map { pace ->
        stringResource(
            Res.string.summary_pace,
            liftName(pace.exercise, pace.double),
            formatPace(pace.perMinute),
            weightValue(pace.kg, pace.exercise.equipment),
        )
    }
    val lines = paces + listOfNotNull(
        Res.string.summary_heavy_grip.takeIf { finished.heavyGrip },
        Res.string.summary_hand_care.takeIf { finished.handCare },
    ).map { stringResource(it) }
    lines.forEach { line ->
        Text(
            line,
            style = BellcrushTheme.type.meta,
            color = BellcrushTheme.palette.textDim,
            modifier = Modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space8),
        )
    }
}

/** The effort and the note as one line, "Hard · Felt strong", either alone, or null with neither. */
@Composable
private fun healthNotes(finished: Finished): String? {
    val word = finished.session.effort?.let { effortWord(it.level) }
    val note = finished.session.note
    return when {
        word != null && note != null -> stringResource(Res.string.common_joined, word, note)
        else -> word ?: note
    }
}

/**
 * The way out under the summary: Share and Close side by side, or with [share] off Close alone, Share then scrolling
 * with the rest (large text). After a program's last day Close says See the recap, which [onDone] then opens.
 */
@Composable
private fun SummaryFooter(
    finished: Finished,
    onDone: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    share: Boolean = true,
) {
    val lastDay = finished.lastDayOf != null
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (share) ShareButton(onShare, Modifier.weight(1f))
        AccentButton(
            stringResource(if (lastDay) Res.string.summary_see_recap else Res.string.summary_close),
            onDone,
            Modifier.weight(2f),
        )
    }
}

@Composable
private fun ShareButton(onShare: () -> Unit, modifier: Modifier = Modifier) {
    SecondaryButton(stringResource(Res.string.summary_share), onShare, modifier)
}

/** A session of swings then goblet squats, a set every two minutes, for the preview. */
private val previewSets = List(6) { index ->
    val exercise = if (index < 4) BuiltInExercise.TwoHandSwing else BuiltInExercise.GobletSquat
    SetLog.of(index + 1L, exercise, kg = if (index < 4) 24.0 else 16.0, reps = 10, side = null, index * 120_000L)
}

/** The thousandth swing, so the preview has a Bests card under the numbers. */
private val previewMilestones = listOf(BuiltInExercise.TwoHandSwing to 1000)

@PreviewFormFactors
@Composable
private fun SummaryScreenPreview() {
    val session = LiftSession(
        "s",
        startedAtEpochMillis = 0,
        finishedAtEpochMillis = 1_500_000,
        title = "Swings and squats",
        sets = previewSets,
        effort = PerceivedEffort.Hard,
    )
    BellcrushTheme {
        SummaryScreen(
            Finished(
                session,
                newRecords(emptyList(), session),
                week = WeekStanding(count = 3, goal = 4, streak = 2),
                milestones = previewMilestones,
            ),
            onDone = {},
        )
    }
}

@PreviewFormFactors
@Composable
private fun SummaryScreenHeartPreview() {
    val session = LiftSession(
        "s",
        startedAtEpochMillis = 0,
        finishedAtEpochMillis = 1_500_000,
        title = "Swings and squats",
        sets = previewSets,
        averageBpm = previewHeart.average().toInt(),
        peakBpm = previewHeart.max(),
        heartRateSamples = previewHeart,
    )
    BellcrushTheme {
        SummaryScreen(Finished(session, emptyList()), onDone = {})
    }
}

/** A watch's heart rate over the preview's session: up through each set, down through each rest. */
private val previewHeart = listOf(92, 118, 141, 152, 128, 112, 139, 156, 131, 114, 143, 160, 134, 118, 128, 109)
