package dev.justinsmith.bellcrush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.justinsmith.bellcrush.platform.DEFAULT_MAX_BPM
import dev.justinsmith.bellcrush.platform.HeartRate
import dev.justinsmith.bellcrush.timer.WeekStanding
import dev.justinsmith.bellcrush.ui.bell.AppMark
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellRack
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.PressedFigures
import dev.justinsmith.bellcrush.ui.bell.RackBell
import dev.justinsmith.bellcrush.ui.bell.RackPlace
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.bell.StagePile
import dev.justinsmith.bellcrush.ui.bell.StageStill
import dev.justinsmith.bellcrush.ui.bell.stageLight
import dev.justinsmith.core.resources.Res
import dev.justinsmith.core.resources.share_as_text
import dev.justinsmith.core.resources.share_card_cd
import dev.justinsmith.core.resources.share_card_cycle_pose
import dev.justinsmith.core.resources.share_card_mark
import dev.justinsmith.core.resources.share_card_toggle_black
import dev.justinsmith.core.resources.share_card_toggle_figure
import dev.justinsmith.core.resources.share_card_toggle_hr
import dev.justinsmith.core.resources.share_card_toggle_week
import dev.justinsmith.core.resources.share_picture
import dev.justinsmith.core.resources.share_sheet_title
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * A figure on a [ShareCard]: its [value], a [unit] after it where it has one ("kg", "bpm"), and what it counts
 * ([label]): "1,440" "kg" over "Volume".
 */
@Immutable
data class ShareStat(val value: String, val label: String, val unit: String? = null)

/**
 * A heart rate on a [ShareCard]: [samples] five seconds apart, read against [maxBpm], with the work in it at [marks].
 */
@Immutable
data class ShareHeartRate(
    val samples: List<Int>,
    val maxBpm: Int = DEFAULT_MAX_BPM,
    val marks: List<ClosedFloatingPointRange<Float>> = emptyList(),
) {
    val validSamples: List<Int> get() = samples.filter { it in HeartRate.BPM_RANGE }
    val hasChart: Boolean get() = validSamples.size >= 2
    val peakBpm: Int? get() = validSamples.maxOrNull()
    val averageBpm: Int? get() = validSamples.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
}

/** What of a [ShareCard] is shown, as [ShareCardSheet]'s switches have it before the picture is taken. */
@Immutable
data class ShareCardConfig(
    val showHeartRate: Boolean = true,
    val showWeek: Boolean = true,
    /** Whether the athlete doing the movement stands on the card, in place of what it was done with. */
    val showFigure: Boolean = false,
    /** How far through its rep the athlete is, from 0 to 1, or null at the pose the movement is known by. */
    val movementProgress: Float? = null,
    /** Whether the card is on black cast iron rather than on the colour of what was done. */
    val onIron: Boolean = false,
)

/**
 * A finished workout or session as a picture to send, the finish as the app itself had it: the bell it was done with
 * ([body]) on the [figure] it came to, over the [pile] of what was done to get there, and under them the [title], what
 * the figure counts and the [subtitle]. Then on black what was in it ([detail]), its [heartRate] and its [stats]; and
 * at the foot the app's mark and name, with the [week]'s days beside them. [eyebrow] is when it was.
 *
 * Always laid out at [Sizes.shareCardWidth] by [Sizes.shareCardHeight] at a fixed density with `fontScale = 1f`, so the
 * exported PNG is 1080 by 1350 pixels (4:5) on every device, in either theme and at any text size.
 */
@Composable
fun ShareCard(
    eyebrow: String,
    title: String,
    figure: ShareStat,
    stats: List<ShareStat>,
    modifier: Modifier = Modifier,
    body: BellBody = LocalCoach.current,
    subtitle: String? = null,
    week: WeekStanding? = null,
    pile: StagePile? = null,
    heartRate: ShareHeartRate? = null,
    movement: ExerciseRep? = null,
    config: ShareCardConfig = ShareCardConfig(),
    detail: (@Composable ColumnScope.() -> Unit)? = null,
) {
    CompositionLocalProvider(
        LocalDensity provides Density(SHARE_CARD_DENSITY, fontScale = 1f),
        LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
        BellcrushTheme(darkTheme = true, coach = LocalCoach.current) {
            val light = if (config.onIron) StageLight.night(body) else StageLight.day(body)
            val paint = StageLight.night(body).figures
            Column(
                modifier
                    .size(Sizes.shareCardWidth, Sizes.shareCardHeight)
                    .background(Fields.iron.fill),
            ) {
                Column(Modifier.weight(1f).fillMaxWidth().clipToBounds().stageLight(body) { light.dim }) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        ShareStage(body, figure, pile, movement.takeIf { config.showFigure }, config, light)
                        Text(
                            eyebrow,
                            Modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space12)
                                .fillMaxWidth(CORNER_SHARE),
                            style = BellcrushTheme.type.label,
                            color = light.field.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    ShareWords(title, subtitle, figure, light.field)
                }
                InkedFor(Fields.iron) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = Spacing.space16, vertical = Spacing.space12),
                        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
                    ) {
                        detail?.let { Column(verticalArrangement = Arrangement.spacedBy(Spacing.space4), content = it) }
                        heartRate?.takeIf { it.hasChart && config.showHeartRate }?.let { ShareHeartLine(it) }
                        if (stats.isNotEmpty()) ShareStats(stats, paint)
                        ShareFoot(week.takeIf { config.showWeek }, body)
                    }
                }
            }
        }
    }
}

/** The bell on what it came to; or with its switch on, the athlete who did it, on the same number. */
@Composable
private fun ShareStage(
    body: BellBody,
    figure: ShareStat,
    pile: StagePile?,
    movement: ExerciseRep?,
    config: ShareCardConfig,
    light: StageLight,
) {
    // The whole of it: what is after a decimal point is not worth a figure this size.
    val figures = figure.value.substringBefore('.').filter { it.isDigit() || it == ':' }
    val said = Modifier.semantics { text = AnnotatedString(figure.value) }
    if (movement == null) {
        StageStill(
            body,
            figures,
            Modifier.fillMaxSize().padding(top = Spacing.space8).then(said),
            asleep = config.onIron,
            whole = true,
            pile = pile,
            fills = true,
        )
        return
    }
    Box(Modifier.fillMaxSize().then(said), contentAlignment = Alignment.BottomCenter) {
        PressedFigures(
            figures,
            light.figures,
            Modifier.fillMaxWidth().padding(horizontal = Spacing.space12).height(Sizes.shareFigure),
        )
        ShareFigure(
            movement,
            config.movementProgress,
            light.field,
            Modifier.padding(bottom = Sizes.shareFigure - Sizes.shareFigureSunk),
        )
    }
}

/** Who counted: the app's mark and name, and at the other end the [week]'s days, each asleep on what was done. */
@Composable
private fun ShareFoot(week: WeekStanding?, body: BellBody) = Row(
    Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
    verticalAlignment = Alignment.CenterVertically,
) {
    AppMark(Modifier.size(Sizes.shareMark).clip(Corners.control))
    Text(
        stringResource(Res.string.share_card_mark),
        Modifier.weight(1f),
        style = BellcrushTheme.type.stat,
        color = BellcrushTheme.palette.text,
        maxLines = 1,
    )
    if (week != null) {
        BellRack(
            List(maxOf(week.goal ?: 0, week.count)) { day ->
                RackBell(body, if (day < week.count) RackPlace.Lifted else RackPlace.Ahead)
            },
            Modifier.size(Sizes.shareWeek, Sizes.shareMark),
            ink = BellcrushTheme.palette.text,
        )
    }
}

/** Under the number: what was done, what the number counts at its end, and how it was done. */
@Composable
private fun ShareWords(title: String, subtitle: String?, figure: ShareStat, field: Field) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        verticalArrangement = Arrangement.spacedBy(Spacing.space4),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.space12)) {
            Text(
                title,
                Modifier.weight(1f).alignByBaseline(),
                style = BellcrushTheme.type.headline,
                color = field.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                figure.label,
                Modifier.alignByBaseline(),
                style = BellcrushTheme.type.section,
                color = field.ink,
                maxLines = 1,
                softWrap = false,
            )
        }
        subtitle?.let {
            Text(
                it,
                style = BellcrushTheme.type.label,
                color = field.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The figures beside each other, each in the bell's [paint]. */
@Composable
private fun ShareStats(stats: List<ShareStat>, paint: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.space12)) {
        stats.forEach { stat ->
            ShareStatOf(stat, paint, compact = stats.size >= COMPACT_STAT_COUNT, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ShareStatOf(stat: ShareStat, paint: Color, compact: Boolean, modifier: Modifier = Modifier) {
    val type = BellcrushTheme.type
    val palette = BellcrushTheme.palette
    val valueSize = if (compact) STAT_VALUE_COMPACT_SP.sp else STAT_VALUE_SP.sp
    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.space4)) {
            // Shrinks to fit rather than cut: a session past an hour, "2:06:48", is wider than a third of the card
            // at full size. Weighted, so the unit is measured first and the value takes what is left; a line
            // height in em, so it shrinks with the font.
            BasicText(
                stat.value,
                Modifier.weight(1f, fill = false).alignByBaseline(),
                style = type.stat.copy(color = paint, fontSize = valueSize, lineHeight = 1.em),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = STAT_VALUE_MIN_SP.sp, maxFontSize = valueSize),
            )
            stat.unit?.let {
                Text(
                    it,
                    Modifier.alignByBaseline(),
                    style = type.meta,
                    color = palette.text,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Text(stat.label, style = type.meta, color = palette.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Share's sheet: the [card] as it will be sent, scaled to fit; what is on it, to switch off or on (Black always, the
 * rest where there is a heart rate, a week or a movement to show, and a finger across the card moves the athlete
 * through the rep); then Share picture, the 1080 by 1350 PNG, and Share as text.
 */
@Composable
fun ShareCardSheet(
    text: String,
    onShareText: (String) -> Unit,
    onSharePicture: suspend (png: ByteArray) -> Unit,
    onDismiss: () -> Unit,
    hasHeartRate: Boolean = false,
    hasWeek: Boolean = false,
    hasMovement: Boolean = false,
    card: @Composable (ShareCardConfig) -> Unit,
) {
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var config by remember { mutableStateOf(ShareCardConfig()) }
    BellcrushSheet(stringResource(Res.string.share_sheet_title), onDismiss) { hide ->
        val description = stringResource(Res.string.share_card_cd)
        val scrubModifier = if (hasMovement && config.showFigure) {
            Modifier.pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    val current = config.movementProgress ?: DEFAULT_SCRUB_START
                    val width = size.width.coerceAtLeast(1).toFloat()
                    val next = (current + dragAmount / width).let { it - kotlin.math.floor(it) }
                    config = config.copy(movementProgress = next)
                }
            }
        } else {
            Modifier
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(bottom = Spacing.space12)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            FittedShareCard(
                modifier = scrubModifier,
                capture = layer,
                windowShare = SHARE_CARD_WINDOW_SHARE_INTERACTIVE,
            ) {
                card(config)
            }
        }
        ShareLayerControls(
            config = config,
            hasHeartRate = hasHeartRate,
            hasWeek = hasWeek,
            hasMovement = hasMovement,
            onConfigChange = { config = it },
            modifier = Modifier.padding(bottom = Spacing.space12),
        )
        AccentButton(
            stringResource(Res.string.share_picture),
            onClick = {
                scope.launch {
                    val png = layer.png()
                    onSharePicture(png)
                    hide()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            stringResource(Res.string.share_as_text),
            onClick = {
                onShareText(text)
                hide()
            },
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.space12),
        )
    }
}

@Composable
private fun ShareLayerControls(
    config: ShareCardConfig,
    hasHeartRate: Boolean,
    hasWeek: Boolean,
    hasMovement: Boolean,
    onConfigChange: (ShareCardConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasHeartRate) {
            ShareToggleChip(
                label = stringResource(Res.string.share_card_toggle_hr),
                active = config.showHeartRate,
                onClick = { onConfigChange(config.copy(showHeartRate = !config.showHeartRate)) },
            )
        }
        if (hasWeek) {
            ShareToggleChip(
                label = stringResource(Res.string.share_card_toggle_week),
                active = config.showWeek,
                onClick = { onConfigChange(config.copy(showWeek = !config.showWeek)) },
            )
        }
        ShareToggleChip(
            label = stringResource(Res.string.share_card_toggle_black),
            active = config.onIron,
            onClick = { onConfigChange(config.copy(onIron = !config.onIron)) },
        )
        if (hasMovement) {
            ShareToggleChip(
                label = stringResource(Res.string.share_card_toggle_figure),
                active = config.showFigure,
                onClick = { onConfigChange(config.copy(showFigure = !config.showFigure)) },
            )
            if (config.showFigure) {
                ShareToggleChip(
                    label = stringResource(Res.string.share_card_cycle_pose),
                    active = config.movementProgress != null,
                    onClick = {
                        onConfigChange(config.copy(movementProgress = nextPoseProgress(config.movementProgress)))
                    },
                )
            }
        }
    }
}

/** A switch for one of the card's parts: filled in while the part is on it. */
@Composable
private fun ShareToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = BellcrushTheme.palette
    Box(
        modifier
            .heightIn(min = Sizes.shareToggleHeight)
            .clip(Corners.control)
            .background(if (active) palette.text else palette.surfaceVariant)
            .semantics { selected = active }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.space12),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = BellcrushTheme.type.label,
            color = if (active) palette.background else palette.text,
            maxLines = 1,
        )
    }
}

/** The next of the poses a tap goes through: three along the rep, then back to the one it is known by (null). */
internal fun nextPoseProgress(current: Float?): Float? = when {
    current == null -> POSE_STOP_START
    current < POSE_STOP_MID - POSE_EPSILON -> POSE_STOP_MID
    current < POSE_STOP_LATE - POSE_EPSILON -> POSE_STOP_LATE
    else -> null
}

/**
 * A [ShareCard] (the [card]) at the width there is, and no taller than [windowShare] of the window,
 * scaled down whole, never up: it is laid out in its own density, so it is wider than most
 * phones' sheets in theirs, and a phone held sideways would otherwise push the sheet's buttons off the screen. With
 * [capture] the card is recorded into it at its full size, to be taken as a picture. Previews show a card through
 * this.
 */
@Composable
fun FittedShareCard(
    modifier: Modifier = Modifier,
    capture: GraphicsLayer? = null,
    windowShare: Float = SHARE_CARD_WINDOW_SHARE,
    card: @Composable () -> Unit,
) {
    val tallest = (LocalWindowInfo.current.containerSize.height * windowShare).roundToInt()
    Box(modifier.fitWithin(tallest)) {
        Box(if (capture != null) Modifier.capturedBy(capture) else Modifier) { card() }
    }
}

/** What the layer last drew, as a PNG, encoded off the main thread. */
internal suspend fun GraphicsLayer.png(): ByteArray {
    val bitmap = toImageBitmap()
    return withContext(Dispatchers.Default) { bitmap.encodePng() }
}

/** Draws the content into [layer] as well as on screen, at its own size, so it can be captured whole. */
internal fun Modifier.capturedBy(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

/**
 * Lays the content out at its own size and draws it scaled down to the width there is and to [tallest] pixels
 * high (none when that is 0, as before a window is measured), never up.
 */
private fun Modifier.fitWithin(tallest: Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    val byWidth = if (constraints.hasBoundedWidth) constraints.maxWidth / placeable.width.toFloat() else 1f
    val byHeight = if (tallest > 0) tallest / placeable.height.toFloat() else 1f
    val scale = minOf(1f, byWidth, byHeight)
    layout((placeable.width * scale).roundToInt(), (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

/** The most of the window's height a card is drawn over in its sheet, leaving the title and buttons room. */
private const val SHARE_CARD_WINDOW_SHARE = 0.45f

/** Compact height share when its switches sit beneath the preview card. */
private const val SHARE_CARD_WINDOW_SHARE_INTERACTIVE = 0.35f

/** The card's density: its dp are three pixels each, so 360 dp come to 1080 pixels. */
private const val SHARE_CARD_DENSITY = 3f

/** How much of the card's width its corner's words take, clear of the bell's handle. */
private const val CORNER_SHARE = 0.4f

private const val COMPACT_STAT_COUNT = 4
private const val STAT_VALUE_SP = 28f
private const val STAT_VALUE_COMPACT_SP = 22f
private const val STAT_VALUE_MIN_SP = 12f
private const val DEFAULT_SCRUB_START = 0.5f
private const val POSE_STOP_START = 0.12f
private const val POSE_STOP_MID = 0.45f
private const val POSE_STOP_LATE = 0.78f
private const val POSE_EPSILON = 0.05f

internal val previewTelemetrySamples = listOf(
    104, 114, 128, 142, 154, 162, 171, 168, 148, 134, 146, 160, 174, 179, 166, 149, 136, 152, 168, 175, 154, 132,
)
internal val previewTelemetryMarks = listOf(0.15f..0.38f, 0.52f..0.78f)

@PreviewFormFactors
@Composable
private fun ShareCardTelemetryPreview() = FittedShareCard {
    ShareCard(
        eyebrow = "Sunday, Nov 22",
        title = "Kettlebell Snatch",
        figure = ShareStat("3,200", "kg moved"),
        body = BellBody(PREVIEW_KG),
        week = WeekStanding(count = 4, goal = 5, streak = 3),
        pile = StagePile(PREVIEW_PILE),
        heartRate = ShareHeartRate(previewTelemetrySamples, marks = previewTelemetryMarks),
        movement = KettlebellReps.Snatch,
        stats = listOf(ShareStat("179", "Peak", unit = "bpm"), ShareStat("5:00", "Under tension")),
        config = ShareCardConfig(showFigure = true),
    )
}

private const val PREVIEW_KG = 24.0
private const val PREVIEW_PILE = 6
