# Security Policy

Typeway Launcher is a **100% local, privacy-first** Android launcher. It contains no telemetry,
analytics, ads, cloud sync or remote configuration, and it never uploads your apps, contacts,
calendar events, files, notifications or playback metadata.

## Supported Versions

| Version | Supported |
| --- | --- |
| `0.7.x` (`versionCode 8`) | ✅ Current release |
| Older versions | ⚠️ Best-effort only — please reproduce on the latest release before reporting |

## Reporting a Vulnerability

**Please do not report security vulnerabilities in public GitHub issues.**

Use GitHub's private vulnerability reporting form:

➡️ **[Report a vulnerability privately](https://github.com/Filmowca/Typeway-Launcher/security/advisories/new)**

Helpful details to include:

- Typeway version (`Settings → About`), Android version and device model.
- A clear description of the issue, affected component and potential impact.
- Reproduction steps or a minimal proof of concept tested only on your own device.
- Any relevant logs or screenshots — **redact personal data** (contacts, phone numbers, calendar
  events, file paths, notification contents, signing material or keystore passwords).

Please never attach a real keystore, passwords, `local.properties`, or private personal data.
Typeway has no crash reporting or telemetry, so no diagnostic data is sent automatically.

### What to Expect

- Reports are reviewed on a best-effort basis, usually within a few days.
- If the report is accepted, a fix and coordinated disclosure timeline will be discussed privately.
- Credit in release notes is welcome but optional.
- Please give reasonable time for a fix before any public disclosure.

## In Scope

- Typeway application code and `AndroidManifest.xml` permission/exported-component handling.
- Local data handling: DataStore settings, favorites, aliases, hidden apps, weather cache, widget
  slots and JSON Backup & Restore parsing/validation.
- In-app updater: GitHub release asset selection, APK signature verification, download handling
  and `FileProvider` URI grants.
- Opt-in Contacts, Local Files, Notification Access (Now Playing) and Accessibility service
  privacy boundaries (including unintended data exposure or permission bypass).

## Out of Scope

- Vulnerabilities in third-party services or apps (Open-Meteo, MET Norway, GitHub, `mi. Weather`,
  external icon packs, launcher themes or OEM launchers).
- Issues that require a rooted device, a compromised OS, or physical access with unlocked
  bootloader unless they demonstrate an app-level flaw.
- Denial-of-service or spam reports without a realistic security impact.
- Social engineering or reports based on data the app never collects.

## License Reminder

Typeway is **Source-Available — Free for Personal Use (All Rights Reserved)**; see
[`LICENSE`](LICENSE). Good-faith security testing on your own device is welcome, but copying,
modifying, redistributing or commercializing the source code or binaries still requires prior
written permission from Filmowca.
