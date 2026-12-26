# AGENTS.md — Typeway Launcher Engineering Specification

This document is the permanent source of truth for every contributor (human or AI) working on
**Typeway Launcher**. Read it completely before changing the repository. Work strictly per
milestone and keep the app buildable and shippable at every step.

- **App name:** Typeway
- **Package / application ID:** `com.typeway.launcher`
- **Repository root:** project folder containing this file

---

## 1. Vision

Typeway is a **fast, lightweight, privacy-first, 100% Free & Source-Available (All Rights Reserved)**
search-first Android launcher for modern devices (primary target: Samsung Galaxy S25 / Android 15+).

- Zero ads, zero trackers, zero analytics, zero telemetry.
- Zero paywalls and zero "Pro" tiers — **every feature is unlocked free for personal,
  non-commercial use**.
- The only optional support element is a warm, collapsible Support card at the top of Settings plus two links (https://suppi.pl/filmowca and https://ko-fi.com/filmowca) in About.
- **License:** `LICENSE` (Copyright (c) 2026 Filmowca, All Rights Reserved). Source code is
  published publicly strictly for privacy/security transparency and inspection. Copying,
  duplicating, modifying, redistributing, creating derivative works/clones, republishing or
  commercial use of the source or binaries without prior written permission is prohibited. This
  is **not** an open-source/FOSS license (no GPL, MIT, Apache, BSD, etc.).
- The keyboard is the primary interface: fast, thumb-friendly, always one gesture away from any
  app, contact, file or calculation.

## 2. Privacy & Storage

- **Strictly local storage only:**
  - Jetpack **Preferences DataStore** (+ `kotlinx.serialization` JSON where structured) for user
    settings, favorites/folders, local launch usage/frecency, custom aliases and hidden apps,
    widget slots and weather cache.
  - Contacts and local file indexes are **memory-only** (never persisted); file index is capped
    at 4 levels / 3,000 files. **Room** remains an option for future structured data if genuinely
    needed; DataStore + JSON keeps CI fast and the release APK small.
  - Full configuration export/import is user-initiated via Storage Access Framework only.
- No cloud sync, no remote config, no remote crash reporting, no advertising IDs.
- **Sensitive permissions are opt-in** — Calendar, Contacts, Files, Location, and similar
  permissions may only be declared/enabled when the user explicitly enables the corresponding
  feature in Settings, and must be requested at that moment with a clear explanation. In-app
  updates only run when the user taps Download & install in Settings → Backup & Updates; `REQUEST_INSTALL_PACKAGES`
  is handled through Android's "Install unknown apps" screen (`canRequestPackageInstalls()` /
  `ACTION_MANAGE_UNKNOWN_APP_SOURCES`). Notification Access (optional NotificationListenerService
  used for media sessions / status) and the optional AccessibilityService (used for reliable
  swipe-down notification-shade expansion, lock-screen / shade gestures, no window content) are
  enabled only by the user in system settings.
- Every sensitive feature must degrade gracefully when its permission is denied or revoked.
- Android cloud backup stays disabled (`allowBackup="false"`). User-initiated Backup & Restore via
  Storage Access Framework is the only export/import mechanism.
- Public bilingual Privacy Policy lives in `PRIVACY_POLICY.md` and `docs/privacy.html` (live at
  `https://filmowca.github.io/typeway-launcher/privacy.html`), linked from READMEs and docs footer.
- `REQUEST_INSTALL_PACKAGES` and the in-app GitHub APK updater exist **only in the `github`
  flavor** (`app/src/github/AndroidManifest.xml`, `BuildConfig.ENABLE_IN_APP_UPDATER = true`).
  The `galaxy` flavor sets `ENABLE_IN_APP_UPDATER = false`, never declares that permission, hides
  the updater card and Permissions Hub install-updates row, shows a clean Galaxy Store version
  status, and delivers updates through Samsung Galaxy Store while keeping Backup & Restore and the
  voluntary Support card.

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
- **True wallpaper-first Home:** `windowShowWallpaper = true`, transparent window background, and
  Home renders over `Color.Transparent` with a single configurable black scrim
  (`wallpaperScrimAlpha`, 0–70%, default 30%). Settings, pickers, dialogs and bottom sheets stay
  opaque Material 3 surfaces for readability. Overlay text on Home is white with a subtle shadow.
- **Edge-to-edge rendering** via `enableEdgeToEdge()`; content respects system bars and IME insets
  using Compose window insets (no manual status/nav bar offsets duplicated). System-bar icons are
  light on Home and follow the theme on opaque screens.
- **Single-page vertical layout** on the Home screen — **no horizontal pager**.
- Clean, calm, low-chrome surfaces: the content (clock/date/weather, favorites, results, search
  bar) is the interface. Favorite apps/folders float frameless over the wallpaper; only folders use
  a subtle translucent badge.
- **Unified typography** lives in `ui/theme/Type.kt` (`TypewayTypography`) and is applied by
  `TypewayTheme`: `headlineMedium`/`headlineSmall` screen titles, `labelLarge` primary-colored
  section headers, `bodyLarge` row titles, `bodyMedium` subtitles and `labelMedium` value badges.
- The Home **Now Playing media card** is a rounded 24 dp translucent Material You surface
  (`surfaceContainerHigh` + subtle `primaryContainer` tint at ~90% alpha, AMOLED hairline border)
  with 56 dp rounded artwork, title/artist, thin linear progress and expressive animated
  play/pause squircle/pill button; it lives inside the unified Home panel and adapts to all palettes.
- Settings cards use rounded 24 dp `SettingsGroupCard` surfaces (AMOLED `#121212`), generous
  60 dp row touch targets, subtle hairline dividers inset `56.dp` when rows have leading icons,
  and tinted 40 dp squircle icon badges. Keep the APK lean: avoid unnecessary libraries, let R8
  shrink release builds (~1 MB target).

## 5. Screen Layout

The Home screen is one vertical page with three zones:

### 5.1 Top — At a Glance
- Seamless **inline** Material You At a Glance header with **no card/box background** (toggleable
  in Settings; collapses/fades with `AnimatedVisibility` while typing):
  - Large clean digital clock (tappable → user-chosen Clock app, smart default
    `AlarmClock.ACTION_SHOW_ALARMS`).
  - Inline metadata line: localized short date (`•`) weather icon + temperature; each segment is
    independently tappable (date → calendar, weather → `mi. Weather`/chosen app, clock → clock).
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
  - No standalone Now Playing strip lives in At a Glance; media controls are exclusively in the
    unified panel page so the header never pushes widgets or favorites down.
- **Unified media & widget panel** ("`HomeWidgetStackPanel`"): a single transparent left-right
  `HorizontalPager` combines the Material You **Now Playing** media card (when
  `nowPlayingEnabled` and a media session is displayable) with native Android widgets hosted by a
  dedicated `AppWidgetHost` (`HOST_ID = 1024`). Pages are modeled as a sealed `StackItem`
  (`MediaPlayer(state)` first, then `AppWidget(widgetId, slot)` in persisted order) with stable
  page keys; there is **no vertical widget list** and no standalone Now Playing strip under At a
  Glance, so the panel reserves 0 dp when neither media nor widgets exist (zero space pushing).
  Media page has a dedicated crisp ~104 dp height (`MEDIA_PLAYER_PAGE_HEIGHT_DP`), exposes
  downsampled ~128 px album artwork, title/artist, app label, playback progress (updated while
  playing), previous/next, an expressive animated play/pause button (14 dp squircle while playing
  → 24 dp pill while paused) and tap-to-open-player. The whole card body (artwork, text and empty
  area) is directly clickable with ripple while Previous / Play-Pause / Next stay independent
  `IconButton`s consuming their own taps. `NowPlayingController.openPlayer(activityContext)` gets
  the foreground Compose `LocalContext` and opens in strict fallback order (`NowPlayingOpenPlan`):
  sessionActivity PendingIntent via `PendingIntent.send(..., ActivityOptions with
  MODE_BACKGROUND_ACTIVITY_START_ALLOWED on API 34+)` → package launch intent with
  `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_RESET_TASK_IF_NEEDED` → `LauncherApps.startMainActivity`
  across all `UserManager` profiles (Work / Samsung Dual Messenger). Widget pages use rounded
  20 dp clipping, no card/black background or extra padding, and exact dp min/max bounds pushed
  via `updateAppWidgetSize` + `updateAppWidgetOptions` whenever bound or resized. Subtle pager
  dots show for 2+ pages, widget pages support long-press remove, and Settings provides the full
  picker + bind + configure flow with leaked-ID cleanup, reorder (earlier/later) + remove controls.
- **Per-widget heights & smooth swipe animation:** each `WidgetSlot` stores its own
  `heightDp` (clamped 76..260 dp); `WidgetSizing.kt` defines preset chips `COMPACT` 92 dp,
  `MEDIUM` 136 dp, `LARGE` 184 dp, `EXTRA_LARGE`/XL 236 dp. New widgets get a smart default from
  `AppWidgetProviderInfo` (`targetCellHeight` on API 31+, otherwise `minHeight`, clamped 92..220 dp)
  instead of a shared smallest box; legacy slots with `heightDp == null` fall back to the previous
  global `widgetStackHeight` (`COMPACT` 84 dp default, `MEDIUM` 124 dp, `LARGE` 164 dp), which
  remains the fallback setting in Settings. `HomeWidgetStackPanel` resolves each page's desired
  height (media 104 dp / widget own height), animates `animateDpAsState` smoothly between pages
  while swiping, and always clamps to the remaining vertical budget measured via
  `BoxWithConstraints` (panel visible only at ≥64 dp pager height) so Favorites and the Search
  Bar never clip when the keyboard is open. Settings → Home Screen & Widgets → Widgets renders
  independent Compact/Medium/Large/XL chips (plus dp readout) alongside reorder/remove for every
  configured widget.
- **Panel placement & proportions:** `widgetStackPlacement` places the unified panel
  `ABOVE_FAVORITES` or `BELOW_FAVORITES` (default: below, lower and closer to the apps/search bar).
  Panel width uses 16 dp side insets and an 8 dp gap when adjacent to Favorites for clean
  proportions.

### 5.2 Middle — Thumb Zone
- When idle: frameless **Favorites** apps and folders anchored above the search bar, default
  40 dp icons in 5 columns, 1 row default or 2 rows via `favoritesRowCount`. Items scroll
  **horizontally** (`LazyHorizontalGrid`) in fully intact fixed-height rows (icon + optional
  1-line label + padding) with a tiny overflow indicator; the Home `Column` is height-aware using
  `BoxWithConstraints` above the search bar + IME so Search bar, Favorites, At a Glance (compact
  spacing when the IME is open / space is tight) and the clamped unified media & widget panel
  (above or below Favorites) never overlap or clip. Configurable in Settings: display mode (icons+labels vs compact pills), icon size
  (32–56 dp), columns (4/5/6), rows (1/2), labels on/off.
  Folders use a subtle translucent badge around their mini icon grid. Folders open a Material 3
  bottom sheet with quick launch and inline editing. Long-press menus surface native App
  Shortcuts first, then actions (pin/unpin, add to folder, edit aliases, hide app, app info,
  move left/right, rename/edit/remove). A **Favorites & Folders** manager lives in Settings.
- While typing: smoothly transitions into **search mode**:
  - Compact web fallback pills (Search web / Maps / Play Store) at the top edge of the results.
  - **Bottom-up search results** using `LazyColumn(reverseLayout = true)` so the **#1 match sits
    directly above the thumb**, right above the search bar; the top match is highlighted.
  - Offline calculator / unit-converter result card in the top-priority spot directly above the
    search bar (tap copies to clipboard with localized confirmation).
  - Actions/IME Search launch the top result.

### 5.3 Bottom — Search Bar & Gestures
- **App long-press actions, profile-aware uninstall & shortcuts:** long-press menus across Search,
  Favorites, Folders and A–Z support profile-aware App Info (`LauncherApps.startAppDetailsActivity`),
  reliable system uninstallation (`REQUEST_DELETE_PACKAGES` + `ACTION_DELETE` with
  `Intent.EXTRA_USER` launched from the foreground Activity context), one-tap pinning of native App
  Shortcuts, custom browser/web URL shortcuts (`WebShortcutsRepository`, plus
  `PinShortcutActivity` handling `android.content.pm.action.CONFIRM_PIN_SHORTCUT` for browser "Add
  to Home screen"), and opt-in per-app Usage Time Notifications firing after **5 min, 15 min,
  30 min, and 60 min (1 hour)** of active foreground usage (`AppUsageReminderMonitor` +
  `UsageTimeReminderLogic`).
- Docked directly above the IME using `WindowInsets.ime` / `imePadding()` together with
  `navigationBarsPadding()` / `systemBarsPadding()`.
- Must adapt automatically to **any third-party keyboard** (Samsung Keyboard, Gboard, SwiftKey,
  HeliBoard, floating keyboards, etc.) — **no fixed keyboard heights or hardcoded offsets**.
- Subtle settings icon on the search bar opens Settings.
- **Vertical swipe gestures on Home root:** downward swipe on idle Home expands the notification
  shade when the keyboard is hidden (or locked open) and `swipeDownNotificationsEnabled` (default
  ON) is enabled: `NotificationShadeHelper` first uses
  `TypewayAccessibilityService.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)` when enabled,
  then the statusbar reflection fallback, and otherwise shows a friendly Snackbar with an action
  that deep-links straight to **Settings → Gestures & Permissions**
  (`LauncherViewModel.openSettings(SettingsCategory.GESTURES_AND_PERMISSIONS)`). Requires
  `dy > threshold` and `abs(dy) > abs(dx) * 1.3f`, so horizontal swipes on Favorites/widgets
  never trigger it. While the IME is visible and "Allow hiding keyboard" is ON, downward swipe
  keeps hiding the IME. Upward swipe on idle Home opens the A–Z drawer when
  `swipeUpDrawerEnabled` (default ON). Double-tap on idle Home locks the screen when
  `doubleTapLockEnabled` (default OFF, Android 9+) is enabled via
  `GLOBAL_ACTION_LOCK_SCREEN`, falling back to a localized guidance toast if the Accessibility
  service is unavailable.
- **A–Z drawer list, bottom section & context menu:** the list starts immediately at the first
  alphabetical section (no top strip). The optional **Recently installed** (default) or **Most
  used** section (`aToZTopStripMode`/backup enum name preserved for compatibility, now labeled
  *Bottom section (below Z)* / *Sekcja na dole listy (pod Z)* in Settings) renders strictly at the
  very bottom below `Z` as a regular section with A–Z-style header, subtle divider, 5–8 apps
  (`AToZDrawerPlanner`, capped at 8), install-date subtle subtitle for Recently installed, and
  the same tap/long-press behavior. Every A–Z row (alphabetical and bottom section) uses
  `combinedClickable` with gated `CONTEXT_CLICK`/`LONG_PRESS` haptics: long-press opens the shared
  complete `AppContextMenuSheet` rendered above the drawer, with native App Shortcuts (profile-
  aware via `userHandle`), Pin/Remove Favorites, Add to Folder, Edit Aliases, Hide App, App Info
  and **Uninstall** (non-system, non-Typeway packages via `ACTION_DELETE`); hide/aliases/folder
  actions keep the drawer alive and update the A–Z list live.
- **A–Z drawer alphabet rail:** full A–Z (+ `#` for digits/symbols) with Polish diacritics
  folded to base letters via `AToZIndexMapper`; when the bottom section is visible a crisp `★`
  anchor is appended at the very bottom below Z and jumps directly to the bottom section header;
  44 dp standard / 58 dp large touch zone plus 10 dp edge breathing room; zero-slop instant
  selection on finger-down + continuous scrub; nearest available section snapping for empty
  letters; CLOCK_TICK haptics on letter changes; floating Material 3 letter preview bubble
  beside the thumb. Settings: `aToZRailSize` (STANDARD/LARGE) and `aToZRailSide` (RIGHT/LEFT).

### 5.4 Settings Hub & Focused Sub-screens
- `SettingsRoute` / `SettingsScreen` render a calm categorized hub using `LargeTopAppBar` and seven
  focused sub-screens using `TopAppBar`, both with `exitUntilCollapsedScrollBehavior` (`SettingsScaffold`).
  Navigation state is pure and testable in `ui/settings/SettingsNavigation.kt` (`SettingsCategory`,
  `SettingsCluster`, `SettingsNavigationState`, `SettingsNavigator`, `SettingsSummaryFormatter`).
- The hub shows only: the default-launcher banner when Typeway is not the current Home app, the
  warm collapsible Support card, an optional update-available banner (tap opens
  **Backup & Updates**), and seven category rows grouped into:
  - **Personalization & experience:** Appearance & Colors, Home Screen & Widgets, Search & Keyboard,
    App List (A–Z) & Hidden Apps.
  - **System & app:** Gestures & Permissions, Backup & Updates, About Typeway.
- Each category row has a tinted leading icon badge, title, dynamic one-line summary (palette +
  theme/AMOLED, favorites rows + panel height + Above/Below Favorites placement, web engine +
  active search sources, bottom section mode + rail size, Home action + gestures status, version, license)
  and chevron. Deep links pass
  a `SettingsCategory` through `LauncherViewModel.settingsCategoryRequest`; the request is consumed
  once by SettingsScreen (Home shade Snackbar → Gestures & Permissions; update banner → Backup &
  Updates).
- Shared primitives in `SettingsComponents.kt`: `SettingsScaffold`, `SettingsSectionHeader`,
  `SettingsGroupCard`, `SettingsCategoryRow`, `SettingsToggleRow`, `SettingsValueRow`,
  `SettingsChoiceGroup` / `SettingsChoiceSetting`, `SettingsSliderRow`, `SettingsLeadingIcon`,
  `SettingsValueBadge`, compact chip/radio rows. All sub-screens reuse existing localized section
  composables (Appearance, Home, Widgets & media panel placement/sizing, A–Z, Search sources,
  Permissions & Status, Backup, Updates, Calendar, Weather, Clock) without changing DataStore keys.
- **Gestures & Permissions** includes gesture toggles (swipe-down shade, double-tap lock, swipe-up
  drawer, haptics, Home-button action), the Accessibility permission dialog triggered when enabling
  swipe-down notifications or double-tap lock while the service is off, live Permissions & Status
  rows, and a collapsible **Android 15/16 Restricted Settings** hint with exact localized copy:
  - EN: `Toggle greyed out? On Android 15/16 open Phone Settings → Apps → Typeway → menu (⋮) in the top-right → Allow restricted settings (not while on an active call).`
  - PL: `Przełącznik jest wyszarzony? Na Androidzie 15/16 otwórz Ustawienia telefonu → Aplikacje → Typeway → menu (⋮) w prawym górnym rogu → Zezwól na ustawienia objęte ograniczeniami (nie podczas rozmowy telefonicznej).`
  Both the hint and dialog include a one-tap **Open Typeway App Info** button
  (`Settings.ACTION_APPLICATION_DETAILS_SETTINGS` via `DeviceStatus.openAppDetails`).

## 6. Keyboard Behavior

- The search bar **auto-focuses and opens the soft keyboard on `ON_RESUME`** (and when returning to
  the Home screen).
- **A–Z drawer keyboard rule (M9, unconditional):** opening the A–Z all-apps drawer always clears
  search focus and dismisses the IME through all three layers via
  `KeyboardUtils.hideKeyboard(view, keyboardController)` (Compose `keyboardController.hide()`,
  `WindowInsetsControllerCompat.hide(ime())` and `InputMethodManager.hideSoftInputFromWindow`,
  plus `clearFocus()`), followed by a second dismiss after one settle frame inside `HomeScreen` and
  an extra `LaunchedEffect(Unit)` inside `AppDrawerOverlay`. Every automatic focus/keyboard-show
  path is guarded by the pure `HomeFocusPolicy` (`!isAllAppsOpen && !isAnyOverlayOpen`), the
  underlying `SearchBar` is disabled and non-focusable (`enabled = false`,
  `focusProperties { canFocus = false }`, inert tap observer/buttons) while the drawer is open, and
  the pre-IME Back interceptor in `MainActivity` ignores Back while A–Z is open. The keyboard is
  restored only when the drawer closes back to Home (or via the normal Home/resume rules once all
  overlays are closed). `hideKeyboardOnAllApps` is retired from the Settings UI and ignored by
  Home, but its DataStore key and Backup field remain for backward compatibility.
- **System Home button/gesture while Typeway is active:** `MainActivity.onNewIntent` always emits
  a fresh monotonic `homeResetTick: StateFlow<Long>` (also when returning from Settings / other
  in-launcher screens). HomeScreen closes every overlay (A–Z drawer, folder sheet, context menus,
  dialogs, home menu) first. Default action `HomeButtonAction.RESET_AND_SHOW_KEYBOARD` (serialized
  as legacy `"TOGGLE_KEYBOARD"` for backup compatibility) then unconditionally clears the search
  query, resets Favorites scroll, requests search focus, calls `keyboardController.show()` and
  `WindowInsetsControllerCompat.show(ime)` via the Activity callback. Other configured actions
  (`OPEN_AZ_DRAWER`, `NOTHING`) still close overlays first.
- **Voluntary support reminder:** `SupportReminderManager` + DataStore (`firstInstallOrUseTimestampMs`
  initialized once, `supportReminderStage`, `lastSupportReminderShownMs`,
  `supportReminderNeverShowAgain`), also included in Backup & Restore. Pure
  `evaluateSupportReminder(nowMs, firstInstallOrUseTimestampMs, supportReminderStage,
  lastSupportReminderShownMs, neverShowAgain)`: first reminder after 2 days (stage 0 → 1, no
  checkbox), second after 90 days from first use (stage 1 → 2, with checkbox), then quarterly
  every 90 days only if never opted out; "Never show again" suppresses all future prompts. Shown
  only on idle Home (not during onboarding, non-empty query, A–Z drawer or any sheet/dialog),
  using the warm pastel Support card colors, locale-ordered immediately clickable support buttons
  (PL Suppi first; EN/other Ko-fi first), a 3-second countdown during which Close is disabled and
  back/outside dismissal is blocked, and the "Never show again" checkbox only on stage ≥ 1
  dialogs.
- Settings toggle: **"Allow hiding keyboard"** (*Pozwól chować klawiaturę*), default **ON** (in
  **Settings → Search & Keyboard**):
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
- **Opt-in Contacts search** (`READ_CONTACTS`, requested only when enabled): fuzzy name + phone
  digit matching, up to 4 results with inline Call (`ACTION_DIAL`), SMS (`ACTION_SENDTO`) and
  WhatsApp (only when `com.whatsapp`/`com.whatsapp.w4b` is installed) actions; tapping opens the
  system contact card via lookup URI.
- **Opt-in Local Files search**: Off (default), Selected folders via SAF
  (`OpenDocumentTree` + persistable read permission, zero broad storage permission) or All local
  files (direct-build `MANAGE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE` maxSdk 32; skips hidden
  dot-folders and `Android/`; Files opened via `FileProvider` external-path or SAF document URI).
  Up to 5 filename matches with file-type icons, parent folder, size; graceful message if no app
  can open the type.
- **App Shortcuts** (`LauncherApps` shortcuts) shown as up to 4 entries at the top of app
  long-press sheets (only queried with `hasShortcutHostPermission()`).
- **Material You themed icons** (Android 13+): monochrome adaptive-icon layer tinted with
  `primaryContainer` / `onPrimaryContainer`, standard icon fallback.
- **Configurable web search fallback pills** (shown while the search query is non-empty when an
  engine is selected; DuckDuckGo / Google / Startpage / Brave Search / Off; opens browser).

Current implementation (M1–M4) in pure Kotlin `search/`:
- `SearchNormalizer`: Polish/Latin diacritics + case folding, ASCII fast path, tokenization/acronyms.
- `AppSearchMatcher`: exact, prefix, word-prefix, acronym, substring, Damerau-Levenshtein typo
  tolerance + ordered subsequence, alias matching, bounded frecency blending, deterministic ties.
- `FuzzyMatcher`: OSA Damerau-Levenshtein + subsequence scoring (typo tolerance only for 3+ chars).
- `InlineCalculator`: safe recursive-descent math parser (+ - * / ^ % parentheses, comma decimals,
  division-by-zero safe) and offline length/mass/temperature conversions.
- `WebSearch`: pure URL builders for DuckDuckGo / Google / Startpage / Brave Search / Off.
- `ContactsSearchProvider` / `ContactsModels`: opt-in ContactsContract Phone query (deduped by
  contact ID), phone sanitization, pure `ContactSearchLogic` (normalizer + fuzzy + phone digits).
- `FilesSearchProvider` / `FilesModels`: SAF / all-files scanners (4 levels, 3,000 files), pure
  `FileSearchLogic`, `FileClassifier`, `formatFileSize`, FileProvider/SAF open helper.

M3 adds local frecency (`UsageRepository`), custom aliases/hidden apps
(`AppCustomizationRepository`), and native App Shortcuts (`AppShortcutsRepository`, guarded by
`hasShortcutHostPermission()`). M4 adds opt-in Contacts & Files providers, themed icons and SAF
Backup & Restore. v0.5.0 release hardening adds consistent release signing, R8 rules for all
`@Serializable` models/manifest components, and the in-app updater (`UpdateChecker` asset selector
+ `ApkInstaller`). All pure logic is covered by JVM unit tests.

## 8. Backup & Restore

- Implemented in `backup/BackupManager.kt` as `TypewayBackup` (`"schemaVersion": 1`,
  `"appVersion"`, `"exportedAtEpochMs"`), pretty-printed JSON (`prettyPrint = true`,
  `ignoreUnknownKeys = true`, `encodeDefaults = true`).
- Includes keyboard/search settings (incl. web engine, contacts toggle, files mode + SAF folder
  URIs, plus the retired `hideKeyboardOnAllApps` field round-tripped for compatibility), home/visual
  settings (At a Glance, wallpaper dim, favorites display mode/icon size/columns/rows/labels,
  `widgetStackHeight`, `widgetStackPlacement` default `BELOW_FAVORITES`, themed icons,
  `aToZRailSize`, `aToZRailSide`, and M9 gesture toggles `swipeDownNotificationsEnabled` default
  `true`, `swipeUpDrawerEnabled` default `true`, `doubleTapLockEnabled` default `false`),
  favorites & folders in exact order, custom aliases & hidden apps, provider/app selections
  (calendar, weather city/coords/mode, clock), and `aToZTopStripMode`/navigation enum names kept
  backward compatible even though the UI now labels the extra section as below Z. Per-widget
  heights (`WidgetSlot.heightDp`) stay device-local like widget IDs and are not transferred in
  backups; legacy widget slots/backups without per-widget heights fall back to the backed-up
  global `widgetStackHeight`. A `supportReminder` section with the 4 support
  reminder fields (missing section/fields in older schemaVersion 1 backups default to stage 0 /
  no opt-out for backward compatibility), and optional usage/frecency stats controlled by an
  export/import toggle. Device-bound widget IDs are not transferred.
- Uses Android **Storage Access Framework**: `CreateDocument("application/json")` with default
  name `typeway-backup-YYYY-MM-DD.json`, and `OpenDocument()` accepting `application/json` / `*/*`
  — zero storage permissions.
- Import validates JSON structure and `schemaVersion`; reports clear localized errors for invalid
  or unsupported files; applies settings in one DataStore transaction; filters imported SAF folder
  URIs to those with persisted read permission; keeps/skips references to missing apps safely.

## 9. Tech Stack & Build

- **Language:** Kotlin (2.0.x / 2.1.x, currently pinned in `gradle/libs.versions.toml`).
- **UI:** Jetpack Compose, Material 3, single Activity (`MainActivity`).
- **State:** Coroutines + `StateFlow`, `collectAsStateWithLifecycle()`.
- **Persistence:** Preferences DataStore + `kotlinx.serialization` JSON (settings, favorites,
  usage/frecency, aliases/hidden apps, widgets, weather cache). Contacts/files indexes are memory-only.
- **Serialization:** kotlinx.serialization for all JSON documents, including Backup & Restore.
- **Build system:** Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`).
- **Distribution flavors:** `flavorDimensions += "distribution"` with `github` and `galaxy`
  flavors (same `applicationId = "com.typeway.launcher"` and release signing config):
  - `github`: `buildConfigField("boolean", "ENABLE_IN_APP_UPDATER", "true")`,
    `DISTRIBUTION_CHANNEL = "github"`, `app/src/github/AndroidManifest.xml` declares
    `REQUEST_INSTALL_PACKAGES`.
  - `galaxy`: `ENABLE_IN_APP_UPDATER = false`, `DISTRIBUTION_CHANNEL = "galaxy"`, no
    `REQUEST_INSTALL_PACKAGES` in merged manifest; `buildFeatures.buildConfig = true`.
- **Android SDK:** `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`.
- **JVM:** Java 17 source/target and Kotlin `jvmTarget = 17`.
- **Release build:** `isMinifyEnabled = true`, `isShrinkResources = true`, rules in
  `app/proguard-rules.pro`.
- **Release signing (CI):** env-var / Gradle-property driven; no secrets or keystores in git.
  - GitHub Secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
  - Gradle env vars or properties: `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
    `KEY_PASSWORD`. `KEYSTORE_FILE` is resolved against the app module (`typeway-release.jks` →
    `app/typeway-release.jks`) with a repository-root fallback.
  - `signingConfigs.create("release")` and `signingConfig = signingConfigs.getByName("release")`
    are applied to `release` only when the keystore file exists and all credentials are non-empty;
    otherwise `assembleRelease` produces `app-release-unsigned.apk` for local/PR validation.
  - R8 keeps all `@kotlinx.serialization.Serializable` classes, `Companion.serializer()`,
    `$$serializer` classes, manifest components (`MainActivity`, `SettingsActivity`,
    `TypewayNotificationListenerService`, `TypewayAccessibilityService`, `FileProvider`,
    `AppWidgetHost`/`AppWidgetHostView`) and any `AccessibilityService`/`NotificationListenerService`.
- **In-app updater (GitHub flavor only):** `UpdateChecker` parses GitHub release assets and
  strictly prefers signed `*-github-release.apk` (legacy `*-release.apk` next, legacy plain signed
  APK next, `*-debug.apk` last) while ignoring `*unsigned*` and `*-galaxy*` assets.
  `ApkInstaller` streams the APK into `cacheDir/updates/` (`SimpleHttpClient.download`, GitHub
  HTTPS hosts only, ZIP magic check), exposes it via `FileProvider` (`cache-path updates/`), and
  launches the package installer with `FLAG_GRANT_READ_URI_PERMISSION | FLAG_ACTIVITY_NEW_TASK`
  after the `canRequestPackageInstalls()` / `ACTION_MANAGE_UNKNOWN_APP_SOURCES` flow. All update
  actions are guarded by `BuildConfig.ENABLE_IN_APP_UPDATER`.
- **Version:** `versionCode = 14`, `versionName = "1.1.0"` (Milestone 13).
- **Serialization dependency:** `kotlinx-serialization-json` (1.8.1) with the Kotlin serialization
  Gradle plugin (same version as Kotlin); used for favorites, widget slots, weather place/cache,
  launch usage/frecency, and app customization (aliases + hidden apps). No Room/KSP plugins.
- **Icons:** `material-icons-core` plus `material-icons-extended` (needed for weather condition,
  calendar, folder and widget symbols; R8 strips unused icons in release).
- **Tests:** JUnit 4 JVM unit tests under `app/src/test/java/...`.
- **Tooling:** Gradle 8.11.1 is used by CI via `gradle/actions/setup-gradle@v4`
  (`gradle-version: '8.11.1'`) and the checked-in Gradle wrapper (`./gradlew`); local commands are
  `./gradlew testGithubDebugUnitTest testGalaxyDebugUnitTest`, `./gradlew lintGithubDebug
  lintGalaxyDebug`, `./gradlew assembleGithubRelease assembleGalaxyRelease`.
- **Galaxy Store assets kit (`store/galaxy/`):** `icon-512.png` (exact 512×512 from adaptive
  launcher icon), `LISTING_EN.txt` / `LISTING_PL.txt` (copy + reviewer notes, no beta/alpha or
  other store mentions), pre-generated 1080×1920 PNG screenshots, `README.md`, and
  `scripts/prepare_galaxy_screenshots.py` (Pillow-based contain-fit convertor to compliant
  1080×1920 canvas with rounded corners/shadow; clean guidance if Pillow missing).

### CI (`.github/workflows/build.yml`)
- Triggers: `push` to `main` and `v*` tags, `pull_request`, `workflow_dispatch` with explicit
  inputs `publish_release` (boolean, default `true`) and `release_tag` (string, optional override).
- Uses `actions/checkout@v4`, `actions/setup-java@v5` (Temurin 17),
  `gradle/actions/setup-gradle@v4` (`gradle-version: '8.11.1'`), and `permissions: contents: write`.
- Extracts `versionName` from `app/build.gradle.kts` to form `v<versionName>` unless overridden by
  `release_tag` or a tag ref.
- Runs unit tests for both flavors (`./gradlew testGithubDebugUnitTest testGalaxyDebugUnitTest`)
  and builds both debug APKs (`./gradlew assembleGithubDebug assembleGalaxyDebug`).
- Signing: when `KEYSTORE_BASE64` is non-empty, the workflow safely decodes it
  (`printf '%s' "$KEYSTORE_BASE64" | tr -d '[:space:]' | base64 --decode > app/typeway-release.jks`),
  builds BOTH `assembleGithubRelease` → `release-asset/typeway-v<version>-github-release.apk` and
  `assembleGalaxyRelease` → `release-asset/typeway-v<version>-galaxy-release.apk` with
  `KEYSTORE_FILE=typeway-release.jks` plus credentials, verifies both exist and pass
  `apksigner verify --print-certs` (failing on unsigned/debug-signed), attaches the GitHub release
  APK to the GitHub Release, and uploads the Galaxy APK as the clearly named Actions artifact
  `typeway-v<version>-galaxy-store-apk` for Samsung Seller Portal. Keystore is always removed in
  cleanup (`if: always()`).
- Without signing secrets, builds both unsigned release flavors for validation and publishes the
  GitHub debug fallback `typeway-v<version>-debug.apk`; never publishes an unsigned asset.
- Uploads both debug APKs, signed GitHub release APK (artifact `typeway-release-apk`), signed
  Galaxy artifact `typeway-v<version>-galaxy-store-apk`, validation unsigned APKs and release
  mappings via `actions/upload-artifact@v4`.
- Automatically creates/updates a GitHub Release with `softprops/action-gh-release@v2` on pushes
  to `main`, `v*` tags, or manual dispatch with `publish_release == true`, attaching
  `typeway-v<version>-github-release.apk` (signed) or `typeway-v<version>-debug.apk` (no signing
  secrets). Release notes are generated once via GitHub's `releases/generate-notes` API against the
  previous distinct release tag and written via `body_path` (`append_body: false`) so rebuilding an
  existing tag overwrites the body cleanly and never appends duplicate `Full Changelog` blocks.

### Local commands
Requires JDK 17, Android SDK Platform 35 + Build-Tools 34/35, and Gradle 8.11.1 (or Android Studio).

```bash
gradle testGithubDebugUnitTest testGalaxyDebugUnitTest
gradle lintGithubDebug lintGalaxyDebug
gradle assembleGithubDebug assembleGalaxyDebug
gradle assembleGithubRelease assembleGalaxyRelease
```

## 10. Current Architecture (Milestone 13 — v1.1.0)

```
app/src/main/java/com/typeway/launcher/
├── MainActivity.kt              # Single Activity; transparent wallpaper window, CompositionLocal for themed
│                                # icons, widget host lifecycle, picker dialog, bind/configure flow,
│                                # onNewIntent Home reset tick + IME show callback, A–Z overlay mirror
│                                # for pre-IME Back interception
├── PinShortcutActivity.kt       # Translucent M3 dialog handling CONFIRM_PIN_SHORTCUT ("Add to Home screen")
├── LauncherViewModel.kt         # Pre-indexed search (apps+shortcuts+contacts+files), favorites, calendar,
│                                # weather, widgets, media state, updates, usage reminders, SAF backup
│                                # export/import, support-reminder evaluation, Settings deep-link request
├── backup/BackupManager.kt      # @Serializable TypewayBackup (schemaVersion 1), pretty JSON codec, validation
├── calendar/                    # CalendarContract repository + pure CalendarEventLogic
├── data/
│   ├── AppEntry.kt / AppRepository.kt        # LauncherApps + pinned-shortcut enumeration, single-pass icon
│   │                                         # + monochrome decode, browser discovery, profile-aware uninstall
│   ├── FavoritesModels.kt / FavoritesRepository.kt  # JSON favorites/folders in DataStore
│   ├── WebShortcutsModels.kt / WebShortcutsRepository.kt # Custom HTTP/HTTPS shortcuts + pinned label records
│   ├── UsageRepository.kt       # launchCount / lastLaunch / recent picks + FrecencyCalculator
│   ├── AppCustomizationRepository.kt # @Serializable aliases/tags + hidden app keys
│   ├── AppShortcutsRepository.kt # static/dynamic/pinned shortcuts via LauncherApps (permission-guarded)
│   ├── SupportReminderManager.kt # pure 2-day / 90-day / quarterly support-reminder schedule
│   ├── UserSettings.kt / SettingsRepository.kt # all settings incl. contacts/files modes, themed icons,
│   │                                           # layout/rail/support-reminder/usage-reminder fields, backup apply
├── SettingsActivity.kt          # Standalone Typeway Settings LAUNCHER activity (onboarding gate, widget flow)
├── network/SimpleHttpClient.kt  # HttpURLConnection GET + GitHub APK download, User-Agent (BuildConfig.VERSION_NAME)
├── usage/                       # Opt-in 5/15/30/60 min app usage reminders (UsageTimeReminderLogic,
│                                # AppUsageReminderMonitor, UsageStatsAccess, UsageReminderNotifier, alarm receiver)
├── search/
│   ├── SearchNormalizer.kt / AppSearchMatcher.kt / FuzzyMatcher.kt
│   ├── InlineCalculator.kt / WebSearch.kt
│   ├── SearchOrderPlanner.kt    # pure bottom-up search slot ordering (#1/calculator/web fallback at index 0)
│   ├── SystemActionsProvider.kt / SystemActionsController.kt # quick system actions + zero-permission torch
│   ├── HiddenAppsAccess.kt      # pure secret hidden-apps phrase matching
│   ├── ContactsModels.kt / ContactsSearchProvider.kt  # pure phone utils + ContactSearchLogic; ContactsContract
│   └── FilesModels.kt / FilesSearchProvider.kt        # FilesSearchMode, classifier, size format, filenames;
│                                                      # SAF/all-files scanners, FileProvider/SAF open
├── update/
│   ├── UpdateChecker.kt         # GitHub release check, version compare, APK asset selector
│   └── ApkInstaller.kt          # FileProvider cache-path install flow + unknown-apps permission
├── iconpack/
│   ├── IconPackParser.kt        # pure appfilter.xml parser (ComponentInfo/Package fallback)
│   └── IconPackManager.kt       # pack discovery, res/xml + assets parsing, LRU bitmap cache
├── media/
│   ├── NowPlayingModels.kt      # NowPlayingState + pure helpers + NowPlayingOpenPlan fallback order
│   ├── NowPlayingController.kt  # MediaSessionManager observer, artwork ticker, BAL-safe openPlayer fallbacks
│   └── NotificationAccess.kt    # Notification Access status + settings deep link
├── permissions/DeviceStatus.kt  # default-launcher / app-details / all-files deep links
├── security/HiddenAppsAuth.kt   # framework BiometricPrompt + KeyguardManager fallback
├── service/
│   ├── TypewayNotificationListenerService.kt # opt-in Notification Access component
│   ├── TypewayAccessibilityService.kt        # optional shade / lock-screen gestures (no content),
│   │                                         # GLOBAL_ACTION_NOTIFICATIONS + GLOBAL_ACTION_LOCK_SCREEN
│   ├── NotificationShadeHelper.kt            # accessibility → statusbar reflection → false fallback
│   └── AccessibilityStatus.kt                # enabled-service check + settings deep link
├── weather/                     # providers, parsers, code mapping, coarse location, mi. Weather detect
├── widget/                      # LauncherWidgetHost (HOST_ID 1024), catalog, serializable slot models,
│                                # WidgetSizing (per-widget dp 76..260, presets 92/136/184/236, smart defaults),
│                                # WidgetStackHeight fallback (84/124/164 dp), placement
└── ui/
    ├── HomeScreen.kt            # wallpaper scrim, height-aware At a Glance + unified media/widget panel
    │                            # (above/below favorites, clamped), horizontal favorites, gestures, reminders
    ├── SettingsScreen.kt        # SettingsRoute/SettingsScreen: categorized hub + 7 focused sub-screens
    │                            # (consumes SettingsCategory deep links)
    ├── components/AppIcon.kt    # LocalThemedIconsEnabled + monochrome-tinted Material You icons
    ├── components/Haptics.kt    # LocalHapticsEnabled + gated TypewayHaptics helper
    ├── home/                    # AtAGlanceSection (clock/date/weather/events), FavoritesSection (horizontal
    │                            # 1–2 rows), FolderSheet, ContextSheets (complete app menu + Uninstall),
    │                            # WidgetsSection (HomeWidgetStackPanel with animated per-widget heights),
    │                            # NowPlayingWidgetCard (Material You card), HomeStackModels (StackItem,
    │                            # planner, height resolution/budget), UniversalResults,
    │                            # AppDrawerOverlay (A–Z rows + bottom section + rail ★ + long-press),
    │                            # AToZDrawerPlanner, AToZIndexMapper, SupportReminderDialog, HomeFocusPolicy
    ├── onboarding/OnboardingScreen.kt # skippable 3-step first-run guide
    ├── settings/                # SettingsComponents (Scaffold/GroupCard/Category/Toggle/Value/Choice/Slider),
    │                            # SettingsNavigation (routes + summary formatter), SettingsSubScreens (hub,
    │                            # Appearance/Home/Search/A–Z/Gestures/Backup/About screens + restricted
    │                            # settings hint + accessibility dialog), per-widget height chips, sections incl.
    │                            # Appearance, SupportCard,
    │                            # IconPackPicker, PermissionsStatus, SearchSources, Backup, Home, Calendar,
    │                            # Weather, Clock, Updates, Privacy, FavoritesManager, HiddenAppsManager, pickers
    ├── system/                  # BackInterceptLayout (pre-IME API 26–32), OverlayBackHandler (API 33+),
    │                            # KeyboardUtils (triple-layer IME hide + clear focus)
    ├── theme/Theme.kt           # Material You + 6 pastel + monochrome palettes, System/Light/Dark, AMOLED,
    │                            # LocalAmoledBlack + TypewayTypography
    ├── theme/Type.kt            # unified Material 3 typography scale
    ├── theme/HomeOverlay.kt     # Home text color resolution (Auto/Light/Dark) + wallpaper luminance
    └── weather/WeatherUi.kt     # Condition → icon + localized description mapping
```

Key platform choices:

- `AndroidManifest.xml`: Home launcher intent filter, `launchMode="singleTask"`,
  `windowSoftInputMode="adjustResize|stateAlwaysVisible"`, `QUERY_ALL_PACKAGES`, `INTERNET`,
  opt-in-only `READ_CALENDAR`, `ACCESS_COARSE_LOCATION`, `READ_CONTACTS`,
  `MANAGE_EXTERNAL_STORAGE` (direct builds), `READ_EXTERNAL_STORAGE` (maxSdk 32),
  `REQUEST_INSTALL_PACKAGES` (user-initiated in-app updater), `allowBackup="false"`,
  `enableOnBackInvokedCallback="true"`, manifest components `SettingsActivity` (MAIN/LAUNCHER
  "Typeway Settings" with dedicated warm-yellow adaptive icon), `TypewayNotificationListenerService`
  (BIND_NOTIFICATION_LISTENER_SERVICE), `TypewayAccessibilityService` (BIND_ACCESSIBILITY_SERVICE,
  no window content), and `FileProvider` (`${applicationId}.fileprovider`,
  `res/xml/file_paths.xml` external-path + cache-path `updates/`). No permission is requested at
  app startup.
- Themes: `windowShowWallpaper=true`, transparent window background, `colorBackgroundCacheHint=@null`.
- Home floats over wallpaper with a single configurable black scrim; overlay text is white with
  shadows; Settings/dialogs/sheets stay opaque Material 3 surfaces.
- Search results combine app results (label/alias score + bounded time-decayed frecency), up to 4
  contact matches, and up to 5 file matches in a bottom-up `LazyColumn(reverseLayout = true)` with
  grouped contact/file cards. App icons render monochrome-tinted Material You variants when the
  user enables themed icons on API 33+.
- Contacts & files providers only query/index after explicit opt-in; runtime permissions and
  `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` are launched only from Settings actions.
- Backup export/import runs in `LauncherViewModel` on Dispatchers.IO via `ContentResolver` streams
  from SAF URIs; pure model/validation lives in `BackupManager`.
- In-app updates: `UpdatesSettingsSection` triggers `LauncherViewModel.downloadAndInstallUpdate()`,
  which downloads the selected release asset into `cacheDir/updates/` and delegates to
  `ApkInstaller`; returning from `ACTION_MANAGE_UNKNOWN_APP_SOURCES` retries automatically on
  `onAppResume` once `canRequestPackageInstalls()` is true.
- Widget binding in `MainActivity` remains as M2 (allocate → bind → optional configure → persist;
  cleanup on cancel/failure; pending flow survives rotation; host listening in onStart/onStop).
- No DI framework, no navigation library: manual wiring with `AndroidViewModel` and screen states
  (`Home`, `Settings`, `FavoritesManager`, `HiddenAppsManager`), plus pure hub/sub-screen state for
  Settings (`SettingsNavigationState`) and A–Z focus gating (`HomeFocusPolicy`).
- Distribution flavor wiring: `BuildConfig.ENABLE_IN_APP_UPDATER` / `DISTRIBUTION_CHANNEL` gate the
  settings updater banner/card and Permissions Hub install-updates row; `app/src/github/
  AndroidManifest.xml` supplies `REQUEST_INSTALL_PACKAGES` only to the GitHub flavor. Store kit
  assets live in `store/galaxy/`; privacy policy lives in `PRIVACY_POLICY.md` and docs/privacy.html.

## 11. Milestones & Roadmap

Work strictly per milestone as requested by the maintainer. Never pull future-milestone work into
an earlier one unless explicitly asked.

- **Milestone 1 — Project Foundation, CI & Core Keyboard-First Launcher (done):**
  Gradle/Android setup, license/docs, GitHub Actions CI, dynamic Material 3 theme, LauncherApps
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
- **Milestone 3 — Visual Refinements + Spotlight Smart Search (done, v0.3.0):**
  True wallpaper transparency + configurable wallpaper dim (0–70%, default 30%); frameless inline
  At a Glance (clock + date • weather icon/temp with independent tap targets + lightweight events);
  frameless Favorites dock with configurable icon size (32–56 dp, default 40), columns (4/5/6,
  default 5), labels switch, and translucent folder badges. Smart search: Damerau-Levenshtein +
  ordered subsequence typo tolerance (3+ chars), bounded time-decayed local frecency, custom
  comma-separated aliases/tags, hidden apps, inline offline calculator + unit converter with
  clipboard copy, native App Shortcuts in long-press sheets, web fallback pills + engine setting
  (DuckDuckGo/Google/Startpage/Brave/Off), hidden apps/aliases manager and usage history clearing.
  Unit tests cover fuzzy typos, diacritics, acronyms, aliases, frecency, calculator/conversions,
  and the new data models.
- **Milestone 4 — Universal Search Sources, Backup/Restore, Themed Icons & Auto Releases (done, v0.4.0):**
  Opt-in Contacts search (ContactsContract Phone, fuzzy names + phone digits, Call/SMS/WhatsApp
  actions); opt-in Local Files search (Off / SAF selected folders / all local files with
  MANAGE_EXTERNAL_STORAGE, 4-level & 3,000-file in-memory index, file-type icons via FileProvider
  or SAF); versioned JSON Backup & Restore via SAF with optional usage stats and localized
  validation errors; Material You themed icons using adaptive monochrome layer (API 33+);
  Source-Available All Rights Reserved `LICENSE`, README, updated app copy; CI workflow_dispatch
  inputs, versionName tag resolution and automatic GitHub Releases with softprops/action-gh-release@v2.
- **Release hardening (v0.5.0):**
  Consistent signed Release builds from the 4 GitHub Secrets (decoded locally in CI, verified with
  `apksigner`, removed with `if: always()`), hardened R8 keep rules for kotlinx.serialization and
  manifest components, and end-to-end in-app updater (`UpdateChecker` strict signed-release asset
  selection + `ApkInstaller` FileProvider/package-installer flow). `versionCode = 6`.
- **Milestone 6 — Standalone Settings, Onboarding, Support, Now Playing, Icon Packs, Multi-Profile & Status Hub (done, v0.6.0):**
  Standalone "Typeway Settings" launcher activity with dedicated adaptive icon and visibility in
  Typeway search/A–Z drawer; skippable 3-step onboarding (default launcher, starter favorites,
  optional Open-Meteo city) persisted in DataStore with legacy favorites auto-completion and replay
  from About; warm yellow collapsible Support card (Suppi.pl / Ko-fi, locale-ordered, ACTION_VIEW
  with safe handling); Now Playing At a Glance controls via existing Notification Access and
  MediaSessionManager; external adw/nova/go/etc icon packs with appfilter.xml parsing/caching and
  fallback; multi-profile / Samsung Dual Messenger LauncherApps enumeration with `#user:<serial>`
  keys, badged icons, exact-profile launch/shortcuts/favorites and backward-compatible backups;
  Permissions & Status hub with live chips and deep links; clear-search-on-launch and Home-button
  action ergonomics; localized EN/PL strings, R8 rules, unit tests and `versionCode = 7`.
- **Milestone 7 — True Bottom-Up Search, Ergonomics, Themes, Typography, Quick Actions & Hidden Apps (done, v0.7.0):**
  Bottom-up reverseLayout search with #1/calculator/exact quick-action/web fallback at index 0 and
  group headers above items; keyboard ergonomics (hide on A–Z open, hide on scroll, Enter launches
  top result); Material You + six pastel palettes + monochrome, System/Light/Dark theme and AMOLED
  true black; Home text color, At a Glance alignment and clock weight; Spotlight quick system
  actions with zero-permission flashlight torch toggle; secret hidden-apps phrase with optional
  framework BiometricPrompt/device-credential unlock; A–Z recent/most-used top strip, alphabet rail
  and gated haptics; backup/default compatibility and unit tests. `versionCode = 8`.
- **Milestone 8 — UX Polish & Layout Overhaul (done, v0.8.0):**
  Reliable swipe-down notification shade expansion (`NotificationShadeHelper` accessibility global
  action → reflection → friendly Snackbar with deep link); zero-clipping height-aware Home layout
  with horizontal 1/2-row Favorites + overflow indicator and a transparent swipeable widget stack
  (`HorizontalPager`, exact dp `updateAppWidgetSize`/`updateAppWidgetOptions`, pager dots,
  reorder/remove in Settings, `widgetStackHeight` 84/124/164 dp); Home button always closes
  overlays and default `RESET_AND_SHOW_KEYBOARD` clears search + raises keyboard via focus +
  `keyboardController` + `WindowInsetsControllerCompat`; responsive A–Z rail (44/58 dp touch zone,
  10 dp edge breathing, zero-slop instant down+drag, nearest-section snap, floating letter bubble,
  `aToZRailSize`/`aToZRailSide` settings); voluntary support reminder (`SupportReminderManager`,
  2-day first prompt, 90-day stage-2 prompt with checkbox, quarterly repeat, 3-second close
  cooldown, warm Support-card palette, persisted + backed up incl. `neverShowAgain`); backup schema 1
  extended with new layout/rail/support fields (older backups decode defaults); EN/PL strings,
  unit tests (`SupportReminderManagerTest`, `AToZIndexMapperTest`, extended `BackupManagerTest`).
  `versionCode = 9`.
- **Milestone 9 — A–Z Keyboard Fix, Calm Categorized Settings & Restricted Settings Guidance (done, v0.9.0):**
  Unconditional A–Z drawer keyboard hiding via `KeyboardUtils` triple-layer hide + extra settle
  and drawer-level dismissal; all automatic focus/keyboard requests gated by pure
  `HomeFocusPolicy` (`!isAllAppsOpen && !isAnyOverlayOpen`), disabled/non-focusable search bar while
  drawer is open, drawer-aware pre-IME Back interception, keyboard restored only on drawer close /
  Home; retired `hideKeyboardOnAllApps` toggle from UI while keeping DataStore/backup compatibility.
  Settings redesign into a `LargeTopAppBar` hub with Support card, default-launcher banner and
  seven `TopAppBar` focused sub-screens grouped into Personalization & Experience and System & App,
  with `exitUntilCollapsedScrollBehavior`, unified `TypewayTypography` (`ui/theme/Type.kt`),
  reusable Settings components, AMOLED `#121212` cards, 56 dp icon-inset dividers, dynamic
  one-line category summaries (`SettingsSummaryFormatter`), and deep links (Notification Shade
  Snackbar → Gestures & Permissions; update banner → Backup & Updates). New gesture settings
  (`swipeDownNotificationsEnabled`, `swipeUpDrawerEnabled`, `doubleTapLockEnabled` with
  `GLOBAL_ACTION_LOCK_SCREEN`), Accessibility permission dialog, and collapsible Android 15/16
  Restricted Settings accessibility hint (exact EN/PL copy) plus one-tap **Open Typeway App Info**
  (`ACTION_APPLICATION_DETAILS_SETTINGS`) in both hint and dialog. Backup schema 1 extended with
  gesture fields (legacy backups default safely); tests added for Settings navigation/summaries,
  Home focus/keyboard suppression transitions and Backup legacy `hideKeyboardOnAllApps` handling.
  `versionCode = 10`.
- **Milestone 10 — Material You Media Card, Unified Left-Right Panel, Lower Placement & Proportions (done, v0.10.0):**
  Removed the standalone At a Glance Now Playing strip; added polished Material You
  `NowPlayingWidgetCard` (rounded 24 dp translucent tonal card, 56 dp album art, bold title/artist,
  thin linear progress, compact previous/next and expressive animated play/pause squircle/pill
  button, tap-to-open-player, haptics, theme/AMOLED aware). Upgraded `NowPlayingController` /
  `NowPlayingState` with IO-downsampled ~128 px album artwork from album art/art/display icon
  metadata, app label and live playback position/duration while playing (500 ms ticker). Replaced
  the widget-only pager with `HomeWidgetStackPanel` over a sealed `StackItem` list
  (`MediaPlayer` + `AppWidget`), stable page keys and dots, zero space when empty, widget-only
  long-press removal and exact bounds. Added `widgetStackPlacement` (`ABOVE_FAVORITES` /
  `BELOW_FAVORITES`, default below) with DataStore + Backup schema 1 compatibility, Settings
  choice, hub summary and height-aware lower placement on Home with 16 dp insets and clamped
  proportions. EN/PL strings, unit tests (`HomeStackModelsTest`, extended `NowPlayingStateTest`,
  `SettingsNavigationTest` and `BackupManagerTest`). `versionCode = 11`.
- **Milestone 11 — Widget Sizing, A–Z Interactions & Media Player Fixes (done, v0.11.0):**
  Per-widget individual heights (`WidgetSlot.heightDp`, 76–260 dp; presets 92/136/184/236 dp) with
  smart defaults from `AppWidgetProviderInfo` (`targetCellHeight` API 31+ / `minHeight` clamped
  92–220 dp), dedicated 104 dp media player page, legacy fallback to global `widgetStackHeight`,
  smooth `animateDpAsState` height transitions clamped by `BoxWithConstraints` inside
  `HomeWidgetStackPanel`, exact resized widget bounds, and independent Compact/Medium/Large/XL
  chips + dp readout per widget in Settings. A–Z drawer now starts directly at the first
  alphabetical section; Recently Installed/Most Used moved strictly to a styled bottom section
  below Z (5–8 apps, install-date subtitles, `AToZDrawerPlanner`) with a ★ rail quick-jump anchor;
  every A–Z row supports haptic `combinedClickable` long-press opening the complete shared
  `AppContextMenuSheet` with profile-aware shortcuts, favorites/folder/alias/hide actions, App
  Info and Uninstall (non-system) while keeping live list updates and correct z-order. Fixed
  Android 14/15/16 Now Playing card opening with foreground Activity context, API 34+
  `ActivityOptions` BAL-allowed PendingIntent send, launchIntent + LauncherApps profile fallbacks,
  and a fully clickable card body with independent IconButton controls. EN/PL strings, tests
  (`WidgetSizingTest`, `AToZDrawerPlannerTest`, `NowPlayingOpenPlanTest`, extended
  `HomeStackModelsTest`/`AToZIndexMapperTest`), `versionCode = 12`.
- **Milestone 12 — v1.0.0 & Samsung Galaxy Store Distribution Ready (done, v1.0.0):**
  Added `distribution` product flavors `github` (`ENABLE_IN_APP_UPDATER = true`, GitHub updater +
  `REQUEST_INSTALL_PACKAGES` in `app/src/github/AndroidManifest.xml`) and `galaxy`
  (`ENABLE_IN_APP_UPDATER = false`, no `REQUEST_INSTALL_PACKAGES` in merged manifest, updater UI
  and install-updates permission row hidden, clean Galaxy Store version status, Backup & Restore
  and Support card untouched). `UpdateChecker` prefers signed `-github-release.apk`, ignores
  `-galaxy*` and unsigned assets. CI runs both flavor test tasks, builds/verifies both signed
  release APKs, publishes `typeway-v<version>-github-release.apk` on GitHub Releases and uploads
  `typeway-v<version>-galaxy-store-apk` for Seller Portal. Added bilingual `PRIVACY_POLICY.md`,
  styled `docs/privacy.html` linked from docs footer and READMEs, `CHANGELOG.md`, and complete
  `store/galaxy/` kit (512×512 adaptive-icon PNG icon, EN/PL listing + reviewer notes, 1080×1920
  screenshots, submission README and Pillow screenshot script). Bumped to `1.0.0`
  (`versionCode = 13`) with updated tests/docs; real device screenshots showcase included.
- **Milestone 13 — Browser/Web Shortcuts, App Usage Time Alerts, Uninstall Fix & Performance (done, v1.1.0):**
  Fixed Android 9–16 long-press app uninstallation (`REQUEST_DELETE_PACKAGES` + profile-aware
  `ACTION_DELETE` with `Intent.EXTRA_USER` from foreground `Activity` context, plus long-press
  context menus inside open Folders). Added native browser "Add to Home screen" support
  (`PinShortcutActivity` handling `CONFIRM_PIN_SHORTCUT`, live `FLAG_MATCH_PINNED` sync, one-tap
  pinning of native App Shortcuts) and custom HTTP/HTTPS web shortcuts with target browser
  selection (`WebShortcutsRepository`, backed up in schema 1). Added opt-in per-app Usage Time
  Notifications at **5 min, 15 min, 30 min, and 60 min** (`AppUsageReminderMonitor` +
  `UsageTimeReminderLogic`, `POST_NOTIFICATIONS` + `PACKAGE_USAGE_STATS` + optional Accessibility
  window transitions). Pre-indexed search candidates (`PreparedSearchCandidate`), single-pass
  startup icon + monochrome decoding, `@Immutable` Compose stability, Material 3 hairline contrast
  polish, idempotent CI release-note generation, and bump to `1.1.0` (`versionCode = 14`).
- **Milestone 14 — Power Search, Wellbeing, Visual Customization, Gestures & Adaptive Layout (done, v1.2.0):**
  Added 17 user-configurable features with optional Settings toggles across the existing 7 Settings
  categories, full EN/PL localization, backward-compatible SAF Backup & Restore (`schemaVersion = 1`),
  and JVM unit tests (`PowerFeaturesV12Test`): searchable deep App Shortcuts (A1), built-in & custom
  Search Bangs (`!yt`, `!w`, `!m`, `!g`, `!ddg`, `!a`, `!amz`, `!gh`, `!r`, `!play`, `!tr`, A2),
  in-memory Calendar Event search (A3), extended Calculator (digital/volume/area/speed/time/Kelvin,
  offline world timezones, date countdowns, and opt-in ECB/Frankfurter currency converter defaulting
  to OFF with 12h local DataStore cache, A4), expanded Quick Actions (NFC/Hotspot/GPS/Mobile Network/
  Dark Mode) + direct phone numbers & timer/alarm Clock commands (A5), Quick Local Scratchpad Notes
  (`+ <note>`, search/copy/delete, optional Quick Notes panel card, A6), opt-in in-memory
  Notification Badges (`DOT`/`COUNT`) & long-press preview/dismiss (B7), Mindful Launch Delay
  ("Weź oddech" 3/5/10 s breathing pause, B8), Icon Shapes & Text-Only Minimalist Mode (C10), App
  Rename (preserving original searchability) & Per-App Custom Icon picker (C11), Frosted Glass
  surfaces (C12), Swipe-Up on Favorite Icons (D14), Home Swipe Left/Right Gestures (D15), offline
  A–Z Categories & Tags filter bar (D16), Android 15+ Archived & Digital Wellbeing Suspended badges
  (D17), Responsive Landscape/Tablet/Foldable layout (D18), and Home-screen-only Portrait Rotation
  Lock (`lockHomeRotation`). Bumped to `1.2.0` (`versionCode = 15`).
- **Future work** (only when explicitly requested as a new milestone):
  - Further home-screen/widget enhancements, performance polish, additional gesture customization.

## 12. Agent Rules

1. **Work strictly per milestone.** Do not implement unrequested later milestones, and do not
   scaffold future features with crashing stubs.
2. **Never leave crashing `TODO()` / `NotImplementedError` placeholders** or dead buttons that
   crash. Anything exposed in the UI must work; if a feature is not implemented yet, it must not be
   wired in yet.
3. **Never add Google Play Services, Firebase, Crashlytics, ad networks, analytics, or any
   closed-source/telemetry SDK.** Prefer AndroidX and platform APIs.
4. **Preserve privacy & source-available guarantees.** No hidden network calls, no tracking, no
   paid gating, no sensitive permission requests without explicit opt-in from Settings. Never
   describe Typeway as open source/FOSS or add an open-source license; `LICENSE` is All Rights
   Reserved (free for personal, non-commercial use; source for transparency only; copying,
   modification, redistribution and commercial use require prior written permission from
   Filmowca). Keep About copy in both languages aligned with the license.
5. **License & docs:** keep `LICENSE`, `README.md`, `AGENTS.md` and the About text in sync with
   the Free & Source-Available (All Rights Reserved) terms.
6. **No hardcoded UI copy.** Update both `values/strings.xml` and `values-pl/strings.xml`.
7. **Keep dependencies minimal** and versions pinned in `gradle/libs.versions.toml`. Avoid
   heavyweight icon packs; Material icons core is sufficient unless a milestone truly requires more.
8. **Tests:** Search/normalization/backup logic stays pure Kotlin and gets thorough JVM unit tests
   (diacritics, acronyms, fuzzy typos, frecency, calculator/conversions, contacts/files, backup
   round-trip/validation). Run `./gradlew testDebugUnitTest` before handing off.
9. **CI must stay green on first push.** Double-check imports, Compose opt-ins, manifest attributes,
   workflow YAML and version catalog coordinates. Do not commit keystores, signing passwords,
   `local.properties` or build outputs.
10. **Document changes** that alter architecture, build setup, CI, or this specification by updating
    `AGENTS.md` in the same change.
11. **Release versioning discipline:** every release-bound feature or bugfix batch merged/pushed to
    `main` must increment `versionCode` by `+1` and bump `versionName` in `app/build.gradle.kts`,
    and add a matching `## [<versionName>]` section at the top of `CHANGELOG.md`. Never ship new
    release commits without bumping `versionCode`/`versionName`, otherwise GitHub Actions will
    overwrite the previous `v<versionName>` release tag instead of publishing a new version
    detectable by the in-app updater and external stores.
