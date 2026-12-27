package dev.justinsmith.bellcrush.ui

import dev.justinsmith.bellcrush.ui.bell.LIVING_BELL_SKSL
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * A shader that fails to compile is no error where it is drawn: a sheen and a heart rate's chart fall back to their
 * plain drawing, as they must on a platform with no shaders. So here, where Skia compiles them, each must.
 */
class ShaderSourcesTest {
    @Test
    fun `the sensor pulse's shader compiles`() {
        assertNotNull(shaderProgram(SENSOR_PULSE_SHADER))
    }

    @Test
    fun `the heart rate chart's shader compiles`() {
        assertNotNull(shaderProgram(HEART_RATE_CHART_SHADER))
    }

    @Test
    fun `the sheen's shader compiles`() {
        assertNotNull(shaderProgram(SHEEN_SKSL))
    }

    @Test
    fun `the shockwave's shader compiles`() {
        assertNotNull(shaderProgram(SHOCKWAVE_SKSL))
    }

    @Test
    fun `the living bell's shader compiles`() {
        assertNotNull(shaderProgram(LIVING_BELL_SKSL))
    }

    @Test
    fun `a source that is no shader gives none`() {
        assertNull(shaderProgram("half4 main(float2 p) { return nothing; }"))
    }
}
