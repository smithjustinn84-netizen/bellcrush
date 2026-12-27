package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.PhaseColors
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.StatusBarOver
import dev.justinsmith.bellcrush.ui.landingSpring
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil

/**
 * What a bell's stage is lit in: by day the bell's own paint, wall to wall, with black numbers; with the lights down,
 * night, and the numbers in its paint. A black bell has bone for its day. Nothing else on a stage has a colour, so a
 * colour is only ever which bell it is, and light and dark are what say work and rest.
 */
data class StageLight(val field: Field, val figures: Color, val shadow: Color, val dim: Float) {
    companion object {
        fun day(body: BellBody): StageLight {
            val wall = if (body.isIron) Bone else body.paint.body
            return StageLight(Field(wall), PhaseColors.ink, if (body.isIron) BoneShade else body.paint.inShade, 0f)
        }

        fun night(body: BellBody): StageLight =
            StageLight(Field(PhaseColors.ground), if (body.isIron) Bone else body.paint.body, NightShade, 1f)

        private val Bone = Color(0xFFE9E3D4)
        private val BoneShade = Color(0xFFC9BB9C)
        private val NightShade = Color(0xFF050506)
    }
}

/** How far the lights are down for [scene], from 0 to 1, as they go. */
@Composable
fun rememberNight(scene: StageScene): () -> Float {
    val night = animateFloatAsState(
        scene.light.dim,
        tween(Motion.STATE_MILLIS, easing = StandardEasing),
        label = "night",
    )
    return remember(night) { { night.value } }
}

/** Whether a stage has words beside it and not under it: the light on its wall falls off before it comes to them. */
internal val LocalWordsBeside = staticCompositionLocalOf { false }

/** A window on its side: the stages in [content] have the page's words at their end, on the same wall. */
@Composable
fun WordsBeside(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalWordsBeside provides true, content = content)

/** The wall behind a whole page with [body]'s stage on it, [night] of the way from its day to its night. */
fun Modifier.stageLight(body: BellBody, night: () -> Float): Modifier = drawBehind {
    drawRect(lerp(StageLight.day(body).field.fill, StageLight.night(body).field.fill, night()))
}

/**
 * What is on the stage: the [body], what the time does to the number ([press]), how long the stretch is, in seconds.
 * The number is the time left, or [figures], what the work came to.
 */
data class StageScene(
    val body: BellBody,
    val press: Press,
    val of: Int,
    val light: StageLight,
    val figures: String? = null,
    /** Two of them, side by side: a set done with a bell in each hand. */
    val pair: Boolean = false,
    /** How far the bell has gone through the number at one blow, 0 to 1 the floor: a set done. */
    val through: Float = 0f,
    /** How far up off the number a hand has it, and to which side, in widths of the stage. */
    val raised: Float = 0f,
    val sway: Float = 0f,
    /** All of it in sight, handle and all, for a stage it is to be picked up from. */
    val whole: Boolean = false,
    /** How tall the number is at the least where the bell is [whole], in widths of the stage: the rest is the bell. */
    val least: Float = LEAST_WHOLE,
    /** Drawn out to the walls however low the stage is: a picture, where the number is what is sent. */
    val fills: Boolean = false,
    /** What is behind, which the number stands on. */
    val pile: StagePile? = null,
)

/** What the number reads with [left] seconds to go. */
private fun StageScene.numberAt(left: Float): String =
    figures ?: stageFigures(ceil(left).toInt().coerceIn(1, of))

/**
 * The app's one great picture: a kettlebell standing on the time that is left. As work runs down it presses the number
 * flat; as rest runs, the number rises under it. [secondsLeft] is read where it is drawn. The number's feet are on
 * the stage's own foot, and the bell keeps its eyes under [head], what the system and the controls take at its top. The
 * wall behind it is the page's, lit by [stageLight] as [night] says.
 *
 * It stands still while not [running], looking at whoever stopped it. It says nothing: whoever lays it out gives the
 * time as words.
 */
@Composable
fun CrushStage(
    scene: StageScene,
    secondsLeft: () -> Float,
    running: Boolean,
    night: () -> Float,
    head: Dp,
    modifier: Modifier = Modifier,
) {
    val still = prefersReducedMotion()
    val painter = rememberBellPainter()
    val drawing = remember(painter) { StageDrawing(painter) }
    val time = rememberStageTime(scene, secondsLeft, running)
    val laid = rememberLaid(scene.pile)
    val fades = LocalWordsBeside.current
    val waiting by animateFloatAsState(if (running) 0f else 1f, tween(Motion.STATE_MILLIS), label = "waiting")
    Spacer(
        modifier.clearAndSetSemantics {}.drawBehind {
            with(drawing) {
                val high = head.toPx()
                drawStage(scene, time(), waiting, night(), size.height, high, still, fades = fades, laid = laid.value)
            }
        },
    )
}

/** How much of a [pile]'s last bar is laid, where one is added with the clock still running: it comes in under all. */
@Composable
private fun rememberLaid(pile: StagePile?): State<Float> {
    val done = pile?.done ?: 0
    val laid = remember { Animatable(1f) }
    var before by remember { mutableIntStateOf(done) }
    LaunchedEffect(done) {
        val more = done > before && pile?.fresh == false
        before = done
        if (!more) return@LaunchedEffect
        laid.snapTo(0f)
        laid.animateTo(1f, landingSpring())
    }
    return laid.asState()
}

/** The lights over the end of the work: up, as they were for its last, until the bell lands on what it came to. */
@Stable
class FinishLights internal constructor(internal val settled: MutableState<Boolean>) {
    private val dim = Animatable(if (settled.value) 1f else 0f)

    /** How far down they are, 0 to 1, read where it is drawn. */
    val night: () -> Float = { dim.value }

    internal suspend fun goDown() {
        dim.animateTo(1f, tween(Motion.STATE_MILLIS, easing = StandardEasing))
    }
}

/**
 * What is under the stage of a finish: it is the dark's too, so until the [lights] go down there is [body]'s day there
 * and nothing on it.
 */
fun Modifier.afterLights(body: BellBody, lights: FinishLights): Modifier = drawWithContent {
    val night = lights.night()
    if (night > 0f) drawContent()
    if (night < 1f) drawRect(StageLight.day(body).field.fill, alpha = 1 - night)
}

/** The page behind a finish, which shows where what is on it fades out: [body]'s day until the [lights] go down. */
fun Modifier.litUntilDark(body: BellBody, lights: FinishLights): Modifier = drawBehind {
    val night = lights.night()
    if (night < 1f) drawRect(StageLight.day(body).field.fill, alpha = 1 - night)
}

/** The [FinishLights] of a page; come back to, they are down. */
@Composable
fun rememberFinishLights(): FinishLights {
    val settled = rememberSaveable { mutableStateOf(false) }
    return remember { FinishLights(settled) }
}

/**
 * The end of the work, on the [body]'s own day: [figures], what it came to, grow out of the last bar of the [pile] it
 * left, throwing the bell up off it, and it comes down on them, once. [onLand] is the moment it hits. With [lights],
 * those go down on it then, and it nods off. The floor comes up to its place as the number grows, from as many pixels
 * [below] as the work left it. Come back to, it is as it settled.
 */
@Composable
fun DropStage(
    body: BellBody,
    figures: String,
    head: Dp,
    onLand: () -> Unit,
    modifier: Modifier = Modifier,
    pile: StagePile? = null,
    lights: FinishLights? = null,
    below: () -> Float = { 0f },
) {
    val still = prefersReducedMotion()
    val painter = rememberBellPainter()
    val drawing = remember(painter) { StageDrawing(painter) }
    val own = rememberSaveable { mutableStateOf(false) }
    var settled by lights?.settled ?: own
    val fades = LocalWordsBeside.current
    val left = remember { Animatable(if (settled) 0f else DROP_SECONDS.toFloat()) }
    val land by rememberUpdatedState(onLand)
    LaunchedEffect(Unit) {
        if (settled) return@LaunchedEffect
        val lands = DROP_SECONDS - DROP_LANDS
        // Seen as the work left it first: a page this full takes a frame or two to come up, and would eat the throw.
        repeat(FRAMES_HELD) { withFrameNanos {} }
        if (!still) left.animateTo(lands, tween((DROP_LANDS * MILLIS).toInt(), easing = LinearEasing))
        land()
        settled = true
        lights?.let { launch { it.goDown() } }
        if (still) left.snapTo(0f) else left.animateTo(0f, tween((lands * MILLIS).toInt(), easing = LinearEasing))
    }
    if (lights != null && !settled) StatusBarOver(StageLight.day(body).field)
    val scene = remember(body, figures, pile, lights) {
        val press = if (lights == null) Press.Dropped else Press.Settled
        StageScene(
            body,
            press,
            DROP_SECONDS,
            StageLight.day(body),
            figures,
            whole = true,
            pile = pile?.copy(fresh = true),
        )
    }
    Spacer(
        modifier.clearAndSetSemantics {}.drawBehind {
            val night = lights?.night?.invoke() ?: 0f
            val high = head.toPx()
            val gone = DROP_SECONDS - left.value
            val deep = below()
            translate(top = if (still) 0f else deep * (1 - eased(gone / (DROP_LANDS / 2)))) {
                with(drawing) {
                    drawStage(scene, left.value, 0f, night, size.height, high, still, fades = fades, below = deep)
                }
            }
        },
    )
}

/**
 * [secondsLeft], which the timer hands on ten times a second, as every frame sees it; and no frame at all while nothing
 * on the stage moves. In a test or a still, where no frames are given, it is [secondsLeft] itself.
 */
@Composable
private fun rememberStageTime(scene: StageScene, secondsLeft: () -> Float, running: Boolean): () -> Float {
    val shown = remember { mutableFloatStateOf(Float.NaN) }
    val source by rememberUpdatedState(secondsLeft)
    LaunchedEffect(scene.press, scene.of, scene.body, running) {
        shown.floatValue = Float.NaN
        if (!running) return@LaunchedEffect
        val clock = StageClock()
        while (true) {
            val left = withInfiniteAnimationFrameNanos { nanos -> clock.read(source(), nanos) }
            shown.floatValue = left
            if (!livelyAt(scene.press, left, scene.of)) {
                delay(untilNextSecond(left))
                clock.forget()
            }
        }
    }
    return remember { { shown.floatValue.let { if (it.isNaN()) source() else it } } }
}

/**
 * [left] seconds as a stage draws them while the page shows [shown]. The time that is left and the state it belongs to
 * reach a screen apart, so where an interval ends one of them can be a frame ahead: held to the second that is shown,
 * the number never flashes up at its full height as it is crushed.
 */
fun heldToSecond(left: Float, shown: Int): Float = when {
    left > shown + AHEAD -> shown - 1f
    left < shown - 1 - AHEAD -> shown.toFloat()
    else -> left
}.coerceAtLeast(0f)

private const val AHEAD = 0.5f

/** How tall a number is under a bell that is all in sight, in widths of the stage. */
private const val LEAST_WHOLE = 0.48f

/** The widest one figure of a number that stands is drawn, in its own heights, and in a picture. */
private const val WIDEST_FIGURE = 1.5f
private const val WIDEST_IN_A_PICTURE = 2f
private const val LEAST_ALONE = 0.5f

/** Of the stage's height: a digit on its own never leaves the bell on it less than half. */
private const val MOST_ALONE = 0.5f

/** How long there is to sleep with [left] seconds left: up again just before the next one, so no landing is late. */
internal fun untilNextSecond(left: Float): Long =
    ((left - (ceil(left) - 1) - WAKE_BEFORE_SECONDS) * MILLIS).toLong().coerceAtLeast(0)

private const val FRAMES_HELD = 2
private const val WAKE_BEFORE_SECONDS = 0.05f
private const val MILLIS = 1000

/** Time between two ticks of the timer: run on by the frames' own clock, and drawn back to the timer's at each. */
internal class StageClock {
    private var tick = Float.NaN
    private var tickAt = 0L
    private var shown = Float.NaN
    private var shownAt = 0L

    fun forget() {
        shown = Float.NaN
    }

    fun read(left: Float, nanos: Long): Float {
        if (left != tick) {
            tick = left
            tickAt = nanos
        }
        val now = (tick - (nanos - tickAt) / NANOS).coerceAtLeast(0f)
        val run = shown - (nanos - shownAt) / NANOS
        shown = if (shown.isNaN() || abs(now - run) > FAR_OFF) now else run + (now - run) * DRAWN_BACK
        shownAt = nanos
        return shown.coerceAtLeast(0f)
    }

    private companion object {
        const val NANOS = 1e9f

        /** Further off than this is a skip or time added, not a tick come late. */
        const val FAR_OFF = 0.35f
        const val DRAWN_BACK = 0.12f
    }
}

/**
 * Draws the stage with one set of figures and one painter, so that a frame leaves nothing behind. What it throws on the
 * wall may run on past its right side for as far as [drawStage]'s `beside`, or be gone by then, where it `fades`. The
 * floor of the work a finish follows was as much as `below` its own.
 */
internal class StageDrawing(private val painter: BellPainter) {
    private val figures = Figures()

    // The stage as it was last measured ([measure]): how wide it is, a hand and the ball by it, what the number stands
    // on, up from the floor, and how tall it is at its tallest, in widths.
    private var width = 0f
    private var hand = 0f
    private var unit = 0f
    private val pile = PileBars()
    private var top = 0f

    @Suppress("detekt.LongParameterList") // What is on it, when, and the room there is.
    fun DrawScope.drawStage(
        scene: StageScene,
        left: Float,
        waiting: Float,
        night: Float,
        floor: Float,
        head: Float,
        still: Boolean,
        beside: Float = 0f,
        fades: Boolean = false,
        laid: Float = 1f,
        below: Float = 0f,
    ) {
        val body = scene.body
        measure(scene, size.width, floor - head, density, laid * come(scene, left, still))
        if (!still) fling(scene, left, size.width, floor - head + below)
        val aside = (size.width - width) / 2
        val number = scene.numberAt(left)
        val crush = crush(body, scene.press, left, scene.of, top, still, fresh = scene.pile?.fresh == true)
            .heldBy(scene.raised, scene.sway, top, body)
        val pose = held(crush.pose, body, waiting)
        val day = StageLight.day(body)
        val dark = StageLight.night(body)
        val sky = lerp(day.field.fill, dark.field.fill, night)
        val ink = lerp(day.figures, dark.figures, night)
        val ground = floor - pile.height
        val tall = (crush.height + (BAR - crush.height) * scene.through) * width
        val lift = crush.lift * width * (1 - waiting)
        val sink = if (lift > 0f) 0f else crush.sink * width
        val feet = if (scene.pair) unit * TWO_APART else 0f
        val load = Load(width / 2, unit * FOOTPRINT + feet, sink).takeIf { lift <= 0f }
        val margin = margin(scene, number)
        translate(aside, crush.jolt * width) {
            val shut = maxOf(crush.shut, scene.through)
            val path = figures.path(number, margin, ground, width - margin * 2, tall, shut, load)
            val middle = Offset(width / 2, ground - tall + sink - lift)
            val bells = feet(middle, feet)
            val thrown = lerp(day.shadow, dark.shadow, night)
            clipRect(bottom = floor, top = -size.height, left = -aside, right = width + aside + beside) {
                withTransform({ transform(BellPainter.leaning(floor)) }) {
                    drawPath(path, thrown)
                    drawPile(floor) { thrown }
                    bells.forEach { foot -> with(painter) { drawSilhouette(body, pose, foot, hand, thrown) } }
                }
            }
            if (fades) fallOff(sky, aside, floor)
            drawPile(floor) { bell -> bell?.let { lerp(day.figures, StageLight.night(it).figures, night) } ?: ink }
            drawPath(path, ink)
            bells.forEach { foot ->
                with(painter) {
                    if (lift <= 0f) clipPath(path) { drawContact(foot, unit) }
                    drawBell(body, pose, foot, hand, sky, night)
                }
            }
        }
    }

    /**
     * What [scene] is drawn to on a stage [across], with [high] from its floor to what is at its top and [come] of the
     * last bar of its pile off the number.
     */
    private fun measure(scene: StageScene, across: Float, high: Float, density: Float, come: Float) {
        val body = scene.body
        val over = scene.press.isOver
        width = if (scene.fills) across else minOf(across, high * if (scene.whole) WIDEST_WHOLE else WIDEST)
        val most = width * if (scene.pair) HAND_OF_TWO else HAND
        // A digit on its own has to be read for what it is with a bell on it, so it is taller.
        val least = when {
            over -> DONE_TOP
            !scene.whole -> LEAST_TOP
            scene.figures?.length == 1 -> maxOf(scene.least, LEAST_ALONE).coerceAtMost(high / width * MOST_ALONE)
            else -> scene.least
        }
        // As tall as leaves its eyes under what is at the top, and no taller than the figures are good for.
        val eyes = most * body.girth * EYES_AT_BALLS + most * EYES_AT_HANDS
        val spare = if (scene.whole) high * PILE_WHOLE else (high - eyes) * PILE_MOST
        val thickest = width * if (over) THICKEST_OVER else THICKEST
        pile.measure(scene.pile, PileRoom(spare, thickest, THINNEST * density, BETWEEN * density), come)
        val room = high - pile.height
        // A window on its side has less height than a bell this wide wants: it gives way, or it would lose its handle.
        val short = !scene.whole && across > high * WIDEST
        hand = when {
            scene.whole -> minOf(most, (room - minOf(width * least, room * MOST_WHOLE)) / body.standing)
            short -> minOf(most, handInSight(body, width, room))
            else -> most
        }
        unit = hand * body.girth
        val wide = (scene.figures ?: stageFigures(scene.of)).sumOf { Figures.advance(it).toDouble() }.toFloat()
        val tallest = if (over) DONE_TOP else SLIMMEST / wide
        val under = when {
            scene.whole -> hand * body.standing
            short -> hand * body.standing * IN_SIGHT
            else -> eyes
        }
        top = ((room - under) / width).coerceIn(minOf(least, tallest), tallest)
    }

    /** A hand of the bell whose handle shows on a stage [width] wide, in the [room] over a number at its least. */
    private fun handInSight(body: BellBody, width: Float, room: Float): Float =
        (room - width * LEAST_TOP) / (body.standing * IN_SIGHT)

    /**
     * Off the last bar goes the bell the work was done with, as big as it was then, on a stage [across] and [high], and
     * lands as it is to stay.
     */
    private fun fling(scene: StageScene, left: Float, across: Float, high: Float) {
        val toGo = 1 - (scene.of - left) / DROP_LANDS
        if (!scene.press.isOver || toGo <= 0f) return
        val wide = minOf(across, high * WIDEST)
        val most = wide * HAND
        val then = if (wide < across) minOf(most, handInSight(scene.body, wide, high - pile.height)) else most
        hand += (then - hand) * eased(toGo)
        unit = hand * scene.body.girth
    }

    /** Where the foot of each bell is, [apart] either side of the [middle], or on it. */
    private fun feet(middle: Offset, apart: Float): Array<Offset> =
        if (apart == 0f) arrayOf(middle) else arrayOf(middle - Offset(apart, 0f), middle + Offset(apart, 0f))

    /** Either side of [number]. A figure on its own is not drawn out to the walls: it would be a shape. */
    private fun margin(scene: StageScene, number: String): Float {
        if (scene.figures == null || scene.through > 0f) return width * MARGIN
        val own = top * (if (scene.fills) WIDEST_IN_A_PICTURE else WIDEST_FIGURE) * number.length
        return width * maxOf(MARGIN, (1 - own) / 2)
    }

    /** How much of the last bar has come off the number that was pressed to it. */
    private fun come(scene: StageScene, left: Float, still: Boolean): Float =
        if (scene.pile?.fresh != true || still) 1f else eased((scene.of - left) / COMES_OFF)

    /** The pile on the floor, each bar in the colour [ink] has for what it was done with, null the stage's own bell. */
    private inline fun DrawScope.drawPile(floor: Float, ink: (BellBody?) -> Color) = pile.walk { bell, foot, tall ->
        val side = width * MARGIN
        val corner = CornerRadius(minOf(tall / 2, width * ROUND))
        drawRoundRect(ink(bell), Offset(side, floor - foot - tall), Size(width - side * 2, tall), corner)
    }

    /** The light on the wall goes, from the middle of the stage to its end, before it comes to the words beside it. */
    private fun DrawScope.fallOff(sky: Color, aside: Float, floor: Float) {
        val shade = Brush.horizontalGradient(
            listOf(sky.copy(alpha = 0f), sky),
            startX = size.width * FALLS_OFF - aside,
            endX = size.width - aside,
        )
        drawRect(shade, Offset(-aside, -size.height), Size(size.width, size.height + floor))
    }

    /** Stopped, it tips its head and looks at who stopped it. */
    private fun held(pose: BellPose, body: BellBody, waiting: Float): BellPose = if (waiting == 0f) {
        pose
    } else {
        val awake = body.temper.lids * HELD_LIDS
        pose.copy(
            lidLeft = pose.lidLeft + (awake - pose.lidLeft) * waiting,
            lidRight = pose.lidRight + (awake - pose.lidRight) * waiting,
            roll = pose.roll + (HELD_ROLL * (1 - body.heft) - pose.roll) * waiting,
            browTip = HELD_TIP * waiting,
            squash = pose.squash + (1 - pose.squash) * waiting,
            lookY = waiting,
        )
    }

    private companion object {
        /** A hand, in widths of the stage: the same for every bell, so a heavier one looms. */
        const val HAND = 0.33f
        const val MARGIN = 0.03f

        /** Where across the stage the light on the wall begins to go, with words beside it. */
        const val FALLS_OFF = 0.6f

        /** A hand where two stand together, and how far each is from the middle, in balls. */
        const val HAND_OF_TWO = 0.245f
        const val TWO_APART = 1.04f

        /** The widest a stage is for its height: past it the bell would have no room to come down from. */
        const val WIDEST = 1.05f

        /** How much of a bell is under what is at the top of a stage as short as that: all but its handle's top. */
        const val IN_SIGHT = 0.84f

        /** And with all of the bell in sight, which gives way to the number instead. */
        const val WIDEST_WHOLE = 1.7f

        /** How far over its foot its eyes are, in balls and in hands, with an eye's own height. */
        const val EYES_AT_BALLS = 1.26f
        const val EYES_AT_HANDS = 0.14f
        const val FOOTPRINT = 0.80f

        /** The tallest a figure stands, in its own widths, and the least a number is given to fall from. */
        const val SLIMMEST = 3.4f
        const val LEAST_TOP = 0.42f

        /** How tall what the work came to stands: it is over, so it is pressed. */
        const val DONE_TOP = 0.30f

        /** How much of the room under the bell the pile may take, and how much where it is what there is to see. */
        const val PILE_MOST = 0.32f
        const val PILE_WHOLE = 0.22f

        /** A number never takes more than this of a stage that has its bell whole, or a low one would lose it. */
        const val MOST_WHOLE = 0.52f

        /** A bar at its thickest, in widths of the stage; its thinnest, and what is between two, in dp. */
        const val THICKEST = 0.032f
        const val THICKEST_OVER = 0.05f
        const val THINNEST = 2f
        const val BETWEEN = 2f
        const val ROUND = 0.02f

        /** How long a bar takes to come off the number, in seconds. */
        const val COMES_OFF = 0.28f

        const val HELD_LIDS = 0.6f
        const val HELD_ROLL = 0.10f
        const val HELD_TIP = 0.10f
    }
}
