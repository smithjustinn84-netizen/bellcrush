package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.justinsmith.bellcrush.platform.HeartRateZone
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.core.resources.Res
import dev.justinsmith.core.resources.archivo_regular
import dev.justinsmith.core.resources.archivo_semibold
import dev.justinsmith.core.resources.bellcrush_tall
import dev.justinsmith.core.resources.bellcrush_wide
import org.jetbrains.compose.resources.Font

/** Five heart-rate training zone colours, tuned for contrast on either dark or light grounds. */
@Immutable
data class HeartZoneColors(
    val zone1: Color,
    val zone2: Color,
    val zone3: Color,
    val zone4: Color,
    val zone5: Color,
) {
    fun of(zone: HeartRateZone): Color = when (zone) {
        HeartRateZone.Zone1 -> zone1
        HeartRateZone.Zone2 -> zone2
        HeartRateZone.Zone3 -> zone3
        HeartRateZone.Zone4 -> zone4
        HeartRateZone.Zone5 -> zone5
    }
}

private val darkHeartZones = HeartZoneColors(
    zone1 = Color(0xFF8E979C),
    zone2 = Color(0xFF6FA8F0),
    zone3 = Color(0xFF4DBB8A),
    zone4 = Color(0xFFF0AE1C),
    zone5 = Color(0xFFF0616A),
)

private val lightHeartZones = HeartZoneColors(
    zone1 = Color(0xFF5B6367),
    zone2 = Color(0xFF2B66B8),
    zone3 = Color(0xFF1B6B4A),
    zone4 = Color(0xFF8A5A00),
    zone5 = Color(0xFFB7202B),
)

/**
 * The app's surfaces, inks and marks: tiles laid on a gym floor. [background] is the floor, which shows as the
 * seams between tiles and under a page's labels; [surface] is a tile. The accent is ink, iron by day and near white by
 * night. The one colour is the coach's, the user's own bell ([LocalCoach]), and it is work's ([workMark]); everything
 * that is not is told apart from it by being light, dark or grey.
 */
@Immutable
data class BellcrushPalette(
    val background: Color,
    val surface: Color,
    /** A fill pressed into a tile: a field, a stepper, a choice not picked. */
    val surfaceVariant: Color,
    val text: Color,
    val textDim: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    /** Irreversible actions (Delete, Discard, Clear, Stop) and validation errors, >= 4.5:1 on every ground. */
    val danger: Color,
    val onDanger: Color,
    /** Work on a tile, and conditioning, which is made of it: the coach's paint, as deep as it has to be to read. */
    val workMark: Color,
    /** Everything between: get ready, a rest, the stretches either side of the rounds. */
    val restMark: Color,
    /** Mobility, and anything that is ready to go: a rest that is over. */
    val mobilityMark: Color,
    /** A class, sparring, a climb. */
    val sportMark: Color,
    /** Heart-rate training zone colours on setup and detail surfaces. */
    val heartZones: HeartZoneColors = darkHeartZones,
) {
    /** The label on [fill]: ink or white, whichever reads better. */
    fun onFill(fill: Color): Color = inkOn(fill)

    /** The fill of anything selected that keeps its own words (a preset card, a list row): a wash of ink. */
    val accentTint: Color get() = lerp(surface, accent, TINT_STRENGTH)

    /** Rest on a timeline: a deeper wash than [accentTint], so it still shows on a selected card. */
    val timelineRest: Color get() = lerp(surface, accent, TIMELINE_REST_STRENGTH)

    /** A wash of [color] over [surface]: the fill behind a value shown in its phase colour. */
    fun tint(color: Color): Color = lerp(surface, color, TINT_STRENGTH)

    val dark: Boolean get() = background.luminance() < DARK_LUMINANCE

    /** This with [coach]'s paint for its colour. */
    internal fun paintedAs(coach: BellBody): BellcrushPalette = copy(workMark = coach.paint.body.readOn(surface, text))

    private companion object {
        const val TINT_STRENGTH = 0.1f
        const val TIMELINE_REST_STRENGTH = 0.24f
        const val DARK_LUMINANCE = 0.5f
    }
}

/** Ink or white on [fill], whichever contrasts more. */
internal fun inkOn(fill: Color): Color {
    val lum = fill.luminance()
    val ink = (lum + CONTRAST_OFFSET) / (PhaseColors.ink.luminance() + CONTRAST_OFFSET)
    val white = (1f + CONTRAST_OFFSET) / (lum + CONTRAST_OFFSET)
    return if (ink >= white) PhaseColors.ink else Color.White
}

/** This colour let toward [ink] until it reads as words do on [ground], and a label does on it. */
internal fun Color.readOn(ground: Color, ink: Color): Color = generateSequence(0f) { it + READ_STEP }
    .takeWhile { it < 1f }
    .map { lerp(this, ink, it) }
    .firstOrNull { contrastOf(it, ground) >= READS_AT && contrastOf(it, inkOn(it)) >= READS_AT } ?: ink

private const val READ_STEP = 0.02f

/** WCAG's 4.5:1, and a little for the rounding. */
internal const val READS_AT = 4.6f

/** WCAG's contrast between two opaque colours. */
internal fun contrastOf(one: Color, other: Color): Float {
    val light = maxOf(one.luminance(), other.luminance())
    val dark = minOf(one.luminance(), other.luminance())
    return (light + CONTRAST_OFFSET) / (dark + CONTRAST_OFFSET)
}

/** WCAG's flare term in a contrast ratio. */
private const val CONTRAST_OFFSET = 0.05f

/**
 * The workout's colours off the field: a summary, an EMOM's plan, a session's clock. The phases as marks and words on
 * [ground]. The running timer itself stands on a [Field] of the phase's colour.
 */
@Immutable
data class WorkoutColors(
    val prep: Color,
    val work: Color,
    val rest: Color,
    /** The longer rest between two sets, told apart from a round's rest. */
    val setRest: Color,
    val done: Color,
    /** The mark while paused. A paused primary control fills with [onGround] instead. */
    val paused: Color,
    val ground: Color,
    /** Fill of the secondary controls (End, Skip, Back, +10s, Repeat), stat tiles, and a dial's track. */
    val control: Color,
    /** Rounds still to come. */
    val upcoming: Color,
    /** Clock, status, finished rounds, and the labels on [control]. */
    val onGround: Color,
    /** Next up, the resting tap hint, and the phase word while paused. */
    val onGroundDim: Color,
    /** Heart-rate training zone colours on the workout ground. */
    val heartZones: HeartZoneColors = darkHeartZones,
) {
    /** The label on a phase-coloured or [onGround] fill: ink or white, whichever reads better. */
    fun onFill(fill: Color): Color = inkOn(fill)

    /**
     * These colours on a [field]: a phase is the field itself there, so its marks, like the words, are the field's
     * ink, and what is pressed into the ground is pressed into the field. A heart rate's zone is said in words there.
     */
    fun on(field: Field): WorkoutColors = copy(
        prep = field.ink,
        work = field.ink,
        rest = field.ink,
        setRest = field.ink,
        done = field.ink,
        paused = field.dim,
        ground = field.fill,
        control = field.inset,
        upcoming = field.inset,
        onGround = field.ink,
        onGroundDim = field.dim,
        heartZones = HeartZoneColors(field.ink, field.ink, field.ink, field.ink, field.ink),
    )
}

/** These with [coach]'s paint for work. */
internal fun WorkoutColors.paintedAs(coach: BellBody): WorkoutColors =
    copy(work = coach.paint.body.readOn(ground, onGround))

/** What [content] draws of a workout is on a [field]: [BellcrushTheme.workout] is that field's ([WorkoutColors.on]). */
@Composable
fun OnField(field: Field, content: @Composable () -> Unit) {
    val workout = LocalWorkoutColors.current
    CompositionLocalProvider(
        LocalWorkoutColors provides remember(workout, field) { workout.on(field) },
        content = content,
    )
}

/**
 * The colours that stay the same by day and night: the splash, the widgets and the sheet scrim use them in either
 * theme. None of them is a colour: that is the coach's ([LocalCoach]).
 */
object PhaseColors {
    /** Done: what is behind you, a set, a round or a day of the week. */
    val done = Color(0xFFF3F3EE)
    val paused = Color(0xFF8A9195)

    /** The night floor. */
    val ground = Color(0xFF101112)
    val control = Color(0xFF1D1F21)
    val upcoming = Color(0xFF373B3F)

    /** Words and figures on [ground]. */
    val onGround = Color(0xFFF3F3EE)
    val onGroundDim = Color(0xFFA7ACAF)

    /** The label on a bright fill. */
    val ink = Color(0xFF151617)
}

internal val lightPalette = BellcrushPalette(
    background = Color(0xFFD5D6D2),
    surface = Color(0xFFF5F5F1),
    surfaceVariant = Color(0xFFE3E4DF),
    text = PhaseColors.ink,
    textDim = Color(0xFF4F5457),
    line = Color(0xFFC4C6C1),
    accent = PhaseColors.ink,
    onAccent = Color(0xFFF5F5F1),
    danger = Color(0xFFA81C26),
    onDanger = Color.White,
    workMark = PhaseColors.ink,
    restMark = Color(0xFF6A7074),
    mobilityMark = Color(0xFF91866C),
    sportMark = Color(0xFF55606A),
    heartZones = lightHeartZones,
)

internal val darkPalette = BellcrushPalette(
    background = Color(0xFF0C0D0E),
    surface = Color(0xFF1C1E20),
    surfaceVariant = Color(0xFF2A2D30),
    text = PhaseColors.onGround,
    textDim = PhaseColors.onGroundDim,
    line = Color(0xFF373B3F),
    accent = PhaseColors.onGround,
    onAccent = PhaseColors.ink,
    danger = Color(0xFFFF7A70),
    onDanger = PhaseColors.ink,
    workMark = PhaseColors.onGround,
    restMark = Color(0xFF8A9195),
    mobilityMark = Color(0xFFC9BB9C),
    sportMark = Color(0xFF97A3AD),
)

internal val darkWorkoutColors = WorkoutColors(
    prep = PhaseColors.onGroundDim,
    work = PhaseColors.onGround,
    rest = PhaseColors.onGroundDim,
    setRest = PhaseColors.onGroundDim,
    done = PhaseColors.done,
    paused = PhaseColors.paused,
    ground = PhaseColors.ground,
    control = PhaseColors.control,
    upcoming = PhaseColors.upcoming,
    onGround = PhaseColors.onGround,
    onGroundDim = PhaseColors.onGroundDim,
)

internal val lightWorkoutColors = WorkoutColors(
    prep = lightPalette.restMark,
    work = lightPalette.workMark,
    rest = lightPalette.restMark,
    setRest = lightPalette.restMark,
    done = lightPalette.accent,
    paused = lightPalette.textDim,
    ground = lightPalette.surface,
    control = lightPalette.surfaceVariant,
    upcoming = lightPalette.line,
    onGround = lightPalette.text,
    onGroundDim = lightPalette.textDim,
    heartZones = lightHeartZones,
)

/**
 * The app's text styles. Three voices: Bellcrush Wide, a very wide face, says what a thing is called, as a gym's wall
 * and a bell's label do; Bellcrush Tall, a very tall one, says every number, so a clock fills the screen and reads
 * from across the room; Archivo says the sentences. Every style is built from the theme's `bodyLarge`.
 */
@Immutable
data class BellcrushType(
    /** The workout countdown; callers size it to the window with `copy(fontSize, lineHeight)`. */
    val clock: TextStyle,
    /** A number that is what its board is for, across a phone: the reps of the set to do. */
    val numeral: TextStyle,
    /** The biggest value on a screen: the Timer's total, the edit sheet's value, Done. */
    val display: TextStyle,
    /** What the day is, across a hero field: "Easy Strength". */
    val poster: TextStyle,
    /** A [poster] in a window with room for it, read from across the room. */
    val billboard: TextStyle,
    /** A clock that shares its page: the rest between two sets. */
    val restClock: TextStyle,
    /** Screen titles: "Train", "Log". */
    val title: TextStyle,
    /** What a tile is called, where it leads its page: a preset, a program, a day's step. */
    val headline: TextStyle,
    /** A big number with a label: summary and week stats, value pills, preset totals. */
    val stat: TextStyle,
    /** A number in a row: stepper values, History totals. */
    val value: TextStyle,
    /** Small numbers, and the − + × glyphs. */
    val control: TextStyle,
    /** Section titles and lines under a big value. */
    val section: TextStyle,
    /** What a button says. */
    val button: TextStyle,
    /** Names, list-row titles and group labels: Archivo SemiBold at body size. */
    val label: TextStyle,
    val body: TextStyle,
    /** Hints, dates and descriptions. */
    val meta: TextStyle,
    /** A small label over a value: "Total", "This week", tab labels. */
    val caption: TextStyle,
)

private fun intervalType(body: TextStyle, wide: FontFamily, tall: FontFamily): BellcrushType {
    fun number(size: TextUnit) =
        body.copy(fontFamily = tall, fontWeight = FontWeight.ExtraBold, fontSize = size, letterSpacing = 0.sp)

    fun word(size: TextUnit, line: TextUnit) = body.copy(
        fontFamily = wide,
        fontWeight = FontWeight.ExtraBold,
        fontSize = size,
        lineHeight = line,
        letterSpacing = WIDE_TRACKING,
    )
    return BellcrushType(
        clock = number(240.sp).copy(lineHeight = 240.sp),
        numeral = number(148.sp),
        display = number(104.sp).copy(lineHeight = 100.sp),
        restClock = number(72.sp).copy(lineHeight = 64.sp),
        poster = word(38.sp, 38.sp).copy(letterSpacing = POSTER_TRACKING),
        billboard = word(60.sp, 60.sp).copy(letterSpacing = POSTER_TRACKING),
        title = word(26.sp, 30.sp),
        headline = word(20.sp, 24.sp),
        stat = number(44.sp).copy(lineHeight = 44.sp),
        value = number(28.sp).copy(lineHeight = 30.sp),
        control = number(23.sp).copy(lineHeight = 26.sp),
        section = word(16.sp, 20.sp),
        button = word(16.sp, 20.sp),
        label = body.copy(fontWeight = FontWeight.SemiBold),
        body = body,
        meta = body.copy(fontSize = 14.sp, lineHeight = 20.sp),
        caption = body.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    )
}

/** Wide letters stand apart enough by themselves: at a headline's size they are drawn in. */
private val WIDE_TRACKING = (-0.015).em
private val POSTER_TRACKING = (-0.035).em

private val LocalBellcrushPalette = staticCompositionLocalOf { lightPalette }
private val LocalWorkoutColors = staticCompositionLocalOf { lightWorkoutColors }
private val LocalBellcrushType = staticCompositionLocalOf<BellcrushType> {
    error("BellcrushType is provided by BellcrushTheme")
}

/** The app's single theme entry point: its surfaces by day or night, and its colour, which is [coach]'s paint. */
@Composable
fun BellcrushTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    coach: BellBody = LocalCoach.current,
    content: @Composable () -> Unit,
) {
    val palette = remember(darkTheme, coach) { (if (darkTheme) darkPalette else lightPalette).paintedAs(coach) }
    val workout = remember(darkTheme, coach) {
        (if (darkTheme) darkWorkoutColors else lightWorkoutColors).paintedAs(coach)
    }
    val archivo = FontFamily(
        Font(Res.font.archivo_regular, FontWeight.Normal),
        Font(Res.font.archivo_semibold, FontWeight.SemiBold),
    )
    val wide = FontFamily(Font(Res.font.bellcrush_wide, FontWeight.ExtraBold))
    val tall = FontFamily(Font(Res.font.bellcrush_tall, FontWeight.ExtraBold))
    // Built once per theme and font set, not on every recomposition. The families compare equal from
    // one composition to the next (Font is cached), so they can key what is built from them.
    val colors = remember(darkTheme) {
        val base = if (darkTheme) {
            darkColorScheme(primary = palette.accent, onPrimary = palette.onAccent)
        } else {
            lightColorScheme(primary = palette.accent, onPrimary = palette.onAccent)
        }
        base.copy(
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textDim,
            outline = palette.line,
            error = palette.danger,
            onError = palette.onDanger,
        )
    }
    val typography = remember(archivo) {
        Typography().let { t ->
            t.copy(
                bodyLarge = t.bodyLarge.copy(fontFamily = archivo, letterSpacing = 0.sp),
                bodyMedium = t.bodyMedium.copy(fontFamily = archivo),
                bodySmall = t.bodySmall.copy(fontFamily = archivo),
                labelLarge = t.labelLarge.copy(fontFamily = archivo),
                labelMedium = t.labelMedium.copy(fontFamily = archivo),
                labelSmall = t.labelSmall.copy(fontFamily = archivo),
                titleMedium = t.titleMedium.copy(fontFamily = archivo),
            )
        }
    }
    val type = remember(typography, wide, tall) { intervalType(typography.bodyLarge, wide, tall) }
    CompositionLocalProvider(
        LocalBellcrushPalette provides palette,
        LocalWorkoutColors provides workout,
        LocalBellcrushType provides type,
        LocalCoach provides coach,
    ) {
        // MaterialTheme provides bodyLarge as the default text style, so unstyled Text is Archivo too.
        MaterialTheme(colorScheme = colors, typography = typography, content = content)
    }
}

/** Theme accessors, mirroring `MaterialTheme.colorScheme`. */
object BellcrushTheme {
    val palette: BellcrushPalette
        @Composable @ReadOnlyComposable
        get() = LocalBellcrushPalette.current

    /** The workout's colours: the timer, its summary, an EMOM. */
    val workout: WorkoutColors
        @Composable @ReadOnlyComposable
        get() = LocalWorkoutColors.current

    val type: BellcrushType
        @Composable @ReadOnlyComposable
        get() = LocalBellcrushType.current
}

/**
 * [content] in the inks and marks that read on [field], whatever the theme: the night's on a dark one, so that each
 * kind of work keeps a colour of its own on [Fields.iron], the day's on a light one.
 */
@Composable
fun InkedFor(field: Field, content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalBellcrushPalette provides if (field.lightInk) darkPalette else lightPalette,
    LocalWorkoutColors provides if (field.lightInk) darkWorkoutColors else lightWorkoutColors,
    content = content,
)
