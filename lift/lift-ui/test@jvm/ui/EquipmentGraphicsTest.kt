@file:OptIn(ExperimentalTestApi::class)

package dev.justinsmith.lift.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.justinsmith.bellcrush.timer.WeightUnit
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.runUiTest
import dev.justinsmith.bellcrush.ui.setThemedContent
import dev.justinsmith.lift.domain.DEFAULT_BAR_KG
import dev.justinsmith.lift.domain.lbToKg
import kotlin.test.Test

class EquipmentGraphicsTest {
    @Test
    fun `barbell diagram composes for loaded, empty, and unrepresentable weights`() = runUiTest {
        setThemedContent {
            BarbellDiagram(totalKg = 102.5, barKg = DEFAULT_BAR_KG)
            BarbellDiagram(totalKg = DEFAULT_BAR_KG, barKg = DEFAULT_BAR_KG)
            BarbellDiagram(totalKg = 10.0, barKg = DEFAULT_BAR_KG)
        }
        waitForIdle()
    }

    @Test
    fun `barbell diagram renders in pounds`() = runUiTest {
        setThemedContent {
            CompositionLocalProvider(LocalWeightUnit provides WeightUnit.Lb) {
                BarbellDiagram(totalKg = lbToKg(140.0), barKg = DEFAULT_BAR_KG)
            }
        }
        waitForIdle()
    }

    @Test
    fun `a bell on the rack is a box to tick, said by its weight`() = runUiTest {
        var owned by mutableStateOf(setOf(16.0))
        setThemedContent { BellPicker(owned, { owned = if (it in owned) owned - it else owned + it }) }
        onNodeWithText("16 kg").assertIsOn()
        onNodeWithText("24 kg").assertIsOff().performClick()
        onNodeWithText("24 kg").assertIsOn()
        onNodeWithText("16 kg").performClick()
        onNodeWithText("16 kg").assertIsOff()
    }

    @Test
    fun `the rack says its bells in pounds for who counts in them`() = runUiTest {
        setThemedContent {
            CompositionLocalProvider(LocalWeightUnit provides WeightUnit.Lb) { BellPicker(setOf(24.0), {}) }
        }
        onNodeWithText("35 lb").assertIsOff()
        onNodeWithText("53 lb").assertIsOn()
    }

    @Test
    fun `barbell diagram settles as its plates change and change back`() = runUiTest {
        var kg by mutableDoubleStateOf(102.5)
        setThemedContent { BarbellDiagram(totalKg = kg, barKg = DEFAULT_BAR_KG) }
        kg = 140.0
        waitForIdle()
        kg = DEFAULT_BAR_KG
        waitForIdle()
        kg = 60.0
        waitForIdle()
    }
}
