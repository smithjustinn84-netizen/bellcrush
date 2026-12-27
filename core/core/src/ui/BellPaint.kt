package dev.justinsmith.bellcrush.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

/**
 * What a competition kettlebell of some weight is painted, and the colour of the number on its belly. Every
 * competition bell is the same size, so on a rack the colour is what says the weight, and it is what says it here.
 */
@Immutable
data class BellPaint(val body: Color, val number: Color = Color.White) {
    /** A field of the bell's own colour: what its poster stands on. */
    val field: Field = Field(body)

    companion object {
        /** Cast iron: a size between two of the colours, or no weight at all. */
        val Iron = BellPaint(Color(0xFF2B2E31))

        private val paints = mapOf(
            4.0 to BellPaint(Color(0xFF7E8B93)),
            6.0 to BellPaint(Color(0xFFA8622B)),
            8.0 to BellPaint(Color(0xFFF28FB0), PhaseColors.ink),
            12.0 to BellPaint(Color(0xFF2F6FD6)),
            16.0 to BellPaint(Color(0xFFF5B21A), PhaseColors.ink),
            20.0 to BellPaint(Color(0xFF7A4FC0)),
            24.0 to BellPaint(Color(0xFF2E9B57), PhaseColors.ink),
            28.0 to BellPaint(Color(0xFFF0701E), PhaseColors.ink),
            32.0 to BellPaint(Color(0xFFD2263A)),
            36.0 to BellPaint(Color(0xFF8E9399), PhaseColors.ink),
            40.0 to BellPaint(Color(0xFFE9E3D4), PhaseColors.ink),
            44.0 to BellPaint(Color(0xFFB4BAC0), PhaseColors.ink),
            48.0 to Iron,
        )

        /** The sizes competition bells come in, in kilograms, the lightest first. */
        val sizes: List<Double> get() = paints.keys.sorted()

        /** The paint of a bell of [kilograms], or [Iron] for a size competition bells don't come in. */
        fun of(kilograms: Double): BellPaint =
            paints.entries.firstOrNull { abs(it.key - kilograms) <= TOLERANCE_KG }?.value ?: Iron

        /** A 35 lb bell is 15.9 kg and a 70 lb one 31.8: the pound's sizes wear the kilogram's colours. */
        private const val TOLERANCE_KG = 0.6
    }
}
