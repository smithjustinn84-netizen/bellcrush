@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.justinsmith.bellcrush.ui.BellPaint
import dev.justinsmith.bellcrush.ui.PhaseColors
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.shaderProgram
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The app's icon and launch screens as the app itself draws them. Given `-Dicons=<folder>` it leaves the layers there
 * for `tools/render_icon_3d.py` to put where each platform wants them; without, it only checks they would fit.
 */
class IconArtTest {
    private val folder = System.getProperty("icons")?.let(::File)

    /** Only once a test has graphics to draw with. */
    private val art by lazy { MarkArt(BellPainter(folder?.let { shaderProgram(LIVING_BELL_SKSL) })) }

    @Test
    fun `the icon and its layers are drawn`() = runComposeUiTest {
        val day = StageLight.day(MarkBell)
        val body = MarkBell.paint.body
        val ground = StageLight.night(MarkBell).field.fill
        with(art) {
            draw("icon", ICON) { drawIcon(MarkAt.Icon) }
            draw("icon-dark", ICON) { drawFront(MarkAt.Icon, slab = body, shadow = null, sky = ground) }
            draw("adaptive", ICON) { drawFront(MarkAt.Adaptive, day.figures, day.shadow, day.field.fill) }
            draw("flat", ICON) { drawFlat(MarkAt.Icon) }
            draw("launch", LAUNCH) { drawFront(MarkAt.Launch, null, null, PhaseColors.ground, OpeningStage.DIM) }
        }
    }

    @Test
    fun `the widgets have a picture of every week and every bell`() = runComposeUiTest {
        val painter = BellPainter(folder?.let { shaderProgram(LIVING_BELL_SKSL) })
        val stage = StageDrawing(painter)
        val day = StageLight.day(MarkBell)
        for (days in 0..DAYS) {
            val scene = StageScene(MarkBell, Press.Standing, 1, day, "$days", whole = true, least = WEEK_NUMBER)
            draw("week-$days", WEEK_WIDE, WEEK_TALL) {
                // Room beside it for what it throws on the wall, which a wide widget has words before.
                val beside = size.width - WEEK_STAGE
                inset(0f, 0f, beside, 0f) {
                    val head = size.height * WEEK_HEAD
                    with(stage) { drawStage(scene, 0f, 0f, 0f, size.height, head, still = true, beside) }
                }
            }
        }
        BellPaint.sizes.forEach { kilograms ->
            val body = BellBody(kilograms)
            listOf("" to BellPose.awake(body), "-asleep" to BellPose.awake(body).asleep(0)).forEach { (suffix, pose) ->
                draw("bell-${kilograms.toInt()}$suffix", BELL) {
                    val foot = Offset(size.width / 2, size.height)
                    val hand = size.height * BELL_FILLS / body.standing
                    with(painter) { drawBell(body, pose, foot, hand, PhaseColors.ground, 0f) }
                }
            }
        }
    }

    @Test
    fun `an adaptive icon and a launch screen keep the whole bell in the circle Android shows`() = runComposeUiTest {
        listOf(MarkAt.Adaptive to SAFE_ADAPTIVE, MarkAt.Launch to SAFE_LAUNCH).forEach { (at, safe) ->
            val alone = picture(SMALL) { with(art) { drawFront(at, slab = null, shadow = null, sky = Color.Black) } }
            val pixels = alone.toPixelMap()
            val middle = SMALL / 2f
            val reach = (0 until SMALL).maxOf { y ->
                (0 until SMALL).maxOf { x ->
                    if (pixels[x, y].alpha > 0.03f) hypot(x + 0.5f - middle, y + 0.5f - middle) / middle else 0f
                }
            }
            assertTrue(reach in safe * 0.85f..safe, "$at reaches $reach of the way out, and may to $safe")
        }
    }

    @Test
    fun `the opening starts as the launch screen left off and ends with the bell on the pressed name`() {
        val first = opening(0f)
        assertEquals(0f, first.letters)
        assertEquals(BellPose.awake(MarkBell), first.pose)
        val last = opening(OpeningStage.SECONDS)
        assertEquals(last.letters, last.foot)
        assertEquals(first.foot, last.foot, 0.5f)
        // Never through the name on its way.
        for (hundredth in 0..110) {
            val at = opening(hundredth / 100f)
            assertTrue(at.foot >= at.letters - 0.01f, "${at.foot} ${at.letters}")
        }
    }

    private fun draw(name: String, wide: Int, tall: Int = wide, drawing: DrawScope.() -> Unit) {
        val image = picture(wide, tall, drawing)
        val out = folder?.apply { mkdirs() } ?: return
        val png = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!
        File(out, "$name.png").writeBytes(png.bytes)
    }

    private fun picture(wide: Int, tall: Int = wide, drawing: DrawScope.() -> Unit): ImageBitmap =
        ImageBitmap(wide, tall).also { image ->
            val room = Size(wide.toFloat(), tall.toFloat())
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), room, drawing)
        }

    private companion object {
        const val ICON = 1024

        /** The launch canvas at the three pixels a point of the densest iPhones. */
        const val LAUNCH = 864
        const val SMALL = 216

        /** A widget's picture of the week, and a bell for a notification, at twice what the densest screens show. */
        const val DAYS = 7
        const val WEEK_WIDE = 1680
        const val WEEK_STAGE = 960f
        const val WEEK_TALL = 840
        const val WEEK_HEAD = 0.03f
        const val WEEK_NUMBER = 0.44f
        const val BELL = 384
        const val BELL_FILLS = 0.97f

        /** Of the 108 dp canvas, the circle no launcher cuts into; and of the splash's, the circle Android keeps. */
        const val SAFE_ADAPTIVE = 66 / 108f
        const val SAFE_LAUNCH = 2 / 3f
    }
}
