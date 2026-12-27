package dev.justinsmith.lift.today

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.bellcrush.timer.formatElapsed
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.ConfirmDialog
import dev.justinsmith.bellcrush.ui.EmptyState
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.FieldSlab
import dev.justinsmith.bellcrush.ui.FieldToggle
import dev.justinsmith.bellcrush.ui.Fields
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.LinkRow
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.SettingsAction
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TabGrid
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.SetOnStage
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.pressScale
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.lift.domain.AbcProtocol
import dev.justinsmith.lift.domain.Block
import dev.justinsmith.lift.domain.Challenge
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Program
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.domain.ReadinessReason
import dev.justinsmith.lift.domain.TestId
import dev.justinsmith.lift.domain.builtInPrograms
import dev.justinsmith.lift.domain.dayMinutes
import dev.justinsmith.lift.domain.program
import dev.justinsmith.lift.domain.sets
import dev.justinsmith.lift.domain.tonnage
import dev.justinsmith.lift.today.resources.Res
import dev.justinsmith.lift.today.resources.common_cancel
import dev.justinsmith.lift.today.resources.common_joined
import dev.justinsmith.lift.today.resources.program_follow_cta
import dev.justinsmith.lift.today.resources.program_follow_hint
import dev.justinsmith.lift.today.resources.session_leave_title
import dev.justinsmith.lift.today.resources.sets_count
import dev.justinsmith.lift.today.resources.today_all_programs
import dev.justinsmith.lift.today.resources.today_all_programs_hint
import dev.justinsmith.lift.today.resources.today_days_a_week
import dev.justinsmith.lift.today.resources.today_easier_title
import dev.justinsmith.lift.today.resources.today_easier_what
import dev.justinsmith.lift.today.resources.today_group_beside
import dev.justinsmith.lift.today.resources.today_group_kit
import dev.justinsmith.lift.today.resources.today_group_lately
import dev.justinsmith.lift.today.resources.today_group_own
import dev.justinsmith.lift.today.resources.today_group_programs
import dev.justinsmith.lift.today.resources.today_last
import dev.justinsmith.lift.today.resources.today_last_open_cd
import dev.justinsmith.lift.today.resources.today_new_program_cd
import dev.justinsmith.lift.today.resources.today_none_text
import dev.justinsmith.lift.today.resources.today_none_title
import dev.justinsmith.lift.today.resources.today_resume
import dev.justinsmith.lift.today.resources.today_start
import dev.justinsmith.lift.today.resources.today_start_day
import dev.justinsmith.lift.today.resources.today_start_day_easier
import dev.justinsmith.lift.today.resources.today_start_day_over_text
import dev.justinsmith.lift.today.resources.today_title
import dev.justinsmith.lift.today.resources.today_weeks
import dev.justinsmith.lift.ui.LoadMark
import dev.justinsmith.lift.ui.blockLine
import dev.justinsmith.lift.ui.demo.ExerciseThumb
import dev.justinsmith.lift.ui.demo.rep
import dev.justinsmith.lift.ui.estimateLine
import dev.justinsmith.lift.ui.field
import dev.justinsmith.lift.ui.liftName
import dev.justinsmith.lift.ui.pairWeightValue
import dev.justinsmith.lift.ui.programName
import dev.justinsmith.lift.ui.tonnageValue
import dev.justinsmith.lift.ui.weightValue
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TodayRoute(
    onStartSession: () -> Unit,
    onChooseProgram: () -> Unit,
    onOpenBells: () -> Unit,
    onOpenSession: (uid: String) -> Unit = {},
    onOpenExercises: () -> Unit = {},
    onOpenProgram: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onNewProgram: () -> Unit = {},
    onOpenProgramSheet: (ProgramKey) -> Unit = {},
    onOpenTests: (TestId?) -> Unit = {},
    header: (@Composable () -> Unit)? = null,
) {
    val viewModel = koinViewModel<TodayViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    TodayScreen(
        state,
        onStartSession = { program ->
            // The page reads the session and starts none, so one is always asked for here: the store starts
            // nothing with one in progress, which is how Resume goes on, and so it is right even where this
            // state hasn't caught up with a session just finished or dropped.
            when {
                // Start day N while a session is open: the day takes the open session's place.
                state.inProgress && program != null -> viewModel.startOver(program)

                else -> viewModel.start(program)
            }
            onStartSession()
        },
        onStartEasier = { program ->
            viewModel.start(program, easier = true)
            onStartSession()
        },
        onChooseProgram = onChooseProgram,
        onOpenBells = onOpenBells,
        onOpenSession = onOpenSession,
        onOpenExercises = onOpenExercises,
        onOpenProgram = onOpenProgram,
        onOpenSettings = onOpenSettings,
        onNewProgram = onNewProgram,
        onOpenProgramSheet = onOpenProgramSheet,
        onOpenTests = onOpenTests,
        header = header,
    )
}

/**
 * Train's Strength pillar, Lift's side, in groups: the program followed (where it stands, about how long its day
 * takes, how far through it is), programs beside the mat and the wall with the way to all of them, then what there
 * is on one's own (a free session, the tests), then what is looked up or set (the exercises, the equipment) and,
 * lately, the last session and the balance. With no program, Start (or Resume) is the Following card's, under the
 * way to one. The week is Today's to show. [header] sits under the title: the app's picker of Train's pillars.
 */
@Composable
fun TodayScreen(
    state: TodayUiState,
    onStartSession: (ProgramKey?) -> Unit,
    onChooseProgram: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenBells: () -> Unit = {},
    onOpenSession: (uid: String) -> Unit = {},
    onOpenExercises: () -> Unit = {},
    onOpenProgram: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onNewProgram: () -> Unit = {},
    onOpenProgramSheet: (ProgramKey) -> Unit = {},
    onOpenTests: (TestId?) -> Unit = {},
    onStartEasier: (ProgramKey) -> Unit = {},
    header: (@Composable () -> Unit)? = null,
) {
    val group = Modifier.seam()
    TabGrid(
        stringResource(Res.string.today_title),
        modifier,
        actions = {
            IconAction(
                BellcrushIcons.Add,
                stringResource(Res.string.today_new_program_cd),
                onNewProgram,
            )
            SettingsAction(onOpenSettings)
        },
        header = header,
    ) {
        item(key = "following") {
            // The day's plate says what it is, so it stands under the tab's picker with no label of its own.
            Column(group, verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
                ProgramCard(state, onChooseProgram, onOpenProgram, onStartSession, onStartEasier)
                if (state.challenges.isNotEmpty()) ChallengesCard(state.challenges, onOpenTests)
            }
        }
        item(key = "programs") {
            Group(stringResource(Res.string.today_group_programs), group) {
                ListCard {
                    LinkRow(
                        stringResource(Res.string.today_all_programs),
                        stringResource(Res.string.today_all_programs_hint),
                        onChooseProgram,
                    )
                }
            }
        }
        item(key = "own") {
            Group(stringResource(Res.string.today_group_own), group) {
                OwnCard(state, onStartSession, { onOpenTests(null) })
            }
        }
        // Only for someone who logs a sport, and after the bells.
        if (state.suggested.isNotEmpty()) {
            item(key = "beside") {
                Group(stringResource(Res.string.today_group_beside), group) {
                    SuggestedCard(state, onOpenProgramSheet)
                }
            }
        }
        // What is looked up or set rather than done: apart from a session of one's own.
        item(key = "kit") {
            Group(stringResource(Res.string.today_group_kit), group) {
                KitCard(state, onOpenExercises, onOpenBells)
            }
        }
        item(key = "lately") {
            Group(stringResource(Res.string.today_group_lately), group) {
                Column(verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
                    LastCard(state, onOpenSession)
                    state.balance?.let { BalanceCard(it) }
                    state.grip?.let { GripCard(it) }
                }
            }
        }
    }
}

/** A group's label over its card. */
@Composable
private fun Group(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    TitledTile(label, modifier) {
        content()
    }
}

/** The programs that go beside a sport and aren't followed, each opening its sheet. */
@Composable
private fun SuggestedCard(
    state: TodayUiState,
    onOpenProgramSheet: (ProgramKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    ListCard(modifier) {
        state.suggested.forEachIndexed { index, program ->
            if (index > 0) RowDivider()
            LinkRow(programName(program), programLine(program, state.restSeconds), { onOpenProgramSheet(program.key) })
        }
    }
}

/** "2 days a week · 6 weeks · about 20 min". */
@Composable
private fun programLine(program: Program, restSeconds: Int): String = listOf(
    pluralStringResource(Res.plurals.today_days_a_week, program.daysPerWeek, program.daysPerWeek),
    pluralStringResource(Res.plurals.today_weeks, program.weeks, program.weeks),
    estimateLine(program.dayMinutes(restSeconds)),
).reduce { joined, part -> stringResource(Res.string.common_joined, joined, part) }

/** The last session, opened by a tap; or, before the first, what a session is. */
@Composable
private fun LastCard(state: TodayUiState, onOpenSession: (uid: String) -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    ListCard(modifier) {
        val last = state.last
        if (last == null) {
            EmptyState(
                BellcrushIcons.Bell,
                stringResource(Res.string.today_none_title),
                stringResource(Res.string.today_none_text),
            )
        } else {
            val interaction = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        interaction,
                        LocalIndication.current,
                        onClickLabel = stringResource(Res.string.today_last_open_cd),
                        role = Role.Button,
                    ) { onOpenSession(last.uid) }
                    // After the ripple, as a link row does: the content shrinks, the ripple keeps the card's width.
                    .pressScale(interaction)
                    .padding(
                        start = Spacing.space16,
                        top = Spacing.space16,
                        bottom = Spacing.space16,
                        end = Spacing.space12,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
            ) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.space4),
                ) {
                    Text(
                        stringResource(Res.string.today_last),
                        style = BellcrushTheme.type.caption,
                        color = palette.textDim,
                    )
                    Text(last.title, style = BellcrushTheme.type.headline, color = palette.text)
                    val unit = LocalWeightUnit.current
                    val detail = listOf(
                        pluralStringResource(Res.plurals.sets_count, last.sets.size, last.sets.size),
                        tonnageValue(last.tonnage(unit), unit),
                        formatElapsed(last.elapsedSeconds(0)),
                        state.lastWhen,
                    ).reduce { joined, part -> stringResource(Res.string.common_joined, joined, part) }
                    Text(detail, style = BellcrushTheme.type.meta, color = palette.textDim)
                }
                Icon(
                    BellcrushIcons.Chevron,
                    contentDescription = null,
                    tint = palette.textDim,
                    modifier = Modifier.size(Sizes.icon),
                )
            }
        }
    }
}

/**
 * The program followed, on a stage of its own: the bell the next day is done with, standing on that day's number, to be
 * picked up as Start is pressed; what the program is, about how long the day takes, opened by a tap on its days done
 * and left; and under it the day's blocks with the load suggested for each. With none followed, the coach over the way
 * to pick one.
 */
@Composable
private fun ProgramCard(
    state: TodayUiState,
    onChooseProgram: () -> Unit,
    onOpenProgram: () -> Unit,
    onStartSession: (ProgramKey?) -> Unit,
    onStartEasier: (ProgramKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val following = state.following
    if (following == null) {
        // With none followed, the card is the way to one and, under it, Start (or Resume) for a session of one's own:
        // the first thing on the page, as a program's day is, and nothing pinned to its foot, as on the other pillars.
        NoProgram(state, onChooseProgram, onStartSession, modifier)
        return
    }
    // On a taxed day, why, and the easier plan Lift offers, on unless switched off: as Today says it.
    var eased by rememberSaveable { mutableStateOf(true) }
    val taxed = state.taxed?.takeIf { state.programDay != null && !state.inProgress }
    val easier = taxed != null && state.easier && eased
    ListCard(modifier) {
        DayStage(state, following, onOpenProgram, easier, onStartSession, onStartEasier) { field ->
            taxed?.let { reason ->
                Text(taxedText(reason), style = BellcrushTheme.type.meta, color = field.ink)
                if (state.easier) {
                    FieldToggle(
                        stringResource(Res.string.today_easier_title),
                        stringResource(Res.string.today_easier_what),
                        checked = eased,
                        field = field,
                        onToggle = { eased = !eased },
                    )
                }
            }
            StartRow(state, onStartSession, easier = easier, onStartEasier = onStartEasier, field = field)
        }
        state.programDay?.blocks?.forEachIndexed { index, block ->
            if (index > 0) RowDivider()
            BlockRow(block, state)
        }
    }
}

/** The coach with nothing under it yet, over the way to a program, and Start for a session of one's own. */
@Composable
private fun NoProgram(
    state: TodayUiState,
    onChooseProgram: () -> Unit,
    onStartSession: (ProgramKey?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val coach = LocalCoach.current
    val field = CoachLight.day
    ListCard(modifier) {
        TabStage(SetOnStage(Unit, coach, ""), asleep = false, onLift = null) {
            StageTitle(
                stringResource(Res.string.program_follow_cta),
                stringResource(Res.string.program_follow_hint),
                field,
                Modifier.clickable(role = Role.Button, onClick = onChooseProgram),
            )
            Spacer(Modifier.height(Spacing.space16))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.space12)) {
                StartRow(state, onStartSession, field = field)
            }
        }
    }
}

/** A block of the day: its lift and shape, and beside them the bell or bar suggested for it. */
@Composable
private fun BlockRow(block: Block, state: TodayUiState, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    Row(
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        block.exercise.rep?.let { ExerciseThumb(it) }
        BesideOrUnder(
            main = {
                Column {
                    Text(
                        liftName(block.exercise, block.double),
                        style = BellcrushTheme.type.label,
                        color = palette.text,
                    )
                    // A bell's, a bar's or a dumbbell's load shows beside it, as planned or as last used.
                    Text(
                        blockLine(block, withLoad = state.load(block) == null),
                        style = BellcrushTheme.type.meta,
                        color = palette.textDim,
                    )
                }
            },
            trailing = { SuggestedLoad(block, state) },
            gap = Spacing.space12,
            modifier = Modifier.weight(1f),
            under = isLargeText(),
        )
    }
}

/**
 * The weight to suggest ahead of the session, which only a bell, a bar or a dumbbell has: its number, by its colour.
 */
@Composable
private fun SuggestedLoad(block: Block, state: TodayUiState) {
    val load = state.load(block) ?: return
    val suggested = state.suggestedKg(block)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Text(
            if (block.exercise.doubled(block.double)) {
                pairWeightValue(suggested, equipment = block.exercise.equipment)
            } else {
                weightValue(suggested, block.exercise.equipment)
            },
            style = BellcrushTheme.type.value,
            color = BellcrushTheme.palette.text,
        )
        LoadMark(load)
    }
}

/**
 * Resume a session in progress, or start the program's day or a free one. While a session is open and a day is
 * pending, both: Resume first, and Start day N, which takes the open session's place, asking first if it has
 * sets.
 */
@Composable
private fun StartRow(
    state: TodayUiState,
    onStartSession: (ProgramKey?) -> Unit,
    modifier: Modifier = Modifier,
    easier: Boolean = false,
    onStartEasier: (ProgramKey) -> Unit = {},
    field: Field = Fields.iron,
) {
    val day = state.programDay
    var asking by rememberSaveable { mutableStateOf(false) }
    val wide = modifier.fillMaxWidth()
    val confirm = HapticFeedbackType.Confirm
    if (state.inProgress) {
        FieldSlab(
            stringResource(Res.string.today_resume),
            { onStartSession(null) },
            field,
            wide,
            haptic = confirm,
        )
    }
    when {
        // One over the other: side by side on a phone "Resume session" wraps.
        state.inProgress && day != null -> FieldSlab(
            stringResource(Res.string.today_start_day, day.number),
            { if (state.openHasSets) asking = true else onStartSession(day.program.key) },
            field,
            wide,
            quiet = true,
        )

        state.inProgress -> Unit

        // A free session is a row of its own, under On your own.
        day != null -> FieldSlab(
            stringResource(
                if (easier) Res.string.today_start_day_easier else Res.string.today_start_day,
                day.number,
            ),
            { if (easier) onStartEasier(day.program.key) else onStartSession(day.program.key) },
            field,
            wide,
            haptic = confirm,
        )

        else -> FieldSlab(
            stringResource(Res.string.today_start),
            { onStartSession(null) },
            field,
            wide,
            haptic = confirm,
        )
    }
    if (asking && day != null) {
        ConfirmDialog(
            title = stringResource(Res.string.session_leave_title),
            text = stringResource(Res.string.today_start_day_over_text),
            confirm = stringResource(Res.string.today_start_day, day.number),
            dismiss = stringResource(Res.string.common_cancel),
            onConfirm = {
                asking = false
                onStartSession(day.program.key)
            },
            onDismiss = { asking = false },
        )
    }
}

@PreviewFormFactors
@Composable
private fun TodayScreenPreview() {
    val active = builtInPrograms.first()
    BellcrushTheme {
        TodayScreen(
            TodayUiState(
                last = LiftSession(
                    "s",
                    startedAtEpochMillis = 0,
                    finishedAtEpochMillis = 2_400_000,
                    title = "Day 1",
                    sets = emptyList(),
                ),
                lastWhen = "7:42 AM",
                following = active,
                programDay = active.dayAfter(2),
                challenges = listOf(
                    Challenge.ArmorBuilding(best = 15, protocol = AbcProtocol.OnTheMinute),
                ),
            ),
            onStartSession = {},
            onChooseProgram = {},
        )
    }
}

/** A session open with the program's day pending: Resume over Start day N. */
@PreviewFormFactors
@Composable
private fun TodayScreenResumePreview() {
    val active = builtInPrograms.first()
    BellcrushTheme {
        TodayScreen(
            TodayUiState(following = active, programDay = active.dayAfter(0), inProgress = true),
            onStartSession = {},
            onChooseProgram = {},
        )
    }
}

/** As it first opens, with no program followed: the way to one. */
@PreviewFormFactors
@Composable
private fun TodayScreenNoProgramPreview() {
    BellcrushTheme {
        TodayScreen(TodayUiState(), onStartSession = {}, onChooseProgram = {})
    }
}

/** A day to take easier after the mat, with Lift's easier plan for the program's day, for no one on the mat. */
@PreviewFormFactors
@Composable
private fun TodayScreenTaxedPreview() {
    val active = builtInPrograms.first()
    BellcrushTheme {
        TodayScreen(
            TodayUiState(
                following = active,
                programDay = active.dayAfter(2),
                taxed = ReadinessReason.Mat,
                easier = true,
                suggested = emptyList(),
            ),
            onStartSession = {},
            onChooseProgram = {},
        )
    }
}
