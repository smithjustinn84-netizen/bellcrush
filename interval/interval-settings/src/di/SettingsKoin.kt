package dev.justinsmith.bellcrush.di

import dev.justinsmith.bellcrush.settings.SensorSettingsViewModel
import dev.justinsmith.bellcrush.settings.SettingsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The Settings page's ViewModel, and its heart-rate sensor row's. The export and import it takes are the app's
 * (`appModules`).
 */
val settingsModule: Module = module {
    viewModelOf(::SettingsViewModel)
    viewModelOf(::SensorSettingsViewModel)
}
