# Changelog

All notable changes to **Typeway Launcher** are documented here.
Format based on Keep a Changelog; versioning follows semantic releases (`vMAJOR.MINOR.PATCH`).

## [1.1.0] — 2026-12-25

### Added
- **Browser "Add to Home screen" & OS pinned shortcuts (`PinShortcutActivity`):** handles
  `android.content.pm.action.CONFIRM_PIN_SHORTCUT` with a translucent Material 3 confirmation
  dialog (icon preview, editable shortcut name, and "Pin to Favorites on Home" toggle) so Chrome,
  Samsung Internet, Firefox, Brave, Edge and installed apps can pin shortcuts directly to Typeway;
  live `LauncherApps` (`FLAG_MATCH_PINNED` + `onShortcutsChanged`) synchronization and one-tap
  pinning of native App Shortcuts from long-press context sheets.
- **Custom web & browser app shortcuts (`WebShortcutsRepository`):** create, edit and remove
  HTTP/HTTPS shortcuts from the Home long-press quick menu, Favorites & Folders manager, or
  **Settings → Home Screen & Widgets**, with automatic `https://` normalization, optional target
  browser selection (system default or any installed browser), domain search aliases, tonal
  browser-badged icons, and full SAF Backup & Restore round-trip (`schemaVersion = 1` compatible).
- **Opt-in App Usage Time Notifications (5 min, 15 min, 30 min & 1 hour):** per-app heads-up
  session reminders at 5, 15, 30 and 60 minutes of active foreground usage
  (`AppUsageReminderMonitor` + `UsageTimeReminderLogic`) with a quick "Go to Home" action.
  Toggleable from any app's long-press menu or **Settings → App List (A–Z) & Hidden Apps**, with
  zero background polling while idle or screen-off, transient IME/SystemUI overlay filtering, a
  3-minute pause grace window, and opt-in `POST_NOTIFICATIONS` + Usage Access
  (`PACKAGE_USAGE_STATS`) + optional Accessibility window-transition hints.
- **Folder item long-press menus:** apps inside an open folder (`FolderSheet`) now open the full
  `AppContextMenuSheet` on long-press (shortcuts, favorites, aliases, usage alerts, App Info and
  Uninstall).

### Changed
- **Search, startup & Compose optimizations:** pre-indexed normalized search candidates
  (`PreparedSearchCandidate` in `AppSearchMatcher`) eliminating per-keystroke normalization across
  the app catalog; single-pass activity drawable and Material You monochrome icon extraction in
  `AppRepository` (~60% fewer startup icon decodes); deduplicated `autoLaunchSingleMatch`;
  throttled redundant `onResume` Contacts/PackageManager scans; `@Immutable` state models and
  `remember` cache fixes in `AtAGlanceSection` and `FavoritesIdleZone`.
- **Material 3 visual polish:** subtle hairline contrast borders on the Home search bar and `#1`
  top search match for dark/AMOLED wallpapers, animated clear-search button and bottom-up result
  placement, domain subtitles on web shortcuts, and timer indicator icons on usage-monitored apps.
- Version bumped to **1.1.0** (`versionCode = 14`); `SimpleHttpClient.USER_AGENT` and version
  fallbacks now track `BuildConfig.VERSION_NAME` / `BuildConfig.VERSION_CODE` automatically.

### Fixed
- **App uninstallation from long-press menus on Android 9–16 (API 28–35):** declared
  `android.permission.REQUEST_DELETE_PACKAGES` and switched uninstallation and App Info to
  profile-aware (`Intent.EXTRA_USER` / `LauncherApps.startAppDetailsActivity`) foreground
  `Activity` launches so **Uninstall** works reliably across primary, Work Profile and Samsung
  Dual Messenger apps without detouring through system Settings.
- **Multi-profile selection in Favorites Manager:** `AppPickerSheet` now passes the exact
  `AppEntry` so secondary-profile / Dual Messenger apps pin accurately.
- **Idempotent GitHub Release notes in CI:** rebuilding an existing release tag now overwrites
  release notes cleanly instead of appending duplicate `Full Changelog` lines.

### Security & privacy
- All web shortcuts and usage-time reminders run 100% locally on-device with zero network calls;
  `POST_NOTIFICATIONS` and `PACKAGE_USAGE_STATS` are strictly opt-in when enabling usage alerts.

## [1.0.0] — 2026-12-23

### Added
- **Distribution product flavors (`github` and `galaxy`)** with the same `applicationId`
  `com.typeway.launcher` and the same release signing config:
  - `github`: `ENABLE_IN_APP_UPDATER = true`, `DISTRIBUTION_CHANNEL = "github"`, declares
    `REQUEST_INSTALL_PACKAGES` in `app/src/github/AndroidManifest.xml`, keeps the full in-app
    GitHub Releases updater and the Permissions Hub updater row.
  - `galaxy`: `ENABLE_IN_APP_UPDATER = false`, `DISTRIBUTION_CHANNEL = "galaxy"`, never declares
    `REQUEST_INSTALL_PACKAGES` in its merged manifest; hides the updates card and "Install APK
    Updates" permission row, shows a clean Galaxy Store version status, and keeps Backup &
    Restore plus the voluntary Support card untouched.
- **Dual signed CI releases** in `.github/workflows/build.yml`: runs unit tests for both flavors,
  builds and verifies both signed release APKs, attaches
  `typeway-v<version>-github-release.apk` to GitHub Releases, uploads
  `typeway-v<version>-galaxy-release.apk` as the `typeway-v<version>-galaxy-store-apk` Actions
  artifact for Samsung Seller Portal, and always removes the decoded keystore.
- **Public Privacy Policy:** bilingual `PRIVACY_POLICY.md` and styled
  `docs/privacy.html` (live at `https://filmowca.github.io/typeway-launcher/privacy.html`) linked
  from the READMEs and docs footer, covering local-only processing, every optional permission,
  the Galaxy Store edition differences, backups/deletion and GitHub Issues contact.
- **Samsung Galaxy Store submission kit (`store/galaxy/`):** 512 × 512 px PNG icon rendered from
  the adaptive launcher icon layers, EN/PL ready-to-paste store listings with reviewer notes,
  four Galaxy-compliant 1080 × 1920 px PNG screenshots, submission README and
  `scripts/prepare_galaxy_screenshots.py` (Pillow-based converter with clean guidance when
  Pillow is absent).
- **Real device screenshots showcase:** framed EN/PL real screenshots in
  `docs/screenshots/framed/` and refreshed `docs/assets/showcase-strip.svg` generated by
  `scripts/frame_screenshots.py`; outdated vector mockups removed.

### Changed
- `UpdateChecker` asset selection now strictly prefers signed
  `typeway-v<version>-github-release.apk`, keeps legacy `*-release.apk` compatibility, and
  ignores `-galaxy-*` assets as well as unsigned/debug-ineligible assets.
- Version bumped to **1.0.0** (`versionCode = 13`); User-Agent strings, fallback versions,
  READMEs, docs site and `AGENTS.md` updated.
- Android CI now tests both `github` and `galaxy` debug flavors and uploads both debug APKs.

### Fixed
- Galaxy Store builds no longer contain `REQUEST_INSTALL_PACKAGES` or any in-app APK updater UI.
- Update checker tests expanded for `-github-release.apk` preference and Galaxy variant exclusion.

### Security & privacy
- No ads, analytics, tracking SDKs, accounts or cloud sync.
- All user data stays local in Preferences DataStore/JSON; contacts and file indexes are
  memory-only; Android cloud backup remains disabled.
