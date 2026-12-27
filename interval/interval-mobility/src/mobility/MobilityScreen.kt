package dev.justinsmith.interval.mobility

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.justinsmith.interval.mobility.resources.Res
import dev.justinsmith.interval.mobility.resources.flow_use_after
import dev.justinsmith.interval.mobility.resources.flow_use_before
import dev.justinsmith.interval.mobility.resources.mobility_after
import dev.justinsmith.interval.mobility.resources.mobility_any_day
import dev.justinsmith.interval.mobility.resources.mobility_before
import dev.justinsmith.interval.mobility.resources.mobility_build
import dev.justinsmith.interval.mobility.resources.mobility_open_cd
import dev.justinsmith.interval.mobility.resources.mobility_start
import dev.justinsmith.interval.mobility.resources.mobility_yours
import dev.justinsmith.interval.timer.Flow
import dev.justinsmith.interval.timer.FlowUse
import dev.justinsmith.interval.ui.FieldPlate
import dev.justinsmith.interval.ui.FlowFilm
import dev.justinsmith.interval.ui.GroupLabel
import dev.justinsmith.interval.ui.IconAction
import dev.justinsmith.interval.ui.IntervalIcons
import dev.justinsmith.interval.ui.IntervalSizes
import dev.justinsmith.interval.ui.IntervalTheme
import dev.justinsmith.interval.ui.PreviewFormFactors
import dev.justinsmith.interval.ui.SettingsAction
import dev.justinsmith.interval.ui.Sizes
import dev.justinsmith.interval.ui.Spacing
import dev.justinsmith.interval.ui.StartButton
import dev.justinsmith.interval.ui.TabGrid
import dev.justinsmith.interval.ui.bell.BellPortrait
import dev.justinsmith.interval.ui.bell.LocalCoach
import dev.justinsmith.interval.ui.bell.loggedField
import dev.justinsmith.interval.ui.isLargeText
import dev.justinsmith.interval.ui.joined
import dev.justinsmith.interval.ui.movesText
import dev.justinsmith.interval.ui.pressScale
import dev.justinsmith.interval.ui.seam
import dev.justinsmith.interval.ui.tile
import kotlinx.coroutines.flow.flow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The flows as a tab's page: Train's Mobility pillar. It goes under the tab's [title], with [header] across the
 * top (the picker of Train's pillars), and its actions end in the gear, [onOpenSettings], as every tab's do.
 */
class MobilityPage(val title: String, val onOpenSettings: () -> Unit, val header: @Composable () -> Unit)

/**
 * What the page's flows lead to: [onStart] runs the flow a key names; [onBuild] opens the editor on a new flow,
 * [onCopy] on a copy of the shipped one a key names, [onEdit] on the user's own by its id.
 */
class MobilityActions(
    val onStart: (String) -> Unit = {},
    val onBuild: () -> Unit = {},
    val onCopy: (String) -> Unit = {},
    val onEdit: (Long) -> Unit = {},
)

/** Resolves the ViewModel and binds it to [MobilityScreen]. */
@Composable
fun MobilityRoute(page: MobilityPage, actions: MobilityActions, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<MobilityViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    MobilityScreen(state, page, actions, modifier)
}

/**
 * The flow for any day on a plate of its own, ready to start, then the rest in groups by when each is for, the user's
 * own first: a row is its name, its moves
 * and when or where it is for ("6 moves · before lifting"), and how long it runs. Tapping one opens its
 * [FlowSheet], which lists its moves and starts it, and leads to a copy of a shipped one or the editor of one's own.
 * The title bar's + leads to a new one, as Strength's and Conditioning's do.
 */
@Composable
fun MobilityScreen(
    state: MobilityUiState,
    page: MobilityPage,
    actions: MobilityActions,
    modifier: Modifier = Modifier,
) {
    // The key rather than the flow: it is what saves, and the sheet follows the get-ready as it changes.
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    val largeText = isLargeText()
    TabGrid(
        page.title,
        modifier,
        actions = {
            IconAction(
                IntervalIcons.Add,
                stringResource(Res.string.mobility_build),
                actions.onBuild,
            )
            SettingsAction(page.onOpenSettings)
        },
        header = page.header,
    ) {
        // With large text it is a row in its group like the rest.
        val daily = state.daily.takeIf { !largeText }
        daily?.let { item ->
            item(key = "hero", span = StaggeredGridItemSpan.FullLine) {
                DailyFlow(
                    item,
                    onOpen = { openKey = item.flow.key },
                    onStart = { actions.onStart(item.flow.key) },
                    modifier = Modifier.seam(),
                )
            }
        }
        if (state.yours.isNotEmpty()) {
            item(key = "yours") {
                FlowGroup(stringResource(Res.string.mobility_yours), state.yours, onOpen = { openKey = it })
            }
        }
        item(key = "before") {
            FlowGroup(stringResource(Res.string.mobility_before), state.before, onOpen = { openKey = it })
        }
        item(key = "after") {
            val after = state.after - setOfNotNull(daily)
            FlowGroup(stringResource(Res.string.mobility_after), after, onOpen = { openKey = it })
        }
    }
    state.item(openKey)?.let { open ->
        FlowSheet(
            item = open,
            prepSeconds = state.prepSeconds,
            onStart = {
                openKey = null
                actions.onStart(open.flow.key)
            },
            onChange = {
                openKey = null
                val id = open.flow.id
                if (id == null) actions.onCopy(open.flow.key) else actions.onEdit(id)
            },
            onDismiss = { openKey = null },
        )
    }
}

/**
 * The flow for any day, [item], beside the bell, which has nothing to do with these and is having a rest: its moves and
 * its time, and Start. A tap anywhere else opens what is in it.
 */
@Composable
private fun DailyFlow(item: FlowItem, onOpen: () -> Unit, onStart: () -> Unit, modifier: Modifier = Modifier) {
    val coach = LocalCoach.current
    val hand = IntervalSizes.trainArtHeight
    val field = loggedField(coach)
    FieldPlate(
        item.flow.name,
        field,
        hand,
        modifier.clickable(
            onClickLabel = stringResource(Res.string.mobility_open_cd),
            role = Role.Button,
            onClick = onOpen,
        ),
        eyebrow = stringResource(Res.string.mobility_any_day),
        detail = joined(listOf(movesText(item.flow), item.total)),
        action = {
            StartButton(onStart, label = stringResource(Res.string.mobility_start), color = field.ink)
        },
    ) {
        BellPortrait(
            coach,
            Modifier.align(Alignment.BottomEnd).padding(end = Spacing.space16).size(hand),
            asleep = true,
        )
    }
}

@Composable
private fun FlowGroup(label: String, flows: List<FlowItem>, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Sizes.seam),
    ) {
        GroupLabel(label)
        flows.forEach { item ->
            FlowRow(item, onOpen = { onOpen(item.flow.key) })
        }
    }
}

/** One flow as a tile: its name, its moves and how long it runs, over its moves as a strip of film ([FlowFilm]). */
@Composable
private fun FlowRow(item: FlowItem, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val palette = IntervalTheme.palette
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .tile()
            .clickable(
                interaction,
                LocalIndication.current,
                role = Role.Button,
                onClickLabel = stringResource(Res.string.mobility_open_cd),
                onClick = onOpen,
            )
            .pressScale(interaction),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.space16, vertical = Spacing.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
        ) {
            Column(Modifier.weight(1f)) {
                Text(item.flow.name, style = IntervalTheme.type.section, color = palette.text)
                Text(
                    joined(listOfNotNull(movesText(item.flow), item.flow.ownUse(), item.flow.note)),
                    style = IntervalTheme.type.meta,
                    color = palette.textDim,
                )
            }
            Text(item.total, style = IntervalTheme.type.value, color = palette.text)
        }
        if (!isLargeText()) FlowFilm(item.flow)
    }
}

/** When one of yours goes, which its group doesn't say; null for ours, listed under it. */
@Composable
private fun Flow.ownUse(): String? = if (id == null) {
    null
} else {
    stringResource(if (use == FlowUse.Before) Res.string.flow_use_before else Res.string.flow_use_after)
}

@PreviewFormFactors
@Composable
private fun MobilityScreenPreview() {
    IntervalTheme {
        MobilityScreen(
            state = mobilityState(prepSeconds = 10),
            page = MobilityPage("Train", onOpenSettings = {}, header = {}),
            actions = MobilityActions(),
        )
    }
}
