package dev.justinsmith.bellcrush.trends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.history.SummaryCard
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.common_joined
import dev.justinsmith.bellcrush.history.resources.trends_against_better
import dev.justinsmith.bellcrush.history.resources.trends_against_even
import dev.justinsmith.bellcrush.history.resources.trends_against_newer
import dev.justinsmith.bellcrush.history.resources.trends_stuck
import dev.justinsmith.bellcrush.history.resources.trends_stuck_title
import dev.justinsmith.bellcrush.history.roundsWent
import dev.justinsmith.bellcrush.history.stuckWord
import dev.justinsmith.bellcrush.model.Partner
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.Spacing
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/**
 * Under the rounds found in the classes, once one is tagged: how the rounds against each partner's level went and where
 * the BJJ rounds got stuck most.
 */
@Composable
internal fun RoundTags(trends: Trends) {
    if (trends.partners.isEmpty() && trends.stuck.isEmpty()) return
    SummaryCard {
        if (trends.partners.isNotEmpty()) Partners(trends.partners)
        if (trends.stuck.isNotEmpty()) Stuck(trends.stuck)
    }
}

/** A line a partner's level: the rounds against it and how those tagged so went ("3 rounds · 1 went well"). */
@Composable
private fun Partners(partners: List<PartnerRounds>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        partners.forEach { against ->
            TagLine(stringResource(againstWord(against.partner)), roundsWent(against.rounds, against.went))
        }
    }
}

/** The positions most often stuck in, the most first: "Half guard × 3 · Closed guard × 2". */
@Composable
private fun Stuck(stuck: List<StuckRounds>) {
    val words = stuck.map { stringResource(Res.string.trends_stuck, stringResource(stuckWord(it.position)), it.rounds) }
    TagLine(
        stringResource(Res.string.trends_stuck_title),
        words.reduce { joined, word -> stringResource(Res.string.common_joined, joined, word) },
    )
}

/**
 * A [label] over its [line], read out as one, the line wrapping only after a dot: neither "3 went rough" nor
 * "Back taken × 1" is split, which large text otherwise does.
 */
@Composable
private fun TagLine(label: String, line: String) {
    val palette = BellcrushTheme.palette
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text(
            label,
            style = BellcrushTheme.type.label,
            color = palette.text,
            modifier = Modifier.semantics {
                heading()
            },
        )
        JoinedText(line, style = BellcrushTheme.type.meta, color = palette.textDim)
    }
}

private fun againstWord(partner: Partner) = when (partner) {
    Partner.Newer -> Res.string.trends_against_newer
    Partner.Even -> Res.string.trends_against_even
    Partner.Better -> Res.string.trends_against_better
}
