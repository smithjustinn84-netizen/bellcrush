#!/usr/bin/env python3
"""The bell every sound of the app is played on: three recordings of iron made into one instrument.

    uv run --with numpy --with scipy tools/forge_bell.py <folder of takes>

Writes core-platform's BellTakes.kt: the bell struck once, and a weight landing on a floor, each cut to its first
instant, brought down to 22 050 Hz and packed at eight bits a sample on a mu-law curve, which keeps a ring as clean
as it fades as when it is struck. `ToneSynth` plays its notes on them.

The takes came from ElevenLabs Sound Effects v3 on fal.ai (2026-12-26), as WAVs at 44 100 Hz:

    plate.wav  "Thick iron plate hanging freely, struck once with a mallet, rich low metallic resonance ringing out,
               one hit, clean studio recording" (3 s, prompt influence 0.6): the bell's note and its long ring
    clang.wav  "One strike on the steel handle of a heavy cast iron kettlebell, bright clear clang with a short pitched
               metallic ring, one hit, close microphone, no reverb" (2 s, 0.8): the edge a phone's speaker can say
    floor.wav  "Single heavy impact of a solid iron weight landing flat on a thick rubber floor, deep punchy thump with
               a dull iron knock, one impact, no bounce, close, dry" (1.5 s, 0.8)

They are not in the repository: the service's terms allow them inside an app and not handed on by themselves.
"""
import base64
import pathlib
import sys
import textwrap
import wave

import numpy as np
from scipy.signal import butter, resample_poly, sosfiltfilt

RATE = 44_100
KEPT_RATE = RATE // 2
MU = 255
OUT = pathlib.Path(__file__).parent.parent / "core/core-platform/src/platform/BellTakes.kt"


def take(path: pathlib.Path, millis: int, let_go: int) -> np.ndarray:
    """The recording from the instant it is struck, for `millis`, faded over its last `let_go`."""
    with wave.open(str(path)) as file:
        assert (file.getframerate(), file.getsampwidth()) == (RATE, 2), path
        frames = np.frombuffer(file.readframes(file.getnframes()), "<i2").reshape(-1, file.getnchannels())
    sound = sosfiltfilt(butter(2, 80, "hp", fs=RATE, output="sos"), frames.mean(axis=1) / 32768)
    struck = max(0, int(np.argmax(np.abs(sound) > 0.12 * np.abs(sound).max())) - 30)
    sound = np.pad(sound[struck:], (0, RATE * 4))[: RATE * millis // 1000].copy()
    sound[:30] *= np.linspace(0, 1, 30)
    fade = RATE * let_go // 1000
    sound[-fade:] *= np.cos(np.linspace(0, np.pi / 2, fade)) ** 2
    return sound / np.abs(sound).max()


def packed(sound: np.ndarray) -> str:
    sound = resample_poly(sound, 1, 2)
    sound[0] = 0
    sound = np.clip(sound / np.abs(sound).max(), -1, 1)
    curved = np.sign(sound) * np.log1p(MU * np.abs(sound)) / np.log1p(MU)
    text = base64.b64encode(np.round(curved * 127).astype(np.int8).tobytes()).decode()
    return "\n".join(textwrap.wrap(text, 118))


def main() -> None:
    takes = pathlib.Path(sys.argv[1])
    bell = take(takes / "plate.wav", 1_800, 700)
    clang = take(takes / "clang.wav", 1_000, 400)
    bell[: len(clang)] += 0.35 * clang
    floor = take(takes / "floor.wav", 320, 140)
    OUT.write_text(f'''package dev.justinsmith.bellcrush.platform

// Made by tools/forge_bell.py: change the takes or that and run it, not this.

/** The bell struck once and a weight landing on a floor, mono at [RATE], packed as that script says. */
internal object BellTakes {{
    const val RATE = {KEPT_RATE:_}

    /** What the bell sounds as it is recorded: its lowest ring. */
    const val HERTZ = 703.0

    fun bell(): String = BELL

    fun floor(): String = FLOOR

    private const val BELL = """
{packed(bell)}
"""

    private const val FLOOR = """
{packed(floor)}
"""
}}
''')
    print(f"{OUT.name}: {OUT.stat().st_size // 1024} KB")


if __name__ == "__main__":
    main()
