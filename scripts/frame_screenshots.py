#!/usr/bin/env python3
"""Frame real Typeway screenshots for the GitHub READMEs and the showcase site.

Standard library only. The repository ships real device screenshots in docs/screenshots/:
    01-home.jpg, 02-search.jpg, 03-all-apps.jpg, 04-now-playing.jpg
(.png files with the same base names are also supported.)

Run one command from the repo root:
    python3 scripts/frame_screenshots.py

By default it embeds the screenshots as data URIs inside crisp S25-style SVG frames and writes
both English and Polish captions to:
    docs/screenshots/framed/en/01-home.svg ... 04-now-playing.svg
    docs/screenshots/framed/pl/01-home.svg ... 04-now-playing.svg

It also regenerates the wide docs/assets/showcase-strip.svg used in the READMEs and website.

Options:
    --lang en|pl|both     Output language(s), default: both
    --link                Reference source images by relative path instead of embedding base64
    --screenshots-dir DIR Override source folder (default: docs/screenshots)
    --out-dir DIR         Override framed output folder (default: docs/screenshots/framed)
    --strip-out FILE      Override the generated showcase strip path
    --no-strip            Skip regenerating docs/assets/showcase-strip.svg
"""

import argparse
import base64
import os
import sys
from pathlib import Path
from xml.sax.saxutils import escape

SLIDES = [
    (
        "01-home",
        {
            "en": ("Home", "At a Glance, horizontal favorites, search bar & SwiftKey keyboard"),
            "pl": ("Pulpit", "At a Glance, poziome ulubione, pasek wyszukiwania i klawiatura SwiftKey"),
        },
        "Home",
    ),
    (
        "02-search",
        {
            "en": ("Search", "Bottom-up results with the #1 match right above the keyboard"),
            "pl": ("Wyszukiwanie", "Wyniki od dołu — najlepszy wynik tuż nad klawiaturą"),
        },
        "Search",
    ),
    (
        "03-all-apps",
        {
            "en": ("All apps", "Most used strip, crisp app icons & instant A–Z alphabet rail"),
            "pl": ("Wszystkie apki", "Pasek Najczęściej używane, ikony aplikacji i pasek A–Z"),
        },
        "All apps",
    ),
    (
        "04-now-playing",
        {
            "en": ("Now Playing", "Material You media card integrated above your favorites"),
            "pl": ("Teraz odtwarzane", "Karta multimedialna Material You zintegrowana nad ulubionymi"),
        },
        "Now Playing",
    ),
]

SUPPORTED_EXTENSIONS = (".jpg", ".jpeg", ".png")
FONT = "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif"


def find_source(folder, base_name):
    for extension in SUPPORTED_EXTENSIONS:
        candidate = folder / (base_name + extension)
        if candidate.is_file():
            return candidate
    return None


def mime_for(path):
    suffix = path.suffix.lower()
    if suffix == ".png":
        return "image/png"
    return "image/jpeg"


def build_svg(slide_index, title, caption, image_href):
    """Return a self-contained 480x760 SVG wrapper around one real screenshot."""
    prefix = "f%d" % slide_index
    return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 480 760" width="480" height="760" role="img" aria-labelledby="{p}-title {p}-desc">
  <title id="{p}-title">Typeway Launcher — {title}</title>
  <desc id="{p}-desc">{caption}. Framed real Typeway app screenshot.</desc>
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


def make_href(source_path, svg_dir, embed):
    if embed:
        payload = base64.b64encode(source_path.read_bytes()).decode("ascii")
        return "data:%s;base64,%s" % (mime_for(source_path), payload)
    relative = os.path.relpath(str(source_path), str(svg_dir))
    return relative.replace(os.sep, "/")


def build_strip_svg(phone_sources):
    """Build the wide 1280×540 showcase strip from the four real screenshots."""
    phones = []
    labels = []
    defs_clips = []
    for index, (path, label) in enumerate(phone_sources):
        x = 382 + index * 216
        y = 50
        width = 206
        height = 432
        screen_x = x + 8
        screen_y = y + 10
        screen_w = 190
        screen_h = 412
        clip_id = "strip-screen-%d" % index
        defs_clips.append(
            '    <clipPath id="%s"><rect x="%d" y="%d" width="%d" height="%d" rx="27"/></clipPath>'
            % (clip_id, screen_x, screen_y, screen_w, screen_h)
        )
        href = "data:%s;base64,%s" % (
            mime_for(path),
            base64.b64encode(path.read_bytes()).decode("ascii"),
        )
        phones.append(
            """    <g filter="url(#strip-shadow)">
      <rect x="{x}" y="{y}" width="{w}" height="{h}" rx="35" fill="url(#strip-frame)" stroke="#30303a" stroke-width="1"/>
    </g>
    <rect x="{x}" y="{y}" width="{w}" height="{h}" rx="35" fill="none" stroke="#ffffff" stroke-opacity="0.14"/>
    <g clip-path="url(#{clip})">
      <image href="{href}" x="{sx}" y="{sy}" width="{sw}" height="{sh}" preserveAspectRatio="xMidYMid slice"/>
    </g>
    <rect x="{sx}" y="{sy}" width="{sw}" height="{sh}" rx="27" fill="none" stroke="#000000" stroke-opacity="0.55" stroke-width="1.2"/>""".format(
                x=x, y=y, w=width, h=height,
                clip=clip_id, href=href,
                sx=screen_x, sy=screen_y, sw=screen_w, sh=screen_h,
            )
        )
        labels.append(
            '    <text x="%d" y="504" text-anchor="middle" font-size="11" font-weight="700" fill="#E9E3FA">%s</text>'
            % (x + width // 2, escape(label))
        )

    return """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1280 540" width="1280" height="540" role="img" aria-labelledby="strip-title strip-desc">
  <title id="strip-title">Typeway Launcher showcase strip</title>
  <desc id="strip-desc">Four real Typeway app screenshots: Home, bottom-up spotlight search, All apps A–Z drawer and the Material You Now Playing card on Home.</desc>
  <defs>
    <linearGradient id="strip-bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#120e22"/>
      <stop offset="0.48" stop-color="#1c1535"/>
      <stop offset="1" stop-color="#0e1420"/>
    </linearGradient>
    <radialGradient id="strip-glow1" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#8d6cff" stop-opacity="0.42"/>
      <stop offset="1" stop-color="#8d6cff" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="strip-glow2" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#4ec7c0" stop-opacity="0.28"/>
      <stop offset="1" stop-color="#4ec7c0" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="strip-glow3" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#ffb38a" stop-opacity="0.22"/>
      <stop offset="1" stop-color="#ffb38a" stop-opacity="0"/>
    </radialGradient>
    <linearGradient id="strip-logo" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#8b7bff"/>
      <stop offset="1" stop-color="#4f46e5"/>
    </linearGradient>
    <linearGradient id="strip-accent" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0" stop-color="#E9DDFF"/>
      <stop offset="0.55" stop-color="#CFBCFF"/>
      <stop offset="1" stop-color="#93D2F0"/>
    </linearGradient>
    <linearGradient id="strip-frame" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#3b3b46"/>
      <stop offset="0.32" stop-color="#0b0b10"/>
      <stop offset="0.78" stop-color="#191920"/>
      <stop offset="1" stop-color="#44444f"/>
    </linearGradient>
    <filter id="strip-shadow" x="-40%" y="-20%" width="180%" height="150%">
      <feDropShadow dx="0" dy="16" stdDeviation="14" flood-color="#000000" flood-opacity="0.5"/>
    </filter>
    <pattern id="strip-dots" width="22" height="22" patternUnits="userSpaceOnUse">
      <circle cx="2" cy="2" r="1" fill="#ffffff" opacity="0.055"/>
    </pattern>
{clips}
  </defs>

  <g font-family="{font}">
    <rect width="1280" height="540" fill="url(#strip-bg)"/>
    <circle cx="210" cy="110" r="260" fill="url(#strip-glow1)"/>
    <circle cx="980" cy="470" r="300" fill="url(#strip-glow2)"/>
    <circle cx="460" cy="520" r="240" fill="url(#strip-glow3)"/>
    <rect width="1280" height="540" fill="url(#strip-dots)"/>
    <rect x="0" y="538" width="1280" height="2" fill="#ffffff" opacity="0.06"/>

    <!-- Brand mark + copy -->
    <g>
      <rect x="50" y="50" width="40" height="40" rx="13" fill="url(#strip-logo)"/>
      <path d="M59 61h22v5.5H71.5V80H67V66.5H59z" fill="#ffffff"/>
      <text x="102" y="68" font-size="20" font-weight="700" letter-spacing="-0.4" fill="#ffffff">Typeway</text>
      <text x="102" y="85" font-size="10.5" font-weight="600" letter-spacing="1.8" fill="#B9A9F2">LAUNCHER</text>

      <text x="50" y="158" font-size="35" font-weight="800" letter-spacing="-1.4" fill="#ffffff">Fast, private,</text>
      <text x="50" y="200" font-size="35" font-weight="800" letter-spacing="-1.4" fill="url(#strip-accent)">keyboard-first.</text>
      <text x="50" y="242" font-size="35" font-weight="800" letter-spacing="-1.4" fill="#ffffff">Android launcher.</text>

      <text x="50" y="276" font-size="13.5" fill="#C9C2DD">100% free for personal use. No ads, no trackers,</text>
      <text x="50" y="296" font-size="13.5" fill="#C9C2DD">no paywalls — everything stays on your device.</text>

      <g font-size="11" font-weight="600">
        <rect x="50" y="320" width="102" height="27" rx="13.5" fill="#ffffff" fill-opacity="0.09" stroke="#ffffff" stroke-opacity="0.14"/>
        <circle cx="65" cy="333.5" r="4" fill="#A5CFA5"/>
        <text x="74" y="337.5" fill="#EEEAF8">Material You</text>
        <rect x="160" y="320" width="98" height="27" rx="13.5" fill="#ffffff" fill-opacity="0.09" stroke="#ffffff" stroke-opacity="0.14"/>
        <text x="209" y="337.5" text-anchor="middle" fill="#EEEAF8">Android 8.0+</text>
        <rect x="266" y="320" width="78" height="27" rx="13.5" fill="#CFBCFF" fill-opacity="0.18" stroke="#CFBCFF" stroke-opacity="0.35"/>
        <text x="305" y="337.5" text-anchor="middle" fill="#E9DDFF">v0.11.0</text>
      </g>

      <text x="50" y="394" font-size="12" font-weight="600" fill="#F0ECF8">Material You media card · Per-widget heights</text>
      <text x="50" y="414" font-size="12" fill="#B8B1CB">Bottom-up search · A–Z rail · Local backups</text>

      <rect x="50" y="452" width="12" height="12" rx="3.5" fill="#FFC857"/>
      <text x="70" y="462" font-size="11" font-weight="700" fill="#FFD98A">Source-Available — Free for Personal Use</text>
      <text x="70" y="480" font-size="11" font-weight="700" fill="#FFD98A">(All Rights Reserved) · © 2026 Filmowca</text>

      <text x="50" y="516" font-size="10" fill="#8F87A8">Android 8.0+ · v0.11.0 (versionCode 12) · Filmowca/Typeway-Launcher</text>
    </g>

    <!-- Four real app screenshots in aligned phone frames -->
{phones}
{labels}
  </g>
</svg>
""".format(
        font=FONT,
        clips="\n".join(defs_clips),
        phones="\n".join(phones),
        labels="\n".join(labels),
    )


def main(argv=None):
    repo_root = Path(__file__).resolve().parent.parent
    parser = argparse.ArgumentParser(
        description="Frame real Typeway screenshots in S25-style SVGs with EN/PL captions.",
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
        help="Folder containing 01-home.jpg/.png .. 04-now-playing.jpg/.png.",
    )
    parser.add_argument(
        "--out-dir",
        default=str(repo_root / "docs" / "screenshots" / "framed"),
        help="Output folder for framed SVGs.",
    )
    parser.add_argument(
        "--strip-out",
        default=str(repo_root / "docs" / "assets" / "showcase-strip.svg"),
        help="Output path for the wide showcase strip SVG.",
    )
    parser.add_argument(
        "--no-strip",
        action="store_true",
        help="Skip regenerating the wide showcase strip SVG.",
    )
    parser.add_argument(
        "--link",
        action="store_true",
        help="Reference source images with relative href instead of embedding base64 data URIs.",
    )
    args = parser.parse_args(argv)

    screenshots_dir = Path(args.screenshots_dir).resolve()
    out_dir = Path(args.out_dir).resolve()
    languages = ("en", "pl") if args.lang == "both" else (args.lang,)

    resolved = {}
    missing = []
    for base_name, _, _ in SLIDES:
        source = find_source(screenshots_dir, base_name)
        if source is None:
            missing.append(base_name + ".jpg/.png")
        else:
            resolved[base_name] = source
    if missing:
        print("Missing screenshot file(s) in %s:" % screenshots_dir)
        for name in missing:
            print("  - %s" % name)
        print("")
        print("Add screenshots with those base names (jpg or png) and run this command again:")
        print("  python3 scripts/frame_screenshots.py")
        return 1

    written = []
    for lang in languages:
        lang_dir = out_dir / lang
        lang_dir.mkdir(parents=True, exist_ok=True)
        for index, (base_name, titles, _) in enumerate(SLIDES):
            source = resolved[base_name]
            title, caption = titles[lang]
            href = make_href(source, lang_dir, embed=not args.link)
            svg = build_svg(index, title, caption, href)
            out_path = lang_dir / (base_name + ".svg")
            out_path.write_text(svg, encoding="utf-8")
            written.append(out_path)

    if not args.no_strip:
        strip_path = Path(args.strip_out).resolve()
        strip_path.parent.mkdir(parents=True, exist_ok=True)
        phone_sources = [
            (resolved[base_name], label)
            for base_name, _, label in SLIDES
        ]
        strip_path.write_text(build_strip_svg(phone_sources), encoding="utf-8")
        written.append(strip_path)

    print("Generated %d visual asset(s):" % len(written))
    for path in written:
        try:
            shown = path.relative_to(repo_root)
        except ValueError:
            shown = path
        print("  %s" % shown)
    print("")
    print("READMEs and the GitHub Pages showcase use docs/screenshots/framed/<lang>/*.svg.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
