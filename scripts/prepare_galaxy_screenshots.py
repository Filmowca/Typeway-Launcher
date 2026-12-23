#!/usr/bin/env python3
"""Prepare Samsung Galaxy Store compliant 1080x1920 screenshots.

Samsung Seller Portal rejects raw Galaxy S25 captures that are taller than 2:1
(for example 1080x2340, ratio 2.17:1). This script places each full screenshot
(no cropping of UI elements) on a soft gradient canvas with rounded corners,
a subtle shadow and a slim rim, and writes exact 1080x1920 PNG files.

Requirements:
    Python 3 + Pillow (PIL). Install once with:
        python3 -m pip install Pillow

Put raw captures into store/galaxy/raw/ (default), then run from the repo root:
    python3 scripts/prepare_galaxy_screenshots.py

Outputs (default):
    store/galaxy/screenshots/<same-stem>.png   (1080 x 1920 PNG)

Options:
    --input-dir DIR   Folder with raw screenshots (default: store/galaxy/raw)
    --output-dir DIR  Destination folder (default: store/galaxy/screenshots)

The script preserves the full screenshot via contain-fit scaling, never crops UI
elements, and works with 1080x2340 or any other portrait aspect ratio.
"""

import argparse
import sys
from pathlib import Path

try:
    from PIL import Image, ImageDraw, ImageFilter, ImageOps, ImageStat
except ImportError:  # pragma: no cover - clean guidance for users without Pillow
    Image = None

TARGET_WIDTH = 1080
TARGET_HEIGHT = 1920
SUPPORTED_EXTENSIONS = {".png", ".jpg", ".jpeg", ".webp"}
CANVAS_LIGHT = (248, 246, 252)
CANVAS_LAVENDER = (220, 211, 242)


def pil_resample(name):
    """Pillow 9+ exposes Image.Resampling; fall back cleanly for older Pillow."""
    resampling = getattr(Image, "Resampling", Image)
    return getattr(resampling, name)


def mix_color(a, b, fraction):
    fraction = max(0.0, min(1.0, fraction))
    return tuple(int(round(a[i] * (1.0 - fraction) + b[i] * fraction)) for i in range(3))


def sample_average_color(image):
    small = image.resize((32, 32), pil_resample("BILINEAR"))
    mean = ImageStat.Stat(small).mean
    return tuple(int(round(value)) for value in mean[:3])


def make_canvas(screenshot):
    """Build a soft gradient canvas tinted from the screenshot's own colors."""
    average = sample_average_color(screenshot)
    top_color = mix_color(average, CANVAS_LIGHT, 0.78)
    bottom_color = mix_color(average, CANVAS_LAVENDER, 0.60)

    gradient = Image.linear_gradient("L").resize((TARGET_WIDTH, TARGET_HEIGHT))
    canvas = ImageOps.colorize(gradient, black=top_color, white=bottom_color).convert("RGBA")

    # Very soft ambient blooms for a calm Material You presentation backdrop.
    glow = Image.new("RGBA", (TARGET_WIDTH, TARGET_HEIGHT), (0, 0, 0, 0))
    glow_draw = ImageDraw.Draw(glow)
    glow_draw.ellipse(
        (TARGET_WIDTH * 0.52, -TARGET_HEIGHT * 0.10, TARGET_WIDTH * 1.28, TARGET_HEIGHT * 0.38),
        fill=(255, 255, 255, 42),
    )
    glow_draw.ellipse(
        (-TARGET_WIDTH * 0.28, TARGET_HEIGHT * 0.66, TARGET_WIDTH * 0.48, TARGET_HEIGHT * 1.16),
        fill=(116, 86, 214, 30),
    )
    glow = glow.filter(ImageFilter.GaussianBlur(90))
    return Image.alpha_composite(canvas, glow)


def render_compliant_screenshot(screenshot):
    """Return a 1080x1920 RGB image containing the entire screenshot, uncropped."""
    screenshot = screenshot.convert("RGB")
    canvas = make_canvas(screenshot)

    source_width, source_height = screenshot.size
    margin_x = 92
    margin_y = 84
    max_width = TARGET_WIDTH - margin_x * 2
    max_height = TARGET_HEIGHT - margin_y * 2
    scale = min(max_width / source_width, max_height / source_height)
    target_width = max(1, int(round(source_width * scale)))
    target_height = max(1, int(round(source_height * scale)))

    resized = screenshot.resize((target_width, target_height), pil_resample("LANCZOS"))
    corner_radius = max(28, int(round(target_width * 0.075)))
    mask = Image.new("L", (target_width, target_height), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        (0, 0, target_width - 1, target_height - 1),
        radius=corner_radius,
        fill=255,
    )
    rounded = resized.convert("RGBA")
    rounded.putalpha(mask)

    x = (TARGET_WIDTH - target_width) // 2
    y = (TARGET_HEIGHT - target_height) // 2

    # Soft drop shadow behind the framed screenshot.
    shadow = Image.new("RGBA", (TARGET_WIDTH, TARGET_HEIGHT), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        (x + 6, y + 26, x + target_width - 6, y + target_height + 26),
        radius=corner_radius,
        fill=(24, 18, 40, 122),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(26))
    canvas = Image.alpha_composite(canvas, shadow)

    # Screenshot and a very subtle rim highlight.
    canvas = Image.alpha_composite(canvas, rounded)
    rim = Image.new("RGBA", (TARGET_WIDTH, TARGET_HEIGHT), (0, 0, 0, 0))
    ImageDraw.Draw(rim).rounded_rectangle(
        (x, y, x + target_width - 1, y + target_height - 1),
        radius=corner_radius,
        outline=(255, 255, 255, 110),
        width=2,
    )
    canvas = Image.alpha_composite(canvas, rim)
    return canvas.convert("RGB")


def main(argv=None):
    repo_root = Path(__file__).resolve().parent.parent
    parser = argparse.ArgumentParser(
        description="Convert raw Galaxy S25 screenshots into 1080x1920 Galaxy Store PNGs.",
    )
    parser.add_argument(
        "--input-dir",
        default=str(repo_root / "store" / "galaxy" / "raw"),
        help="Folder containing raw screenshots (default: store/galaxy/raw).",
    )
    parser.add_argument(
        "--output-dir",
        default=str(repo_root / "store" / "galaxy" / "screenshots"),
        help="Folder for 1080x1920 PNG outputs (default: store/galaxy/screenshots).",
    )
    args = parser.parse_args(argv)

    if Image is None:
        print("Pillow (PIL) is not installed in this Python environment.", file=sys.stderr)
        print("", file=sys.stderr)
        print("Install it with one command:", file=sys.stderr)
        print("    python3 -m pip install Pillow", file=sys.stderr)
        print("", file=sys.stderr)
        print("Then rerun:", file=sys.stderr)
        print("    python3 scripts/prepare_galaxy_screenshots.py", file=sys.stderr)
        return 1

    input_dir = Path(args.input_dir).resolve()
    output_dir = Path(args.output_dir).resolve()
    if not input_dir.is_dir():
        print("Input folder not found: %s" % input_dir, file=sys.stderr)
        print("Create it and add raw Samsung Galaxy S25 screenshots (e.g. 1080x2340 PNG/JPG),", file=sys.stderr)
        print("then run this script again.", file=sys.stderr)
        return 1

    sources = sorted(
        path
        for path in input_dir.iterdir()
        if path.is_file()
        and not path.name.startswith(".")
        and path.suffix.lower() in SUPPORTED_EXTENSIONS
    )
    if not sources:
        print("No images found in %s" % input_dir, file=sys.stderr)
        print("Add raw portrait screenshots (PNG/JPG/WEBP, e.g. 1080x2340) and rerun:", file=sys.stderr)
        print("    python3 scripts/prepare_galaxy_screenshots.py", file=sys.stderr)
        return 1

    output_dir.mkdir(parents=True, exist_ok=True)
    written = []
    for source in sources:
        with Image.open(source) as opened:
            prepared = render_compliant_screenshot(opened.copy())
        destination = output_dir / (source.stem + ".png")
        prepared.save(destination, format="PNG", optimize=True)
        written.append(destination)
        print("  %s -> %s (%dx%d)" % (source.name, destination.name, TARGET_WIDTH, TARGET_HEIGHT))

    print("")
    print("Prepared %d Galaxy Store screenshot(s) in %s" % (len(written), output_dir))
    print("All outputs are 1080 x 1920 PNG (1.78:1, Samsung Seller Portal compliant).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
