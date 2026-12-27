@file:OptIn(ExperimentalLayoutApi::class)

package dev.justinsmith.bellcrush.weeksetup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import dev.justinsmith.bellcrush.model.AppSettings
import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.plan.sportName
import dev.justinsmith.bellcrush.resources.Res
import dev.justinsmith.bellcrush.resources.setup_bar
import dev.justinsmith.bellcrush.resources.setup_bell_cd
import dev.justinsmith.bellcrush.resources.setup_bells
import dev.justinsmith.bellcrush.resources.setup_bells_lb
import dev.justinsmith.bellcrush.resources.setup_days
import dev.justinsmith.bellcrush.resources.setup_dumbbell_cd
import dev.justinsmith.bellcrush.resources.setup_dumbbells
import dev.justinsmith.bellcrush.resources.setup_dumbbells_lb
import dev.justinsmith.bellcrush.resources.setup_equip_bands
import dev.justinsmith.bellcrush.resources.setup_equip_barbell
import dev.justinsmith.bellcrush.resources.setup_equip_bodyweight
import dev.justinsmith.bellcrush.resources.setup_equip_conditioning
import dev.justinsmith.bellcrush.resources.setup_equip_dumbbells
import dev.justinsmith.bellcrush.resources.setup_equip_kettlebells
import dev.justinsmith.bellcrush.resources.setup_equip_pullup_bar
import dev.justinsmith.bellcrush.resources.setup_equipment
import dev.justinsmith.bellcrush.resources.setup_minutes
import dev.justinsmith.bellcrush.resources.setup_minutes_value
import dev.justinsmith.bellcrush.resources.setup_pair_cd
import dev.justinsmith.bellcrush.resources.setup_pairs
import dev.justinsmith.bellcrush.resources.setup_sport
import dev.justinsmith.bellcrush.resources.setup_sport_another
import dev.justinsmith.bellcrush.resources.setup_sport_name_label
import dev.justinsmith.bellcrush.resources.setup_sport_name_placeholder
import dev.justinsmith.bellcrush.resources.setup_sport_none
import dev.justinsmith.bellcrush.resources.setup_unit_kg
import dev.justinsmith.bellcrush.resources.setup_unit_lb
import dev.justinsmith.bellcrush.timer.WeightUnit
import dev.justinsmith.bellcrush.ui.LocalWeightUnit
import dev.justinsmith.bellcrush.ui.NameField
import dev.justinsmith.bellcrush.ui.SegmentedPicker
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.WeekdayPicker
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.lift.domain.Equipment
import dev.justinsmith.lift.domain.bars
import dev.justinsmith.lift.domain.dumbbellWeight
import dev.justinsmith.lift.domain.formatWeightNumber
import dev.justinsmith.lift.ui.BellPicker
import dev.justinsmith.lift.ui.Choice
import dev.justinsmith.lift.ui.ChoiceRow
import dev.justinsmith.lift.ui.weightValue
import org.jetbrains.compose.resources.stringResource

// Set up's questions and the week they come to.

/** What else you train: the sports named, one of your own (named under the picks), or nothing else. */
@Composable
internal fun SportQuestion(state: WeekSetupUiState, actions: WeekSetupActions) {
    Question(stringResource(Res.string.setup_sport)) {
        ChoiceRow(
            options = (0..SPORT_NONE).toList(),
            selected = state.sport.takeIf { it != SPORT_UNANSWERED },
            label = { index ->
                when (index) {
                    Sport.OTHER -> stringResource(Res.string.setup_sport_another)
                    SPORT_NONE -> stringResource(Res.string.setup_sport_none)
                    else -> sportName(Sport.named[index])
                }
            },
            onSelect = actions.onSport,
        )
        if (state.sport == Sport.OTHER) {
            val name = rememberTextFieldState(state.sportName)
            LaunchedEffect(name) { snapshotFlow { name.text.toString() }.collect(actions.onSportName) }
            NameField(
                name,
                placeholder = stringResource(Res.string.setup_sport_name_placeholder),
                label = stringResource(Res.string.setup_sport_name_label),
                maxLength = Sport.NAME_MAX_LENGTH,
                modifier = Modifier.padding(top = Spacing.space12),
                capitalization = KeyboardCapitalization.Words,
            )
        }
    }
}

/** On which days the sport is, none picked to begin with. */
@Composable
internal fun DaysQuestion(weekdays: Int, onChange: (Int) -> Unit) {
    Question(stringResource(Res.string.setup_days)) {
        WeekdayPicker(weekdays, onChange, allowNone = true)
    }
}

/** What equipment the user trains with: multi-select strength gear, or conditioning only. */
@Composable
internal fun EquipmentQuestion(selected: Set<SetupEquipment>, onToggle: (SetupEquipment) -> Unit) {
    Question(stringResource(Res.string.setup_equipment)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
            verticalArrangement = Arrangement.spacedBy(Spacing.space8),
        ) {
            SetupEquipment.entries.forEach { item ->
                val label = stringResource(
                    when (item) {
                        SetupEquipment.Kettlebells -> Res.string.setup_equip_kettlebells
                        SetupEquipment.Barbell -> Res.string.setup_equip_barbell
                        SetupEquipment.Dumbbells -> Res.string.setup_equip_dumbbells
                        SetupEquipment.Bands -> Res.string.setup_equip_bands
                        SetupEquipment.PullUpBar -> Res.string.setup_equip_pullup_bar
                        SetupEquipment.Bodyweight -> Res.string.setup_equip_bodyweight
                        SetupEquipment.ConditioningOnly -> Res.string.setup_equip_conditioning
                    },
                )
                Choice(label, item in selected, onClick = { onToggle(item) }, role = Role.Checkbox)
            }
        }
    }
}

/** The bells owned, on the rack Your equipment picks them from, in the chosen unit (kg or lb). */
@Composable
internal fun BellsQuestion(
    state: WeekSetupUiState,
    onToggle: (Double) -> Unit,
    onUnit: (WeightUnit) -> Unit,
) {
    val heading = if (state.unit == WeightUnit.Lb) Res.string.setup_bells_lb else Res.string.setup_bells
    TitledTile(stringResource(heading), Modifier.seam()) {
        UnitPicker(state.unit, onUnit, Modifier.padding(horizontal = Spacing.space16))
        CompositionLocalProvider(LocalWeightUnit provides state.unit) {
            BellPicker(
                state.bells,
                onToggle,
                Modifier.padding(top = Spacing.space12),
                sizes = state.bellChoices,
                described = {
                    stringResource(Res.string.setup_bell_cd, weightValue(it, Equipment.Kettlebell, state.unit))
                },
            )
        }
    }
}

/** Which of the bells owned there are two of: a pair opens the programs done with both hands full. */
@Composable
internal fun PairsQuestion(state: WeekSetupUiState, onToggle: (Double) -> Unit) {
    TitledTile(stringResource(Res.string.setup_pairs), Modifier.seam()) {
        CompositionLocalProvider(LocalWeightUnit provides state.unit) {
            BellPicker(
                state.pairs,
                onToggle,
                sizes = state.bellChoices.filter { it in state.bells },
                pairs = true,
                described = {
                    stringResource(Res.string.setup_pair_cd, weightValue(it, Equipment.Kettlebell, state.unit))
                },
            )
        }
    }
}

/** Kilograms or pounds, for the sizes under it. */
@Composable
private fun UnitPicker(unit: WeightUnit, onUnit: (WeightUnit) -> Unit, modifier: Modifier = Modifier) {
    SegmentedPicker(
        WeightUnit.entries,
        unit,
        label = { stringResource(if (it == WeightUnit.Lb) Res.string.setup_unit_lb else Res.string.setup_unit_kg) },
        onSelect = onUnit,
        modifier = modifier,
    )
}

/** A question as a tile of the page: what it asks, and its answers inside the tile's edges. */
@Composable
private fun Question(title: String, content: @Composable ColumnScope.() -> Unit) {
    TitledTile(title, Modifier.seam()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.space16).padding(bottom = Spacing.space16),
            content = content,
        )
    }
}

/** Which empty barbell weight the user trains with, plus a kg/lb toggle when Kettlebells isn't showing one. */
@Composable
internal fun BarbellQuestion(
    state: WeekSetupUiState,
    onBar: (Double) -> Unit,
    onUnit: (WeightUnit) -> Unit,
    showUnit: Boolean,
) {
    Question(stringResource(Res.string.setup_bar)) {
        if (showUnit) {
            UnitPicker(state.unit, onUnit, Modifier.padding(bottom = Spacing.space12))
        }
        ChoiceRow(
            options = bars,
            selected = state.barKg,
            label = { weightValue(it, Equipment.Barbell, state.unit) },
            onSelect = onBar,
        )
    }
}

/**
 * The dumbbells owned, each size a pair in the chosen unit to tick, plus a kg/lb toggle when no question above
 * shows one ([showUnit]).
 */
@Composable
internal fun DumbbellsQuestion(
    state: WeekSetupUiState,
    onToggle: (Double) -> Unit,
    onUnit: (WeightUnit) -> Unit,
    showUnit: Boolean,
) {
    val heading = if (state.unit == WeightUnit.Lb) Res.string.setup_dumbbells_lb else Res.string.setup_dumbbells
    Question(stringResource(heading)) {
        if (showUnit) {
            UnitPicker(state.unit, onUnit, Modifier.padding(bottom = Spacing.space12))
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
            verticalArrangement = Arrangement.spacedBy(Spacing.space8),
        ) {
            state.dumbbellChoices.forEach { kg ->
                val described = stringResource(
                    Res.string.setup_dumbbell_cd,
                    weightValue(kg, Equipment.Dumbbell, state.unit),
                )
                Choice(
                    formatWeightNumber(dumbbellWeight(kg, state.unit)),
                    kg in state.dumbbells,
                    onClick = { onToggle(kg) },
                    modifier = Modifier.semantics { contentDescription = described },
                    role = Role.Checkbox,
                )
            }
        }
    }
}

/** How long a session is. */
@Composable
internal fun MinutesQuestion(minutes: Int, onPick: (Int) -> Unit) {
    Question(stringResource(Res.string.setup_minutes)) {
        SegmentedPicker(
            AppSettings.SESSION_MINUTES,
            minutes,
            label = { stringResource(Res.string.setup_minutes_value, it) },
            onSelect = onPick,
            check = false,
        )
    }
}
