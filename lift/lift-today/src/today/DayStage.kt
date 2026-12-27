package dev.justinsmith.lift.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.LARGE_FONT_SCALE
import dev.justinsmith.bellcrush.ui.LapBar
import dev.justinsmith.bellcrush.ui.NameText
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TextScaleAtMost
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.GripStage
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.SetOnStage
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.StagePoster
import dev.justinsmith.bellcrush.ui.bell.StageShare
import dev.justinsmith.bellcrush.ui.evenLines
import dev.justinsmith.bellcrush.ui.windowDpSize
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.Program
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.domain.ReadinessReason
import dev.justinsmith.lift.domain.dayMinutes
import dev.justinsmith.lift.domain.program
import dev.justinsmith.lift.today.resources.Res
import dev.justinsmith.lift.today.resources.common_joined
import dev.justinsmith.lift.today.resources.program_finished
import dev.justinsmith.lift.today.resources.program_open_cd
import dev.justinsmith.lift.today.resources.today_easier_conditioning
import dev.justinsmith.lift.today.resources.today_easier_grip
import dev.justinsmith.lift.today.resources.today_easier_hard
import dev.justinsmith.lift.today.resources.today_easier_heart
import dev.justinsmith.lift.today.resources.today_easier_mat
import dev.justinsmith.lift.today.resources.today_progress_cd
import dev.justinsmith.lift.ui.estimateLine
import dev.justinsmith.lift.ui.field
import dev.justinsmith.lift.ui.programDayLine
import dev.justinsmith.lift.ui.programName
import org.jetbrains.compose.resources.stringResource

/** A stage at the head of a tab, under its picker: quieter than Today's, and beside its words on a phone sideways. */
@Composable
internal fun TabStage(
    set: SetOnStage,
    asleep: Boolean,
    onLift: (() -> Unit)?,
    words: @Composable ColumnScope.() -> Unit,
) = StagePoster(
    set.body,
    PaddingValues(),
    stage = { head, modifier -> GripStage(set, asleep, head, modifier, onLift = onLift) },
    night = asleep,
    share = StageShare.QUIET,
    beside = windowDpSize().height >= Sizes.posterBeside,
    clear = Spacing.space8,
    words = words,
)

/**
 * The program's next day: the bell of its load standing on the day's number, or asleep on how many there were once all
 * of them are done; the program's name and where the day stands in it, opened by a tap; its days as squares, those done
 * filled in; then what there is to do about it ([action]).
 */
@Composable
internal fun DayStage(
    state: TodayUiState,
    following: Program,
    onOpenProgram: () -> Unit,
    easier: Boolean,
    onStartSession: (ProgramKey?) -> Unit,
    onStartEasier: (ProgramKey) -> Unit,
    action: @Composable ColumnScope.(Field) -> Unit,
) {
    val day = state.programDay
    val lead = remember(state) { state.lead } as? Load.Bell
    val body = lead?.let { BellBody(it.kg) } ?: LocalCoach.current
    val over = day == null
    val field = (if (over) StageLight.night(body) else StageLight.day(body)).field
    val done = day?.let { it.number - 1 } ?: following.totalDays
    val described = stringResource(Res.string.today_progress_cd, done, following.totalDays)
    // A session left open is asked about before another takes its place, which only its button does.
    val start = {
        when {
            state.inProgress || day == null -> onStartSession(null)
            easier -> onStartEasier(day.program.key)
            else -> onStartSession(day.program.key)
        }
    }
    TabStage(
        SetOnStage(Unit, body, (day?.number ?: following.totalDays).toString(), pair = lead?.double == true),
        asleep = over && !state.inProgress,
        onLift = start,
    ) {
        StageTitle(
            programName(following),
            listOfNotNull(
                if (day == null) stringResource(Res.string.program_finished) else programDayLine(day),
                state.dayMinutes?.let { estimateLine(it) },
            ).reduce { joined, part -> stringResource(Res.string.common_joined, joined, part) },
            field,
            Modifier.clickable(
                onClickLabel = stringResource(Res.string.program_open_cd),
                role = Role.Button,
                onClick = onOpenProgram,
            ),
        )
        Column(
            Modifier.padding(top = Spacing.space12),
            verticalArrangement = Arrangement.spacedBy(Spacing.space16),
        ) {
            LapBar(
                following.totalDays,
                done,
                field.ink,
                Modifier.semantics { contentDescription = described },
                current = day != null,
                upcoming = field.inset,
            )
            action(field)
        }
    }
}

/** What a stage is about, in the poster's voice, over the rest of it. */
@Composable
internal fun StageTitle(title: String, detail: String, field: Field, modifier: Modifier = Modifier) =
    TextScaleAtMost(LARGE_FONT_SCALE) {
        Column(modifier.fillMaxWidth()) {
            // On a phone on its side it has a quarter of the width, and what to press under it is to stay in sight.
            val narrow = windowDpSize().height < Sizes.posterBeside
            NameText(
                title,
                if (narrow) BellcrushTheme.type.headline else BellcrushTheme.type.poster,
                Modifier.evenLines(),
                field.ink,
                heading = true,
            )
            JoinedText(
                detail,
                style = BellcrushTheme.type.body,
                color = field.ink,
                modifier = Modifier.padding(top = Spacing.space4),
            )
        }
    }

/** Why a day is one to take easier, as Lift's session says it. */
@Composable
internal fun taxedText(reason: ReadinessReason): String = stringResource(
    when (reason) {
        ReadinessReason.HardSession -> Res.string.today_easier_hard
        ReadinessReason.HardConditioning -> Res.string.today_easier_conditioning
        ReadinessReason.HeartLoad -> Res.string.today_easier_heart
        ReadinessReason.Mat -> Res.string.today_easier_mat
        ReadinessReason.Grip -> Res.string.today_easier_grip
    },
)
