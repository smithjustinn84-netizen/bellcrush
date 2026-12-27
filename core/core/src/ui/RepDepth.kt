package dev.justinsmith.bellcrush.ui

import androidx.compose.runtime.Immutable

/**
 * What a rep's flat pose leaves out, for the athlete to be stood in the round. Seen from the side a pose says it all
 * but how wide the feet and hands are, which follow from what is held. Seen from the front or above it can't say how
 * near the eye a hand or a foot is, so the few that go that way say it here, in shares of standing height: from the
 * hips' own plane from the front, off the mat from above.
 *
 * A null is as far toward the eye as the limb's length leaves once the pose has it across the picture: an arm drawn
 * short is reaching out of it.
 */
@Immutable
data class RepDepth(
    val hand: Float? = null,
    val farHand: Float? = hand,
    val foot: Float? = 0f,
    val farFoot: Float? = foot,
    /** The hips and the shoulders. A null for the shoulders leans the trunk to the eye as far as it is drawn short. */
    val hips: Float = 0f,
    val neck: Float? = null,
    /** Face down, the back to the eye. */
    val prone: Boolean = false,
    /** How far a hand on both horns goes round behind the head ([BodyPose.armsBehind]) rather than staying put. */
    val aroundHead: Boolean = false,
    /** The hands held on the ankles, wherever those go. */
    val handsOnFeet: Boolean = false,
    /**
     * Which way a knee or an elbow bends: how much toward the eye against how the pose draws it. Seen from the side,
     * how much further out an elbow points than it would.
     */
    val kneeOut: Float = 1f,
    val elbowOut: Float = 0f,
    /**
     * Seen from the side, lying or propped on its near side, facing the eye: the pose's shoulder and hip are the lower
     * ones, and the far limbs are the upper.
     */
    val onSide: Boolean = false,
    /** Seen from the side, face up with the head the way the figure faces: under a bar, say. */
    val faceUp: Boolean = false,
    /** Seen from the side, where the near foot is from the middle when not under its own hip: across it, under 0. */
    val footAcross: Float? = null,
    /** With it, how much further ahead that foot is than the pose draws it: its shin lies across the picture. */
    val footAhead: Float = 0f,
    /** Seen from the side, each foot from the middle, where what is held doesn't say. */
    val stance: Float? = null,
    /** Seen from the side, each hand from the middle, where what is held doesn't say. */
    val grip: Float? = null,
    /** Seen from the side, how much further round to its front it is seen from, in degrees. */
    val turned: Float = 0f,
    /** A bar is held from under it, the palms toward the face. */
    val underhand: Boolean = false,
    /** Hands on the floor are on their backs. */
    val palmsUp: Boolean = false,
)
