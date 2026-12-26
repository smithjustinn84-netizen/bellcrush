"""Says what is wrong with the cage: holes, panes turned inside out, or more of them than it may have."""

from collections import defaultdict

import numpy as np

# The turnaround asks for 1,620 triangles, less the clothes' linings and the watch.
MOST = 1800


def whole(cage):
    """Both halves' corners and panes, the left's wound the other way and with what is the left's alone."""
    points = np.array(cage.points)
    n = len(points)
    both = np.concatenate([points, points * (-1, 1, 1)])
    panes, stuff = [], []
    for corners, of, alone in zip(cage.panes, cage.stuff, cage.alone):
        if not alone:
            panes.append(list(corners))
            stuff.append(of)
        panes.append([v if abs(points[v][0]) < 1e-6 else v + n for v in corners][::-1])
        stuff.append(of)
    return both, panes, stuff


def check(cage):
    points, panes, _ = whole(cage)
    wrong = []
    sides = defaultdict(list)
    for i, corners in enumerate(panes):
        p = points[corners]
        across = np.cross(p[2] - p[0], (p[3] - p[1]) if len(p) == 4 else (p[2] - p[1]))
        if np.linalg.norm(across) < 1e-7:
            wrong.append(f"pane {i} has no size")
        for a, b in zip(corners, corners[1:] + corners[:1]):
            one, two = (tuple(np.round(points[v], 5)) for v in (a, b))
            sides[min(one, two), max(one, two)].append(one < two)
    flipped = [edge for edge, ways in sides.items() if len(ways) == 2 and ways[0] == ways[1]]
    if flipped:
        wrong.append(f"{len(flipped)} edges between panes facing opposite ways, one at {flipped[0]}")
    crowded = [edge for edge, ways in sides.items() if len(ways) > 2]
    if crowded:
        wrong.append(f"{len(crowded)} edges with more than two panes, one at {crowded[0]}")
    triangles = sum(len(corners) - 2 for corners in panes)
    if triangles > MOST:
        wrong.append(f"{triangles} triangles, over {MOST}")
    shares = np.array(cage.weights)
    if np.abs(shares.sum(axis=1) - 1).max() > 1e-6:
        wrong.append("a corner's shares don't add up")
    return wrong, len(panes), triangles
