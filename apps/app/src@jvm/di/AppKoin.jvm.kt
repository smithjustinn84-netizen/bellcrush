package dev.justinsmith.bellcrush.di

import dev.justinsmith.bellcrush.platform.corePlatformModule
import dev.justinsmith.bellcrush.platform.platformModule
import dev.justinsmith.lift.platform.liftPlatformModule
import org.koin.core.KoinApplication

/** Starts the app's container from this platform's modules, or returns the one already started. */
fun initAppKoin(): KoinApplication =
    startedKoin() ?: initAppKoin(corePlatformModule(), platformModule(), liftPlatformModule())

internal actual fun processKoin(): KoinApplication = initAppKoin()
