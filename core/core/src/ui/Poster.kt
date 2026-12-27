package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What a page opens on in place of a title: one [field] across its top, up behind the status bar, saying what the
 * page is for today. [content] is handed the bar's height to keep its words out of.
 */
class Poster(val field: Field, val content: @Composable (PaddingValues) -> Unit)

/**
 * Whether the status bar's icons should be light, as the page under them says: a [Poster] behind the bar has a
 * ground of its own, whatever the theme. Null, with none there, leaves it to the theme.
 *
 * Two pages are up while one gives way to the next, so each keeps its own say until it is gone and the one that came
 * last is heard: kept as one answer, the page leaving cleared what the page arriving had just said.
 */
@Stable
class StatusBarInk {
    private val under = mutableStateListOf<Under>()

    val light: Boolean? get() = under.lastOrNull()?.field?.lightInk

    /** One page's [field] under the bar: told from another page's by which it is, for two may stand on the same. */
    internal class Under(val field: Field)

    internal fun put(page: Under) {
        under += page
    }

    internal fun take(page: Under) {
        under -= page
    }
}

/** The app's [StatusBarInk], which its shell draws the system's icons by; a page on its own (a preview) has none. */
val LocalStatusBarInk = staticCompositionLocalOf<StatusBarInk?> { null }

/** While it is composed, the status bar's icons read on [field]. */
@Composable
fun StatusBarOver(field: Field) {
    val ink = LocalStatusBarInk.current ?: return
    DisposableEffect(ink, field) {
        val page = StatusBarInk.Under(field)
        ink.put(page)
        onDispose { ink.take(page) }
    }
}
