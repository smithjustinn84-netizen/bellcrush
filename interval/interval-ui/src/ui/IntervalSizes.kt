package dev.justinsmith.bellcrush.ui

import androidx.compose.ui.unit.dp

/**
 * The interval side's own fixed dimensions, beside core's [Sizes]: the Timer's pills and start, the workout's
 * controls and marks, History's charts and calendar, the sheets' steppers.
 */
object IntervalSizes {
    /** Start workout's height, and the Timer's square start button. */
    val start = 60.dp

    /** The play glyph inside Start workout. */
    val playIcon = 22.dp

    /**
     * An app icon's card in Settings: the squircle, the ring round the one worn and the gap between them, and the
     * tick by its name.
     */
    val appIconCard = 72.dp
    val appIconRing = 2.dp
    val appIconRingGap = 3.dp
    val appIconCheck = 16.dp

    /** A value in its phase-tinted pill on the Timer. */
    val valuePill = 48.dp

    /** The smaller value pill on a Settings row. */
    val valuePillSmall = 40.dp

    /** The hero card's stepped workout intensity waveform, and the gap between its segments. */
    val timeline = 28.dp

    /** The timeline on a workout shared as a picture (`WorkoutShareCard`). */
    val timelineGap = 2.dp

    /** The short bar under today's number on the calendar. */
    val todayMarkWidth = 14.dp
    val todayMarkHeight = 3.dp

    /** The name of a kind beside its bar on Log's week, and the room for its "1 of 2". */
    val kindLabel = 104.dp
    val kindTally = 48.dp

    /** The swatch of a kind's colour over a look before Start. */
    val kindSwatch = 16.dp

    /** A move's number in a flow's list: the room two digits take, so the moves' names start level. */
    val stepNumber = 32.dp

    /** The least width of a later step's quiet button on Today, so "Log it" and "Do it now" end level. */
    val stepButton = 104.dp

    /** Trends' twelve weeks, and the bell beside a record. */
    val trendChart = 220.dp
    val recordLoad = 48.dp

    /** The Timer as it is set, across the head of Conditioning. */
    val timerBoard = 148.dp

    /** The Timer's rounds: their name over a number that reads from where the times do. */
    val countedRow = 80.dp

    /** A workout's work and rest as two blocks on a list's row, and the time in each. */
    val pairBar = 34.dp
    val barFigure = 14.dp

    /** A flow's film: how tall its frames are, and how wide a minute of it is. */
    val film = 72.dp
    val filmMinute = 84.dp

    /** A week's bells on their bars: on the Log, and on Today, where they are one thing among others. */
    val weekOfBells = 184.dp

    /** The hand the coach is drawn to on the Timer, and the most, where a wide window leaves it the room. */
    val timerCoach = 58.dp
    val timerCoachMost = 150.dp

    /** The least a number on the Timer stands, and what it stands on a page that scrolls. */
    val stepperFigure = 30.dp
    val stepperFigureLoose = 64.dp

    /** A week of a month's bells, on their bars. */
    val monthShelf = 64.dp
    val weekOfBellsSmall = 104.dp

    /** The widest the Log's pile of weeks is drawn. */
    val pile = 520.dp

    /** The plate that leads a pillar of Train. */
    val trainArtHeight = 168.dp

    /** The pill of phase colour at the start of a History row. */
    val historyMarkHeight = 40.dp

    /** The column a row's day stands in on Log's lists: room for "Today" at caption size, no more. */
    val dayColumn = 44.dp

    /** The stripe beside a value sheet's title, as tall as the title and its hint. */
    val sheetHeaderStripe = 48.dp

    /** A phase's colour stripe at the start of a field row, and a history mark's width. */
    val stripe = 6.dp

    /** A time cap's Round done: the workout's biggest target, for a tap mid-effort without looking. */
    val roundDone = 96.dp

    /** Minimum height of a Timer interval row. */
    val intervalRow = 72.dp

    /** The edit sheet's − / + buttons, a size up from [stepper]. */
    val sheetStepper = 68.dp
}
