# Contributing to Typeway Launcher

Thanks for wanting to help make Typeway better! Typeway is a **privacy-first, 100% local** Android
launcher, and it is **Source-Available — Free for Personal Use (All Rights Reserved)**. Please read
[`LICENSE`](LICENSE) before contributing.

## Quick Ground Rules

- **Bug reports and feature ideas are welcome** through GitHub Issues.
- **Security vulnerabilities must be reported privately** — see [`SECURITY.md`](SECURITY.md). Never
  open a public issue for a vulnerability.
- **Do not submit unsolicited code pull requests.** Because the project is All Rights Reserved,
  external code contributions cannot be copied, merged or redistributed without prior written
  permission from Filmowca. Please open an issue to discuss the idea first, or contact the
  maintainer for written permission before preparing a code change.
- **Never copy, mirror, republish or redistribute** the source code, binaries or assets without
  prior written permission. See [`LICENSE`](LICENSE).
- Keep feedback privacy-friendly: **redact personal data** (contacts, phone numbers, calendar
  events, file paths, notification content, keystore files, passwords).

## Reporting Bugs

Use the **🐞 Bug report** issue template and include:

1. **Typeway version** — e.g. `0.7.0` (`versionCode = 8`), shown in **Settings → About**.
2. **Device and Android version** — e.g. Samsung Galaxy S25, Android 15 / One UI.
3. **Exact steps to reproduce**, expected behavior and actual behavior.
4. **Screenshots** if helpful (remove personal data first).
5. Whether Typeway is your default Home app and which icon pack / theme / permission toggles are
   active (Calendar, Contacts, Files mode, Notification Access, Accessibility, icon pack).

Please reproduce on the latest release before reporting. Typeway sends no telemetry, so detailed
manual reports are very valuable.

## Suggesting Features

Use the **✨ Feature request** template. Because Typeway is intentionally local-only:

- Features must work **on-device** without accounts, ads, trackers or cloud sync.
- Sensitive permissions must be **opt-in**, requested only when the feature is enabled with a
  clear on-device explanation, and degrade gracefully when denied.
- New UI copy must be localized in **English and Polish**.
- Keep the APK lean — avoid unnecessary libraries and heavyweight dependencies.

Check the [README FAQ](README.md#faq) and existing issues first to see whether an idea is already
planned or intentionally out of scope.

## Reporting Translation or Documentation Issues

Translation fixes (English / Polish) and documentation improvements are welcome. Please open an
issue describing the string or section and the suggested correction. Do not include private data
or copied proprietary material.

## Security Research

Good-faith testing on your own device is welcome. Report vulnerabilities privately via
[GitHub Security Advisories](https://github.com/Filmowca/Typeway-Launcher/security/advisories/new)
and follow [`SECURITY.md`](SECURITY.md). Do not access, modify or exfiltrate other people's data.

## Support

Typeway is free for personal, non-commercial use. If you would like to support its development:

- [Suppi.pl (PL)](https://suppi.pl/filmowca)
- [Ko-fi (Global)](https://ko-fi.com/filmowca)

Thank you!
