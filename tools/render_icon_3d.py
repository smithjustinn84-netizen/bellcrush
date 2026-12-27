"""Puts the app's icon and launch screens where each platform wants them, from the app's own drawing of its bell.

    uv run --with pillow tools/render_icon_3d.py

The bell on the icon is the one that coaches in the app, and there is only one drawing of it: core's `AppMark.kt`, over
the shader every bell in the app is drawn by. `IconArtTest` has it draw the layers (this runs that test, with
`-Dicons=build/icons`), and this cuts them to size: iOS's light, dark and tinted icons, the same three of its flat
alternate (`AppIconRing`), the foreground of Android's adaptive icon, and both launch screens' bell, which the intro
(`interval/interval-ui/src/splash/Splash.kt`) opens on. With them go the pictures the widgets and the notifications
can't draw for themselves: the bell standing on each number of days a week can hold, and every size of bell, awake and
asleep. To change the icon, change `AppMark.kt` and run this.

Android's vector icons, which are tinted by the system, are `tools/generate_icons.py`'s.
"""

import subprocess
from pathlib import Path

from PIL import Image, ImageChops

ROOT = Path(__file__).resolve().parent.parent
LAYERS = ROOT / "build/icons"
RES = ROOT / "apps/androidApp/res"
CATALOG = ROOT / "apps/iosApp/src/Assets.xcassets"
WIDGET = ROOT / "apps/iosApp/widget/bells"

YELLOW = (0xF5, 0xB2, 0x1A)  # BellPaint.of(16.0), the flat mark's colour
ANDROID_DENSITIES = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
LAUNCH_POINTS = 288  # OpeningStage.Canvas
WEEK = (840, 420)  # A week's picture, and a bell's: three pixels a point at the size a widget and a notification show
BELL = (144, 144)
TINTED_WHITE = 0.80  # iOS tints an icon by how bright it is: the paint is lifted to here, and its light kept


def drawn():
    command = [
        "./kotlin", "test", "-p", "jvm", "-m", "core",
        "--include-classes", "*IconArtTest", f"--jvm-args=-Dicons={LAYERS}",
    ]
    subprocess.run(command, cwd=ROOT, check=True, stdout=subprocess.DEVNULL)
    return {path.stem: Image.open(path).convert("RGBA") for path in sorted(LAYERS.glob("*.png"))}


def scaled(img, wide, tall=None):
    """[img] at [wide] px, its colour weighed by its alpha so no edge takes on the clear pixels beside it."""
    size = (wide, tall or wide)
    return img if img.size == size else img.convert("RGBa").resize(size, Image.LANCZOS).convert("RGBA")


def grey(img):
    """[img] by its brightness alone, its paint as bright as iOS wants a tint to start from."""
    level = img.convert("RGB").convert("L")
    paint = round(0.299 * YELLOW[0] + 0.587 * YELLOW[1] + 0.114 * YELLOW[2])
    lifted = level.point(lambda v: min(255, round(v * 255 * TINTED_WHITE / paint)))
    return Image.merge("RGBA", (lifted, lifted, lifted, img.getchannel("A")))


def mark_alone(flat, color):
    """The flat mark off its ground: what is not black in [flat], all in [color]."""
    red = flat.getchannel("R")
    dark = red.getextrema()[0]
    alpha = red.point(lambda v: min(255, round((v - dark) * 255 / (YELLOW[0] - dark))))
    mark = Image.new("RGBA", flat.size, color + (0,))
    mark.putalpha(ImageChops.multiply(alpha, flat.getchannel("A")))
    return mark


def save(path, img, **options):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, **(options or {"optimize": True}))
    print("wrote", path.relative_to(ROOT))


def main():
    art = drawn()

    icons = CATALOG / "AppIcon.appiconset"
    save(icons / "app-icon-1024.png", art["icon"].convert("RGB"))  # The App Store rejects an icon with an alpha channel
    # iOS lays the dark icon on its own dark ground, and tints the other.
    save(icons / "app-icon-1024-dark.png", art["icon-dark"])
    save(icons / "app-icon-1024-tinted.png", grey(art["icon-dark"]))

    # The alternate's set, with the same three slots under the same names.
    flat = CATALOG / "AppIconRing.appiconset"
    save(flat / "app-icon-1024.png", art["flat"].convert("RGB"))
    save(flat / "app-icon-1024-dark.png", mark_alone(art["flat"], YELLOW))
    save(flat / "app-icon-1024-tinted.png", mark_alone(art["flat"], (255, 255, 255)))

    for density, pixels in ANDROID_DENSITIES.items():
        save(RES / f"mipmap-{density}/ic_launcher_foreground_3d.png", scaled(art["adaptive"], pixels))

    save(RES / "drawable-xxhdpi/splash_bell.webp", art["launch"], quality=95, method=6)
    for factor in (1, 2, 3):
        suffix = "" if factor == 1 else f"@{factor}x"
        save(CATALOG / f"LaunchMark.imageset/launch-mark{suffix}.png", scaled(art["launch"], LAUNCH_POINTS * factor))

    # The same names on both: Android finds a bell by its weight, and so does iOS.
    for name in (n for n in art if n.startswith(("week-", "bell-"))):
        small = scaled(art[name], *(WEEK if name.startswith("week-") else BELL))
        for folder in (RES / "drawable-nodpi", WIDGET):
            save(folder / f"{name.replace('-', '_')}.webp", small, quality=88, method=6)


if __name__ == "__main__":
    main()
