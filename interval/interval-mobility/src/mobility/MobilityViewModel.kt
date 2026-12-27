package dev.justinsmith.bellcrush.mobility

import androidx.compose.runtime.key
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.justinsmith.bellcrush.data.FlowStore
import dev.justinsmith.bellcrush.data.SettingsStore
import dev.justinsmith.bellcrush.timer.Flow
import dev.justinsmith.bellcrush.timer.FlowUse
import dev.justinsmith.bellcrush.timer.builtInFlows
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.timer.restDayFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** A flow as the page lists it: with its [total] as a clock, the user's get-ready countdown in it. */
data class FlowItem(val flow: Flow, val total: String)

/** The flows by when each is for, in the order they are listed, and the get-ready they start after. */
data class MobilityUiState(
    /** The flows you built, wherever they go: they lead the page, so one just saved is there to see. */
    val yours: List<FlowItem> = emptyList(),
    val before: List<FlowItem> = emptyList(),
    val after: List<FlowItem> = emptyList(),
    val prepSeconds: Int = 0,
) {
    /** The flow for any day, which leads the page. */
    val daily: FlowItem? get() = item(restDayFlow.key)

    /** The flow [key] names, as listed; null for one that isn't. */
    fun item(key: String?): FlowItem? = (yours + before + after).firstOrNull { it.flow.key == key }
}

/**
 * The Mobility page: the flows the user built, then the ones the app ships with in their groups, and the get-ready
 * countdown, which every workout starts after and a flow's total counts.
 */
class MobilityViewModel(settingsStore: SettingsStore, flowStore: FlowStore) : ViewModel() {
    val state: StateFlow<MobilityUiState> =
        combine(settingsStore.config, flowStore.flows) { config, flows -> mobilityState(config.prepSeconds, flows) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                mobilityState(settingsStore.config.value.prepSeconds, flowStore.flows.value),
            )
}

internal fun mobilityState(prepSeconds: Int, flows: List<Flow> = builtInFlows): MobilityUiState {
    val (yours, shipped) = flows.map { FlowItem(it, formatClock(it.config(prepSeconds).totalSeconds)) }
        .partition { it.flow.id != null }
    return MobilityUiState(
        yours = yours,
        before = shipped.filter { it.flow.use == FlowUse.Before },
        after = shipped.filter { it.flow.use == FlowUse.After },
        prepSeconds = prepSeconds,
    )
}
