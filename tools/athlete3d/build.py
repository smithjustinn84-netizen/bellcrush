"""Builds the exercise demos' athlete in Blender from its cage and writes it into the app.

    python3 tools/athlete3d/build.py

It starts its own Blender (5.x, headless; `BLENDER` names another). `cage.py` is every corner and pane, `check.py`
says what is wrong with it, and `pack.py` writes the Kotlin (`core/core/src/ui/athlete/AthleteMesh.kt`). Nothing is
written unless the check passes. The model is also left in `build/athlete3d/athlete.blend`, to open and look at.
"""

import os
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
OUT = ROOT / "core/core/src/ui/athlete/AthleteMesh.kt"
SCENE = ROOT / "build/athlete3d/athlete.blend"
BLENDER = os.environ.get("BLENDER", "/Applications/Blender.app/Contents/MacOS/Blender")
ABOUT = "The exercise demos' athlete, one half of it."
RAYS = 128
# A hollow is what is this near, in standing heights: past it, a limb is only passing.
REACH = 0.16
# The least of it: an armpit is dark at rest, and is out in the light with the arm up.
OPEN = 0.55


def skies(points, panes):
    """How much of the sky over each pane it sees past the rest of the body."""
    import numpy as np
    from mathutils import Vector
    from mathutils.bvhtree import BVHTree

    tree = BVHTree.FromPolygons([tuple(p) for p in points], panes)
    turns = np.arange(RAYS) * 2.399963
    out = np.sqrt((np.arange(RAYS) + 0.5) / RAYS)
    found = []
    for corners in panes:
        p = points[corners]
        facing = np.cross(p[2] - p[0], (p[3] - p[1]) if len(p) == 4 else (p[2] - p[1]))
        facing /= np.linalg.norm(facing)
        side = np.cross(facing, (1.0, 0, 0) if abs(facing[0]) < 0.8 else (0, 1.0, 0))
        side /= np.linalg.norm(side)
        up = np.cross(facing, side)
        start = Vector(p.mean(axis=0) + facing * 0.0015)
        lit = 0.0
        for turn, r in zip(turns, out):
            way = side * np.cos(turn) * r + up * np.sin(turn) * r + facing * np.sqrt(1 - r * r)
            hit = tree.ray_cast(start, Vector(way), REACH)
            lit += 1.0 if hit[0] is None else (hit[3] / REACH) ** 0.7
        found.append(lit / RAYS)
    return found


def saved(cage, points, panes, stuff):
    import bpy

    mesh = bpy.data.meshes.new("athlete")
    mesh.from_pydata([tuple(p) for p in points], [], panes)
    colors = dict(
        skin="DDA585", hair="604939", tank="EC7560", shorts="38679D", panel="3B9AAA", shoe="4FB3B6", tongue="6CC4C4",
        accent="DF7463", heel="4A7BA6", midsole="DDE2E6", outsole="E0634F", brow="4A3529", eye="38251D", white="EFE6DF", lips="BC7A62",
        strap="2F4050", watch="3F8AA2", lining="24304A",
    )  # fmt: skip
    for name in cage.STUFF:
        look = bpy.data.materials.new(name)
        rgb = [(int(colors[name][i : i + 2], 16) / 255) ** 2.2 for i in (0, 2, 4)]
        look.diffuse_color = (*rgb, 1)
        look.use_nodes = True
        shader = next(node for node in look.node_tree.nodes if node.type == "BSDF_PRINCIPLED")
        shader.inputs["Base Color"].default_value = (*rgb, 1)
        shader.inputs["Roughness"].default_value = 0.9
        mesh.materials.append(look)
    mesh.polygons.foreach_set("material_index", stuff)
    for thing in list(bpy.data.objects):
        bpy.data.objects.remove(thing)
    bpy.context.scene.collection.objects.link(bpy.data.objects.new("athlete", mesh))
    SCENE.parent.mkdir(parents=True, exist_ok=True)
    bpy.ops.wm.save_as_mainfile(filepath=str(SCENE))


def inside():
    sys.path.insert(0, str(HERE))
    sys.dont_write_bytecode = True
    import cage
    import check
    import pack

    made = cage.built()
    wrong, count, triangles = check.check(made)
    for line in wrong:
        print(f"WRONG {line}")
    if wrong:
        sys.exit(1)
    points, panes, stuff = check.whole(made)
    # The described half's own are every other one, but for those of the left alone.
    found, at, sky = skies(points, panes), 0, []
    for alone in made.alone:
        at += 1 if alone else 2
        sky.append(max(found[at - 1], OPEN))
    data = pack.packed(made, cage.landmarks(), sky)
    OUT.write_text(pack.kotlin("AthleteMesh", ABOUT, data))
    saved(cage, points, panes, stuff)
    print(f"MADE {count} panes, {triangles} triangles, {len(data) / 1024:.1f} KB")


def main():
    run = subprocess.run(
        [BLENDER, "--background", "--factory-startup", "--python-exit-code", "1", "--python", __file__, "--", "inside"],
        capture_output=True,
        text=True,
    )
    text = run.stdout + run.stderr
    lines = [line for line in text.splitlines() if line.startswith(("MADE", "WRONG"))]
    print("\n".join(lines) if lines else text)
    sys.exit(run.returncode)


if __name__ == "__main__":
    if "--" in sys.argv:
        inside()
    else:
        main()
