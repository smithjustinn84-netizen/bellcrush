package dev.justinsmith.interval.about

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.justinsmith.interval.platform.healthStoreName
import dev.justinsmith.interval.resources.Res
import dev.justinsmith.interval.resources.privacy_health
import dev.justinsmith.interval.resources.privacy_sensor
import dev.justinsmith.interval.resources.privacy_sensor_title
import dev.justinsmith.interval.resources.privacy_sharing
import dev.justinsmith.interval.resources.privacy_sharing_title
import dev.justinsmith.interval.resources.privacy_stored
import dev.justinsmith.interval.resources.privacy_stored_title
import dev.justinsmith.interval.resources.privacy_summary
import dev.justinsmith.interval.resources.privacy_title
import dev.justinsmith.interval.ui.BackAction
import dev.justinsmith.interval.ui.IntervalTheme
import dev.justinsmith.interval.ui.PreviewFormFactors
import dev.justinsmith.interval.ui.ScrollPage
import dev.justinsmith.interval.ui.Spacing
import dev.justinsmith.interval.ui.TitledTile
import dev.justinsmith.interval.ui.seam
import org.jetbrains.compose.resources.stringResource

/**
 * The privacy policy: what the app keeps, where, and what the health store (Health Connect, Apple Health) gets
 * when it is connected. The
 * same words Play's listing links to, and what Health Connect opens when asked why the app wants its
 * permissions (Android's `PrivacyActivity`), so it stands on its own without the app's container.
 */
@Composable
fun PrivacyScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    ScrollPage(stringResource(Res.string.privacy_title), modifier = modifier, navigation = { BackAction(onBack) }) {
        Text(
            stringResource(Res.string.privacy_summary),
            style = IntervalTheme.type.body,
            color = IntervalTheme.palette.text,
            modifier = Modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space16),
        )
        Section(stringResource(Res.string.privacy_stored_title), stringResource(Res.string.privacy_stored))
        Section(stringResource(Res.string.privacy_sharing_title), stringResource(Res.string.privacy_sharing))
        val health = stringResource(healthStoreName)
        Section(health, stringResource(Res.string.privacy_health, health))
        Section(stringResource(Res.string.privacy_sensor_title), stringResource(Res.string.privacy_sensor))
    }
}

@Composable
private fun Section(title: String, body: String, modifier: Modifier = Modifier) {
    val palette = IntervalTheme.palette
    TitledTile(title, modifier.seam()) {
        Text(
            body,
            style = IntervalTheme.type.body,
            color = palette.text,
            modifier = Modifier.padding(start = Spacing.space16, end = Spacing.space16, bottom = Spacing.space20),
        )
    }
}

@PreviewFormFactors
@Composable
private fun PrivacyScreenPreview() {
    IntervalTheme {
        PrivacyScreen(onBack = {})
    }
}
