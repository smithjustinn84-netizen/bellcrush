package dev.justinsmith.bellcrush.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay

/**
 * A stepper button that repeats while held: one step on tap, then a fast run after a short hold.
 * Every step ticks under the thumb, so a held run can be counted without looking. On a [field] it is pressed into it,
 * in the field's own ink.
 */
@Composable
fun RepeatButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
    field: Field? = null,
) {
    val palette = BellcrushTheme.palette
    val ink = field?.ink ?: palette.text
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val step by rememberUpdatedState {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        onStep()
    }
    // Set once the hold starts repeating, so the click that ends the hold doesn't add one more step.
    // Cleared on every new press or cancelled press: a hold that ends without a click (dragged off,
    // or the field hit its limit) must not swallow the next tap.
    var repeated by remember { mutableStateOf(false) }
    LaunchedEffect(interaction) {
        interaction.interactions.collect {
            if (it is PressInteraction.Press || it is PressInteraction.Cancel) repeated = false
        }
    }
    LaunchedEffect(pressed, enabled) {
        if (pressed && enabled) {
            delay(Motion.STEPPER_HOLD_MILLIS)
            repeated = true
            while (true) {
                step()
                delay(Motion.STEPPER_REPEAT_MILLIS)
            }
        }
    }
    Box(
        modifier
            .size(Sizes.stepper)
            .surfaceButton(
                interaction,
                Corners.control,
                field?.inset ?: palette.surfaceVariant,
                enabled = enabled,
                onClick = {
                    if (!repeated) step()
                    repeated = false
                },
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StepGlyph(plus = symbol == "+", if (enabled) ink else ink.copy(alpha = Opacity.DISABLED_GLYPH))
    }
}

/** A − or a +, drawn as heavy as the numbers it steps: the tall face's own are cut too small to aim a thumb at. */
@Composable
private fun StepGlyph(plus: Boolean, ink: Color) {
    Spacer(
        Modifier.size(Sizes.stepGlyph).drawBehind {
            val line = Sizes.stepGlyphStroke.toPx()
            drawRect(ink, Offset(0f, (size.height - line) / 2), Size(size.width, line))
            // In two pieces, so a glyph drawn part clear isn't darker where they cross.
            if (plus) {
                val arm = (size.height - line) / 2
                drawRect(ink, Offset((size.width - line) / 2, 0f), Size(line, arm))
                drawRect(ink, Offset((size.width - line) / 2, size.height - arm), Size(line, arm))
            }
        },
    )
}

/** One of a dialog's equal-width actions: the confirming one in accent (or danger), the other on a quiet fill. */
@Composable
fun RowScope.DialogButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    ModalButton(
        text = text,
        onClick = onClick,
        primary = primary,
        padding = Spacing.space12,
        haptic = when {
            primary && destructive -> HapticFeedbackType.Reject
            primary -> HapticFeedbackType.Confirm
            else -> null
        },
        modifier = modifier.weight(1f),
        destructive = primary && destructive,
    )
}

/**
 * A full-width accent button for a sheet's confirming action. It confirms under the thumb. One of a [paired]
 * two, side by side with a [SecondaryButton] that is too, wears the smaller type both share and keeps less room
 * at its sides, so two words stay on a line in half a phone's width and the two stand the same height.
 */
@Composable
fun AccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    paired: Boolean = false,
) {
    ModalButton(
        text = text,
        onClick = onClick,
        primary = true,
        padding = if (paired) Spacing.space12 else Spacing.space24,
        haptic = HapticFeedbackType.Confirm,
        modifier = modifier,
        enabled = enabled,
    )
}

/**
 * A full-width button on a quiet fill for a sheet's second action, under the accent one; [paired], beside it
 * (see [AccentButton]).
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    paired: Boolean = false,
) {
    ModalButton(
        text = text,
        onClick = onClick,
        primary = false,
        padding = if (paired) Spacing.space12 else Spacing.space24,
        haptic = if (destructive) HapticFeedbackType.Reject else null,
        modifier = modifier,
        enabled = enabled,
        destructive = destructive,
    )
}

/**
 * A borderless action in the text's ink, which tells it from the dim lines of description it often sits by, for
 * the quiet choices of a sheet: Cancel, Edit, Delete. With [expanded]
 * it opens and closes what sits under it (a library's Filters): a chevron points down while closed and flips up
 * while open, and a screen reader hears which. In a [TitleBar] its words stand level with the title, as an
 * [IconAction]'s glyph does.
 */
@Composable
fun QuietTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean? = null,
    destructive: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val palette = BellcrushTheme.palette
    val ink = if (destructive) palette.danger else palette.text
    val haptic = if (destructive) HapticFeedbackType.Reject else null
    Row(
        modifier
            .heightIn(min = Sizes.pillHeight)
            .surfaceButton(interaction, Corners.control, Color.Transparent, onClick, haptic = haptic)
            .then(
                when (expanded) {
                    null -> Modifier

                    true -> Modifier.semantics {
                        collapse {
                            onClick()
                            true
                        }
                    }

                    false -> Modifier.semantics {
                        expand {
                            onClick()
                            true
                        }
                    }
                },
            )
            .padding(start = Spacing.space16, end = if (expanded == null) Spacing.space16 else Spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded == null) {
            Arrangement.spacedBy(Spacing.space4, Alignment.CenterHorizontally)
        } else {
            Arrangement.spacedBy(Spacing.space4)
        },
    ) {
        Text(
            text,
            style = BellcrushTheme.type.label,
            color = ink,
            modifier = Modifier.offset(y = LocalTitleBarGlyphShift.current),
        )
        if (expanded != null) {
            val turn by animateFloatAsState(
                if (expanded) CHEVRON_FLIPPED else 0f,
                tween(Motion.STATE_MILLIS, easing = StandardEasing),
                label = "chevron",
            )
            Icon(
                BellcrushIcons.ChevronDown,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(Sizes.icon).graphicsLayer { rotationZ = turn },
            )
        }
    }
}

/** How far [QuietTextButton]'s downward chevron turns to point up when expanded. */
private const val CHEVRON_FLIPPED = 180f

/** The button recipe dialogs and sheets share: a slab of ink (or danger) when [primary], a quiet fill otherwise. */
@Composable
private fun ModalButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean,
    padding: Dp,
    haptic: HapticFeedbackType?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val palette = BellcrushTheme.palette
    val fill = when {
        primary && destructive -> palette.danger
        primary -> palette.accent
        else -> palette.surfaceVariant
    }
    val ink = when {
        primary && destructive -> palette.onDanger
        primary -> palette.onAccent
        destructive -> palette.danger
        else -> palette.text
    }
    Slab(text, onClick, fill, ink, modifier, enabled = enabled, haptic = haptic, padding = padding)
}

/**
 * A button: a slab of [fill] cut square, [text] in the wide face across it. It fills the width it is given and says
 * its words whole, on two lines where one won't hold them, and smaller where one word won't fit ([NameText]).
 */
@Composable
fun Slab(
    text: String,
    onClick: () -> Unit,
    fill: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    haptic: HapticFeedbackType? = null,
    padding: Dp = Spacing.space20,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val shown = if (enabled) 1f else Opacity.DISABLED
    Row(
        modifier
            .heightIn(min = Sizes.save)
            .surfaceButton(
                interaction,
                Corners.control,
                fill.copy(alpha = fill.alpha * shown),
                onClick,
                enabled = enabled,
                haptic = haptic,
            )
            .padding(horizontal = padding, vertical = Spacing.space8),
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = ink.copy(alpha = shown)) }
        NameText(text, BellcrushTheme.type.button.copy(textAlign = TextAlign.Center), color = ink.copy(alpha = shown))
    }
}

/** A [Slab] on a [field]: its ink, so it is the loudest thing there, or pressed into it when it is [quiet]. */
@Composable
fun FieldSlab(
    text: String,
    onClick: () -> Unit,
    field: Field,
    modifier: Modifier = Modifier,
    quiet: Boolean = false,
    haptic: HapticFeedbackType? = null,
    icon: ImageVector? = null,
) = Slab(
    text,
    onClick,
    // Solid, so that nothing of a stage behind it shows through.
    fill = if (quiet) field.inset.compositeOver(field.fill) else field.ink,
    ink = if (quiet) field.ink else field.onInk,
    modifier = modifier,
    haptic = haptic,
    icon = icon,
)

/** A way out on a [field], quieter than a slab: [text] alone, as tall to the thumb as a button. */
@Composable
fun FieldLink(text: String, onClick: () -> Unit, field: Field, modifier: Modifier = Modifier) {
    Box(
        modifier
            .heightIn(min = Sizes.pillHeight)
            .clip(Corners.control)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.space16),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = BellcrushTheme.type.button, color = field.ink) }
}

/**
 * What every tappable surface shares: it shrinks while pressed ([pressScale]), is clipped to [shape] on
 * [fill], and takes the tap with the app's indication, as [role]. Size, border and contents are the caller's. A
 * control that commits something passes the [haptic] it answers the tap with: Confirm for a save or a start, Reject
 * for a destructive action, a tick for a pick or a step, the toggle pair for a switch; one that only navigates or
 * cancels passes none.
 */
@Composable
fun Modifier.surfaceButton(
    interaction: MutableInteractionSource,
    shape: Shape,
    fill: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClickLabel: String? = null,
    haptic: HapticFeedbackType? = null,
): Modifier {
    val haptics = LocalHapticFeedback.current
    return (if (enabled) pressScale(interaction) else this)
        .clip(shape)
        .background(fill)
        .clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = {
                haptic?.let(haptics::performHapticFeedback)
                onClick()
            },
        )
}
