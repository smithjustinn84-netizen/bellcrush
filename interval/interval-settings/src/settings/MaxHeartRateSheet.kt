package dev.justinsmith.bellcrush.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.platform.DEFAULT_MAX_BPM
import dev.justinsmith.bellcrush.platform.MAX_BPM_RANGE
import dev.justinsmith.bellcrush.platform.RESTING_BPM_RANGE
import dev.justinsmith.bellcrush.settings.resources.Res
import dev.justinsmith.bellcrush.settings.resources.common_done
import dev.justinsmith.bellcrush.settings.resources.settings_max_hr
import dev.justinsmith.bellcrush.settings.resources.settings_max_hr_less_cd
import dev.justinsmith.bellcrush.settings.resources.settings_max_hr_more_cd
import dev.justinsmith.bellcrush.settings.resources.settings_max_hr_reset
import dev.justinsmith.bellcrush.settings.resources.settings_resting_hr
import dev.justinsmith.bellcrush.settings.resources.settings_resting_hr_how
import dev.justinsmith.bellcrush.settings.resources.settings_resting_hr_less_cd
import dev.justinsmith.bellcrush.settings.resources.settings_resting_hr_more_cd
import dev.justinsmith.bellcrush.settings.resources.settings_resting_hr_reset
import dev.justinsmith.bellcrush.settings.resources.value_sheet_hint_hold
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.SheetStepper
import org.jetbrains.compose.resources.stringResource

/**
 * Edit sheet for the user's maximum heart rate (used to compute the five training zones).
 * Defaults to [DEFAULT_MAX_BPM] when unset; [onSetMaxHeartRate] with null restores the default.
 */
@Composable
internal fun MaxHeartRateSheet(
    maxHeartRate: Int?,
    onSetMaxHeartRate: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = BellcrushTheme.palette
    val shown = maxHeartRate ?: DEFAULT_MAX_BPM
    val canReset = rememberSaveable { maxHeartRate != null }
    BellcrushSheet(title = stringResource(Res.string.settings_max_hr), onDismiss = onDismiss) { hide ->
        Text(stringResource(Res.string.settings_max_hr), style = BellcrushTheme.type.title, color = palette.text)
        SheetStepper(
            shown,
            shown.toString(),
            stringResource(Res.string.settings_max_hr_less_cd),
            stringResource(Res.string.settings_max_hr_more_cd),
            canLower = shown > MAX_BPM_RANGE.first,
            canRaise = shown < MAX_BPM_RANGE.last,
            onStep = { onSetMaxHeartRate((shown + it).coerceIn(MAX_BPM_RANGE)) },
            hint = stringResource(Res.string.value_sheet_hint_hold),
        )
        AccentButton(
            stringResource(Res.string.common_done),
            onClick = {
                if (maxHeartRate == null) onSetMaxHeartRate(shown)
                hide()
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (canReset) {
            QuietTextButton(
                stringResource(Res.string.settings_max_hr_reset),
                onClick = {
                    onSetMaxHeartRate(null)
                    hide()
                },
            )
        }
    }
}

/** Where the stepper opens for a resting heart rate not set yet: a trained adult's, near enough. */
private const val RESTING_START_BPM = 60

/**
 * Edit sheet for the heart rate at rest, which with the max gives the reserve the zones are cut from; it says
 * how to take one. Unset until Done; [onSetRestingHeartRate] with null leaves it unset again.
 */
@Composable
internal fun RestingHeartRateSheet(
    restingHeartRate: Int?,
    onSetRestingHeartRate: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = BellcrushTheme.palette
    val shown = restingHeartRate ?: RESTING_START_BPM
    val canReset = rememberSaveable { restingHeartRate != null }
    BellcrushSheet(title = stringResource(Res.string.settings_resting_hr), onDismiss = onDismiss) { hide ->
        Text(stringResource(Res.string.settings_resting_hr), style = BellcrushTheme.type.title, color = palette.text)
        Text(
            stringResource(Res.string.settings_resting_hr_how),
            style = BellcrushTheme.type.meta,
            color = palette.textDim,
        )
        SheetStepper(
            shown,
            shown.toString(),
            stringResource(Res.string.settings_resting_hr_less_cd),
            stringResource(Res.string.settings_resting_hr_more_cd),
            canLower = shown > RESTING_BPM_RANGE.first,
            canRaise = shown < RESTING_BPM_RANGE.last,
            onStep = { onSetRestingHeartRate((shown + it).coerceIn(RESTING_BPM_RANGE)) },
            hint = stringResource(Res.string.value_sheet_hint_hold),
        )
        AccentButton(
            stringResource(Res.string.common_done),
            onClick = {
                if (restingHeartRate == null) onSetRestingHeartRate(shown)
                hide()
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (canReset) {
            QuietTextButton(
                stringResource(Res.string.settings_resting_hr_reset),
                onClick = {
                    onSetRestingHeartRate(null)
                    hide()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@PreviewFormFactors
@Composable
private fun RestingHeartRateSheetPreview() {
    BellcrushTheme {
        // A page under the sheet, as there always is: a sheet alone leaves nothing of the window to draw.
        Box(Modifier.fillMaxSize().background(BellcrushTheme.palette.background))
        RestingHeartRateSheet(restingHeartRate = 52, onSetRestingHeartRate = {}, onDismiss = {})
    }
}
