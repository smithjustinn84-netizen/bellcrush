package dev.justinsmith.lift.today

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.pressScale
import dev.justinsmith.lift.domain.AbcProtocol
import dev.justinsmith.lift.domain.Challenge
import dev.justinsmith.lift.domain.SNATCH_TEST_REPS
import dev.justinsmith.lift.domain.TEN_THOUSAND
import dev.justinsmith.lift.domain.TestId
import dev.justinsmith.lift.domain.test
import dev.justinsmith.lift.today.resources.Res
import dev.justinsmith.lift.today.resources.today_challenge_abc
import dev.justinsmith.lift.today.resources.today_challenge_abc_best
import dev.justinsmith.lift.today.resources.today_challenge_abc_best_as_many
import dev.justinsmith.lift.today.resources.today_challenge_abc_best_on_the_minute
import dev.justinsmith.lift.today.resources.today_challenge_snatch
import dev.justinsmith.lift.today.resources.today_challenge_snatch_best
import dev.justinsmith.lift.today.resources.today_challenge_snatch_best_from
import dev.justinsmith.lift.today.resources.today_challenge_snatch_best_from_intervals
import dev.justinsmith.lift.today.resources.today_challenge_swings
import dev.justinsmith.lift.today.resources.today_challenge_swings_count
import dev.justinsmith.lift.today.resources.today_challenge_swings_program
import dev.justinsmith.lift.today.resources.today_challenge_test_cd
import dev.justinsmith.lift.ui.LiftSizes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The benchmarks under way, each with how far it has come beside a circular dial gauge toward its target (or a
 * double-bell medallion for open-ended benchmarks). One that can be done as a test opens it ([onOpenTest]).
 */
@Composable
internal fun ChallengesCard(
    challenges: List<Challenge>,
    onOpenTest: (TestId) -> Unit,
    modifier: Modifier = Modifier,
) {
    ListCard(modifier) {
        challenges.forEachIndexed { index, challenge ->
            if (index > 0) RowDivider()
            val open = challenge.test?.let { test -> { onOpenTest(test) } }
            when (challenge) {
                is Challenge.TenThousandSwings -> ChallengeRow(
                    Res.string.today_challenge_swings,
                    stringResource(
                        if (challenge.ofProgram) {
                            Res.string.today_challenge_swings_program
                        } else {
                            Res.string.today_challenge_swings_count
                        },
                        challenge.swings,
                    ),
                    share = challenge.swings.toFloat() / TEN_THOUSAND,
                    onClick = open,
                )

                is Challenge.SnatchTest -> ChallengeRow(
                    Res.string.today_challenge_snatch,
                    snatchBest(challenge),
                    share = challenge.best.toFloat() / SNATCH_TEST_REPS,
                    onClick = open,
                )

                is Challenge.ArmorBuilding -> ChallengeRow(
                    Res.string.today_challenge_abc,
                    stringResource(
                        when (challenge.protocol) {
                            AbcProtocol.OnTheMinute -> Res.string.today_challenge_abc_best_on_the_minute
                            AbcProtocol.AsManyAsYouCan -> Res.string.today_challenge_abc_best_as_many
                            null -> Res.string.today_challenge_abc_best
                        },
                        challenge.best,
                    ),
                    share = null,
                    onClick = open,
                )
            }
        }
    }
}

/** A challenge's row: its name and best, over how far that is toward the benchmark where it has one. */
@Composable
private fun ChallengeRow(title: StringResource, detail: String, share: Float?, onClick: (() -> Unit)?) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val tap = if (onClick == null) {
        Modifier
    } else {
        Modifier
            .clickable(
                interaction,
                LocalIndication.current,
                onClickLabel = stringResource(Res.string.today_challenge_test_cd),
                role = Role.Button,
                onClick = onClick,
            )
            // After the ripple, as a link row does: the content shrinks, the ripple keeps the card's width.
            .pressScale(interaction)
    }
    Row(
        Modifier.fillMaxWidth().then(tap).padding(Spacing.space16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
            Text(stringResource(title), style = BellcrushTheme.type.section, color = palette.text)
            Text(detail, style = BellcrushTheme.type.meta, color = palette.textDim)
            share?.let { ChallengeBar(it, Modifier.padding(top = Spacing.space8)) }
        }
        if (onClick != null) {
            Icon(BellcrushIcons.Chevron, null, tint = palette.textDim, modifier = Modifier.size(Sizes.chipIcon))
        }
    }
}

/** How far toward a benchmark's number the best is, said in words by the row over it. */
@Composable
private fun ChallengeBar(share: Float, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    Box(modifier.fillMaxWidth().height(LiftSizes.challengeBar).background(palette.surfaceVariant)) {
        Spacer(Modifier.fillMaxHeight().fillMaxWidth(share.coerceIn(0f, 1f)).background(palette.accent))
    }
}

/** The snatch test's best, and where it came from when that was an interval workout's snatches. */
@Composable
private fun snatchBest(challenge: Challenge.SnatchTest): String {
    val preset = challenge.preset
    return when {
        !challenge.fromIntervals -> stringResource(Res.string.today_challenge_snatch_best, challenge.best)
        preset != null -> stringResource(Res.string.today_challenge_snatch_best_from, challenge.best, preset)
        else -> stringResource(Res.string.today_challenge_snatch_best_from_intervals, challenge.best)
    }
}
