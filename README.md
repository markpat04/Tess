# TESS

Offline Android expense tracker built with Kotlin and Jetpack Compose for personal and family use on Samsung Galaxy S22.

## Install candidate

[Download the signed S22 APK](https://github.com/markpat04/Tess/releases/download/v1.1.0-rc.1/TESS-1.1.0-S22.apk) · [Release notes](https://github.com/markpat04/Tess/releases/tag/v1.1.0-rc.1) · [PR and verification evidence](https://github.com/markpat04/Tess/pull/6)

Version 1.1.0 bundles the CPU OCR model and works without an OCR server. Twenty local emulator tests passed, and the signed x86 release was exercised from gallery permission through real-slip OCR, confirmation, live Home/Flow/Graph totals and cold restart. Physical S22 behavior and exact browser/native visual parity remain unverified; this is an installation candidate.

## Project layout

- [android-app](android-app/README.md): current native Android app, bundled OpenThai 2.0 OCR weights, original fonts, build scripts and tests.
- [Installation guide](android-app/INSTALL.md): signed APK installation and USB setup.
- `android-app/repo`: user-owned HTML design reference and design handoff.
- `android-pilot`, `phase-b-prototype`, `phase-a`: earlier prototypes and research artifacts.
- Root architecture and planning documents describe the project's evolution.

The app reads selected gallery albums, extracts MAKE by KBank slip data locally, supports review and duplicate detection, and connects the encrypted ledger to charts and local rule-based agents. The UI is English and uses the original prototype fonts.

## Development

Open `android-app` in Android Studio. See its README for SDK requirements, model verification and release builds. Signing credentials are generated outside this repository and must be kept privately for future updates.

Private slips, real transaction databases, local verification output, signing keys and current build artifacts are excluded from source control. A legacy prototype APK remains in the original project history. Android instrumentation has been exercised on an emulator, including a private slip fixture available only on the development computer. Physical S22 validation and Play Store review remain pending. Custom categories and daily/weekly bar charts are outside the reference port. See [native parity work](docs/specs/tess-native-parity.md) and [open checklist](docs/reference-parity.md) for measured scope.

## License

Current Android source: [Apache-2.0](android-app/LICENSE). Bundled model, fonts and libraries retain their own notices in [THIRD_PARTY_NOTICES.md](android-app/THIRD_PARTY_NOTICES.md).
