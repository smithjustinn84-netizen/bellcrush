package dev.justinsmith.lift.ui

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellPortrait
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.ProgramDay
import dev.justinsmith.lift.domain.leadLoad

/** The field a poster or a swatch of this load stands on: the bell's paint, or the coach's for whatever isn't one. */
val Load?.field: Field
    @Composable @ReadOnlyComposable
    get() = StageLight.day((this as? Load.Bell)?.let { BellBody(it.kg) } ?: LocalCoach.current).field

/** The load [day] is known by when nothing is known of the user's own: what its first weighed lift starts at. */
fun ProgramDay?.artLoad(): Load? = this?.leadLoad(history = emptyList(), owned = emptyList())

/**
 * The bell of [load], two of them for a pair, or the coach for anything that isn't one. Asleep unless it is [awake]: a
 * page has one bell on it that is up, the one it is about. Drawn, not read.
 */
@Composable
fun LoadArt(load: Load?, modifier: Modifier = Modifier, awake: Boolean = false) {
    val bell = load as? Load.Bell
    BellPortrait(
        bell?.let { BellBody(it.kg) } ?: LocalCoach.current,
        modifier.aspectRatio(1f),
        asleep = !awake,
        pair = bell?.double == true,
    )
}

/** [load] beside a weight said in words. */
@Composable
fun LoadMark(load: Load?, modifier: Modifier = Modifier) = LoadArt(load, modifier.size(LiftSizes.loadMark))
