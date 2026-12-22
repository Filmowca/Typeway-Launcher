#!/usr/bin/env python3
"""Frame real Samsung Galaxy S25 screenshots for Typeway Launcher READMEs and stores.

Standard library only. Drop these four PNGs into docs/screenshots/:
    01-home.png, 02-search.png, 03-all-apps.png, 04-settings.png

Then run one command from the repo root:
    python3 scripts/frame_screenshots.py

By default it embeds the PNGs as data URIs inside crisp S25-style SVG frames and writes
both English and Polish captions to:
    docs/screenshots/framed/en/01-home.svg ... 04-settings.svg
    docs/screenshots/framed/pl/01-home.svg ... 04-settings.svg

Options:
    --lang en|pl|both     Output language(s), default: both
    --link                Reference PNGs by relative path instead of embedding base64
    --screenshots-dir DIR Override source folder (default: docs/screenshots)
    --out-dir DIR         Override output folder (default: docs/screenshots/framed)
"""

import argparse
import base64
import os
import sys
from pathlib import Path
from xml.sax.saxutils import escape

SLIDES = [
    (
        "01-home.png",
        {
            "en": ("Home", "At a Glance, Now Playing & horizontal favorites"),
            "pl": ("Pulpit", "At a Glance, Teraz odtwarzane i poziome ulubione"),
        },
    ),
    (
        "02-search.png",
        {
            "en": ("Search", "Bottom-up results with the #1 match above the keyboard"),
            "pl": ("Wyszukiwanie", "Wyniki od dołu — najlepszy wynik nad klawiaturą"),
        },
    ),
    (
        "03-all-apps.png",
        {
            "en": ("All apps", "Recently installed strip, themed icons & instant A–Z rail"),
            "pl": ("Wszystkie apki", "Ostatnio zainstalowane, ikony tematyczne i pasek A–Z"),
        },
    ),
    (
        "04-settings.png",
        {
            "en": ("Settings", "Warm Support card, pastel palettes & AMOLED black"),
            "pl": ("Ustawienia", "Ciepła karta wsparcia, palety pastelowe i AMOLED"),
        },
    ),
]

FONT = "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif"


def build_svg(slide_index, title, caption, image_href):
    """Return a self-contained 480x760 SVG wrapper around one screenshot."""
    prefix = "f%d" % slide_index
    return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 480 760" width="480" height="760" role="img" aria-labelledby="{p}-title {p}-desc">
  <title id="{p}-title">Typeway Launcher — {title}</title>
  <desc id="{p}-desc">{caption}. Framed real Samsung Galaxy S25 screenshot.</desc>
  <defs>
    <linearGradient id="{p}-frame" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#3b3b46"/>
      <stop offset="0.32" stop-color="#0b0b10"/>
      <stop offset="0.78" stop-color="#191920"/>
      <stop offset="1" stop-color="#44444f"/>
    </linearGradient>
    <linearGradient id="{p}-card" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#F8F6FC"/>
      <stop offset="0.55" stop-color="#F1ECF9"/>
      <stop offset="1" stop-color="#E9E2F5"/>
    </linearGradient>
    <radialGradient id="{p}-glow1" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#B38CFF" stop-opacity="0.28"/>
      <stop offset="1" stop-color="#B38CFF" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="{p}-glow2" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#7DC8FF" stop-opacity="0.2"/>
      <stop offset="1" stop-color="#7DC8FF" stop-opacity="0"/>
    </radialGradient>
    <filter id="{p}-shadow" x="-30%" y="-20%" width="160%" height="150%">
      <feDropShadow dx="0" dy="18" stdDeviation="15" flood-color="#1e1238" flood-opacity="0.3"/>
    </filter>
    <clipPath id="{p}-screen">
      <rect x="104" y="38" width="272" height="589" rx="30"/>
    </clipPath>
  </defs>
  <g font-family="{font}">
    <rect x="14" y="14" width="452" height="732" rx="34" fill="url(#{p}-card)"/>
    <circle cx="90" cy="120" r="190" fill="url(#{p}-glow1)"/>
    <circle cx="410" cy="560" r="180" fill="url(#{p}-glow2)"/>
    <rect x="14" y="14" width="452" height="732" rx="34" fill="none" stroke="#ffffff" stroke-opacity="0.65"/>

    <!-- Samsung Galaxy S25-style frame -->
    <g filter="url(#{p}-shadow)">
      <rect x="92" y="26" width="296" height="613" rx="40" fill="url(#{p}-frame)" stroke="#2b2b35" stroke-width="1"/>
      <rect x="94.5" y="28.5" width="291" height="608" rx="38" fill="none" stroke="#ffffff" stroke-opacity="0.13"/>
    </g>
    <rect x="387" y="140" width="4" height="54" rx="2" fill="#2a2a33"/>
    <rect x="387" y="212" width="4" height="34" rx="2" fill="#2a2a33"/>

    <g clip-path="url(#{p}-screen)">
      <rect x="104" y="38" width="272" height="589" fill="#141218"/>
      <image href="{href}" x="104" y="38" width="272" height="589" preserveAspectRatio="xMidYMid slice"/>
    </g>
    <rect x="104" y="38" width="272" height="589" rx="30" fill="none" stroke="#000000" stroke-opacity="0.6" stroke-width="1.5"/>
    <circle cx="240" cy="48" r="4.1" fill="#050507"/>
    <circle cx="239" cy="47" r="1" fill="#2d3c59" opacity="0.8"/>

    <!-- Localized caption -->
    <text x="240" y="681" text-anchor="middle" font-size="20" font-weight="800" letter-spacing="-0.4" fill="#1D1B20">{title}</text>
    <text x="240" y="706" text-anchor="middle" font-size="11.6" font-weight="500" fill="#5F586E">{caption}</text>
    <text x="240" y="729" text-anchor="middle" font-size="7.4" font-weight="700" letter-spacing="0.5" fill="#8A809E">TYPEWAY LAUNCHER · SOURCE-AVAILABLE — FREE FOR PERSONAL USE (ALL RIGHTS RESERVED)</text>
  </g>
</svg>
""".format(
        p=prefix,
        font=FONT,
        title=escape(title),
        caption=escape(caption),
        href=escape(image_href, {'"': "&quot;"}),
    )


def make_href(png_path, svg_dir, embed):
    if embed:
        encoded = base64.b64encode(png_path.read_bytes()).decode("ascii")
        return "data:image/png;base64," + encoded
    relative = os.path.relpath(str(png_path), str(svg_dir))
    return relative.replace(os.sep, "/")


def main(argv=None):
    repo_root = Path(__file__).resolve().parent.parent
    parser = argparse.ArgumentParser(
        description="Wrap real Typeway screenshots in S25-style SVG frames with EN/PL captions.",
    )
    parser.add_argument(
        "--lang",
        choices=("both", "en", "pl"),
        default="both",
        help="Caption language(s) to generate (default: both).",
    )
    parser.add_argument(
        "--screenshots-dir",
        default=str(repo_root / "docs" / "screenshots"),
        help="Folder containing 01-home.png .. 04-settings.png.",
    )
    parser.add_argument(
        "--out-dir",
        default=str(repo_root / "docs" / "screenshots" / "framed"),
        help="Output folder for framed SVGs.",
    )
    parser.add_argument(
        "--link",
        action="store_true",
        help="Reference PNGs with relative href instead of embedding base64 data URIs.",
    )
    args = parser.parse_args(argv)

    screenshots_dir = Path(args.screenshots_dir).resolve()
    out_dir = Path(args.out_dir).resolve()
    languages = ("en", "pl") if args.lang == "both" else (args.lang,)

    missing = [name for name, _ in SLIDES if not (screenshots_dir / name).is_file()]
    if missing:
        print("Missing screenshot file(s) in %s:" % screenshots_dir)
        for name in missing:
            print("  - %s" % name)
        print("")
        print("Drop real Samsung Galaxy S25 screenshots with those exact names into")
        print("docs/screenshots/ and run this command again:")
        print("  python3 scripts/frame_screenshots.py")
        return 1

    written = []
    for lang in languages:
        lang_dir = out_dir / lang
        lang_dir.mkdir(parents=True, exist_ok=True)
        for index, (filename, titles) in enumerate(SLIDES):
            png_path = screenshots_dir / filename
            title, caption = titles[lang]
            href = make_href(png_path, lang_dir, embed=not args.link)
            svg = build_svg(index, title, caption, href)
            out_name = Path(filename).with_suffix(".svg").name
            out_path = lang_dir / out_name
            out_path.write_text(svg, encoding="utf-8")
            written.append(out_path)

    print("Generated %d framed SVG(s):" % len(written))
    for path in written:
        try:
            shown = path.relative_to(repo_root)
        except ValueError:
            shown = path
        print("  %s" % shown)
    print("")
    print("Embed PNGs in README.md / README.pl.md from docs/screenshots/framed/<lang>/ when ready.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
