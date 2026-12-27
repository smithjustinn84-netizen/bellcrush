#!/usr/bin/env python3
"""Sets the transparent device renders of `render_store_frames.py` on the app's own ground.

Each render (a phone, two phones, a tablet and a phone, in portrait and landscape) is cut to its devices and stood on a
flat field in a bell's colour. The devices throw the hard shadow everything in the app throws, up the wall and to the
right, beside a headline in the app's wide letters. Written to `docs/assets/store/` at the render's own size.

    /Applications/Blender.app/Contents/MacOS/Blender --background --python tools/render_store_frames.py
    uv run --with pillow tools/compose_store_frames.py

Options: `--frames-dir` (the renders, `build/store_frames`), `--output-dir` (`docs/assets/store`), `--only`.
"""

from __future__ import annotations

import argparse
from dataclasses import dataclass
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

REPO_ROOT = Path(__file__).resolve().parent.parent
FRAMES_DIR = REPO_ROOT / "build" / "store_frames"
OUTPUT_DIR = REPO_ROOT / "docs" / "assets" / "store"
FONTS = REPO_ROOT / "core" / "core" / "composeResources" / "font"

# The bells' colours and what is thrown on them (core's BellPaint.kt and StageLight).
INK = (0x10, 0x11, 0x13)
WHITE = (0xF6, 0xF6, 0xF2)

# How a shadow leans (core's BellPainter.leaning).
LEAN = 0.62
THROWN_TALL = 0.94


@dataclass(frozen=True)
class Copy:
    headline: tuple[str, ...]
    line: str
    field: tuple[int, int, int]
    thrown: tuple[int, int, int]
    ink: tuple[int, int, int] = INK


COPY: dict[str, Copy] = {
    "hero_timer": Copy(
        headline=("Work presses", "time flat."),
        line="A kettlebell stands on the seconds you have left. You lift. It counts.",
        field=(0xF5, 0xB2, 0x1A),
        thrown=(0xD8, 0x74, 0x00),
    ),
    "dual_today_workout": Copy(
        headline=("One thing to do.", "Then a rest", "you can see."),
        line="Today opens on the day's bell and one Start. When you rest, the lights go down.",
        field=(0x2E, 0x9B, 0x57),
        thrown=(0x0B, 0x5B, 0x3A),
    ),
    "companion_tablet_phone": Copy(
        headline=("Every bell you", "lifted, by day."),
        line="Kept on your phone or tablet. No account, no analytics, no ads.",
        field=(0x2F, 0x6F, 0xD6),
        thrown=(0x12, 0x3A, 0x93),
        ink=WHITE,
    ),
}


def font(name: str, size: float) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONTS / name), round(size))


def shadow(devices: Image.Image, at: tuple[int, int], size: tuple[int, int], color: tuple[int, int, int]) -> Image.Image:
    """What [devices] standing [at] a place throw on the wall behind, over a picture of [size]."""
    mask = Image.new("L", size, 0)
    mask.paste(devices.getchannel("A"), at)
    floor = at[1] + devices.height
    # From a place in the picture back to the devices: the inverse of BellPainter.leaning.
    up = 1 / THROWN_TALL
    lean = (1, LEAN * up, -LEAN * up * floor, 0, up, floor * (1 - up))
    layer = Image.new("RGBA", size, color + (0,))
    layer.putalpha(mask.transform(size, Image.AFFINE, lean, Image.BICUBIC))
    return layer


def fitted(devices: Image.Image, region: tuple[int, int, int, int]) -> tuple[Image.Image, tuple[int, int]]:
    """[devices] scaled to fit [region], never up, and where its corner goes to sit in the middle of it."""
    left, top, right, bottom = region
    scale = min((right - left) / devices.width, (bottom - top) / devices.height, 1.0)
    if scale < 1.0:
        devices = devices.resize((round(devices.width * scale), round(devices.height * scale)), Image.LANCZOS)
    return devices, ((left + right - devices.width) // 2, (top + bottom - devices.height) // 2)


def wrapped(draw: ImageDraw.ImageDraw, words: str, face: ImageFont.FreeTypeFont, width: int) -> list[str]:
    rows = [""]
    for word in words.split():
        longer = f"{rows[-1]} {word}".strip()
        if draw.textlength(longer, font=face) > width:
            rows.append(word)
        else:
            rows[-1] = longer
    return rows


def say(picture: Image.Image, copy: Copy, origin: tuple[int, int], unit: float, width: int, middle: bool) -> None:
    """The headline and the line under it from [origin], or about its height where [middle], at most [unit] px a line."""
    draw = ImageDraw.Draw(picture)
    trial = font("bellcrush_wide.ttf", unit)
    unit = min(unit, unit * width / max(draw.textlength(line, font=trial) for line in copy.headline))
    display, body = font("bellcrush_wide.ttf", unit), font("archivo_semibold.ttf", unit * 0.36)
    rows = wrapped(draw, copy.line, body, width)
    x, y = origin
    if middle:
        y -= (unit * (1.06 * len(copy.headline) + 0.5) + unit * 0.5 * len(rows)) / 2
    for line in copy.headline:
        y += unit * 1.06
        draw.text((x, y), line, font=display, fill=copy.ink, anchor="ls")
    y += unit * 0.42
    for row in rows:
        y += unit * 0.5
        draw.text((x, y), row, font=body, fill=copy.ink, anchor="ls")


def compose(name: str, fmt: str, frames_dir: Path, output_dir: Path) -> Path:
    copy = COPY[name]
    render = Image.open(frames_dir / f"{name}_{fmt}.png").convert("RGBA")
    width, height = render.size
    devices = render.crop(render.getbbox())
    if fmt == "portrait":
        margin = round(width * 0.075)
        words = ((margin, round(height * 0.05)), width * 0.15, width - margin * 2, False)
        region = (margin, round(height * 0.30), width - margin, height - round(height * 0.05))
    else:
        margin = round(width * 0.055)
        words = ((margin, height // 2), height * 0.13, round(width * 0.40), True)
        region = (round(width * 0.50), round(height * 0.07), width - margin, height - round(height * 0.07))
    devices, at = fitted(devices, region)

    picture = Image.new("RGBA", render.size, copy.field)
    picture.alpha_composite(shadow(devices, at, render.size, copy.thrown))
    picture.alpha_composite(devices, at)
    say(picture, copy, *words)

    output_dir.mkdir(parents=True, exist_ok=True)
    out = output_dir / f"{name}_{fmt}.png"
    picture.convert("RGB").save(out, optimize=True)
    return out


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--frames-dir", type=Path, default=FRAMES_DIR)
    parser.add_argument("--output-dir", type=Path, default=OUTPUT_DIR)
    parser.add_argument("--only", nargs="+", choices=list(COPY), default=list(COPY))
    args = parser.parse_args()
    for name in args.only:
        for fmt in ("portrait", "landscape"):
            out = compose(name, fmt, args.frames_dir, args.output_dir)
            print(f"{out.relative_to(REPO_ROOT)} ({out.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
