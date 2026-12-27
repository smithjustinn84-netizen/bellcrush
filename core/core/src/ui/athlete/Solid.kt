package dev.justinsmith.bellcrush.ui.athlete

import kotlin.io.encoding.Base64
import kotlin.math.abs

/**
 * What a pane is made of, which picks its row of a [Palette]. Those down to [Lining] are the athlete's own. Ink is
 * drawn where two of different [line]s meet; one of [PLAIN] lies on another, and has none.
 */
internal enum class Stuff(val line: Int) {
    Skin(line = 1),
    Hair(line = 2),
    Tank(line = 3),
    Shorts(line = 4),
    Panel(line = 4),
    Shoe(line = 5),
    Tongue(line = 6),
    Accent(line = 5),
    Heel(line = 5),
    Midsole(line = 7),
    Outsole(line = 7),
    Brow(line = PLAIN),
    Eye(line = PLAIN),
    White(line = PLAIN),
    Lips(line = PLAIN),
    Strap(line = 8),
    Watch(line = 8),
    Lining(line = 15),
    Weight(line = 9),
    Steel(line = 10),
    Iron(line = 16),
    Pad(line = 11),
    Frame(line = 12),
    Band(line = 13),
    Mat(line = 14),
}

internal const val PLAIN = 0

/**
 * A mesh of flat panes at rest: where each corner is, and of each pane its four corners (the last given twice for one
 * of three), what it is made of, how much sky it sees past the hollows round it, and (for the athlete) the bones that
 * turn its corners. Never changed once made, so every figure on a screen draws the same one.
 */
internal class Solid(
    val points: FloatArray,
    val panes: IntArray,
    val stuff: ByteArray,
    val sky: FloatArray,
    /** Four bones a corner and each one's share, or none for a thing moved whole. */
    val bones: ByteArray? = null,
    val shares: FloatArray? = null,
) {
    val pointCount = points.size / 3
    val paneCount = panes.size / 4

    /**
     * Every edge, as [EDGE] numbers: the two corners it runs between, as the first triangle beside it goes round, then
     * that triangle and the one on its other side, or -1 at a rim. Pane n's triangles are 2n and 2n + 1.
     */
    val edges: IntArray = edgesOf(points, panes)

    companion object {
        const val EDGE = 4
    }
}

@Suppress("detekt.MagicNumber") // Three numbers to a corner, and four corners to a pane.
private fun edgesOf(points: FloatArray, panes: IntArray): IntArray {
    // Corners in one place are one, though a thing made a surface at a time gives each surface its own.
    val places = HashMap<Triple<Float, Float, Float>, Int>(points.size)
    val place = IntArray(points.size / 3) { v ->
        places.getOrPut(Triple(points[3 * v], points[3 * v + 1], points[3 * v + 2])) { v }
    }
    val open = HashMap<Long, IntArray>(panes.size)
    val out = ArrayList<IntArray>(panes.size)
    fun edge(a: Int, b: Int, triangle: Int) {
        val from = place[a].toLong()
        val to = place[b].toLong()
        if (from == to) return
        val twin = open.remove(to * PLACES + from)
        if (twin == null) {
            val edge = intArrayOf(a, b, triangle, -1)
            open[from * PLACES + to] = edge
            out += edge
        } else {
            twin[Solid.EDGE - 1] = triangle
        }
    }
    for (pane in 0..<panes.size / 4) {
        val a = panes[4 * pane]
        val b = panes[4 * pane + 1]
        val c = panes[4 * pane + 2]
        val d = panes[4 * pane + 3]
        edge(a, b, 2 * pane)
        edge(b, c, 2 * pane)
        edge(c, a, 2 * pane)
        if (d == c) continue
        edge(a, c, 2 * pane + 1)
        edge(c, d, 2 * pane + 1)
        edge(d, a, 2 * pane + 1)
    }
    return IntArray(out.size * Solid.EDGE) { out[it / Solid.EDGE][it % Solid.EDGE] }
}

private const val PLACES = 1L shl 24

/** The athlete's mesh and the joints it turns about, as `tools/athlete3d` packs them: one half, mirrored here. */
internal class AthleteBody(val solid: Solid, private val marks: FloatArray) {
    /** Joint [mark] at rest, on the right or, [left], mirrored to it. */
    fun mark(mark: Mark, left: Boolean = false): Vec {
        val i = mark.ordinal * 3
        return Vec(marks[i], marks[i + 1], if (left) -marks[i + 2] else marks[i + 2])
    }

    companion object {
        /** The one athlete, for every figure on a screen. */
        val shared: AthleteBody by lazy { unpacked(AthleteMesh.packed()) }
    }
}

/** The points and ways the pack gives, in its order (`mesh.landmarks`). */
internal enum class Mark {
    Hips,
    Waist,
    ChestBase,
    Neck,
    Head,
    Shoulder,
    Elbow,
    Wrist,
    Knuckle,
    Finger2,
    Finger3,
    Thumb1,
    Thumb2,
    Hip,
    Knee,
    Ankle,
    Ball,
    Along,
    Thumbward,
    Palmward,
}

/** The bones in the pack's order: the trunk's, then the right side's; the left's are the same again after them. */
internal object Bone {
    const val PELVIS = 0
    const val WAIST = 1
    const val CHEST = 2
    const val NECK = 3
    const val HEAD = 4
    const val SHOULDER_HALF = 5
    const val UPPER_ARM = 6
    const val ELBOW_HALF = 7
    const val FOREARM = 8
    const val FOREARM_TWIST = 9
    const val HAND = 10
    const val FINGERS_1 = 11
    const val FINGERS_2 = 12
    const val FINGERS_3 = 13
    const val THUMB_1 = 14
    const val THUMB_2 = 15
    const val HIP_HALF = 16
    const val THIGH = 17
    const val KNEE_HALF = 18
    const val SHIN = 19
    const val FOOT = 20
    const val TOES = 21

    /** How many the pack has, and how far on the left's are from the right's. */
    const val PACKED = 22
    const val LEFT = 17
    const val ATHLETE = PACKED + LEFT
}

/** Reads the pack `tools/athlete3d/pack.py` writes, little end first. */
@Suppress("detekt.MagicNumber") // A byte's own bits.
private class Reader(private val bytes: ByteArray) {
    private var next = 0

    fun byte(): Int = bytes[next++].toInt() and 0xFF

    fun short(): Int = byte() or (byte() shl 8)

    fun float(): Float = Float.fromBits(short() or (short() shl 16))
}

@Suppress("detekt.MagicNumber") // The pack's own layout, as `pack.py` writes it.
private fun unpacked(text: String): AthleteBody {
    val read = Reader(Base64.Mime.decode(text))
    val half = read.short()
    val halfPanes = read.short()
    val shared = halfPanes - read.short()
    val low = FloatArray(3) { read.float() }
    val step = FloatArray(3) { read.float() }
    val marks = FloatArray(Mark.entries.size * 3) { read.float() }
    // Side to side from the middle out, so the same distance is the same number either way.
    val points = FloatArray(half * 3) {
        if (it % 3 == 2) (read.short() - 32767.5f) * step[2] else low[it % 3] + read.short() * step[it % 3]
    }
    val bones = ByteArray(half * 4) { read.byte().toByte() }
    val shares = FloatArray(half * 4) { read.byte() / 255f }
    val panes = IntArray(halfPanes * 4) { read.short() }
    val stuff = ByteArray(halfPanes) { read.byte().toByte() }
    val sky = FloatArray(halfPanes) { read.byte() / 255f }

    // The left: every corner off the middle again, z turned over. One on the middle is both halves'.
    val twin = IntArray(half)
    var count = half
    for (v in 0..<half) twin[v] = if (abs(points[3 * v + 2]) < ON_MIDDLE) v else count++
    val allPoints = points.copyOf(count * 3)
    val allBones = bones.copyOf(count * 4)
    val allShares = shares.copyOf(count * 4)
    for (v in 0..<half) {
        val t = twin[v]
        if (t == v) {
            allPoints[3 * v + 2] = 0f
            continue
        }
        allPoints[3 * t] = points[3 * v]
        allPoints[3 * t + 1] = points[3 * v + 1]
        allPoints[3 * t + 2] = -points[3 * v + 2]
        for (n in 0..3) {
            val bone = bones[4 * v + n].toInt()
            allBones[4 * t + n] = (if (bone >= Bone.SHOULDER_HALF) bone + Bone.LEFT else bone).toByte()
            allShares[4 * t + n] = shares[4 * v + n]
        }
    }
    // The last panes, a watch's and the hair's, are the left's alone, so the right's come without them.
    val allPanes = panes.copyOf((shared + halfPanes) * 4)
    val allStuff = stuff.copyOf(shared + halfPanes)
    val allSky = sky.copyOf(shared + halfPanes)
    for (pane in 0..<halfPanes) {
        val to = shared + pane
        val from = 4 * pane
        // Round the other way, and one of three still ends on its last corner twice.
        val three = panes[from + 3] == panes[from + 2]
        allPanes[4 * to] = twin[panes[from]]
        allPanes[4 * to + 1] = twin[panes[from + if (three) 2 else 3]]
        allPanes[4 * to + 2] = twin[panes[from + if (three) 1 else 2]]
        allPanes[4 * to + 3] = twin[panes[from + 1]]
        allStuff[to] = stuff[pane]
        allSky[to] = sky[pane]
    }
    return AthleteBody(Solid(allPoints, allPanes, allStuff, allSky, allBones, allShares), marks)
}

private const val ON_MIDDLE = 1e-4f
