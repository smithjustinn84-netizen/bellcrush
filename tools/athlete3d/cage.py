"""The exercise demos' athlete as a cage of flat panes, each corner placed by hand after the turnaround it was drawn from.

In shares of standing height: x is to the figure's side, y ahead, z up, the soles on the floor. Only the x > 0 half is
described, and mirrored in the app, but for the watch, which is on the left wrist alone. It stands with its arms
halfway out, so a shoulder has as far to go up as down. Joints sit where core's `BodyProportions` has them, which is
what lets the app's poses turn this body. A pane is four corners, or three, counterclockwise from outside; what it is
made of changes only along panes' edges, so every hem is a clean line.
"""

import numpy as np

# Joints of the half that is described. Lengths between them are BodyProportions': shin .24, thigh .245, torso .29,
# upper arm .17, forearm .15, wrist to grip .045.
HIP = np.array((0.052, 0.0, 0.525))
KNEE = HIP + 0.245 * np.array((0.0715, 0.018, -0.9973))
ANKLE = KNEE + 0.24 * np.array((0.0630, -0.045, -0.9970))
SHOULDER = np.array((0.102, -0.008, 0.815))
ARM = np.array((0.7071, 0.0, -0.7071))
ELBOW = SHOULDER + 0.17 * ARM
FOREARM = np.array((0.7, 0.10, -0.707))
FOREARM = FOREARM / np.linalg.norm(FOREARM)
WRIST = ELBOW + 0.15 * FOREARM
AHEAD = np.array((0.0, 1.0, 0.0))

# Hand axes: along the hand, toward the thumb, and out of the palm.
ALONG = FOREARM
THUMBWARD = AHEAD - ALONG * (AHEAD @ ALONG)
THUMBWARD /= np.linalg.norm(THUMBWARD)
PALMWARD = np.cross(ALONG, THUMBWARD)
if PALMWARD[0] > 0:
    PALMWARD = -PALMWARD

# Each finger: how far toward the thumb it sits, how long, how thick, and where its knuckle is along the hand.
FINGERS = (
    (0.0186, 0.0440, 0.0062, 0.0510),
    (0.0062, 0.0495, 0.0064, 0.0535),
    (-0.0062, 0.0460, 0.0062, 0.0520),
    (-0.0180, 0.0365, 0.0056, 0.0480),
)

# What a pane is made of, in the order of core's `Stuff`.
STUFF = (
    "skin", "hair", "tank", "shorts", "panel", "shoe", "tongue", "accent", "heel", "midsole", "outsole", "brow",
    "eye", "white", "lips", "strap", "watch", "lining",
)  # fmt: skip
KIND = {name: i for i, name in enumerate(STUFF)}

# The bones a corner can be turned by, in the order of core's `Bone`.
BONES = (
    "pelvis", "waist", "chest", "neck", "head",
    "shoulderHalf", "upperArm", "elbowHalf", "forearm", "forearmTwist", "hand",
    "fingers1", "fingers2", "fingers3", "thumb1", "thumb2",
    "hipHalf", "thigh", "kneeHalf", "shin", "foot", "toes",
)  # fmt: skip
INDEX = {name: i for i, name in enumerate(BONES)}


def on_hand(along, thumb, palm):
    return WRIST + ALONG * along + THUMBWARD * thumb + PALMWARD * palm


def landmarks():
    """Where each joint is on the described half, for the app's rig to turn it about."""
    return {
        "hips": np.array((0, 0, HIP[2])),
        "waist": np.array((0, 0.0, 0.610)),
        "chestBase": np.array((0, -0.004, 0.690)),
        "neck": np.array((0, -0.010, 0.832)),
        "head": np.array((0, -0.002, 0.892)),
        "shoulder": SHOULDER,
        "elbow": ELBOW,
        "wrist": WRIST,
        "knuckle": on_hand(0.0535, 0.0, 0.0),
        "finger2": on_hand(0.0535 + 0.0205, 0.0, 0.0008),
        "finger3": on_hand(0.0535 + 0.0345, 0.0, 0.0014),
        "thumb1": on_hand(0.0140, 0.0170, 0.0045),
        "thumb2": on_hand(0.0480, 0.0360, 0.0100),
        "hip": HIP,
        "knee": KNEE,
        "ankle": ANKLE,
        "ball": np.array((ANKLE[0] + 0.004, ANKLE[1] + 0.074, 0.010)),
        "along": ALONG,
        "thumbward": THUMBWARD,
        "palmward": PALMWARD,
    }


class Cage:
    """Corners, each with its share of each bone, and the panes between them."""

    def __init__(self):
        self.points = []
        self.weights = []
        self.panes = []
        self.stuff = []
        # Panes on the figure's left alone, or, where a corner's x is under 0, over on its right.
        self.alone = []

    def at(self, point, **shares):
        self.points.append(np.asarray(point, float))
        row = np.zeros(len(BONES))
        for bone, share in shares.items():
            row[INDEX[bone]] = share
        self.weights.append(row / row.sum())
        return len(self.points) - 1

    def pane(self, stuff, *corners, out=None, turned=False, alone=False):
        """A pane facing away from [out], a point inside, or, [turned], toward it; with none, as its corners run."""
        corners = [c for i, c in enumerate(corners) if c != corners[i - 1]]
        if out is not None:
            p = np.array([self.points[c] for c in corners])
            across = np.cross(p[2] - p[0], (p[3] if len(p) > 3 else p[1]) - p[1] if len(p) > 3 else p[2] - p[1])
            if len(p) == 3:
                across = np.cross(p[1] - p[0], p[2] - p[0])
            if (across @ (p.mean(axis=0) - np.asarray(out, float)) < 0) != turned:
                corners = corners[::-1]
        self.panes.append(corners)
        self.stuff.append(KIND[stuff])
        self.alone.append(alone)

    def between(self, stuff, one, two, out, closed=True, turned=False, alone=False):
        """Panes between two rings of as many corners. [stuff] is one name, or one for each pane."""
        n = len(one)
        for i in range(n if closed else n - 1):
            j = (i + 1) % n
            of = stuff if isinstance(stuff, str) else stuff[i]
            if of:
                self.pane(of, one[i], one[j], two[j], two[i], out=out, turned=turned, alone=alone)


# Trunk ------------------------------------------------------------------------------------------------


def trunk(c):
    """The tank, the skin it leaves bare round the neck, and the loop the arm comes out of."""
    chest = dict(chest=1)

    def row(points, *shares):
        shares = shares * len(points) if len(shares) == 1 else shares
        return [c.at(p, **s) for p, s in zip(points, shares)]

    # From the middle of the front round the side to the middle of the back.
    hem = [
        (0, 0.078, 0.527), (0.046, 0.075, 0.528), (0.079, 0.056, 0.531), (0.092, 0.026, 0.534), (0.0960, -0.006, 0.536),
        (0.088, -0.038, 0.537), (0.050, -0.061, 0.538), (0, -0.062, 0.538),
    ]  # fmt: skip
    waist = [
        (0, 0.068, 0.596), (0.034, 0.067, 0.590), (0.063, 0.054, 0.606), (0.0810, 0.022, 0.612), (0.0845, -0.006, 0.604),
        (0.076, -0.038, 0.598), (0.034, -0.052, 0.590), (0, -0.043, 0.612),
    ]  # fmt: skip
    ribs = [
        (0, 0.0725, 0.676), (0.038, 0.073, 0.664), (0.070, 0.054, 0.640), (0.0890, 0.027, 0.652), (0.0940, -0.005, 0.655),
        (0.088, -0.042, 0.650), (0.049, -0.062, 0.642), (0, -0.048, 0.668),
    ]  # fmt: skip
    under = [
        (0, 0.0750, 0.711), (0.040, 0.0775, 0.702), (0.074, 0.062, 0.708), (0.0980, 0.035, 0.696), (0.1040, -0.004, 0.688),
        (0.101, -0.051, 0.696), (0.052, -0.0765, 0.696), (0, -0.057, 0.706),
    ]  # fmt: skip
    pelvis = dict(pelvis=1)
    low = row(hem, pelvis)
    mid = row(waist, dict(waist=0.8, pelvis=0.2))
    rib = row(ribs, dict(waist=0.45, chest=0.55))
    top = row(under, *[chest] * 3, dict(chest=0.95, shoulderHalf=0.05), dict(chest=0.85, shoulderHalf=0.15),
              dict(chest=0.95, shoulderHalf=0.05), chest, chest)  # fmt: skip
    axis = np.array((0.0, 0.005, 0.0))
    for one, two in ((low, mid), (mid, rib), (rib, top)):
        c.between("tank", one, two, axis + (0, 0, c.points[one[0]][2] + 0.03), closed=False)
    # The hem turns in, with the shorts inside it.
    inner = row([(x * 0.93, 0.004 + (y - 0.004) * 0.93, z + 0.006) for x, y, z in hem], pelvis)
    c.between("lining", low, inner, (0.0, 0.004, 0.54), closed=False, turned=True)

    # The armhole, from the top of the strap down the front, under the arm and up the back.
    half = lambda share: dict(chest=1 - share, shoulderHalf=share)  # noqa: E731
    hole = [
        c.at((0.080, -0.010, 0.8335), **half(0.22)),
        c.at((0.081, 0.018, 0.8140), **half(0.18)),
        c.at((0.085, 0.043, 0.7800), **half(0.14)),
        c.at((0.099, 0.049, 0.7440), **half(0.12)),
        c.at((0.1100, -0.003, 0.7180), **half(0.32)),
        c.at((0.098, -0.060, 0.7490), **half(0.16)),
        c.at((0.070, -0.067, 0.7850), **half(0.12)),
        c.at((0.075, -0.043, 0.8180), **half(0.18)),
    ]
    a0, a1, a2, a3, a4, a5, a6, a7 = hole
    pec = row([(0, 0.0790, 0.742), (0.038, 0.0830, 0.734), (0.076, 0.0725, 0.740)], chest)
    neckline = row(
        [(0, 0.066, 0.777), (0.030, 0.0695, 0.783), (0.050, 0.040, 0.812), (0.056, -0.006, 0.8375), (0.042, -0.040, 0.8385),
         (0, -0.049, 0.8330)],
        chest,
    )  # fmt: skip
    n0, n1, n2, n3, n4, n5 = neckline
    p2 = c.at((0.060, 0.0665, 0.783), **chest)
    blade = row([(0.050, -0.080, 0.752), (0, -0.063, 0.744)], chest)
    upper = row([(0.036, -0.071, 0.794), (0, -0.063, 0.792)], chest)
    inside = (0.03, 0.0, 0.74)
    tank = lambda *corners: c.pane("tank", *corners, out=inside)  # noqa: E731
    tank(top[0], top[1], pec[1], pec[0])
    tank(top[1], top[2], pec[2], pec[1])
    tank(top[2], top[3], a3, pec[2])
    tank(top[3], top[4], a4, a3)
    tank(top[4], top[5], a5, a4)
    tank(top[5], top[6], blade[0], a5)
    tank(top[6], top[7], blade[1], blade[0])
    tank(pec[0], pec[1], n1, n0)
    tank(pec[1], pec[2], p2, n1)
    tank(pec[2], a3, a2, p2)
    tank(n1, p2, n2)
    tank(p2, a2, a1, n2)
    tank(n2, a1, a0, n3)
    tank(n3, a0, a7, n4)
    tank(n4, a7, a6, upper[0])
    tank(n5, n4, upper[0], upper[1])
    tank(a6, a5, blade[0], upper[0])
    tank(upper[0], blade[0], blade[1], upper[1])

    # Neck: where it meets the chest, and up under the jaw.
    base = [
        c.at((0, 0.031, 0.8100), chest=1),
        c.at((0.021, 0.028, 0.8190), chest=1),
        c.at((0.0415, -0.008, 0.8475), chest=0.7, neck=0.3),
        c.at((0.026, -0.038, 0.8520), chest=0.6, neck=0.4),
        c.at((0, -0.044, 0.8510), chest=0.6, neck=0.4),
    ]
    skin = lambda *corners: c.pane("skin", *corners, out=(0.02, -0.005, 0.77))  # noqa: E731
    skin(n0, n1, base[1], base[0])
    skin(n1, n2, base[1])
    skin(n2, base[2], base[1])
    skin(n2, n3, base[2])
    skin(n3, n4, base[3], base[2])
    skin(n4, n5, base[4], base[3])
    return hole, base, low


# Head -------------------------------------------------------------------------------------------------


def head(c, base):
    on = dict(head=1)
    turn = dict(neck=0.35, head=0.65)
    neck = [
        c.at((0, 0.026, 0.8590), neck=0.6, head=0.4),
        c.at((0.022, 0.018, 0.8630), neck=0.6, head=0.4),
        c.at((0.0345, -0.012, 0.8800), **turn),
        c.at((0.026, -0.036, 0.8880), **turn),
        c.at((0, -0.043, 0.8880), **turn),
    ]
    c.between("skin", base, neck, (0, -0.005, 0.86), closed=False)
    first = len(c.panes)
    p = lambda x, y, z: c.at((x, y, z), **on)  # noqa: E731
    middle = (0.0, 0.0, 0.925)
    skin = lambda *corners: c.pane("skin", *corners, out=middle)  # noqa: E731

    chin = [p(0, 0.0665, 0.8545), p(0.0160, 0.0625, 0.8545), p(0.0310, 0.0410, 0.8625), p(0.0425, 0.0050, 0.8800)]
    mouth = [p(0, 0.0700, 0.8765), p(0.0145, 0.0670, 0.8770), p(0.0310, 0.0500, 0.8805), p(0.0436, 0.0130, 0.8940)]
    nose = [p(0, 0.0700, 0.8950), p(0.0090, 0.0665, 0.8960), p(0.0300, 0.0540, 0.9050), p(0.0442, 0.0220, 0.9110)]
    tip = p(0, 0.0810, 0.9000)
    eye = [p(0, 0.0695, 0.9270), p(0.0085, 0.0625, 0.9250), p(0.0300, 0.0535, 0.9250), p(0.0440, 0.0230, 0.9270)]
    brow = [p(0, 0.0715, 0.9385), p(0.0100, 0.0695, 0.9370), p(0.0325, 0.0570, 0.9395), p(0.0440, 0.0320, 0.9385)]
    line = [p(0, 0.0665, 0.9660), p(0.0190, 0.0635, 0.9665), p(0.0345, 0.0500, 0.9620), p(0.0450, 0.0305, 0.9430)]
    ear = p(0.0480, -0.008, 0.9010)
    # Under the jaw, dark in its own shade.
    for i in range(1):
        skin(neck[i], neck[i + 1], chin[i + 1], chin[i])
    skin(neck[1], neck[2], chin[2], chin[1])
    skin(neck[2], ear, chin[3], chin[2])
    skin(chin[0], chin[1], mouth[1], mouth[0])
    skin(chin[1], chin[2], mouth[2], mouth[1])
    skin(chin[2], chin[3], mouth[3], mouth[2])
    skin(chin[3], ear, mouth[3])
    skin(mouth[0], mouth[1], nose[1], nose[0])
    skin(mouth[1], mouth[2], nose[2], nose[1])
    skin(mouth[2], mouth[3], nose[3], nose[2])
    skin(mouth[3], ear, nose[3])
    skin(nose[0], nose[1], tip)
    skin(tip, nose[1], eye[1], eye[0])
    skin(nose[1], nose[2], eye[2], eye[1])
    skin(nose[2], nose[3], eye[3], eye[2])
    skin(eye[0], eye[1], brow[1], brow[0])
    skin(eye[1], eye[2], brow[2], brow[1])
    skin(eye[2], eye[3], brow[3], brow[2])
    skin(brow[0], brow[1], line[1], line[0])
    skin(brow[1], brow[2], line[2], line[1])
    skin(brow[2], brow[3], line[3], line[2])

    # Hair, standing off the skull: its lower edge all round, its brim, and the crown, swept up at the front.
    burn = p(0.0480, 0.011, 0.9120)
    behind = p(0.0470, -0.022, 0.9120)
    nape = [p(0.0285, -0.0385, 0.8880), p(0, -0.0455, 0.8860)]
    skin(nose[3], ear, burn)
    skin(nose[3], burn, eye[3])
    skin(eye[3], burn, line[3], brow[3])
    skin(ear, neck[2], neck[3], behind)
    skin(neck[3], nape[0], behind)
    skin(neck[3], neck[4], nape[1], nape[0])
    hair(c, (*line, burn, ear, behind, *nape))

    # Ear: a leaf standing off the side of the head.
    foot = [p(0.0470, y, z) for y, z in ((-0.002, 0.8960), (0.005, 0.9050), (0.006, 0.9200), (-0.004, 0.9290), (-0.015, 0.9260), (-0.013, 0.9070))]
    edge = [
        p(0.0540, -0.003, 0.8945), p(0.0572, 0.005, 0.9050), p(0.0590, 0.006, 0.9210), p(0.0610, -0.005, 0.9305),
        p(0.0625, -0.017, 0.9280), p(0.0590, -0.014, 0.9060),
    ]  # fmt: skip
    c.between("skin", foot, edge, (0.050, -0.002, 0.913))
    c.pane("skin", *edge[:4], out=(0.04, 0, 0.913))
    c.pane("skin", edge[3], edge[4], edge[5], edge[0], out=(0.04, 0, 0.913))

    # The brow, the eye and the lips lie on the face.
    onto = [(c.panes[i], c.stuff[i]) for i in range(first, len(c.panes))]

    def on_face(of, low, high, off=0.0022):
        """A strip laid on the skin of the face between two lines, each corner of it just clear of what is behind."""
        rows = []
        for spots in (low, high):
            before = [max(ahead(c, pane, x, z) for pane, kind in onto if kind == KIND["skin"]) for x, z in spots]
            rows.append([p(x, y + off, z) for (x, z), y in zip(spots, before)])
        c.between(of, *rows, middle, closed=False)

    # Two panes to a brow and to an eye, so they follow the face round: the white, the iris on it, and the lashes over.
    on_face("brow", [(0.0102, 0.9396), (0.0205, 0.9414), (0.0326, 0.9410)], [(0.0118, 0.9446), (0.0215, 0.9464), (0.0334, 0.9434)])
    on_face("white", [(0.0104, 0.9284), (0.0198, 0.9256), (0.0296, 0.9286)], [(0.0108, 0.9322), (0.0198, 0.9352), (0.0300, 0.9326)])
    on_face("eye", [(0.0156, 0.9271), (0.0200, 0.9259), (0.0244, 0.9271)], [(0.0156, 0.9340), (0.0200, 0.9351), (0.0244, 0.9340)], off=0.0044)
    on_face("eye", [(0.0098, 0.9318), (0.0198, 0.9346), (0.0308, 0.9320)], [(0.0100, 0.9334), (0.0198, 0.9367), (0.0314, 0.9340)], off=0.0052)
    on_face("lips", [(0, 0.8782), (0.0130, 0.8790)], [(0, 0.8812), (0.0115, 0.8814)])


def ahead(c, corners, x, z):
    """How far ahead the pane of [corners] is at [x] and [z], or nowhere if it isn't there."""
    p = [c.points[v] for v in corners]
    for one, two, three in [(p[0], p[n], p[n + 1]) for n in range(1, len(p) - 1)]:
        a = np.array([[one[0], two[0], three[0]], [one[2], two[2], three[2]], [1, 1, 1]])
        if abs(np.linalg.det(a)) < 1e-9:
            continue
        share = np.linalg.solve(a, (x, z, 1))
        if share.min() > -1e-3:
            return float(share @ (one[1], two[1], three[1]))
    return -1.0


def hair(c, edge):
    """
    Hair standing off the skull, swept up at the front from the right over to the left. It isn't the same both sides, so
    all of it is described: the left's with x over 0, the right's under it.
    """
    middle = (0.0, 0.0, 0.925)
    on = dict(head=1)
    # The middle, front to back: the brim, the front of the top, the crown, the back of the top, the fall and the nape.
    spine = [c.at((0, y, z), **on) for y, z in (
        (0.0720, 0.9700), (0.0765, 0.9890), (0.0330, 1.0045), (-0.0330, 0.9950), (-0.0600, 0.9440), (-0.0525, 0.8840),
    )]  # fmt: skip
    for side in (1, -1):
        left = side > 0
        p = lambda x, y, z, side=side: c.at((side * x, y, z), **on)  # noqa: E731
        # Where it meets the skin, the head's own corners on the left and the like of them on the right.
        at = [v if left or c.points[v][0] < 1e-6 else c.at(c.points[v] * (-1, 1, 1), **on) for v in edge]
        l0, l1, l2, l3, burn, ear, behind, nape, last = at
        out = lambda of, *corners: c.pane("hair", *corners, out=of, alone=True)  # noqa: E731
        lay = lambda *corners: out((0, 0, 0.935), *corners)  # noqa: E731
        brim = [p(0.0200, 0.0705, 0.9735 if left else 0.9665), p(0.0395, 0.0570, 0.9660 if left else 0.9630), p(0.0510, 0.0350, 0.9450)]
        front = [p(0.0230, 0.0715, 0.9850), p(0.0440, 0.0500, 0.9770)] if left else [p(0.0290, 0.0735, 0.9985), p(0.0455, 0.0540, 0.9860)]
        crown = [p(0.0270, 0.0200, 0.9990), p(0.0480, 0.0120, 0.9820)] if left else [p(0.0280, 0.0300, 1.0080), p(0.0485, 0.0140, 0.9880)]
        rear = [p(0.0260, -0.0300, 0.9890), p(0.0475, -0.0200, 0.9680)]
        fall = [p(0.0310, -0.0535, 0.9420), p(0.0530, -0.0280, 0.9400)]
        low = p(0.0310, -0.0450, 0.8865)
        side_ = p(0.0515, 0.0135, 0.9115)
        over = p(0.0530, -0.0020, 0.9370)
        back = p(0.0520, -0.0240, 0.9140)
        b0, t0, c0, r0, f0, n0 = spine
        # The lower edge turned in to the skin.
        for a, b, d, e in ((l0, l1, brim[0], b0), (l1, l2, brim[1], brim[0]), (l2, l3, brim[2], brim[1])):
            out((0, 0.0, 1.05), a, b, d, e)
        out((side * 0.05, -0.1, 0.93), l3, burn, side_, brim[2])
        for a, b, d, e in ((behind, nape, low, back), (nape, last, n0, low)):
            out((0.0, 0.0, 0.96), a, b, d, e)
        out(middle, burn, ear, over, side_)
        out(middle, ear, behind, back, over)
        lay(b0, brim[0], front[0], t0)
        lay(brim[0], brim[1], front[1], front[0])
        lay(brim[1], brim[2], crown[1], front[1])
        lay(t0, front[0], crown[0], c0)
        lay(front[0], front[1], crown[1], crown[0])
        lay(c0, crown[0], rear[0], r0)
        lay(crown[0], crown[1], rear[1], rear[0])
        lay(r0, rear[0], fall[0], f0)
        lay(rear[0], rear[1], fall[1], fall[0])
        lay(f0, fall[0], low, n0)
        lay(fall[0], fall[1], back, low)
        lay(brim[2], side_, over, crown[1])
        lay(crown[1], over, fall[1], rear[1])
        lay(over, back, fall[1])


# Arm --------------------------------------------------------------------------------------------------

UP = np.array((0.7071, 0.0, 0.7071))


def arm(c, hole):
    """Eight corners round, from the outside forward: out, out front, front, in front, in, in back, back, out back."""

    def ring(spots, *shares):
        shares = shares * 8 if len(shares) == 1 else shares
        return [c.at(SHOULDER + ARM * t + UP * o + AHEAD * f, **s) for (t, o, f), s in zip(spots, shares)]

    def blend(*upper):
        return [dict(shoulderHalf=1 - u, upperArm=u) for u in upper]

    cap = ring(
        [(-0.002, 0.018, 0.000), (0.000, 0.014, 0.026), (0.006, -0.008, 0.045), (0.034, -0.040, 0.038),
         (0.078, -0.052, 0.000), (0.034, -0.040, -0.047), (0.006, -0.010, -0.050), (0.000, 0.014, -0.030)],
        *blend(0.20, 0.18, 0.12, 0.12, 0.35, 0.12, 0.12, 0.18),
    )  # fmt: skip
    crown = ring(
        [(0.021, 0.038, 0.000), (0.020, 0.029, 0.032), (0.024, 0.000, 0.0485), (0.048, -0.034, 0.036),
         (0.086, -0.044, 0.000), (0.048, -0.034, -0.041), (0.024, -0.002, -0.051), (0.020, 0.029, -0.034)],
        *blend(0.50, 0.47, 0.40, 0.36, 0.55, 0.36, 0.40, 0.47),
    )  # fmt: skip
    deltoid = ring(
        [(0.052, 0.0480, 0.000), (0.046, 0.037, 0.034), (0.050, 0.002, 0.0450), (0.066, -0.030, 0.032),
         (0.094, -0.037, 0.000), (0.066, -0.030, -0.034), (0.050, 0.001, -0.0460), (0.044, 0.037, -0.035)],
        *blend(0.80, 0.78, 0.72, 0.65, 0.78, 0.65, 0.72, 0.78),
    )  # fmt: skip
    whole = dict(upperArm=1)
    insert = ring(
        [(0.104, 0.0295, 0.000), (0.086, 0.0285, 0.027), (0.112, 0.002, 0.0435), (0.114, -0.026, 0.032),
         (0.114, -0.0355, 0.000), (0.100, -0.025, -0.032), (0.088, 0.001, -0.0445), (0.082, 0.0290, -0.029)],
        whole,
    )  # fmt: skip
    above = ring(
        [(0.146, 0.0245, 0.001), (0.144, 0.020, 0.019), (0.152, 0.001, 0.0260), (0.150, -0.019, 0.019),
         (0.146, -0.0265, 0.000), (0.140, -0.019, -0.022), (0.134, 0.001, -0.0325), (0.140, 0.019, -0.023)],
        dict(upperArm=0.72, elbowHalf=0.28),
    )  # fmt: skip
    rings = [hole, cap, crown, deltoid, insert, above]
    bend = ring(
        [(0.166, 0.0280, 0.005), (0.170, 0.021, 0.019), (0.172, 0.001, 0.0220), (0.170, -0.016, 0.016),
         (0.170, -0.0240, 0.000), (0.172, -0.015, -0.019), (0.174, 0.002, -0.028), (0.172, 0.020, -0.021)],
        dict(elbowHalf=1),
    )  # fmt: skip
    rings.append(bend)

    def below(t, spots, **shares):
        out = UP - FOREARM * (UP @ FOREARM)
        out /= np.linalg.norm(out)
        return [c.at(ELBOW + FOREARM * t + out * o + THUMBWARD * f, **shares) for o, f in spots]

    rings.append(below(
        0.034,
        [(0.0330, 0.007), (0.025, 0.024), (0.001, 0.0290), (-0.020, 0.019), (-0.0280, -0.001), (-0.020, -0.019), (0.000, -0.0255),
         (0.023, -0.020)],
        forearm=0.8, elbowHalf=0.2,
    ))  # fmt: skip
    rings.append(below(
        0.084,
        [(0.0235, 0.004), (0.017, 0.018), (0.000, 0.0215), (-0.015, 0.015), (-0.0205, -0.001), (-0.015, -0.015), (0.000, -0.0195),
         (0.016, -0.014)],
        forearm=0.5, forearmTwist=0.5,
    ))  # fmt: skip
    rings.append(below(
        0.132,
        [(0.0145, 0.000), (0.0120, 0.013), (0.000, 0.0180), (-0.0115, 0.013), (-0.0145, 0.000), (-0.0115, -0.012),
         (0.000, -0.0170), (0.0120, -0.012)],
        forearmTwist=1,
    ))  # fmt: skip
    for i, (one, two) in enumerate(zip(rings, rings[1:])):
        middle = np.mean([c.points[v] for v in one + two], axis=0)
        c.between("skin", one, two, middle if i else SHOULDER + (-0.035, 0, -0.03))
    hand(c, rings[-1])
    watch(c)


def hand(c, wrist):
    def ring(along, spots, **shares):
        return [c.at(on_hand(along, thumb, palm), **shares) for palm, thumb in spots]

    heel = ring(
        0.0160,
        [(-0.0125, 0.000), (-0.0105, 0.017), (0.002, 0.0235), (0.0130, 0.016), (0.0135, 0.000), (0.0120, -0.015), (0.000, -0.0205),
         (-0.0105, -0.015)],
        hand=0.9, forearmTwist=0.1,
    )  # fmt: skip
    knuckles = ring(
        0.0520,
        [(-0.0110, 0.000), (-0.0095, 0.018), (0.000, 0.0250), (0.0085, 0.018), (0.0090, 0.000), (0.0085, -0.017), (0.000, -0.0235),
         (-0.0090, -0.017)],
        hand=1,
    )  # fmt: skip
    for one, two in ((wrist, heel), (heel, knuckles)):
        c.between("skin", one, two, np.mean([c.points[v] for v in one + two], axis=0))
    k = knuckles
    inside = on_hand(0.03, 0, 0)
    c.pane("skin", k[1], k[2], k[3], out=inside)
    c.pane("skin", k[0], k[1], k[3], k[4], out=inside)
    c.pane("skin", k[7], k[0], k[4], k[5], out=inside)
    c.pane("skin", k[6], k[7], k[5], out=inside)

    marks = landmarks()
    joints = [0.0, 0.0205, 0.0345]
    for thumbward, long, thick, start in FINGERS:
        shares = (dict(hand=0.5, fingers1=0.5), dict(fingers1=0.5, fingers2=0.5), dict(fingers2=0.5, fingers3=0.5), dict(fingers3=1))
        last = None
        for n, share in enumerate(shares):
            at = start - 0.006 if n == 0 else start + (joints[n] if n < 3 else long)
            r = thick * (1.0, 1.0, 0.92, 0.66)[n]
            palm = (0.0, 0.0008, 0.0014, 0.0022)[n]
            row = [c.at(on_hand(at, thumbward + r * a, palm + r * b), **share) for a, b in ((1, -1), (1, 1), (-1, 1), (-1, -1))]
            if last:
                c.between("skin", last, row, np.mean([c.points[v] for v in last + row], axis=0))
            last = row
        c.pane("skin", *last, out=on_hand(start, thumbward, 0))

    way = marks["thumb2"] - marks["thumb1"]
    way /= np.linalg.norm(way)
    side = PALMWARD - way * (PALMWARD @ way)
    side /= np.linalg.norm(side)
    over = np.cross(way, side)
    last = None
    for at, r, share in (
        (marks["thumb1"] - way * 0.006, 0.0094, dict(hand=0.8, thumb1=0.2)),
        (marks["thumb1"] + way * 0.018, 0.0082, dict(thumb1=1)),
        (marks["thumb2"], 0.0068, dict(thumb1=0.5, thumb2=0.5)),
        (marks["thumb2"] + way * 0.0230, 0.0048, dict(thumb2=1)),
    ):
        row = [c.at(at + side * r * a + over * r * b, **share) for a, b in ((1, 1), (1, -1), (-1, -1), (-1, 1))]
        if last:
            c.between("skin", last, row, np.mean([c.points[v] for v in last + row], axis=0))
        last = row
    c.pane("skin", *last, out=marks["thumb1"])


def watch(c):
    """A strap round the wrist and a square face on the back of it, on the left alone."""
    out = UP - FOREARM * (UP @ FOREARM)
    out /= np.linalg.norm(out)
    spots = [(0.0185, 0.0), (0.0155, 0.0160), (0.0, 0.0215), (-0.0150, 0.0160), (-0.0180, 0.0), (-0.0150, -0.0155), (0.0, -0.0205), (0.0155, -0.0155)]
    share = dict(forearmTwist=1)
    at = lambda t, o, f: c.at(ELBOW + FOREARM * t + out * o + THUMBWARD * f, **share)  # noqa: E731
    rings = [[at(t, o * k, f * k) for o, f in spots] for t, k in ((0.1165, 0.85), (0.1165, 1.10), (0.1295, 1.06), (0.1295, 0.80))]
    middle = ELBOW + FOREARM * 0.123
    c.between("strap", rings[1], rings[2], middle, alone=True)
    c.between("strap", rings[0], rings[1], middle + FOREARM * 0.03, alone=True)
    c.between("strap", rings[2], rings[3], middle - FOREARM * 0.03, alone=True)
    low = [at(t, 0.0165, f) for t, f in ((0.1115, -0.0125), (0.1115, 0.0125), (0.1345, 0.0125), (0.1345, -0.0125))]
    high = [at(t, 0.0240, f) for t, f in ((0.1130, -0.0110), (0.1130, 0.0110), (0.1330, 0.0110), (0.1330, -0.0110))]
    c.between("strap", low, high, middle + out * 0.012, alone=True)
    c.pane("watch", *high, out=middle, alone=True)


# Shorts and leg ---------------------------------------------------------------------------------------


def shorts(c):
    """From inside the tank's hem to a hem of their own, notched at the side, with a teal panel down each side."""

    def row(points, shares):
        return [c.at(p, **s) for p, s in zip(points, shares)]

    pelvis = dict(pelvis=1)
    mix = lambda half: dict(pelvis=1 - half, hipHalf=half)  # noqa: E731
    top = row(
        [(0, 0.060, 0.552), (0.036, 0.058, 0.552), (0.062, 0.044, 0.552), (0.076, 0.020, 0.552), (0.079, -0.006, 0.552),
         (0.071, -0.030, 0.552), (0.038, -0.046, 0.552), (0, -0.046, 0.552)],
        [pelvis] * 8,
    )  # fmt: skip
    hip = row(
        [(0, 0.070, 0.498), (0.046, 0.074, 0.505), (0.079, 0.056, 0.508), (0.0955, 0.026, 0.500), (0.0995, -0.006, 0.498),
         (0.092, -0.044, 0.500), (0.050, -0.0715, 0.506), (0, -0.0665, 0.512)],
        [pelvis, mix(0.25), mix(0.35), mix(0.35), mix(0.35), mix(0.35), mix(0.30), pelvis],
    )  # fmt: skip
    # The crotch: before, under and behind, on the middle.
    fork = [
        c.at((0, 0.047, 0.4640), pelvis=0.8, hipHalf=0.2),
        c.at((0, 0.002, 0.4420), pelvis=0.7, hipHalf=0.3),
        c.at((0, -0.0570, 0.4600), pelvis=0.8, hipHalf=0.2),
    ]
    seat = row(
        [(0.050, 0.072, 0.446), (0.083, 0.055, 0.446), (0.1010, 0.028, 0.452), (0.1060, -0.004, 0.456), (0.098, -0.046, 0.448),
         (0.054, -0.0710, 0.448)],
        [dict(hipHalf=0.6, thigh=0.4), dict(hipHalf=0.5, thigh=0.5), dict(hipHalf=0.5, thigh=0.5), dict(hipHalf=0.5, thigh=0.5),
         dict(hipHalf=0.6, thigh=0.4), dict(hipHalf=0.7, thigh=0.3)],
    )  # fmt: skip
    inside = (0.03, 0.0, 0.50)
    c.between("shorts", top, hip, inside, closed=False)
    cloth = lambda *corners: c.pane("shorts", *corners, out=inside)  # noqa: E731
    cloth(hip[0], hip[1], seat[0], fork[0])
    c.between("shorts", hip[1:7], seat, inside, closed=False)
    cloth(hip[6], hip[7], fork[2], seat[5])

    # Nine round a leg: the seat's six, then behind the crotch, under it and before it.
    upper = [*seat, fork[2], fork[1], fork[0]]
    thigh = dict(thigh=1)
    middle = np.array((0.062, 0.004, 0.0))
    hems = [
        (0.057, 0.0675, 0.3630), (0.0890, 0.0535, 0.3625), (0.1085, 0.0310, 0.3620), (0.1150, -0.004, 0.3620), (0.1070, -0.0355, 0.3620),
        (0.066, -0.0520, 0.3625), (0.031, -0.0355, 0.3640), (0.0145, 0.004, 0.3650), (0.0270, 0.0435, 0.3640),
    ]  # fmt: skip
    knee = [
        (0.054, 0.0695, 0.405), (0.0865, 0.0550, 0.405), (0.1060, 0.0300, 0.405), (0.1115, -0.004, 0.405), (0.1030, -0.0405, 0.405),
        (0.060, -0.0615, 0.405), (0.0225, -0.0410, 0.408), (0.0080, 0.003, 0.410), (0.018, 0.0450, 0.408),
    ]  # fmt: skip
    mid = row(knee, [dict(thigh=0.9, hipHalf=0.1)] * 9)
    low = row(hems, [thigh] * 9)
    side = ["shorts", "shorts", "panel", "panel", "shorts", "shorts", "shorts", "shorts", "shorts"]
    around = (*middle[:2], 0.43)
    c.between(["shorts", "shorts", None, None, *["shorts"] * 5], upper, mid, around)
    # The panel starts from a point at the hip and widens to the hem.
    c.pane("shorts", upper[2], upper[3], mid[2], out=around)
    c.pane("panel", upper[3], mid[2], mid[3], out=around)
    c.pane("panel", upper[3], mid[3], mid[4], out=around)
    c.pane("shorts", upper[3], upper[4], mid[4], out=around)
    # The side's hem is cut up in a notch.
    before = c.at((0.1133, 0.0065, 0.3620), **thigh)
    after = c.at((0.1130, -0.0145, 0.3620), **thigh)
    cut = c.at((0.1138, -0.004, 0.3765), **thigh)
    away = (*middle[:2], 0.385)
    for i, of in enumerate(side):
        if i not in (2, 3):
            c.pane(of, mid[i], mid[(i + 1) % 9], low[(i + 1) % 9], low[i], out=away)
    c.pane("panel", mid[2], mid[3], cut, out=away)
    c.pane("panel", mid[2], cut, before, low[2], out=away)
    c.pane("panel", mid[3], mid[4], cut, out=away)
    c.pane("panel", mid[4], low[4], after, cut, out=away)
    # And turned in as far as the thigh, so there is cloth to see from below and no way up past it.
    hem = [low[0], low[1], low[2], before, cut, after, *low[4:]]
    turned = []
    for v in hem:
        p = c.points[v]
        near = p + (middle - p) * (0.62, 0.62, 0) + (0, 0, 0.012 if v != cut else -0.004)
        turned.append(c.at(near, **thigh))
    c.between("lining", hem, turned, (*middle[:2], 0.372), turned=True)


def leg(c):
    rings = []

    def ring(z, spots, **shares):
        line = KNEE + (HIP - KNEE) * (z - KNEE[2]) / (HIP[2] - KNEE[2]) if z > KNEE[2] else KNEE + (ANKLE - KNEE) * (z - KNEE[2]) / (ANKLE[2] - KNEE[2])
        rings.append([c.at((line[0] + x, line[1] + y, z + rise), **shares) for x, y, rise in spots])

    # From the front round the outside: front, front out, out, back out, back, back in, in, front in.
    # Each a little higher or lower than the ring it is in, so a muscle runs into the next on a slant, not round a band.
    ring(0.3960, [(0.000, 0.050, 0), (0.026, 0.037, 0), (0.0360, 0.000, 0), (0.027, -0.028, 0), (0.000, -0.037, 0), (-0.027, -0.026, 0),
                  (-0.0380, 0.000, 0), (-0.027, 0.035, 0)], thigh=1)  # fmt: skip
    ring(0.3420, [(0.000, 0.0565, 0.002), (0.033, 0.0415, 0.006), (0.0445, 0.002, 0), (0.034, -0.030, -0.004), (0.000, -0.041, 0),
                  (-0.032, -0.029, 0), (-0.0450, 0.002, 0), (-0.034, 0.039, -0.008)], thigh=1)  # fmt: skip
    ring(0.3040, [(0.003, 0.0465, 0.008), (0.026, 0.0380, 0.010), (0.0350, 0.001, 0.004), (0.028, -0.026, -0.006), (0.000, -0.033, -0.004),
                  (-0.027, -0.025, -0.006), (-0.0385, 0.005, 0), (-0.0275, 0.0405, 0.002)], thigh=0.62, kneeHalf=0.38)  # fmt: skip
    ring(0.2810, [(0.000, 0.0465, 0.004), (0.019, 0.037, 0), (0.0320, 0.001, 0), (0.026, -0.025, 0), (0.000, -0.030, 0), (-0.025, -0.024, 0),
                  (-0.0335, 0.002, -0.002), (-0.019, 0.037, -0.002)], kneeHalf=1)  # fmt: skip
    ring(0.2590, [(0.000, 0.0385, -0.004), (0.018, 0.0290, 0.002), (0.0330, -0.003, 0.004), (0.027, -0.033, 0.005), (0.000, -0.040, 0.003),
                  (-0.026, -0.032, 0), (-0.0325, -0.002, -0.004), (-0.017, 0.0290, -0.004)], shin=0.65, kneeHalf=0.35)  # fmt: skip
    ring(0.2100, [(-0.004, 0.0335, 0), (0.021, 0.0220, 0.010), (0.0430, -0.011, 0.014), (0.032, -0.045, 0.012), (0.001, -0.0555, 0.004),
                  (-0.032, -0.0455, -0.008), (-0.0410, -0.013, -0.010), (-0.020, 0.0225, -0.004)], shin=1)  # fmt: skip
    ring(0.1550, [(-0.004, 0.0265, 0), (0.016, 0.0170, 0.004), (0.0300, -0.009, 0.014), (0.0195, -0.032, 0.016), (0.000, -0.037, 0.006),
                  (-0.020, -0.033, -0.008), (-0.0280, -0.011, -0.010), (-0.017, 0.0170, -0.002)], shin=1)  # fmt: skip
    ring(0.1040, [(0.000, 0.0205, 0), (0.014, 0.0130, 0), (0.0205, -0.004, -0.004), (0.012, -0.023, 0.004), (0.000, -0.0305, 0.010),
                  (-0.012, -0.023, 0.004), (-0.0205, -0.004, -0.002), (-0.014, 0.0130, 0)], shin=0.9, foot=0.1)  # fmt: skip
    ring(0.0600, [(0.000, 0.009, 0), (0.007, 0.007, 0), (0.0130, 0.000, 0), (0.008, -0.013, 0), (0.000, -0.018, 0), (-0.008, -0.013, 0),
                  (-0.0130, 0.000, 0), (-0.007, 0.007, 0)], shin=0.3, foot=0.7)  # fmt: skip
    for one, two in zip(rings, rings[1:]):
        c.between("skin", one, two, np.mean([c.points[v] for v in one + two], axis=0))


# Shoe -------------------------------------------------------------------------------------------------


def shoe(c):
    """From the toe round the outside to the heel and back: toe, two at the ball, two at the arch and heel, the heel."""

    def loop(spots):
        out = []
        for x, y, z in spots:
            toes = min(max((y - 0.052) / 0.040, 0.0), 1.0)
            # The collar gives with the shin that leans on it.
            shin = min(max((z - 0.058) / 0.018, 0.0), 1.0) * 0.45
            share = dict(foot=1 - toes, toes=toes) if 0 < toes < 1 else (dict(toes=1) if toes else dict(foot=1 - shin, shin=shin))
            out.append(c.at((ANKLE[0] + x, ANKLE[1] + y, z), **share))
        return out

    def rim(z, grow, raised):
        spots = [(0.003, 0.1130), (0.024, 0.0960), (0.0335, 0.0640), (0.0270, 0.0200), (0.0265, -0.0240), (0.0, -0.0470),
                 (-0.0255, -0.0240), (-0.0215, 0.0200), (-0.0275, 0.0680), (-0.0185, 0.1000)]  # fmt: skip
        return loop([(x * grow, 0.03 + (y - 0.03) * grow, z + lift) for (x, y), lift in zip(spots, raised)])

    spring = [0.0130, 0.0085, 0.0015, 0.0, 0.0, 0.0030, 0.0, 0.0, 0.0015, 0.0085]
    sole = rim(0.0000, 0.93, spring)
    lip = rim(0.0045, 1.0, [0.0150, 0.0100, 0.0025, 0.0, 0.0, 0.0030, 0.0, 0.0, 0.0025, 0.0100])
    rand = rim(0.0215, 0.985, [0.0070, 0.0045, 0.0010, 0.0030, 0.0060, 0.0090, 0.0060, 0.0030, 0.0010, 0.0045])
    inside = np.array((ANKLE[0], ANKLE[1] + 0.03, 0.030))
    c.between("outsole", sole, lip, inside)
    c.between("midsole", lip, rand, inside)
    under = inside + (0, 0, 0.02)
    c.pane("outsole", sole[0], sole[1], sole[9], out=under)
    for i in range(1, 4):
        c.pane("outsole", sole[i], sole[i + 1], sole[9 - i], sole[10 - i], out=under)
    c.pane("outsole", sole[4], sole[5], sole[6], out=under)

    waist = loop([(0.002, 0.0960, 0.0400), (0.0170, 0.0840, 0.0420), (0.0265, 0.0580, 0.0450), (0.0245, 0.0200, 0.0540),
                  (0.0235, -0.0200, 0.0560), (0.0, -0.0430, 0.0580), (-0.0230, -0.0200, 0.0560), (-0.0205, 0.0200, 0.0540),
                  (-0.0225, 0.0600, 0.0450), (-0.0140, 0.0860, 0.0420)])  # fmt: skip
    of = ["shoe", "shoe", "accent", "heel", "heel", "heel", "heel", "accent", "shoe", "shoe"]
    c.between(of, rand, waist, inside + (0, 0, 0.01))
    # The tongue, and the collar it stands at the front of.
    lace = loop([(0.0110, 0.0620, 0.0590), (0.0125, 0.0320, 0.0760), (0.0140, 0.0235, 0.0860)])
    ecal = loop([(-0.0090, 0.0630, 0.0590), (-0.0115, 0.0320, 0.0760), (-0.0140, 0.0235, 0.0860)])
    collar = loop([(0.0246, -0.0030, 0.0700), (0.0205, -0.0295, 0.0730), (0.0, -0.0410, 0.0790), (-0.0205, -0.0295, 0.0730), (-0.0243, -0.0030, 0.0700)])
    w = waist
    top = lambda of, *corners: c.pane(of, *corners, out=inside)  # noqa: E731
    top("shoe", w[0], w[1], w[9])
    top("shoe", w[1], lace[0], ecal[0], w[9])
    top("shoe", w[1], w[2], lace[0])
    top("shoe", w[9], w[8], ecal[0])
    top("accent", w[2], w[3], lace[1], lace[0])
    top("accent", w[8], w[7], ecal[1], ecal[0])
    top("accent", w[3], collar[0], lace[2], lace[1])
    top("accent", w[7], collar[4], ecal[2], ecal[1])
    top("accent", w[3], w[4], collar[1], collar[0])
    top("accent", w[7], w[6], collar[3], collar[4])
    top("accent", w[4], w[5], collar[2], collar[1])
    top("accent", w[6], w[5], collar[2], collar[3])
    top("tongue", lace[0], lace[1], ecal[1], ecal[0])
    top("tongue", lace[1], lace[2], ecal[2], ecal[1])
    # Its lining, down inside.
    rim_ = [lace[2], *collar, ecal[2]]
    middle = np.array((ANKLE[0], ANKLE[1] - 0.004, 0.0))
    lining = []
    for v in rim_:
        p = c.points[v]
        lining.append(c.at(p + (middle - p) * (0.45, 0.45, 0) + (0, 0, -0.012), foot=0.6, shin=0.4))
    c.between("lining", rim_, lining, (*middle[:2], 0.075), turned=True)


def built():
    c = Cage()
    hole, base, _ = trunk(c)
    head(c, base)
    arm(c, hole)
    shorts(c)
    leg(c)
    shoe(c)
    return c
