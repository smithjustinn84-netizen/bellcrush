package dev.justinsmith.bellcrush.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.workout_class_logged
import dev.justinsmith.bellcrush.workout.resources.workout_class_undo
import dev.justinsmith.bellcrush.workout.resources.workout_not_saved
import dev.justinsmith.bellcrush.workout.resources.workout_saved
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

// What the summary says was kept of the workout: its entry in the log, and for sparring the day's class.

/** "Saved to your log" once it is, and that it couldn't be where it hasn't been for longer than a save takes. */
@Composable
internal fun SavedLine(saved: Boolean, modifier: Modifier = Modifier) {
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(saved) {
        delay(Motion.COUNT_UP_MILLIS.toLong())
        late = !saved
    }
    if (!saved) {
        if (late) {
            Text(
                stringResource(Res.string.workout_not_saved),
                modifier,
                style = BellcrushTheme.type.label,
                color = BellcrushTheme.workout.onGround,
            )
        }
        return
    }
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        Icon(
            BellcrushIcons.Check,
            contentDescription = null,
            tint = BellcrushTheme.workout.onGroundDim,
            modifier = Modifier.size(Sizes.icon),
        )
        Text(
            stringResource(Res.string.workout_saved),
            style = BellcrushTheme.type.meta,
            color = BellcrushTheme.workout.onGroundDim,
        )
    }
}

/** A workout of sparring was the day's class: said, with the way to take the class back and keep the workout. */
@Composable
internal fun ClassLoggedLine(onUndo: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().tile().padding(start = Spacing.space16, end = Spacing.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.workout_class_logged),
            style = BellcrushTheme.type.label,
            color = BellcrushTheme.palette.text,
            modifier = Modifier.weight(1f),
        )
        QuietTextButton(stringResource(Res.string.workout_class_undo), onUndo)
    }
}
