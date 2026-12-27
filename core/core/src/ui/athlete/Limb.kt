package dev.justinsmith.bellcrush.ui.athlete

import androidx.compose.ui.geometry.Offset

/** One side's arm and leg in the round. [out] points away from the figure's middle. */
internal class Limb {
    val out = Vec()
    val shoulder = Vec()
    val elbow = Vec()
    val wrist = Vec()

    /** Which way the forearm folds at the elbow, square to the arm. */
    val fold = Vec()

    /** The hand: along it, toward its thumb and out of its palm. */
    val along = Vec()
    val thumb = Vec()
    val palm = Vec()

    /** How far the forearm is turned over, in radians, from the thumb on the biceps' side. */
    var turned = 0f

    /** From an open hand at 0 to a fist at 1. */
    var curl = 0f

    /** The middle of what the fist closes on. */
    val grip = Vec()

    val hip = Vec()
    val knee = Vec()
    val ankle = Vec()

    /** Which way the kneecap faces, square to the leg. */
    val kneecap = Vec()
    val foot = Vec()
    val instep = Vec()

    /** How far the toes are bent back, in radians: a heel up off the floor. */
    var toes = 0f

    /** Where the ankle stays all through the rep, or null: it moves. */
    var pinned: Offset? = null

    /** For a rep that breaks into the one that has it [pinned], where its own pose has the foot then. */
    var leaves: Offset? = null

    /** How high the foot is held off what is under it, and the height of that. */
    var lifted = 0f
    var under = 0f
}

/** A weight in the round: its middle where it is held, which way it hangs, and the way its handle runs. */
internal class Held {
    val at = Vec()
    val down = Vec()
    val handle = Vec()
    var shown = false
}
