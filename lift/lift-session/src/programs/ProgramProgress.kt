package dev.justinsmith.lift.programs

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.timer.formatCount
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.Arrival
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.Poster
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TabGrid
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellDay
import dev.justinsmith.bellcrush.ui.bell.BellDays
import dev.justinsmith.bellcrush.ui.bell.DayStands
import dev.justinsmith.bellcrush.ui.bell.GripStage
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.SetOnStage
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.StagePoster
import dev.justinsmith.bellcrush.ui.bell.StageShare
import dev.justinsmith.bellcrush.ui.bell.markInk
import dev.justinsmith.bellcrush.ui.effortWord
import dev.justinsmith.bellcrush.ui.evenLines
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.pressScale
import dev.justinsmith.bellcrush.ui.rememberEntrance
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.windowDpSize
import dev.justinsmith.lift.domain.DayStanding
import dev.justinsmith.lift.domain.Followed
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.NextCycle
import dev.justinsmith.lift.domain.Program
import dev.justinsmith.lift.domain.ProgramDay
import dev.justinsmith.lift.domain.ProgramProgress
import dev.justinsmith.lift.domain.builtInPrograms
import dev.justinsmith.lift.domain.programProgress
import dev.justinsmith.lift.domain.tonnage
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.common_joined
import dev.justinsmith.lift.session.resources.notice_program_followed
import dev.justinsmith.lift.session.resources.program_day_before_copy
import dev.justinsmith.lift.session.resources.program_day_cd
import dev.justinsmith.lift.session.resources.program_day_done
import dev.justinsmith.lift.session.resources.program_day_done_before
import dev.justinsmith.lift.session.resources.program_day_missed
import dev.justinsmith.lift.session.resources.program_day_next
import dev.justinsmith.lift.session.resources.program_day_out_of
import dev.justinsmith.lift.session.resources.program_day_to_come
import dev.justinsmith.lift.session.resources.program_days
import dev.justinsmith.lift.session.resources.program_days_before_copy
import dev.justinsmith.lift.session.resources.program_days_done
import dev.justinsmith.lift.session.resources.program_days_total
import dev.justinsmith.lift.session.resources.program_finished
import dev.justinsmith.lift.session.resources.program_open_session_cd
import dev.justinsmith.lift.session.resources.program_preview_day
import dev.justinsmith.lift.session.resources.program_records_set
import dev.justinsmith.lift.session.resources.program_resume_session
import dev.justinsmith.lift.session.resources.program_sets_done
import dev.justinsmith.lift.session.resources.program_start_day
import dev.justinsmith.lift.session.resources.program_up_next
import dev.justinsmith.lift.session.resources.program_week
import dev.justinsmith.lift.session.resources.session_moved
import dev.justinsmith.lift.session.resources.summary_reps
import dev.justinsmith.lift.ui.LiftSizes
import dev.justinsmith.lift.ui.RecordRow
import dev.justinsmith.lift.ui.StatTile
import dev.justinsmith.lift.ui.field
import dev.justinsmith.lift.ui.programName
import dev.justinsmith.lift.ui.tonnageValue
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * What the Program page does: start its next day (or go back to the session in progress), open a day's session, follow
 * the program again, follow the next one its recap calls for, or pick another, and go back.
 */
data class ProgramProgressActions(
    val onStart: () -> Unit = {},
    val onOpenSession: (uid: String) -> Unit = {},
    val onFollowAgain: () -> Unit = {},
    val onFollow: (Program) -> Unit = {},
    val onPickAnother: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
fun ProgramProgressRoute(
    onStartSession: () -> Unit,
    onOpenSession: (uid: String) -> Unit,
    onPickAnother: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel = koinViewModel<ProgramProgressViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notices = LocalNotices.current
    val followedText = stringResource(
        Res.string.notice_program_followed,
        state.progress?.let { programName(it.program) }.orEmpty(),
    )
    val nextName = (state.recap?.next as? NextCycle.MoveOn)?.program?.let { programName(it) }.orEmpty()
    val followedNextText = stringResource(Res.string.notice_program_followed, nextName)
    ProgramProgressScreen(
        state,
        ProgramProgressActions(
            onStart = {
                viewModel.start()
                onStartSession()
            },
            onOpenSession = onOpenSession,
            onFollowAgain = {
                notices.show(followedText)
                viewModel.followAgain()
            },
            onFollow = { program ->
                notices.show(followedNextText)
                viewModel.follow(program)
            },
            onPickAnother = onPickAnother,
            onBack = onBack,
        ),
    )
}

/**
 * The program followed: where it stands, what its next day holds, a map of its days by week and each day done (a tap
 * opens its session), with the next day's Start pinned under them; once every day is done, its recap: what it came to,
 * the next cycle as a coach would call it (with its button, and a way to another program), how each lift moved and the
 * records set, ahead of the days. On a wider window the days done sit beside the map. Once nothing is followed the
 * page goes back.
 */
@Composable
fun ProgramProgressScreen(
    state: ProgramProgressUiState,
    actions: ProgramProgressActions,
    modifier: Modifier = Modifier,
) {
    val progress = state.progress
    val back by rememberUpdatedState(actions.onBack)
    LaunchedEffect(progress == null) { if (progress == null) back() }
    if (progress == null) return
    val body = (state.load as? Load.Bell)?.let { BellBody(it.kg) } ?: LocalCoach.current
    val pair = (state.load as? Load.Bell)?.double == true
    val field = (if (progress.finished) StageLight.night(body) else StageLight.day(body)).field
    val entrance = rememberEntrance()
    val card = Modifier.seam()
    val next = progress.next
    TabGrid(
        programName(progress.program),
        modifier,
        poster = Poster(field) {
            ProgramPoster(progress, SetOnStage(Unit, body, progress.stageFigure, pair), field, it, actions.onBack)
        },
        bottomBar = if (next == null) null else ({ StartNext(next, state.inProgress, actions.onStart) }),
    ) {
        if (progress.finished) recapItems(state, progress, entrance, actions, card)
        next?.let { day -> item(key = "nextDay") { Arrival(entrance, MAP_STEP) { NextDay(day, card) } } }
        item(key = "map") { Arrival(entrance, MAP_STEP) { DayMap(progress, body, card) } }
        if (progress.finished && progress.records.isNotEmpty()) {
            item(key = "records") {
                Arrival(entrance, DONE_STEP) {
                    TitledTile(stringResource(Res.string.program_records_set), card) {
                        progress.records.forEachIndexed { i, record ->
                            if (i > 0) RowDivider()
                            RecordRow(record)
                        }
                    }
                }
            }
        }
        if (state.rows.isNotEmpty()) {
            item(key = "done") { Arrival(entrance, DONE_STEP) { DaysDone(state, actions.onOpenSession, card) } }
        }
    }
}

/** What a program done opens with: what it came to, the next cycle as a coach would call it and each lift's gain. */
private fun LazyStaggeredGridScope.recapItems(
    state: ProgramProgressUiState,
    progress: ProgramProgress,
    entrance: MutableTransitionState<Boolean>,
    actions: ProgramProgressActions,
    card: Modifier,
) {
    item(key = "standing", span = StaggeredGridItemSpan.FullLine) {
        Arrival(entrance, STANDING_STEP) { Totals(progress, card) }
    }
    val recap = state.recap ?: return
    item(key = "next", span = StaggeredGridItemSpan.FullLine) {
        Arrival(entrance, MAP_STEP) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                NextCycleCard(recap, actions, card.widthIn(max = Sizes.content))
            }
        }
    }
    if (recap.lifts.isNotEmpty()) {
        item(key = "lifts") { Arrival(entrance, DONE_STEP) { LiftChanges(recap.lifts, card) } }
    }
}

/** The next day's Start, or the way back to a session left open, which has to end before another begins. */
@Composable
private fun StartNext(next: ProgramDay, inProgress: Boolean, onStart: () -> Unit) {
    AccentButton(
        if (inProgress) {
            stringResource(Res.string.program_resume_session)
        } else {
            stringResource(Res.string.program_start_day, next.number)
        },
        onStart,
        Modifier.widthIn(max = Sizes.content).fillMaxWidth().padding(Spacing.space16),
    )
}

/** What the next day holds: its lifts and how much of each. The poster above says which day it is. */
@Composable
private fun NextDay(day: ProgramDay, modifier: Modifier = Modifier) {
    TitledTile(stringResource(Res.string.program_up_next), modifier) { DayBlocks(day.blocks) }
}

private const val STANDING_STEP = 0
private const val MAP_STEP = 1
private const val DONE_STEP = 2

/** The number its bell stands on: the day it is at, or how many days there were once they are done. */
private val ProgramProgress.stageFigure: String get() = (next?.number ?: lastDay).toString()

/**
 * The program on the stage Train has it on: the bell its next day is done with, standing on that day's number, or
 * asleep on how many days there were once it is over; under it the program's name and where that is in it.
 */
@Composable
private fun ProgramPoster(
    progress: ProgramProgress,
    set: SetOnStage,
    field: Field,
    insets: PaddingValues,
    onBack: () -> Unit,
) {
    val next = progress.next
    val program = progress.program
    StagePoster(
        set.body,
        insets,
        stage = { head, room -> GripStage(set, asleep = next == null, head, room) },
        night = next == null,
        share = StageShare.QUIET,
        beside = windowDpSize().height >= Sizes.posterBeside,
        bar = { BackAction(onBack, Modifier.offset(x = -Spacing.space12), tint = field.ink) },
    ) {
        Text(
            programName(program),
            style = BellcrushTheme.type.title,
            color = field.ink,
            modifier = Modifier.evenLines().semantics { heading() },
        )
        if (next == null) {
            Text(
                "${progress.lastDay} ${pluralStringResource(Res.plurals.program_days_total, progress.lastDay)}",
                style = BellcrushTheme.type.section,
                color = field.ink,
            )
            Text(stringResource(Res.string.program_finished), style = BellcrushTheme.type.label, color = field.ink)
        } else {
            // The day it is at, named as one: "Day 3 of 30". The number alone would read as days done.
            JoinedText(
                stringResource(
                    Res.string.common_joined,
                    stringResource(Res.string.program_preview_day, next.number) + " " +
                        stringResource(Res.string.program_day_out_of, program.totalDays),
                    stringResource(Res.string.program_week, next.week),
                ),
                style = BellcrushTheme.type.label,
                color = field.ink,
            )
        }
    }
}

/** What a finished program came to: its reps and the weight moved. */
@Composable
private fun Totals(progress: ProgramProgress, modifier: Modifier = Modifier) {
    val unit = LocalWeightUnit.current
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Sizes.seam),
        verticalArrangement = Arrangement.spacedBy(Sizes.seam),
        maxItemsInEachRow = if (isLargeText()) 1 else 2,
    ) {
        StatTile(stringResource(Res.string.summary_reps), formatCount(progress.reps), Modifier.weight(1f))
        StatTile(
            stringResource(Res.string.session_moved),
            tonnageValue(progress.tonnage(unit), unit),
            Modifier.weight(1f),
        )
    }
}

/**
 * Every day of the program, a shelf a week: the bell asleep on each day done, awake on the floor where the next is, and
 * only marked on the wall for those to come.
 */
@Composable
private fun DayMap(progress: ProgramProgress, body: BellBody, modifier: Modifier = Modifier) {
    val program = progress.program
    TitledTile(stringResource(Res.string.program_days), modifier) {
        Column(
            Modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space12),
            verticalArrangement = Arrangement.spacedBy(Spacing.space16),
        ) {
            for (week in 1..program.weeks) {
                val first = (week - 1) * program.daysPerWeek + 1
                ProgramWeek(
                    week,
                    (first until first + program.daysPerWeek).map { it to progress.standing(it) },
                    body,
                )
            }
        }
    }
}

/** One week of a program on its shelf: its name, its days' bells, and their numbers under them. */
@Composable
private fun ProgramWeek(week: Int, days: List<Pair<Int, DayStanding>>, body: BellBody) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        Text(
            stringResource(Res.string.program_week, week),
            style = BellcrushTheme.type.caption,
            color = BellcrushTheme.palette.textDim,
            modifier = Modifier.widthIn(min = LiftSizes.programWeek),
        )
        Column(Modifier.weight(1f)) {
            BellDays(
                days.map { (_, standing) -> BellDay(body, standing.mark) },
                Modifier.fillMaxWidth().height(LiftSizes.programShelf),
                ink = body.markInk,
                widest = body,
            )
            Row { days.forEach { (day, standing) -> DayNumber(day, standing, Modifier.weight(1f)) } }
        }
    }
}

private val DayStanding.mark: DayStands
    get() = when (this) {
        DayStanding.Done, DayStanding.DoneBefore -> DayStands.Done
        DayStanding.Next -> DayStands.Today
        DayStanding.Missed -> DayStands.Missed
        DayStanding.ToCome -> DayStands.Planned
    }

/** A day's number under its bell, read out as "Day 3: next". */
@Composable
private fun DayNumber(number: Int, standing: DayStanding, modifier: Modifier = Modifier) {
    val word = stringResource(
        when (standing) {
            DayStanding.DoneBefore -> Res.string.program_day_done_before
            DayStanding.Done -> Res.string.program_day_done
            DayStanding.Missed -> Res.string.program_day_missed
            DayStanding.Next -> Res.string.program_day_next
            DayStanding.ToCome -> Res.string.program_day_to_come
        },
    )
    val description = stringResource(Res.string.program_day_cd, number, word)
    val ahead = standing == DayStanding.ToCome || standing == DayStanding.Missed
    Text(
        number.toString(),
        style = BellcrushTheme.type.label,
        color = if (ahead) BellcrushTheme.palette.textDim else BellcrushTheme.palette.text,
        textDecoration = TextDecoration.LineThrough.takeIf { standing == DayStanding.Missed },
        textAlign = TextAlign.Center,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    )
}

/** Each day done, oldest first, with its date and the sets done of those planned; a tap opens its session. */
@Composable
private fun DaysDone(
    state: ProgramProgressUiState,
    onOpenSession: (uid: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = BellcrushTheme.palette
    val before = remember(state.rows) { state.rows.count { it.day.session == null } }
    val logged = remember(state.rows) { state.rows.filter { it.day.session != null } }
    TitledTile(stringResource(Res.string.program_days_done), modifier) {
        if (before > 0) {
            Column(Modifier.padding(Spacing.space16)) {
                Text(
                    if (before == 1) {
                        stringResource(Res.string.program_preview_day, 1)
                    } else {
                        stringResource(Res.string.program_days_before_copy, before)
                    },
                    style = BellcrushTheme.type.label,
                    color = palette.text,
                )
                Text(
                    stringResource(Res.string.program_day_before_copy),
                    style = BellcrushTheme.type.meta,
                    color = palette.textDim,
                )
            }
        }
        logged.forEachIndexed { i, row ->
            if (i > 0 || before > 0) RowDivider()
            DoneRow(row, onOpenSession)
        }
    }
}

/** "Day 7" over its date, "9 of 9 sets" and how hard it felt when that was said, opened by a tap. */
@Composable
private fun DoneRow(row: DoneRow, onOpenSession: (uid: String) -> Unit) {
    val palette = BellcrushTheme.palette
    val uid = row.day.session?.uid ?: return
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(
                interaction,
                LocalIndication.current,
                onClickLabel = stringResource(Res.string.program_open_session_cd),
                role = Role.Button,
            ) { onOpenSession(uid) }
            .pressScale(interaction)
            .padding(start = Spacing.space16, top = Spacing.space16, bottom = Spacing.space16, end = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.program_preview_day, row.day.number),
                style = BellcrushTheme.type.label,
                color = palette.text,
            )
            val sets = stringResource(
                Res.string.common_joined,
                row.date,
                stringResource(Res.string.program_sets_done, row.day.setsDone, row.day.setsPlanned),
            )
            val effort = row.day.session?.effort?.let { effortWord(it.level) }
            Text(
                effort?.let { stringResource(Res.string.common_joined, sets, it) } ?: sets,
                style = BellcrushTheme.type.meta,
                color = palette.textDim,
            )
        }
        Icon(
            BellcrushIcons.Chevron,
            contentDescription = null,
            tint = palette.textDim,
            modifier = Modifier.size(Sizes.icon),
        )
    }
}

/** The bell the previews train with. */
private const val PREVIEW_BELL = 24.0

@PreviewFormFactors
@Composable
private fun ProgramProgressPreview() {
    BellcrushTheme {
        ProgramProgressScreen(
            ProgramProgressUiState(
                programProgress(Followed(builtInPrograms.first(), 0), emptyList()),
                load = Load.Bell(PREVIEW_BELL),
            ),
            ProgramProgressActions(),
        )
    }
}
