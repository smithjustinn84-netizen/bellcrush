package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.ui.Opacity
import dev.justinsmith.bellcrush.ui.PhaseColors

/** What a day of [BellDays] has on it. */
enum class DayStands { Done, Today, Planned, Missed, Bare }

/**
 * One day of [BellDays]: the bell of the work on it, null where it had none (a sport's); [share] of the most time any
 * day took.
 */
@Immutable
data class BellDay(val body: BellBody?, val mark: DayStands, val share: Float = 0f)

/**
 * Days side by side, each a bar as tall as its time with the bell it was done with asleep on top, all to one scale: a
 * heavy day looks heavy. Today's still to do is awake, on the floor; a planned one only marked on the wall; a missed
 * one struck off. The bars are [ink], or with none in their bell's own paint, for a wall that is dark. The day at
 * [landing] comes down into its place. A stretch with nothing on it takes no room, unless it is one of several, all of
 * them to the scale of the [widest] bell on any. Drawn, not read: what lies over it says each day.
 */
@Composable
fun BellDays(
    days: List<BellDay>,
    modifier: Modifier = Modifier,
    ink: Color? = null,
    landing: Int? = null,
    widest: BellBody? = null,
) {
    if (widest == null && days.all { it.mark == DayStands.Bare }) return
    val painter = rememberBellPainter()
    val still = prefersReducedMotion()
    val gone = remember { Animatable(RACK_SECONDS) }
    LaunchedEffect(landing) {
        if (landing == null || still) return@LaunchedEffect
        gone.snapTo(0f)
        gone.animateTo(RACK_SECONDS, tween((RACK_SECONDS * MILLIS).toInt(), easing = LinearEasing))
    }
    val wall = ink ?: PhaseColors.onGround
    Spacer(
        modifier.clearAndSetSemantics {}.drawBehind {
            if (days.isEmpty()) return@drawBehind
            val column = size.width / days.size
            val bodies = widest?.let(::listOf) ?: days.mapNotNull { it.body }
            val hand = if (bodies.isEmpty()) {
                0f
            } else {
                minOf(column / bodies.maxOf { it.breadth }, size.height * BELL_SHARE / bodies.maxOf { it.standing })
            }
            val tallest = size.height - hand * (bodies.maxOfOrNull { it.standing } ?: 0f)
            days.forEachIndexed { i, day ->
                val middle = column * (i + HALF)
                val tall = if (day.mark == DayStands.Done) tallest * (LOW + (1 - LOW) * day.share) else 0f
                val bar = if (ink != null || day.body == null) wall else StageLight.night(day.body).figures
                drawDay(day, middle, column, tall, bar, wall)
                val fall = if (i == landing) dropIn(gone.value) else Fall(0f, 1f)
                drawOn(painter, day, i, Offset(middle, size.height - tall), hand, wall, fall)
            }
        },
    )
}

/** The bell of [day], the [index]th, with its foot at [foot]: marked, awake, or asleep once it is done [fall]ing. */
@Suppress("detekt.LongParameterList") // Which, where and how.
private fun DrawScope.drawOn(
    painter: BellPainter,
    day: BellDay,
    index: Int,
    foot: Offset,
    hand: Float,
    wall: Color,
    fall: Fall,
) {
    val body = day.body ?: return
    with(painter) {
        when (day.mark) {
            DayStands.Planned -> drawSilhouette(body, BellPose(), foot, hand, wall.copy(alpha = Opacity.UPCOMING))
            DayStands.Today -> drawBell(body, BellPose.awake(body), foot, hand, Color.Transparent)
            DayStands.Done -> drawFalling(body, index, foot, hand, fall)
            DayStands.Missed, DayStands.Bare -> Unit
        }
    }
}

/** What a day's bell stands on: its time, a stroke through where it should have been, or bare floor. */
private fun DrawScope.drawDay(day: BellDay, middle: Float, column: Float, tall: Float, bar: Color, wall: Color) {
    val wide = column * BAR_WIDE
    when (day.mark) {
        DayStands.Done -> drawRoundRect(
            if (day.body == null) wall.copy(alpha = Opacity.UPCOMING) else bar,
            Offset(middle - wide / 2, size.height - tall),
            Size(wide, tall),
            CornerRadius(minOf(tall / 2, wide * BAR_ROUND)),
        )

        DayStands.Missed -> {
            val half = column * SLASH
            val y = size.height - half * 2
            drawLine(
                wall.copy(alpha = Opacity.UPCOMING),
                Offset(middle - half, y + half),
                Offset(middle + half, y - half),
                strokeWidth = column * STROKE,
                cap = StrokeCap.Round,
            )
        }

        else -> Unit
    }
}

private const val HALF = 0.5f
private const val MILLIS = 1000

/** How much of the room the tallest bell takes, and the least of the rest a day done stands on. */
private const val BELL_SHARE = 0.66f
private const val LOW = 0.16f
private const val BAR_WIDE = 0.86f
private const val BAR_ROUND = 0.16f
private const val SLASH = 0.14f
private const val STROKE = 0.07f
