package dev.justinsmith.lift.programs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.lift.domain.LiftChange
import dev.justinsmith.lift.domain.SetLog
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.recap_gain_down
import dev.justinsmith.lift.session.resources.recap_gain_reps
import dev.justinsmith.lift.session.resources.recap_gain_up
import dev.justinsmith.lift.ui.LiftSizes
import dev.justinsmith.lift.ui.LoadArt
import dev.justinsmith.lift.ui.weightValue
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * What a lift was done with as the run began and as it ended, side by side: a yellow bell, then a green one. One alone
 * where the weight never changed, and none for a lift with no weight to it.
 */
@Composable
internal fun LiftChangeLoads(lift: LiftChange, modifier: Modifier = Modifier) {
    val loads = listOf(lift.first.load, lift.last.load).distinct().filter { it.movedKg > 0 }
    if (loads.isEmpty() || isLargeText()) return
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.space4)) {
        loads.forEach { load -> LoadArt(load, Modifier.size(LiftSizes.recapLoad)) }
    }
}

/** What a lift changed by most over the program, [by] it, down where negative. */
internal sealed interface LiftGain {
    val by: Double

    data class Weight(override val by: Double) : LiftGain

    data class Reps(override val by: Double) : LiftGain

    data class Seconds(override val by: Double) : LiftGain
}

/**
 * How far a lift came from [first] to [last]: its weight if that moved, else its reps, else how long it was held. Null
 * where none of them did, or where its band changed, which has no number.
 */
internal fun liftGain(first: SetLog, last: SetLog): LiftGain? {
    val weight = last.load.kg - first.load.kg
    val reps = last.reps - first.reps
    val seconds = (last.seconds ?: 0) - (first.seconds ?: 0)
    return when {
        weight != 0.0 -> LiftGain.Weight(weight)
        first.load != last.load -> null
        reps != 0 -> LiftGain.Reps(reps.toDouble())
        seconds != 0 -> LiftGain.Seconds(seconds.toDouble())
        else -> null
    }
}

/** How far [lift] came, large, at its row's end: "+12 kg", less of it quiet. Nothing where it held. */
@Composable
internal fun LiftGainText(lift: LiftChange, modifier: Modifier = Modifier) {
    val gain = liftGain(lift.first, lift.last) ?: return
    val size = abs(gain.by)
    val amount = when (gain) {
        is LiftGain.Weight -> weightValue(size, lift.exercise.equipment)
        is LiftGain.Reps -> pluralStringResource(Res.plurals.recap_gain_reps, size.toInt(), size.toInt())
        is LiftGain.Seconds -> formatClock(size.toInt())
    }
    Text(
        stringResource(if (gain.by > 0) Res.string.recap_gain_up else Res.string.recap_gain_down, amount),
        style = BellcrushTheme.type.value,
        color = if (gain.by > 0) BellcrushTheme.palette.text else BellcrushTheme.palette.textDim,
        modifier = modifier,
    )
}
