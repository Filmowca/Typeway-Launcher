# Typeway Launcher

**Typeway** is a fast, lightweight, privacy-first, search-first Android home launcher built for
modern devices (primary target: Samsung Galaxy S25 / Android 15+). The keyboard is the primary
interface: your apps, contacts, local files, calculations, shortcuts and web search are always one
gesture away.

**100% Free & Source-Available (All Rights Reserved)** — every feature is unlocked free for
personal, non-commercial use. There are no ads, no trackers, no analytics, no telemetry and no
paywalls. The source code is published only for privacy and security transparency and inspection;
copying, modifying, redistributing or commercial use without written permission is prohibited. See
[`LICENSE`](LICENSE).

---

## Features

### Home screen
- **True wallpaper-first design** with a configurable wallpaper dim scrim (0–70%, default 30%);
  Settings, pickers and bottom sheets remain crisp, opaque Material 3 surfaces.
- **Seamless inline At a Glance**: large clock, localized date and weather icon + temperature on
  one line — each independently tappable — plus lightweight next calendar events.
- **Favorites & Folders** dock floating frameless above the search bar: 40 dp icons, 5 columns by
  default, configurable icon size (32–56 dp), columns (4/5/6), labels on/off, or compact pills.
  Folders open a Material 3 bottom sheet with quick launch and inline editing.
- **Native Android widgets** via `AppWidgetHost` (`HOST_ID = 1024`) below or instead of At a
  Glance, with compact/medium/tall height presets and removal from Home long-press or Settings.
- **Material You dynamic color**, Polish + English localization, edge-to-edge rendering and
  Android 13+ **Material You themed icons** (monochrome adaptive-icon layer tinted with wallpaper
  colors, standard icon fallback).
- **Standalone “Typeway Settings” app icon** (`SettingsActivity`) visible in every Android app
  drawer, the APK installer's Open button, Typeway search (try `settings` / `ustawienia`) and the
  in-launcher **A–Z drawer**.
- **Gentle first-run 3-step onboarding** (skippable): welcome + live default-launcher status,
  searchable starter-favorites picker, optional Open-Meteo city setup — replayable from
  Settings → About.
- **External Android icon packs** (`appfilter.xml` via ADW/Nova/Go/LauncherPro/TeslaUnread theme
  intents, `res/xml` or `assets/`) with cached icons across favorites, folders, search and drawer,
  automatic fallback and uninstall handling.
- **Multi-profile support**: personal and work profiles / Samsung Dual Messenger apps appear
  together with work-profile badging, exact-profile launching/shortcuts/favorites, and backward
  compatible `#user:<serial>` keys.
- **Now Playing** controls under At a Glance using existing Notification Access (no new Android
  permission): previous / play-pause / next and tap-to-open-player, toggleable in Settings → Home.
- **Permissions & Status hub** with live ON/OFF chips and one-tap deep links for default launcher,
  APK update installs, Calendar, Contacts, Local Files, Notification Access and Accessibility Service.
- **True bottom-up search results**: the #1 match, calculator result or web search fallback is
  anchored directly above the search bar & keyboard, with tonal highlight + `↵` Enter hint, quick
  system actions (flashlight, Wi-Fi, Bluetooth, battery, sound, display, apps, settings), and group
  headers above contacts/files in reverse layout.
- **Keyboard ergonomics**: hide keyboard on opening All Apps and while scrolling results, Enter opens
  the top result — all configurable in Settings → Keyboard & Search.
- **Appearance**: Material You + six pastel palettes (Sage, Lavender, Peach, Sky, Sand, Blush),
  Monochrome, System/Light/Dark theme, AMOLED true black, Home text color (Auto/Light/Dark),
  At a Glance alignment, clock font weight and tactile haptics.
- **Hidden apps quick access**: customizable secret search phrase (`#tajne` by default) with optional
  framework BiometricPrompt / device-credential protection before revealing hidden apps.
- **A–Z drawer top strip** (Recently installed / Most used / Off), A–Z alphabet rail with tactile
  ticks, and swipe-up-to-drawer gesture.

### At a Glance
- **Local calendar events** via `CalendarContract` — strictly opt-in: enable in Settings, choose
  which calendars to show and which calendar app opens on tap (ongoing + next 48 hours, refreshed
  on resume).
- **Weather** via selectable sources:
  - **Open-Meteo** (current conditions + manual city search via Open-Meteo geocoding),
  - **MET Norway** Locationforecast 2.0 compact (compliant `User-Agent`),
  - **mi. Weather widget-only** mode (hides the built-in pill and guides you to add the native
    widget),
  - or **Off** (zero network calls).
  Optional automatic coarse location, local cached last snapshot with a 30-minute refresh TTL and
  offline fallback. Tapping the weather opens **mi. Weather** automatically when installed, or a
  user-selected weather app.
- Tapping the clock opens your chosen clock app (system alarms fallback).

### Smart universal search
- **Normalization**: Polish/Latin diacritics (`zabka` → `Żabka`, `lodz` → `Łódź`), case folding,
  word/acronym matching (`yt` → YouTube, `gm` → Gmail, `mb` → mBank).
- **Typo tolerance** using Damerau-Levenshtein edit distance + ordered subsequence scoring
  (`yutube`, `spotfy`, `watsap`, `kalendaz`).
- **Local frecency ranking**: time-decayed launch frequency + recent query picks in local DataStore.
- **Custom aliases/tags** (e.g. `bank, przelew`) and **hidden apps**, editable from app long-press
  or Settings → Search & privacy.
- **Offline calculator & unit converter**: safe recursive-descent math (`+ - * × / ÷ ^ %`,
  parentheses, comma decimals) and length/mass/temperature conversions (`50 km to mi`,
  `25 c na f`, `80 kg to lb`). Tap the result card to copy it.
- **Native App Shortcuts**: up to 4 static/dynamic shortcuts at the top of app long-press sheets
  (only queried when Typeway is the default Home app).
- **Opt-in Contacts**: fuzzy name + phone digit matching with inline Call (`ACTION_DIAL`), SMS
  (`ACTION_SENDTO`) and WhatsApp (when installed) actions, plus tap to open the contact card.
- **Opt-in Local Files**: Off (default), Selected folders via SAF (zero broad permission) or All
  local files (full storage, direct GitHub APK build). Indexed strictly in memory on-device
  (max 4 levels / 3,000 files), with file-type icons, parent folder, size and `FileProvider` /
  SAF opening.
- **Web fallback pills** (Search web / Maps / Play Store) with a choice of DuckDuckGo, Google,
  Startpage, Brave Search or Off.

### Backup, privacy & extras
- **Versioned JSON Backup & Restore** (`"schemaVersion": 1`, pretty-printed) through Android's
  Storage Access Framework — no storage permission needed. Covers keyboard/search, visual/home,
  favorites & folders, aliases & hidden apps, provider/app selections and optional usage/frecency
  stats.
- **Default launcher banner**, manual GitHub release update check with **in-app APK install**
  (prefers the signed `-release.apk` asset, ignores `-unsigned.apk`, falls back to `-debug.apk`
  only when a release has no signed build; opens the system "Install unknown apps" screen when
  needed and hands the APK to the package installer via `FileProvider`), a warm collapsible
  **Support card** at the top of Settings, and **Permissions & Status** hub.
- **Home/search ergonomics**: clear search on app launch toggle, configurable system Home-button
  action (toggle keyboard / open A–Z drawer / nothing), and a searchable A–Z app drawer.
- **Strictly local storage**: Preferences DataStore + `kotlinx.serialization` JSON for settings,
  favorites, usage, aliases/hidden apps, widget slots and weather cache. No cloud sync, no Google
  Play Services, no Firebase, no ads or tracking SDKs.
- **Opt-in permissions only**: Calendar, Contacts, coarse Location and storage are requested at
  runtime only when the matching feature is enabled in Settings — never on startup.

---

## Installation

1. Open the [GitHub Releases](https://github.com/Filmowca/Typeway-Launcher/releases) page.
2. Download the latest APK asset:
   - `typeway-v<version>-release.apk` — signed with the release keystore (recommended; every
     release from the same keystore installs cleanly over the previous one, including in-app
     updates), or
   - `typeway-v<version>-debug.apk` — fallback published only when signing secrets are absent
     (signed with the Android debug key; not interchangeable with release-signed installs).
3. Allow installation from your file manager/browser if prompted, install Typeway, then press Home
   and choose **Typeway** as your default Home app.

You can also update from inside the app: **Settings → Updates → Check for updates → Download &
install update**. Typeway verifies the GitHub release APK, asks Android for "Install unknown
apps" permission if needed, and opens the system package installer.

Releases are created automatically by GitHub Actions on every push to `main` (and on `v*` tags or
manual `workflow_dispatch` runs). The workflow extracts `versionName` from
`app/build.gradle.kts` (currently `v0.7.0`), decodes the release keystore from `KEYSTORE_BASE64`,
builds and signature-verifies `app-release.apk` with `apksigner` (failing fast if it is missing,
unsigned or debug-signed), publishes `typeway-v<version>-release.apk`, and cleans up the decoded
keystore with `if: always()`. Without signing secrets it validates an unsigned release build and
publishes the debug fallback.

---

## Build & test

Requirements: JDK 17, Android SDK Platform 35 + Build-Tools, Gradle 8.11.1 (or Android Studio).

```bash
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
```

Release signing is optional and driven by environment variables or Gradle properties
(`KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`); without an existing keystore
and non-empty credentials, `assembleRelease` produces an unsigned APK (`app-release-unsigned.apk`)
so local builds keep working.

For CI, add four GitHub repository secrets:
`KEYSTORE_BASE64` (base64-encoded `.jks` keystore, e.g. `base64 -i release.jks | tr -d '\n'`),
`KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. CI uses `gradle/actions/setup-gradle@v4`
with Gradle 8.11.1 and runs `./gradlew`.

---

## Credits

- **[mi. Weather](https://github.com/mi-app-hub/mi-weather)** — the weather app Typeway integrates
  with (weather pill tap target auto-detection, widget-only mode and shared Open-Meteo / MET
  Norway backends). Huge thanks to the mi. Weather project.
- **[Open-Meteo](https://open-meteo.com/)** — free weather forecast and geocoding APIs, no API key.
- **[MET Norway](https://www.met.no/)** — Locationforecast 2.0 compact API (data licensed under
  CC BY 4.0 / NLOD; requests identify Typeway with a compliant `User-Agent`).
- **[Material Design 3 / Jetpack Compose](https://developer.android.com/jetpack/compose)** —
  AndroidX libraries used under their respective licenses.

---

## Support

Typeway is 100% free with zero ads or paywalls. If it makes your day easier, you can support its
development through:

- **[Suppi.pl (PL)](https://suppi.pl/filmowca)**
- **[Ko-fi (Global)](https://ko-fi.com/filmowca)**

Thank you!

---

## License

**Free & Source-Available — All Rights Reserved. Copyright (c) 2026 Filmowca.**

- You may download, install and use the compiled application **free of charge for personal,
  non-commercial purposes**, with all features unlocked.
- The source code is published publicly **strictly for privacy and security transparency and
  inspection**.
- Copying, duplicating, modifying, redistributing, republishing, creating derivative works/clones
  or any commercial use of the source code or binaries **without prior written permission from the
  copyright holder is prohibited**.
- This is **not** an open-source license (not GPL, MIT, Apache or similar).

Read the full terms in [`LICENSE`](LICENSE).
