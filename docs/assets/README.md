# Brand & README Assets

Lightweight vector assets used by the GitHub repository page, READMEs and GitHub Pages showcase
(no external fonts or CDN dependencies; real screenshots are embedded as data URIs inside the
generated SVG showcases):

| File | Purpose |
| --- | --- |
| `banner-light.svg` | Adaptive README hero banner for GitHub light theme (`1200 × 360`) |
| `banner-dark.svg` | Adaptive README hero banner for GitHub dark theme (`1200 × 360`) |
| `social-preview.svg` | Source card for GitHub **Settings → Social preview** (`1280 × 640`) |
| `showcase-strip.svg` | Wide sharing/hero strip with four real Typeway app screens: Home, Search, All apps and Now Playing (`1280 × 540`) |

The four framed per-screen showcase SVGs live in
[`../screenshots/framed/en/`](../screenshots/framed/en/) and
[`../screenshots/framed/pl/`](../screenshots/framed/pl/). They are generated from the real
device captures in [`../screenshots/`](../screenshots/) together with `showcase-strip.svg` by:

```bash
python3 scripts/frame_screenshots.py
```

## Social Preview Export

Export `social-preview.svg` to a **1280 × 640 PNG** (for example with Inkscape, rsvg-convert or a
browser screenshot) and upload it under **GitHub repository → Settings → Social preview**.
`showcase-strip.svg` is ready to share as a wide preview image directly.

The SVGs use system sans-serif font stacks and simple shapes so they render reliably without
embedded fonts or external resources. Colors follow Typeway's Material You palette: indigo/violet
`#4F46E5 → #7C3AED`, warm yellow `#FFC857`, and soft pastel accents (Sage, Lavender, Peach, Sky,
Sand, Blush).
