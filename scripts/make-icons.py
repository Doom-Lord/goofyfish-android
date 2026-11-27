#!/usr/bin/env python3
"""Generate the adaptive launcher icon layers from upstream public/favicon-512.png.

Needs Pillow. One-off setup (a throwaway venv outside the repo is fine):
    python3 -m venv /tmp/iconvenv && /tmp/iconvenv/bin/pip install pillow
    /tmp/iconvenv/bin/python scripts/make-icons.py

Writes app/src/main/res/mipmap-<density>/ic_launcher_{foreground,monochrome}.png.
The background is a colour (res/values/colors.xml: ic_launcher_background) and the
adaptive-icon XML lives in res/mipmap-anydpi/; neither is touched here.
"""
from pathlib import Path

from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "vendor/goofyfish/public/favicon-512.png"
RES = ROOT / "app/src/main/res"

# Adaptive icon layers are 108 dp; launchers mask them to (at least) the central 66 dp circle.
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
LAYER_DP = 108
FISH_DP = 58  # width of the fish inside the layer; keeps the tail inside One UI's squircle/circle masks


def fit(fish: Image.Image, px: int, fish_px: int) -> Image.Image:
    scale = fish_px / fish.width
    small = fish.resize((round(fish.width * scale), round(fish.height * scale)), Image.LANCZOS)
    layer = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    layer.alpha_composite(small, ((px - small.width) // 2, (px - small.height) // 2))
    return layer


def monochrome(fish: Image.Image) -> Image.Image:
    """Themed-icon layer: only the black outline/eye lines, as an alpha mask (Android tints it)."""
    r, g, b, a = fish.split()
    lum = Image.merge("RGB", (r, g, b)).convert("L")
    dark = lum.point(lambda v: 255 if v < 90 else 0)
    mask = Image.composite(dark, Image.new("L", fish.size, 0), a.point(lambda v: 255 if v > 128 else 0))
    mask = mask.filter(ImageFilter.MaxFilter(5))  # thicken lines so they survive at 48 dp
    out = Image.new("RGBA", fish.size, (0, 0, 0, 0))
    out.putalpha(mask)
    return out


def main() -> None:
    src = Image.open(SRC).convert("RGBA")
    fish = src.crop(src.getbbox())
    mono = monochrome(fish)
    for name, k in DENSITIES.items():
        px, fish_px = round(LAYER_DP * k), round(FISH_DP * k)
        d = RES / f"mipmap-{name}"
        d.mkdir(parents=True, exist_ok=True)
        fit(fish, px, fish_px).save(d / "ic_launcher_foreground.png", optimize=True)
        fit(mono, px, fish_px).save(d / "ic_launcher_monochrome.png", optimize=True)
        print(f"{name}: {px}px layers, fish {fish_px}px wide")


if __name__ == "__main__":
    main()
