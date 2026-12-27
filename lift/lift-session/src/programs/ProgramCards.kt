package dev.justinsmith.lift.programs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import dev.justinsmith.bellcrush.platform.days
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.FieldPlate
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.LapBar
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.PressedName
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.Program
import dev.justinsmith.lift.domain.ProgramDay
import dev.justinsmith.lift.domain.ProgramFamily
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.domain.dayMinutes
import dev.justinsmith.lift.domain.family
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.program_finished
import dev.justinsmith.lift.session.resources.program_following
import dev.justinsmith.lift.session.resources.programs_edit_cd
import dev.justinsmith.lift.session.resources.programs_minutes
import dev.justinsmith.lift.session.resources.programs_minutes_range
import dev.justinsmith.lift.session.resources.programs_minutes_unit
import dev.justinsmith.lift.ui.LiftSizes
import dev.justinsmith.lift.ui.artLoad
import dev.justinsmith.lift.ui.estimateLine
import dev.justinsmith.lift.ui.programAbout
import dev.justinsmith.lift.ui.programDayLine
import dev.justinsmith.lift.ui.programFor
import dev.justinsmith.lift.ui.programName
import dev.justinsmith.lift.ui.programPace
import org.jetbrains.compose.resources.stringResource

/** What a program is known by: the load its first day with one starts at; null for one done with none. */
internal val Program.artLoad: Load?
    get() = (1..totalDays.coerceAtMost(days.size)).firstNotNullOfOrNull { day(it).artLoad() }

/**
 * The program followed, over every family: its name on its family's field, the [day] it is at (null once it is over)
 * and its days as a run of laps. It opens as its row would, and stands in that row's place, so the page names it once.
 */
@Composable
internal fun FollowingCard(
    program: Program,
    day: ProgramDay?,
    load: Load?,
    onOpen: (ProgramKey) -> Unit,
    actions: ProgramsActions,
    modifier: Modifier = Modifier,
) {
    val palette = BellcrushTheme.palette
    ListCard(modifier.semantics { selected = true }) {
        Column(Modifier.clickable(role = Role.Button) { onOpen(program.key) }) {
            ProgramPlate(
                program,
                programName(program),
                LiftSizes.programFollowingPlate,
                eyebrow = stringResource(Res.string.program_following),
                load = load,
            )
            Row(
                Modifier.fillMaxWidth().heightIn(
                    min = Sizes.listRow,
                ).padding(start = Spacing.space16, end = Spacing.space4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.weight(1f).padding(vertical = Spacing.space12),
                    verticalArrangement = Arrangement.spacedBy(Spacing.space8),
                ) {
                    JoinedText(
                        day?.let { programDayLine(it) } ?: stringResource(Res.string.program_finished),
                        style = BellcrushTheme.type.label,
                        color = palette.text,
                    )
                    LapBar(
                        program.totalDays,
                        day?.let { it.number - 1 } ?: program.totalDays,
                        palette.accent,
                        current = day != null,
                    )
                }
                RowEnd(program, actions)
            }
        }
    }
}

/**
 * A [family] of the built-ins on one card: its name on its own field, then a row a program.
 */
@Composable
internal fun ProgramGroup(
    family: ProgramFamily,
    programs: List<Program>,
    restSeconds: Int,
    onOpen: (ProgramKey) -> Unit,
    actions: ProgramsActions,
    modifier: Modifier = Modifier,
) {
    ListCard(modifier) {
        // A band in the paint of its bell and no bell: the one awake is the program's you follow, over all of these.
        FieldPlate(familyName(family), family.field, LiftSizes.programFamilyPlate)
        programs.forEachIndexed { i, program ->
            if (i > 0) RowDivider()
            ProgramRow(program, restSeconds, onOpen, actions)
        }
    }
}

/**
 * A program, opened on a tap: its name across the row, pressed as flat as its week is long, so that a list of them says
 * at a glance what each asks for; then who it is for, how often for how long, and at the end how many minutes a day
 * takes. One the user made says what it asks for, and ends in a way to change it.
 */
@Composable
internal fun ProgramRow(
    program: Program,
    restSeconds: Int,
    onOpen: (ProgramKey) -> Unit,
    actions: ProgramsActions,
) {
    val palette = BellcrushTheme.palette
    val name = programName(program)
    val custom = program.key is ProgramKey.Custom
    val minutes = remember(program, restSeconds) { program.dayMinutes(restSeconds) }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onOpen(program.key) }
            .padding(horizontal = Spacing.space16, vertical = Spacing.space16),
        verticalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        PressedName(name, nameHeight(minutes.last * program.daysPerWeek), palette.text)
        Row(verticalAlignment = Alignment.CenterVertically) {
            BesideOrUnder(
                main = {
                    Column {
                        Text(
                            programFor(program) ?: programAbout(program),
                            style = BellcrushTheme.type.meta,
                            color = palette.text,
                        )
                        JoinedText(programPace(program), style = BellcrushTheme.type.meta, color = palette.textDim)
                    }
                },
                trailing = { DayMinutes(minutes) },
                gap = Spacing.space8,
                modifier = Modifier.weight(1f),
                under = isLargeText(),
            )
            if (custom) RowEnd(program, actions)
        }
    }
}

/** How tall a program's name is left by [weekMinutes] of it a week: the least time leaves it standing. */
private fun nameHeight(weekMinutes: Int): Dp {
    val heavy = ((weekMinutes - LIGHT_WEEK).toFloat() / (HEAVY_WEEK - LIGHT_WEEK)).coerceIn(0f, 1f)
    return lerp(LiftSizes.nameStanding, LiftSizes.namePressed, heavy)
}

/** Minutes a week that press a name not at all, and as flat as it goes. */
private const val LIGHT_WEEK = 30
private const val HEAVY_WEEK = 200

/** How long a day takes, as the figure a program is picked by: "15–20" over "min a day", read as "about 15–20 min". */
@Composable
private fun DayMinutes(minutes: IntRange, modifier: Modifier = Modifier) {
    val spoken = estimateLine(minutes)
    val figure = if (minutes.first == minutes.last) {
        stringResource(Res.string.programs_minutes, minutes.first)
    } else {
        stringResource(Res.string.programs_minutes_range, minutes.first, minutes.last)
    }
    Column(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = if (isLargeText()) Alignment.Start else Alignment.End,
    ) {
        Text(figure, style = BellcrushTheme.type.value, color = BellcrushTheme.palette.text)
        Text(
            stringResource(Res.string.programs_minutes_unit),
            style = BellcrushTheme.type.caption,
            color = BellcrushTheme.palette.textDim,
        )
    }
}

/** A row's end: the way to change a program the user made, else the chevron of one that opens. */
@Composable
private fun RowEnd(program: Program, actions: ProgramsActions) {
    val key = program.key
    if (key is ProgramKey.Custom) {
        IconAction(BellcrushIcons.Describe, stringResource(Res.string.programs_edit_cd, programName(program)), {
            actions.onEdit(key.uid)
        })
    } else {
        Icon(
            BellcrushIcons.Chevron,
            contentDescription = null,
            tint = BellcrushTheme.palette.textDim,
            modifier = Modifier.padding(horizontal = Spacing.space12).size(Sizes.icon),
        )
    }
}
