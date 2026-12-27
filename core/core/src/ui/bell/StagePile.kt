package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.runtime.Immutable
import kotlin.math.max
import kotlin.math.min

/**
 * What is behind, which the number stands on: [done] stretches of the [of] there are, each left on the floor as the bar
 * it was pressed to. [fresh] is the last of them only now done: it comes off the foot of the number as that rises.
 * Where there are too many for a bar each, [each] of them make one, a set's. [bells] is what each was done with, for
 * work with more than one bell in it; else they are the stage's own.
 */
@Immutable
data class StagePile(
    val done: Int,
    val of: Int = done,
    val fresh: Boolean = false,
    val each: Int = 0,
    val bells: List<BellBody> = emptyList(),
) {
    /** What the bar that is the [last] of them was done with, or null for the stage's own bell. */
    internal fun bellAt(last: Int): BellBody? = bells.getOrNull(last)
}

/** The room a pile has: how high all of it may come, and its bars' [thickest], [thinnest] and the [gap] over each. */
internal class PileRoom(val high: Float, val thickest: Float, val thinnest: Float, val gap: Float)

/** A [StagePile]'s bars, measured once and then walked: it belongs to one stage, so a frame leaves nothing behind. */
internal class PileBars {
    private var pile: StagePile? = null
    private var pitch = 0f
    private var gap = 0f
    private var many = 0

    /** How high the number stands on them. */
    var height = 0f
        private set

    /** Lays [pile] out in [room], [come] of its last bar off the number by now. */
    fun measure(pile: StagePile?, room: PileRoom, come: Float) {
        this.pile = pile
        height = 0f
        if (pile == null || pile.done <= 0) return
        val all = max(pile.of, pile.done)
        pitch = min(room.thickest, room.high / all)
        // Thin ones lie closer: as many bars as can be told apart, for whoever counts them.
        gap = min(room.gap, pitch * CLOSEST)
        many = when {
            pitch - gap >= room.thinnest -> 1
            pile.each in 2..<all -> pile.each
            else -> MANY
        }
        height = (pile.done - 1 + come) * pitch
    }

    /** Each bar from the floor up: the [StagePile.bellAt] of its last, how high its foot is and how tall it stands. */
    inline fun walk(bar: (bell: BellBody?, foot: Float, tall: Float) -> Unit) {
        val laid = pile ?: return
        var from = 0
        for (i in 0..<laid.done) {
            val ends = i == laid.done - 1 || (i + 1) % many == 0 || laid.bellAt(i) != laid.bellAt(i + 1)
            if (!ends) continue
            val foot = from * pitch
            val tall = min((i + 1) * pitch, height) - foot - gap
            if (tall > 0f) bar(laid.bellAt(i), foot, tall)
            from = i + 1
        }
    }

    private companion object {
        /** How many make one bar where nothing says how many are a set. */
        const val MANY = 5

        /** The gap over a thin bar, as a share of the two together. */
        const val CLOSEST = 0.36f
    }
}
