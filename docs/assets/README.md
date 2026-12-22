# Brand & README Assets

Lightweight vector assets used by the GitHub repository page (no binary bloat):

| File | Purpose |
| --- | --- |
| `banner-light.svg` | Adaptive README hero banner for GitHub light theme (`1200 × 360`) |
| `banner-dark.svg` | Adaptive README hero banner for GitHub dark theme (`1200 × 360`) |
| `social-preview.svg` | Source card for GitHub **Settings → Social preview** (`1280 × 640`) |

## Social Preview Export

Export `social-preview.svg` to a **1280 × 640 PNG** (for example with Inkscape, rsvg-convert or a
browser screenshot) and upload it under **GitHub repository → Settings → Social preview**.
This makes shared links to the repository show the Typeway card on GitHub, X, Discord, Slack and
other OpenGraph consumers.

The SVGs intentionally use system sans-serif font stacks and simple shapes so they render reliably
without embedded fonts or external resources. Colors follow the Typeway palette: indigo/violet
`#4F46E5 → #7C3AED`, warm yellow `#FFC857`, and soft pastel accents (sage, lavender, peach, sky).
