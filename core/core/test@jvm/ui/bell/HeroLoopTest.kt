@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.justinsmith.bellcrush.ui.shaderProgram
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

/**
 * The docs' hero as the app's own stage draws it: one interval of work and its rest, which ends where it began. Given
 * `-Dhero=<folder>` it leaves every frame there for `tools/render_hero_loop.py`; without, it draws the first alone.
 */
class HeroLoopTest {
    private val folder = System.getProperty("hero")?.let(::File)?.apply { mkdirs() }

    @Test
    fun `an interval of the hero is drawn`() = runComposeUiTest(LONG) {
        val stage = StageDrawing(BellPainter(folder?.let { shaderProgram(LIVING_BELL_SKSL) }))
        val pile = StagePile(DONE, ROUNDS)
        val day = StageLight.day(MarkBell)
        val work = StageScene(MarkBell, Press.Down, WORK, day, whole = true, least = LEAST, pile = pile)
        val rest = work.copy(
            press = Press.Up,
            of = REST,
            light = StageLight.night(MarkBell),
            pile = pile.copy(done = DONE + 1, fresh = true),
        )
        val frames = if (folder == null) 1 else (WORK + REST) * FPS
        repeat(frames) { frame ->
            val at = frame.toFloat() / FPS
            val scene = if (at < WORK) work else rest
            val left = if (at < WORK) WORK - at else WORK + REST - at
            val image = ImageBitmap(WIDE, TALL)
            val room = Size(WIDE.toFloat(), TALL.toFloat())
            CanvasDrawScope().draw(Density(SCALE), LayoutDirection.Ltr, Canvas(image), room) {
                drawRect(scene.light.field.fill)
                inset(left = WIDE * WORDS, top = 0f, right = WIDE * ASIDE, bottom = 0f) {
                    with(stage) {
                        val night = scene.light.dim
                        drawStage(scene, left, 0f, night, TALL * FLOOR, TALL * HEAD, still = false, WIDE * ASIDE)
                    }
                }
            }
            assertEquals(WIDE, image.width)
            val out = folder ?: return@repeat
            val png = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!
            File(out, "%04d.png".format(frame)).writeBytes(png.bytes)
        }
    }

    private companion object {
        /** Every frame is some hundreds of drawings in software. */
        val LONG = ComposeUiTestConfig(testTimeout = 10.minutes)

        /** Twice the size it is shown at, to be made smaller: no edge of it is jagged then. */
        const val SCALE = 2f
        const val WIDE = 2752
        const val TALL = 1376
        const val FPS = 30

        const val WORK = 7
        const val REST = 5
        const val DONE = 3
        const val ROUNDS = 8

        /** Its share at the left, for the page's words, and at the right, for the shadow; the floor, and the sky. */
        const val WORDS = 0.43f
        const val ASIDE = 0.08f
        const val FLOOR = 0.93f
        const val HEAD = 0.03f

        /** How tall the number is at the most, in widths of the stage: the bell has the rest, handle and all. */
        const val LEAST = 0.27f
    }
}
