package dev.justinsmith.bellcrush.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.history_pick_text
import dev.justinsmith.bellcrush.history.resources.history_pick_title
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.EmptyState
import dev.justinsmith.bellcrush.ui.Sizes
import org.jetbrains.compose.resources.stringResource

/** Beside History's log on a wide window, until a workout is picked from it: what will open here. */
@Composable
fun HistoryPlaceholder(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(BellcrushTheme.palette.background), contentAlignment = Alignment.Center) {
        EmptyState(
            BellcrushIcons.History,
            stringResource(Res.string.history_pick_title),
            stringResource(Res.string.history_pick_text),
            Modifier.widthIn(max = Sizes.content),
        )
    }
}
