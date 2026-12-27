package dev.justinsmith.bellcrush.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import dev.justinsmith.bellcrush.ui.athlete.AthletePose
import dev.justinsmith.bellcrush.ui.athlete.Easel
import dev.justinsmith.bellcrush.ui.athlete.Floor
import dev.justinsmith.bellcrush.ui.athlete.Gear
import dev.justinsmith.bellcrush.ui.athlete.Held
import dev.justinsmith.bellcrush.ui.athlete.Limb
import dev.justinsmith.bellcrush.ui.athlete.Vec
import kotlin.math.hypot
import kotlin.math.sqrt

/** Where the studio's light comes from, across and down a picture, for whatever is drawn beside the athlete. */
const val STUDIO_LIGHT_X = -0.46f
const val STUDIO_LIGHT_Y = -0.89f

/**
 * Draws [stage]'s athlete at [at] through its rep: the floor and the shadow on it, the weight's path and ribbon, then
 * the body, what it holds and what it is done on, as one picture with whatever is nearer in front.
 */
internal fun DrawScope.drawCanvasScene(
    stage: DemoStage,
    at: Float,
    beatColor: Color,
    faintBell: Color,
    colors: ExerciseDemoColors,
    mode: DemoDisplayMode,
) {
    val rep = stage.pose.rep
    stage.palette.weigh(beatColor)
    stage.poseAt(at)
    if (mode == DemoDisplayMode.Ghost) {
        drawFigure(stage, breath = 0f, ghost = colors.far)
        return
    }
    drawGround(stage, colors)
    if (mode == DemoDisplayMode.Thumb) {
        drawFigure(stage, breath = 0f)
        return
    }
    val pulse = rep.pulseAt(at)
    if (rep.hold != RepHold.Free) drawWeightGlow(stage, pulse, beatColor)
    if (mode == DemoDisplayMode.Detail && rep.showsTrajectory) {
        drawTrajectory(stage, at, beatColor, faintBell, !rep.showsTrail)
    }
    if (rep.showsTrail) {
        stage.layRibbon(at)
        drawRibbon(stage, beatColor)
    }
    drawFigure(stage, breath = rep.breathAt(at))
}

/** The body, what it holds and what it is done on; or, a [ghost], the outline of them all in that ink. */
private fun DrawScope.drawFigure(stage: DemoStage, breath: Float, ghost: Color = Color.Unspecified) {
    val easel = Easel.shared
    val pose = stage.pose
    easel.begin(stage.camera, stage.palette)
    if (ghost != Color.Unspecified) easel.outline(ghost, stage.hairline)
    for (i in stage.furniture.indices) easel.add(stage.furniture[i])
    stage.rig.turn(pose, breath)
    easel.add(stage.body.solid, stage.rig.bones)
    val weight = stage.weight
    if (weight != null) {
        if (pose.weight.shown) easel.add(weight, pose.weight.at, pose.weight.down, pose.weight.handle)
        if (pose.farWeight.shown) easel.add(weight, pose.farWeight.at, pose.farWeight.down, pose.farWeight.handle)
    }
    addBands(easel, pose)
    easel.draw(drawContext.canvas, size.width.toInt(), size.height.toInt(), stage.print)
}

private fun DrawScope.drawGround(stage: DemoStage, colors: ExerciseDemoColors) {
    if (colors.shadow.alpha == 0f) return
    val floor = Floor.shared
    val ground = stage.ground
    floor.begin(stage.camera, stage.palette)
    ground.pool(
        floor,
        colors.reference.copy(alpha = if (colors.onDark) POOL_ON_DARK else POOL_ON_LIGHT),
        stage.poolAt.x,
        stage.poolAt.y,
        stage.poolRadius,
        stage.floor,
    )
    stage.mat?.let(floor::add)
    for (prop in stage.pose.rep.props) if (prop is RepWall) addWall(floor, prop, colors)
    ground.clear(stage.camera)
    castAll(stage)
    ground.shadow(floor, colors.shadow)
    floor.draw(drawContext.canvas, size.width.toInt(), size.height.toInt())
}

/** A wall as a pane that fades out to its sides and its top, so it stands behind the figure and not over it. */
private fun addWall(floor: Floor, wall: RepWall, colors: ExerciseDemoColors) {
    var last = -1
    for (row in 0..WALL_ROWS) {
        val up = row / WALL_ROWS.toFloat()
        var first = -1
        for (column in 0..WALL_COLUMNS) {
            val across = column / WALL_COLUMNS.toFloat() * 2f - 1f
            val fade = (1f - across * across) * (1f - up * up * up)
            val color = colors.reference.copy(alpha = WALL_ALPHA * fade)
            val v = floor.point(wall.x, up * WALL_HIGH, across * DemoStage.WALL_HALF, color.toArgb())
            if (first < 0) first = v
        }
        if (last >= 0) {
            for (column in 0..<WALL_COLUMNS) {
                floor.pane(last + column, last + column + 1, first + column + 1, first + column)
            }
        }
        last = first
    }
}

private val from = Vec()
private val to = Vec()

@Suppress("detekt.MagicNumber") // How thick each part of a body is, in shares of its height.
private fun castAll(stage: DemoStage) {
    val pose = stage.pose
    val ground = stage.ground
    ground.cast(pose.hips, pose.neck, 0.085f)
    from.set(pose.neck).add(pose.up, 0.115f)
    ground.cast(from, from, 0.065f)
    castLimbs(stage, pose.rightSide)
    castLimbs(stage, pose.leftSide)
    if (pose.weight.shown) castWeight(stage, pose.weight)
    if (pose.farWeight.shown) castWeight(stage, pose.farWeight)
    for (prop in pose.rep.props) {
        if (prop is RepBench) {
            for (z in -1..1 step 2) {
                from.set(prop.from, prop.height * 0.35f, z * 0.06f)
                to.set(prop.to, prop.height * 0.35f, z * 0.06f)
                ground.cast(from, to, 0.055f)
            }
        }
    }
}

@Suppress("detekt.MagicNumber") // As above.
private fun castLimbs(stage: DemoStage, limb: Limb) {
    val ground = stage.ground
    ground.cast(limb.hip, limb.knee, 0.052f)
    ground.cast(limb.knee, limb.ankle, 0.036f)
    from.set(limb.ankle).add(limb.instep, -0.025f).add(limb.foot, -0.02f)
    to.set(limb.ankle).add(limb.instep, -0.028f).add(limb.foot, 0.10f)
    ground.cast(from, to, 0.028f)
    ground.cast(limb.shoulder, limb.elbow, 0.030f)
    ground.cast(limb.elbow, limb.wrist, 0.024f)
}

@Suppress("detekt.MagicNumber") // As above.
private fun castWeight(stage: DemoStage, held: Held) {
    val rep = stage.pose.rep
    if (rep.hold == RepHold.Bar) {
        for (side in -1..1 step 2) {
            from.set(held.at).add(held.handle, 0.333f * side)
            stage.ground.cast(from, from, 0.09f)
        }
        return
    }
    val at = held.middle(rep)
    stage.ground.cast(at, at, BodyProportions.BELL_RADIUS)
}

/** Each band as two strands between what holds its ends. */
private fun addBands(easel: Easel, pose: AthletePose) {
    val rep = pose.rep
    for (band in rep.bands) {
        val both = band.from == RepBandEnd.Hand && !rep.oneSided
        val knees = band.from == RepBandEnd.Knee
        for (strand in -1..1 step 2) {
            val side = if (strand > 0 || !both) pose.near else pose.far
            bandEnd(band.from, pose, side, strand, from)
            bandEnd(band.to, pose, side, strand, to)
            if (!both && !knees && band.from != RepBandEnd.Neck) {
                from.y += strand * STRANDS_APART
                to.y += strand * STRANDS_APART
            }
            addStrand(easel)
        }
    }
}

private val way = Vec()
private val round = Vec()

/** A strand from [from] to [to], thinner the further it is stretched. */
private fun addStrand(easel: Easel) {
    way.between(from, to)
    val long = way.length.coerceAtLeast(STRANDS_APART)
    way.unit()
    round.set(0f, 0f, 1f).squareTo(way, X_AXIS)
    easel.add(Gear.strand, from, way, round, long, sqrt(STRAND_AT / long).coerceIn(STRAND_THIN, STRAND_THICK))
}

private val X_AXIS = Vec(1f, 0f, 0f)

@Suppress("detekt.MagicNumber") // Where on a body a band sits.
private fun bandEnd(end: RepBandEnd, pose: AthletePose, side: Limb, strand: Int, into: Vec) {
    when (end) {
        RepBandEnd.Hand -> into.set(side.grip)

        RepBandEnd.FarHand -> into.set(pose.far.grip)

        RepBandEnd.Foot -> into.set(side.ankle).add(side.instep, -0.034f).add(side.foot, 0.045f)

        RepBandEnd.Knee -> atKnee(pose.near, strand, into)

        RepBandEnd.FarKnee -> atKnee(pose.far, strand, into)

        RepBandEnd.Neck -> into.set(pose.neck).add(pose.up, 0.02f).add(pose.front, -0.045f)
            .add(pose.right, 0.05f * strand)

        is RepBandEnd.Post -> into.set(end.at.x, end.at.y, 0f)
    }
}

/** Just over the knee, in front of the thigh or behind it: a loop round both. */
@Suppress("detekt.MagicNumber") // As above.
private fun atKnee(limb: Limb, strand: Int, into: Vec) {
    into.set(limb.knee).toward(limb.hip, 0.16f).add(limb.kneecap, 0.046f * strand).add(limb.out, 0.018f)
}

/** Dashed trajectory path, rest-pose rings, and (when not using the ribbon) active solid trail. */
private fun DrawScope.drawTrajectory(
    stage: DemoStage,
    progress: Float,
    color: Color,
    faint: Color,
    drawLineTrail: Boolean,
) {
    drawPath(stage.trajectory, faint, style = stage.pathStyle)
    for (index in 0..<stage.keyMarkCount) {
        val at = Offset(stage.keyMarks[2 * index], stage.keyMarks[2 * index + 1])
        drawCircle(faint, stage.halo * DemoStage.KEY_MARK, at, style = stage.markStyle)
    }
    if (drawLineTrail) {
        drawPath(stage.trailTo(progress, DemoStage.TRAIL_SHARE), faint, style = stage.trailStyle)
        drawPath(stage.trailTo(progress, DemoStage.TRAIL_SHARE * HALF), color, style = stage.trailStyle)
    }
}

/** A flare round the weight as a drive starts, and a little of it while the rep goes. */
private fun DrawScope.drawWeightGlow(stage: DemoStage, pulse: Float, color: Color) {
    val at = stage.camera.place(stage.pose.weight.middle(stage.pose.rep))
    val radius = GLOW_REACH * stage.camera.scale * (1f + pulse * GLOW_FLARE)
    val peak = GLOW_ALPHA + pulse * GLOW_PULSE_ALPHA
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = peak),
            GLOW_MIDDLE to color.copy(alpha = peak * GLOW_MIDDLE),
            1f to color.copy(alpha = 0f),
            center = at,
            radius = radius,
        ),
        radius = radius,
        center = at,
    )
}

/** The tapered ribbon a moving weight leaves, with a brighter streak down its middle. */
private fun DrawScope.drawRibbon(stage: DemoStage, color: Color) {
    val scale = stage.camera.scale
    drawRibbon(stage, color, RIBBON_TAIL * scale, RIBBON_HEAD * scale, RIBBON_ALPHA)
    drawRibbon(stage, color, RIBBON_TAIL * scale * CORE, RIBBON_HEAD * scale * CORE, RIBBON_CORE_ALPHA)
}

private fun DrawScope.drawRibbon(stage: DemoStage, color: Color, tail: Float, head: Float, alpha: Float) {
    val count = stage.ribbonCount
    val points = stage.ribbon
    val path = stage.scratch
    var normalX = 0f
    var normalY = 0f
    for (i in 0..<count) {
        val before = 2 * (i - 1).coerceAtLeast(0)
        val after = 2 * (i + 1).coerceAtMost(count - 1)
        val dx = points[after] - points[before]
        val dy = points[after + 1] - points[before + 1]
        val long = hypot(dx, dy)
        val lastX = normalX
        val lastY = normalY
        if (long > MIN_STEP) {
            normalX = -dy / long
            normalY = dx / long
        }
        if (i == 0) continue
        val share = i / (count - 1f)
        val wide = tail + (head - tail) * share
        val was = tail + (head - tail) * (i - 1) / (count - 1f)
        val x = points[2 * i]
        val y = points[2 * i + 1]
        val fromX = points[2 * i - 2]
        val fromY = points[2 * i - 1]
        path.rewind()
        path.moveTo(fromX + lastX * was, fromY + lastY * was)
        path.lineTo(x + normalX * wide, y + normalY * wide)
        path.lineTo(x - normalX * wide, y - normalY * wide)
        path.lineTo(fromX - lastX * was, fromY - lastY * was)
        path.close()
        drawPath(path, color.copy(alpha = alpha * share * share))
    }
}

private const val HALF = 0.5f
private const val POOL_ON_DARK = 0.85f
private const val POOL_ON_LIGHT = 0.75f
private const val WALL_ROWS = 10
private const val WALL_COLUMNS = 10
private const val WALL_HIGH = 0.95f
private const val WALL_ALPHA = 0.9f
private const val STRANDS_APART = 0.006f
private const val STRAND_AT = 0.35f
private const val STRAND_THIN = 0.7f
private const val STRAND_THICK = 1.3f
private const val GLOW_REACH = 0.16f
private const val GLOW_FLARE = 0.35f
private const val GLOW_ALPHA = 0.14f
private const val GLOW_PULSE_ALPHA = 0.22f
private const val GLOW_MIDDLE = 0.42f
private const val RIBBON_TAIL = 0.004f
private const val RIBBON_HEAD = 0.030f
private const val CORE = 0.42f
private const val RIBBON_ALPHA = 0.30f
private const val RIBBON_CORE_ALPHA = 0.50f
private const val MIN_STEP = 0.01f
