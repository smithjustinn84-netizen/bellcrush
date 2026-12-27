package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb

/**
 * Every [Stuff]'s color from deepest shade to full light, worked out once: a pane is lit by one number, which
 * picks its color here, so shade can turn warmer or cooler as it deepens and nothing is mixed while drawing.
 */
@Suppress("detekt.MagicNumber") // The turnaround's own colors, and how far each shades and lights.
internal class Palette(private val dark: Boolean, iron: Color) {
    val colors = IntArray(Stuff.entries.size * STEPS)

    /** The same, as a [Raster] keeps them: red in the lowest byte. */
    val inks = IntArray(colors.size)

    /** How sharply each thing shines: iron does, and cloth and skin don't. */
    val gloss = FloatArray(Stuff.entries.size)
    private var weightNow = Color.Unspecified

    /** What outlines are drawn in, as a [Raster] keeps it. */
    val ink = asKept(INK.toArgb())

    init {
        // The turnaround's own colors. On a dark ground the darks are lifted, or the hair would be a hole in it.
        val lift = if (dark) 0.06f else 0f
        put(Stuff.Skin, Color(0xFF7B4A38), Color(0xFFDBA281), Color(0xFFFFD6B7))
        put(Stuff.Hair, lifted(0xFF38241A, lift / 2f), lifted(0xFF694833, lift / 2f), lifted(0xFF9A7050, lift / 2f))
        put(Stuff.Tank, Color(0xFF9C443D), Color(0xFFEC7560), Color(0xFFFC9A85))
        put(Stuff.Shorts, lifted(0xFF1F375A, lift), Color(0xFF38679D), Color(0xFF5086BC))
        put(Stuff.Panel, Color(0xFF1F5A6B), Color(0xFF3B9AAA), Color(0xFF66C0C8))
        put(Stuff.Shoe, Color(0xFF2C6B78), Color(0xFF4FB3B6), Color(0xFF8AD8D6))
        put(Stuff.Tongue, Color(0xFF35808B), Color(0xFF6CC4C4), Color(0xFFA6E4E0))
        put(Stuff.Accent, Color(0xFF8E423B), Color(0xFFDF7463), Color(0xFFF6A08C))
        put(Stuff.Heel, Color(0xFF2A4A66), Color(0xFF4A7BA6), Color(0xFF74A8CB))
        put(Stuff.Midsole, Color(0xFF8D96A0), Color(0xFFDDE2E6), Color.White)
        put(Stuff.Outsole, Color(0xFF8E3A30), Color(0xFFE0634F), Color(0xFFF58A73))
        put(Stuff.Brow, Color(0xFF33231B), Color(0xFF4A3529), Color(0xFF63493A))
        put(Stuff.Eye, Color(0xFF1E1412), Color(0xFF38251D), Color(0xFF4A332A))
        put(Stuff.White, Color(0xFFB9A79C), Color(0xFFEFE6DF), Color.White)
        put(Stuff.Lips, Color(0xFF8A4F40), Color(0xFFBC7A62), Color(0xFFD39479))
        put(Stuff.Strap, lifted(0xFF16202C, lift), lifted(0xFF2F4050, lift), lifted(0xFF51677A, lift))
        put(Stuff.Watch, Color(0xFF1C4A5C), Color(0xFF3F8AA2), Color(0xFF82C6D4))
        put(Stuff.Lining, lifted(0xFF17233A, lift), lifted(0xFF28406A, lift), lifted(0xFF3C5C8C, lift))
        put(Stuff.Iron, lifted(0xFF12171A, lift), lifted(0xFF3E484E, lift), lifted(0xFF94A2A9, lift), gloss = 0.20f)
        put(Stuff.Steel, Color(0xFF4A5258), Color(0xFFAEB7BC), Color.White, gloss = 0.30f)
        put(Stuff.Pad, lifted(0xFF14181A, lift), lifted(0xFF353D42, lift), lifted(0xFF6D7A80, lift))
        put(Stuff.Frame, Color(0xFF30373B), Color(0xFF6B757A), Color(0xFFB4BCBE))
        val mat = if (dark) MAT_DARK else MAT_LIGHT
        put(Stuff.Mat, lerp(mat, Color.Black, 0.5f), mat, lerp(mat, Color.White, 0.25f))
        weigh(iron)
    }

    /** Paints what is lifted, and any band, in [color]. */
    fun weigh(color: Color) {
        if (color == weightNow) return
        weightNow = color
        val opaque = color.copy(alpha = 1f)
        val shade = lerp(opaque, Color.Black, 0.62f)
        put(Stuff.Weight, shade, opaque, lerp(opaque, Color.White, 0.62f), gloss = 0.24f)
        put(Stuff.Band, shade, opaque, lerp(opaque, Color.White, 0.45f))
    }

    private fun put(stuff: Stuff, shade: Color, own: Color, light: Color, gloss: Float = 0f) {
        this.gloss[stuff.ordinal] = gloss
        val first = stuff.ordinal * STEPS
        for (step in 0..<STEPS) {
            val lit = step / (STEPS - 1f)
            val over = (lit - OWN_AT) / (1f - OWN_AT)
            val argb = (if (over < 0f) lerp(shade, own, lit / OWN_AT) else lerp(own, light, over)).toArgb()
            colors[first + step] = argb
            inks[first + step] = asKept(argb)
        }
    }

    companion object {
        const val STEPS = 256

        /** How lit a thing is when it shows its own color. */
        const val OWN_AT = 0.62f

        private const val BLUE = 0xFF
        private const val RED_AND_BLUE = 0x00FF00FF

        private fun asKept(argb: Int) = argb and RED_AND_BLUE.inv() or (argb and BLUE shl 16) or (argb ushr 16 and BLUE)

        private fun lifted(color: Long, by: Float) = lerp(Color(color), Color.White, by)

        /** Nearly black, and warm. */
        private val INK = Color(0xFF1C1218)
        private val MAT_DARK = Color(0xFF3F6480)
        private val MAT_LIGHT = Color(0xFF8FB0C6)
    }
}
