#!/usr/bin/env python3
"""Cuts the app's two display faces from Roboto Flex: one very wide, for words, one very tall, for numbers.

    uv run --with fonttools tools/cut_fonts.py <RobotoFlex variable ttf>

Roboto Flex (SIL Open Font License 1.1, no reserved name) reaches widths no static family ships. The cuts are static,
so no platform needs variable font support, and renamed, since a changed font may not pass for the one it came from.
The tall cut's × and − are drawn from a lighter, wider one: at that weight and width × closes into a blob.
"""

import sys
from pathlib import Path

from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

FONTS = Path(__file__).resolve().parent.parent / "core/core/composeResources/font"
CUTS = {
    "bellcrush_wide": ("Bellcrush Wide", {"wdth": 151, "wght": 700, "opsz": 36}),
    "bellcrush_tall": ("Bellcrush Tall", {"wdth": 25, "wght": 800, "opsz": 60}),
}
SIGNS = {"wdth": 60, "wght": 760, "opsz": 36}


def cut(source, axes):
    font = TTFont(source)
    location = {a.axisTag: a.defaultValue for a in font["fvar"].axes} | axes
    return instancer.instantiateVariableFont(font, location)


def main():
    source = sys.argv[1]
    for file, (name, axes) in CUTS.items():
        font = cut(source, axes)
        if file == "bellcrush_tall":
            signs, cmap = cut(source, SIGNS), font.getBestCmap()
            for char in "×−":
                glyph, pen = cmap[ord(char)], TTGlyphPen(None)
                wide = signs["hmtx"][glyph][0]
                width = round(wide * 0.86)
                signs.getGlyphSet()[glyph].draw(TransformPen(pen, (1, 0, 0, 1, (width - wide) / 2, 0)))
                font["glyf"][glyph] = pen.glyph()
                font["glyf"][glyph].recalcBounds(font["glyf"])
                font["hmtx"][glyph] = (width, font["glyf"][glyph].xMin)
        table = font["name"]
        for record in list(table.names):
            if record.nameID in (1, 3, 4, 6, 16, 17, 25):
                table.removeNames(nameID=record.nameID)
        for name_id, text in ((1, name), (3, f"{name}; cut from Roboto Flex"), (4, name), (6, name.replace(" ", ""))):
            table.setName(text, name_id, 3, 1, 0x409)
        if "STAT" in font:
            del font["STAT"]
        font.save(FONTS / f"{file}.ttf")
        print(file, (FONTS / f"{file}.ttf").stat().st_size, "cap", font["OS/2"].sCapHeight, "upm",
              font["head"].unitsPerEm, "asc", font["hhea"].ascent, "desc", font["hhea"].descent)


if __name__ == "__main__":
    main()
