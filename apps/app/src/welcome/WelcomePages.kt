package dev.justinsmith.bellcrush.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.resources.Res
import dev.justinsmith.bellcrush.resources.nav_history
import dev.justinsmith.bellcrush.resources.nav_today
import dev.justinsmith.bellcrush.resources.nav_train
import dev.justinsmith.bellcrush.resources.welcome_log_lead
import dev.justinsmith.bellcrush.resources.welcome_log_title
import dev.justinsmith.bellcrush.resources.welcome_today_lead
import dev.justinsmith.bellcrush.resources.welcome_today_title
import dev.justinsmith.bellcrush.resources.welcome_train_lead
import dev.justinsmith.bellcrush.resources.welcome_train_title
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.Said
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What tab [page]'s page says, 1 to [WELCOME_TABS]: the tab as the bar names it, what the bell says of it in large,
 * and what is on it.
 */
@Composable
internal fun TabWords(page: Int, modifier: Modifier = Modifier) {
    val words = when (page) {
        TODAY_PAGE -> PageWords(
            BellcrushIcons.Today,
            Res.string.nav_today,
            Res.string.welcome_today_title,
            Res.string.welcome_today_lead,
        )

        TRAIN_PAGE -> PageWords(
            BellcrushIcons.Bell,
            Res.string.nav_train,
            Res.string.welcome_train_title,
            Res.string.welcome_train_lead,
        )

        else -> PageWords(
            BellcrushIcons.History,
            Res.string.nav_history,
            Res.string.welcome_log_title,
            Res.string.welcome_log_lead,
        )
    }
    val field = welcomeField(page)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.space12)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(words.icon, null, tint = field.ink, modifier = Modifier.size(Sizes.icon))
            Text(stringResource(words.tab), style = BellcrushTheme.type.section, color = field.ink)
        }
        Said(stringResource(words.title), field.ink, Modifier.semantics { heading() })
        Text(stringResource(words.line), style = BellcrushTheme.type.body, color = field.ink)
    }
}

/** What a tab's page says: its [tab] by [icon] and name, its [title], and the [line] under that. */
private class PageWords(
    val icon: ImageVector,
    val tab: StringResource,
    val title: StringResource,
    val line: StringResource,
)
