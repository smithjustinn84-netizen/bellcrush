package dev.justinsmith.bellcrush.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import dev.justinsmith.bellcrush.history.UpNextItem
import dev.justinsmith.bellcrush.timer.Flow
import dev.justinsmith.bellcrush.timer.builtInFlows
import dev.justinsmith.bellcrush.timer.matching

/** The flow a planned mobility workout is, known again by its shape; null for an interval one. */
internal val UpNextItem.Planned.flow: Flow? get() = builtInFlows.matching(config)
