package dev.justinsmith.bellcrush.welcome

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import dev.justinsmith.bellcrush.resources.Res
import dev.justinsmith.bellcrush.resources.app_name
import dev.justinsmith.bellcrush.resources.welcome_ahead
import dev.justinsmith.bellcrush.resources.welcome_bell
import dev.justinsmith.bellcrush.resources.welcome_next
import dev.justinsmith.bellcrush.resources.welcome_page_cd
import dev.justinsmith.bellcrush.resources.welcome_set_up
import dev.justinsmith.bellcrush.resources.welcome_skip
import dev.justinsmith.bellcrush.resources.welcome_skip_to_set_up
import dev.justinsmith.bellcrush.resources.welcome_start
import dev.justinsmith.bellcrush.resources.welcome_tagline
import dev.justinsmith.bellcrush.ui.BackAction
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.FieldSlab
import dev.justinsmith.bellcrush.ui.InkedFor
import dev.justinsmith.bellcrush.ui.ModalBackHandler
import dev.justinsmith.bellcrush.ui.NameText
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StatusBarOver
import dev.justinsmith.bellcrush.ui.bell.WordsBeside
import dev.justinsmith.bellcrush.ui.bell.stageLight
import dev.justinsmith.bellcrush.ui.fadeThroughContent
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.isLandscape
import dev.justinsmith.bellcrush.ui.isLargeText
import org.jetbrains.compose.resources.stringResource

/** The pages after the opening one: Today, Train and Log, a tab each. */
internal const val WELCOME_TABS = 3

/**
 * The welcome a new install opens on, over Today: what the app is, then a page for each tab, then Set up, which
 * [onSetUp] puts in its place (from the last page, and from Skip on any). The page shown is kept across a
 * rotation; the system's Back steps a page back, and from the opening page leaves for Today as any page does.
 */
@Composable
fun WelcomeRoute(onSetUp: () -> Unit, modifier: Modifier = Modifier) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val setUp by rememberUpdatedState(onSetUp)
    if (page > 0) ModalBackHandler { page-- }
    val actions = remember {
        WelcomeActions(
            onNext = { if (page < WELCOME_TABS) page++ else setUp() },
            onBack = { if (page > 0) page-- },
            onSkip = { setUp() },
        )
    }
    WelcomeScreen(page, actions, modifier)
}

/** What the welcome's controls do. Each defaults to nothing, so a preview or test sets only its own. */
@Immutable
class WelcomeActions(
    /** Get started and Next; on the last page, Set up my week. */
    val onNext: () -> Unit = {},
    /** The page before, from a tab's page. */
    val onBack: () -> Unit = {},
    /** Straight to Set up. */
    val onSkip: () -> Unit = {},
)

/**
 * The welcome's [page]: 0 the opening (the bell on the clock, the name, and what the app is), 1 to [WELCOME_TABS] a
 * tab's page. Each is a stage the size of the window with its own bell on it, behind the system's bars, its words
 * under it and its one action at the foot.
 */
@Composable
fun WelcomeScreen(page: Int, actions: WelcomeActions, modifier: Modifier = Modifier) {
    StatusBarOver(welcomeField(page))
    AnimatedContent(
        page,
        modifier.fillMaxSize(),
        transitionSpec = { fadeThroughContent() },
        label = "welcome",
    ) { shown ->
        InkedFor(welcomeField(shown)) { WelcomePage(shown, actions) }
    }
}

/** A page: its stage over its words, or on a window's side the two next to each other. */
@Composable
private fun WelcomePage(page: Int, actions: WelcomeActions) {
    val body = remember(page) { welcomeBell(page) }
    val night = if (welcomeNight(page)) 1f else 0f
    val top = WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding()
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().stageLight(body) { night }) {
        if (isLandscape) {
            Row(Modifier.fillMaxSize()) {
                val stage = Modifier.weight(1f).fillMaxHeight().padding(bottom = Spacing.space16)
                WordsBeside { WelcomeStage(page, top, actions.onNext, stage) }
                Column(Modifier.weight(1f).fillMaxHeight().safeDrawingPadding().padding(bottom = Spacing.space8)) {
                    if (page > 0) PageBar(page, actions)
                    Words(page, Modifier.weight(1f).wrapContentHeight(Alignment.Bottom))
                    PageFoot(page, actions)
                }
            }
        } else {
            val words = maxHeight * if (isLargeText()) WORDS_LARGE else WORDS
            Column(Modifier.fillMaxSize()) {
                WelcomeStage(page, top + Spacing.space24, actions.onNext, Modifier.weight(1f).fillMaxWidth())
                Column(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = Sizes.content)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(BottomAndSides))
                        .padding(bottom = Spacing.space8),
                ) {
                    Words(page, Modifier.heightIn(max = words))
                    PageFoot(page, actions)
                }
            }
            if (page > 0) PageBar(page, actions, Modifier.safeDrawingPadding())
        }
    }
}

@Composable
private fun Words(page: Int, modifier: Modifier = Modifier) = Column(
    modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = Spacing.space16, vertical = Spacing.space20),
) {
    if (page == 0) OpeningWords() else TabWords(page)
}

/** A tab's page's bar: Back, how far through the pages, and Skip, either side of the bell's handle. */
@Composable
private fun PageBar(page: Int, actions: WelcomeActions, modifier: Modifier = Modifier) {
    val field = welcomeField(page)
    val described = stringResource(Res.string.welcome_page_cd, page, WELCOME_TABS)
    Row(
        modifier.fillMaxWidth().padding(horizontal = Spacing.space4),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackAction(
            actions.onBack,
            Modifier.semantics { stateDescription = described },
            tint = field.ink,
        )
        QuietTextButton(stringResource(Res.string.welcome_skip), actions.onSkip)
    }
}

/** The name as large as a sign over a gym's door, what the bell on the clock has to say, and what the app is. */
@Composable
private fun OpeningWords() {
    val field = welcomeField(0)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        NameText(
            stringResource(Res.string.app_name),
            BellcrushTheme.type.display,
            color = field.ink,
            heading = true,
        )
        Text(stringResource(Res.string.welcome_bell), style = BellcrushTheme.type.headline, color = field.ink)
        Text(stringResource(Res.string.welcome_tagline), style = BellcrushTheme.type.body, color = field.ink)
    }
}

/** The way on; on the opening page with how much is ahead over it and the way past it all under it. */
@Composable
private fun PageFoot(page: Int, actions: WelcomeActions) {
    val field = welcomeField(page)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.space16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (page == 0) {
            Text(
                stringResource(Res.string.welcome_ahead),
                style = BellcrushTheme.type.meta,
                color = field.dim,
                modifier = Modifier.padding(bottom = Spacing.space8),
            )
        }
        val action = when (page) {
            0 -> Res.string.welcome_start
            WELCOME_TABS -> Res.string.welcome_set_up
            else -> Res.string.welcome_next
        }
        FieldSlab(stringResource(action), actions.onNext, field, Modifier.fillMaxWidth())
        if (page == 0) {
            QuietTextButton(
                stringResource(Res.string.welcome_skip_to_set_up),
                actions.onSkip,
                Modifier.padding(top = Spacing.space8),
            )
        }
    }
}

private val BottomAndSides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom

/** The most of the window's height a page's words take before they scroll. */
private const val WORDS = 0.42f
private const val WORDS_LARGE = 0.52f

@PreviewFormFactors
@Composable
private fun WelcomeOpeningPreview() {
    BellcrushTheme { WelcomeScreen(page = 0, actions = WelcomeActions()) }
}

@PreviewFormFactors
@Composable
private fun WelcomeTodayPreview() {
    BellcrushTheme { WelcomeScreen(page = 1, actions = WelcomeActions()) }
}

@PreviewFormFactors
@Composable
private fun WelcomeTrainPreview() {
    BellcrushTheme { WelcomeScreen(page = 2, actions = WelcomeActions()) }
}

@PreviewFormFactors
@Composable
private fun WelcomeLogPreview() {
    BellcrushTheme { WelcomeScreen(page = 3, actions = WelcomeActions()) }
}
