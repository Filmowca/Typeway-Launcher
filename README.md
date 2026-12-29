<div align="center">

**🇬🇧 English** &nbsp;|&nbsp; [🇵🇱 Polski](README.pl.md)

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/banner-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/banner-light.svg">
  <img src="docs/assets/banner-light.svg" alt="Typeway Launcher — Fast, private, keyboard-first Android launcher" width="100%">
</picture>

# Typeway Launcher

**Fast, private, keyboard-first Android launcher** — 100% free for personal use, with no ads, trackers or paywalls.

[![Latest release](https://img.shields.io/github/v/release/Filmowca/Typeway-Launcher?style=for-the-badge&label=Release&color=6D5BD0&logo=github&logoColor=white)](https://github.com/Filmowca/Typeway-Launcher/releases/latest)
[![Total downloads](https://img.shields.io/github/downloads/Filmowca/Typeway-Launcher/total?style=for-the-badge&label=Downloads&color=4F46E5)](https://github.com/Filmowca/Typeway-Launcher/releases)
[![Android CI](https://img.shields.io/github/actions/workflow/status/Filmowca/Typeway-Launcher/build.yml?branch=main&style=for-the-badge&label=Android%20CI&logo=githubactions&logoColor=white)](https://github.com/Filmowca/Typeway-Launcher/actions/workflows/build.yml)
[![Android 8.0+ (minSdk 26)](https://img.shields.io/badge/Android-8.0%2B%20%28minSdk%2026%29-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Filmowca/Typeway-Launcher#faq)
[![License: Free for Personal Use • All Rights Reserved](https://img.shields.io/badge/License-Free%20for%20Personal%20Use%20%E2%80%A2%20All%20Rights%20Reserved-EBD071?style=for-the-badge&labelColor=3D2E00)](LICENSE)

[🌐 Live Interactive Demo](https://Filmowca.github.io/Typeway-Launcher/) &nbsp;·&nbsp; [🎬 Promo Video](#promo-video) &nbsp;·&nbsp; [⬇️ Download](#download) &nbsp;·&nbsp; [✨ Features](#features) &nbsp;·&nbsp; [🔒 Privacy](#privacy) &nbsp;·&nbsp; [📄 Privacy Policy](PRIVACY_POLICY.md) &nbsp;·&nbsp; [❓ FAQ](#faq) &nbsp;·&nbsp; [☕ Support](#support)

</div>

---

<a id="download"></a>

## ⬇️ Download & Updates

<p align="center">
  <a href="https://Filmowca.github.io/Typeway-Launcher/">
    <img src="https://img.shields.io/badge/%E2%96%B6%20Live%20Interactive%20Demo%20%26%20Download%20Page-Filmowca.github.io%2FTypeway--Launcher-6D5BD0?style=for-the-badge&logo=githubpages&logoColor=white" alt="Open the live interactive Typeway demo and download page">
  </a>
  &nbsp;
  <a href="https://github.com/Filmowca/Typeway-Launcher/releases/latest">
    <img src="https://img.shields.io/badge/Download%20latest%20APK-GitHub%20Releases-4F46E5?style=for-the-badge&logo=github&logoColor=white" alt="Download the latest Typeway APK from GitHub Releases">
  </a>
</p>

> **🌐 Live Interactive Demo & Download Page:** **[Filmowca.github.io/Typeway-Launcher](https://Filmowca.github.io/Typeway-Launcher/)** — try the playable phone simulator, switch pastel palettes, preview AMOLED and grab the latest signed APK in one place.

Get the signed **`typeway-v<version>-github-release.apk`** from the [latest GitHub Release](https://github.com/Filmowca/Typeway-Launcher/releases/latest) for your phone.

- **Direct APK install** — download the signed release APK, allow installation from your file manager or browser, open it and choose **Typeway** as your default Home app. You can switch your default launcher at any time in Android settings.
- **Built-in In-App Updater** — open **Typeway Settings → Backup & Updates → Check for updates → Download & install update**. The GitHub edition strictly selects the signed `-github-release.apk` asset (falling back to legacy `-release.apk`, ignoring `-galaxy-*`, `-unsigned.apk` and preferring release over debug), verifies the download, opens Android's package installer and guides you through the "Install unknown apps" permission if needed.
- **Samsung Galaxy Store edition** — the `galaxy` flavor keeps the same `com.typeway.launcher` package and signing key, disables and hides the in-app GitHub updater, never declares `REQUEST_INSTALL_PACKAGES`, and delivers updates through the Galaxy Store. Backup & Restore, weather, all launcher features and the voluntary Support card remain available. See [`store/galaxy/README.md`](store/galaxy/README.md).
- **Obtainium support** — paste `https://github.com/Filmowca/Typeway-Launcher` into [Obtainium](https://github.com/ImranR98/Obtainium) to track GitHub Releases automatically.
- **Fallback builds** — if a release is built without signing secrets, a `-debug.apk` fallback is published instead. Signed release builds are recommended so each update installs cleanly over the previous one.

> **Current source version:** `1.2.1` (`versionCode = 16`) · Android 8.0+ (`minSdk 26`) · `targetSdk 35`

---

<a id="promo-video"></a>

## 🎬 Promotional Video

<p align="center">
  <a href="https://Filmowca.github.io/Typeway-Launcher/#video">
    <img src="https://img.shields.io/badge/%E2%96%B6%20Watch%20Promo%20Video-Typeway%20Website-6D5BD0?style=for-the-badge&logo=githubpages&logoColor=white" alt="Watch the Typeway Launcher promo video on the website">
  </a>
  &nbsp;
  <a href="docs/assets/typeway-promo-en.mp4">
    <img src="https://img.shields.io/badge/Direct%20MP4%20(1080%C3%971920)-docs%2Fassets%2Ftypeway--promo--en.mp4-4F46E5?style=for-the-badge&logo=github&logoColor=white" alt="Open or download the vertical MP4 promo video">
  </a>
</p>

> Watch the vertical 9:16 promo tour directly in the embedded player on **[Filmowca.github.io/Typeway-Launcher/#video](https://Filmowca.github.io/Typeway-Launcher/#video)** (local MP4, zero YouTube trackers) or open [`docs/assets/typeway-promo-en.mp4`](docs/assets/typeway-promo-en.mp4).

---

<a id="screenshots"></a>

## 📸 Screenshots & Visual Showcase

<p align="center">
  <a href="https://Filmowca.github.io/Typeway-Launcher/">
    <img src="https://img.shields.io/badge/Open%20Live%20Interactive%20Demo%20%26%20Download%20Page-Filmowca.github.io%2FTypeway--Launcher-6D5BD0?style=for-the-badge&logo=githubpages&logoColor=white" alt="Open the live interactive Typeway demo and download page">
  </a>
</p>

<p align="center">
  <img src="docs/assets/showcase-strip.svg" alt="Typeway Launcher showcase strip — four real app screenshots: Home, bottom-up search, All apps A–Z drawer and the Material You Now Playing card" width="100%">
</p>

<table align="center">
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/framed/en/01-home.svg" alt="Typeway Home with At a Glance clock and weather, horizontal favorites, search bar and SwiftKey keyboard" width="100%">
      <br><sub><b>🏠 Home</b><br>At a Glance, horizontal favorites,<br>search bar &amp; SwiftKey keyboard</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/framed/en/02-search.svg" alt="Typeway bottom-up search with Maps, Metrolist, MindMylo and Messenger matched above the search bar and keyboard" width="100%">
      <br><sub><b>🔎 Spotlight search</b><br>Bottom-up results with web pills<br>&amp; #1 match above the keyboard</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/framed/en/03-all-apps.svg" alt="Typeway All apps drawer with Most used strip, crisp app icons, A–Z alphabetical list and alphabet rail" width="100%">
      <br><sub><b>🔤 All apps</b><br>Most used strip, crisp icons<br>&amp; instant A–Z rail</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/framed/en/04-now-playing.svg" alt="Typeway Home with Material You Now Playing media card above horizontal favorites" width="100%">
      <br><sub><b>🎵 Now Playing</b><br>Material You media card integrated<br>above your favorites</sub>
    </td>
  </tr>
</table>

<p align="center"><sub>Real Typeway app screenshots framed as crisp SVGs (EN &amp; PL in <code>docs/screenshots/framed/</code>). Regenerate them with <code>python3 scripts/frame_screenshots.py</code> (see <a href="docs/screenshots/README.md"><code>docs/screenshots/README.md</code></a>).</sub></p>

---

<a id="features"></a>

## ✨ Features

### ⌨️ Keyboard-First Bottom-Up Search

- **Best match right above the keyboard** — the bottom-up results list keeps the #1 app, exact quick action, calculator result or web search fallback at thumb height, highlighted with a discreet `↵` Enter hint. Enter/Search launches the top result.
- **Smart local matching** — Polish and common Latin diacritics (`zabka` → `Żabka`, `lodz` → `Łódź`), prefix and word-prefix matches, acronyms (`yt`, `gm`), Damerau-Levenshtein typo tolerance, ordered-subsequence matching and deterministic ranking.
- **Local frecency ranking** — time-decayed launch frequency plus recent search picks, stored only on-device.
- **Custom aliases & hidden apps** — add comma-separated aliases/tags (e.g. `bank, przelew`) and hide apps from search. Reveal hidden apps with a custom secret phrase (default `#tajne`, clearable to disable) and optional biometric/device-credential lock.
- **Offline calculator, units, currency, notes & timers** — safe math expressions (`12*(3+4)`, `^`, `%`, comma decimals), length/mass/temperature conversions (`50 km to mi`, `25 c na f`), opt-in currency conversion (`100 usd pln`, cached ECB / Frankfurter rates), instant local quick notes (`+buy milk`, `notes` / `notatki`), and inline timer/alarm creation (`timer 5m`, `alarm 7:30`). Tap or press Enter to copy or execute.
- **Search bangs, in-app shortcuts & browser URLs** — jump straight into searches with `!g`, `!yt`, `!m`, `!w`, `!gh` (plus your own custom bangs), search native Android app shortcuts directly, and pin custom browser/web URL shortcuts (including browser "Add to Home screen").
- **Spotlight quick system actions** — flashlight (zero-permission `CameraManager.setTorchMode` toggle with live ON/OFF badge), Wi-Fi, Bluetooth, battery, sound & volume, display & brightness, apps and phone system settings, matched in Polish and English.
- **Opt-in universal sources** — **Contacts** (fuzzy name + phone-digit search, up to 4 results with inline Call / SMS / WhatsApp, memory-only cache), **Calendar events** (search upcoming local events directly in spotlight) and **Local Files** (SAF selected folders or all-files mode, max 4 levels / 3,000 files, file-type icons, parent folder, size, opened via SAF or `FileProvider`).
- **Web fallback** — DuckDuckGo, Google, Startpage, Brave Search or Off; a web search row sits above local results or at index `0` when nothing matches locally.

### 🏡 Calm Home Screen & At a Glance

- **True wallpaper-first Home** — transparent window over your wallpaper with a single configurable black scrim (0–70%, default 30%); Settings, pickers and bottom sheets stay crisp, opaque Material 3 surfaces.
- **Seamless inline At a Glance** — large clock, localized date, weather icon and temperature on one line with independently tappable segments, plus the next 1–2 local calendar events in the next 48 hours.
- **Typography & alignment** — Home text color (Auto with wallpaper luminance adaptation / Light / Dark), left or centered At a Glance alignment, and four clock font weights (Light, Regular, Medium, Bold).
- **Weather your way** — built-in **Open-Meteo** with manual city search (no location permission needed), **MET Norway** Locationforecast 2.0 compact, or **mi. Weather** widget-only mode; optional coarse location; local cache with 30-minute refresh TTL and offline fallback.
- **Unified media & widget panel** — one transparent left-right `HorizontalPager` combines a polished **Material You Now Playing card** with your native Android `AppWidgetHost` widgets (no vertical list, no standalone strip under the clock). The media card keeps a crisp dedicated ~104 dp height, shows 56 dp album art (safely downsampled to ~128 px), title, artist, thin progress bar, previous/next and an animated expressive play/pause button; tapping anywhere on the card body opens the playing app reliably on Android 14/15/16 (foreground-Activity `PendingIntent` BAL mode + launch-intent + `LauncherApps` profile fallbacks). Pager pages appear only when relevant, so the panel reserves 0 dp when neither media nor widgets are present.
- **Per-widget heights & smooth swipes** — every widget keeps its own height, with smart defaults derived from provider metadata (92–220 dp) and independent **Compact / Medium / Large / XL** chips (92 / 136 / 184 / 236 dp) in **Settings → Home Screen & Widgets → Widgets** alongside reorder/remove. Swiping animates smoothly between page heights, always clamped inside the measured vertical budget so neither Favorites nor the Search bar ever clip. Legacy widgets without an individual height fall back to the previous global setting.
- **Lower, closer-to-apps placement** — choose **Above Favorites** or **Below Favorites** (default: below, directly under your apps near the search bar) in **Settings → Home Screen & Widgets**, alongside the legacy fallback height, widget reorder/remove and add-widget controls.
- **Zero-clipping height-aware layout** — `BoxWithConstraints` above the search bar + IME guarantees the search bar, Favorites (1 or 2 rows), compacted At a Glance and the clamped media & widget panel never overlap or clip.
- **Horizontal favorites, folders & text-only dock** — frameless dock anchored above the search bar with 1 or 2 fully intact rows (`LazyHorizontalGrid`), horizontal scrolling, a tiny overflow indicator, configurable icon size (32–56 dp), 4/5/6 columns, labels on/off, compact pills, or a minimalist **Text-only** mode. Folders open a Material 3 sheet with quick launch and inline editing; long-press menus surface native App Shortcuts, one-tap pinning, per-app usage alerts, rename/custom icon and direct Uninstall.
- **Home rotation lock & adaptive landscape** — keep Home locked to portrait by default or turn off the lock for an adaptive two-pane landscape layout on phones and foldables/tablets.
- **Gentle first-run onboarding** — skippable 3-step guide (welcome + default launcher, starter favorites picker, optional Open-Meteo city), replayable from Settings → About Typeway.
- **Standalone "Typeway Settings" app icon** — open Settings from any Android app drawer, the APK installer's Open button, Typeway search (`settings` / `ustawienia`) or the A–Z drawer.

### 🎨 Material You, Pastels & Customization

- **Material You + handcrafted palettes** — Android 12+ dynamic wallpaper colors by default, plus 6 pastel palettes (**Sage, Lavender, Peach, Sky, Sand, Blush**) and a crisp **Monochrome** scheme, each with WCAG-friendly light and dark variants.
- **Appearance controls** — App theme (System / Light / Dark), **AMOLED True Black** mode with pure black backgrounds and deepened containers, localized circular palette swatches with active checkmarks.
- **External Android icon packs** — supports standard `appfilter.xml` packs discovered through ADW, Nova, Go, LauncherPro and TeslaUnread theme intents, parsed from `res/xml` or `assets/`, with LRU-cached icons, package fallbacks and automatic reversion when a pack is uninstalled.
- **Material You themed icons** — on Android 13+, apps with a monochrome adaptive-icon layer are tinted with the active palette's `primaryContainer` / `onPrimaryContainer`; other apps keep their normal icon.
- **Adaptive icon shapes, custom app names/icons & frosted glass** — mask adaptive icons to Circle, Squircle, Rounded Square, Teardrop or Pebble, rename any app or assign a custom icon, and enable subtle Android 12+ real window frosted-glass blur on the search bar and sheets.
- **Notification badges, mindful pause & usage alerts** — optional live notification count badges on app icons, a calm 3–5 s breathing pause overlay before opening selected distracting apps, and opt-in per-app **Usage Time Notifications** firing after **5, 15, 30 and 60 minutes** of foreground use.
- **Multi-profile, Samsung Dual Messenger & Android 15+ badges** — enumerates all `UserManager` profiles, applies work-profile / cloned-app badges, shows clear badges for Android 15+ archived/suspended apps, stores profile-aware keys (`#user:<serial>`), and launches apps, shortcuts and favorites on the exact profile — while existing favorites, aliases and backups remain backward compatible.

### 🖐️ One-Handed Ergonomics & Data Ownership

- **One-handed gestures & Favorite swipe-up** — swipe down on idle Home for notifications, swipe up for A–Z, optional **double-tap to lock** (Android 9+ via Accessibility), customizable **Home swipe left / swipe right** actions, and optional **swipe up on any Favorite icon** to launch a secondary app or action.
- **Calm categorized Settings** — a clean hub with seven focused sub-screens grouped into *Personalization & Experience* (Appearance & Colors, Home Screen & Widgets, Search & Keyboard, App List (A–Z) & Hidden Apps) and *System & App* (Gestures & Permissions, Backup & Updates, About Typeway), unified typography, AMOLED-friendly cards (`#121212`), dynamic one-line summaries, deep links from Snackbars/update banners, and Android 15/16 **Restricted Settings** accessibility guidance with one-tap **Open Typeway App Info**.
- **Fast A–Z drawer & automatic categories** — starts immediately at the first alphabetical section with optional automatic category filter tabs (*All, Social, Games, Media, Tools, Finance, Productivity, System*); instant zero-slop alphabet rail (44 dp standard / 58 dp large touch zone, 10 dp edge breathing room, nearest-section snapping, floating letter bubble, crisp `CLOCK_TICK` haptics, right/left side setting) with a bottom `★` quick-jump anchor; swipe-up-to-open gesture. The optional **Recently installed** (default) or **Most used** section (5–8 apps) lives at the very bottom below **Z** with A–Z-style header, subtle divider, install-date subtitles and the same long-press menu. Every A–Z row supports long-press for the complete shared app menu (shortcuts, favorites, folders, aliases, rename/icon, usage alerts, hide, app info and **Uninstall** for non-system apps), updating the list live. Opening the A–Z drawer **always** clears search focus and dismisses any third-party keyboard until you return to Home.
- **Keyboard ergonomics** — auto-focus keyboard on resume, configurable hide/show behavior, hide while scrolling results, automatic keyboard dismissal in the A–Z drawer (search focus suppressed while open), clear-search-on-app-launch toggle, Enter-launches-top-result toggle and system Home-button action that always closes overlays and by default resets search + raises the keyboard (or Open A–Z Drawer / Nothing).
- **Gentle voluntary support reminder** — a warm pastel card after 2 days (no checkbox), a second prompt after ~90 days or quarterly with **Never show again**, locale-ordered Suppi.pl / Ko-fi buttons, and a 3-second close cooldown; never shown during onboarding, search or overlays, and the opt-out travels with backups.
- **Tactile haptic feedback** — subtle `CLOCK_TICK` / `CONTEXT_CLICK` / `CONFIRM` haptics for A–Z rail letters, folder open/close, calculator copy, flashlight toggle and long-press menus, with a global toggle.
- **100% local JSON Backup & Restore** — pretty-printed versioned JSON (`"schemaVersion": 1`) via Android's Storage Access Framework (`CreateDocument` / `OpenDocument`); covers keyboard/search, appearance/home, favorites & folders, aliases/hidden apps, providers and optional usage/frecency stats. No storage permission required; device-bound widget IDs are never transferred.
- **Bilingual & private** — full English and Polish UI, zero ads, zero trackers, zero analytics, zero telemetry, zero paywalls and no cloud account.

---

<a id="privacy"></a>

## 🔒 Privacy & Permissions Transparency

Typeway is **local-first by design**. There are no ads, trackers, analytics, telemetry, cloud sync, remote config, advertising IDs or paywalls.

> **Full bilingual Privacy Policy:** [`PRIVACY_POLICY.md`](PRIVACY_POLICY.md) · [live page](https://filmowca.github.io/typeway-launcher/privacy.html)

Settings, favorites, usage/frecency, aliases, widget slots and weather cache live in local Jetpack Preferences DataStore (+ `kotlinx.serialization` JSON); contacts and file indexes are memory-only; Android cloud backup is disabled (`allowBackup="false"`).

Network access is used only for features you choose to enable or trigger: weather (Open-Meteo / MET Norway), manual city search, and manual GitHub update checks/downloads. Sensitive runtime permissions are requested **only** when you enable the matching feature in Settings — never at startup.

| Permission | Required / Opt-In | Exact on-device purpose |
| --- | --- | --- |
| `QUERY_ALL_PACKAGES` | **Required** | Lists installed launchable apps, labels, icons, shortcuts and external icon packs across user profiles so they appear in search, favorites and the A–Z drawer. Never uploaded. |
| `INTERNET` | **Required** (online features only) | Fetches Open-Meteo / MET Norway weather and city search results when weather is enabled, cached ECB / Frankfurter currency rates when currency conversion is enabled, and checks/downloads GitHub release updates when you tap **Check for updates**. No ads or analytics endpoints. |
| `REQUEST_INSTALL_PACKAGES` | **Opt-In** (`github` flavor only) | Hands a user-downloaded update APK to Android's package installer. Android separately asks you to allow "Install unknown apps" for Typeway. Never declared in the Galaxy Store flavor. |
| `REQUEST_DELETE_PACKAGES` | **Required** (normal; system confirmation) | Launches Android's system uninstall dialog when you tap **Uninstall** in an app's long-press menu. Android always asks for explicit user confirmation. |
| `SET_ALARM` | **Required** (normal; no runtime prompt) | Passes inline `timer` and `alarm` search commands directly to your system Clock app. |
| `READ_CALENDAR` | **Opt-In** | Reads local calendar events for At a Glance (next 48 hours) and optional calendar search. Requested only when enabled; events are never uploaded or persisted by Typeway. |
| `ACCESS_COARSE_LOCATION` | **Opt-In** | Reads coarse device location for automatic weather only when **My location** is selected; sent only as coordinates to the chosen weather provider. Manual city search needs no location permission. |
| `READ_CONTACTS` | **Opt-In** | Searches local contacts by fuzzy name and phone digits with inline Call / SMS / WhatsApp actions. Requested only when **Search Contacts** is enabled; contacts are cached in memory only. |
| `POST_NOTIFICATIONS` | **Opt-In** (Android 13+) | Posts local on-device alerts for optional per-app **Usage Time Notifications** (5, 15, 30 and 60 min). Requested only when you enable usage reminders. |
| `PACKAGE_USAGE_STATS` | **Opt-In** (system Usage Access) | Measures foreground time for apps where you explicitly enabled **Usage Time Notifications**. Never stored off-device or uploaded. |
| `USE_BIOMETRIC` | **Required** (normal install-time; no runtime prompt) | Enables Android's framework `BiometricPrompt` for the optional hidden-apps biometric/device-credential lock. Authentication and biometric data stay inside Android's system prompt; the protection is off by default. |
| `MANAGE_EXTERNAL_STORAGE` | **Opt-In** | Powers the **All local files** search mode (direct GitHub APK build) only after you select it and grant access in system settings. Indexes up to 4 directory levels / 3,000 files in memory, skipping hidden dot-folders and `Android/`. SAF **Selected folders** mode requires no broad storage permission. |
| `READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`) | **Opt-In** | Legacy storage permission for **All local files** mode on Android 8–12 (API 26–32). Not requested on Android 13+. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | **Opt-In** (system Notification Access) | Guards `TypewayNotificationListenerService`; you must grant Notification Access in system settings. Used for the optional **Now Playing** media controls (`MediaSessionManager` active sessions) and in-memory notification badge counts per package. Notification content is never stored or uploaded. |
| `BIND_ACCESSIBILITY_SERVICE` | **Opt-In** (system Accessibility settings) | Guards `TypewayAccessibilityService` for reliable swipe-down notification-shade expansion (`GLOBAL_ACTION_NOTIFICATIONS`) and optional lock-screen / notification-shade gestures. Declared with `canRetrieveWindowContent="false"` — Typeway never reads screen content. |

> **No `CAMERA` permission is declared:** the flashlight quick action toggles the rear torch with `CameraManager.setTorchMode()` (zero camera permission on Android 6+). Backup & Restore uses SAF, so no storage permission is needed for backups.

---

<a id="faq"></a>

## ❓ FAQ

**Is Typeway really free?**
Yes — 100% free for personal, non-commercial use with every feature unlocked. There are no ads, trackers, analytics, paywalls or "Pro" tiers. Optional support links are the only monetization-adjacent element.

**What does Source-Available mean?**
Typeway is **Source-Available — Free for Personal Use (All Rights Reserved)**. The source code is published publicly strictly for privacy and security transparency and inspection; copying, modifying, redistributing, creating clones/derivatives or commercial use requires prior written permission from Filmowca. See [`LICENSE`](LICENSE).

**Which Android versions are supported?**
Android 8.0+ (`minSdk 26`) with `compileSdk 35` / `targetSdk 35`. Material You dynamic wallpaper colors require Android 12+; Material You themed icons require Android 13+; the primary target device is Samsung Galaxy S25 / Android 15+.

**Does Typeway collect any data?**
No. There is no telemetry, analytics, crash reporting, advertising ID or cloud account. All app data stays in local DataStore/JSON; network requests happen only for weather (when enabled) and manual update checks/downloads.

**How do updates work?**
GitHub Actions runs unit tests and builds both distribution flavors automatically. When signing secrets are configured, a signed `typeway-v<version>-github-release.apk` is attached to the GitHub Release and a signed `typeway-v<version>-galaxy-release.apk` is uploaded as the `typeway-v<version>-galaxy-store-apk` Actions artifact for Samsung Seller Portal; otherwise a GitHub debug fallback is uploaded. The in-app updater in **Settings → Backup & Updates** (GitHub edition only) downloads the signed `-github-release.apk` asset and hands it to Android's package installer. The Galaxy Store edition has no in-app APK updater and updates through the Galaxy Store. [Obtainium](https://github.com/ImranR98/Obtainium) is supported too.

**Why does Typeway ask for permissions?**
Only features that need a permission ask for it, at the moment you enable them. Calendar, Contacts, coarse Location, Files and Notification/Accessibility services are opt-in; see the table above for the exact on-device purpose of every permission.

**Does it work with Work Profile and Samsung Dual Messenger?**
Yes. Apps from all available user profiles are listed with work/cloned badges, launch and shortcuts target the exact profile, and favorites/aliases/hidden-app keys remain backward compatible with older local data and backups.

**What is the current version?**
Source version **`1.2.1`** (`versionCode = 16`). The Latest Release badge at the top always reflects the newest published GitHub Release.

---

<a id="support"></a>

## ☕ Support the Project

Typeway is 100% free with zero ads or paywalls. If it makes your day easier, you can buy me a coffee — thank you!

<p align="center">
  <a href="https://suppi.pl/filmowca">
    <img src="https://img.shields.io/badge/Suppi.pl%20%28PL%29-Wspieraj%20projekt-EBD071?style=for-the-badge&labelColor=3D2E00" alt="Suppi.pl (PL) — support Typeway">
  </a>
  <a href="https://ko-fi.com/filmowca">
    <img src="https://img.shields.io/badge/Ko--fi%20%28Global%29-Buy%20me%20a%20coffee-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white" alt="Ko-fi (Global) — buy me a coffee">
  </a>
</p>

---

<a id="license"></a>

## 📄 License & Transparency

**Typeway Launcher — Source-Available — Free for Personal Use (All Rights Reserved).**
Copyright (c) 2026 Filmowca. All rights reserved.

- ✅ **Free for personal use** — download, install and use the compiled application for personal, non-commercial purposes with every feature unlocked.
- 👀 **Source for transparency** — the source code is published publicly strictly for privacy and security transparency and inspection.
- 🚫 **Prior written permission required** — copying, duplicating, modifying, redistributing, republishing, mirroring, creating derivative works/forks/clones or any commercial use of the source code or binaries is prohibited without prior written permission from Filmowca.
- ⚖️ **All Rights Reserved** — this is a source-available, proprietary license. No rights are granted except those expressly stated in [`LICENSE`](LICENSE).

The full binding terms are in [`LICENSE`](LICENSE). Third-party libraries (AndroidX, Jetpack Compose, Material 3, Kotlin, kotlinx.serialization) remain under their respective licenses.

---

## 🙏 Credits & Acknowledgements

- **[Kotlin](https://kotlinlang.org/)** — modern, concise JVM/Android language.
- **[Jetpack Compose](https://developer.android.com/jetpack/compose)** & **[Material 3](https://m3.material.io/)** — declarative UI and Material You design system.
- **[Open-Meteo](https://open-meteo.com/)** — free, privacy-friendly weather forecast and geocoding APIs (no API key).
- **[MET Norway](https://www.met.no/)** — Locationforecast 2.0 compact weather API.
- **[mi. Weather](https://github.com/mi-app-hub/mi-weather)** — inspiration and integration target for weather/At a Glance; huge thanks to the mi. Weather project.
- **[AndroidX](https://developer.android.com/jetpack/androidx)**, **Preferences DataStore** and **[kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization)** — local storage, lifecycle and JSON persistence.

---

## 🛠️ Build & Tech

- **Language / UI:** Kotlin, Jetpack Compose, Material 3 (single Activity UI + standalone Settings activity).
- **State & storage:** Coroutines + `StateFlow`, Preferences DataStore, `kotlinx.serialization` JSON; no Room/KSP, no DI framework, no navigation library.
- **SDK:** `compileSdk 35`, `minSdk 26` (Android 8.0+), `targetSdk 35`; Java/Kotlin target 17.
- **Release build:** R8 minification + resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`); signed via `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` or Gradle properties.
- **Tests:** JVM unit tests under `app/src/test/java/...` covering search/fuzzy matching, calculator, contacts/files, appearance/theme resolution, search ordering, quick actions, backup round-trip and legacy compatibility.

```bash
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
```

Requires JDK 17 and Android SDK Platform 35 + Build-Tools; CI uses Gradle 8.11.1 via `gradle/actions/setup-gradle@v4` and the checked-in wrapper (`./gradlew`).

<div align="center">

**Made with ❤️ for a calmer, faster, more private phone.**

</div>
