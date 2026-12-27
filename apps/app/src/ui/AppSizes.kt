package dev.justinsmith.bellcrush.ui

import androidx.compose.ui.unit.dp

/** The app shell's own fixed dimensions, beside core's [Sizes]: its panes, and About's mark. */
internal object AppSizes {
    /**
     * Width of a list beside its detail on a wide window (History beside a workout): a phone's, so the list
     * lays out as it does on a phone.
     */
    val listPane = 412.dp

    /** Width of Settings when it opens beside the Timer. */
    val settingsPane = 400.dp

    /**
     * Narrowest window that opens Settings beside the Timer rather than over it: room for the rail,
     * [settingsPane] and a Timer still as wide as a phone's.
     */
    val twoPaneMinWidth = 1000.dp

    /** The opening on the About screen: room for the bell to be thrown in. */
    val aboutStage = 300.dp
}
