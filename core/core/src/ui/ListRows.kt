package dev.justinsmith.bellcrush.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composeunstyled.Thumb
import com.composeunstyled.Track
import com.composeunstyled.UnstyledSwitch
import dev.justinsmith.bellcrush.ui.bell.BellThumb
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

/**
 * How far in a row's words stand: a tile's padding, or nothing on a sheet, whose own padding they are on already, so
 * a sheet's labels, rows and buttons share one edge.
 */
val LocalRowInset = staticCompositionLocalOf { Spacing.space16 }

/** The label over a group of list rows: "Built-in", "Today", "Cues", with an optional leading [icon]. */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier, icon: DrawableResource? = null) {
    val labelModifier = modifier.padding(start = LocalRowInset.current, top = Spacing.space24, bottom = Spacing.space8)
    if (icon == null) {
        Text(
            text,
            style = BellcrushTheme.type.section,
            color = BellcrushTheme.palette.text,
            modifier = labelModifier.semantics { heading() },
        )
    } else {
        Row(
            labelModifier.semantics(mergeDescendants = true) { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
        ) {
            Icon(
                vectorResource(icon),
                contentDescription = null,
                tint = BellcrushTheme.palette.text,
                modifier = Modifier.size(Sizes.iconInline),
            )
            Text(text, style = BellcrushTheme.type.section, color = BellcrushTheme.palette.text)
        }
    }
}

/**
 * A card holding a group of rows, separated by [RowDivider]s. On a sheet, which is the card's own surface,
 * it takes the [fill] of the sheet's fields instead, so it still stands out.
 */
@Composable
fun ListCard(
    modifier: Modifier = Modifier,
    fill: Color = BellcrushTheme.palette.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val inset = if (fill == BellcrushTheme.palette.surface) LocalRowInset.current else Spacing.space16
    CompositionLocalProvider(LocalRowInset provides inset) {
        Column(modifier.fillMaxWidth().tile(fill = fill), content = content)
    }
}

/**
 * One row of a [ListCard] that a lazy list lays out a row at a time: the card's fill, and its corners on the
 * [first] row's top and the [last] row's bottom, so the rows together look as one card does.
 */
fun Modifier.cardRow(first: Boolean, last: Boolean, fill: Color): Modifier {
    val top = if (first) Radius.tile else 0.dp
    val bottom = if (last) Radius.tile else 0.dp
    return fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)).background(fill)
}

/** The hairline between rows in a [ListCard], inset from the leading edge. */
@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier.padding(start = LocalRowInset.current), color = BellcrushTheme.palette.line)
}

/**
 * A row that leads on, to another screen, a sheet or the system's own (its share sheet, a file picker): a
 * [title] with an optional [subtitle], and a chevron saying so. The row itself is the button, which
 * [onClickLabel] names where the title alone doesn't say what a tap does; the chevron is drawn, not read.
 */
@Composable
fun LinkRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null,
    figure: String? = null,
) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val inset = LocalRowInset.current
    val under = isLargeText()
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.listRow)
            .clickable(
                interaction,
                LocalIndication.current,
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick,
            )
            // After the ripple, so the content shrinks while the ripple keeps the card's full width.
            .pressScale(interaction)
            .padding(start = inset, end = minOf(inset, Spacing.space12), top = Spacing.space8, bottom = Spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = BellcrushTheme.type.label, color = palette.text)
            if (subtitle != null) Text(subtitle, style = BellcrushTheme.type.meta, color = palette.textDim)
            if (figure != null && under) Text(figure, style = BellcrushTheme.type.value, color = palette.text)
        }
        if (figure != null && !under) Text(figure, style = BellcrushTheme.type.value, color = palette.text)
        Icon(
            BellcrushIcons.Chevron,
            contentDescription = null,
            tint = palette.textDim,
            modifier = Modifier.size(Sizes.icon),
        )
    }
}

/**
 * A row that switches a setting: a [title], an optional [subtitle], an optional [note] under it in the accent (why
 * it is offered), and a switch drawing [checked]. When not [enabled] (a setting that cannot apply right now) the
 * whole row dims and takes no touch.
 */
@Composable
fun ToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    note: String? = null,
) {
    val palette = BellcrushTheme.palette
    val haptics = LocalHapticFeedback.current
    // On, the coach is up and about on black; on a page that is black already, it is the black bell on its own paint.
    val paint = CoachLight.paint
    val dark = palette.accent.luminance() > HALF
    val awake = if (dark) palette.onAccent else paint
    // The track's colour follows the thumb across, rather than jumping ahead of it.
    val track by animateColorAsState(
        if (checked) (if (dark) paint else palette.accent) else palette.line,
        tween(Motion.STATE_MILLIS, easing = StandardEasing),
        label = "track",
    )
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.listRow)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Switch,
            ) { on ->
                haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onToggle()
            }
            // After the ripple, so the content shrinks while the ripple keeps the card's full width.
            .pressScale(interaction)
            .alpha(if (enabled) 1f else Opacity.DISABLED)
            .padding(horizontal = LocalRowInset.current, vertical = Spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = BellcrushTheme.type.label, color = palette.text)
            if (subtitle != null) Text(subtitle, style = BellcrushTheme.type.meta, color = palette.textDim)
            if (note != null) Text(note, style = BellcrushTheme.type.meta, color = palette.accent)
        }
        SwitchMark(checked, track, if (checked) awake else palette.textDim)
    }
}

/**
 * A [ToggleRow] pressed into a [field], for a choice that goes with the action under it: everything in the field's own
 * ink.
 */
@Composable
fun FieldToggle(
    title: String,
    subtitle: String?,
    checked: Boolean,
    field: Field,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val track by animateColorAsState(
        if (checked) field.ink else field.inset,
        tween(Motion.STATE_MILLIS, easing = StandardEasing),
        label = "track",
    )
    Row(
        modifier
            .fillMaxWidth()
            .clip(Corners.control)
            .background(field.inset)
            .heightIn(min = Sizes.listRow)
            .toggleable(value = checked, role = Role.Switch) { on ->
                haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onToggle()
            }
            .padding(horizontal = Spacing.space16, vertical = Spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = BellcrushTheme.type.label, color = field.ink)
            if (subtitle != null) Text(subtitle, style = BellcrushTheme.type.meta, color = field.dim)
        }
        SwitchMark(checked, track, if (checked) field.onInk else field.ink)
    }
}

/**
 * A switch as its row draws it, the coach for a thumb ([BellThumb]): the row owns the toggle and its semantics, and
 * only shows the state.
 */
@Composable
private fun SwitchMark(checked: Boolean, track: Color, thumb: Color) {
    UnstyledSwitch(checked = checked, onCheckedChange = null) {
        Track(
            Modifier
                .size(Sizes.switchWidth, Sizes.switchHeight)
                .clip(Corners.full)
                .drawBehind { drawRect(track) }
                .padding((Sizes.switchHeight - Sizes.switchThumb) / 2),
        ) {
            Thumb(Modifier.size(Sizes.switchThumb)) {
                BellThumb(checked, thumb, track, Modifier.fillMaxSize())
            }
        }
    }
}

/** A colour lighter than this is a light one. */
private const val HALF = 0.5f

/**
 * What a list shows before it has anything: an [icon], a [title] and
 * a line of [text] saying what will appear, centred in whatever card holds it. It rises in as the
 * list would have.
 */
@Composable
fun EmptyState(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    AnimatedVisibility(rememberEntrance(), modifier, enter = risingEnter()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.space24, vertical = Spacing.space32),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.space4),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = palette.text,
                modifier = Modifier.padding(bottom = Spacing.space8).size(Sizes.emptyIcon),
            )
            Text(title, style = BellcrushTheme.type.section, color = palette.text, textAlign = TextAlign.Center)
            Text(text, style = BellcrushTheme.type.body, color = palette.textDim, textAlign = TextAlign.Center)
        }
    }
}
