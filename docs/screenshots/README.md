# Screenshots

Drop real **Samsung Galaxy S25** screenshots in this folder using these exact filenames:

| File | Screen | What to capture |
| --- | --- | --- |
| `01-home.png` | Home | At a Glance clock/date/weather, Now Playing bar (optional), Favorites dock and search bar over the wallpaper |
| `02-search.png` | Search | Bottom-up results with the #1 match directly above the search bar/keyboard, calculator or quick system action (e.g. `latarka`) and web pills |
| `03-all-apps.png` | A–Z drawer | All Apps drawer with the top strip (Recently installed / Most used) and alphabet rail |
| `04-settings.png` | Settings | Top of Settings with the warm Support card, appearance palettes/swatches or the permissions/status hub |

## Recommended Settings

- **Format:** PNG, portrait, ideally **1080 × 2340** or native S25 resolution; optimize with a PNG compressor so each file stays lightweight (aim for < 700 KB).
- **Consistency:** use the same device, locale and theme for all four shots. A light/dark pair is welcome,
  but keep the four filenames identical so both READMEs stay in sync.
- **Privacy:** remove or blur personal data — contacts, phone numbers, calendar events, file names,
  notifications, Wi-Fi names, profile photos and exact locations.
- **Showcase:** avoid system permission dialogs or developer overlays; use clean Home/Search/All apps/Settings screens.

## Where They Appear

Both `README.md` and `README.pl.md` contain a centered placeholder block and a **ready-to-use
4-column HTML table** (commented out) pointing at these exact paths:

```html
<img src="docs/screenshots/01-home.png" alt="Typeway Home screen" width="100%">
```

Once the four files are added:

1. Ensure the filenames are exactly `01-home.png`, `02-search.png`, `03-all-apps.png`, `04-settings.png`.
2. In `README.md` and `README.pl.md`, replace the placeholder `<table>` block with the commented
   ready table (uncomment it). No CSS or layout code changes are needed — GitHub renders the table
   side-by-side on desktop and scales cleanly on mobile.

The social preview card source lives at [`../assets/social-preview.svg`](../assets/social-preview.svg)
(export to a 1280 × 640 PNG and upload it in GitHub **Settings → Social preview**).
