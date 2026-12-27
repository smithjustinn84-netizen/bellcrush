@file:Suppress("detekt.MagicNumber") // The choreography's own beats, in seconds and in widths of the stage.

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.runtime.Immutable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * What a stretch of time does to the number under the bell: [Down] and the bell presses it flat as the time runs out,
 * [Up] and it rises under the bell, asleep or only waiting ([Waiting]). [Dropped] is the end: what the work came to
 * grows out of the bar, and the bell comes down on it from over the top of the page; [Settled] is the same, and then,
 * with nothing left to do, it nods off there.
 *
 * With no clock running the number is what a set asks for, and the bell stands on it for as long as it takes, denting
 * it by what it weighs: [Standing] from the first, [Grown] up out of the bar, or [Swapped] for the bell that stood
 * there, which goes up as this one comes down. [Asleep] is the same with the day over: its eyes close and stay so.
 */
enum class Press { Down, Up, Waiting, Dropped, Settled, Standing, Grown, Swapped, Asleep }

/** Whether it is of work that is over: what it came to lies pressed, where what is still ahead stands. */
internal val Press.isOver: Boolean get() = this == Press.Dropped || this == Press.Settled || this == Press.Asleep

/**
 * One moment of the bell on the clock. Lengths are in widths of the stage: how tall the number stands ([height]), how
 * far the bell is over it ([lift]) or sunk in it ([sink]), how far the whole stage has jumped under a landing ([jolt]).
 * [shut] closes the number's windows, 1 a solid bar.
 */
@Immutable
data class Crush(
    val height: Float,
    val shut: Float,
    val lift: Float,
    val sink: Float,
    val jolt: Float,
    val pose: BellPose,
)

/**
 * The bell on the clock as a function of time and nothing else: the same second always looks the same, whether it was
 * played up to, skipped to or drawn on its own. [left] seconds are left of [of]; [top] is how tall the number stands
 * when it is tallest.
 *
 * Weight is said by how it moves, so every beat asks the [body]'s heft: a light one leaves the number high and
 * bounces as it lands, a heavy one hardly leaves it and stays where it falls, and a 40 and up only lifts one edge.
 * Each of the last three seconds, and the end, is a landing: on the second, as its beep sounds.
 *
 * [still] is the same with nothing thrown in the air and nothing that shakes, for reduced motion. [fresh] is a stretch
 * that comes straight after another: its number is still to come up out of the bar the last one left.
 */
@Suppress("detekt.LongParameterList") // Who, what, when, and in how much room.
fun crush(
    body: BellBody,
    press: Press,
    left: Float,
    of: Int,
    top: Float,
    still: Boolean = false,
    fresh: Boolean = false,
): Crush {
    val time = Beat(body, left.coerceIn(0f, of.toFloat()), of.coerceAtLeast(1), top, still)
    return when (press) {
        Press.Down -> time.down(fresh)
        Press.Up -> time.up(asleep = true)
        Press.Waiting -> time.up(asleep = false)
        Press.Dropped -> time.dropped(sleeps = false)
        Press.Settled -> time.dropped(sleeps = true)
        Press.Standing, Press.Grown, Press.Swapped -> time.standing(press)
        Press.Asleep -> time.sleeping()
    }
}

/** Whether no clock runs in it. */
internal val Press.stands: Boolean get() = this == Press.Standing || this == Press.Grown || this == Press.Swapped

/**
 * This moment with the bell in someone's hand, [raised] widths of the stage up off the number and [sway] to one side:
 * the number comes back up to its [top] as the weight goes off it, and the bell is wide awake, stretched by its own.
 */
internal fun Crush.heldBy(raised: Float, sway: Float, top: Float, body: BellBody): Crush {
    if (raised <= 0f) return this
    val off = eased(raised / FREE_OF_IT)
    return copy(
        height = mix(height, top, off),
        lift = lift + raised,
        sink = 0f,
        pose = pose.copy(
            lidLeft = pose.lidLeft * (1 - off),
            lidRight = pose.lidRight * (1 - off),
            slant = pose.slant * (1 - off),
            browLift = pose.browLift + 0.12f * off,
            squash = pose.squash + mix(0.03f, 0.05f, body.heft) * off,
            roll = pose.roll * (1 - off) + sway * mix(0.9f, 0.4f, body.heft),
            lookX = 0f,
            lookY = 0f,
        ),
    )
}

/** How far up the last of its weight comes off the number. */
private const val FREE_OF_IT = 0.06f

/** When a bell taken off has gone, in seconds: from then on it is the one that takes its place that is drawn. */
internal const val SWAP_LEAVES = Beat.SWAP_LEAVES

/** When the bell that takes its place is down. */
internal const val SWAP_LANDS = Beat.SWAP_LANDS

/** Whether a bell that only stands there is doing anything [gone] seconds in. */
private fun idlesAt(gone: Float): Boolean {
    val at = gone.mod(Beat.IDLES_EVERY)
    val glances = (gone / Beat.IDLES_EVERY).toInt() % 2 == 1 && at - Beat.GLANCES_AT in 0f..1.2f
    return gone < 1.6f || glances || at - Beat.BLINKS_AT in 0f..0.35f
}

/** The number to show with [left] seconds left: whole seconds alone under a minute, minutes and seconds over it. */
fun stageFigures(secondsLeft: Int): String = if (secondsLeft < MINUTE) {
    secondsLeft.toString()
} else {
    "${secondsLeft / MINUTE}:${(secondsLeft % MINUTE).toString().padStart(2, '0')}"
}

private const val MINUTE = 60

/** The flat bar a number is pressed to, and grows out of. */
internal const val BAR = 0.075f

/** How long the end takes, in seconds, and when in it the bell lands. */
internal const val DROP_SECONDS = 4
internal const val DROP_LANDS = 0.72f

/** The last seconds, each a landing. */
internal const val LANDINGS = 3

@Suppress("detekt.TooManyFunctions") // One beat of the clock, a small function for each thing that moves with it.
private class Beat(
    private val body: BellBody,
    private val left: Float,
    private val of: Int,
    private val top: Float,
    private val still: Boolean,
) {
    private val heft = body.heft

    /** The second on the clock, and how much of it is gone. */
    private val second = ceil(left).toInt().coerceIn(1, of)
    private val into = second - left

    /** Time since the stretch began. */
    private val gone = of - left

    /** How long a hop is in the air, and how high it goes. */
    private val air = mix(0.60f, 0.36f, heft)
    private val hop = mix(0.30f, 0.07f, heft)
    private val rests = body.temper.lids
    private val sunk = mix(0.045f, 0.12f, heft)

    fun down(comesUp: Boolean): Crush {
        val last = min(LANDINGS, of - 1)
        // Second by second, each a push that is quick at first and then holds.
        val push = 1 - (1 - (into / 0.42f).coerceIn(0f, 1f)).pow(4)
        val height = mix(pressed(second, last), pressed(second - 1, last), push)
        val landing = second <= last
        // In the air on the way to the landing that starts the next second, and that ends the last.
        val leaves = second - 1 <= last && second <= last + 1
        val flight = if (leaves && !still) ((into - (1 - air)) / air).coerceIn(0f, 1f) else 0f
        val struck = if (landing && !still) struck(into) else 0f
        val fresh = exp(-gone * 5f)
        val tired = gone / of
        val wide = if (second <= last + 1) 1f else 0f
        val lid = mix(rests + 0.12f * tired, 0f, wide) * eased(gone / 0.5f)
        // Straight from the last one: out of its bar, and pressed from there.
        val out = if (comesUp) spring(gone, quick = mix(17f, 11f, heft), damp = mix(9f, 12f, heft)) else 1f
        return Crush(
            height = mix(BAR, height, out),
            // The last of it closes as it goes flat: what the next one comes up out of is a bar.
            shut = max(if (comesUp) 1 - eased(gone / 0.2f) else 0f, if (second == 1) eased(push * 1.6f - 0.6f) else 0f),
            lift = lift(flight),
            sink = sunk * (1 + 0.5f * struck) * (if (flight > 0f && !tips) 0f else 1f),
            jolt = jolt(struck, into),
            pose = pose(
                lids = lid,
                slant = body.temper.slant * (1 - wide),
                lift = body.temper.brow + 0.10f * fresh + 0.12f * wide * flight - 0.05f * tired,
                squash = 1 - give(into) * struck - crouch(flight),
                roll = lean(flight),
                gone = (of - second).toFloat() / of,
            ),
        )
    }

    /** How tall the number showing [n] stands once it has been pressed: 0 is the bar at the end. */
    private fun pressed(n: Int, last: Int): Float = when {
        n <= 0 -> BAR * 1.35f
        n <= last -> min(0.17f + 0.075f * n, top)
        else -> mix(min(0.17f + 0.075f * (last + 1), top), top, (n - last).toFloat() / max(1, of - last))
    }

    fun up(asleep: Boolean): Crush {
        val first = min(0.42f, top)
        val risen = { n: Int -> mix(first, top, ((of - n).toFloat() / of).coerceIn(0f, 1f)) }
        // Out of the bar in one go, then up a little each second.
        val out = spring(gone, quick = mix(17f, 11f, heft), damp = mix(5f, 9f, heft))
        val kick = spring(into, quick = mix(22f, 14f, heft), damp = mix(9f, 12f, heft))
        val height = mix(BAR, mix(risen(second), risen(second - 1), kick), out)
        val waking = asleep && second <= LANDINGS && of > LANDINGS
        val flight = thrown()
        // The landing that ended the stretch before is felt at the start of this one.
        val struck = if (still) 0f else struck(gone) + if (second <= LANDINGS) 0.6f * struck(into - air) else 0f
        val shutting = if (asleep) eased((gone - 0.5f) / 1.1f) else 0f
        val open = if (waking) 1f else 0f
        val peek = if (asleep) peek() else 0f
        val lids = mix(mix(rests, 1f, shutting), 0f, open)
        return Crush(
            height = height,
            shut = 1 - eased(gone / 0.3f),
            lift = lift(flight) * 0.45f,
            sink = sunk * min(1f, out) * (1 + 0.5f * struck) * (if (flight > 0f && !tips) 0f else 1f),
            jolt = jolt(struck(gone), gone),
            pose = pose(
                lids = lids,
                slant = body.temper.slant * (1 - shutting) * (1 - open),
                lift = mix(body.temper.brow, -0.09f, shutting) + 0.14f * open,
                squash = 1 - give(gone) * struck,
                roll = 0.055f * shutting * (1 - open) + lean(flight) * 0.6f,
                gone = if (asleep) 0f else (of - second).toFloat() / of,
            ).peeking(peek),
        )
    }

    /** The number throws it as it comes up: each of the last beats starts with one, half as high as a hop. */
    private fun thrown(): Float {
        if (still || second > LANDINGS) return 0f
        val share = into / air
        return if (share < 1f) share.coerceAtLeast(0f) else 0f
    }

    /** One eye open a crack on whoever is resting, by [peek]. */
    private fun BellPose.peeking(peek: Float): BellPose =
        if (peek > 0f) copy(lidRight = mix(1f, 0.45f, peek), lookX = -peek, browTip = -0.05f * peek) else this

    /**
     * Up out of the bar goes the number, and throws the bell with it: once, as high as the page has room for and always
     * in sight, its eyes on what is growing under it; and down it comes on that. A light one comes up off it again, and
     * once more; a heavy one is simply there, and blinks late. If it [sleeps], its eyes close on that and it leans a
     * little, as it will be found.
     */
    fun dropped(sleeps: Boolean): Crush {
        val risen = spring(gone, quick = 11f, damp = 9f)
        val since = gone - DROP_LANDS
        val struck = if (still) 0f else struck(since)
        // What it presses the number down by, for good: the heavier the more.
        val dent = mix(0.05f, 0.24f, heft) * if (still) 1f else (1 - exp(-12f * max(0f, since)))
        val flown = if (still) 1f else (gone / DROP_LANDS).coerceIn(0f, 1f)
        val lift = when {
            still -> 0f
            since < 0f -> 4 * mix(0.30f, 0.20f, heft) * flown * (1 - flown)
            else -> bounce(since)
        }
        val aloft = sin(PI.toFloat() * flown)
        val settled = if (still) 1f else eased((since - 0.35f) / 0.4f)
        val blink = if (still) 0f else sin(PI.toFloat() * ((since - mix(0.7f, 1.15f, heft)) / 0.16f).coerceIn(0f, 1f))
        val shutting = if (sleeps) (if (still) 1f else eased((since - 1.3f) / 1.1f)) else 0f
        return Crush(
            height = mix(BAR, top, risen) * (1 - dent),
            shut = 1 - eased(gone / 0.3f),
            lift = lift,
            // No deeper than the number can still be read.
            sink = if (lift > 0f) 0f else min(sunk, top * 0.2f) * (1 + 0.5f * struck),
            jolt = jolt(struck, max(0f, since)),
            pose = pose(
                lids = max(mix(rests * settled, 1f, shutting), blink),
                slant = body.temper.slant * settled * (1 - shutting),
                lift = mix(mix(0.16f, body.temper.brow, settled), -0.09f, shutting),
                squash = 1 - give(max(0f, since)) * struck,
                roll = if (flown < 1f) -0.12f * (1 - heft) * aloft else 0.055f * shutting,
                gone = BellPose.QUARTER_GONE * (1 - shutting),
            ).copy(lookY = aloft),
        )
    }

    /** On what a set asks for. It looks about while it waits: a blink every few seconds, a glance now and then. */
    fun standing(press: Press): Crush {
        val swapped = press == Press.Swapped && !still
        val since = if (swapped) gone - SWAP_LANDS else gone
        val risen = if (press ==
            Press.Grown
        ) {
            spring(gone, quick = mix(17f, 11f, heft), damp = mix(5f, 9f, heft))
        } else {
            1f
        }
        val lift = if (swapped) swapping(since) else 0f
        val dented = if (swapped) 1 - exp(-14f * max(0f, since)) else 1f
        // Standing there from the first it has landed on nothing.
        val struck = if (still || press == Press.Standing) 0f else struck(since)
        val fresh = if (still || since < 0f) 0f else exp(-since * 4f)
        val glance = if (still) 0f else glanceAt(gone)
        return Crush(
            height = mix(BAR, top * (1 - mix(0.03f, 0.30f, heft) * dented), risen),
            shut = if (press == Press.Grown) 1 - eased(gone / 0.3f) else 0f,
            lift = lift,
            sink = if (lift > 0f) 0f else sunk * min(1f, risen) * (1 + 0.5f * struck),
            jolt = jolt(struck, max(0f, since)),
            pose = pose(
                lids = max(rests * (1 - 0.6f * fresh), if (still) 0f else blinkAt(gone)),
                slant = body.temper.slant,
                lift = body.temper.brow + 0.10f * fresh,
                squash = 1 - give(max(0f, since)) * struck,
                roll = 0f,
                gone = BellPose.QUARTER_GONE,
            ).copy(lookX = glance, lookY = abs(glance) * 0.6f, browTip = -0.05f * glance),
        )
    }

    /** On what the day came to: it nods off, leaning a little, and that is all it does. */
    fun sleeping(): Crush {
        val shutting = if (still) 1f else eased((gone - 0.4f) / 1.1f)
        return Crush(
            height = top * (1 - mix(0.03f, 0.24f, heft)),
            shut = 0f,
            lift = 0f,
            sink = min(sunk, top * 0.2f),
            jolt = 0f,
            pose = pose(
                lids = mix(rests, 1f, shutting),
                slant = body.temper.slant * (1 - shutting),
                lift = mix(body.temper.brow, -0.09f, shutting),
                squash = 1f,
                roll = 0.055f * shutting,
                gone = 0f,
            ),
        )
    }

    /** One bell for another: the first goes up as if snatched, the next comes down, landing at 0 of [since]. */
    private fun swapping(since: Float): Float {
        val coming = (1 + since / (SWAP_LANDS - SWAP_LEAVES)).coerceAtLeast(0f)
        return when {
            gone < SWAP_LEAVES -> FALLS_FROM * (gone / SWAP_LEAVES).pow(2)
            since < 0f -> FALLS_FROM * (1 - coming * coming)
            else -> bounce(since) * 0.5f
        }
    }

    /** One blink each [IDLES_EVERY] seconds, a heavy one slower about it. */
    private fun blinkAt(time: Float): Float {
        val at = (time.mod(IDLES_EVERY) - BLINKS_AT) / mix(0.14f, 0.30f, heft)
        return sin(PI.toFloat() * at.coerceIn(0f, 1f))
    }

    /** A look to one side, and the next time but one to the other. */
    private fun glanceAt(time: Float): Float {
        val turn = (time / IDLES_EVERY).toInt()
        if (turn % 2 == 0) return 0f
        val at = time.mod(IDLES_EVERY) - GLANCES_AT
        val side = if (turn % 4 == 1) 1f else -1f
        return side * eased(at / 0.18f) * (1 - eased((at - 0.9f) / 0.18f))
    }

    /** How high it is [since] it first came down: two hops for the lightest, one for a 16, none from a 24 up. */
    private fun bounce(since: Float): Float {
        val first = mix(0.24f, -0.12f, heft / 0.4f).coerceAtLeast(0f)
        val long = 0.42f * sqrt(first / 0.24f)
        val second = (first - 0.10f).coerceAtLeast(0f) * 0.5f
        val after = 0.42f * sqrt(second / 0.24f)
        return hop(since, long, first) + hop(since - long, after, second)
    }

    private fun hop(since: Float, long: Float, high: Float): Float {
        if (long <= 0f || since <= 0f || since >= long) return 0f
        val at = since / long
        return 4 * high * at * (1 - at)
    }

    /** Halfway through a rest long enough for it, one eye opens to see how it is going. */
    private fun peek(): Float {
        if (of < PEEK_FROM || still) return 0f
        val since = gone - of / 2f
        return eased(since / 0.25f) * (1 - eased((since - 1.3f) / 0.3f))
    }

    /** A 40 and up doesn't leave the number: it lifts one edge and lets go. */
    private val tips = body.temper == Temper.Still

    private fun lift(flight: Float): Float = if (tips) 0f else 4 * hop * flight * (1 - flight)

    private fun lean(flight: Float): Float =
        if (tips) -0.13f * sin(PI.toFloat() * flight) else -0.09f * (1 - heft) * sin(PI.toFloat() * flight)

    /** Drawn in before it jumps, stretched as it leaves. */
    private fun crouch(flight: Float): Float =
        if (flight <= 0f || flight >= 1f) 0f else -0.07f * (1 - heft) * sin(PI.toFloat() * flight)

    /** What is left of a landing [since] it: all of it at once, never a frame late. */
    private fun struck(since: Float): Float = if (since < 0f) 0f else exp(-since * mix(7f, 11f, heft))

    /** How far it gives as it lands: a light one rings, a heavy one is only pressed. */
    private fun give(since: Float): Float = mix(0.17f, 0.05f, heft) * cos(since * mix(30f, 18f, heft))

    private fun jolt(struck: Float, since: Float): Float =
        if (still) 0f else mix(0.006f, 0.03f, heft) * struck * struck * cos(since * 44f)

    @Suppress("detekt.LongParameterList") // A pose, both eyes alike.
    private fun pose(lids: Float, slant: Float, lift: Float, squash: Float, roll: Float, gone: Float) = BellPose(
        lidLeft = lids,
        lidRight = lids,
        slant = slant,
        browLift = lift,
        squash = squash,
        roll = roll,
        gone = gone,
    )

    /** From 0 to 1 as something sprung goes: past it once and back. */
    private fun spring(time: Float, quick: Float, damp: Float): Float = when {
        time <= 0f -> 0f
        still -> eased(time / 0.25f)
        else -> 1 - exp(-damp * time) * (cos(quick * time) + damp / quick * sin(quick * time))
    }

    companion object {
        /** When a bell taken off has gone out of the top, and when the one that takes its place is down. */
        const val SWAP_LEAVES = 0.10f
        const val SWAP_LANDS = 0.30f

        /** How often it does something while it waits, and when in that it glances and blinks. */
        const val IDLES_EVERY = 5.2f
        const val GLANCES_AT = 1.4f
        const val BLINKS_AT = 3.1f

        /** The shortest rest, in seconds, it looks up in. */
        const val PEEK_FROM = 14

        /** From how high another bell comes down, in widths of the stage: out of sight on any phone. */
        const val FALLS_FROM = 2.4f
    }
}

/** Whether anything moves [left] seconds from the end but the next second's number: else a frame is a frame wasted. */
internal fun livelyAt(press: Press, left: Float, of: Int): Boolean {
    if (press == Press.Dropped || press == Press.Settled) return left > 0f
    if (press == Press.Asleep) return of - left < 1.6f
    if (press.stands) return idlesAt(of - left)
    val second = ceil(left).toInt()
    val into = second - left
    val gone = of - left
    val settling = if (of <= SLOW_FROM) 0.75f else 0.1f
    val peeking = press == Press.Up && gone - of / 2f in 0f..1.7f
    return gone < 1.9f || into < settling || second <= LANDINGS + 1 || peeking
}

/** From this many seconds on each second's push is less than a pixel or two, and is made at once. */
private const val SLOW_FROM = 120

private fun mix(a: Float, b: Float, share: Float): Float = a + (b - a) * share
