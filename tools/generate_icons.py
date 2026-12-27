"""Generates the app's flat mark as vectors, for wherever Android or the desktop wants one shape in one colour.

    python3 tools/generate_icons.py

The mark is the app's bell with no light on it, its two eyes open to the ground, standing on time pressed flat: Android's
themed icon, its notifications' and the strength shortcut's, the foreground of its other icon (`ic_launcher_ring`, named for the ring it once
was) and the desktop's. The icon with the light on, and every PNG, are `tools/render_icon_3d.py`'s.

The geometry is the bell's own, in hands, as core draws it: `BellBody` (a 16's girth), `BellPainter` (the handle, the
ball and the eyes) and `AppMark` (where it stands). Keep them in step.
"""

import math
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

CANVAS = 108  # Android's adaptive icon
CENTER = CANVAS / 2
YELLOW = "F5B21A"  # BellPaint.of(16.0)
GROUND = "101112"  # PhaseColors.ground
INK = "151617"  # PhaseColors.ink

# A 16 kg bell, in hands.
GIRTH = 0.62 * (16 / 8) ** 0.46
FOOT = 0.86  # The ball's middle over its flat foot, in balls
# The right side of its handle from the top down, as BellPainter.shapeHandle has it: out from the middle, and up from
# where a hand's middle is; each row a curve's two pulls and its end.
HANDLE_TOP = 0.845
SHOULDER = (0.34, HANDLE_TOP)
SIDE = (
    ((0.62, 0.845), (0.84, 0.63), (0.848, 0.36)),
    ((0.852, 0.20), (0.96, 0.06), (0.96, -0.16)),
    ((0.96, -0.46), (0.72, -0.705), (0.42, -0.705)),
)
# Its window's half width, head and corners. It runs on down behind the ball, whose eyes are holes to see through.
WINDOW = (0.48, 0.475, 0.14)
EYE_APART, EYE_UP, EYE_RADIUS = 0.262, 0.40 * GIRTH - 0.10, 0.215
LID = 1.04 * (1 - 2 * 0.16)  # How far over an eye's middle its lid comes down to, in its radius

# MarkAt.Adaptive, and the gap under a flat bell.
HAND, STANDS = 0.232 * CANVAS, 0.76 * CANVAS
SLIT = 0.022 * CANVAS

NOTIFICATION_DP = 24
SHORTCUT_MARGIN = 31
NOTIFICATION_MARGIN = 3  # On the 108 canvas: the mark stays clear of the icon's edge


def fmt(v):
    return f"{v:.3f}".rstrip("0").rstrip(".") or "0"


class Bell:
    """The bell with a hand [hand] units wide, its foot at [foot]."""

    def __init__(self, hand, foot):
        self.hand, self.foot = hand, foot
        self.unit = hand * GIRTH
        self.middle = foot - self.unit * FOOT
        self.handle = foot - self.unit * 2 * FOOT
        self.top = self.handle - hand * HANDLE_TOP

    def at(self, point, side=1):
        return f"{fmt(CENTER + side * point[0] * self.hand)},{fmt(self.handle - point[1] * self.hand)}"

    def handle_path(self):
        """The handle's frame, down its right side and up its left, and the window in it."""
        down = " ".join("C" + " ".join(self.at(p) for p in curve) for curve in SIDE)
        ends = [SHOULDER, *(curve[2] for curve in SIDE)]
        up = " ".join(
            "C" + " ".join(self.at(p, -1) for p in (curve[1], curve[0], start))
            for curve, start in zip(reversed(SIDE), reversed(ends[:-1]))
        )
        half, head, corner = (v * self.hand for v in WINDOW)
        r, bottom = fmt(corner), fmt(self.handle - ends[-1][1] * self.hand)
        window = (
            f"M{fmt(CENTER - half + corner)},{fmt(self.handle - head)} h{fmt(2 * (half - corner))} "
            f"a{r},{r} 0 0,1 {r},{r} V{bottom} H{fmt(CENTER - half)} V{fmt(self.handle - head + corner)} "
            f"a{r},{r} 0 0,1 {r},-{r} Z"
        )
        return f"M{self.at(SHOULDER, -1)} L{self.at(SHOULDER)} {down} L{self.at(ends[-1], -1)} {up} Z {window}"

    def ball_path(self):
        """The ball, cut flat where it stands."""
        half = self.unit * math.sqrt(1 - FOOT**2)
        r = fmt(self.unit)
        return f"M{fmt(CENTER - half)},{fmt(self.foot)} A{r},{r} 0 1,1 {fmt(CENTER + half)},{fmt(self.foot)} Z"

    def eye_path(self, side):
        """What is left of a clock with a quarter of it gone, from 3 round to under the lid."""
        r = EYE_RADIUS * self.hand
        x, y = CENTER + side * EYE_APART * self.hand, self.middle - EYE_UP * self.hand
        lid, across = LID * r, math.sqrt(1 - LID**2) * r
        return (f"M{fmt(x)},{fmt(y)} h{fmt(r)} A{fmt(r)},{fmt(r)} 0 1,1 {fmt(x - across)},{fmt(y - lid)} "
                f"H{fmt(x)} Z")

    def paths(self, color):
        """The bell as Android vector paths: the handle, and the ball with the eyes cut out of it."""
        eyes = f"{self.eye_path(-1)} {self.eye_path(1)}"
        return (
            f'    <path android:fillColor="#{color}" android:fillType="evenOdd"\n'
            f'          android:pathData="{self.handle_path()}"/>\n'
            f'    <path android:fillColor="#{color}" android:fillType="evenOdd"\n'
            f'          android:pathData="{self.ball_path()} {eyes}"/>'
        )


def slab(color):
    """Time, pressed flat, from edge to edge."""
    top = STANDS + SLIT
    return (f'    <path android:fillColor="#{color}" '
            f'android:pathData="M0,{fmt(top)}h{CANVAS}V{CANVAS}h-{CANVAS}z"/>')


def vector(body, size_dp=CANVAS):
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- Generated by tools/generate_icons.py. Edit the script, not this file. -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'        android:width="{size_dp}dp" android:height="{size_dp}dp"\n'
        f'        android:viewportWidth="{CANVAS}" android:viewportHeight="{CANVAS}">\n'
        f"{body}\n"
        "</vector>\n"
    )


def ground_vector(color):
    return vector(f'    <path android:fillColor="#{color}" android:pathData="M0,0h{CANVAS}v{CANVAS}h-{CANVAS}z"/>')


def bell_filling(margin):
    """The bell alone, as tall as the canvas less a [margin] at its head and its foot."""
    one = Bell(1, 0)
    return Bell((CANVAS - 2 * margin) / -one.top, CANVAS - margin)


def desktop_vector(color):
    """A rounded square, inset as macOS and Windows draw app icons, holding the bell."""
    inset, corner = 6, 22
    side = CANVAS - 2 * inset
    straight = side - 2 * corner
    tile = (
        f"M{inset + corner},{inset} h{straight} a{corner},{corner} 0 0,1 {corner},{corner} "
        f"v{straight} a{corner},{corner} 0 0,1 -{corner},{corner} h-{straight} "
        f"a{corner},{corner} 0 0,1 -{corner},-{corner} v-{straight} "
        f"a{corner},{corner} 0 0,1 {corner},-{corner} Z"
    )
    return vector(f'    <path android:fillColor="#{GROUND}" android:pathData="{tile}"/>\n{bell_filling(20).paths(color)}')


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text)
    print("wrote", path.relative_to(ROOT))


def main():
    res = ROOT / "apps/androidApp/res/drawable"
    standing = Bell(HAND, STANDS)
    write(res / "ic_launcher_background.xml", ground_vector(YELLOW))
    write(res / "ic_launcher_flat_background.xml", ground_vector(GROUND))
    write(res / "ic_launcher_monochrome.xml", vector(f'{standing.paths("FFFFFF")}\n{slab("FFFFFF")}'))
    write(res / "ic_launcher_foreground.xml", vector(f"{standing.paths(YELLOW)}\n{slab(YELLOW)}"))
    write(res / "ic_notification.xml", vector(bell_filling(NOTIFICATION_MARGIN).paths("FFFFFF"), NOTIFICATION_DP))
    # The strength shortcut's, in the circle a launcher keeps, and the widget's square button's.
    write(res / "ic_shortcut_kettlebell_glyph.xml", vector(bell_filling(SHORTCUT_MARGIN).paths(YELLOW)))
    write(res / "widget_glyph_lift.xml", vector(bell_filling(NOTIFICATION_MARGIN).paths(INK), NOTIFICATION_DP))
    write(ROOT / "apps/app/composeResources/drawable/app_icon.xml", desktop_vector(YELLOW))


if __name__ == "__main__":
    main()
