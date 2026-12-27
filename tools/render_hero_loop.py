#!/usr/bin/env python3
"""Makes the docs' hero from the app's own stage: the bell crushing an interval of work flat and rising on its rest.

    uv run --with pillow tools/render_hero_loop.py        # about four minutes; needs ffmpeg on the path

`HeroLoopTest` has core's stage draw every frame (this runs that test, with `-Dhero=build/hero`), and this makes of them
the landing page's loop (`docs/assets/hero.mp4`) and its poster (`docs/hero.png`), which is the loop's first frame, and
of that frame, with the app's name beside it, the README's banner (`docs/assets/banner.png`) and the store's feature
graphic (`docs/assets/feature-graphic.png`). `--keep` uses the frames already in `build/hero`.
"""

from __future__ import annotations

import argparse
import shutil
import subprocess
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
FRAMES = ROOT / "build" / "hero"
DOCS = ROOT / "docs"
FONTS = ROOT / "core" / "core" / "composeResources" / "font"

SIZE = (1376, 688)
FEATURE = (1024, 500)
FPS = 30
FIRST = 45  # Far enough into the work that the number has begun to give.
QUALITY = 20
WORDS = 0.38  # The share of a picture that the app's name stands on, inside HeroLoopTest's
INK = (0x10, 0x11, 0x13)
WHITE = (0xF6, 0xF6, 0xF2)
YELLOW = (0xF5, 0xB2, 0x1A)
NAME = "Bellcrush"
LINES = ("Kettlebells", "and a clock.")


def drawn(keep: bool) -> list[Path]:
    if not keep:
        shutil.rmtree(FRAMES, ignore_errors=True)
        command = [
            "./kotlin", "test", "-p", "jvm", "-m", "core",
            "--include-classes", "*HeroLoopTest", f"--jvm-args=-Dhero={FRAMES}",
        ]
        subprocess.run(command, cwd=ROOT, check=True, stdout=subprocess.DEVNULL)
    frames = sorted(FRAMES.glob("*.png"))
    return frames[FIRST:] + frames[:FIRST]


def loop(frames: list[Path], out: Path) -> None:
    command = [
        "ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{SIZE[0]}x{SIZE[1]}",
        "-r", str(FPS), "-i", "-", "-an", "-c:v", "libx264", "-preset", "slow", "-crf", str(QUALITY),
        # Said to be in the colors the web's are in, or a browser guesses and the film's dark parts from its panel's.
        "-vf", "scale=out_color_matrix=bt709:out_range=tv,"
        "setparams=colorspace=bt709:color_primaries=bt709:color_trc=iec61966-2-1:range=tv",
        "-pix_fmt", "yuv420p", "-movflags", "+faststart", str(out),
    ]
    encoder = subprocess.Popen(command, stdin=subprocess.PIPE)
    for frame in frames:
        encoder.stdin.write(Image.open(frame).convert("RGB").resize(SIZE, Image.LANCZOS).tobytes())
    encoder.stdin.close()
    if encoder.wait():
        raise SystemExit("ffmpeg failed")


def fitted(words: str, width: float) -> ImageFont.FreeTypeFont:
    """The app's wide letters as large as [words] fit in [width]."""
    trial = ImageFont.truetype(str(FONTS / "bellcrush_wide.ttf"), 100)
    return ImageFont.truetype(str(FONTS / "bellcrush_wide.ttf"), 100 * width / trial.getlength(words))


def named(frame: Path, size: tuple[int, int], out: Path) -> None:
    """[frame] beside the app's name on the dark, as its Work stands beside its Rest."""
    drawing = Image.open(frame).convert("RGB")
    scale = size[1] / drawing.height
    drawing = drawing.resize((round(drawing.width * scale), size[1]), Image.LANCZOS)
    panel = round(size[0] * WORDS)
    picture = Image.new("RGB", size, INK)
    picture.paste(drawing.crop((drawing.width - (size[0] - panel), 0, drawing.width, size[1])), (panel, 0))
    draw = ImageDraw.Draw(picture)
    margin = panel * 0.11
    name = fitted(NAME, panel - 2 * margin)
    line = fitted(max(LINES, key=len), (panel - 2 * margin) * 0.72)
    foot = size[1] - margin
    for words in reversed(LINES):
        draw.text((margin, foot), words, font=line, fill=YELLOW, anchor="ls")
        foot -= line.size * 1.12
    draw.text((margin, margin + name.size * 0.72), NAME, font=name, fill=WHITE, anchor="ls")
    picture.save(out, optimize=True)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--keep", action="store_true", help="use the frames already in build/hero")
    frames = drawn(parser.parse_args().keep)
    loop(frames, DOCS / "assets" / "hero.mp4")
    Image.open(frames[0]).convert("RGB").resize(SIZE, Image.LANCZOS).save(DOCS / "hero.png", optimize=True)
    named(frames[0], SIZE, DOCS / "assets" / "banner.png")
    named(frames[0], FEATURE, DOCS / "assets" / "feature-graphic.png")
    for name in ("hero.png", "assets/hero.mp4", "assets/banner.png", "assets/feature-graphic.png"):
        print(f"docs/{name} ({(DOCS / name).stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
