# Screenshots & Mockups

Typeway ships with four crisp vector UI mockups in [`../assets/mockups/`](../assets/mockups/)
(and a wide [`../assets/showcase-strip.svg`](../assets/showcase-strip.svg) strip) so the READMEs
and the GitHub Pages showcase always look complete out of the box.

| Mockup file | Screen | Description |
| --- | --- | --- |
| `01-home.svg` | Home | At a Glance clock/date/weather, Now Playing strip, transparent swipeable widget stack with dots, horizontal favorites, search bar and keyboard hint |
| `02-search.svg` | Search | Bottom-up results with the #1 Flashlight quick action anchored above the search bar/keyboard, `↵` highlight and remaining results stacked upward |
| `03-all-apps.svg` | All apps | Recently installed strip, Material You themed icons, wide A–Z rail and floating `M` letter bubble |
| `04-themes.svg` | Settings | Warm pastel-yellow Support card, Material You + six pastel palette swatches, Monochrome and AMOLED true black toggle |

## Drop in Real Samsung Galaxy S25 Screenshots

When you are ready to replace the mockups with real device captures, save four PNGs in this
folder using these exact filenames:

| File | Screen | What to capture |
| --- | --- | --- |
| `01-home.png` | Home | At a Glance clock/date/weather, Now Playing strip (optional), swipeable widget stack, Favorites row and search bar over the wallpaper |
| `02-search.png` | Search | Bottom-up results with the #1 match directly above the search bar/keyboard (e.g. `lat` → Flashlight) and web pills |
| `03-all-apps.png` | A–Z drawer | All apps drawer with the Recently installed strip, themed icons, alphabet rail and letter bubble |
| `04-settings.png` | Settings | Top of Settings with the warm Support card, palette swatches and AMOLED toggle |

Then generate framed SVG wrappers with localized English and Polish captions in one line:

```bash
python3 scripts/frame_screenshots.py
```

That writes self-contained framed SVGs (PNGs embedded as data URIs) to:

- `docs/screenshots/framed/en/01-home.svg` … `04-settings.svg`
- `docs/screenshots/framed/pl/01-home.svg` … `04-settings.svg`

Useful options: `--lang en`, `--lang pl`, or `--link` (reference PNGs by relative path instead of
embedding them). Run `python3 scripts/frame_screenshots.py --help` for all flags.

## Recommended Capture Settings

- **Format:** PNG, portrait, ideally **1080 × 2340** or native S25 resolution; compress lightly
  (aim for < 700 KB per file).
- **Consistency:** same device, locale, theme and wallpaper for all four shots so the set feels
  cohesive in both READMEs and the website gallery.
- **Privacy:** remove or blur personal data — contacts, phone numbers, calendar events, file
  names, notifications, Wi-Fi names, profile photos and exact locations.
- **Clean framing:** no system permission dialogs or developer overlays. The frame script adds a
  Samsung Galaxy S25-style bezel, punch-hole camera, subtle shadow and localized caption.

## Where They Appear

- **`README.md` & `README.pl.md`** currently render the four `docs/assets/mockups/*.svg` files in
  a centered responsive 4-column table. To switch to real captures, point the `<img src>` entries
  in both READMEs at `docs/screenshots/framed/en/*.svg` / `docs/screenshots/framed/pl/*.svg`.
- **GitHub Pages site (`docs/index.html`)** uses the same mockups in its Screenshots section and
  the wide `docs/assets/showcase-strip.svg` strip above the cards. Real framed captures can be
  dropped in by updating the four `img src` paths in `docs/index.html`.
- **Social preview:** export `docs/assets/social-preview.svg` to a 1280 × 640 PNG and upload it in
  GitHub **Settings → Social preview**.
