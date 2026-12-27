package dev.justinsmith.bellcrush.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import dev.justinsmith.bellcrush.platform.healthStoreName
import dev.justinsmith.bellcrush.settings.resources.Res
import dev.justinsmith.bellcrush.settings.resources.common_done
import dev.justinsmith.bellcrush.settings.resources.settings_weight
import dev.justinsmith.bellcrush.settings.resources.unit_kg
import dev.justinsmith.bellcrush.settings.resources.unit_kg_full
import dev.justinsmith.bellcrush.settings.resources.unit_lb
import dev.justinsmith.bellcrush.settings.resources.unit_lb_full
import dev.justinsmith.bellcrush.settings.resources.value_sheet_hint_hold
import dev.justinsmith.bellcrush.settings.resources.weight_less_cd
import dev.justinsmith.bellcrush.settings.resources.weight_more_cd
import dev.justinsmith.bellcrush.settings.resources.weight_sheet_clear
import dev.justinsmith.bellcrush.settings.resources.weight_sheet_from_health
import dev.justinsmith.bellcrush.settings.resources.weight_sheet_privacy
import dev.justinsmith.bellcrush.settings.resources.weight_sheet_use_health
import dev.justinsmith.bellcrush.timer.WeightUnit
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.SegmentedPicker
import dev.justinsmith.bellcrush.ui.SheetStepper
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The body weight's edit sheet: kg or lb, then − / + steppers (hold to repeat). Changes apply as they are
 * made. With calorie estimates off ([weight] null) it shows the unit's default, which a step or Done sets;
 * closing the sheet any other way leaves them off. [onClear] forgets the weight, which turns the estimates
 * off. It is offered only when the sheet opened on a weight, so the first step never moves the buttons
 * under the user's finger. [healthWeight] is the health store's latest, in [unit], offered by a button
 * ([onUseHealthWeight]) while it differs, and named as the weight's source, disabled, once it is the one set.
 */
@Composable
internal fun WeightSheet(
    weight: Int?,
    unit: WeightUnit,
    onSetWeight: (Int) -> Unit,
    onSetUnit: (WeightUnit) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    healthWeight: Int? = null,
    onUseHealthWeight: () -> Unit = {},
) {
    val palette = BellcrushTheme.palette
    val shown = weight ?: unit.default
    val canClear = rememberSaveable { weight != null }
    BellcrushSheet(title = stringResource(Res.string.settings_weight), onDismiss = onDismiss) { hide ->
        Text(stringResource(Res.string.settings_weight), style = BellcrushTheme.type.title, color = palette.text)
        SegmentedPicker(WeightUnit.entries, unit, label = { stringResource(it.labelRes) }, onSelect = onSetUnit)
        SheetStepper(
            shown,
            shown.toString(),
            stringResource(Res.string.weight_less_cd),
            stringResource(Res.string.weight_more_cd),
            canLower = shown > unit.range.first,
            canRaise = shown < unit.range.last,
            onStep = { onSetWeight(shown + it) },
            hint = stringResource(Res.string.value_sheet_hint_hold),
            label = stringResource(unit.labelRes),
        )
        if (healthWeight != null) HealthWeight(healthWeight, unit, isSet = healthWeight == weight, onUseHealthWeight)
        Text(
            stringResource(Res.string.weight_sheet_privacy),
            style = BellcrushTheme.type.meta,
            color = palette.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        AccentButton(
            stringResource(Res.string.common_done),
            onClick = {
                if (weight == null) onSetWeight(shown)
                hide()
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (canClear) {
            QuietTextButton(
                stringResource(Res.string.weight_sheet_clear),
                onClick = {
                    onClear()
                    hide()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * The health store's weight: a button that takes it, which once taken stays, disabled, saying where the weight
 * came from. One button either way, so taking it never moves the stepper above it.
 */
@Composable
private fun HealthWeight(weight: Int, unit: WeightUnit, isSet: Boolean, onUse: () -> Unit) {
    val words = if (isSet) Res.string.weight_sheet_from_health else Res.string.weight_sheet_use_health
    SecondaryButton(
        stringResource(words, stringResource(healthStoreName), weight, stringResource(unit.labelRes)),
        onClick = onUse,
        modifier = Modifier.fillMaxWidth(),
        enabled = !isSet,
    )
}

/** How a weight's unit is written: "kg", "lb". [WeightUnit.name] is what is stored. */
internal val WeightUnit.labelRes: StringResource
    get() = when (this) {
        WeightUnit.Kg -> Res.string.unit_kg
        WeightUnit.Lb -> Res.string.unit_lb
    }

/** How a weight's unit is written in Settings' full-width picker: "Kilograms", "Pounds". */
internal val WeightUnit.fullLabelRes: StringResource
    get() = when (this) {
        WeightUnit.Kg -> Res.string.unit_kg_full
        WeightUnit.Lb -> Res.string.unit_lb_full
    }
