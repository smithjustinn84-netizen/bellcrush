package dev.justinsmith.bellcrush.di

import android.content.Context
import dev.justinsmith.bellcrush.platform.corePlatformModule
import dev.justinsmith.bellcrush.platform.platformModule
import dev.justinsmith.bellcrush.platform.polarSensorModule
import dev.justinsmith.lift.platform.liftPlatformModule
import org.koin.core.KoinApplication
import org.koin.dsl.module

/**
 * Starts the app's container from Android's modules, over the application's [context]: `BellcrushApplication`'s. The
 * interval side's platform is its services and, apart, Polar's heart-rate sensor (`interval-polar-platform`).
 */
fun initAppKoin(context: Context): KoinApplication = initAppKoin(
    corePlatformModule(context),
    module { includes(platformModule(context), polarSensorModule(context)) },
    liftPlatformModule(context),
)

/** Android's `BellcrushApplication` starts it before any Activity, service or receiver runs. */
internal actual fun processKoin(): KoinApplication =
    checkNotNull(startedKoin()) {
        "BellcrushApplication.onCreate starts the container: is it the manifest's application?"
    }
