package dev.justinsmith.bellcrush.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.resources.Res
import dev.justinsmith.bellcrush.resources.common_joined
import dev.justinsmith.bellcrush.resources.licenses_fonts
import dev.justinsmith.bellcrush.resources.licenses_hide
import dev.justinsmith.bellcrush.resources.licenses_libraries
import dev.justinsmith.bellcrush.resources.licenses_show
import dev.justinsmith.bellcrush.resources.licenses_title
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.EnterEasing
import dev.justinsmith.bellcrush.ui.ExitEasing
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.ScrollPage
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.settleSpring
import dev.justinsmith.bellcrush.ui.surfaceButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/** The licences screen has nothing to resolve; this keeps the route and screen split every screen has. */
@Composable
fun LicensesRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    LicensesScreen(onBack = onBack, modifier = modifier)
}

/**
 * Every font and library the app ships with, each with its licence and copyright holder. A row with
 * a licence text opens to show it in full, under the row.
 */
@Composable
fun LicensesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    ScrollPage(stringResource(Res.string.licenses_title), modifier = modifier, navigation = { BackAction(onBack) }) {
        CreditList(stringResource(Res.string.licenses_fonts), fontCredits, Modifier.seam())
        CreditList(stringResource(Res.string.licenses_libraries), libraryCredits)
    }
}

@Composable
private fun CreditList(title: String, credits: List<Credit>, modifier: Modifier = Modifier) {
    TitledTile(title, modifier) {
        credits.forEachIndexed { index, credit ->
            if (index > 0) RowDivider()
            CreditRow(credit)
        }
    }
}

/**
 * A credit's name over its licence and holder. When the licence has a text, the row opens to show it,
 * its chevron turning to point the way, and the text unfolds beneath.
 */
@Composable
private fun CreditRow(credit: Credit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    var expanded by rememberSaveable { mutableStateOf(false) }
    val file = credit.file
    val licenseName = stringResource(credit.license.nameRes)
    val line = credit.holder?.let { stringResource(Res.string.common_joined, licenseName, it) } ?: licenseName
    val turn by animateFloatAsState(if (expanded) CHEVRON_OPEN_DEGREES else 0f, settleSpring(), label = "chevron")
    val reducedMotion = prefersReducedMotion()
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.listRow)
                .then(if (file != null) Modifier.creditToggle(expanded) { expanded = !expanded } else Modifier)
                .padding(start = Spacing.space16, end = Spacing.space12, top = Spacing.space8, bottom = Spacing.space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
        ) {
            Column(Modifier.weight(1f)) {
                Text(credit.name, style = BellcrushTheme.type.label, color = palette.text)
                Text(line, style = BellcrushTheme.type.meta, color = palette.textDim)
            }
            if (file != null) {
                Icon(
                    BellcrushIcons.ChevronDown,
                    contentDescription = null,
                    tint = palette.textDim,
                    modifier = Modifier.size(Sizes.icon).graphicsLayer { rotationZ = turn },
                )
            }
        }
        if (file != null) {
            AnimatedVisibility(
                expanded,
                enter = if (reducedMotion) {
                    fadeIn(tween(Motion.CONTENT_MILLIS))
                } else {
                    expandVertically(tween(Motion.CONTENT_MILLIS, easing = EnterEasing)) +
                        fadeIn(tween(Motion.CONTENT_MILLIS))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(Motion.EXIT_MILLIS))
                } else {
                    shrinkVertically(tween(Motion.EXIT_MILLIS, easing = ExitEasing)) +
                        fadeOut(tween(Motion.EXIT_MILLIS))
                },
            ) {
                LicenseText(file)
            }
        }
    }
}

@Composable
private fun Modifier.creditToggle(expanded: Boolean, onToggle: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(if (expanded) Res.string.licenses_hide else Res.string.licenses_show)
    return surfaceButton(interaction, Corners.control, Color.Transparent, onToggle, onClickLabel = label)
        .semantics {
            if (expanded) {
                collapse {
                    onToggle()
                    true
                }
            } else {
                expand {
                    onToggle()
                    true
                }
            }
        }
}

/**
 * The licence as its project wrote it, read from the app's files the first time it is opened and reflowed.
 * Off the main thread: reading a resource only looks as if it suspends (Android reads the asset on the caller),
 * and the reflow runs regular expressions over the whole file.
 */
@Composable
private fun LicenseText(file: String, modifier: Modifier = Modifier) {
    val text by produceState<String?>(initialValue = null, file) {
        value = withContext(Dispatchers.IO) { reflow(Res.readBytes(file).decodeToString()) }
    }
    Text(
        text.orEmpty(),
        style = BellcrushTheme.type.meta,
        color = BellcrushTheme.palette.textDim,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Spacing.space16, end = Spacing.space16, bottom = Spacing.space16),
    )
}

/** An open row's downward chevron flips up. */
private const val CHEVRON_OPEN_DEGREES = 180f

@PreviewFormFactors
@Composable
private fun LicensesScreenPreview() {
    BellcrushTheme {
        LicensesScreen(onBack = {})
    }
}
