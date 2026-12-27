"""Packs the cage for the app: half the athlete, small enough to compile in, read back by core's `Solid.kt`."""

import base64
import struct
import textwrap

import numpy as np

# The app's x is ahead, y up and z to the figure's right; the cage's are its side, ahead and up.
TO_APP = [1, 2, 0]


def few(weights, most=4):
    """The [most] largest shares of each corner, in 255ths that add up."""
    order = np.argsort(-weights, axis=1, kind="stable")[:, :most]
    share = np.take_along_axis(weights, order, axis=1)
    share /= share.sum(axis=1, keepdims=True)
    whole = np.floor(share * 255).astype(int)
    whole[:, 0] += 255 - whole.sum(axis=1)
    order[whole == 0] = 0
    return order, whole


def packed(cage, marks, sky):
    order, whole = few(np.array(cage.weights))
    points = np.array(cage.points)[:, TO_APP]
    low, high = points.min(axis=0), points.max(axis=0)
    # What is on the left alone may cross the middle, so side to side is packed the same both ways from it.
    low[2] = -high[2]
    step = (high - low) / 65535
    # Those of the left alone go last.
    turn = sorted(range(len(cage.panes)), key=lambda i: cage.alone[i])
    panes = np.array([[*cage.panes[i], cage.panes[i][-1]][:4] for i in turn])
    out = [struct.pack("<HHH", len(points), len(panes), sum(cage.alone))]
    out += [struct.pack("<3f", *low), struct.pack("<3f", *step)]
    out += [struct.pack("<3f", *np.asarray(mark, float)[TO_APP]) for mark in marks.values()]
    out.append(np.round((points - low) / step).astype("<u2").tobytes())
    out.append(order.astype("u1").tobytes())
    out.append(whole.astype("u1").tobytes())
    out.append(panes.astype("<u2").tobytes())
    out.append(np.array([cage.stuff[i] for i in turn]).astype("u1").tobytes())
    out.append(np.round(np.clip([sky[i] for i in turn], 0, 1) * 255).astype("u1").tobytes())
    return b"".join(out)


def kotlin(name, about, data):
    lines = textwrap.wrap(base64.b64encode(data).decode(), 116)
    return "\n".join(
        [
            "package dev.justinsmith.bellcrush.ui.athlete",
            "",
            "// Made by tools/athlete3d/build.py: change the cage and run that, not this.",
            "",
            f"/** {about} */",
            f"internal object {name} {{",
            "    fun packed(): String = PACK",
            "",
            '    private const val PACK = """',
            *lines,
            '"""',
            "}",
            "",
        ]
    )
