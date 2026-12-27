package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import dev.justinsmith.bellcrush.platform.DEFAULT_MAX_BPM
import dev.justinsmith.bellcrush.platform.HeartRate
import dev.justinsmith.bellcrush.timer.WeekStanding
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.timer.formatCount
import dev.justinsmith.bellcrush.timer.formatElapsed
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.FittedShareCard
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.ShareCard
import dev.justinsmith.bellcrush.ui.ShareCardConfig
import dev.justinsmith.bellcrush.ui.ShareCardSheet
import dev.justinsmith.bellcrush.ui.ShareHeartRate
import dev.justinsmith.bellcrush.ui.ShareStat
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.core.resources.heart_rate_unit
import dev.justinsmith.lift.domain.BuiltInExercise
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.PersonalRecord
import dev.justinsmith.lift.domain.SetLog
import dev.justinsmith.lift.domain.formatTabularWeight
import dev.justinsmith.lift.domain.newRecords
import dev.justinsmith.lift.domain.primaryExercise
import dev.justinsmith.lift.domain.sets
import dev.justinsmith.lift.domain.timeUnderTensionSeconds
import dev.justinsmith.lift.domain.tonnage
import dev.justinsmith.lift.domain.working
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.session_time
import dev.justinsmith.lift.session.resources.share_card_more_lifts
import dev.justinsmith.lift.session.resources.share_card_more_records
import dev.justinsmith.lift.session.resources.share_card_peak_bpm
import dev.justinsmith.lift.session.resources.share_card_records
import dev.justinsmith.lift.session.resources.share_card_sets
import dev.justinsmith.lift.session.resources.share_card_tut
import dev.justinsmith.lift.session.resources.summary_moved
import dev.justinsmith.lift.session.resources.summary_reps
import dev.justinsmith.lift.session.resources.summary_reps_done
import dev.justinsmith.lift.ui.demo.rep
import dev.justinsmith.lift.ui.exerciseName
import dev.justinsmith.lift.ui.recordLine
import dev.justinsmith.lift.ui.unitLabel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import dev.justinsmith.core.resources.Res as CoreRes

/**
 * A finished session as a picture to send: the heaviest bell in it (or the coach) on the weight moved, or on the reps
 * with none to move; the records it set, or its lifts; its heart rate; and its peak, its time under tension and its
 * length.
 */
@Composable
internal fun SessionShareCard(
    eyebrow: String,
    session: LiftSession,
    records: List<PersonalRecord>,
    week: WeekStanding? = null,
    maxHeartRate: Int = DEFAULT_MAX_BPM,
    config: ShareCardConfig = ShareCardConfig(),
) {
    val unit = LocalWeightUnit.current
    val heartRate = session.heartRateSamples?.let { ShareHeartRate(it, maxHeartRate) }?.takeIf { it.hasChart }
    val peakBpm = heartRate?.peakBpm ?: session.peakBpm?.takeIf { it in HeartRate.BPM_RANGE }
    val tonnage = session.tonnage(unit)
    val reps = ShareStat(formatCount(session.reps), pluralStringResource(Res.plurals.summary_reps_done, session.reps))
    val figure = if (tonnage > 0.0) {
        ShareStat(formatTabularWeight(tonnage), stringResource(Res.string.summary_moved, unitLabel(unit)))
    } else {
        reps
    }
    val tutSeconds = session.timeUnderTensionSeconds
    val stats = buildList {
        if (tonnage > 0.0) add(reps.copy(label = stringResource(Res.string.summary_reps)))
        peakBpm?.let {
            add(
                ShareStat(
                    value = it.toString(),
                    label = stringResource(Res.string.share_card_peak_bpm),
                    unit = stringResource(CoreRes.string.heart_rate_unit),
                ),
            )
        }
        if (tutSeconds > 0) add(ShareStat(formatClock(tutSeconds), stringResource(Res.string.share_card_tut)))
        add(ShareStat(formatElapsed(session.elapsedSeconds(0)), stringResource(Res.string.session_time)))
    }
    val load = remember(session) { session.topLoad }
    val rows = if (heartRate != null && config.showHeartRate) ROWS_WITH_HEART else ROWS_SHOWN
    ShareCard(
        eyebrow = eyebrow,
        title = session.title,
        figure = figure,
        stats = stats,
        body = (load as? Load.Bell)?.let { BellBody(it.kg) } ?: LocalCoach.current,
        week = week,
        pile = session.pile(LocalCoach.current, of = session.sets.size),
        heartRate = heartRate,
        movement = session.primaryExercise?.rep,
        config = config,
        detail = when {
            records.isNotEmpty() -> {
                { RecordRows(records, rows) }
            }

            // The heart rate's chart stands in for the list of what it was done over.
            rows > ROWS_WITH_HEART -> {
                { LiftRows(session.sets, rows) }
            }

            else -> null
        },
    )
}

/** Share's interactive sheet for a session: its [SessionShareCard] under [eyebrow], to send as PNG or [text]. */
@Composable
internal fun SessionShareSheet(
    eyebrow: String,
    session: LiftSession,
    records: List<PersonalRecord>,
    text: String,
    onShareText: (String) -> Unit,
    onSharePicture: suspend (ByteArray) -> Unit,
    onDismiss: () -> Unit,
    week: WeekStanding? = null,
    maxHeartRate: Int = DEFAULT_MAX_BPM,
) {
    val hasHeart = session.heartRateSamples?.count { it in HeartRate.BPM_RANGE }?.let { it >= 2 } == true
    val hasMovement = session.primaryExercise?.rep != null
    ShareCardSheet(
        text = text,
        onShareText = onShareText,
        onSharePicture = onSharePicture,
        onDismiss = onDismiss,
        hasHeartRate = hasHeart,
        hasWeek = week != null,
        hasMovement = hasMovement,
    ) { config ->
        SessionShareCard(eyebrow, session, records, week, maxHeartRate, config)
    }
}

/** The records, the first [most] each on a row of its own, then how many more there were; the one row stands alone. */
@Composable
private fun RecordRows(records: List<PersonalRecord>, most: Int) {
    if (most > 1) {
        Text(
            stringResource(Res.string.share_card_records),
            style = BellcrushTheme.type.meta,
            color = BellcrushTheme.palette.textDim,
        )
    }
    records.take(most).forEach { ShareRow(exerciseName(it.exercise), recordLine(it)) }
    val more = records.size - most
    if (more > 0 && most > 1) MoreLine(pluralStringResource(Res.plurals.share_card_more_records, more, more))
}

/**
 * Each lift the session held, in the order it came, with its working sets, then how many more there were; one row
 * stands alone.
 */
@Composable
private fun LiftRows(sets: List<SetLog>, most: Int) {
    val lifts = sets.working().groupBy { it.exercise }.toList()
    lifts.take(most).forEach { (exercise, done) ->
        ShareRow(exerciseName(exercise), pluralStringResource(Res.plurals.share_card_sets, done.size, done.size))
    }
    val more = lifts.size - most
    if (more > 0 && most > 1) MoreLine(pluralStringResource(Res.plurals.share_card_more_lifts, more, more))
}

@Composable
private fun ShareRow(name: String, detail: String) {
    val palette = BellcrushTheme.palette
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.space12)) {
        Text(
            name,
            Modifier.weight(1f).alignByBaseline(),
            style = BellcrushTheme.type.label,
            color = palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            detail,
            Modifier.alignByBaseline(),
            style = BellcrushTheme.type.label,
            color = palette.text,
            maxLines = 1,
        )
    }
}

@Composable
private fun MoreLine(text: String) =
    Text(text, style = BellcrushTheme.type.meta, color = BellcrushTheme.palette.textDim)

/** The name a session shared as a picture goes by, from its summary or its page in the Log. */
internal const val SHARED_PICTURE = "session.png"

/** The rows a card has room for when no heart-rate chart sits below them, and when one does. */
private const val ROWS_SHOWN = 3
private const val ROWS_WITH_HEART = 1

/** Swings, goblet squats and presses, a set every two minutes, for the previews. */
private val previewSets = List(PREVIEW_SETS) { index ->
    val exercise = when (index / PREVIEW_SETS_A_LIFT) {
        0 -> BuiltInExercise.TwoHandSwing
        1 -> BuiltInExercise.GobletSquat
        else -> BuiltInExercise.Press
    }
    SetLog.of(index + 1L, exercise, kg = PREVIEW_KG, reps = PREVIEW_REPS, side = null, index * PREVIEW_GAP_MILLIS)
}

private val previewSession = LiftSession(
    "s",
    startedAtEpochMillis = 0,
    finishedAtEpochMillis = PREVIEW_LENGTH_MILLIS,
    title = "Swings and squats",
    sets = previewSets,
)

@PreviewFormFactors
@Composable
private fun SessionShareCardPreview() = FittedShareCard {
    SessionShareCard(
        "Done",
        previewSession,
        emptyList(),
        week = WeekStanding(count = 3, goal = 4, streak = 2),
    )
}

@PreviewFormFactors
@Composable
private fun SessionShareCardRecordsPreview() = FittedShareCard {
    SessionShareCard(
        "Sunday, Nov 22",
        previewSession.copy(heartRateSamples = previewHeart),
        newRecords(emptyList(), previewSession),
        week = WeekStanding(count = 4, goal = 4, streak = 3),
    )
}

/** A heart rate up through each set and down through each rest. */
private val previewHeart = listOf(92, 118, 141, 152, 128, 112, 139, 156, 131, 114, 143, 160, 134, 118, 128, 109)

private const val PREVIEW_SETS = 9
private const val PREVIEW_SETS_A_LIFT = 3
private const val PREVIEW_KG = 16.0
private const val PREVIEW_REPS = 10
private const val PREVIEW_GAP_MILLIS = 120_000L
private const val PREVIEW_LENGTH_MILLIS = 1_500_000L
