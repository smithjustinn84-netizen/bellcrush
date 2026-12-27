package dev.justinsmith.interval.about

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import dev.justinsmith.interval.platform.AppInfo
import dev.justinsmith.interval.platform.healthStoreName
import dev.justinsmith.interval.platform.prefersReducedMotion
import dev.justinsmith.interval.resources.Res
import dev.justinsmith.interval.resources.about_licenses
import dev.justinsmith.interval.resources.about_licenses_hint
import dev.justinsmith.interval.resources.about_made_by
import dev.justinsmith.interval.resources.about_privacy
import dev.justinsmith.interval.resources.about_privacy_hint
import dev.justinsmith.interval.resources.about_tagline
import dev.justinsmith.interval.resources.about_title
import dev.justinsmith.interval.resources.about_version
import dev.justinsmith.interval.resources.about_version_unknown
import dev.justinsmith.interval.resources.app_name
import dev.justinsmith.interval.ui.AppSizes
import dev.justinsmith.interval.ui.BackAction
import dev.justinsmith.interval.ui.Corners
import dev.justinsmith.interval.ui.IntervalTheme
import dev.justinsmith.interval.ui.LinkRow
import dev.justinsmith.interval.ui.ListCard
import dev.justinsmith.interval.ui.PreviewFormFactors
import dev.justinsmith.interval.ui.RowDivider
import dev.justinsmith.interval.ui.ScrollPage
import dev.justinsmith.interval.ui.Spacing
import dev.justinsmith.interval.ui.bell.MarkBell
import dev.justinsmith.interval.ui.bell.OpeningStage
import dev.justinsmith.interval.ui.bell.stageLight
import dev.justinsmith.interval.ui.tile
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Reads the build's version and binds it to [AboutScreen]. */
@Composable
fun AboutRoute(
    onBack: () -> Unit,
    onShowLicenses: () -> Unit,
    onShowPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val info = koinInject<AppInfo>()
    AboutScreen(
        version = info.version,
        onBack = onBack,
        onShowLicenses = onShowLicenses,
        onShowPrivacy = onShowPrivacy,
        modifier = modifier,
    )
}

/**
 * The app's mark, name and [version] over a short line on what it is, the way to its privacy policy and
 * its licences, and who made it. [version] is null for a build that carries none, which says so instead.
 */
@Composable
fun AboutScreen(
    version: String?,
    onBack: () -> Unit,
    onShowLicenses: () -> Unit,
    modifier: Modifier = Modifier,
    onShowPrivacy: () -> Unit = {},
) {
    val palette = IntervalTheme.palette
    ScrollPage(
        stringResource(Res.string.about_title),
        modifier = modifier,
        navigation = { BackAction(onBack) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Hero(version, Modifier.padding(top = Spacing.space8))
        ListCard(Modifier.padding(top = Spacing.space32)) {
            LinkRow(
                stringResource(Res.string.about_privacy),
                stringResource(Res.string.about_privacy_hint, stringResource(healthStoreName)),
                onClick = onShowPrivacy,
            )
            RowDivider()
            LinkRow(
                stringResource(Res.string.about_licenses),
                stringResource(Res.string.about_licenses_hint),
                onClick = onShowLicenses,
            )
        }
        Text(
            stringResource(Res.string.about_made_by),
            style = IntervalTheme.type.meta,
            color = palette.textDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Spacing.space24),
        )
    }
}

/**
 * The app's opening once more, by day: the bell on the name it pressed flat. A tap has it do it again. The version and
 * what the app is for are under it.
 */
@Composable
private fun Hero(version: String?, modifier: Modifier = Modifier) {
    val palette = IntervalTheme.palette
    val name = stringResource(Res.string.app_name)
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val run = remember { Animatable(OpeningStage.SECONDS) }
    val still = prefersReducedMotion()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(AppSizes.aboutStage)
                .clip(Corners.tile)
                .stageLight(MarkBell) { 0f }
                .pointerInput(still) {
                    detectTapGestures {
                        if (still || run.isRunning) return@detectTapGestures
                        scope.launch {
                            run.snapTo(0f)
                            run.animateTo(OpeningStage.LANDS, tween(OpeningStage.LANDS.seconds, easing = LinearEasing))
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            val rest = OpeningStage.SECONDS - OpeningStage.LANDS
                            run.animateTo(OpeningStage.SECONDS, tween(rest.seconds, easing = LinearEasing))
                        }
                    }
                }
                .clearAndSetSemantics {
                    text = AnnotatedString(name)
                    heading()
                },
        ) {
            OpeningStage(name, { run.value }, Modifier.fillMaxSize(), day = true)
        }
        Text(
            stringResource(Res.string.about_tagline),
            style = IntervalTheme.type.body,
            color = palette.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Spacing.space16),
        )
        Text(
            version?.let { stringResource(Res.string.about_version, it) }
                ?: stringResource(Res.string.about_version_unknown),
            style = IntervalTheme.type.meta,
            color = palette.textDim,
            modifier = Modifier.padding(top = Spacing.space4),
        )
    }
}

/** So many seconds, as an animation is given them. */
private val Float.seconds: Int get() = (this * MILLIS).toInt()

private const val MILLIS = 1000

@PreviewFormFactors
@Composable
private fun AboutScreenPreview() {
    IntervalTheme {
        AboutScreen(version = "0.1.0", onBack = {}, onShowLicenses = {})
    }
}
