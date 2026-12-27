package dev.justinsmith.lift.ui

import androidx.compose.ui.unit.dp

/** Lift's own fixed dimensions, beside core's [dev.justinsmith.bellcrush.ui.Sizes]. */
object LiftSizes {
    /** A program's name, left standing by a light week and pressed flat by a heavy one. */
    val nameStanding = 52.dp
    val namePressed = 17.dp

    /** The edge of a shelf the bells of a rack stand on. */
    val shelf = 4.dp

    /** A day on a program's map, a tile of its mat, and the least its week's name takes before them. */
    val programWeek = 84.dp

    /** The shelf a week of a program stands on, its bells and what they stand on. */
    val programShelf = 56.dp

    /** The stage a set is counted up on before it is logged; and a bell to pick, by its hand. */
    val setStage = 208.dp
    val pickHand = 17.dp

    /** A bell or a plate on a recap's row. */
    val recapLoad = 44.dp

    /** A timed block's ghost, beside what to do; wide, on a tablet. */
    val blockFigure = 144.dp
    val blockFigureWide = 232.dp

    /** A timed block's action, Set done or Round done: the one control tapped while working, so the largest. */
    val roundDone = 96.dp

    /** A muscle group's bar on the Lift tab's balance: thin, so seven of them and their names fit a phone's card. */
    val balanceBar = 8.dp

    /** The front/back anatomical body map on exercise detail and session summaries, and compactly in balance cards. */
    val bodyMap = 168.dp
    val bodyMapCompact = 148.dp

    /** The symmetric barbell plate diagram. */
    val barbellDiagram = 56.dp

    /** The narrowest a choice of one digit gets: a thumb's target that still sets seven weights a row on a phone. */
    val choiceWidth = 44.dp

    /** The bar beside a cue a demo lights. */
    val cueBar = 6.dp

    /** A trend's line on an exercise's page: compact, so months of sessions read in one glance. */
    val sparkline = 56.dp
    val sparklineStroke = 2.dp
    val sparklineDot = 6.dp
    val sparklineMark = 1.dp
    val sparklineLabels = 18.dp

    /**
     * The narrowest a flagship lift's card lays the diagram of its bell's path beside its cues and faults rather
     * than over them: room for both a phone's sheet wide at their narrowest. A sheet across a phone on its side is
     * that wide; the side sheet a tablet opens the page in is not.
     */
    val pathBesideNotes = 560.dp

    /**
     * On a phone on its side, what a sheet keeps above an exercise's drawing: its handle, the title, the exercise's
     * name and facts and the card's edge. The drawing takes the window's height less this and the system bars, so
     * the figure and its controls are whole in the sheet's first view; never less than [figureSidewaysMin].
     */
    val sidewaysSheetHead = 120.dp
    val figureSidewaysMin = 180.dp

    /** The grip's four weeks on Lift's Grip card: short bars under its lines. */
    val gripChart = 48.dp

    /** The same on a shorter plate: a family's on Programs, a program's own. */
    val plateLoad = 176.dp
    val plateLoadOut = 26.dp
    val plateLoadDown = 4.dp

    val plateLoadNone = 0.dp

    /** A load at the end of a row: its colour beside its number. */
    val loadMark = 40.dp

    /** The plates on Programs: over the program followed, and over each family's card. */
    val programFollowingPlate = 148.dp
    val programFamilyPlate = 64.dp

    /** How far each challenge on Strength has come, a bar under its words. */
    val challengeBar = 8.dp
}
