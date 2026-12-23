# Screenshots & Visual Showcase

Typeway ships with real device screenshots in this folder, captured from the Android app on a
Samsung Galaxy S25:

| File | Screen | Description |
| --- | --- | --- |
| `01-home.jpg` | Home | At a Glance clock/date/weather, horizontal favorites, search bar and SwiftKey keyboard over the wallpaper |
| `02-search.jpg` | Search | Bottom-up results (`m` → Maps, Metrolist, MindMylo, Messenger), web fallback pills, highlighted `↵` match and keyboard |
| `03-all-apps.jpg` | All apps | All apps drawer with Most used strip, crisp icons, alphabetical sections and alphabet rail |
| `04-now-playing.jpg` | Now Playing | Home with the Material You Now Playing media card integrated into the panel above favorites |

## Framed SVGs for READMEs & Website

`scripts/frame_screenshots.py` wraps those captures in S25-style SVG frames with localized English
and Polish captions and writes the shared website strip:

- `docs/screenshots/framed/en/01-home.svg` … `04-now-playing.svg`
- `docs/screenshots/framed/pl/01-home.svg` … `04-now-playing.svg`
- `docs/assets/showcase-strip.svg` (1280 × 540 four-phone strip used by READMEs and GitHub Pages)

Regenerate everything from the repository root with standard-library Python only:

```bash
python3 scripts/frame_screenshots.py
```

Useful options: `--lang en`, `--lang pl`, `--link` (reference source images by relative path
instead of embedding base64 data URIs), `--no-strip`, or `--strip-out FILE`. Run
`python3 scripts/frame_screenshots.py --help` for all flags. Both `.jpg`/`.jpeg` and `.png` source
files are supported; keep the same base filenames when replacing captures.

## Replacing Captures

To refresh the showcase with new captures, replace the four JPG/PNG files here using the same base
names and rerun the script. Recommended capture settings:

- **Format:** JPG or PNG, portrait (the current captures are 923 × 2000).
- **Consistency:** same device, locale, theme and wallpaper so the four-card set feels cohesive.
- **Privacy:** remove or blur personal data — contacts, phone numbers, calendar events, file
  names, notifications, Wi-Fi names, profile photos and exact locations.
- **Clean framing:** no system permission dialogs or developer overlays; the script adds the
  S25-style bezel, rounded screen, shadow, caption and license footer.

## Where They Appear

- **`README.md` & `README.pl.md`** render `docs/assets/showcase-strip.svg` plus four framed cards
  from `docs/screenshots/framed/en/*.svg` (EN) and `docs/screenshots/framed/pl/*.svg` (PL).
- **GitHub Pages site (`docs/index.html`)** uses the same strip and `screenshots/framed/en/*.svg`
  cards in its Screenshots section with localized captions.
- **Social preview:** export `docs/assets/social-preview.svg` to a 1280 × 640 PNG and upload it in
  GitHub **Settings → Social preview**.
