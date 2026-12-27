package dev.justinsmith.interval.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import dev.justinsmith.interval.history.UpNextItem
import dev.justinsmith.interval.timer.Flow
import dev.justinsmith.interval.timer.builtInFlows
import dev.justinsmith.interval.timer.matching

/** The flow a planned mobility workout is, known again by its shape; null for an interval one. */
internal val UpNextItem.Planned.flow: Flow? get() = builtInFlows.matching(config)
