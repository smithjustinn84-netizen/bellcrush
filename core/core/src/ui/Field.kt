package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import dev.justinsmith.bellcrush.ui.bell.CoachLight

/**
 * A field: one flat colour, [fill], and what can be said on it. A field fills a poster, the running timer
 * or a tile that leads its page, and everything on it is its own [ink], so it reads the same by day and by night.
 */
@Immutable
data class Field(val fill: Color) {
    /** Words, numbers and the primary slab. */
    val ink: Color = inkOn(fill)

    /** Whether [ink] is the light one. */
    val lightInk: Boolean get() = ink == Color.White

    /** Words that matter less: [ink] let down toward the fill as far as it still reads, 4.5:1 on every field. */
    val dim: Color = generateSequence(if (ink == Color.White) LIGHT_DIM else DARK_DIM) { it + DIM_STEP }
        .takeWhile { it < 1f }
        .map { ink.copy(alpha = it) }
        .firstOrNull { contrastOf(it.compositeOver(fill), fill) >= READS_AT } ?: ink

    /**
     * A slab pressed into the field: a secondary control, a track. Iron is too dark to press into, so it is raised.
     * Dark ink's own tint presses only as deep as the ink still reads on it, 4.5:1.
     */
    val inset: Color = when {
        ink != Color.White -> generateSequence(DARK_INSET) { it - INSET_STEP }
            .takeWhile { it > INSET_STEP }
            .map { ink.copy(alpha = it) }
            .firstOrNull { contrastOf(ink, it.compositeOver(fill)) >= READS_AT } ?: ink.copy(alpha = INSET_STEP)

        fill.luminance() < NEAR_BLACK -> ink.copy(alpha = RAISED)

        else -> Color.Black.copy(alpha = LIGHT_INSET)
    }

    /** [inset] as a colour of its own, for a slab with something other than the field behind it: a bell's shadow. */
    val slab: Color = inset.compositeOver(fill)

    /** The field where a timer has gone by: what is left of the interval stands out from it. */
    val spent: Color = when {
        ink != Color.White -> lerp(fill, ink, DARK_SPENT)
        fill.luminance() < NEAR_BLACK -> lerp(fill, Color.Black, IRON_SPENT)
        else -> lerp(fill, Color.Black, LIGHT_SPENT)
    }

    /** The label on a slab of [ink]. */
    val onInk: Color = inkOn(ink)

    private companion object {
        const val LIGHT_DIM = 0.84f
        const val DARK_DIM = 0.78f
        const val DIM_STEP = 0.03f
        const val INSET_STEP = 0.02f
        const val LIGHT_INSET = 0.22f
        const val DARK_INSET = 0.12f
        const val RAISED = 0.13f
        const val DARK_SPENT = 0.2f
        const val LIGHT_SPENT = 0.34f
        const val IRON_SPENT = 0.45f
        const val NEAR_BLACK = 0.06f
    }
}

/**
 * The app's fields. Two of them say the time: [work], the coach's paint with the lights up, and [rest], the dark, for
 * whatever isn't work. The others are no colour at all, so that a colour is only ever which bell this is, a set's own
 * or the coach's.
 */
object Fields {
    val work: Field
        @Composable @ReadOnlyComposable
        get() = CoachLight.day

    val rest: Field
        @Composable @ReadOnlyComposable
        get() = CoachLight.night

    /** Mobility: bare floor, with someone on it. */
    val mobility = Field(Color(0xFFE9E3D4))

    /** What the app only keeps count of: a class, a climb, a run. */
    val sport = Field(Color(0xFF3A3E41))

    /** The dark, wherever something is summed up on it. */
    val iron = Field(PhaseColors.ground)

    /** Near white: a day that is done. */
    val done = Field(Color(0xFFE9E8E1))
}

/** The [field]'s colour. */
@Composable
fun Modifier.field(field: Field): Modifier = background(field.fill)
