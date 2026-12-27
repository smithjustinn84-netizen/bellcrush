package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.field

/**
 * The bell that speaks for the app, wherever no other is being lifted: the one its user would reach for first of those
 * they own. The app takes its colour from it, so a colour is only ever which bell this is. The app's root provides it;
 * a page on its own (a preview, a test) has a 16.
 */
val LocalCoach = compositionLocalOf { BellBody(A_FIRST_BELL) }

private const val A_FIRST_BELL = 16.0

/** A bell's paint for a number or a mark on the page, whichever theme it is in. */
val BellBody.markInk: Color
    @Composable @ReadOnlyComposable
    get() = StageLight.night(this).figures

/** What the clock stands on, in the coach's paint: [day] while there is work, [night] while there is none. */
object CoachLight {
    val day: Field
        @Composable @ReadOnlyComposable
        get() = StageLight.day(LocalCoach.current).field

    val night: Field
        @Composable @ReadOnlyComposable
        get() = StageLight.night(LocalCoach.current).field

    /** The coach's paint, for a number or a mark on [night]. */
    val paint: Color
        @Composable @ReadOnlyComposable
        get() = StageLight.night(LocalCoach.current).figures
}
