package dev.justinsmith.bellcrush.welcome

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.CrushStage
import dev.justinsmith.bellcrush.ui.bell.DropStage
import dev.justinsmith.bellcrush.ui.bell.GripStage
import dev.justinsmith.bellcrush.ui.bell.Press
import dev.justinsmith.bellcrush.ui.bell.SetOnStage
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.StageScene
import dev.justinsmith.bellcrush.ui.field

// What the welcome's pages stand on: the app itself, at work. Pictures of what the words say, so unspoken.

/** The bell that shows each page round, 0 to [WELCOME_TABS]: another size, and so another colour, for each. */
internal fun welcomeBell(page: Int): BellBody = when (page) {
    TODAY_PAGE -> BellBody(TODAY_KG)
    TRAIN_PAGE -> BellBody(TRAIN_KG)
    LOG_PAGE -> BellBody(LOG_KG)
    else -> BellBody(OPENING_KG)
}

/** Whether [page]'s lights are down: Train's, for the half of an interval that is rest. */
internal fun welcomeNight(page: Int): Boolean = page == TRAIN_PAGE

/** The field [page]'s words are on. */
internal fun welcomeField(page: Int): Field =
    welcomeBell(page).let { if (welcomeNight(page)) StageLight.night(it) else StageLight.day(it) }.field

/**
 * [page]'s stage: the clock being pressed flat; a day's minutes with the bell on them, which can be lifted off to go
 * [onNext]; rest pushing the bell back up; and a week's days, landed on.
 */
@Composable
internal fun WelcomeStage(page: Int, head: Dp, onNext: () -> Unit, modifier: Modifier = Modifier) {
    val body = remember(page) { welcomeBell(page) }
    when (page) {
        TODAY_PAGE -> GripStage(
            SetOnStage(page, body, TODAY_MINUTES),
            asleep = false,
            head,
            modifier,
            onLift = onNext,
        )

        TRAIN_PAGE -> RunningStage(body, Press.Up, REST_SECONDS, REST_SHOWN, head, modifier)

        LOG_PAGE -> DropStage(body, WEEK_DAYS, head, onLand = {}, modifier)

        else -> RunningStage(body, Press.Down, WORK_SECONDS, WORK_SHOWN, head, modifier)
    }
}

/** An interval of [of] seconds on its own, over and over, from [shown] left the first time: no timer is running. */
@Composable
private fun RunningStage(
    body: BellBody,
    press: Press,
    of: Int,
    shown: Float,
    head: Dp,
    modifier: Modifier = Modifier,
) {
    val left = remember { mutableFloatStateOf(shown) }
    val still = prefersReducedMotion()
    val scene = remember(body, press, of) {
        StageScene(body, press, of, if (press == Press.Up) StageLight.night(body) else StageLight.day(body))
    }
    LaunchedEffect(still) {
        if (still) return@LaunchedEffect
        var last = withInfiniteAnimationFrameNanos { it }
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                val next = left.floatValue - (now - last) / NANOS
                left.floatValue = if (next > 0f) next else of.toFloat()
                last = now
            }
        }
    }
    CrushStage(
        scene,
        secondsLeft = { left.floatValue },
        running = !still,
        night = { scene.light.dim },
        head = head,
        modifier = modifier,
    )
}

internal const val TODAY_PAGE = 1
internal const val TRAIN_PAGE = 2
internal const val LOG_PAGE = 3

private const val OPENING_KG = 16.0
private const val TODAY_KG = 24.0
private const val TRAIN_KG = 32.0
private const val LOG_KG = 12.0

private const val TODAY_MINUTES = "20"
private const val WEEK_DAYS = "4"
private const val WORK_SECONDS = 20
private const val WORK_SHOWN = 14.5f
private const val REST_SECONDS = 15
private const val REST_SHOWN = 9.5f
private const val NANOS = 1e9f
