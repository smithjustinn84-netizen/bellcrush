package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.HeartCard
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.RollingText
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.rememberRising
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.lift.domain.tonnage
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.session_moved
import dev.justinsmith.lift.session.resources.session_since_last
import dev.justinsmith.lift.session.resources.session_time
import dev.justinsmith.lift.ui.StatTile
import dev.justinsmith.lift.ui.tonnageValue
import org.jetbrains.compose.resources.stringResource

/** How the session's numbers are laid out: see [SessionTiles]. */
internal enum class TilesForm { Rows, Row }

/**
 * The session's time and weight moved, and from the first set on how long since the last, which while it is [resting]
 * the rest itself says: a tile each in a row, or with large text a row each ([TilesForm.Rows]). Sideways it has
 * them in its bar ([SessionNumbers]).
 */
@Composable
internal fun SessionTiles(
    state: SessionUiState,
    clocks: () -> SessionClocks,
    form: TilesForm,
    resting: Boolean = false,
) {
    val stats = sessionStats(state, clocks).let { if (resting) it.take(2) else it }
    Column(verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
        when (form) {
            TilesForm.Rows -> StatRows(stats)
            TilesForm.Row -> TileRow(stats)
        }
    }
}

/** The live heart rate on its card while a sensor is in use: the number, its zone and the session so far. */
@Composable
internal fun SessionHeart(clocks: () -> SessionClocks) {
    val now by remember(clocks) { computedStateOf(structuralEqualityPolicy()) { clocks().untimed } }
    HeartCard(now.liveHeartRate, now.liveSamples, maxBpm = now.maxHeartRate)
}

/** One of the session's numbers under its caption; [rank] as [StatTile] takes it. */
internal class SessionStat(val label: String, val value: String, val rank: Int? = null)

/**
 * The session's numbers as they stand: its time, the weight moved and, from the first set on, how long since the last.
 */
@Composable
private fun sessionStats(state: SessionUiState, clocks: () -> SessionClocks): List<SessionStat> {
    val unit = LocalWeightUnit.current
    val moved = state.session?.tonnage(unit) ?: 0.0
    // Without the timers, which tick four times a second: these change only as their seconds and the heart do.
    val now by remember(clocks) { computedStateOf(structuralEqualityPolicy()) { clocks().untimed } }
    return listOfNotNull(
        SessionStat(stringResource(Res.string.session_time), now.elapsed),
        SessionStat(stringResource(Res.string.session_moved), tonnageValue(moved, unit), rank = moved.toInt()),
        now.sinceLast?.let { SessionStat(stringResource(Res.string.session_since_last), it) },
    )
}

/**
 * The session's numbers across the bar over its board, a column each, in the [field]'s ink. While it is [resting] the
 * rest's own clock says how long since the last set; beside a heart rate ([beating]) that is what is left of them with
 * the time, the two to rest by, since three leave the badge no room.
 */
@Composable
internal fun SessionNumbers(
    state: SessionUiState,
    clocks: () -> SessionClocks,
    field: Field,
    modifier: Modifier = Modifier,
    resting: Boolean = false,
    beating: Boolean = false,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.space16)) {
        val stats = sessionStats(state, clocks)
        val shown = when {
            resting -> stats.take(2)
            beating && stats.size > 2 -> listOf(stats.first(), stats.last())
            else -> stats
        }
        shown.forEach { stat ->
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                StatValue(stat, field.ink)
                Text(stat.label, style = BellcrushTheme.type.caption, color = field.dim, maxLines = 1)
            }
        }
    }
}

@Composable
private fun StatValue(stat: SessionStat, ink: Color) {
    if (stat.rank != null) {
        RollingText(stat.value, rising = rememberRising(stat.rank), style = BellcrushTheme.type.control, color = ink)
    } else {
        Text(stat.value, style = BellcrushTheme.type.control, color = ink)
    }
}

@Composable
private fun TileRow(stats: List<SessionStat>) {
    Row(horizontalArrangement = Arrangement.spacedBy(Sizes.seam)) {
        stats.forEach { StatTile(it.label, it.value, Modifier.weight(1f), it.rank) }
    }
}

/**
 * The session's numbers with large text: a row a number on one tile, its caption at the start, its value at the end.
 */
@Composable
private fun StatRows(stats: List<SessionStat>) {
    val palette = BellcrushTheme.palette
    Column(
        Modifier.fillMaxWidth().tile().padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalArrangement = Arrangement.spacedBy(Spacing.space4),
    ) {
        stats.forEach { stat ->
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
            ) {
                Text(stat.label, Modifier.weight(1f), style = BellcrushTheme.type.caption, color = palette.textDim)
                StatValue(stat, palette.text)
            }
        }
    }
}
