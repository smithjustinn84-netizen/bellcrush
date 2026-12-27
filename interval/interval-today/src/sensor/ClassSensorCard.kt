package dev.justinsmith.bellcrush.sensor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.platform.SensorFailure
import dev.justinsmith.bellcrush.today.resources.Res
import dev.justinsmith.bellcrush.today.resources.notice_sensor_failed
import dev.justinsmith.bellcrush.today.resources.notice_sensor_no_access
import dev.justinsmith.bellcrush.today.resources.notice_sensor_not_found
import dev.justinsmith.bellcrush.today.resources.notice_sensor_nothing
import dev.justinsmith.bellcrush.today.resources.sensor_battery_low
import dev.justinsmith.bellcrush.today.resources.sensor_ready_text
import dev.justinsmith.bellcrush.today.resources.sensor_ready_title
import dev.justinsmith.bellcrush.today.resources.sensor_record
import dev.justinsmith.bellcrush.today.resources.sensor_recording_text
import dev.justinsmith.bellcrush.today.resources.sensor_recording_title
import dev.justinsmith.bellcrush.today.resources.sensor_sync
import dev.justinsmith.bellcrush.today.resources.sensor_working
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The heart-rate sensor on Today: with one paired on a class's day, the way to set it recording; with a class on
 * it, since when, and the way to sync it. Its button says it is reaching the sensor while it is ([busy]), which
 * takes some seconds, and takes no tap then.
 */
@Composable
fun ClassSensorCard(
    card: SensorCard,
    busy: Boolean,
    onRecord: () -> Unit,
    onSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = BellcrushTheme.palette
    val working = stringResource(Res.string.sensor_working)
    ListCard(modifier) {
        Column(Modifier.padding(Spacing.space16), verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
            val (title, text) = when (card) {
                is SensorCard.Ready ->
                    stringResource(Res.string.sensor_ready_title) to
                        stringResource(Res.string.sensor_ready_text, card.name)

                is SensorCard.Recording ->
                    stringResource(Res.string.sensor_recording_title, card.since) to
                        stringResource(Res.string.sensor_recording_text)
            }
            Text(
                title,
                style = BellcrushTheme.type.label,
                color = palette.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(text, style = BellcrushTheme.type.meta, color = palette.textDim)
            (card as? SensorCard.Ready)?.lowBattery?.let { battery ->
                Text(
                    stringResource(Res.string.sensor_battery_low, battery),
                    style = BellcrushTheme.type.meta,
                    color = palette.text,
                )
            }
            when (card) {
                is SensorCard.Ready -> SecondaryButton(
                    if (busy) working else stringResource(Res.string.sensor_record),
                    onRecord,
                    Modifier.fillMaxWidth(),
                    enabled = !busy,
                )

                is SensorCard.Recording -> AccentButton(
                    if (busy) working else stringResource(Res.string.sensor_sync),
                    onSync,
                    Modifier.fillMaxWidth(),
                    enabled = !busy,
                )
            }
        }
    }
}

/** What a failure to reach the sensor is said as. */
val SensorFailure.words: StringResource
    get() = when (this) {
        SensorFailure.NoAccess -> Res.string.notice_sensor_no_access
        SensorFailure.NotFound -> Res.string.notice_sensor_not_found
        SensorFailure.Failed -> Res.string.notice_sensor_failed
        SensorFailure.NothingRecorded -> Res.string.notice_sensor_nothing
    }

@PreviewFormFactors
@Composable
private fun ClassSensorCardPreview() {
    BellcrushTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
            ClassSensorCard(SensorCard.Ready("Polar Sense 1A2B3C4D"), busy = false, onRecord = {}, onSync = {})
            ClassSensorCard(
                SensorCard.Ready("Polar H10 1A2B3C4D", lowBattery = 14),
                busy = false,
                onRecord = {},
                onSync = {},
            )
            ClassSensorCard(SensorCard.Recording("6:02 PM"), busy = false, onRecord = {}, onSync = {})
            ClassSensorCard(SensorCard.Recording("6:02 PM"), busy = true, onRecord = {}, onSync = {})
        }
    }
}
