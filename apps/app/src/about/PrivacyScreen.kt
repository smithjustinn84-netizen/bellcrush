package dev.justinsmith.bellcrush.about

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.platform.healthStoreName
import dev.justinsmith.bellcrush.resources.Res
import dev.justinsmith.bellcrush.resources.privacy_health
import dev.justinsmith.bellcrush.resources.privacy_sensor
import dev.justinsmith.bellcrush.resources.privacy_sensor_title
import dev.justinsmith.bellcrush.resources.privacy_sharing
import dev.justinsmith.bellcrush.resources.privacy_sharing_title
import dev.justinsmith.bellcrush.resources.privacy_stored
import dev.justinsmith.bellcrush.resources.privacy_stored_title
import dev.justinsmith.bellcrush.resources.privacy_summary
import dev.justinsmith.bellcrush.resources.privacy_title
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.ScrollPage
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.seam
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
            style = BellcrushTheme.type.body,
            color = BellcrushTheme.palette.text,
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
    val palette = BellcrushTheme.palette
    TitledTile(title, modifier.seam()) {
        Text(
            body,
            style = BellcrushTheme.type.body,
            color = palette.text,
            modifier = Modifier.padding(start = Spacing.space16, end = Spacing.space16, bottom = Spacing.space20),
        )
    }
}

@PreviewFormFactors
@Composable
private fun PrivacyScreenPreview() {
    BellcrushTheme {
        PrivacyScreen(onBack = {})
    }
}
