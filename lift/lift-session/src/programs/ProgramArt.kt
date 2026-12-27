package dev.justinsmith.lift.programs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.FieldPlate
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellPortrait
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.Program
import dev.justinsmith.lift.domain.ProgramFamily
import dev.justinsmith.lift.domain.ProgramKey
import dev.justinsmith.lift.ui.LiftSizes
import dev.justinsmith.lift.ui.LoadArt
import dev.justinsmith.lift.ui.field

// What a program is known by on its page and its sheet: the bell that speaks for its family until it is followed; then
// the load its next day is lifted at, as Today has it.

/** The family of one of the built-ins; null for a program the user made. */
private val Program.family: ProgramFamily? get() = (key as? ProgramKey.BuiltIn)?.id?.family

/** The field a family's plates stand on. */
internal val ProgramFamily.field: Field
    @Composable @ReadOnlyComposable
    get() = StageLight.day(bell).field

/** The bell that speaks for a family: a light one to start with, then heavier; the coach where it trains with none. */
private val ProgramFamily.bell: BellBody
    @Composable @ReadOnlyComposable
    get() = when (this) {
        ProgramFamily.Beginner -> BellBody(BEGINNER_KG)
        ProgramFamily.Classic -> BellBody(CLASSIC_KG)
        ProgramFamily.DanJohn -> BellBody(DAN_JOHN_KG)
        ProgramFamily.Grappling -> BellBody(GRAPPLING_KG)
        ProgramFamily.Mixed -> BellBody(MIXED_KG)
        ProgramFamily.Barbell -> BellBody(BARBELL_KG)
        ProgramFamily.Dumbbell -> BellBody(DUMBBELL_KG)
        ProgramFamily.Functional -> LocalCoach.current
    }

/** The field a program stands on: its family's, or for one the user made that of the load it starts with. */
internal val Program.field: Field
    @Composable @ReadOnlyComposable
    get() = family?.field ?: artLoad.field

/** [title] on [family]'s field with what it trains with at the end. */
@Composable
internal fun FamilyPlate(
    family: ProgramFamily,
    title: String,
    height: Dp,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
) {
    val field = family.field
    FieldPlate(title, field, height, modifier, eyebrow) { FamilyArt(family) }
}

/**
 * A [program]'s name on its family's plate; one the user made stands on the load it starts with, and one with a [load]
 * to lift next on that, its number on it.
 */
@Composable
internal fun ProgramPlate(
    program: Program,
    title: String,
    height: Dp,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    load: Load? = null,
) {
    val family = program.family
    if (load == null && family != null) {
        FamilyPlate(family, title, height, modifier, eyebrow)
    } else {
        val shown = load ?: remember(program) { program.artLoad }
        FieldPlate(title, shown.field, height, modifier, eyebrow) { AtPlateEnd { LoadArt(shown, it, awake = true) } }
    }
}

@Composable
private fun BoxScope.FamilyArt(
    family: ProgramFamily,
    size: Dp = LiftSizes.plateLoad,
    out: Dp = LiftSizes.plateLoadOut,
) {
    if (family == ProgramFamily.DanJohn) {
        AtPlateEnd(size, out, back = size * PAIR_BACK) { BellPortrait(family.bell, it, asleep = true) }
    }
    AtPlateEnd(size, out) { BellPortrait(family.bell, it, asleep = true) }
}

/**
 * What stands at a plate's end, [size] across, taller than it and cut off by its foot and its edge; [back] from there
 * for a second.
 */
@Composable
private fun BoxScope.AtPlateEnd(
    size: Dp = LiftSizes.plateLoad,
    out: Dp = LiftSizes.plateLoadOut,
    back: Dp = LiftSizes.plateLoadNone,
    draw: @Composable (Modifier) -> Unit,
) {
    Box(Modifier.align(Alignment.TopEnd)) {
        draw(Modifier.offset(out - back, LiftSizes.plateLoadDown).requiredSize(size))
    }
}

/** How far before the first the second bell of a pair stands, of its size. */
private const val PAIR_BACK = 0.36f
private const val BEGINNER_KG = 12.0
private const val CLASSIC_KG = 24.0
private const val DAN_JOHN_KG = 28.0
private const val BARBELL_KG = 32.0
private const val DUMBBELL_KG = 36.0
private const val GRAPPLING_KG = 20.0
private const val MIXED_KG = 16.0
