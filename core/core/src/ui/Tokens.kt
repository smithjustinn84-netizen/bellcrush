package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

// Fixed design tokens: the same in light and dark. Names mirror the Bellcrush design system
// (`space-16` → Spacing.space16, `radius-18` → Radius.tile, `size-stepper` → Sizes.stepper).

/** Gaps and padding: the design system's `space-*` tokens, on a 4dp grid. */
object Spacing {
    val space4 = 4.dp
    val space8 = 8.dp
    val space12 = 12.dp
    val space16 = 16.dp
    val space20 = 20.dp
    val space24 = 24.dp
    val space32 = 32.dp
}

/**
 * Corner radii. The app is cut square, as a scoreboard is: a corner is eased only as far as a cut edge is.
 * Round is kept for what is round, a bell, a dot, a toggle.
 */
object Radius {
    /** A tile, and a card of rows. */
    val tile = 2.dp

    /** Anything pressed: a button, a stepper, a choice, a field. */
    val control = 4.dp

    /** A sheet's or a dialog's corners, and the app's while a back swipe previews the page under it. */
    val sheet = 12.dp
}

/** The [Radius] tokens as shapes, plus round. */
object Corners {
    val tile = RoundedCornerShape(Radius.tile)
    val control = RoundedCornerShape(Radius.control)
    val full = RoundedCornerShape(50)

    /** A bottom sheet: eased on top only. */
    val sheet = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet)

    /** A side sheet: eased on the edge facing the app, which flips with the layout direction. */
    val sideSheet = RoundedCornerShape(topStart = Radius.sheet, bottomStart = Radius.sheet)
}

/** Fixed dimensions: the design system's `size-*` tokens, mostly touch targets. */
object Sizes {
    /** Maximum width of the setup column. */
    val content = 460.dp

    /** Maximum width of the Timer's column (its right-hand column sideways), when the window has room. */
    val contentWide = 760.dp

    /** Narrowest column of the Presets and History grids; wider windows fit more columns. */
    val listColumn = 360.dp

    /** Maximum width of the Presets and History grids: two columns at most, so rows stay readable. */
    val listMax = 960.dp

    /** Narrowest window that gets a navigation rail instead of a bottom bar, as Material's medium width. */
    val railMinWidth = 600.dp

    val hairline = 1.dp

    /** The bottom bar's tabs, above the system's own bar. */
    val tabRow = 62.dp

    /** The gap between two tiles, where the ground shows. */
    val seam = 3.dp

    /** The week's bells in a row, as tall as the tallest of them. */
    val bellRack = 56.dp

    /**
     * In a window shorter than this and wider than tall, a phone on its side, a poster's art stands beside its words.
     */
    val posterBeside = 480.dp
    val titleBar = 64.dp

    /** A square of a field with its art, at the start of a tile. */
    val swatch = 84.dp

    /** A count that is rolled up as a page arrives. */
    val roundCount = 76.dp

    /**
     * Width of the fixed column on a screen laid out sideways: the Timer's total and Start, a session's clock
     * and Log set, an EMOM's controls, a summary's way out.
     */
    val setupColumnLandscape = 380.dp

    /** A workout control (Pause, End, Skip), and the wider Back and +10s beside them. */
    val control = 76.dp
    val controlSide = 84.dp

    /** A − / + stepper button, and the glyph drawn on it. */
    val stepper = 54.dp
    val stepGlyph = 18.dp
    val stepGlyphStroke = 5.dp

    /** A pill-shaped button: its narrowest, and its height (a touch target's). */
    val pillWidth = 72.dp
    val pillHeight = 48.dp

    /** A progress bar's height: a program's days done, a kind's share of the week. */
    val progressBar = 6.dp

    /** A [LapBar]: its height, and the gap between two laps. */
    val lapBar = 10.dp
    val lapGap = 2.dp

    /** The timeline waveform on a preset chip or card, and the gap between its segments. */
    val timelineMini = 16.dp
    val timelineMiniGap = 1.dp

    /** A day with no workout in the week chart. */
    val weekBarEmpty = 6.dp

    /** The status dot at the start of Today's coach banner. */
    val coachDot = 8.dp

    /** A swatch in the week chart's key. */
    val legendSwatch = 10.dp

    /** The tallest bar of All time's weekly chart. */
    val weeksChart = 96.dp

    /** How tall the bell that asks stands on a dialog, handle and all. */
    val dialogBell = 132.dp

    /**
     * A summary shared as a picture (`ShareCard`): laid out at this size in a density of its own, so it is
     * 1080 by 1350 pixels wherever it is drawn, the bell on what was done, over what it was.
     */
    val shareCardWidth = 360.dp
    val shareCardHeight = 450.dp
    val shareFigure = 84.dp
    val shareHeartChart = 48.dp
    val shareFigureWidth = 200.dp
    val shareFigureSunk = 12.dp

    /** The app's mark at the card's foot, and its week of bells. */
    val shareMark = 32.dp
    val shareWeek = 104.dp
    val shareToggleHeight = 32.dp

    /** The workout/session heart-rate line chart height and stroke, and each zone bar's height. */
    val heartChart = 112.dp
    val heartChartStroke = 2.5.dp
    val zoneBarHeight = 8.dp
    val zoneLabelWidth = 88.dp

    /** The time at the end of a heart zone's bar, wide enough for "12:34". */
    val zoneTimeWidth = 36.dp

    /**
     * The live zone scale under the workout's clock: the widest it grows, a zone's bar and the lit one's, the
     * band the bars stand in (the trace in their place takes the same, so the clock never moves), the readout's
     * row and the dot of the zone's colour at its start.
     */
    val zoneScale = 300.dp
    val zoneScaleBar = 6.dp
    val zoneScaleBarLit = 8.dp
    val zoneScaleBand = 24.dp
    val zoneScaleReadout = 40.dp
    val zoneScaleDot = 12.dp

    /** The heart rate so far drawn live on a card, shorter than a finished workout's chart. */
    val heartTrace = 56.dp

    /** The small glyph inside a chip, such as the streak's flame. */
    val chipIcon = 16.dp

    /** One choice of a segmented picker, such as the theme's. */
    val segment = 48.dp

    /** A bottom sheet's drag handle: the area that takes the drag, round the small bar drawn in it. */
    val dragHandleWidth = 48.dp
    val dragHandleHeight = 24.dp

    /** The bar drawn in a bottom sheet's drag handle. */
    val handleWidth = 36.dp
    val handleHeight = 5.dp

    /** The narrowest a text field in a dialog or sheet gets. */
    val fieldMin = 230.dp

    /** A [ToggleRow]'s switch: the track, and the thumb inset inside it. */
    val switchWidth = 46.dp
    val switchHeight = 28.dp
    val switchThumb = 22.dp

    /** A big full-width button: Save, Repeat, Done. */
    val save = 56.dp

    /** The narrowest overflow menu. */
    val menu = 200.dp

    /** A text field, such as a preset's name. */
    val field = 52.dp

    /**
     * The figure showing how an exercise goes, which both sides draw: on its page, tall enough to read a swing's
     * arc on a phone; as a band across a card or over the workout's clock, where the arc still reads; a still
     * of it at the end of a list row; and its ghost beside a running timer, a square a standing figure fills.
     */
    val figurePage = 250.dp
    val figureBand = 140.dp

    /** That band in a window with room for it. */
    val figureBandWide = 240.dp
    val figureThumbWidth = 64.dp
    val figureThumbHeight = 48.dp
    val figureGhost = 64.dp

    /**
     * An [ExerciseDemoCanvas]'s telemetry: the dashes of the path the bell takes, that path's stroke,
     * and the stroke of the stretch the bell has just come along. The figure itself is sized by its canvas.
     */
    val demoDash = 3.dp
    val demoDashGap = 5.dp
    val demoPath = 1.5.dp
    val demoTrail = 3.dp

    /** The marker on a timeline of a rep ([PhaseTrack], Lift's figure's), and the gap between its stretches. */
    val demoMarkerWidth = 4.dp
    val demoMarkerHeight = 16.dp
    val demoStretchGap = 2.dp

    /**
     * A checkpoint on a [PhaseTrack]: the bead where two stretches meet, and how near a drag must come for the
     * marker to click onto it.
     */
    val demoNode = 6.dp
    val demoDetent = 6.dp

    /** How tall the fade at the foot of a summary's scrolling column is while more of it lies below. */
    val summaryFade = 48.dp

    /** An outline: a calendar day, a selected choice, a text field. */
    val border = 1.5.dp

    /** Line icons: tabs and top-bar actions. */
    val icon = 24.dp

    /** Compact inline glyphs paired with a label inside a chip, group heading, or row. */
    val iconInline = 18.dp

    /** The heart of the sensor's pulse in a title bar, its live emitter slot, and the dot while the battery is low. */
    val sensorPulseHeart = 20.dp
    val sensorPulseEmitter = 16.dp
    val sensorPulseDot = 8.dp

    /** The dot of a heart rate's zone, beating with it, in a badge: the title bar's and a session's top bar's. */
    val heartBadgeDot = 8.dp

    /** The round hit area of an icon-only top-bar action. */
    val iconButton = 48.dp

    /** The circle drawn inside that hit area: its fill and its ripple. */
    val iconButtonVisual = 40.dp

    /** A [Burst]'s rings: the gap between them, and their stroke as they set out. */
    val burstGap = 18.dp
    val burstStroke = 14.dp

    /** A [Burst] inside a list row, such as a record's, starts from a thinner stroke. */
    val rowBurstStroke = 6.dp

    /** A [Shockwave]'s front as it sets out: a screen's or a ring's, and a row's or a figure's. */
    val shockwaveStroke = 3.dp
    val rowShockwaveStroke = 2.dp

    /** The empty-state icon drawn inside it, a size up from [icon]. */
    val emptyIcon = 28.dp

    /** Minimum height of a list row (presets, history, settings). */
    val listRow = 64.dp

    /**
     * The widest the bottom sheet grows. Only short windows (a phone on its side) are wider and
     * centre it: tablets and desktops get the side sheet instead.
     */
    val sheet = 640.dp

    /** A side sheet's width: about a phone's, the width the sheets' content is laid out for. */
    val sideSheet = 420.dp
}

/** The design system's `opacity-*` tokens. */
object Opacity {
    /** A disabled control: an icon action's glyph, a toggle row. */
    const val DISABLED = 0.45f

    /** A zone's bar on the live scale while the heart is in another: its own colour, faint. */
    const val ZONE_UNLIT = 0.35f

    /** A sheet's drag handle, present but quiet. */
    const val HANDLE = 0.45f

    /** A − or + glyph at the end of its range. */
    const val DISABLED_GLYPH = 0.5f

    /** The `ink` dim behind a dialog or sheet. */
    const val SCRIM = 0.55f

    const val UPCOMING = 0.22f

    /** A calendar day outside the month on show. */
    const val OUTSIDE_MONTH = 0.4f

    /** The lighter share of a bar: on the Lift tab's balance, the sets that only assisted a muscle. */
    const val LIGHT_SHARE = 0.4f

    /** A [sheen]'s band of light at its brightest: seen, and never a glare over what it lies on. */
    const val SHEEN = 0.34f
}

/**
 * Timings from the design system's Motion section. Three durations cover nearly everything: a
 * control answering its state ([STATE_MILLIS]), content changing in place ([CONTENT_MILLIS]) and
 * something arriving ([ENTER_MILLIS]); leaving is quicker than arriving. The easings and springs
 * live in `Motion.kt` beside the helpers that use them.
 */
object Motion {
    /** A control's colour following its state: selected, checked, enabled, the active round mark. */
    const val STATE_MILLIS = 180

    /** Content replaced in place: a value, the phase word. */
    const val CONTENT_MILLIS = 240

    /** Something arriving: a card, a dialog, a summary. */
    const val ENTER_MILLIS = 360

    /** Something leaving, which needs less ceremony. */
    const val EXIT_MILLIS = 200

    /** Pushing or popping a page. */
    const val PAGE_MILLIS = 320

    /** A pushed page slides in from this share of the width, and the page beneath drifts out by half of it. */
    const val PAGE_SLIDE_SHARE = 0.12f

    /** Settings opening beside the Timer slides in from about its own share of the window's width. */
    const val PANE_SLIDE_SHARE = 0.4f

    /** The workout rises into place from this share of the window's height below it, and drops back as far. */
    const val WORKOUT_RISE_SHARE = 0.24f

    /** Switching tabs: the old tab fades out quickly, then the new one fades in, grown from [FADE_THROUGH_SCALE]. */
    const val FADE_THROUGH_SCALE = 0.96f

    /**
     * How long the old page or tab fades before the new one starts to come in. The two never show at
     * once, half-seen, as a plain crossfade would.
     */
    const val FADE_THROUGH_GAP_MILLIS = 90

    /** A dialog grows in from this scale. */
    const val DIALOG_SCALE = 0.96f

    /** A pressed control shrinks to this, springing back on release. */
    const val PRESS_SCALE = 0.96f

    /** How long Undo stays offered after something is removed. */
    const val UNDO_MILLIS = 5_000L

    /** A notice with nothing to act on (Saved as Tabata) stays this long. */
    const val NOTICE_MILLIS = 2_500L

    /** The gap between items in a staggered entrance, such as the summary's lines or the week chart's bars. */
    const val STAGGER_MILLIS = 50

    /** Background crossfade between phases, and into and out of pause. */
    const val PHASE_CROSSFADE_MILLIS = 350

    /** A demonstration's athlete coming round to its place as its page opens. */
    const val TURN_MILLIS = 900

    /** A trend's bars grow from their foot over this long. */
    const val BARS_GROW_MILLIS = 160

    /** A summary's figures count up over this long. */
    const val COUNT_UP_MILLIS = 900

    /** A [Burst] of rings opens from the centre to past the corners in this long, as the intro's does. */
    const val BURST_MILLIS = 540

    /** A [Shockwave] is out and spent in this long: shorter than a [Burst], which it leads. */
    const val SHOCKWAVE_MILLIS = 420

    /** A checkpoint on a rep's track lights as the marker clicks onto it, and is back to rest in this long. */
    const val DETENT_MILLIS = 320

    /** The checkpoint's bead swells to this as it lights, and the ring it sends out goes to this. */
    const val DETENT_POP_SCALE = 1.9f
    const val DETENT_RING_SCALE = 4.5f

    /** A tag stamping in (Record): it lands from this scale, on a spring with this much give. */
    const val STAMP_SCALE = 1.4f
    const val STAMP_DAMPING = 0.5f

    /** A record's two beats under the thumb are this far apart. */
    const val RECORD_BEAT_GAP_MILLIS = 140L

    /** The live heart icon swells to this on each beat. */
    const val HEART_PULSE_SCALE = 1.22f

    /** The Setup comets stop where they are after this long without a touch or key, and run on at the next. */
    const val IDLE_MILLIS = 20_000L

    /** A held stepper starts repeating after this long… */
    const val STEPPER_HOLD_MILLIS = 420L

    /** …then steps this often. */
    const val STEPPER_REPEAT_MILLIS = 90L

    /** A page being swiped back shrinks to this, as in Android's own back preview. */
    const val BACK_PREVIEW_SCALE = 0.9f

    /** …and drifts toward the far edge by this share of its width. */
    const val BACK_PREVIEW_SHIFT = 0.05f

    /** The page beneath slides in from this share of its width, on the side being swiped from. */
    const val BACK_PREVIEW_REVEAL_SHIFT = 0.1f
}
