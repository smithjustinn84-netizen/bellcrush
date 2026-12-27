package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import dev.justinsmith.bellcrush.ui.BellPaint
import kotlin.math.pow

/**
 * A kettlebell as something with a body: how big round it is for a hand, how heavy it moves, what it is painted. A
 * hand never changes, so every bell has the same handle and it is the ball under it that grows: an 8 is nearly all
 * handle and a 48 a boulder with a small crown. The eyes go with the handle, so the heavier a bell the smaller they are
 * on it.
 */
@Immutable
data class BellBody(val kilograms: Double) {
    val paint: BellPaint = BellPaint.of(kilograms)

    /** The ball's radius in hands. */
    val girth: Float = (GIRTH_OF_AN_EIGHT * (kilograms.coerceIn(LIGHTEST, HEAVIEST) / EIGHT).pow(GROWTH)).toFloat()

    /** How heavy it moves: 0 for an 8, which bounces, to 1 for a 48, which doesn't leave the floor. */
    val heft: Float = ((kilograms - EIGHT) / (FORTY_EIGHT - EIGHT)).toFloat().coerceIn(0f, 1f)

    val temper: Temper = Temper.entries.last { kilograms >= it.from }

    private companion object {
        const val EIGHT = 8.0
        const val FORTY_EIGHT = 48.0
        const val LIGHTEST = 4.0
        const val HEAVIEST = 60.0
        const val GIRTH_OF_AN_EIGHT = 0.62
        const val GROWTH = 0.46
    }
}

/**
 * How a bell of some weight, [from] so many kilograms, carries itself: how far its eyes are shut when it is wide awake
 * ([lids]), how they [slant], and where its handle sits, which is its brow ([brow]).
 */
@Suppress("detekt.MagicNumber") // Each is these four numbers.
enum class Temper(val from: Double, val lids: Float, val slant: Float, val brow: Float) {
    /** Up to a 12: it has been awake for ages. */
    Eager(0.0, 0.0f, 0f, 0.07f),

    /** A 16 or a 20: it has seen this before. */
    Dry(14.0, 0.16f, 0f, 0f),

    /** A 24 or a 28: it keeps count. */
    Steady(22.0, 0.22f, 0.08f, -0.02f),

    /** A 32 or a 36: it wants your feet set first. */
    Stern(30.0, 0.30f, 0.34f, -0.05f),

    /** A 40 and up: it is in no hurry. */
    Still(39.0, 0.40f, 0.06f, -0.08f),
}

/** The side of a painted bell the light doesn't reach: a deeper hue of the same paint, never a dirtier one. */
internal val BellPaint.inShade: Color get() = shades[body] ?: BellPaint.Iron.body.let { Color(IRON_SHADE) }

private const val IRON_SHADE = 0xFF08080A
private val shades = mapOf(
    BellPaint.of(4.0).body to Color(0xFF46545E),
    BellPaint.of(6.0).body to Color(0xFF6B3410),
    BellPaint.of(8.0).body to Color(0xFFC2336F),
    BellPaint.of(12.0).body to Color(0xFF123A93),
    BellPaint.of(16.0).body to Color(0xFFD87400),
    BellPaint.of(20.0).body to Color(0xFF3F1D80),
    BellPaint.of(24.0).body to Color(0xFF0B5B3A),
    BellPaint.of(28.0).body to Color(0xFFB52F07),
    BellPaint.of(32.0).body to Color(0xFF850A2A),
    BellPaint.of(36.0).body to Color(0xFF4F565E),
    BellPaint.of(40.0).body to Color(0xFFB7A98C),
    BellPaint.of(44.0).body to Color(0xFF6E777E),
)

/**
 * How a bell holds itself, in the few things a bell can do: turn ([yaw], [pitch], [roll]), give ([squash]), lift, tip
 * and nod the handle that is its brow, shut its eyes ([lidLeft], [lidRight], 0 open to 1 shut), slant them and look
 * about. Its eyes are clocks: the slice gone from both, [gone] of a turn from [from] on, is time gone by.
 */
@Immutable
data class BellPose(
    val yaw: Float = 0f,
    val pitch: Float = 0f,
    val roll: Float = 0f,
    val squash: Float = 1f,
    val browLift: Float = 0f,
    val browTip: Float = 0f,
    val browNod: Float = 0f,
    val lidLeft: Float = 0f,
    val lidRight: Float = 0f,
    val slant: Float = 0f,
    val lookX: Float = 0f,
    val lookY: Float = 0f,
    val from: Float = 0f,
    val gone: Float = QUARTER_GONE,
) {
    companion object {
        /** The app's mark: a quarter of the time gone. */
        const val QUARTER_GONE = 0.25f

        /** [body] wide awake and still. */
        fun awake(body: BellBody): BellPose = BellPose(
            lidLeft = body.temper.lids,
            lidRight = body.temper.lids,
            slant = body.temper.slant,
            browLift = body.temper.brow,
        )
    }
}
