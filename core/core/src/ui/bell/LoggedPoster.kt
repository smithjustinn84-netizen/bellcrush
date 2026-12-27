package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.windowDpSize

/** What the words of a [LoggedPoster] are written on: the [body]'s wall with the lights down. */
fun loggedField(body: BellBody): Field = StageLight.night(body).field

/**
 * What a page about work that is over opens on: the lights down, and the [body] it was done with asleep on what it came
 * to ([figure], which is read aloud as [said]), over the [pile] it left. A tap wakes it for a moment. With something
 * else [beside] it, its words stay under it whatever the window's shape.
 */
@Composable
fun LoggedPoster(
    body: BellBody,
    figure: String,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    said: String = figure,
    pile: StagePile? = null,
    beside: Boolean = false,
    bar: @Composable RowScope.() -> Unit = {},
    words: @Composable ColumnScope.() -> Unit,
) {
    // The whole of it: what is after a decimal point is not worth a figure this size.
    val figures = figure.substringBefore('.').filter { it.isDigit() || it == ':' }
    StagePoster(
        body,
        insets,
        stage = { head, room ->
            GripStage(
                SetOnStage(Unit, body, figures, pile = pile),
                asleep = true,
                head,
                room.semantics { text = AnnotatedString(said) },
            )
        },
        modifier,
        night = true,
        share = StageShare.QUIET,
        beside = beside || windowDpSize().height >= Sizes.posterBeside,
        bar = bar,
        words = words,
    )
}
