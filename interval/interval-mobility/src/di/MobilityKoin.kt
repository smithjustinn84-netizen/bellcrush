package dev.justinsmith.bellcrush.di

import dev.justinsmith.bellcrush.mobility.FlowCopy
import dev.justinsmith.bellcrush.mobility.FlowEditorViewModel
import dev.justinsmith.bellcrush.mobility.MobilityViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The Mobility page's ViewModel, and the flow editor's, for the flow its route names or the shipped one it copies
 * (`parametersOf(id, copy)`), its draft in the entry's `SavedStateHandle`.
 */
val mobilityModule: Module = module {
    viewModelOf(::MobilityViewModel)
    viewModel { (id: Long?, copy: FlowCopy?) -> FlowEditorViewModel(get(), get(), get(), id, copy, get()) }
}
