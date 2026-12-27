package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import dev.justinsmith.bellcrush.nav.HistoryTab
import dev.justinsmith.bellcrush.nav.Tab
import dev.justinsmith.bellcrush.nav.TodayTab
import dev.justinsmith.bellcrush.resources.Res
import dev.justinsmith.bellcrush.resources.nav_history
import dev.justinsmith.bellcrush.resources.nav_today
import dev.justinsmith.bellcrush.resources.nav_train
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A destination of the bar: one tab, or several the bar shows as one (Train's pillars). */
private data class TabSpec(val tabs: List<Tab>, val label: StringResource, val icon: ImageVector) {
    constructor(tab: Tab, label: StringResource, icon: ImageVector) : this(listOf(tab), label, icon)
}

private val Tabs = listOf(
    TabSpec(TodayTab, Res.string.nav_today, BellcrushIcons.Today),
    TabSpec(TrainPillars, Res.string.nav_train, BellcrushIcons.Bell),
    TabSpec(HistoryTab, Res.string.nav_history, BellcrushIcons.History),
)

/**
 * The tabs as navigation suite items, for whichever bar or rail [type] is showing. Train opens on [pillar], the
 * one of its pillars last shown.
 */
@Suppress("detekt.MultipleEmitters", "detekt.ModifierMissing") // The scaffold's item slot: one item per tab.
@Composable
fun NavigationItems(current: Tab, type: NavigationSuiteType, pillar: Tab, onSelect: (Tab) -> Unit) {
    val palette = BellcrushTheme.palette
    val colors = ShortNavigationBarItemDefaults.colors(
        selectedIconColor = palette.onAccent,
        selectedTextColorTopIconPosition = palette.text,
        selectedTextColorStartIconPosition = palette.text,
        selectedIndicatorColor = palette.accent,
        unselectedIconColor = palette.textDim,
        unselectedTextColor = palette.textDim,
    )
    val haptics = LocalHapticFeedback.current
    Tabs.forEach { spec ->
        val selected = current in spec.tabs
        val label = stringResource(spec.label)
        val select = {
            if (!selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onSelect(spec.tabs.singleOrNull() ?: pillar)
        }
        if (type == NavigationSuiteType.NavigationBar) {
            TabTile(spec.icon, label, selected, select)
        } else {
            NavigationSuiteItem(
                selected = selected,
                onClick = select,
                icon = { Icon(spec.icon, contentDescription = null, modifier = Modifier.size(Sizes.icon)) },
                label = { Text(label, style = BellcrushTheme.type.caption) },
                navigationSuiteType = type,
                colors = colors,
            )
        }
    }
}
