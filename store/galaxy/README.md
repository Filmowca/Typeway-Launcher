# Samsung Galaxy Store Submission Kit

Everything needed to publish **Typeway Launcher 1.0.0** to Samsung Galaxy Store from Samsung
Seller Portal. This kit targets the `galaxy` distribution flavor, which is fully Galaxy Store
compliant (no `REQUEST_INSTALL_PACKAGES`, no in-app APK updater, no GitHub update checks).

## Contents

| File / folder | Purpose | Requirement |
| --- | --- | --- |
| `icon-512.png` | App icon matching `ic_launcher_background` + `ic_launcher_foreground` | Exactly **512 × 512 px** PNG, **< 1 MB** (82 KB) |
| `LISTING_EN.txt` | English store listing + reviewer notes | Copy/paste into Seller Portal |
| `LISTING_PL.txt` | Polish store listing | Copy/paste into Seller Portal |
| `screenshots/01-home.png` … `04-now-playing.png` | Ready-to-upload Galaxy Store screenshots | Exactly **1080 × 1920 px** PNG (1.78:1) |
| `raw/` (create locally) | Drop raw Galaxy S25 captures here (e.g. 1080 × 2340) | Source for the screenshot script |
| `../../scripts/prepare_galaxy_screenshots.py` | Converts raw captures to 1080 × 1920 PNG | Requires Pillow |

## App & Listing Details

- **App Name:** `Typeway Launcher`
- **Package / Application ID:** `com.typeway.launcher` (same for `github` and `galaxy` flavors)
- **Category:** `Personalization`
- **Version:** `1.0.0` (`versionCode = 13`)
- **Privacy Policy URL:** `https://filmowca.github.io/typeway-launcher/privacy.html`
- **Support URL:** `https://github.com/Filmowca/typeway-launcher/issues`
- **License:** Source-Available — Free for Personal Use (All Rights Reserved) · final price **Free**

## Ready-to-Upload Assets

### 1. Icon

Upload **`icon-512.png`** in Seller Portal → App Information → App Icon. It is an exact
512 × 512 px PNG (RGB, 82 KB) rendered from the real adaptive launcher icon layers
(`drawable/ic_launcher_background.xml` + `drawable/ic_launcher_foreground.xml`).

### 2. Store Copy

Paste the fields from **`LISTING_EN.txt`** (English) and **`LISTING_PL.txt`** (Polish):
App Name, Category, Short Description, Full Description, Privacy Policy URL, Support URL and
Notes for Reviewer. The descriptions intentionally avoid any mention of beta/alpha stages,
Google Play, or other app stores.

### 3. Screenshots

The folder already includes four Galaxy-compliant **1080 × 1920 px** PNG screenshots prepared
from the bundled Typeway captures:

- `01-home.png`
- `02-search.png`
- `03-all-apps.png`
- `04-now-playing.png`

To prepare fresh raw Samsung Galaxy S25 captures (typically `1080 × 2340`, ratio 2.17:1, which
Seller Portal rejects for exceeding 2:1):

1. Install Pillow if needed: `python3 -m pip install Pillow`
2. Put raw images into `store/galaxy/raw/` (PNG/JPG/WEBP, any filename order).
3. Run from the repository root:

```bash
python3 scripts/prepare_galaxy_screenshots.py
```

The script scales each full screenshot contain-fit (no UI cropping), adds rounded corners, a
subtle shadow and rim on a soft gradient canvas tinted from the screenshot, and writes exact
**1080 × 1920 px** PNG files to `store/galaxy/screenshots/`. Use `--input-dir DIR` /
`--output-dir DIR` to override the folders. If Pillow is not installed the script reports a
clear installation command and exits cleanly without creating partial files.

## Build & Signing (Galaxy APK)

The `galaxy` flavor sets `BuildConfig.ENABLE_IN_APP_UPDATER = false` and does **not** declare
`REQUEST_INSTALL_PACKAGES`; its merged manifest never contains the install-packages permission.
Settings hides the updater card and the "Install APK Updates" permission row, keeping Backup &
Restore and a clean version status visible. The voluntary Support card stays unchanged.

When repository signing secrets are configured, GitHub Actions builds and signs both flavors:

- GitHub Release asset: `typeway-v1.0.0-github-release.apk`
- Galaxy Store artifact: Actions run artifact **`typeway-v1.0.0-galaxy-store-apk`**
  (the signed `typeway-v1.0.0-galaxy-release.apk`)

Download the `typeway-v<version>-galaxy-store-apk` artifact from the latest successful Actions
run and upload that APK to Samsung Seller Portal. It uses the exact same `applicationId` and
release signing config as the GitHub flavor.

Local unsigned validation builds (no keystore needed):

```bash
./gradlew testGithubDebugUnitTest testGalaxyDebugUnitTest
./gradlew lintGithubDebug lintGalaxyDebug
./gradlew assembleGithubRelease assembleGalaxyRelease
```

## Reviewer Notes Summary

Full copy-paste notes are at the bottom of `LISTING_EN.txt`. Key points for Samsung review:

- Typeway Launcher is a keyboard-first `CATEGORY_HOME` launcher.
- `QUERY_ALL_PACKAGES` is core functionality: list/launch installed apps, shortcuts and icon
  packs. Data never leaves the device.
- `AccessibilityService` is strictly optional and off by default; it is used only for manual
  swipe-down notification-shade expansion and double-tap screen lock, declared with
  `canRetrieveWindowContent="false"` — zero screen reading or data storage.
- Notification Access is optional for Now Playing media controls/status and notification
  status/dots; notification content is not stored.
- No ads, analytics, tracking SDKs, crash reporting or accounts. Support links are voluntary.
- The Galaxy Store edition has no in-app APK updater and does not request
  `REQUEST_INSTALL_PACKAGES`.

## Pre-Submission Checklist

- [ ] Upload `icon-512.png` (512 × 512 px PNG, < 1 MB)
- [ ] Paste `LISTING_EN.txt` and `LISTING_PL.txt`
- [ ] Upload the four screenshots in `screenshots/` (1080 × 1920 px)
- [ ] Enter Privacy Policy URL: `https://filmowca.github.io/typeway-launcher/privacy.html`
- [ ] Select Category: **Personalization**; Price: **Free**
- [ ] Download `typeway-v1.0.0-galaxy-store-apk` from GitHub Actions and upload it as the APK
- [ ] Verify reviewed APK has no `REQUEST_INSTALL_PACKAGES` permission
