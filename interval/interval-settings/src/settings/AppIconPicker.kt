package dev.justinsmith.bellcrush.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.platform.AppIcon
import dev.justinsmith.bellcrush.settings.resources.Res
import dev.justinsmith.bellcrush.settings.resources.settings_app_icon
import dev.justinsmith.bellcrush.settings.resources.settings_app_icon_closes
import dev.justinsmith.bellcrush.settings.resources.settings_app_icon_hint
import dev.justinsmith.bellcrush.settings.resources.settings_app_icon_kettlebell
import dev.justinsmith.bellcrush.settings.resources.settings_app_icon_ring
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.Squircle
import dev.justinsmith.bellcrush.ui.Tilt
import dev.justinsmith.bellcrush.ui.bell.AppMark
import dev.justinsmith.bellcrush.ui.rememberTilt
import dev.justinsmith.bellcrush.ui.sheen
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.bellcrush.ui.tilting
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The app's icons to pick from, as a card's row: each as the Home Screen shows it, a squircle that leans under the
 * finger with a sheen sliding over it ([tilting], [sheen]), the one worn ([selected]) ringed in the accent and
 * ticked by its name. Where picking one closes the app ([closesApp], Android's way), a pill under them says so
 * before anything is picked; the screen still asks as one is. A radio group named by the row's title, each card
 * found and read by its icon's name.
 */
@Composable
internal fun AppIconPicker(
    selected: AppIcon,
    closesApp: Boolean,
    onSelect: (AppIcon) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(Res.string.settings_app_icon)
    Column(
        modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(title, style = BellcrushTheme.type.label, color = BellcrushTheme.palette.text)
            Text(
                stringResource(Res.string.settings_app_icon_hint),
                style = BellcrushTheme.type.meta,
                color = BellcrushTheme.palette.textDim,
            )
        }
        Row(
            Modifier.selectableGroup().semantics { contentDescription = title },
            horizontalArrangement = Arrangement.spacedBy(Spacing.space16),
        ) {
            AppIcon.entries.forEach { icon ->
                AppIconCard(icon, selected = icon == selected, onSelect = { onSelect(icon) })
            }
        }
        if (closesApp) ClosesAppPill()
    }
}

/** One icon as a card over its name: tapped, it is picked; pressed, it leans by [tilt]. */
@Composable
private fun AppIconCard(
    icon: AppIcon,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    tilt: Tilt = rememberTilt(),
) {
    val palette = BellcrushTheme.palette
    val haptics = LocalHapticFeedback.current
    val ring by animateColorAsState(
        if (selected) palette.accent else Color.Transparent,
        tween(Motion.STATE_MILLIS),
        label = "iconRing",
    )
    val name by animateColorAsState(
        if (selected) palette.text else palette.textDim,
        tween(Motion.STATE_MILLIS),
        label = "iconName",
    )
    Column(
        modifier
            .clip(Corners.tile)
            .selectable(selected = selected, role = Role.RadioButton) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onSelect()
            }
            .padding(Spacing.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        Box(
            Modifier
                .tilting(tilt)
                .border(IntervalSizes.appIconRing, ring, Squircle)
                .padding(IntervalSizes.appIconRing + IntervalSizes.appIconRingGap)
                .size(IntervalSizes.appIconCard)
                .clip(Squircle)
                .sheen(tilt),
        ) {
            AppMark(Modifier.fillMaxSize(), flat = icon == AppIcon.Ring)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.space4),
        ) {
            if (selected) {
                Icon(
                    BellcrushIcons.Check,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(IntervalSizes.appIconCheck),
                )
            }
            Text(stringResource(icon.labelRes), style = BellcrushTheme.type.label, color = name)
        }
    }
}

/** Says, before an icon is picked, that picking one closes the app: quiet, on the card, under the icons. */
@Composable
private fun ClosesAppPill(modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    Row(
        modifier
            .clip(Corners.full)
            .background(palette.surfaceVariant)
            .padding(horizontal = Spacing.space12, vertical = Spacing.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        Box(Modifier.size(Sizes.coachDot).clip(Corners.full).background(palette.accent))
        Text(
            stringResource(Res.string.settings_app_icon_closes),
            style = BellcrushTheme.type.caption,
            color = palette.textDim,
        )
    }
}

internal val AppIcon.labelRes: StringResource
    get() = when (this) {
        AppIcon.Kettlebell -> Res.string.settings_app_icon_kettlebell
        AppIcon.Ring -> Res.string.settings_app_icon_ring
    }

/** The picker as Android has it, the pill under it, then the cards leaning each way a finger would press them. */
@PreviewFormFactors
@Composable
private fun AppIconPickerPreview() {
    BellcrushTheme {
        Column(Modifier.padding(Spacing.space16), verticalArrangement = Arrangement.spacedBy(Spacing.space12)) {
            ListCard { AppIconPicker(AppIcon.Kettlebell, closesApp = true, onSelect = {}) }
            ListCard {
                Row(Modifier.padding(Spacing.space16), horizontalArrangement = Arrangement.spacedBy(Spacing.space16)) {
                    AppIconCard(AppIcon.Kettlebell, selected = false, onSelect = {
                    }, tilt = rememberTilt(Offset(1f, 1f)))
                    AppIconCard(AppIcon.Ring, selected = true, onSelect = {}, tilt = rememberTilt(Offset(-1f, -1f)))
                }
            }
        }
    }
}
