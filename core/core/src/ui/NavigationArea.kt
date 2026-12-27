package dev.justinsmith.bellcrush.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuite
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.scene.SceneInfo
import androidx.navigationevent.NavigationEventHistory
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.transform

/**
 * The navigation area: the bar along a phone's foot or the rail along a wider window's start. It lies over the
 * pages rather than beside them, so NavDisplay always fills the window and a page lays out once, at its size,
 * whatever the area does. A tab's scene keeps the area's room clear itself ([tabScenes]) by [thickness], the
 * size the area last laid out at, so the room stays while the area is on its way or away: the tab under a push
 * holds still as the area slides off ([NavigationAreaBar]).
 */
@Stable
class NavigationArea internal constructor(type: NavigationSuiteType) {
    /** The bar or the rail, by the window's size alone. Whether it shows is [NavigationAreaBar]'s `visible`. */
    var type: NavigationSuiteType by mutableStateOf(type)
        internal set

    val bar: Boolean get() = type == NavigationSuiteType.NavigationBar

    /** The bar's height or the rail's width in px as it last laid out, the system inset on its side included. */
    var thickness: Int by mutableIntStateOf(0)
        internal set

    /** The area's own room, read in layout: see [AreaRoom]. */
    private val room = AreaRoom(this)

    /**
     * What a tab's scene keeps inside: on a phone ([bar]), the horizontal safe area and the bar's own height
     * (leaving the top status bar open so [TabGrid] draws its poster and scrolls content edge-to-edge behind it);
     * on a wider window with a rail, the top and end safe areas plus the rail's width: the status bar's clock is over
     * the rail there and its icons over the page, so neither may be over a poster, and the page runs on under the
     * gesture bar.
     */
    @Composable
    fun tabInsets(): WindowInsets = if (bar) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).add(room)
    } else {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End).add(room)
    }
}

/**
 * [area]'s [NavigationArea.thickness] as insets: the bar's along the foot, the rail's along the start. Read as the
 * padding is measured, not as it is composed, so the area laying out at a new size (written from its
 * `onSizeChanged`, in layout) lays the tabs out again and recomposes none of them.
 */
private class AreaRoom(private val area: NavigationArea) : WindowInsets {
    override fun getBottom(density: Density): Int = if (area.bar) area.thickness else 0

    override fun getTop(density: Density): Int = 0

    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int =
        if (!area.bar && layoutDirection == LayoutDirection.Ltr) area.thickness else 0

    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int =
        if (!area.bar && layoutDirection == LayoutDirection.Rtl) area.thickness else 0
}

/** The window's [NavigationArea], of [type]: one instance, following the type as the window resizes. */
@Composable
fun rememberNavigationArea(type: NavigationSuiteType): NavigationArea {
    val area = remember { NavigationArea(type) }
    if (area.type != type) area.type = type
    return area
}

/**
 * NavDisplay's scene decorator: a scene showing a tab, alone or with a page beside it, lays out inside [this]
 * area's [NavigationArea.tabInsets] and consumes them, so its pages see none, for as long as it is on the
 * screen. Any other scene fills the window and keeps inside the safe area itself. Remember the one instance:
 * NavDisplay keeps the scenes it has built, so a scene reads the area through its state rather than a new
 * strategy.
 */
fun <T : Any> NavigationArea.tabScenes(): SceneDecoratorStrategy<T> = SceneDecoratorStrategy { scene ->
    if (scene.entries.any { it.isTab }) TabScene(scene, this@tabScenes) else scene
}

/** What a tab's scene keeps clear of itself, so its pages needn't: nothing for a page that has the window. */
private val LocalTakenInsets = compositionLocalOf { WindowInsets() }

/**
 * What is left of these insets to keep clear of. A modifier knows what those around it have taken; insets read as
 * padding (`asPaddingValues`) do not, and a page under a tab that reads them so keeps clear of the system twice.
 */
@Composable
fun WindowInsets.untaken(): WindowInsets = exclude(LocalTakenInsets.current)

/** [inner] inside [area]'s insets. A data class: NavDisplay tells scenes apart by `==`, their class and key. */
private data class TabScene<T : Any>(val inner: Scene<T>, val area: NavigationArea) : Scene<T> {
    override val key: Any get() = inner.key
    override val entries: List<NavEntry<T>> get() = inner.entries
    override val previousEntries: List<NavEntry<T>> get() = inner.previousEntries
    override val metadata: Map<String, Any> get() = inner.metadata
    override val content: @Composable () -> Unit = {
        val insets = area.tabInsets()
        CompositionLocalProvider(LocalTakenInsets provides insets) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(insets).consumeWindowInsets(insets)) { inner.content() }
        }
    }
}

/**
 * The area over the pages' edge: the bar along the window's foot, or the rail along its start, with [items]
 * in it. As [visible] turns false it slides off its edge and fades, in step with the page pushed over its tab,
 * and comes back the same way as the tab returns; the pages under it never move. A back swipe that would
 * return to a tab brings it in with the finger, as far as the swipe has come, and lets it go again if the
 * swipe is let go. The bar is a last row of tiles, a seam between it and the page.
 */
@Composable
fun NavigationAreaBar(
    area: NavigationArea,
    visible: Boolean,
    modifier: Modifier = Modifier,
    items: @Composable () -> Unit,
) {
    val bar = area.bar
    // The rail leaves toward the start: left in LTR, right in RTL.
    val start = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1 else -1
    val shown = rememberUpdatedState(visible)
    val swipe = rememberBackSwipeToTab()
    val state = remember { SeekableTransitionState(visible) }
    LaunchedEffect(state) {
        snapshotFlow { shown.value to swipe.value }.collectLatest { (target, fraction) ->
            if (!target && fraction != null) {
                // Seek the time at which the slide stands as far in as the swipe has come, so the area tracks the
                // finger, and letting go carries on from there.
                state.seekTo(EnterEasing.inverse(fraction), targetState = true)
            } else {
                state.animateTo(target)
            }
        }
    }
    rememberTransition(state, label = "navigationArea").AnimatedVisibility(
        visible = { it },
        modifier = modifier,
        enter = fadeIn(areaFade()) +
            (if (bar) slideInVertically(areaSlide()) { it } else slideInHorizontally(areaSlide()) { it * start }),
        exit = fadeOut(areaFade()) +
            (if (bar) slideOutVertically(areaSlide()) { it } else slideOutHorizontally(areaSlide()) { it * start }),
    ) {
        if (bar) {
            TabRow(Modifier.onSizeChanged { area.thickness = it.height }, items)
        } else {
            NavigationSuite(
                navigationSuiteType = area.type,
                modifier = Modifier.onSizeChanged { area.thickness = it.width },
                colors = navigationSuiteColors(),
                content = items,
            )
        }
    }
}

/**
 * How far a back swipe that NavDisplay would answer by returning to a tab's scene has come, from 0 to 1, or
 * null while there is no such swipe: a state the area reads in its effect, so a swipe's every move recomposes
 * nothing.
 */
@Composable
private fun rememberBackSwipeToTab(): State<Float?> {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    return produceState<Float?>(null, dispatcher) {
        dispatcher ?: return@produceState
        combine(dispatcher.transitionState, dispatcher.history, ::swipeToTab).collect { value = it }
    }
}

/**
 * How far [gesture] has come toward a tab's scene. The dispatcher's [history] is the active handler's: a sheet's
 * or a dialog's names no scene, and a swipe toward any other page leaves the area where it is.
 */
private fun swipeToTab(gesture: NavigationEventTransitionState, history: NavigationEventHistory): Float? {
    val swipe = gesture as? NavigationEventTransitionState.InProgress ?: return null
    if (swipe.direction != NavigationEventTransitionState.TRANSITIONING_BACK) return null
    val back = history.mergedHistory.getOrNull(history.currentIndex - 1) as? SceneInfo<*> ?: return null
    return if (back.scene.entries.any { it.isTab }) swipe.latestEvent.progress else null
}

/** The time at which this easing's move stands at [value], found by bisection: easings only ever climb. */
private fun Easing.inverse(value: Float): Float {
    var low = 0f
    var high = 1f
    repeat(INVERSE_STEPS) {
        val mid = (low + high) / 2
        if (transform(mid) < value) low = mid else high = mid
    }
    return (low + high) / 2
}

/** Halvings enough to place the time within a frame of the full move. */
private const val INVERSE_STEPS = 16

/** The page's own pace and easing, so the area and the page move as one. */
private fun <T> areaSlide() = tween<T>(Motion.PAGE_MILLIS, easing = EnterEasing)

private fun areaFade() = tween<Float>(Motion.PAGE_MILLIS, easing = StandardEasing)

/** The bar's [items], each an equal share of the window's width, down to its foot. */
@Composable
private fun TabRow(modifier: Modifier = Modifier, items: @Composable () -> Unit) {
    val palette = BellcrushTheme.palette
    Layout(
        content = items,
        modifier = modifier
            .fillMaxWidth()
            .background(palette.background)
            .padding(top = Sizes.seam)
            .background(palette.surface)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) { measurables, constraints ->
        val count = measurables.size.coerceAtLeast(1)
        val edges = List(count + 1) { constraints.maxWidth * it / count }
        val height = measurables.maxOfOrNull { it.minIntrinsicHeight(constraints.maxWidth / count) } ?: 0
        val placed = measurables.mapIndexed { i, item ->
            item.measure(Constraints.fixed(edges[i + 1] - edges[i], height))
        }
        layout(constraints.maxWidth, height) { placed.forEachIndexed { i, item -> item.placeRelative(edges[i], 0) } }
    }
}

/**
 * One tab of the bar: its [icon] over its [label], on a slab of ink while it is [selected].
 */
@Composable
fun TabTile(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val spec = tween<Color>(Motion.STATE_MILLIS, easing = StandardEasing)
    val fill by animateColorAsState(if (selected) palette.accent else palette.surface, spec, label = "tab")
    val ink by animateColorAsState(if (selected) palette.onAccent else palette.textDim, spec, label = "tabInk")
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .drawBehind { drawRect(fill) }
            .selectable(selected, interaction, LocalIndication.current, role = Role.Tab, onClick = onClick)
            .pressScale(interaction)
            .heightIn(min = Sizes.tabRow)
            .padding(horizontal = Spacing.space4, vertical = Spacing.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.space4, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(Sizes.icon))
        Text(label, style = BellcrushTheme.type.caption, color = ink, maxLines = 1, softWrap = false)
    }
}
