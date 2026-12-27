package dev.justinsmith.bellcrush.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.justinsmith.bellcrush.platform.SystemBarIcons
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.PhaseColors
import dev.justinsmith.bellcrush.ui.bell.OpeningStage
import dev.justinsmith.bellcrush.ui.resources.Res
import dev.justinsmith.bellcrush.ui.resources.app_name
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource

/**
 * [content] with the intro over it, played once per launch. Saveable, so turning the phone doesn't
 * play it again. [content] is told whether the intro still covers it, so its system bar icons can
 * suit the intro, which is dark whatever the theme below.
 */
@Composable
fun WithIntro(
    ready: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (introPlaying: Boolean) -> Unit,
) {
    var played by rememberSaveable { mutableStateOf(false) }
    Box(modifier.fillMaxSize()) {
        content(!played)
        if (!played) Splash(ready = ready, onFinish = { played = true })
    }
}

/**
 * The intro over the app's first frames, core's [OpeningStage] on the workout's dark ground. It opens on the launch
 * screen to the pixel, the bell alone, so the hand-off is seamless. Then the app's name shoots up under the bell and
 * is pressed flat as it comes down. Once [ready] (saved settings loaded, so the app below is in its saved theme) the
 * whole page drops, with the bell on it, and there the app is. [onFinish] then removes it.
 *
 * Swallows touches until it has gone, so nothing hidden under it can be pressed.
 */
@Composable
internal fun Splash(ready: Boolean, onFinish: () -> Unit, modifier: Modifier = Modifier) {
    val run = remember { Animatable(0f) }
    val gone = remember { Animatable(0f) }
    val isReady by rememberUpdatedState(ready)
    val finish by rememberUpdatedState(onFinish)
    val reduced = prefersReducedMotion()
    LaunchedEffect(Unit) {
        // Animations are timed from frames, so a slow frame skips them ahead. A cold start's first
        // frames are slow (iOS debug builds especially), so the bell holds still until they settle.
        settle()
        if (reduced) {
            run.snapTo(OpeningStage.SECONDS)
        } else {
            run.animateTo(
                OpeningStage.SECONDS,
                tween((OpeningStage.SECONDS * MILLIS).toInt(), easing = LinearEasing),
            )
        }
        snapshotFlow { isReady }.first { it }
        // Likewise the app's first composition, below, which starts once it is ready.
        settle()
        gone.animateTo(1f, tween(if (reduced) FADE_MILLIS else DROP_MILLIS, easing = LinearEasing))
        finish()
    }
    // Before the app below is ready, nothing else sets the bars; once it is, it defers to the intro.
    SystemBarIcons(lightIcons = true)
    // Its own theme: the app's is inside AppContent, under this, and follows the saved setting.
    BellcrushTheme(darkTheme = true) {
        Box(
            modifier
                .fillMaxSize()
                .clearAndSetSemantics {}
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
                // Nothing is moved under reduced motion: the page only goes.
                .graphicsLayer {
                    if (reduced) alpha = 1 - gone.value else translationY = size.height * gone.value * gone.value
                }
                .background(PhaseColors.ground),
        ) {
            OpeningStage(stringResource(Res.string.app_name), { run.value }, Modifier.fillMaxSize())
        }
    }
}

private suspend fun settle() = repeat(SETTLE_FRAMES) { withFrameNanos {} }

/** Frames to wait out before each animated stage; see [settle]. */
private const val SETTLE_FRAMES = 3
private const val MILLIS = 1000

/** The page falls out of sight in this long, faster to the last, as things fall; or only fades. */
private const val DROP_MILLIS = 340
private const val FADE_MILLIS = 200
