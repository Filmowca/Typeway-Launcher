# AGENTS.md — Typeway Launcher Engineering Specification

This document is the permanent source of truth for every contributor (human or AI) working on
**Typeway Launcher**. Read it completely before changing the repository. Work strictly per
milestone and keep the app buildable and shippable at every step.

- **App name:** Typeway
- **Package / application ID:** `com.typeway.launcher`
- **Repository root:** project folder containing this file

---

## 1. Vision

Typeway is a **fast, lightweight, privacy-first, 100% Free & Open Source (FOSS)** search-first
Android launcher for modern devices (primary target: Samsung Galaxy S25 / Android 15+).

- Zero ads, zero trackers, zero analytics, zero telemetry.
- Zero paywalls and zero "Pro" tiers — **every feature is free forever**.
- The only monetization-adjacent element is a simple, optional **"Support the project"** link in
  Settings.
- The keyboard is the primary interface: fast, thumb-friendly, always one gesture away from any
  app, contact, file or calculation.

## 2. Privacy & Storage

- **Strictly local storage only:**
  - Jetpack **Preferences DataStore** for user settings.
  - **Room** database for structured local data (frecency, aliases/tags, hidden apps, favorites,
    etc. when those milestones land).
- No cloud sync, no remote config, no remote crash reporting, no advertising IDs.
- **Sensitive permissions are opt-in** — Calendar, Contacts, Files, Location, and similar
  permissions may only be declared/enabled when the user explicitly enables the corresponding
  feature in Settings, and must be requested at that moment with a clear explanation.
- Every sensitive feature must degrade gracefully when its permission is denied or revoked.
- Android cloud backup stays disabled (`allowBackup="false"`). User-initiated Backup & Restore via
  Storage Access Framework is the only export/import mechanism.

## 3. Localization

- Full **English** (`app/src/main/res/values/strings.xml`) and **Polish**
  (`app/src/main/res/values-pl/strings.xml`) string resources.
- **No hardcoded UI copy** in Kotlin or XML layouts: every label, hint, summary, content
  description, toast, error message and dialog text lives in string resources.
- Keep both languages in sync whenever copy changes. Brand name "Typeway" stays "Typeway" in both.
- Non-translatable constants (URLs, keys) use `translatable="false"`.

## 4. Design

- **Material 3 (Material You)** with **dynamic color**:
  `dynamicDarkColorScheme(context)` / `dynamicLightColorScheme(context)` on Android 12+ (API 31+),
  with clean static fallback schemes for API 26–30.
- **Edge-to-edge rendering** via `enableEdgeToEdge()`; content respects system bars and IME insets
  using Compose window insets (no manual status/nav bar offsets duplicated).
- **Single-page vertical layout** on the Home screen — **no horizontal pager**.
- Clean, calm, low-chrome surfaces: the content (clock, results, search bar) is the interface.
- Keep the APK lean: avoid heavy icon packs/libraries, let R8 shrink release builds.

## 5. Screen Layout

The Home screen is one vertical page with three zones:

### 5.1 Top — At a Glance
- Material You **At a Glance** card (toggleable in Settings; collapses/fades with
  `AnimatedVisibility` while typing):
  - Digital clock (tappable → user-chosen Clock app, smart default
    `AlarmClock.ACTION_SHOW_ALARMS`) and localized date (tappable → calendar).
  - **Local calendar events** via `CalendarContract` (opt-in `READ_CALENDAR`, requested only when
    enabled): next 1–2 ongoing/upcoming events in the next 48 hours, refreshed on `ON_RESUME`;
    user chooses displayed calendars and target calendar app (fallback
    `content://com.android.calendar/time/<millis>`).
  - **Weather integrated with `mi. Weather`** (https://github.com/mi-app-hub/mi-weather) with
    selectable modes: Off (zero network), Open-Meteo, MET Norway (compliant User-Agent), or
    `mi. Weather` widget-only. Supports manual Open-Meteo city search or opt-in coarse location
    (`ACCESS_COARSE_LOCATION`, requested only when chosen), local DataStore cache with 30-minute
    refresh TTL, and `mi. Weather` auto-detection as preferred tap target.
  - A clean **`WeatherProvider` interface** allows future local broadcast providers without
    touching UI or ViewModel code.
- **Native widgets** via a dedicated `AppWidgetHost` (`HOST_ID = 1024`) below/alongside At a
  Glance: multiple widgets, configurable compact/medium/tall height, long-press remove/settings,
  full picker + bind + configure flow with leaked-ID cleanup, persisted in DataStore.

### 5.2 Middle — Thumb Zone
- When idle: compact **Favorites** apps and folders anchored above the search bar, rendered as
  icons + labels or compact pills (configurable), at most two rows with vertical scrolling.
  Folders open a Material 3 bottom sheet with quick launch and inline editing. Long-press menus
  manage favorites/folders (pin/unpin, add to folder, reorder, rename, app info). A
  **Favorites & Folders** manager lives in Settings.
- While typing: smoothly transitions into **bottom-up search results** using
  `LazyColumn(reverseLayout = true)` so the **#1 match sits directly above the thumb**, right above
  the search bar.
- While searching, the top match is visually highlighted; actions/IME Search launch it.

### 5.3 Bottom — Search Bar
- Docked directly above the IME using `WindowInsets.ime` / `imePadding()` together with
  `navigationBarsPadding()` / `systemBarsPadding()`.
- Must adapt automatically to **any third-party keyboard** (Samsung Keyboard, Gboard, SwiftKey,
  HeliBoard, floating keyboards, etc.) — **no fixed keyboard heights or hardcoded offsets**.
- Subtle settings icon on the search bar opens Settings.

## 6. Keyboard Behavior

- The search bar **auto-focuses and opens the soft keyboard on `ON_RESUME`** (and when returning to
  the Home screen).
- Settings toggle: **"Allow hiding keyboard"** (*Pozwól chować klawiaturę*), default **ON**:
  - **ON:** Back gesture or swipe-down dismisses the keyboard; single-tap on the search bar (or
    returning home/resuming the launcher) reopens it. When the keyboard is already hidden, Back
    clears the query.
  - **OFF (locked open):** Back clears the search query and keeps the keyboard ready. The keyboard
    is kept open while on the Home screen; swipe-down dismissal is disabled.
- Implementation constraints learned in M1:
  - On Android 13+ (API 33+) the default IME back callback consumes Back while the keyboard is
    visible. In locked-open mode, register an `OnBackInvokedCallback` with
    `OnBackInvokedDispatcher.PRIORITY_OVERLAY` so Typeway receives Back before the IME.
  - On API 26–32, intercept `KEYCODE_BACK` in `dispatchKeyEventPreIme` before the IME sees it only
    while locked-open mode is active on Home.
  - When "Allow hiding keyboard" is ON, never register the overlay callback — let the system IME
    handle Back natively (including floating keyboards).
  - Watch IME inset visibility transitions to re-show the keyboard if it disappears while locked.
  - `AndroidManifest.xml` keeps `windowSoftInputMode="adjustResize|stateAlwaysVisible"`.

## 7. Universal Search (across milestones)

All search runs locally on-device. The complete target feature set:

- **Diacritics & case normalization**: `zabka` → `Żabka`, `lodz` → `Łódź`, `ZAZOLC` matches
  `Zażółć` (Polish + common Latin folding).
- **Matching strategies**: normalized exact, prefix (label start and word start), substring,
  initials/acronyms (`yt` → YouTube, `gm` → Google Maps, camel-case aware), and fuzzy matching with
  typo tolerance (later milestone).
- **Deterministic ranking**: score class first, then deterministic tie-breakers (shorter label,
  normalized label, raw label, id). No nondeterministic ordering.
- **Local Room frecency ranking** (frequency + recency) blended into ranking.
- **Custom user app aliases and tags**.
- **Hidden apps** (excluded from results, manageable in Settings).
- **Built-in offline calculator & unit converter** (no network).
- **Opt-in Contacts search** with inline **Call / SMS / WhatsApp** actions.
- **Opt-in Local Files search**.
- **App Shortcuts** (`LauncherApps` shortcuts) shown alongside the owning app.
- **Icon pack and themed icon support**.
- **Configurable web search fallback pills** (only shown when no strong local match; opens browser).

M1 implements normalization + prefix/substring/acronym matching + deterministic ranking in pure
Kotlin (`search/` package), covered by JVM unit tests. Later features build on this without
regressing those guarantees.

## 8. Backup & Restore

- Export/import the **full launcher configuration** as a **versioned JSON** document containing
  `"schemaVersion": 1`.
- Must use Android **Storage Access Framework** (`ActivityResultContracts.CreateDocument` /
  `OpenDocument`) — no broad storage permissions.
- Import validates schema, handles unknown/newer versions and malformed files gracefully (never
  crashes), and applies settings atomically where possible.

## 9. Tech Stack & Build

- **Language:** Kotlin (2.0.x / 2.1.x, currently pinned in `gradle/libs.versions.toml`).
- **UI:** Jetpack Compose, Material 3, single Activity (`MainActivity`).
- **State:** Coroutines + `StateFlow`, `collectAsStateWithLifecycle()`.
- **Persistence:** Preferences DataStore (settings); Room (when structured data lands).
- **Serialization:** kotlinx.serialization for Backup & Restore JSON.
- **Build system:** Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`).
- **Android SDK:** `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`.
- **JVM:** Java 17 source/target and Kotlin `jvmTarget = 17`.
- **Release build:** `isMinifyEnabled = true`, `isShrinkResources = true`, rules in
  `app/proguard-rules.pro`.
- **Release signing (CI):** env-var driven; no secrets or keystores in git.
  - GitHub Secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
  - Gradle env vars: `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
  - Without all secrets, `assembleRelease` still builds an unsigned release APK.
- **Version:** `versionCode = 3`, `versionName = "0.2.0"` (Milestone 2).
- **Serialization dependency:** `kotlinx-serialization-json` (1.8.1) with the Kotlin serialization
  Gradle plugin (same version as Kotlin). Favorites, widget slots, weather place/cache use
  `@Serializable` JSON.
- **Icons:** `material-icons-core` plus `material-icons-extended` (needed for weather condition,
  calendar, folder and widget symbols; R8 strips unused icons in release).
- **Tests:** JUnit 4 JVM unit tests under `app/src/test/java/...`.
- **Tooling:** Gradle 8.11.1 is used by CI via `gradle/actions/setup-gradle@v4`
  (`gradle-version: '8.11.1'`); the build must not depend on a committed
  `gradle-wrapper.jar`. A Gradle wrapper (8.11.1) is also checked in so local
  `./gradlew testDebugUnitTest assembleDebug` works out of the box.

### CI (`.github/workflows/build.yml`)
- Triggers: `push` to `main`, `pull_request`, `workflow_dispatch`.
- Uses `actions/checkout@v4`, `actions/setup-java@v4` (Temurin 17),
  `gradle/actions/setup-gradle@v4` (Gradle 8.11.1).
- Runs `gradle testDebugUnitTest assembleDebug`.
- Builds a signed release (`gradle assembleRelease`) when all four signing secrets exist;
  otherwise builds the unsigned release APK.
- Uploads debug and release APKs with `actions/upload-artifact@v4`.

### Local commands
Requires JDK 17, Android SDK Platform 35 + Build-Tools, and Gradle 8.11.1 (or Android Studio).

```bash
gradle testDebugUnitTest assembleDebug
gradle assembleRelease
```

## 10. Current Architecture (Milestone 2)

```
app/src/main/java/com/typeway/launcher/
├── MainActivity.kt              # Single Activity; widget host lifecycle, picker dialog, bind/configure flow
├── LauncherViewModel.kt         # StateFlows: search, favorites, calendar, weather, widgets, updates
├── calendar/
│   ├── CalendarModels.kt        # LocalCalendarInfo, UpcomingEvent, pure CalendarEventLogic
│   └── CalendarRepository.kt    # CalendarContract queries on Dispatchers.IO (permission-guarded)
├── data/
│   ├── AppEntry.kt              # Immutable app model (label, component, icon)
│   ├── AppRepository.kt         # LauncherApps enumeration, live Callback refresh, icon loading
│   ├── FavoritesModels.kt       # @Serializable favorites/folders config + pure FavoritesOps + codec
│   ├── FavoritesRepository.kt   # Preferences DataStore JSON persistence (typeway_favorites)
│   ├── UserSettings.kt          # All settings incl. home/calendar/weather/clock/widget slots
│   └── SettingsRepository.kt    # Preferences DataStore persistence + weather cache
├── network/SimpleHttpClient.kt  # Minimal HttpURLConnection GET with compliant User-Agent
├── search/                      # Pure-Kotlin normalization + deterministic matcher (M1)
├── update/UpdateChecker.kt      # Manual GitHub release check + version comparison
├── weather/
│   ├── WeatherModels.kt         # WeatherMode/Condition/Place/Snapshot/Error, provider interface types
│   ├── WeatherParsers.kt        # Open-Meteo + MET Norway parsers, code/symbol → condition mapping
│   ├── WeatherProviders.kt      # WeatherProvider, OpenMeteoProvider, MetNorwayProvider, geocoding
│   ├── CoarseLocationProvider.kt # Opt-in ACCESS_COARSE_LOCATION single-fix helper
│   └── MiWeatherDetector.kt     # Auto-detect mi. Weather among installed apps
├── widget/
│   ├── WidgetModels.kt          # @Serializable WidgetSlot, WidgetHeight presets, picker entries
│   ├── LauncherWidgetHost.kt    # AppWidgetHost (HOST_ID = 1024) with DeadObjectException-safe calls
│   └── WidgetCatalog.kt         # Installed AppWidgetProviderInfo loader + grid-size estimation
└── ui/
    ├── HomeScreen.kt            # At a Glance + widgets + favorites/results transition + search bar
    ├── SettingsScreen.kt        # Sections 1–8; sub-sections in ui/settings/
    ├── components/              # AppIcon, long-press observer
    ├── home/                    # AtAGlanceSection, FavoritesSection, FolderSheet, ContextSheets, WidgetsSection
    ├── settings/                # Settings components, Calendar/Weather/Home/Clock/Updates sections,
    │                            # AppPickerSheet, WidgetPickerDialog, FavoritesManagerScreen
    ├── system/                  # BackInterceptLayout (pre-IME API 26–32), OverlayBackHandler (API 33+)
    ├── theme/Theme.kt           # Dynamic Material 3 theme + fallbacks
    └── weather/WeatherUi.kt     # Condition → icon + localized description mapping
```

Key platform choices:

- `AndroidManifest.xml`: Home launcher intent filter (`ACTION_MAIN` + `CATEGORY_HOME` +
  `CATEGORY_DEFAULT`), `launchMode="singleTask"`,
  `windowSoftInputMode="adjustResize|stateAlwaysVisible"`, `QUERY_ALL_PACKAGES`,
  `INTERNET`, opt-in-only `READ_CALENDAR` and `ACCESS_COARSE_LOCATION`, `allowBackup="false"`,
  `enableOnBackInvokedCallback="true"`. No permission is requested at app startup.
- Apps are loaded asynchronously via `LauncherApps.getActivityList()`; a registered
  `LauncherApps.Callback` refreshes the list live. Typeway excludes its own package.
- Favorites & folders persist in a dedicated Preferences DataStore as versioned JSON
  (`FavoritesCodec`, schemaVersion 1); pure operations live in `FavoritesOps`.
- Calendar queries use `CalendarContract.Calendars` / `Instances`; pure filtering and ordering in
  `CalendarEventLogic`.
- Weather uses `HttpURLConnection` (`SimpleHttpClient`) with
  `User-Agent: TypewayLauncher/0.2.0 (https://github.com/Filmowca/typeway-launcher)`, caches the
  last snapshot in DataStore, and respects a 30-minute refresh TTL.
- Widget binding in `MainActivity`: allocate ID → `bindAppWidgetIdIfAllowed` → (if needed)
  `ACTION_APPWIDGET_BIND` → optional configure via
  `AppWidgetHost.startAppWidgetConfigureActivityForResult` (fallback `ACTION_APPWIDGET_CONFIGURE`) →
  persist slot. Any cancel/failure deletes the allocated ID. Pending flow survives configuration
  changes via saved state; host listening follows `onStart`/`onStop`.
- Home is a single vertical page: animated top area (At a Glance + widgets, height-capped and
  scrollable, hidden while typing), middle zone (favorites idle / bottom-up results), docked search
  bar. Favorites/open sheets pause keyboard lock handling and restore the keyboard on dismiss.
- No DI framework, no navigation library: lightweight manual wiring with `AndroidViewModel` and
  simple screen state (`Home`, `Settings`, `FavoritesManager`).

## 11. Milestones & Roadmap

Work strictly per milestone as requested by the maintainer. Never pull future-milestone work into
an earlier one unless explicitly asked.

- **Milestone 1 — Project Foundation, CI & Core Keyboard-First Launcher (done):**
  Gradle/Android setup, FOSS docs, GitHub Actions CI, dynamic Material 3 theme, LauncherApps
  repository with live updates, single-page Home, auto-focus keyboard on resume, "Allow hiding
  keyboard" behavior (Back + swipe-down + locked mode), "Auto-launch single match" setting,
  About & Support, SearchNormalizer + AppSearchMatcher with JVM unit tests.
- **Milestone 2 — Complete Home Screen (done, v0.2.0):**
  Favorites & Folders (DataStore + kotlinx.serialization, idle thumb-zone grid/pills, folder bottom
  sheet with inline editing, long-press menus, Favorites manager); At a Glance with collapsible
  clock/date, opt-in local calendar events + calendar/app pickers, weather modes (Off, Open-Meteo,
  MET Norway, mi. Weather widget-only), city geocoding search, opt-in coarse location, cached
  weather, mi. Weather auto-detection; native widgets via AppWidgetHost (picker, bind/configure
  flow, sizing slider, removal, persistence); reorganized Settings sections, default-launcher
  banner, manual GitHub update check; full Polish/English localization; unit tests for favorites,
  weather parsing/mapping and calendar filtering/sorting.
- **Future milestones** (incremental, each shipped complete):
  - Universal search expansion: fuzzy/typo tolerance, Room frecency, aliases/tags, hidden apps,
    offline calculator/unit converter, web search fallback pills.
  - App Shortcuts.
  - Opt-in Contacts (Call/SMS/WhatsApp actions) and Local Files search.
  - Icon packs / themed icons.
  - Backup & Restore via SAF with `"schemaVersion": 1`.

## 12. Agent Rules

1. **Work strictly per milestone.** Do not implement unrequested later milestones, and do not
   scaffold future features with crashing stubs.
2. **Never leave crashing `TODO()` / `NotImplementedError` placeholders** or dead buttons that
   crash. Anything exposed in the UI must work; if a feature is not implemented yet, it must not be
   wired in yet.
3. **Never add Google Play Services, Firebase, Crashlytics, ad networks, analytics, or any
   closed-source/telemetry SDK.** Prefer AndroidX and platform APIs.
4. **Preserve privacy & FOSS guarantees.** No hidden network calls, no tracking, no paid gating,
   no sensitive permission requests without explicit opt-in from Settings.
5. **No hardcoded UI copy.** Update both `values/strings.xml` and `values-pl/strings.xml`.
6. **Keep dependencies minimal** and versions pinned in `gradle/libs.versions.toml`. Avoid
   heavyweight icon packs; Material icons core is sufficient unless a milestone truly requires more.
7. **Tests:** Search/normalization logic stays pure Kotlin and gets thorough JVM unit tests
   (diacritics, acronyms, prefix priority, ties, edge cases). Run `gradle testDebugUnitTest` before
   handing off.
8. **CI must stay green on first push.** Double-check imports, Compose opt-ins, manifest attributes
   and version catalog coordinates. Do not commit keystores, signing passwords, `local.properties`
   or build outputs.
9. **Document changes** that alter architecture, build setup, CI, or this specification by updating
   `AGENTS.md` in the same change.
