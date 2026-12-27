package dev.justinsmith.bellcrush.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.PreviewSizeMode
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.justinsmith.bellcrush.R
import dev.justinsmith.bellcrush.ShortcutActivity
import dev.justinsmith.bellcrush.data.WeekStandingSource
import dev.justinsmith.bellcrush.nav.Shortcut
import dev.justinsmith.bellcrush.timer.WeekStanding
import dev.justinsmith.bellcrush.ui.PhaseColors
import dev.justinsmith.bellcrush.ui.Spacing
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * The home-screen widget: the bell standing on how many days were trained this week, out of the goal set on Plan (the
 * figure alone with no goal), the streak under it, and Workout and Strength, which start one as the launcher's
 * shortcuts do (through [ShortcutActivity], so a workout already running is kept). Its words are the host's
 * resources, its colours the workout page's ([PhaseColors]) on every theme: a widget sits on the wallpaper, as the
 * workout sits on its dark ground. The standing comes from the container's [WeekStandingSource], which
 * `BellcrushApplication` started before any receiver ran; it draws once the stores are read, Glance's loading layout
 * showing until then. One layout per size: a row for a short widget, the week over the buttons for a tall one, beside
 * them for a wide one. The picker's preview (Android 15 and up, published by [WidgetPreview]) is the same content
 * over a sample week.
 */
class WeekWidget :
    GlanceAppWidget(),
    KoinComponent {
    private val source: WeekStandingSource by inject()

    /** The bell is as tall as the widget lets it be, so it is drawn for the very size it has. */
    override val sizeMode: SizeMode = SizeMode.Exact
    override val previewSizeMode: PreviewSizeMode = SizeMode.Responsive(setOf(WidgetSizes.preview))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        show(context, source.standing.filterNotNull().first())
    }

    /** The picker's preview: a week part way to its goal, on a streak, so each part of the widget shows. */
    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        show(context, PREVIEW_WEEK)
    }

    private suspend fun show(context: Context, standing: WeekStanding) {
        val workout = shortcut(context, Shortcut.StartWorkout)
        val lift = shortcut(context, Shortcut.LiftSession)
        provideContent { WeekWidgetContent(standing, workout, lift) }
    }

    /** What the launcher's shortcut sends; the data keeps the two actions' pending intents apart. */
    private fun shortcut(context: Context, shortcut: Shortcut): Action =
        actionStartActivity(
            Intent(context, ShortcutActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .setData(Uri.parse("bellcrush://shortcut/${shortcut.id}"))
                .putExtra(ShortcutActivity.EXTRA_SHORTCUT, shortcut.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )

    private companion object {
        val PREVIEW_WEEK = WeekStanding(count = 3, goal = 5, streak = 2)
    }
}

@Composable
private fun WeekWidgetContent(standing: WeekStanding, workout: Action, lift: Action) {
    val size = LocalSize.current
    Box(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_card))) {
        when {
            size.height < WidgetSizes.tallFrom -> CompactRow(standing, workout, lift)
            size.width < WidgetSizes.wideFrom -> TallColumn(standing, workout, lift)
            else -> WideRow(standing, workout, lift)
        }
    }
}

/** One row: the week, its words where they fit, and the two starts as the shortcuts' glyphs. */
@Composable
private fun CompactRow(standing: WeekStanding, workout: Action, lift: Action) {
    val size = LocalSize.current
    Box(GlanceModifier.fillMaxSize()) {
        WeekPicture(standing, size.height)
        Row(
            GlanceModifier.fillMaxSize().padding(end = Spacing.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(GlanceModifier.width(size.height * WidgetSizes.STAGE + Spacing.space4))
            Box(GlanceModifier.defaultWeight()) {
                if (size.width >= WidgetSizes.wideFrom) Words(standing)
            }
            IconButton(WorkoutLook, R.drawable.widget_glyph_workout, workout)
            Spacer(GlanceModifier.width(Spacing.space8))
            IconButton(LiftLook, R.drawable.widget_glyph_lift, lift)
        }
    }
}

/** The week over its words, and the starts across the foot. */
@Composable
private fun TallColumn(standing: WeekStanding, workout: Action, lift: Action) {
    val under = WidgetSizes.words + WidgetSizes.button + Spacing.space12 + Spacing.space8 + Spacing.space4
    val size = LocalSize.current
    Column(GlanceModifier.fillMaxSize()) {
        Box(GlanceModifier.fillMaxWidth().defaultWeight()) {
            WeekPicture(standing, minOf(size.height - under, size.width / WidgetSizes.STAGE))
        }
        Column(
            GlanceModifier.fillMaxWidth().padding(
                start = Spacing.space12,
                top = Spacing.space4,
                end = Spacing.space12,
                bottom = Spacing.space12,
            ),
        ) {
            Box(GlanceModifier.height(WidgetSizes.words), contentAlignment = Alignment.CenterStart) {
                Words(standing, streak = false)
            }
            Spacer(GlanceModifier.height(Spacing.space8))
            Row(GlanceModifier.fillMaxWidth()) {
                StartButton(WorkoutLook, workout, GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(Spacing.space8))
                StartButton(LiftLook, lift, GlanceModifier.defaultWeight())
            }
        }
    }
}

/** The week from the top of the widget to its foot, its shadow run out behind the words and the starts. */
@Composable
private fun WideRow(standing: WeekStanding, workout: Action, lift: Action) {
    val size = LocalSize.current
    val beside = size.width - WidgetSizes.buttonWide - Spacing.space12 - Spacing.space8
    Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
        WeekPicture(standing, minOf(size.height, beside / WidgetSizes.STAGE))
        Row(GlanceModifier.fillMaxSize().padding(Spacing.space12)) {
            Spacer(GlanceModifier.defaultWeight())
            Column(GlanceModifier.width(WidgetSizes.buttonWide).fillMaxHeight()) {
                Words(standing)
                Spacer(GlanceModifier.defaultWeight())
                StartButton(WorkoutLook, workout, GlanceModifier.fillMaxWidth())
                Spacer(GlanceModifier.height(Spacing.space8))
                StartButton(LiftLook, lift, GlanceModifier.fillMaxWidth())
            }
        }
    }
}

/**
 * The bell standing on the days trained, [tall] on the widget's left, read as "3 of 5 days trained". A remote view
 * can't draw it, so each number a week can come to is a picture (`tools/render_icon_3d.py`), wider than the bell needs
 * for the shadow it throws, which runs on as far as the widget does.
 */
@Composable
private fun WeekPicture(standing: WeekStanding, tall: Dp) {
    val resources = LocalContext.current.resources
    val goal = standing.goal
    val description = if (goal != null) {
        resources.getString(R.string.widget_goal_cd, standing.count, goal)
    } else {
        resources.getQuantityString(R.plurals.widget_count, standing.count, standing.count)
    }
    Image(
        ImageProvider(WEEKS[standing.count.coerceIn(WEEKS.indices)]),
        contentDescription = description,
        modifier = GlanceModifier.size(tall * WidgetSizes.PICTURE, tall),
    )
}

private val WEEKS = listOf(
    R.drawable.week_0,
    R.drawable.week_1,
    R.drawable.week_2,
    R.drawable.week_3,
    R.drawable.week_4,
    R.drawable.week_5,
    R.drawable.week_6,
    R.drawable.week_7,
)

/** Where the week stands in words, and the [streak] when there is one. */
@Composable
private fun Words(standing: WeekStanding, streak: Boolean = true) {
    val resources = LocalContext.current.resources
    val goal = standing.goal
    val caption = when {
        goal == null -> resources.getString(R.string.widget_this_week)
        standing.goalMet -> resources.getString(R.string.widget_goal_met)
        else -> (goal - standing.count).let { resources.getQuantityString(R.plurals.widget_goal_left, it, it) }
    }
    Column {
        Text(
            caption,
            style = TextStyle(ColorProvider(PhaseColors.ink), WidgetSizes.caption, FontWeight.Bold),
            maxLines = 2,
        )
        if (streak && standing.streak > 0) {
            Text(
                resources.getQuantityString(R.plurals.widget_streak, standing.streak, standing.streak),
                style = TextStyle(ColorProvider(PhaseColors.ink), WidgetSizes.streak, FontWeight.Medium),
                maxLines = 1,
            )
        }
    }
}

/** A start button's words and colours: the shortcut's label and its long form, the fill and the ink on it. */
private class StartLook(
    @StringRes val label: Int,
    @StringRes val description: Int,
    @DrawableRes val fill: Int,
    val ink: Color,
)

/** A workout pressed as solid as the number, and a strength session beside it in its shade. */
private val WorkoutLook = StartLook(
    R.string.shortcut_start_workout,
    R.string.shortcut_start_workout_long,
    R.drawable.widget_button_primary,
    PhaseColors.onGround,
)
private val LiftLook = StartLook(
    R.string.shortcut_lift_session,
    R.string.shortcut_lift_session_long,
    R.drawable.widget_button_secondary,
    PhaseColors.ink,
)

@Composable
private fun StartButton(look: StartLook, action: Action, modifier: GlanceModifier = GlanceModifier) {
    val context = LocalContext.current
    val words = context.getString(look.description)
    Box(
        modifier
            .height(WidgetSizes.button)
            .background(ImageProvider(look.fill))
            .clickable(action)
            .semantics { contentDescription = words },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            context.getString(look.label),
            style = TextStyle(
                ColorProvider(look.ink),
                WidgetSizes.label,
                FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun IconButton(look: StartLook, @DrawableRes glyph: Int, action: Action) {
    val words = LocalContext.current.getString(look.description)
    Box(
        GlanceModifier
            .size(WidgetSizes.button)
            .background(ImageProvider(look.fill))
            .clickable(action)
            .semantics { contentDescription = words },
        contentAlignment = Alignment.Center,
    ) {
        Image(ImageProvider(glyph), contentDescription = null, modifier = GlanceModifier.size(WidgetSizes.glyph))
    }
}
