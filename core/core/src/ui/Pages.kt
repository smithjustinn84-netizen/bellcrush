package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.justinsmith.core.resources.Res
import dev.justinsmith.core.resources.common_back
import dev.justinsmith.core.resources.common_settings
import org.jetbrains.compose.resources.stringResource

/**
 * A pushed page that scrolls as one: About, Licenses, Settings in its pane beside the Timer. Its [TitleBar] and
 * [content] share one centred column of [Sizes.content] at most, inside the horizontal and top safe area, while
 * scrolling on under the gesture bar and clearing the keyboard.
 */
@Composable
fun ScrollPage(
    title: String,
    modifier: Modifier = Modifier,
    navigation: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    foot: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val safe = WindowInsets.safeDrawing
    val insets = safe.untaken().asPaddingValues()
    val top = insets.calculateTopPadding()
    val bottom = insets.calculateBottomPadding()
    val scroll = rememberScrollState()
    Box(modifier.fillMaxSize().background(BellcrushTheme.palette.background), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = Sizes.content)
                .fillMaxSize()
                .windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal))
                .imePadding(),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .then(if (foot != null) Modifier.fadeWhenMoreBelow(scroll) else Modifier)
                    .verticalScroll(scroll)
                    .padding(top = top),
            ) {
                TitleBar(title, navigation = navigation, actions = actions)
                Column(
                    Modifier.padding(bottom = Spacing.space24 + (if (foot == null) bottom else 0.dp)),
                    horizontalAlignment = horizontalAlignment,
                    content = content,
                )
            }
            if (foot != null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.space16)
                        .padding(top = Spacing.space8, bottom = Spacing.space16 + bottom),
                    verticalArrangement = Arrangement.spacedBy(Spacing.space8),
                    content = foot,
                )
            }
        }
        StatusBarProtection(Modifier.align(Alignment.TopCenter))
    }
}

/** A page's Back action, for a [TitleBar]'s navigation slot. */
@Composable
fun BackAction(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = BellcrushTheme.palette.text,
) {
    IconAction(BellcrushIcons.Back, stringResource(Res.string.common_back), onBack, modifier, tint = tint)
}

/**
 * The way to Settings, for a tab's [TitleBar]: the gear, the last of its actions on every tab. Before it, since
 * it is the one thing every tab's bar has, the paired heart-rate sensor's pulse where the app provides one
 * ([LocalSensorPulse]). Where a bell's shadow may fall behind it, it stands on a slab, [ground].
 */
@Composable
fun SettingsAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = BellcrushTheme.palette.text,
    ground: Color? = null,
) {
    LocalSensorPulse.current?.let { SensorPulseBadge(it) }
    val name = stringResource(Res.string.common_settings)
    IconAction(BellcrushIcons.Settings, name, onClick, modifier, tint = tint, ground = ground)
}

/**
 * A page of tiles, a tab's (History, Lift) or one pushed from it (Presets, the bells, Settings): a grid of one
 * column on a phone, edge to edge, and more as the window widens, its [TitleBar] across the top.
 * [content] adds the grid's items under it. A pushed page passes [navigation], its Back. The page keeps inside
 * the safe area, though its cards scroll on under the gesture bar rather than stopping above it; under a tab the
 * scene has taken the system's and the navigation bar's share already, so nothing is left to keep out of.
 * [bottomBar] stays pinned under the grid for an action that must never scroll away
 * (Lift's Start). [header] sits across the grid under the title, for what a tab shares with its neighbours
 * (Train's pillars), and [eyebrow] over the title, for a line that says what the title is of today (Today's day
 * and its kind). A page that opens on a [poster] has that in the title's place, and the status bar's icons go by its
 * field until it has scrolled up from behind them.
 */
@Composable
fun TabGrid(
    title: String,
    modifier: Modifier = Modifier,
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: (@Composable () -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    eyebrow: (@Composable () -> Unit)? = null,
    poster: Poster? = null,
    content: LazyStaggeredGridScope.() -> Unit,
) {
    val safe = WindowInsets.safeDrawing
    // With nothing pinned under it, the grid runs to the window's foot and keeps the inset as padding instead.
    val under = bottomBar == null
    val insets = safe.untaken().asPaddingValues()
    val top = insets.calculateTopPadding()
    val foot = insets.calculateBottomPadding()
    val palette = BellcrushTheme.palette
    val gridState = rememberLazyStaggeredGridState()
    val bar = with(LocalDensity.current) { top.roundToPx() }
    // Whether the poster has scrolled up from behind the status bar, which then has the page's floor under it.
    val past by remember(gridState, bar) { derivedStateOf { gridState.firstIsAbove(bar) } }
    Box(
        modifier.fillMaxSize().background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = Sizes.listMax)
                .fillMaxSize()
                .windowInsetsPadding(safe.only(WindowInsetsSides.Horizontal)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Beside a rail the scene keeps the page, poster and all, under the status bar.
            if (poster != null && !past && top > 0.dp) StatusBarOver(poster.field)
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(Sizes.listColumn),
                state = gridState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .then(if (bottomBar != null) Modifier.fadeWhenMoreBelow(gridState) else Modifier),
                contentPadding = PaddingValues(
                    top = if (poster == null) top else 0.dp,
                    bottom = if (under) Spacing.space24 + foot else Spacing.space24,
                ),
            ) {
                item(key = "title", span = StaggeredGridItemSpan.FullLine) {
                    // One item with the title: an item of its own that came once the page had loaded would land
                    // above what the grid already shows, scrolled up under the status bar.
                    Column {
                        eyebrow?.invoke()
                        PosterOrTitle(poster, top) { TitleBar(title, navigation = navigation ?: {}, actions = actions) }
                    }
                }
                header?.let { item(key = "tab-header", span = StaggeredGridItemSpan.FullLine) { it() } }
                content()
            }
            bottomBar?.let { PinnedFoot(it) }
        }
        val scrolled by remember(gridState) { derivedStateOf { gridState.canScrollBackward } }
        StatusBarCover(poster?.field, scrolled, past, Modifier.align(Alignment.TopCenter))
    }
}

/**
 * What is behind the status bar on a page that opens on a poster's [field]: the poster itself until it is [scrolled],
 * then its colour, so its words go up behind that and not through the clock, and once it is [past] the page's floor.
 */
@Composable
private fun StatusBarCover(field: Field?, scrolled: Boolean, past: Boolean, modifier: Modifier = Modifier) {
    when {
        field == null || past -> StatusBarProtection(modifier)
        scrolled -> StatusBarProtection(modifier, field.fill)
    }
}

/** What a grid opens on: its [poster], under the status bar's [top], or with none its [title]. */
@Composable
private fun PosterOrTitle(poster: Poster?, top: Dp, title: @Composable () -> Unit) {
    if (poster == null) title() else poster.content(PaddingValues(top = top))
}

/** Whether the grid's first item has scrolled up out of what is under the first [bar] pixels. */
private fun LazyStaggeredGridState.firstIsAbove(bar: Int): Boolean {
    val first = layoutInfo.visibleItemsInfo.firstOrNull() ?: return false
    return first.index > 0 || first.offset.y + first.size.height <= bar
}

/** What stays under a page's grid, [content] clear of the gesture bar and ruled off from what scrolls behind it. */
@Composable
private fun PinnedFoot(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(BellcrushTheme.palette.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(color = BellcrushTheme.palette.line, thickness = Sizes.hairline)
        content()
    }
}

/**
 * A page that opens on a [poster] and scrolls with it, one that is no grid of tiles ([TabGrid] is for those): the
 * finish of a workout or a session. The status bar's icons go by the poster's [field] until it has scrolled up from
 * behind them, and nothing that scrolls by runs into them ([StatusBarCover]).
 */
@Composable
fun PosterScroll(
    field: Field,
    poster: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val bar = WindowInsets.statusBars.untaken().getTop(LocalDensity.current)
    var posterHeight by remember { mutableIntStateOf(Int.MAX_VALUE) }
    val past by remember(bar) { derivedStateOf { bar > 0 && scroll.value + bar >= posterHeight } }
    if (!past) StatusBarOver(field)
    Box(modifier) {
        Column(Modifier.fillMaxSize().fadeWhenMoreBelow(scroll).verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().onSizeChanged { posterHeight = it.height }) { poster() }
            content()
        }
        val scrolled by remember { derivedStateOf { scroll.value > 0 } }
        StatusBarCover(field, scrolled, past, Modifier.align(Alignment.TopCenter))
    }
}

/**
 * The page's floor behind the status bar, so its icons stay legible as content scrolls up to it: solid, as every edge
 * in the app is, for a white control scrolling by showed through one that faded.
 * Draws nothing when the window has no status bar inset (desktop, headless tests).
 */
@Composable
fun StatusBarProtection(
    modifier: Modifier = Modifier,
    color: Color = BellcrushTheme.palette.background,
) {
    val top = WindowInsets.statusBars.untaken().asPaddingValues().calculateTopPadding()
    if (top > 0.dp) Spacer(modifier.fillMaxWidth().height(top).background(color))
}
