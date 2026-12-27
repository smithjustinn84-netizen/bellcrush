@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.bellcrush.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import dev.justinsmith.bellcrush.ui.athlete.Vec
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DemoStageTest {
    private val colors = ExerciseDemoColors(Color.White, Color.Gray, Color.Black, Color.Gray, Color.Red)
    private val swing = KettlebellReps.Swing

    private fun stageOf(rep: ExerciseRep) = DemoStage(rep, SQUARE, DemoDisplayMode.Compact, colors, Density(1f))

    private fun DemoStage.onCanvas(at: Float, of: DemoStage.() -> Vec) = run {
        frameFor(at)
        poseAt(at)
        camera.place(of())
    }

    @Test
    fun `a celebration starts and ends framed as the rep it breaks into`() = runComposeUiTest {
        for (at in listOf(0f, 0.3f, swing.still)) {
            val rep = stageOf(swing)
            val gesture = stageOf(assertNotNull(swing.celebrating(at)))
            for (end in listOf(0f, 1f)) {
                for (joint in listOf<DemoStage.() -> Vec>({ pose.neck }, { pose.near.ankle }, { pose.weight.at })) {
                    val jump = (gesture.onCanvas(end, joint) - rep.onCanvas(at, joint)).getDistance()
                    assertTrue(jump < A_PIXEL, "It jumps $jump px at $at")
                }
            }
        }
    }

    @Test
    fun `a celebration keeps the weight on the canvas all the way up and down`() = runComposeUiTest {
        val gesture = stageOf(assertNotNull(swing.celebrating(swing.still)))
        for (step in 0..STEPS) {
            val bell = gesture.onCanvas(step / STEPS.toFloat()) { pose.weight.middle(swing) }
            val room = BELL * gesture.camera.scale
            assertTrue(bell.y - room > 0f && bell.x + room < SQUARE.width, "It is at $bell, $step of $STEPS")
        }
    }

    private companion object {
        val SQUARE = Size(300f, 300f)
        const val A_PIXEL = 1f
        const val STEPS = 50

        /** A bell's own half, in standing heights. */
        const val BELL = 0.06f
    }
}
